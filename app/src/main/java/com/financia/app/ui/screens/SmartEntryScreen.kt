package com.financia.app.ui.screens

import android.app.Activity
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.os.Build
import android.provider.MediaStore
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.launch
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Surface
import com.financia.app.core.util.AccountScopeResolver
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarViewMonth
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.financia.app.core.util.BoletoBarcodeParser
import com.financia.app.core.util.CreditCardInvoiceCalculator
import com.financia.app.core.util.CurrencyInputFormatter
import com.financia.app.core.util.FrequentExpenseTemplate
import com.financia.app.core.util.InstallmentAmountMode
import com.financia.app.core.util.InstallmentPlanCalculator
import com.financia.app.core.util.InstallmentSeriesHelper
import com.financia.app.core.util.SmartEntryParser
import com.financia.app.data.model.AiExtractedTransaction
import com.financia.app.data.model.BankAccountOption
import com.financia.app.data.model.CreditCardItem
import com.financia.app.data.model.ExpenseNature
import com.financia.app.data.model.TransactionCategory
import com.financia.app.ui.components.CategoryIconMapper
import com.financia.app.ui.components.FinancIACurrencyField
import com.financia.app.ui.components.FinancIADatePickerField
import com.financia.app.ui.components.FinancIADropdownField
import com.financia.app.ui.components.FinancIAPrimaryButton
import com.financia.app.ui.components.FinancIASecondaryButton
import com.financia.app.ui.components.FinancIASegmentedFilter
import com.financia.app.ui.components.FinancIATextField
import com.financia.app.ui.theme.AiPurple
import com.financia.app.ui.theme.IncomeGreen
import java.text.NumberFormat
import java.util.Locale

