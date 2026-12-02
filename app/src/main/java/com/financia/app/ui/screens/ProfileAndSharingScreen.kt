package com.financia.app.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.financia.app.core.export.CsvReportExporter
import com.financia.app.core.export.PdfReportExporter
import com.financia.app.core.notifications.BankNotificationService
import com.financia.app.core.util.AccountScopeResolver
import com.financia.app.core.util.AnnualSummary
import com.financia.app.core.util.AnnualSummaryCalculator
import com.financia.app.core.util.CoupleSettlementCalculator
import com.financia.app.core.util.DashboardVisibilityConfig
import com.financia.app.core.util.SettlementDirection
import com.financia.app.data.model.AchievementBadge
import com.financia.app.data.model.AppCurrency
import com.financia.app.data.model.AppLanguage
import com.financia.app.data.model.BankAccountOption
import com.financia.app.data.model.CoupleSplitConfig
import com.financia.app.data.model.CoupleSplitMode
import com.financia.app.data.model.FinancialTransaction
import com.financia.app.data.model.FixedBillTemplate
import com.financia.app.data.model.LoanContract
import com.financia.app.data.model.UserProfileConfig
import com.financia.app.ui.components.FinancIADropdownField
import com.financia.app.ui.components.FinancIAPrimaryButton
import com.financia.app.ui.components.FinancIASecondaryButton
import com.financia.app.ui.components.FinancIASegmentedFilter
import com.financia.app.ui.components.FinancIATextField
import com.financia.app.ui.theme.AiPurple
import com.financia.app.ui.theme.AppThemeMode
import com.financia.app.core.util.SecureCodeGenerator
import com.financia.app.ui.theme.EmeraldDark
import com.financia.app.ui.theme.EmeraldPrimary
import com.financia.app.ui.theme.IncomeGreen
import java.text.DateFormatSymbols
import java.text.NumberFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileAndSharingScreen(
    profileConfig: UserProfileConfig,
    monthTransactions: List<FinancialTransaction>,
    fixedBills: List<FixedBillTemplate> = emptyList(),
    loans: List<LoanContract> = emptyList(),
    selectedMonth: Int = Calendar.getInstance().get(Calendar.MONTH),
    selectedYear: Int = Calendar.getInstance().get(Calendar.YEAR),
    annualSummary: AnnualSummary = AnnualSummaryCalculator.calculate(emptyList(), selectedYear),
    coupleSplitConfig: CoupleSplitConfig = CoupleSplitConfig(),
    achievements: List<AchievementBadge>,
    activeCustomAccounts: List<String> = emptyList(),
    activeCustomCategories: List<String> = emptyList(),
    isViewingSharedSpace: Boolean,
    isPrivacyMode: Boolean,
    isBiometricEnabled: Boolean,
    themeMode: AppThemeMode,
    dashboardVisibility: DashboardVisibilityConfig = DashboardVisibilityConfig(),
    onUpdateDashboardVisibility: (DashboardVisibilityConfig) -> Unit = {},
    onSaveProfile: (UserProfileConfig) -> Unit,
    onSaveCoupleSplitConfig: (CoupleSplitConfig) -> Unit = {},
    onSaveCustomAccounts: (List<String>) -> Unit = {},
    onSaveCustomCategories: (List<String>) -> Unit = {},
    onCreateOrJoinSharedSpace: (String, String) -> Unit,
    onLeaveSharedSpace: () -> Unit,
    onToggleSharedSpaceView: () -> Unit,
    onSetSharedCoupleView: (Boolean) -> Unit = {},
    onTogglePrivacyMode: () -> Unit,
    onToggleBiometric: () -> Unit,
    onCycleThemeMode: () -> Unit,
    onSetThemeMode: (AppThemeMode) -> Unit = {},
    onImportStatement: (Uri, String, (Int) -> Unit) -> Unit = { _, _, _ -> },
    onRunCoupleAiMeeting: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val currency = remember(profileConfig.currencyCode) {
        AppCurrency.fromCode(profileConfig.currencyCode)
    }
    val currencyFormatter = remember(currency) {
        NumberFormat.getCurrencyInstance(currency.locale)
    }
    val currentMonthLabel = remember(selectedMonth, selectedYear) {
        val monthName = DateFormatSymbols(Locale("pt", "BR")).months.getOrNull(selectedMonth)
            ?.replaceFirstChar { it.titlecase(Locale("pt", "BR")) } ?: ""
        "$monthName $selectedYear"
    }

    val isCoupleMode = isViewingSharedSpace && profileConfig.sharedSpaceId.isNotBlank()
    val activeAccountModeLabel = if (isCoupleMode) {
        "Conta Casal (${profileConfig.sharedSpaceId})"
    } else {
        "Conta Pessoal"
    }

    var showImportStatementDialog by remember { mutableStateOf(false) }
    var importAccountName by remember(isCoupleMode) {
        mutableStateOf(
            if (isCoupleMode) BankAccountOption.CONTA_CASAL.label else BankAccountOption.NUBANK.label
        )
    }
    val statementFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            onImportStatement(uri, importAccountName) { count ->
                Toast.makeText(
                    context,
                    "Importados $count lançamentos para $importAccountName ($activeAccountModeLabel)!",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    if (showImportStatementDialog) {
        val importAccountOptions = remember(isCoupleMode, activeCustomAccounts) {
            AccountScopeResolver.availableAccountsForMode(
                isCoupleMode = isCoupleMode,
                customAccounts = activeCustomAccounts
            )
        }
        AlertDialog(
            onDismissRequest = { showImportStatementDialog = false },
            title = { Text("Importar Extrato ($activeAccountModeLabel)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Os lançamentos do arquivo .CSV ou .OFX serão salvos exclusivamente na $activeAccountModeLabel, sem misturar com a outra conta.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    FinancIADropdownField(
                        label = "Conta / Banco do Extrato",
                        selectedValue = importAccountName,
                        options = importAccountOptions,
                        onOptionSelected = { importAccountName = it }
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showImportStatementDialog = false
                        statementFileLauncher.launch(arrayOf("*/*"))
                    }
                ) {
                    Text("Escolher Arquivo CSV / OFX")
                }
            },
            dismissButton = {
                TextButton(onClick = { showImportStatementDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }

    var displayName by remember(profileConfig.displayName) { mutableStateOf(profileConfig.displayName) }
    var selectedLanguageLabel by remember(profileConfig.languageCode) {
        mutableStateOf(AppLanguage.fromCode(profileConfig.languageCode).let { "${it.flagEmoji} ${it.label}" })
    }
    var selectedCurrencyLabel by remember(profileConfig.currencyCode) {
        mutableStateOf(AppCurrency.fromCode(profileConfig.currencyCode).label)
    }
    val effectiveOwnerIncome = if (coupleSplitConfig.ownerIncome > 0.0) coupleSplitConfig.ownerIncome else profileConfig.baseSalary
    val effectivePartnerIncome = if (coupleSplitConfig.partnerIncome > 0.0) coupleSplitConfig.partnerIncome else profileConfig.partnerSalary
    val effectiveSplitMode = if (isCoupleMode && coupleSplitConfig.splitMode.isNotBlank()) {
        coupleSplitConfig.splitMode
    } else {
        profileConfig.coupleSplitMode
    }

    var baseSalaryText by remember(effectiveOwnerIncome) {
        mutableStateOf(if (effectiveOwnerIncome > 0) effectiveOwnerIncome.toString() else "")
    }
    var partnerSalaryText by remember(effectivePartnerIncome) {
        mutableStateOf(if (effectivePartnerIncome > 0) effectivePartnerIncome.toString() else "")
    }
    var payDayText by remember(profileConfig.payDay) {
        mutableStateOf(profileConfig.payDay.toString())
    }
    var selectedSplitOption by remember(effectiveSplitMode) {
        val isProp = effectiveSplitMode == CoupleSplitMode.PROPORTIONAL.name
        mutableStateOf(if (isProp) "Proporcional" else "50% / 50%")
    }

    var inviteCodeInput by remember(profileConfig.sharedSpaceId) {
        mutableStateOf(profileConfig.sharedSpaceId)
    }
    var newCustomAccountInput by remember { mutableStateOf("") }
    var newCustomCategoryInput by remember { mutableStateOf("") }

    LaunchedEffect(profileConfig) {
        displayName = profileConfig.displayName
        inviteCodeInput = profileConfig.sharedSpaceId
    }

    val isNotificationAccessEnabled = remember(monthTransactions) {
        BankNotificationService.isNotificationListenerEnabled(context)
    }

    // Cálculo Automático de Divisão de Despesas do Casal (50/50 vs. Proporcional à Renda)
    // Calculado EXCLUSIVAMENTE quando o Modo Casal estiver ativo — nunca usa despesas pessoais!
    val totalMonthExpenses = remember(monthTransactions, isCoupleMode) {
        if (isCoupleMode) monthTransactions.filter { !it.isIncome }.sumOf { it.amount } else 0.0
    }
    val expensesByAuthor = remember(monthTransactions, isCoupleMode) {
        if (!isCoupleMode) {
            emptyMap()
        } else {
            monthTransactions
                .filter { !it.isIncome }
                .groupBy { it.authorName.ifBlank { profileConfig.displayName } }
                .mapValues { (_, list) -> list.sumOf { it.amount } }
        }
    }

    val mySalary = baseSalaryText.replace(",", ".").toDoubleOrNull() ?: effectiveOwnerIncome
    val partnerSalary = partnerSalaryText.replace(",", ".").toDoubleOrNull() ?: effectivePartnerIncome
    val totalHouseholdSalary = mySalary + partnerSalary

    val myShareFraction = remember(selectedSplitOption, mySalary, partnerSalary) {
        if (selectedSplitOption == "Proporcional" && totalHouseholdSalary > 0.0) {
            (mySalary / totalHouseholdSalary).toFloat().coerceIn(0.05f, 0.95f)
        } else {
            0.5f
        }
    }
    val partnerShareFraction = 1f - myShareFraction

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // =========================================================================
        // 1. CARTÃO PRINCIPAL DO PERFIL DO USUÁRIO
        // =========================================================================
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.linearGradient(colors = listOf(EmeraldPrimary, EmeraldDark)))
                        .padding(20.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val initial = displayName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "A"
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = initial,
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                        }
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = displayName.ifBlank { "Usuário FinancIA" },
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            if (profileConfig.email.isNotBlank()) {
                                Text(
                                    text = profileConfig.email,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = if (isCoupleMode) {
                                    "💑 Conta Casal Ativa • ${profileConfig.sharedSpaceId}"
                                } else {
                                    "👤 Conta Pessoal Ativa • ${AppLanguage.fromCode(profileConfig.languageCode).flagEmoji} ${profileConfig.currencyCode}"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFA7F3D0)
                            )
                        }
                    }
                }
            }
        }

        // =========================================================================
        // 2. MODO CASAL / FAMÍLIA COMPARTILHADO EM TEMPO REAL
        // =========================================================================
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Favorite,
                            contentDescription = null,
                            tint = Color(0xFFEC4899)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Modo Casal & Família (Compartilhamento)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Text(
                        text = "Conecte dois ou mais celulares ao mesmo espaço financeiro! Basta gerar um código abaixo e enviar para seu parceiro(a) colar no aplicativo dele(a). Todos os gastos, contas fixas (água/luz) e empréstimos sincronizam na hora!",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (profileConfig.sharedSpaceId.isNotBlank()) {
                        // Painel quando o Casal já está conectado
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = Color(0xFFEC4899).copy(alpha = 0.12f)
                            ),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, Color(0xFFEC4899).copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Código do Casal Conectado",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = profileConfig.sharedSpaceId,
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color(0xFFEC4899),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    FinancIASecondaryButton(
                                        text = "Convidar WhatsApp",
                                        icon = Icons.Default.Share,
                                        modifier = Modifier.weight(1f),
                                        onClick = {
                                            val msg = "Amor, criei nosso espaço financeiro compartilhado no FinancIA! 💑\n\n1. Baixe o app: https://github.com/AlissonJr98/FinancIA/releases/latest/download/FinancIA.apk\n2. Vá na aba 'Perfil' e digite nosso código: *${profileConfig.sharedSpaceId}*"
                                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_TEXT, msg)
                                            }
                                            context.startActivity(
                                                Intent.createChooser(sendIntent, "Convidar parceiro(a) no WhatsApp").apply {
                                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                }
                                             )
                                        }
                                    )

                                    OutlinedButton(
                                        onClick = onLeaveSharedSpace,
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier.heightIn(min = 48.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                                    ) {
                                        Text(
                                            text = "Desconectar",
                                            color = MaterialTheme.colorScheme.error,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        // Conectar ou Gerar Novo Código de Casal
                        FinancIATextField(
                            value = inviteCodeInput,
                            onValueChange = { inviteCodeInput = it.uppercase() },
                            label = "Código do Espaço do Casal (ex: CASAL-7K9M-X2P4)",
                            leadingIcon = Icons.Default.GroupAdd
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FinancIASecondaryButton(
                                text = "Novo Código",
                                icon = Icons.Default.AutoAwesome,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    val newCode = SecureCodeGenerator.generatePairingCode()
                                    inviteCodeInput = newCode
                                    onCreateOrJoinSharedSpace(newCode, "")
                                    Toast.makeText(context, "Espaço $newCode criado e ativado!", Toast.LENGTH_SHORT).show()
                                }
                            )

                            FinancIAPrimaryButton(
                                text = "Conectar",
                                icon = Icons.Default.Check,
                                enabled = inviteCodeInput.trim().length >= 4,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    onCreateOrJoinSharedSpace(inviteCodeInput.trim(), "")
                                    Toast.makeText(context, "Conectado ao espaço ${inviteCodeInput.trim()}!", Toast.LENGTH_SHORT).show()
                                }
                            )
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                    // Divisão Justa das Contas do Casal (EXCLUSIVO do Modo Casal — nunca usa dados pessoais!)
                    if (isCoupleMode) {
                        Text(
                            text = "Calculadora de Divisão Justa do Casal",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            text = "Regra de Divisão das Despesas da Conta Casal",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        FinancIASegmentedFilter(
                            options = listOf("50% / 50%", "Proporcional"),
                            selectedOption = selectedSplitOption,
                            onOptionSelected = { selectedSplitOption = it },
                            modifier = Modifier.fillMaxWidth()
                        )

                        Text(
                            text = if (selectedSplitOption == "Proporcional")
                                "💡 Proporcional: contribuição baseada na renda de cada um."
                            else
                                "💡 50% / 50%: todas as despesas da Conta Casal são divididas igualmente ao meio.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FinancIATextField(
                                value = baseSalaryText,
                                onValueChange = { baseSalaryText = it },
                                label = "Minha Renda",
                                prefixText = "${currency.symbol} ",
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f)
                            )
                            FinancIATextField(
                                value = partnerSalaryText,
                                onValueChange = { partnerSalaryText = it },
                                label = "Renda Parceiro(a)",
                                prefixText = "${currency.symbol} ",
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f)
                            )
                        }

                        FinancIASecondaryButton(
                            text = "Sincronizar Regra & Rendas do Casal",
                            icon = Icons.Default.Check,
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                val chosenSplit = if (selectedSplitOption == "Proporcional") {
                                    CoupleSplitMode.PROPORTIONAL.name
                                } else {
                                    CoupleSplitMode.FIFTY_FIFTY.name
                                }
                                val parsedOwner = baseSalaryText.replace(",", ".").toDoubleOrNull() ?: 0.0
                                val parsedPartner = partnerSalaryText.replace(",", ".").toDoubleOrNull() ?: 0.0
                                onSaveCoupleSplitConfig(
                                    CoupleSplitConfig(
                                        splitMode = chosenSplit,
                                        ownerIncome = parsedOwner,
                                        partnerIncome = parsedPartner
                                    )
                                )
                                Toast.makeText(
                                    context,
                                    "Regra de divisão e rendas sincronizadas para o casal!",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        )

                        if (totalMonthExpenses > 0.0) {
                            val myTargetContribution = totalMonthExpenses * myShareFraction
                            val partnerTargetContribution = totalMonthExpenses * partnerShareFraction
                            val myPct = (myShareFraction * 100).toInt()
                            val partnerPct = 100 - myPct

                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "Total de Despesas do Casal no Mês: ${currencyFormatter.format(totalMonthExpenses)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Surface(
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(10.dp),
                                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                                        ) {
                                            Column(modifier = Modifier.padding(8.dp)) {
                                                Text(
                                                    text = "Sua parte ($myPct%)",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    fontWeight = FontWeight.Medium,
                                                    maxLines = 1
                                                )
                                                Text(
                                                    text = currencyFormatter.format(myTargetContribution),
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }

                                        Surface(
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(10.dp),
                                            color = Color(0xFFEC4899).copy(alpha = 0.1f)
                                        ) {
                                            Column(modifier = Modifier.padding(8.dp)) {
                                                Text(
                                                    text = "Parceiro(a) ($partnerPct%)",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color(0xFFEC4899),
                                                    fontWeight = FontWeight.Medium,
                                                    maxLines = 1
                                                )
                                                Text(
                                                    text = currencyFormatter.format(partnerTargetContribution),
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFFEC4899),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }

                                    if (expensesByAuthor.size >= 1) {
                                        val breakdownText = expensesByAuthor.entries.joinToString("  |  ") { (author, paid) ->
                                            "Pago por $author: ${currencyFormatter.format(paid)}"
                                        }
                                        Text(
                                            text = breakdownText,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )

                                        val myDisplay = displayName.ifBlank { profileConfig.displayName }.ifBlank { "Você" }
                                        val myPaid = expensesByAuthor.entries
                                            .firstOrNull { it.key.equals(myDisplay, ignoreCase = true) }
                                            ?.value ?: 0.0
                                        val partnerEntry = expensesByAuthor.entries
                                            .firstOrNull { !it.key.equals(myDisplay, ignoreCase = true) }
                                        val partnerPaid = (totalMonthExpenses - myPaid).coerceAtLeast(0.0)
                                        val partnerDisplay = partnerEntry?.key ?: "Parceiro(a)"

                                        val settlement = CoupleSettlementCalculator.calculate(
                                            totalMonthExpenses = totalMonthExpenses,
                                            myShareFraction = myShareFraction,
                                            myPaidAmount = myPaid,
                                            partnerPaidAmount = partnerPaid,
                                            myName = myDisplay,
                                            partnerName = partnerDisplay,
                                            locale = currency.locale
                                        )

                                        val settlementColor = when (settlement.direction) {
                                            SettlementDirection.BALANCED -> IncomeGreen
                                            SettlementDirection.PARTNER_OWES_ME -> MaterialTheme.colorScheme.primary
                                            SettlementDirection.I_OWE_PARTNER -> Color(0xFFEC4899)
                                        }

                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = settlementColor.copy(alpha = 0.14f),
                                            border = BorderStroke(1.dp, settlementColor.copy(alpha = 0.4f)),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(10.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = "⚖️ Acerto Automático do Mês (Casal)",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = settlementColor
                                                )
                                                Text(
                                                    text = settlement.summaryMessage,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = FontWeight.Medium
                                                )
                                                FinancIASecondaryButton(
                                                    text = "Enviar Acerto no WhatsApp",
                                                    icon = Icons.Default.Share,
                                                    modifier = Modifier.fillMaxWidth(),
                                                    onClick = {
                                                        val msg = CoupleSettlementCalculator.buildWhatsAppMessage(
                                                            result = settlement,
                                                            totalMonthExpenses = totalMonthExpenses,
                                                            splitModeLabel = selectedSplitOption,
                                                            locale = currency.locale
                                                        )
                                                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                                            type = "text/plain"
                                                            putExtra(Intent.EXTRA_TEXT, msg)
                                                        }
                                                        context.startActivity(
                                                            Intent.createChooser(sendIntent, "Enviar acerto do casal").apply {
                                                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                            }
                                                        )
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        FinancIAPrimaryButton(
                            text = "Reunião de Casal com Gemini IA",
                            icon = Icons.Default.AutoAwesome,
                            isAiStyle = true,
                            onClick = onRunCoupleAiMeeting
                        )
                    } else {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "🔒 Contas 100% Separadas",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (profileConfig.sharedSpaceId.isNotBlank()) {
                                        "Você está na Conta Pessoal. A Calculadora de Divisão Justa e a Reunião de Casal só aparecem quando você alternar para a Conta Casal, garantindo que seus itens pessoais nunca se misturem."
                                    } else {
                                        "Ao criar ou conectar um código de casal acima, a Conta Casal funcionará de forma 100% independente da sua Conta Pessoal."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (profileConfig.sharedSpaceId.isNotBlank()) {
                                    FinancIASecondaryButton(
                                        text = "Alternar para Conta Casal",
                                        icon = Icons.Default.Favorite,
                                        modifier = Modifier.fillMaxWidth(),
                                        onClick = { onSetSharedCoupleView(true) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // =========================================================================
        // 3. IDIOMAS, MOEDA, DADOS DO PERFIL & DIA DO PAGAMENTO
        // =========================================================================
        item {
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
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Language,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Idioma, Moeda & Dados Pessoais",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    FinancIATextField(
                        value = displayName,
                        onValueChange = { displayName = it },
                        label = "Seu Nome / Apelido (aparece em 'Lançado por...')",
                        leadingIcon = Icons.Default.Person
                    )

                    FinancIADropdownField(
                        label = "Idioma do Aplicativo e da IA (Language)",
                        selectedValue = selectedLanguageLabel,
                        options = AppLanguage.entries.map { "${it.flagEmoji} ${it.label}" },
                        leadingIcon = Icons.Default.Language,
                        onOptionSelected = { selectedLanguageLabel = it }
                    )

                    FinancIADropdownField(
                        label = "Moeda Principal (Currency)",
                        selectedValue = selectedCurrencyLabel,
                        options = AppCurrency.entries.map { it.label },
                        leadingIcon = Icons.Default.Payments,
                        onOptionSelected = { selectedCurrencyLabel = it }
                    )

                    FinancIATextField(
                        value = payDayText,
                        onValueChange = { payDayText = it },
                        label = "Dia do Recebimento do Salário (1 a 31)",
                        leadingIcon = Icons.Default.Payments,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )

                    FinancIAPrimaryButton(
                        text = "Salvar Configurações",
                        icon = Icons.Default.Check,
                        onClick = {
                            val chosenLang = AppLanguage.entries.firstOrNull {
                                selectedLanguageLabel.contains(it.label)
                            } ?: AppLanguage.PT_BR
                            val chosenCurr = AppCurrency.entries.firstOrNull {
                                selectedCurrencyLabel.contains(it.code)
                            } ?: AppCurrency.BRL
                            val chosenSplit = if (selectedSplitOption == "Proporcional") {
                                CoupleSplitMode.PROPORTIONAL
                            } else {
                                CoupleSplitMode.FIFTY_FIFTY
                            }

                            val updated = profileConfig.copy(
                                displayName = displayName.trim().ifBlank { "Alisson" },
                                languageCode = chosenLang.code,
                                currencyCode = chosenCurr.code,
                                baseSalary = baseSalaryText.replace(",", ".").toDoubleOrNull() ?: 0.0,
                                partnerSalary = partnerSalaryText.replace(",", ".").toDoubleOrNull() ?: 0.0,
                                payDay = payDayText.toIntOrNull()?.coerceIn(1, 31) ?: 5,
                                coupleSplitMode = chosenSplit.name
                            )
                            onSaveProfile(updated)
                            Toast.makeText(context, "Perfil e idioma atualizados com sucesso!", Toast.LENGTH_SHORT).show()
                        }
                    )
                }
            }
        }

        // =========================================================================
        // 4. CONTAS BANCÁRIAS E CATEGORIAS PERSONALIZADAS
        // =========================================================================
        item {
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
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.AccountBalance,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isCoupleMode) {
                                "Contas & Categorias da Conta Casal"
                            } else {
                                "Contas & Categorias da Conta Pessoal"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Text(
                        text = if (isCoupleMode) {
                            "Itens salvos aqui aparecem apenas na Conta Casal (não aparecem na sua Conta Pessoal):"
                        } else {
                            "Itens salvos aqui aparecem apenas na sua Conta Pessoal (não aparecem na Conta Casal):"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FinancIATextField(
                            value = newCustomAccountInput,
                            onValueChange = { newCustomAccountInput = it },
                            label = "Nova Conta / Cartão",
                            modifier = Modifier.weight(1f)
                        )
                        FinancIASecondaryButton(
                            text = "Adicionar",
                            icon = Icons.Default.Add,
                            enabled = newCustomAccountInput.isNotBlank(),
                            onClick = {
                                val updatedList = (activeCustomAccounts + newCustomAccountInput.trim()).distinct()
                                onSaveCustomAccounts(updatedList)
                                newCustomAccountInput = ""
                            }
                        )
                    }

                    if (activeCustomAccounts.isNotEmpty()) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            activeCustomAccounts.forEach { acc ->
                                AssistChip(
                                    onClick = {
                                        val next = activeCustomAccounts - acc
                                        onSaveCustomAccounts(next)
                                    },
                                    label = { Text("$acc ✕", style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FinancIATextField(
                            value = newCustomCategoryInput,
                            onValueChange = { newCustomCategoryInput = it },
                            label = "Nova Categoria",
                            modifier = Modifier.weight(1f)
                        )
                        FinancIASecondaryButton(
                            text = "Adicionar",
                            icon = Icons.Default.Add,
                            enabled = newCustomCategoryInput.isNotBlank(),
                            onClick = {
                                val updatedList = (activeCustomCategories + newCustomCategoryInput.trim()).distinct()
                                onSaveCustomCategories(updatedList)
                                newCustomCategoryInput = ""
                            }
                        )
                    }

                    if (activeCustomCategories.isNotEmpty()) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            activeCustomCategories.forEach { cat ->
                                AssistChip(
                                    onClick = {
                                        val next = activeCustomCategories - cat
                                        onSaveCustomCategories(next)
                                    },
                                    label = { Text("$cat ✕", style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // =========================================================================
        // 5. CONQUISTAS & NÍVEL FINANCEIRO (GAMIFICAÇÃO)
        // =========================================================================
        item {
            val unlockedCount = achievements.count { it.isUnlocked }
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
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.EmojiEvents,
                                contentDescription = null,
                                tint = Color(0xFFF59E0B)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Conquistas Financeiras ($unlockedCount/${achievements.size})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    LinearProgressIndicator(
                        progress = {
                            if (achievements.isNotEmpty()) unlockedCount.toFloat() / achievements.size.toFloat()
                            else 0f
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = Color(0xFFF59E0B)
                    )

                    achievements.forEach { badge ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (badge.isUnlocked) IncomeGreen.copy(alpha = 0.12f)
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                                )
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = badge.emoji,
                                style = MaterialTheme.typography.titleLarge
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = badge.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (badge.isUnlocked) IncomeGreen else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = badge.description,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = if (badge.isUnlocked) "Desbloqueada ✅" else "Bloqueada 🔒",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (badge.isUnlocked) IncomeGreen else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // =========================================================================
        // 6. CENTRAL DE CONTROLES RÁPIDOS (SEGURANÇA, TEMA, PRIVACIDADE & BANCOS)
        // =========================================================================
        // =========================================================================
        // 5.5 RELATÓRIOS (PDF / CSV) & IMPORTAÇÃO DE EXTRATO BANCÁRIO
        // =========================================================================
        item {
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
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Relatórios & Extratos ($activeAccountModeLabel)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        text = "Exporte apenas os dados da $activeAccountModeLabel ($currentMonthLabel) em PDF ou CSV, ou importe extratos (.CSV / .OFX) diretamente para ela.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val exportPeriodLabel = "$currentMonthLabel • ${if (isCoupleMode) "Casal" else "Pessoal"}"
                        FinancIASecondaryButton(
                            text = "Exportar PDF",
                            icon = Icons.Default.PictureAsPdf,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                PdfReportExporter.exportAndSharePdf(
                                    context = context,
                                    periodLabel = exportPeriodLabel,
                                    transactions = monthTransactions,
                                    fixedBills = fixedBills,
                                    loans = loans
                                )
                            }
                        )

                        FinancIASecondaryButton(
                            text = "Exportar CSV",
                            icon = Icons.Default.FileDownload,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                CsvReportExporter.exportAndShareCsv(
                                    context = context,
                                    transactions = monthTransactions,
                                    periodLabel = exportPeriodLabel
                                )
                            }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FinancIASecondaryButton(
                            text = "PDF Anual $selectedYear",
                            icon = Icons.Default.PictureAsPdf,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                PdfReportExporter.exportAndShareAnnualPdf(
                                    context = context,
                                    annualSummary = annualSummary,
                                    accountModeLabel = activeAccountModeLabel
                                )
                            }
                        )

                        FinancIASecondaryButton(
                            text = "CSV Anual $selectedYear",
                            icon = Icons.Default.FileDownload,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                CsvReportExporter.exportAndShareAnnualCsv(
                                    context = context,
                                    annualSummary = annualSummary,
                                    accountModeLabel = activeAccountModeLabel
                                )
                            }
                        )
                    }

                    FinancIAPrimaryButton(
                        text = "Importar Extrato (CSV / OFX)",
                        icon = Icons.Default.FileUpload,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { showImportStatementDialog = true }
                    )
                }
            }
        }

        // =========================================================================
        // 5.6 PERSONALIZAR TELA INICIAL (ESCOLHER CARDS VISÍVEIS NO INÍCIO)
        // =========================================================================
        item {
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
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Personalizar Tela Inicial (Início)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Escolha quais blocos aparecem na aba Início para deixá-la limpa e do seu jeito:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    @Composable
                    fun VisibilityToggleRow(
                        label: String,
                        checked: Boolean,
                        onToggle: (Boolean) -> Unit
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.weight(1f)
                            )
                            Switch(checked = checked, onCheckedChange = onToggle)
                        }
                    }

                    VisibilityToggleRow(
                        label = "Cartões de Crédito",
                        checked = dashboardVisibility.showCreditCards,
                        onToggle = { onUpdateDashboardVisibility(dashboardVisibility.copy(showCreditCards = it)) }
                    )
                    VisibilityToggleRow(
                        label = "Calendário de Vencimentos",
                        checked = dashboardVisibility.showCalendar,
                        onToggle = { onUpdateDashboardVisibility(dashboardVisibility.copy(showCalendar = it)) }
                    )
                    VisibilityToggleRow(
                        label = "Caixinhas & Metas de Economia",
                        checked = dashboardVisibility.showSavingsGoals,
                        onToggle = { onUpdateDashboardVisibility(dashboardVisibility.copy(showSavingsGoals = it)) }
                    )
                    VisibilityToggleRow(
                        label = "Projeção dos Próximos 3 Meses",
                        checked = dashboardVisibility.showFutureProjection,
                        onToggle = { onUpdateDashboardVisibility(dashboardVisibility.copy(showFutureProjection = it)) }
                    )
                    VisibilityToggleRow(
                        label = "Lista de Desejos (Wishlist)",
                        checked = dashboardVisibility.showWishlist,
                        onToggle = { onUpdateDashboardVisibility(dashboardVisibility.copy(showWishlist = it)) }
                    )
                    VisibilityToggleRow(
                        label = "Termômetro Fixas vs. Variáveis (50-30-20)",
                        checked = dashboardVisibility.showRule503020,
                        onToggle = { onUpdateDashboardVisibility(dashboardVisibility.copy(showRule503020 = it)) }
                    )
                    VisibilityToggleRow(
                        label = "Gráfico Comparativo (6 Meses)",
                        checked = dashboardVisibility.showSixMonthsChart,
                        onToggle = { onUpdateDashboardVisibility(dashboardVisibility.copy(showSixMonthsChart = it)) }
                    )
                }
            }
        }

        item {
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
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Controles do Sistema & Segurança",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.Fingerprint, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text("Bloqueio por Biometria / Digital", fontWeight = FontWeight.SemiBold)
                                Text("Exigir digital ao abrir o aplicativo", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        Switch(checked = isBiometricEnabled, onCheckedChange = { onToggleBiometric() })
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.VisibilityOff, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text("Modo Privacidade (Ocultar Valores)", fontWeight = FontWeight.SemiBold)
                                Text("Esconder saldos com •••••• na tela inicial", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        Switch(checked = isPrivacyMode, onCheckedChange = { onTogglePrivacyMode() })
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = AiPurple)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text("Captura Automática de Notificações Bancárias", fontWeight = FontWeight.SemiBold)
                                Text(
                                    if (isNotificationAccessEnabled) "Ativa • Salva somente na Conta Pessoal"
                                    else "Toque para autorizar (salva somente na Conta Pessoal)",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                        Switch(
                            checked = isNotificationAccessEnabled,
                            onCheckedChange = {
                                BankNotificationService.openNotificationAccessSettings(context)
                            }
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Paleta & Tema Visual",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AppThemeMode.entries.forEach { mode ->
                                val isSelected = themeMode == mode
                                Card(
                                    onClick = {
                                        onSetThemeMode(mode)
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isSelected) {
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                                        } else {
                                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                        }
                                    ),
                                    modifier = Modifier
                                        .width(140.dp)
                                        .border(
                                            width = if (isSelected) 2.dp else 1.dp,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                            shape = RoundedCornerShape(14.dp)
                                        )
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(text = mode.emoji, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            text = mode.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = mode.subtitle,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }

                    FinancIASecondaryButton(
                        text = "Sair da Conta (Logout)",
                        modifier = Modifier.fillMaxWidth(),
                        onClick = onSignOut
                    )
                }
            }
        }
    }
}
