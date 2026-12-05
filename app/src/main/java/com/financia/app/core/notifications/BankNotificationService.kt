package com.financia.app.core.notifications

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationCompat
import com.financia.app.MainActivity
import com.financia.app.R
import com.financia.app.core.util.AccountScopeResolver
import com.financia.app.data.model.TransactionType
import com.financia.app.data.repository.AiFinancialRepository
import com.google.firebase.auth.FirebaseAuth
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale
import javax.inject.Inject

/**
 * Serviço inteligente que detecta notificações de bancos brasileiros (Nubank, Inter, Itaú, Bradesco,
 * Santander, C6, PicPay, Mercado Pago, Caixa, Banco do Brasil) e registra automaticamente a
 * despesa ou receita usando o motor Gemini IA!
 */
@AndroidEntryPoint
class BankNotificationService : NotificationListenerService() {

    @Inject
    lateinit var auth: FirebaseAuth

    @Inject
    lateinit var aiRepository: AiFinancialRepository

    @Inject
    lateinit var pendingBankCaptureStore: PendingBankCaptureStore

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private var lastProcessedSignature: String = ""
    private var lastProcessedTime: Long = 0L

    private val supportedBankPackages = setOf(
        "com.nu.production",                // Nubank
        "br.com.intermedium",               // Banco Inter
        "com.itau",                         // Itaú
        "com.bradesco",                     // Bradesco
        "com.santander.app",                // Santander
        "com.c6bank.app",                   // C6 Bank
        "com.picpay",                       // PicPay
        "com.mercadopago.wallet",           // Mercado Pago
        "br.com.bb.android",                // Banco do Brasil
        "br.com.gabba.Caixa",               // Caixa
        "br.com.xp.cartoes",                // XP
        "com.btgpactual.pactualdigital"     // BTG
    )

    private val financialKeywords = listOf(
        "compra aprovada",
        "pix enviado",
        "pix recebido",
        "transferência enviada",
        "transferência recebida",
        "pagamento realizado",
        "você recebeu um pix",
        "compra no débito",
        "compra no crédito",
        "r$"
    )

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val notification = sbn ?: return
        val pkg = notification.packageName ?: return
        if (pkg == applicationContext.packageName) return
        if (auth.currentUser == null) return

        val extras = notification.notification?.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
        val fullMessage = "$title - $text".trim()

        if (fullMessage.length < 10) return
        val lower = fullMessage.lowercase()

        // Verifica se vem de um app bancário ou se contém padrão explícito de transação com R$
        val isBankPackage = supportedBankPackages.any { pkg.contains(it, ignoreCase = true) }
        val hasCurrencyAndKeyword = lower.contains("r$") && financialKeywords.any { lower.contains(it) }

        if (!isBankPackage && !hasCurrencyAndKeyword) return
        if (!lower.contains("r$") && !Regex("""\d+[.,]\d{2}""").containsMatchIn(lower)) return

        // Evita duplicidade em notificações repetidas em menos de 15 segundos
        val signature = "$pkg|$fullMessage"
        val now = System.currentTimeMillis()
        if (signature == lastProcessedSignature && (now - lastProcessedTime) < 15_000L) return
        lastProcessedSignature = signature
        lastProcessedTime = now

        serviceScope.launch {
            val extracted = aiRepository.parseNaturalLanguageTransaction(fullMessage)
                .getOrElse { aiRepository.fallbackHeuristicParse(fullMessage) }

            if (extracted.amount > 0.0) {
                val txType = if (extracted.type.equals("INCOME", ignoreCase = true)) {
                    TransactionType.INCOME.name
                } else {
                    TransactionType.EXPENSE.name
                }
                val capture = PendingBankCapture(
                    title = extracted.title.ifBlank { title.ifBlank { "Transação Bancária" } },
                    amount = extracted.amount,
                    type = txType,
                    category = extracted.category,
                    paymentMethod = extracted.paymentMethod,
                    accountName = AccountScopeResolver.sanitizeAccountForMode(extracted.accountName, isCoupleMode = false),
                    rawMessage = fullMessage.take(300),
                    capturedAt = now,
                    installmentCount = extracted.installmentCount.coerceIn(1, 48),
                    isRecurring = extracted.isRecurring
                )
                // Encaminha para a fila de revisão no topo do Início para o usuário confirmar ou descartar
                pendingBankCaptureStore.enqueue(capture)
                notifyPendingReview(capture)
            }
        }
    }

    private fun notifyPendingReview(capture: PendingBankCapture) {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                REVIEW_CHANNEL_ID,
                "Revisão de Notificações Bancárias",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Avisa quando um Pix ou compra de banco entra na fila de revisão"
            }
            manager.createNotificationChannel(channel)
        }
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("target_tab", "DASHBOARD")
        }
        val pi = PendingIntent.getActivity(
            this,
            409,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val brl = NumberFormat.getCurrencyInstance(Locale("pt", "BR"))
        val notification = NotificationCompat.Builder(this, REVIEW_CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("🔔 Revisar lançamento: ${capture.title}")
            .setContentText("${brl.format(capture.amount)} (${capture.accountName}) • Toque para confirmar ou ignorar")
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()
        runCatching { manager.notify(REVIEW_NOTIFICATION_ID, notification) }
    }

    companion object {
        private const val REVIEW_CHANNEL_ID = "financia_bank_review_queue"
        private const val REVIEW_NOTIFICATION_ID = 4200
        fun isNotificationListenerEnabled(context: Context): Boolean {
            val flat = Settings.Secure.getString(
                context.contentResolver,
                "enabled_notification_listeners"
            ) ?: return false
            val componentName = ComponentName(context, BankNotificationService::class.java)
            return flat.contains(componentName.flattenToString())
        }

        fun openNotificationAccessSettings(context: Context) {
            runCatching {
                val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            }
        }
    }
}