@Composable
fun SmartEntryScreen(
    isProcessingAi: Boolean,
    aiStatusMessage: String?,
    pendingAiDraft: AiExtractedTransaction?,
    customAccounts: List<String> = emptyList(),
    customCategories: List<String> = emptyList(),
    creditCards: List<CreditCardItem> = emptyList(),
    frequentTemplates: List<FrequentExpenseTemplate> = emptyList(),
    isCoupleMode: Boolean = false,
    sharedSpaceId: String = "",
    onAnalyzeText: (String) -> Unit,
    onAnalyzeReceiptBitmap: (Bitmap) -> Unit,
    onAutoCategorize: (String, (TransactionCategory) -> Unit) -> Unit,
    onSaveTransaction: (
        title: String,
        amount: Double,
        isIncome: Boolean,
        category: String,
        paymentMethod: String,
        accountName: String,
        dateTimestamp: Long,
        notes: String,
        createdByAi: Boolean,
        isRecurring: Boolean,
        installmentCount: Int,
        installmentStartIndex: Int,
        expenseNature: String
    ) -> Unit,
    onTransactionSavedNavigateHome: () -> Unit
) {
    val context = LocalContext.current

    var naturalInput by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var amountDigits by remember { mutableStateOf("") }
    var isIncome by remember { mutableStateOf(false) }
    var selectedCategory by remember { mutableStateOf(TransactionCategory.ALIMENTACAO.label) }
    var selectedPayment by remember { mutableStateOf("Pix") }
    var selectedAccount by remember(isCoupleMode) {
        mutableStateOf(
            if (isCoupleMode) BankAccountOption.CONTA_CASAL.label else BankAccountOption.NUBANK.label
        )
    }
    var selectedTimestamp by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var notes by remember { mutableStateOf("") }
    var selectedNature by remember { mutableStateOf(ExpenseNature.VARIABLE) }
    var isRecurringIncome by remember { mutableStateOf(false) }
    var userTouchedRecurringIncome by remember { mutableStateOf(false) }
    var installmentCount by remember { mutableIntStateOf(1) }
    var customInstallmentText by remember { mutableStateOf("1") }
    var isCustomInstallment by remember { mutableStateOf(false) }
    var installmentAmountMode by remember { mutableStateOf(InstallmentAmountMode.TOTAL_AMOUNT) }
    var startInstallmentText by remember { mutableStateOf("1") }
    val brlFormatter = remember { NumberFormat.getCurrencyInstance(Locale("pt", "BR")) }
    var wasPopulatedByAi by remember { mutableStateOf(false) }
    var userManuallyPickedCategory by remember { mutableStateOf(false) }
    var isCategoryAutoDetected by remember { mutableStateOf(false) }
    var showBoletoDialog by remember { mutableStateOf(false) }
    var boletoInputText by remember { mutableStateOf("") }

    fun applyParsedBoleto(rawCode: String): Boolean {
        val parsed = BoletoBarcodeParser.parse(rawCode) ?: return false
        title = parsed.title
        if (parsed.amount > 0.0) {
            amountDigits = CurrencyInputFormatter.digitsFromDouble(parsed.amount)
        }
        isIncome = false
        selectedCategory = parsed.category.label
        selectedNature = parsed.expenseNature
        selectedPayment = "Boleto"
        userManuallyPickedCategory = false
        isCategoryAutoDetected = true
        parsed.dueDateTimestamp?.let { selectedTimestamp = it }
        notes = parsed.notes
        wasPopulatedByAi = false
        return true
    }

    if (showBoletoDialog) {
        AlertDialog(
            onDismissRequest = { showBoletoDialog = false },
            title = { Text("Ler Código de Barras / Boleto") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Cole a linha digitável (47 dígitos bancários ou 48 dígitos de água/luz/internet). Valor e vencimento são extraídos offline na hora!",
                        style = MaterialTheme.typography.bodySmall
                    )
                    FinancIATextField(
                        value = boletoInputText,
                        onValueChange = { boletoInputText = it },
                        label = "Linha Digitável / Código de Barras",
                        placeholder = "Cole os números do boleto aqui...",
                        singleLine = false,
                        maxLines = 3
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (applyParsedBoleto(boletoInputText)) {
                            showBoletoDialog = false
                            boletoInputText = ""
                            Toast.makeText(context, "Boleto decodificado com sucesso!", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(context, "Código inválido. Cole 44, 47 ou 48 dígitos.", Toast.LENGTH_LONG).show()
                        }
                    }
                ) {
                    Text("Extrair Dados")
                }
            },
            dismissButton = {
                TextButton(onClick = { showBoletoDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }

    val categoryOptions = remember(customCategories) {
        AccountScopeResolver.availableCategoriesForMode(customCategories)
    }
    val natureOptions = remember { ExpenseNature.entries.map { it.label } }
    val bankAccountOptions = remember(isCoupleMode, customAccounts, creditCards) {
        AccountScopeResolver.availableAccountsForMode(
            isCoupleMode = isCoupleMode,
            creditCards = creditCards,
            customAccounts = customAccounts
        )
    }
    val paymentMethods = remember { listOf("Pix", "Cartão de Crédito", "Cartão de Débito", "Boleto", "Dinheiro") }
    val installmentDropdownOptions = remember {
        listOf(
            "À vista (1x)",
            "2x parcelas",
            "3x parcelas",
            "4x parcelas",
            "6x parcelas",
            "10x parcelas",
            "12x parcelas",
            "18x parcelas",
            "24x parcelas",
            "36x parcelas",
            "48x parcelas",
            "60x parcelas",
            "120x parcelas",
            "Personalizado (digitar nº)"
        )
    }

    LaunchedEffect(pendingAiDraft) {
        if (pendingAiDraft != null) {
            title = pendingAiDraft.title
            amountDigits = CurrencyInputFormatter.digitsFromDouble(pendingAiDraft.amount)
            isIncome = pendingAiDraft.type.equals("INCOME", ignoreCase = true)
            val resolvedCategory = categoryOptions.firstOrNull {
                it.equals(pendingAiDraft.category, ignoreCase = true)
            } ?: TransactionCategory.fromLabelOrName(pendingAiDraft.category).label
            selectedCategory = resolvedCategory
            userManuallyPickedCategory = false
            isCategoryAutoDetected = true
            selectedPayment = pendingAiDraft.paymentMethod
            if (pendingAiDraft.paymentMethod.equals("Cartão de Crédito", ignoreCase = true) && creditCards.isNotEmpty()) {
                val matchedCard = CreditCardInvoiceCalculator.findMatchingCardName(
                    pendingAiDraft.accountName.ifBlank { selectedAccount },
                    creditCards
                )
                if (matchedCard != null) {
                    selectedAccount = matchedCard
                }
            } else if (pendingAiDraft.accountName.isNotBlank()) {
                val sanitized = AccountScopeResolver.sanitizeAccountForMode(
                    pendingAiDraft.accountName,
                    isCoupleMode
                )
                val resolvedAccount = bankAccountOptions.firstOrNull {
                    it.equals(sanitized, ignoreCase = true)
                } ?: sanitized
                selectedAccount = resolvedAccount
            }
            notes = pendingAiDraft.notes
            selectedNature = runCatching {
                ExpenseNature.valueOf(pendingAiDraft.expenseNature)
            }.getOrDefault(if (pendingAiDraft.isRecurring) ExpenseNature.FIXED else ExpenseNature.VARIABLE)
            installmentCount = pendingAiDraft.installmentCount.coerceIn(1, 360)
            customInstallmentText = installmentCount.toString()
            wasPopulatedByAi = true
        }
    }

    val speechRecognizerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val spokenText = matches?.firstOrNull()
            if (!spokenText.isNullOrBlank()) {
                naturalInput = spokenText
                onAnalyzeText(spokenText)
            }
        }
    }

    val cameraPreviewLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap: Bitmap? ->
        if (bitmap != null) {
            onAnalyzeReceiptBitmap(bitmap)
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                val bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    val source = ImageDecoder.createSource(context.contentResolver, uri)
                    ImageDecoder.decodeBitmap(source)
                } else {
                    @Suppress("DEPRECATION")
                    MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
                }
                onAnalyzeReceiptBitmap(bitmap)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Indicador explícito da Conta de Destino (Pessoal vs. Casal)
        val destinationAccent = if (isCoupleMode) Color(0xFFEC4899) else MaterialTheme.colorScheme.primary
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = destinationAccent.copy(alpha = 0.12f),
            border = BorderStroke(1.dp, destinationAccent.copy(alpha = 0.4f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (isCoupleMode) Icons.Default.Favorite else Icons.Default.Person,
                    contentDescription = null,
                    tint = destinationAccent,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = if (isCoupleMode) {
                        "Lançando na Conta Conjunta ($sharedSpaceId) • separado da Pessoal"
                    } else {
                        "Lançando na Conta Pessoal • exclusivo seu"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = destinationAccent
                )
            }
        }

        // Bloco 1: Entrada Inteligente com Gemini IA
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = AiPurple
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Lançamento Mágico com Gemini IA",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    text = "Digite sua frase, fale no microfone ou fotografe a conta/comprovante para preencher os seletores automaticamente.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                FinancIATextField(
                    value = naturalInput,
                    onValueChange = { naturalInput = it },
                    label = "Descreva seu gasto ou receita",
                    placeholder = "Ex: Conta de água 78,50 / Financiamento 18000 em 48x",
                    leadingIcon = Icons.Default.AutoAwesome,
                    singleLine = false,
                    maxLines = 3
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val samples = listOf(
                        "Conta de Água deste mês 84,90",
                        "Renegociação cartão 2400 em 24x",
                        "Gastei 45 no mercado no Pix",
                        "Recebi 3500 de salário"
                    )
                    samples.forEach { sample ->
                        AssistChip(
                            onClick = {
                                naturalInput = sample
                                onAnalyzeText(sample)
                            },
                            label = { Text(sample, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                FinancIAPrimaryButton(
                    text = if (isProcessingAi) "Interpretando com Gemini IA..." else "Interpretar Frase com IA",
                    onClick = { onAnalyzeText(naturalInput) },
                    icon = Icons.Default.AutoAwesome,
                    enabled = !isProcessingAi && naturalInput.isNotBlank(),
                    isAiStyle = true
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FinancIASecondaryButton(
                        text = "Voz",
                        icon = Icons.Default.Mic,
                        enabled = !isProcessingAi,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            runCatching {
                                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                    putExtra(
                                        RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                                        RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                                    )
                                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, "pt-BR")
                                    putExtra(RecognizerIntent.EXTRA_PROMPT, "Fale seu gasto ou receita...")
                                }
                                speechRecognizerLauncher.launch(intent)
                            }
                        }
                    )

                    FinancIASecondaryButton(
                        text = "Câmera",
                        icon = Icons.Default.CameraAlt,
                        enabled = !isProcessingAi,
                        modifier = Modifier.weight(1f),
                        onClick = { cameraPreviewLauncher.launch() }
                    )

                    FinancIASecondaryButton(
                        text = "Galeria",
                        icon = Icons.Default.Image,
                        enabled = !isProcessingAi,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    )
                }

                FinancIASecondaryButton(
                    text = "Colar Código de Boleto (FEBRABAN Offline)",
                    icon = Icons.Default.QrCodeScanner,
                    enabled = !isProcessingAi,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        val clipText = clipboard?.primaryClip?.getItemAt(0)?.text?.toString().orEmpty()
                        if (clipText.isNotBlank() && applyParsedBoleto(clipText)) {
                            Toast.makeText(
                                context,
                                "Boleto lido da área de transferência com sucesso!",
                                Toast.LENGTH_SHORT
                            ).show()
                        } else {
                            boletoInputText = clipText
                            showBoletoDialog = true
                        }
                    }
                )

                if (!aiStatusMessage.isNullOrBlank()) {
                    Text(
                        text = aiStatusMessage,
                        style = MaterialTheme.typography.labelMedium,
                        color = AiPurple,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        // Bloco 2: Formulário com Caixas de Seleção Dropdown + DatePicker + Contas/Bancos
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "Dados do Lançamento",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                if (frequentTemplates.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "⚡ Repetir gasto frequente (${if (isCoupleMode) "Conta Conjunta" else "Pessoal"})",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            frequentTemplates.forEach { tpl ->
                                val amtLabel = if (tpl.amount % 1.0 == 0.0) {
                                    "R$ ${tpl.amount.toInt()}"
                                } else {
                                    "R$ ${String.format(Locale("pt", "BR"), "%.2f", tpl.amount)}"
                                }
                                AssistChip(
                                    onClick = {
                                        title = tpl.title
                                        amountDigits = CurrencyInputFormatter.digitsFromDouble(tpl.amount)
                                        isIncome = false
                                        selectedCategory = tpl.category
                                        selectedPayment = tpl.paymentMethod
                                        selectedAccount = AccountScopeResolver.sanitizeAccountForMode(
                                            tpl.accountName,
                                            isCoupleMode
                                        )
                                        userManuallyPickedCategory = true
                                        isCategoryAutoDetected = false
                                    },
                                    label = {
                                        Text(
                                            text = "${tpl.title} • $amtLabel",
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                )
                            }
                        }
                    }
                }

                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = !isIncome,
                        onClick = { isIncome = false },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        icon = { Icon(Icons.Default.ArrowDownward, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    ) {
                        Text("Despesa (-)", fontWeight = FontWeight.Bold)
                    }
                    SegmentedButton(
                        selected = isIncome,
                        onClick = {
                            isIncome = true
                            if (!userTouchedRecurringIncome && selectedCategory == TransactionCategory.SALARIO.label) {
                                isRecurringIncome = true
                            }
                        },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        icon = { Icon(Icons.Default.ArrowUpward, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    ) {
                        Text("Receita (+)", fontWeight = FontWeight.Bold)
                    }
                }

                FinancIATextField(
                    value = title,
                    onValueChange = { newTitle ->
                        title = newTitle
                        if (!userManuallyPickedCategory && newTitle.trim().length >= 3) {
                            val detected = SmartEntryParser.detectCategory(newTitle)
                            if (detected != TransactionCategory.OUTROS) {
                                selectedCategory = detected.label
                                selectedNature = detected.defaultNature
                                isCategoryAutoDetected = true
                                if (detected.isIncomeDefault) isIncome = true
                            }
                        }
                    },
                    label = "Produto / Descrição do Lançamento",
                    placeholder = "Ex: Fone de ouvido, Almoço, Conta de Água",
                    leadingIcon = Icons.Default.Description,
                    trailingContent = if (title.length >= 3) {
                        {
                            TextButton(
                                onClick = {
                                    onAutoCategorize(title) { suggested ->
                                        selectedCategory = suggested.label
                                        selectedNature = suggested.defaultNature
                                        userManuallyPickedCategory = false
                                        isCategoryAutoDetected = true
                                        if (suggested.isIncomeDefault) isIncome = true
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = "Auto-categorizar",
                                    tint = AiPurple,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("IA", color = AiPurple, fontWeight = FontWeight.Bold)
                            }
                        }
                    } else null
                )

                // Valor + Data (DatePicker que abre o Calendário)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FinancIACurrencyField(
                        valueDigits = amountDigits,
                        onValueDigitsChange = { amountDigits = it },
                        label = when {
                            !isIncome && installmentCount > 1 && installmentAmountMode == InstallmentAmountMode.PER_INSTALLMENT ->
                                "Valor da Parcela"
                            !isIncome && installmentCount > 1 ->
                                "Valor Total (${installmentCount}x)"
                            else -> "Valor"
                        },
                        modifier = Modifier.weight(1.1f)
                    )

                    FinancIADatePickerField(
                        label = "Data",
                        selectedTimestamp = selectedTimestamp,
                        onDateSelected = { selectedTimestamp = it },
                        modifier = Modifier.weight(0.9f)
                    )
                }

                // Mini-Calculadora Rápida no Campo de Valor (Divisão de conta, soma rápida e limpar)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val currentVal = CurrencyInputFormatter.doubleFromDigits(amountDigits)

                    AssistChip(
                        onClick = {
                            if (currentVal > 0) {
                                amountDigits = CurrencyInputFormatter.digitsFromDouble(currentVal / 2.0)
                            }
                        },
                        label = {
                            Text(
                                text = if (isCoupleMode) "÷ 2 (Conjunta)" else "÷ 2",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    )

                    AssistChip(
                        onClick = {
                            if (currentVal > 0) {
                                amountDigits = CurrencyInputFormatter.digitsFromDouble(currentVal / 3.0)
                            }
                        },
                        label = { Text("÷ 3", style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false) }
                    )

                    AssistChip(
                        onClick = {
                            amountDigits = CurrencyInputFormatter.digitsFromDouble(currentVal + 10.0)
                        },
                        label = { Text("+ R$ 10", style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false) }
                    )

                    AssistChip(
                        onClick = {
                            amountDigits = CurrencyInputFormatter.digitsFromDouble(currentVal + 50.0)
                        },
                        label = { Text("+ R$ 50", style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false) }
                    )

                    AssistChip(
                        onClick = {
                            amountDigits = CurrencyInputFormatter.digitsFromDouble(currentVal + 100.0)
                        },
                        label = { Text("+ R$ 100", style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false) }
                    )

                    if (amountDigits.isNotBlank()) {
                        AssistChip(
                            onClick = { amountDigits = "" },
                            label = { Text("Limpar ✕", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.error, maxLines = 1, softWrap = false) }
                        )
                    }
                }

                // Dropdown 1: Categoria + Dropdown 2: Conta / Banco (Nubank, Inter, Itaú...)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FinancIADropdownField(
                        label = if (isCategoryAutoDetected) "Categoria (Auto ✨)" else "Categoria",
                        selectedValue = selectedCategory,
                        options = categoryOptions,
                        onOptionSelected = { chosen ->
                            selectedCategory = chosen
                            userManuallyPickedCategory = true
                            isCategoryAutoDetected = false
                            val catEnum = TransactionCategory.fromLabelOrName(chosen)
                            selectedNature = catEnum.defaultNature
                            if (isIncome && !userTouchedRecurringIncome && catEnum == TransactionCategory.SALARIO) {
                                isRecurringIncome = true
                            }
                        },
                        optionIconProvider = { CategoryIconMapper.getIcon(it) },
                        optionColorProvider = { Color(TransactionCategory.fromLabelOrName(it).colorHex) },
                        modifier = Modifier.weight(1.1f)
                    )

                    val isCreditCardPayment = !isIncome && selectedPayment.equals("Cartão de Crédito", ignoreCase = true)
                    FinancIADropdownField(
                        label = if (isCreditCardPayment && creditCards.isNotEmpty()) "Cartão de Crédito" else "Conta / Banco",
                        selectedValue = selectedAccount,
                        options = if (isCreditCardPayment && creditCards.isNotEmpty()) {
                            (creditCards.map { it.name } + bankAccountOptions).distinct()
                        } else {
                            bankAccountOptions
                        },
                        leadingIcon = if (isCreditCardPayment) Icons.Default.CreditCard else Icons.Default.AccountBalance,
                        onOptionSelected = { selectedAccount = it },
                        modifier = Modifier.weight(0.9f)
                    )
                }

                if (isIncome) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = IncomeGreen.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, IncomeGreen.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "🔄 Repetir todo mês (Salário / Renda Fixa)",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = IncomeGreen
                                )
                                Text(
                                    text = if (isRecurringIncome) {
                                        "Aparecerá automaticamente nos próximos meses para projetar seu saldo real!"
                                    } else {
                                        "Receita única lançada apenas nesta data"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Switch(
                                checked = isRecurringIncome,
                                onCheckedChange = {
                                    userTouchedRecurringIncome = true
                                    isRecurringIncome = it
                                }
                            )
                        }
                    }
                } else {
                    FinancIADropdownField(
                        label = "Tipo de Despesa (Fixa, Variável ou Empréstimo)",
                        selectedValue = selectedNature.label,
                        options = natureOptions,
                        leadingIcon = Icons.Default.Layers,
                        onOptionSelected = { chosenLabel ->
                            val found = ExpenseNature.entries.firstOrNull { it.label == chosenLabel }
                                ?: ExpenseNature.VARIABLE
                            selectedNature = found
                            if (found == ExpenseNature.DEBT &&
                                selectedCategory != TransactionCategory.EMPRESTIMOS.label &&
                                selectedCategory != TransactionCategory.RENEGOCIACAO.label
                            ) {
                                selectedCategory = TransactionCategory.EMPRESTIMOS.label
                            }
                        }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FinancIADropdownField(
                        label = "Forma de Pagamento",
                        selectedValue = selectedPayment,
                        options = paymentMethods,
                        leadingIcon = Icons.Default.Payment,
                        onOptionSelected = { chosenPayment ->
                            selectedPayment = chosenPayment
                            if (chosenPayment.equals("Cartão de Crédito", ignoreCase = true) && creditCards.isNotEmpty()) {
                                CreditCardInvoiceCalculator.findMatchingCardName(selectedAccount, creditCards)
                                    ?.let { selectedAccount = it }
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )

                    if (!isIncome) {
                        val currentInstLabel = when {
                            isCustomInstallment -> "Personalizado (${installmentCount}x)"
                            installmentCount == 1 -> "À vista (1x)"
                            else -> "${installmentCount}x parcelas"
                        }
                        FinancIADropdownField(
                            label = "Parcelamento",
                            selectedValue = currentInstLabel,
                            options = installmentDropdownOptions,
                            leadingIcon = Icons.Default.CalendarViewMonth,
                            onOptionSelected = { option ->
                                if (option.startsWith("Personalizado")) {
                                    isCustomInstallment = true
                                } else {
                                    isCustomInstallment = false
                                    val digits = Regex("""(\d+)""").find(option)?.value?.toIntOrNull() ?: 1
                                    installmentCount = digits.coerceIn(1, 360)
                                    customInstallmentText = installmentCount.toString()
                                    if (installmentCount > 1 && selectedNature != ExpenseNature.DEBT) {
                                        selectedPayment = "Cartão de Crédito"
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                if (!isIncome && isCustomInstallment) {
                    FinancIATextField(
                        value = customInstallmentText,
                        onValueChange = {
                            customInstallmentText = it.filter { ch -> ch.isDigit() }.take(3)
                            val parsed = customInstallmentText.toIntOrNull()?.coerceIn(1, 360)
                            if (parsed != null) installmentCount = parsed
                        },
                        label = "Digite o número exato de parcelas (1 a 360)",
                        leadingIcon = Icons.Default.CalendarViewMonth,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                }

                // Sugestão inteligente de próxima fatura quando a compra passa do dia de fechamento do cartão
                val matchedCreditCard = remember(isIncome, selectedPayment, selectedAccount, creditCards) {
                    if (!isIncome && selectedPayment.equals("Cartão de Crédito", ignoreCase = true)) {
                        creditCards.firstOrNull { it.name.equals(selectedAccount, ignoreCase = true) }
                    } else null
                }
                if (matchedCreditCard != null &&
                    InstallmentSeriesHelper.shouldSuggestNextInvoiceMonth(selectedTimestamp, matchedCreditCard.closingDay)
                ) {
                    val nextInvoiceTs = InstallmentSeriesHelper.nextInvoiceMonthTimestamp(selectedTimestamp)
                    val nextMonthLabel = InstallmentSeriesHelper.shortMonthYearLabel(nextInvoiceTs)
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = AiPurple.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, AiPurple.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "💳 Fatura de ${matchedCreditCard.name} fecha dia ${matchedCreditCard.closingDay}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = AiPurple
                                )
                                Text(
                                    text = "Como a data já passou do fechamento, esta compra entra em $nextMonthLabel.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            AssistChip(
                                onClick = { selectedTimestamp = nextInvoiceTs },
                                label = {
                                    Text(
                                        text = "Ir p/ $nextMonthLabel",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            )
                        }
                    }
                }

                // Seletor de Modo de Valor para Parcelamentos (Valor Total vs. Valor da Parcela + Parcela Atual)
                val parsedEnteredAmount = CurrencyInputFormatter.doubleFromDigits(amountDigits)
                val parsedStartIndex = (startInstallmentText.toIntOrNull() ?: 1).coerceIn(1, installmentCount.coerceAtLeast(1))
                val installmentPlan = remember(parsedEnteredAmount, installmentCount, installmentAmountMode, parsedStartIndex) {
                    InstallmentPlanCalculator.calculate(
                        enteredAmount = parsedEnteredAmount,
                        totalInstallments = installmentCount,
                        mode = installmentAmountMode,
                        startInstallmentIndex = parsedStartIndex
                    )
                }

                if (!isIncome && installmentCount > 1) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "O valor digitado acima corresponde ao:",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FinancIASegmentedFilter(
                            options = InstallmentAmountMode.entries.map { it.label },
                            selectedOption = installmentAmountMode.label,
                            onOptionSelected = { chosenLabel ->
                                installmentAmountMode = InstallmentAmountMode.entries.firstOrNull {
                                    it.label == chosenLabel
                                } ?: InstallmentAmountMode.TOTAL_AMOUNT
                            },
                            modifier = Modifier.fillMaxWidth()
                        )

                        FinancIATextField(
                            value = startInstallmentText,
                            onValueChange = { startInstallmentText = it.filter { ch -> ch.isDigit() }.take(3) },
                            label = "Começar da parcela nº (1 a $installmentCount — ex: já paga 1 a 3, digite 4)",
                            leadingIcon = Icons.Default.CalendarViewMonth,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                        )

                        if (parsedEnteredAmount > 0.0) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    val rangeLabel = if (installmentPlan.startInstallmentIndex > 1) {
                                        "${installmentPlan.startInstallmentIndex}/${installmentPlan.totalInstallments} até ${installmentPlan.totalInstallments}/${installmentPlan.totalInstallments}"
                                    } else {
                                        "1/${installmentPlan.totalInstallments} até ${installmentPlan.totalInstallments}/${installmentPlan.totalInstallments}"
                                    }
                                    Text(
                                        text = "📅 Serão lançadas ${installmentPlan.installmentsToCreate}x de ${brlFormatter.format(installmentPlan.perInstallmentAmount)} ($rangeLabel)",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = if (installmentPlan.startInstallmentIndex > 1) {
                                            "Restante a lançar: ${brlFormatter.format(installmentPlan.totalRemainingToCreate)} • Total ${installmentPlan.totalInstallments}x: ${brlFormatter.format(installmentPlan.totalContractAmount)}"
                                        } else {
                                            "Valor total da compra (${installmentPlan.totalInstallments}x): ${brlFormatter.format(installmentPlan.totalContractAmount)}"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                FinancIATextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = "Observações (opcional)",
                    leadingIcon = Icons.Default.Description,
                    singleLine = false,
                    maxLines = 2
                )

                Spacer(modifier = Modifier.height(4.dp))

                val amountToSubmit = if (!isIncome && installmentCount > 1) {
                    installmentPlan.totalContractAmount
                } else {
                    parsedEnteredAmount
                }
                FinancIAPrimaryButton(
                    text = if (!isIncome && installmentCount > 1) {
                        "Salvar ${installmentPlan.installmentsToCreate} Parcela(s) (${brlFormatter.format(installmentPlan.perInstallmentAmount)}/mês)"
                    } else {
                        "Confirmar e Salvar Lançamento"
                    },
                    icon = Icons.Default.Check,
                    enabled = title.isNotBlank() && parsedEnteredAmount > 0.0,
                    onClick = {
                        onSaveTransaction(
                            title,
                            amountToSubmit,
                            isIncome,
                            selectedCategory,
                            selectedPayment,
                            selectedAccount,
                            selectedTimestamp,
                            notes,
                            wasPopulatedByAi,
                            if (isIncome) isRecurringIncome else (selectedNature == ExpenseNature.FIXED && installmentCount == 1),
                            if (isIncome) 1 else installmentCount,
                            if (isIncome || installmentCount <= 1) 1 else installmentPlan.startInstallmentIndex,
                            if (isIncome && isRecurringIncome) ExpenseNature.FIXED.name else selectedNature.name
                        )
                        onTransactionSavedNavigateHome()
                    }
                )
            }
        }
    }
}
