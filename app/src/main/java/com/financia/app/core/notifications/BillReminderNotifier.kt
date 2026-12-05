package com.financia.app.core.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.financia.app.MainActivity
import com.financia.app.R
import com.financia.app.data.model.CreditCardItem
import com.financia.app.data.model.FixedBillTemplate
import com.financia.app.data.model.LoanContract
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.text.NumberFormat
import java.util.Calendar
import java.util.Locale

@Serializable
data class CachedReminderSnapshot(
    val isCoupleMode: Boolean = false,
    val fixedBills: List<CachedFixedBill> = emptyList(),
    val loans: List<CachedLoan> = emptyList(),
    val creditCards: List<CachedCreditCard> = emptyList()
)

@Serializable
data class CachedFixedBill(
    val name: String,
    val dueDay: Int,
    val paidMonths: Map<String, Boolean> = emptyMap()
)

@Serializable
data class CachedLoan(
    val title: String,
    val dueDay: Int,
    val installmentAmount: Double,
    val remainingInstallments: Int,
    val lastPaidMonthKey: String = ""
)

@Serializable
data class CachedCreditCard(
    val name: String,
    val dueDay: Int,
    val currentInvoice: Double
)

/**
 * Gerenciador de Lembretes Locais Automáticos no Celular:
 * Verifica Contas Fixas (Água, Luz, Internet...), Parcelas de Empréstimos e Faturas de Cartão
 * que vencem hoje ou nos próximos 2 dias e dispara notificação nativa no Android — tanto com o
 * app aberto quanto em segundo plano via WorkManager.
 */
object BillReminderNotifier {

    private const val CHANNEL_ID = "financia_due_date_reminders"
    private const val PREFS_REMINDERS = "financia_reminders_prefs"
    private const val NOTIFICATION_ID_PERSONAL = 4100
    private const val NOTIFICATION_ID_COUPLE = 4101

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun saveSnapshotForBackground(
        context: Context,
        fixedBills: List<FixedBillTemplate>,
        loans: List<LoanContract>,
        creditCards: List<CreditCardItem>,
        isCoupleMode: Boolean
    ) {
        val snapshot = CachedReminderSnapshot(
            isCoupleMode = isCoupleMode,
            fixedBills = fixedBills.map {
                CachedFixedBill(name = it.name, dueDay = it.dueDay, paidMonths = it.paidMonths)
            },
            loans = loans.map {
                CachedLoan(
                    title = it.title,
                    dueDay = it.dueDay,
                    installmentAmount = it.installmentAmount,
                    remainingInstallments = it.remainingInstallments,
                    lastPaidMonthKey = it.lastPaidMonthKey
                )
            },
            creditCards = creditCards.map {
                CachedCreditCard(name = it.name, dueDay = it.dueDay, currentInvoice = it.currentInvoice)
            }
        )
        val spaceKey = if (isCoupleMode) "couple" else "personal"
        val prefs = context.getSharedPreferences(PREFS_REMINDERS, Context.MODE_PRIVATE)
        runCatching {
            prefs.edit().putString("snapshot_$spaceKey", json.encodeToString(snapshot)).apply()
        }
    }

    fun checkAndNotifyFromCachedSnapshots(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_REMINDERS, Context.MODE_PRIVATE)
        listOf(false, true).forEach { coupleMode ->
            val spaceKey = if (coupleMode) "couple" else "personal"
            val raw = prefs.getString("snapshot_$spaceKey", null) ?: return@forEach
            val snap = runCatching { json.decodeFromString<CachedReminderSnapshot>(raw) }.getOrNull()
                ?: return@forEach

            val bills = snap.fixedBills.map {
                FixedBillTemplate(name = it.name, dueDay = it.dueDay, paidMonths = it.paidMonths)
            }
            val loans = snap.loans.map {
                LoanContract(
                    title = it.title,
                    dueDay = it.dueDay,
                    installmentAmount = it.installmentAmount,
                    totalInstallments = it.remainingInstallments.coerceAtLeast(1),
                    paidInstallments = if (it.remainingInstallments <= 0) 1 else 0,
                    lastPaidMonthKey = it.lastPaidMonthKey
                )
            }
            val cards = snap.creditCards.map {
                CreditCardItem(name = it.name, dueDay = it.dueDay, currentInvoice = it.currentInvoice)
            }
            checkAndNotifyDueBills(
                context = context,
                fixedBills = bills,
                loans = loans,
                creditCards = cards,
                isCoupleMode = coupleMode,
                persistSnapshot = false
            )
        }
    }

    fun checkAndNotifyDueBills(
        context: Context,
        fixedBills: List<FixedBillTemplate>,
        loans: List<LoanContract>,
        creditCards: List<CreditCardItem> = emptyList(),
        isCoupleMode: Boolean = false,
        persistSnapshot: Boolean = true
    ) {
        if (persistSnapshot) {
            saveSnapshotForBackground(context, fixedBills, loans, creditCards, isCoupleMode)
        }
        if (fixedBills.isEmpty() && loans.isEmpty() && creditCards.none { it.currentInvoice > 0.0 }) return

        val cal = Calendar.getInstance()
        val currentYear = cal.get(Calendar.YEAR)
        val currentMonth = cal.get(Calendar.MONTH)
        val todayDay = cal.get(Calendar.DAY_OF_MONTH)
        val monthKey = String.format(Locale.US, "%04d-%02d", currentYear, currentMonth + 1)
        val todaySignature = "$monthKey-$todayDay"
        val spaceKey = if (isCoupleMode) "couple" else "personal"
        val prefKey = "last_notified_day_$spaceKey"

        val prefs = context.getSharedPreferences(PREFS_REMINDERS, Context.MODE_PRIVATE)
        if (prefs.getString(prefKey, "") == todaySignature) {
            return
        }

        val brl = NumberFormat.getCurrencyInstance(Locale("pt", "BR"))
        val dueAlerts = mutableListOf<String>()

        fixedBills.forEach { bill ->
            if (!bill.isPaidInMonth(monthKey)) {
                val diff = bill.dueDay - todayDay
                when {
                    diff == 0 -> dueAlerts.add("• ${bill.name} vence HOJE (Dia ${bill.dueDay})")
                    diff in 1..2 -> dueAlerts.add("• ${bill.name} vence em $diff dia(s) (Dia ${bill.dueDay})")
                    diff < 0 -> dueAlerts.add("• ${bill.name} venceu dia ${bill.dueDay} (informe o valor!)")
                }
            }
        }

        loans.filter { it.remainingInstallments > 0 }.forEach { loan ->
            if (!loan.isPaidInMonth(monthKey)) {
                val diff = loan.dueDay - todayDay
                when {
                    diff == 0 -> dueAlerts.add("• Parcela ${loan.title} (${brl.format(loan.installmentAmount)}) vence HOJE")
                    diff in 1..2 -> dueAlerts.add("• Parcela ${loan.title} vence dia ${loan.dueDay}")
                }
            }
        }

        creditCards.filter { it.currentInvoice > 0.0 }.forEach { card ->
            val diff = card.dueDay - todayDay
            when {
                diff == 0 -> dueAlerts.add("• Fatura ${card.name} (${brl.format(card.currentInvoice)}) vence HOJE!")
                diff in 1..2 -> dueAlerts.add("• Fatura ${card.name} (${brl.format(card.currentInvoice)}) vence em $diff dia(s)")
            }
        }

        if (dueAlerts.isEmpty()) return

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Lembretes de Vencimento FinancIA",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Alertas de vencimento de Água, Luz, Contas Fixas e Parcelas de Empréstimos"
            }
            manager.createNotificationChannel(channel)
        }

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("target_tab", "FIXED_AND_DEBTS")
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            if (isCoupleMode) 402 else 401,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val summaryLine = dueAlerts.first()
        val bigText = dueAlerts.joinToString("\n")
        val modeLabel = if (isCoupleMode) "Conjunta" else "Pessoal"
        val notificationId = if (isCoupleMode) NOTIFICATION_ID_COUPLE else NOTIFICATION_ID_PERSONAL

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("⚠️ Contas & Parcelas [$modeLabel] (${dueAlerts.size})")
            .setContentText(summaryLine)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bigText))
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            manager.notify(notificationId, notification)
            prefs.edit().putString(prefKey, todaySignature).apply()
        }
    }
}
