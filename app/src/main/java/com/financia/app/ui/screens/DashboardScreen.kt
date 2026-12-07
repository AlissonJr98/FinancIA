package com.financia.app.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.animation.animateColorAsState
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.financia.app.core.export.CsvReportExporter
import com.financia.app.core.export.PdfReportExporter
import com.financia.app.core.notifications.BankNotificationService
import com.financia.app.core.notifications.PendingBankCapture
import com.financia.app.core.util.AccountScopeResolver
import com.financia.app.core.util.AnnualSummary
import com.financia.app.core.util.AnnualSummaryCalculator
import com.financia.app.core.util.CreditCardInvoiceCalculator
import com.financia.app.core.util.CreditCardMonthlySummary
import com.financia.app.core.util.CurrencyInputFormatter
import com.financia.app.core.util.DashboardVisibilityConfig
import com.financia.app.core.util.InstallmentAmountMode
import com.financia.app.core.util.InstallmentPlanCalculator
import com.financia.app.core.util.InstallmentSeriesHelper
import com.financia.app.core.util.SmartEntryParser
import com.financia.app.core.util.SpendingAlert
import com.financia.app.core.util.SpendingAlertSeverity
import com.financia.app.core.util.UpcomingDueRadarCalculator
import com.financia.app.core.util.UpcomingDueSource
import com.financia.app.core.widget.FinancIAWidgetProvider
import com.financia.app.data.model.BankAccountOption
import com.financia.app.data.model.CreditCardItem
import com.financia.app.data.model.FinancialTransaction
import com.financia.app.data.model.FixedBillTemplate
import com.financia.app.data.model.FutureMonthProjection
import com.financia.app.data.model.LoanContract
import com.financia.app.data.model.LoanType
import com.financia.app.data.model.MonthlyBarStat
import com.financia.app.data.model.SavingsGoal
import com.financia.app.data.model.TransactionCategory
import com.financia.app.data.model.WishlistItem
import com.financia.app.ui.components.CategoryIconMapper
import com.financia.app.ui.components.FinancIACurrencyField
import com.financia.app.ui.components.FinancIADatePickerField
import com.financia.app.ui.components.FinancIADropdownField
import com.financia.app.ui.components.FinancIAPeriodSplitSelector
import com.financia.app.ui.components.FinancIASegmentedFilter
import com.financia.app.ui.components.FinancIATextField
import com.financia.app.ui.theme.AiPurple
import com.financia.app.ui.theme.EmeraldDark
import com.financia.app.ui.theme.EmeraldPrimary
import com.financia.app.ui.theme.ExpenseRed
import com.financia.app.ui.theme.IncomeGreen
import com.financia.app.ui.theme.WarningAmber
import java.text.DateFormatSymbols
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun DashboardScreen(
    userName: String,
    transactions: List<FinancialTransaction>,
    sixMonthsStats: List<MonthlyBarStat>,
    futureProjections: List<FutureMonthProjection>,
    fixedBills: List<FixedBillTemplate>,
    loans: List<LoanContract>,
    savingsGoals: List<SavingsGoal>,
    wishlist: List<WishlistItem>,
    creditCards: List<CreditCardItem> = emptyList(),
    creditCardSummaries: Map<String, CreditCardMonthlySummary> = emptyMap(),
    annualSummary: AnnualSummary = AnnualSummaryCalculator.calculate(emptyList(), Calendar.getInstance().get(Calendar.YEAR)),
    spendingAlerts: List<SpendingAlert> = emptyList(),
    pendingBankCaptures: List<PendingBankCapture> = emptyList(),
    dashboardVisibility: DashboardVisibilityConfig = DashboardVisibilityConfig(),
    categoryBudgets: Map<String, Double>,
    customAccounts: List<String> = emptyList(),
    customCategories: List<String> = emptyList(),
    selectedMonth: Int,
    selectedYear: Int,
    searchQuery: String,
    selectedCategory: String?,
    monthlyBudget: Double,
    payDay: Int = 5,
    isPrivacyMode: Boolean,
    sharedSpaceId: String = "",
    isViewingSharedSpace: Boolean = false,
    onToggleSharedSpaceView: () -> Unit = {},
    onOpenProfile: () -> Unit = {},
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSelectCategory: (String?) -> Unit,
    onTogglePrivacyMode: () -> Unit,
    onSaveMonthlyBudget: (Double) -> Unit,
    onSaveCategoryBudget: (String, Double) -> Unit,
    onSaveWishlistItem: (WishlistItem) -> Unit,
    onDeleteWishlistItem: (String) -> Unit,
    onSaveCreditCard: (CreditCardItem) -> Unit = {},
    onDeleteCreditCard: (String) -> Unit = {},
    onPayCreditCardInvoice: (CreditCardItem, Double) -> Unit = { _, _ -> },
    onUnpayCreditCardInvoice: (CreditCardItem) -> Unit = {},
    onImportCreditCardStatement: (Uri, CreditCardItem) -> Unit = { _, _ -> },
    onAddRecurringIncomeQuick: (title: String, amount: Double, dayOfMonth: Int, accountName: String) -> Unit = { _, _, _, _ -> },
    onAddCreditCardItem: (
        card: CreditCardItem,
        title: String,
        amount: Double,
        category: String,
        dateTimestamp: Long,
        notes: String,
        isFixedRecurring: Boolean,
        installmentCount: Int,
        installmentStartIndex: Int
    ) -> Unit = { _, _, _, _, _, _, _, _, _ -> },
    onDepositSavingsGoal: (SavingsGoal, Double) -> Unit = { _, _ -> },
    seriesCountProvider: (FinancialTransaction) -> Int = { 1 },
    onEditTransaction: (FinancialTransaction, FinancialTransaction, Boolean) -> Unit,
    onDuplicateTransaction: (FinancialTransaction) -> Unit,
    onDeleteTransaction: (String) -> Unit,
    onToggleTransactionPaid: (FinancialTransaction) -> Unit = {},
    onApprovePendingBankCapture: (PendingBankCapture) -> Unit = {},
    onDismissPendingBankCapture: (String) -> Unit = {},
    onClearAllPendingBankCaptures: () -> Unit = {},
    onMoveTransactionToOtherSpace: (FinancialTransaction) -> Unit = {},
    onStopRecurringTransaction: (FinancialTransaction) -> Unit = {},
    onOpenSmartAdd: () -> Unit,
    onOpenFixedAndDebts: () -> Unit,
    onConvertCardInvoiceToRenegotiation: (LoanContract) -> Unit,
    onAskAiCanIBuy: (String) -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val currencyFormatter = remember { NumberFormat.getCurrencyInstance(Locale("pt", "BR")) }
    val dateFormatter = remember { SimpleDateFormat("dd/MM/yyyy • HH:mm", Locale("pt", "BR")) }

    val monthKey = remember(selectedMonth, selectedYear) {
        String.format(Locale.US, "%04d-%02d", selectedYear, selectedMonth + 1)
    }

    val monthNames = remember { DateFormatSymbols(Locale("pt", "BR")).months }
    val currentMonthLabel = remember(selectedMonth, selectedYear) {
        val rawMonth = monthNames.getOrElse(selectedMonth) { "Mês" }
        "${rawMonth.replaceFirstChar { it.titlecase(Locale("pt", "BR")) }} $selectedYear"
    }

    val greeting = remember {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        when (hour) {
            in 5..11 -> "Bom dia"
            in 12..17 -> "Boa tarde"
            else -> "Boa noite"
        }
    }
    val todayCal = remember { Calendar.getInstance() }
    val todayDay = remember { todayCal.get(Calendar.DAY_OF_MONTH) }
    val todayMonth = remember { todayCal.get(Calendar.MONTH) }
    val todayYear = remember { todayCal.get(Calendar.YEAR) }

    var showBudgetDialog by remember { mutableStateOf(false) }
    var showCategoryBudgetDialog by remember { mutableStateOf(false) }
    var showRenegotiateCardDialog by remember { mutableStateOf(false) }
    var showCanIBuyDialog by remember { mutableStateOf(false) }
    var showAnnualSummaryDialog by remember { mutableStateOf(false) }
    var showQuickSalaryDialog by remember { mutableStateOf(false) }
    var isAdvancedAnalyticsExpanded by remember { mutableStateOf(false) }
    var showAddCardDialog by remember { mutableStateOf(false) }
    var editingCardDialog by remember { mutableStateOf<CreditCardItem?>(null) }
    var cardToDetailDialog by remember { mutableStateOf<CreditCardItem?>(null) }
    var cardToAddItemDialog by remember { mutableStateOf<CreditCardItem?>(null) }
    var cardPendingStatementImport by remember { mutableStateOf<CreditCardItem?>(null) }
    var cardToDeleteConfirm by remember { mutableStateOf<CreditCardItem?>(null) }

    val cardStatementPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        val targetCard = cardPendingStatementImport
        if (uri != null && targetCard != null) {
            onImportCreditCardStatement(uri, targetCard)
        }
        cardPendingStatementImport = null
    }
    var cardToPayDialog by remember { mutableStateOf<CreditCardItem?>(null) }
    var goalToDepositDialog by remember { mutableStateOf<SavingsGoal?>(null) }
    var selectedCalendarDay by remember { mutableStateOf<Int?>(null) }
    var isCalendarExpanded by remember { mutableStateOf(false) }
    var editingTransaction by remember { mutableStateOf<FinancialTransaction?>(null) }
    var selectedNatureFilter by remember { mutableStateOf("Todos os Tipos") }
    var selectedAccountFilter by remember { mutableStateOf("Todas") }
    var selectedSortOption by remember { mutableStateOf("Mais Recentes") }

    // Separação limpa entre lançamentos fora de cartão e faturas consolidadas dos cartões cadastrados
    // (evita poluir o histórico com dezenas de compras no crédito e impede contagem dupla ao pagar fatura)
    val managedCardTxIds = remember(transactions, creditCards) {
        if (creditCards.isEmpty()) emptySet()
        else transactions
            .filter { CreditCardInvoiceCalculator.resolveCardForTransaction(it, creditCards) != null }
            .map { it.id }
            .toSet()
    }
    val invoicePaymentTxIds = remember(transactions, creditCards) {
        if (creditCards.isEmpty()) emptySet()
        else transactions
            .filter { tx -> creditCards.any { card -> CreditCardInvoiceCalculator.isInvoicePaymentForCard(tx, card) } }
            .map { it.id }
            .toSet()
    }
    val nonCardTransactions = remember(transactions, managedCardTxIds, invoicePaymentTxIds) {
        transactions.filter { it.id !in managedCardTxIds && it.id !in invoicePaymentTxIds }
    }
    val activeCardSummaries = remember(creditCards, creditCardSummaries) {
        creditCards.mapNotNull { creditCardSummaries[it.id] }
            .filter { it.grossInvoiceTotal > 0.0 }
    }

    // Resumo de saldo por Banco / Conta (Contas Fixas agrupadas em card próprio; Cartões consolidados na fatura)
    val bankAccountsSummary = remember(nonCardTransactions, activeCardSummaries) {
        val grouped = mutableMapOf<String, Pair<Double, Double>>()
        nonCardTransactions.forEach { tx ->
            val key = tx.displayAccountGroup
            val (inc, exp) = grouped[key] ?: (0.0 to 0.0)
            grouped[key] = if (tx.isIncome) (inc + tx.amount) to exp else inc to (exp + tx.amount)
        }
        activeCardSummaries.forEach { summary ->
            val key = summary.card.name
            val (inc, exp) = grouped[key] ?: (0.0 to 0.0)
            grouped[key] = inc to (exp + summary.grossInvoiceTotal)
        }
        grouped.entries
            .map { (accName, pair) -> Triple(accName, pair.first, pair.second) }
            .sortedByDescending { it.second + it.third }
    }

    val isCoupleMode = sharedSpaceId.isNotBlank() && isViewingSharedSpace

    val categoryDropdownOptions = remember(customCategories) {
        listOf("Todas") + AccountScopeResolver.availableCategoriesForMode(customCategories)
    }
    val accountDropdownOptions = remember(isCoupleMode, creditCards, customAccounts) {
        (listOf("Todas", BankAccountOption.CONTAS_FIXAS.label) + AccountScopeResolver.availableAccountsForMode(
            isCoupleMode = isCoupleMode,
            creditCards = creditCards,
            customAccounts = customAccounts
        )).distinct()
    }
    val natureFilterOptions = remember {
        listOf(
            "Todos os Tipos",
            "Apenas Receitas (+)",
            "Apenas Despesas (-)",
            "Apenas Fixas & Empréstimos",
            "Apenas Variáveis (Dia a dia)"
        )
    }
    val sortOptions = remember {
        listOf(
            "Mais Recentes",
            "Maior Valor (R$)",
            "Menor Valor (R$)",
            "Ordem Alfabética (A-Z)"
        )
    }

    val isNotificationAccessEnabled = remember(transactions) {
        BankNotificationService.isNotificationListenerEnabled(context)
    }

    fun formatMoney(value: Double): String {
        return if (isPrivacyMode) "R$ ••••••" else currencyFormatter.format(value)
    }

    val totalIncome = remember(nonCardTransactions) {
        nonCardTransactions.filter { it.isIncome }.sumOf { it.amount }
    }
    val paidExpense = remember(nonCardTransactions, activeCardSummaries) {
        val nonCardPaid = nonCardTransactions.filter { !it.isIncome && it.isPaid }.sumOf { it.amount }
        val cardsPaid = activeCardSummaries.sumOf { it.paidAmount.coerceAtMost(it.grossInvoiceTotal) }
        nonCardPaid + cardsPaid
    }
    val pendingExpense = remember(nonCardTransactions, activeCardSummaries) {
        val nonCardPending = nonCardTransactions.filter { !it.isIncome && !it.isPaid }.sumOf { it.amount }
        val cardsPending = activeCardSummaries.sumOf { it.remainingToPay }
        nonCardPending + cardsPending
    }
    val totalExpense = paidExpense + pendingExpense
    val balance = totalIncome - totalExpense
    val currentPaidBalance = totalIncome - paidExpense

    LaunchedEffect(balance, totalIncome, totalExpense, isCoupleMode) {
        FinancIAWidgetProvider.saveAndRefreshWidget(
            context = context,
            balance = balance,
            income = totalIncome,
            expense = totalExpense,
            isCoupleMode = isCoupleMode
        )
    }

    // Despesas Fixas vs. Dívidas vs. Variáveis (Regra 50-30-20)
    val debtExpense = remember(nonCardTransactions) {
        nonCardTransactions.filter { !it.isIncome && it.isDebtNature }.sumOf { it.amount }
    }
    val essentialFixedExpense = remember(nonCardTransactions, activeCardSummaries) {
        val nonCardFixed = nonCardTransactions.filter { !it.isIncome && it.isFixedOrDebt && !it.isDebtNature }.sumOf { it.amount }
        val cardFixed = activeCardSummaries.sumOf { it.fixedTotal }
        nonCardFixed + cardFixed
    }
    val fixedAndDebtExpense = debtExpense + essentialFixedExpense
    val variableExpense = remember(totalExpense, fixedAndDebtExpense) {
        (totalExpense - fixedAndDebtExpense).coerceAtLeast(0.0)
    }
    val totalSavedInGoals = remember(savingsGoals) {
        savingsGoals.sumOf { it.currentAmount }
    }

    val creditCardTotal = remember(activeCardSummaries, nonCardTransactions) {
        val managedTotal = activeCardSummaries.sumOf { it.grossInvoiceTotal }
        val unmatchedCredit = nonCardTransactions.filter {
            !it.isIncome && it.paymentMethod.contains("Crédito", ignoreCase = true)
        }.sumOf { it.amount }
        managedTotal + unmatchedCredit
    }

    val pendingFixedBillsCount = remember(fixedBills, monthKey) {
        fixedBills.count { !it.isPaidInMonth(monthKey) }
    }
    val pendingLoansCount = remember(loans, monthKey) {
        loans.count { it.remainingInstallments > 0 && !it.isPaidInMonth(monthKey) }
    }

    val upcomingDueRadar = remember(selectedMonth, selectedYear, todayMonth, todayYear, todayDay, fixedBills, loans, activeCardSummaries) {
        UpcomingDueRadarCalculator.calculate(
            selectedMonth = selectedMonth,
            selectedYear = selectedYear,
            todayMonth = todayMonth,
            todayYear = todayYear,
            todayDay = todayDay,
            fixedBills = fixedBills,
            loans = loans,
            cardSummaries = activeCardSummaries
        )
    }

    val healthScore = remember(totalIncome, totalExpense, monthlyBudget) {
        when {
            totalIncome == 0.0 && totalExpense == 0.0 -> 80
            totalIncome > 0.0 -> {
                val ratio = totalExpense / totalIncome
                val base = ((1.0 - ratio) * 100).toInt() + 50
                val budgetPenalty = if (monthlyBudget > 0 && totalExpense > monthlyBudget) 20 else 0
                (base - budgetPenalty).coerceIn(10, 100)
            }
            else -> 35
        }
    }

    // Gráfico de Categorias: mantém a categoria real de cada compra dentro dos cartões + despesas avulsas
    val categoryBreakdown = remember(nonCardTransactions, activeCardSummaries) {
        val byCategory = mutableMapOf<String, Double>()
        nonCardTransactions.filter { !it.isIncome }.forEach { tx ->
            byCategory[tx.category] = (byCategory[tx.category] ?: 0.0) + tx.amount
        }
        activeCardSummaries.forEach { summary ->
            summary.invoiceItems.forEach { tx ->
                byCategory[tx.category] = (byCategory[tx.category] ?: 0.0) + tx.amount
            }
            val itemizedSum = summary.invoiceItems.sumOf { it.amount }
            val unitemizedBase = (summary.grossInvoiceTotal - itemizedSum).coerceAtLeast(0.0)
            if (unitemizedBase > 0.01) {
                val fallbackCat = TransactionCategory.COMPRAS.label
                byCategory[fallbackCat] = (byCategory[fallbackCat] ?: 0.0) + unitemizedBase
            }
        }
        byCategory.entries.sortedByDescending { it.value }
    }

    val filteredCardInvoices = remember(activeCardSummaries, selectedCategory, searchQuery, selectedNatureFilter, selectedAccountFilter, selectedSortOption) {
        val filtered = activeCardSummaries.filter { summary ->
            val matchesNature = when (selectedNatureFilter) {
                "Apenas Receitas (+)", "Apenas Receitas" -> false
                "Empréstimos & Dívidas" -> false
                "Apenas Fixas & Empréstimos" -> summary.fixedItems.isNotEmpty()
                "Apenas Variáveis (Dia a dia)" -> summary.variableItems.isNotEmpty()
                else -> true
            }
            val matchesAccount = selectedAccountFilter == "Todas" ||
                summary.card.name.equals(selectedAccountFilter, ignoreCase = true)
            val matchesCat = selectedCategory == null ||
                summary.invoiceItems.any { it.category.equals(selectedCategory, ignoreCase = true) }
            val matchesQuery = searchQuery.isBlank() ||
                summary.card.name.contains(searchQuery, ignoreCase = true) ||
                "fatura".contains(searchQuery, ignoreCase = true) ||
                summary.invoiceItems.any { item ->
                    item.title.contains(searchQuery, ignoreCase = true) ||
                        item.category.contains(searchQuery, ignoreCase = true) ||
                        item.notes.contains(searchQuery, ignoreCase = true)
                }
            matchesNature && matchesAccount && matchesCat && matchesQuery
        }
        when (selectedSortOption) {
            "Maior Valor (R$)" -> filtered.sortedByDescending { it.grossInvoiceTotal }
            "Menor Valor (R$)" -> filtered.sortedBy { it.grossInvoiceTotal }
            "Ordem Alfabética (A-Z)" -> filtered.sortedBy { it.card.name.lowercase() }
            else -> filtered.sortedByDescending { it.grossInvoiceTotal }
        }
    }

    val filteredTransactions = remember(nonCardTransactions, selectedCategory, searchQuery, selectedNatureFilter, selectedAccountFilter, selectedSortOption) {
        val filtered = nonCardTransactions.filter { tx ->
            val matchesCat = selectedCategory == null || tx.category.equals(selectedCategory, ignoreCase = true)
            val matchesAccount = selectedAccountFilter == "Todas" ||
                tx.displayAccountGroup.equals(selectedAccountFilter, ignoreCase = true)
            val matchesNature = when (selectedNatureFilter) {
                "Apenas Receitas (+)", "Apenas Receitas" -> tx.isIncome
                "Apenas Despesas (-)", "Apenas Despesas" -> !tx.isIncome
                "Empréstimos & Dívidas" -> !tx.isIncome && tx.isDebtNature
                "Apenas Fixas & Empréstimos" -> !tx.isIncome && tx.isFixedOrDebt
                "Apenas Variáveis (Dia a dia)" -> !tx.isIncome && !tx.isFixedOrDebt
                else -> true
            }
            val matchesQuery = searchQuery.isBlank() ||
                tx.title.contains(searchQuery, ignoreCase = true) ||
                tx.category.contains(searchQuery, ignoreCase = true) ||
                tx.displayAccountGroup.contains(searchQuery, ignoreCase = true) ||
                tx.notes.contains(searchQuery, ignoreCase = true)
            matchesCat && matchesAccount && matchesNature && matchesQuery
        }
        when (selectedSortOption) {
            "Maior Valor (R$)" -> filtered.sortedByDescending { it.amount }
            "Menor Valor (R$)" -> filtered.sortedBy { it.amount }
            "Ordem Alfabética (A-Z)" -> filtered.sortedBy { it.title.lowercase() }
            else -> filtered.sortedByDescending { it.dateTimestamp }
        }
    }

    // Modal: Novo ou Editar Cartão de Crédito Virtual
    if (showAddCardDialog || editingCardDialog != null) {
        val editing = editingCardDialog
        var cardName by remember(editing) { mutableStateOf(editing?.name ?: "Nubank Roxo") }
        var lastDigits by remember(editing) { mutableStateOf(editing?.lastDigits ?: "") }
        var limitTotalDigits by remember(editing) {
            mutableStateOf(CurrencyInputFormatter.digitsFromDouble(editing?.limitTotal ?: 3000.0))
        }
        var closingDayText by remember(editing) { mutableStateOf(editing?.closingDay?.toString() ?: "25") }
        var dueDayText by remember(editing) { mutableStateOf(editing?.dueDay?.toString() ?: "5") }
        var initialInvoiceDigits by remember(editing) { mutableStateOf("") }
        var selectedColorHex by remember(editing) { mutableLongStateOf(editing?.colorHex ?: 0xFF8A05BEL) }

        val bankColorPresets = remember {
            listOf(
                "Nubank" to 0xFF8A05BEL,
                "Inter" to 0xFFFF7A00L,
                "Itaú" to 0xFFEC7000L,
                "Santander" to 0xFFEC0000L,
                "Bradesco" to 0xFFCC092FL,
                "C6 Bank" to 0xFF334155L,
                "XP" to 0xFF1E293BL,
                "Gold Black" to 0xFFD4AF37L
            )
        }

        AlertDialog(
            onDismissRequest = {
                showAddCardDialog = false
                editingCardDialog = null
            },
            title = { Text(if (editing != null) "Editar Cartão de Crédito" else "Novo Cartão de Crédito") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Cadastre seu cartão para acompanhar limite e vencimento. A fatura é atualizada automaticamente conforme você lança despesas no Cartão de Crédito (respeitando o dia de fechamento, sem misturar empréstimos ou Pix).",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = cardName,
                        onValueChange = { cardName = it },
                        label = { Text("Nome do Cartão (ex: Nubank Ultravioleta)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = lastDigits,
                            onValueChange = { lastDigits = it.take(4) },
                            label = { Text("Últimos 4 dígitos") },
                            placeholder = { Text("1234") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        FinancIACurrencyField(
                            valueDigits = limitTotalDigits,
                            onValueDigitsChange = { limitTotalDigits = it },
                            label = "Limite Total",
                            modifier = Modifier.weight(1.2f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = closingDayText,
                            onValueChange = { closingDayText = it.filter { ch -> ch.isDigit() }.take(2) },
                            label = { Text("Dia Fecha") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = dueDayText,
                            onValueChange = { dueDayText = it.filter { ch -> ch.isDigit() }.take(2) },
                            label = { Text("Dia Vence") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (editing == null) {
                        FinancIACurrencyField(
                            valueDigits = initialInvoiceDigits,
                            onValueDigitsChange = { initialInvoiceDigits = it },
                            label = "Fatura Inicial (opcional)"
                        )
                    }
                    Text(text = "Cor / Estilo do Cartão:", style = MaterialTheme.typography.labelSmall)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        bankColorPresets.forEach { (bName, bColor) ->
                            val isSel = selectedColorHex == bColor
                            FilterChip(
                                selected = isSel,
                                onClick = {
                                    selectedColorHex = bColor
                                    if (editing == null && (cardName.isBlank() || cardName.startsWith("Nubank"))) {
                                        cardName = "$bName Cartão"
                                    }
                                },
                                label = { Text(bName, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val parsedLimit = CurrencyInputFormatter.doubleFromDigits(limitTotalDigits)
                        val limit = if (parsedLimit > 0.0) parsedLimit else 1000.0
                        val closing = closingDayText.toIntOrNull()?.coerceIn(1, 31) ?: 25
                        val due = dueDayText.toIntOrNull()?.coerceIn(1, 31) ?: 5
                        val invoice = if (editing != null) {
                            0.0
                        } else {
                            CurrencyInputFormatter.doubleFromDigits(initialInvoiceDigits)
                        }
                        if (cardName.isNotBlank()) {
                            onSaveCreditCard(
                                if (editing != null) {
                                    editing.copy(
                                        name = cardName.trim(),
                                        lastDigits = lastDigits.trim(),
                                        limitTotal = limit,
                                        closingDay = closing,
                                        dueDay = due,
                                        colorHex = selectedColorHex
                                    )
                                } else {
                                    CreditCardItem(
                                        name = cardName.trim(),
                                        lastDigits = lastDigits.trim(),
                                        limitTotal = limit,
                                        closingDay = closing,
                                        dueDay = due,
                                        currentInvoice = invoice,
                                        colorHex = selectedColorHex
                                    )
                                }
                            )
                            showAddCardDialog = false
                            editingCardDialog = null
                        }
                    }
                ) {
                    Text(if (editing != null) "Atualizar Cartão" else "Salvar Cartão")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showAddCardDialog = false
                        editingCardDialog = null
                    }
                ) {
                    Text("Cancelar")
                }
            }
        )
    }

    // Modal: Gestor Completo da Fatura do Cartão (Assinaturas Fixas + Compras/Parcelas Editáveis + Projeção)
    if (cardToDetailDialog != null) {
        val selectedCard = creditCards.firstOrNull { it.id == cardToDetailDialog!!.id } ?: cardToDetailDialog!!
        val summary = creditCardSummaries[selectedCard.id]
        val invoiceItems = summary?.invoiceItems.orEmpty()
        val fixedItems = summary?.fixedItems.orEmpty()
        val variableItems = summary?.variableItems.orEmpty()
        val grossTotal = summary?.grossInvoiceTotal ?: selectedCard.currentInvoice
        val paidAmt = summary?.paidAmount ?: 0.0
        val remainingAmt = summary?.remainingToPay ?: selectedCard.currentInvoice
        val isFullyPaid = summary?.isFullyPaid ?: false
        val next3 = summary?.next3MonthsProjection.orEmpty()
        val bestDay = summary?.bestPurchaseDay ?: ((selectedCard.closingDay % 31) + 1)

        var cardItemsFilter by remember(selectedCard.id) { mutableStateOf("Todos") }
        val displayedCardItems = when (cardItemsFilter) {
            "Fixas" -> fixedItems
            "Compras" -> variableItems
            else -> invoiceItems
        }

        AlertDialog(
            onDismissRequest = { cardToDetailDialog = null },
            title = {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = selectedCard.name,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (isFullyPaid) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = IncomeGreen.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = "Paga ✅",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = IncomeGreen,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = "Fatura $currentMonthLabel • Fecha dia ${selectedCard.closingDay} • Melhor dia: $bestDay",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text("Total da Fatura", style = MaterialTheme.typography.labelSmall)
                                    Text(
                                        formatMoney(grossTotal),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isFullyPaid) IncomeGreen else ExpenseRed
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("Limite Disponível", style = MaterialTheme.typography.labelSmall)
                                    Text(
                                        formatMoney(selectedCard.limitAvailable),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = IncomeGreen
                                    )
                                }
                            }
                            if (fixedItems.isNotEmpty() || variableItems.isNotEmpty()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "🔄 Fixas (${fixedItems.size}): ${formatMoney(summary?.fixedTotal ?: 0.0)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "🛍️ Compras (${variableItems.size}): ${formatMoney(summary?.variableTotal ?: 0.0)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (paidAmt > 0.0) {
                                HorizontalDivider()
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = "✅ Pago: ${formatMoney(paidAmt)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = IncomeGreen
                                        )
                                        Text(
                                            text = "⏳ Falta: ${formatMoney(remainingAmt)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (remainingAmt > 0.0) WarningAmber else IncomeGreen
                                        )
                                    }
                                    TextButton(
                                        onClick = {
                                            onUnpayCreditCardInvoice(selectedCard)
                                            Toast.makeText(
                                                context,
                                                "Pagamento da fatura ${selectedCard.name} estornado!",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = "Estornar",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = ExpenseRed
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Botão principal para lançar Fixa/Assinatura ou Compra/Parcelado direto neste cartão
                    Button(
                        onClick = { cardToAddItemDialog = selectedCard },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Lançar Fixa ou Compra no Cartão", maxLines = 1)
                    }

                    OutlinedButton(
                        onClick = {
                            cardPendingStatementImport = selectedCard
                            cardStatementPickerLauncher.launch("*/*")
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.FileUpload,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Importar Fatura (CSV / OFX)", maxLines = 1)
                    }

                    if (next3.any { it.second > 0.0 }) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Próximas Faturas (Fixas + Parcelas)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                next3.forEach { (mLabel, amt) ->
                                    Surface(
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(8.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text(mLabel, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                            Text(
                                                formatMoney(amt),
                                                style = MaterialTheme.typography.labelSmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider()

                    FinancIASegmentedFilter(
                        options = listOf("Todos", "Fixas", "Compras"),
                        selectedOption = cardItemsFilter,
                        onOptionSelected = { cardItemsFilter = it },
                        counts = mapOf(
                            "Todos" to invoiceItems.size,
                            "Fixas" to fixedItems.size,
                            "Compras" to variableItems.size
                        )
                    )

                    if (displayedCardItems.isEmpty()) {
                        Text(
                            text = when (cardItemsFilter) {
                                "Fixas" -> "Nenhuma assinatura ou conta fixa cadastrada neste cartão."
                                "Compras" -> "Nenhuma compra variável ou parcelada neste ciclo."
                                else -> "Nenhum item nesta fatura. Toque em 'Lançar Fixa ou Compra no Cartão' acima!"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        val itemDateFmt = remember { SimpleDateFormat("dd/MM", Locale("pt", "BR")) }
                        displayedCardItems.forEach { tx ->
                            val isFixedItem = CreditCardInvoiceCalculator.isCardFixedItem(tx)
                            val hasInst = tx.installmentCount > 1
                            val cleanTitle = if (hasInst) {
                                InstallmentSeriesHelper.stripInstallmentSuffix(tx.title).ifBlank { tx.title }
                            } else {
                                tx.title
                            }
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { editingTransaction = tx },
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = cleanTitle,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            if (isFixedItem) {
                                                Surface(
                                                    shape = RoundedCornerShape(4.dp),
                                                    color = AiPurple.copy(alpha = 0.16f)
                                                ) {
                                                    Text(
                                                        text = "Fixa/mês",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = AiPurple,
                                                        maxLines = 1,
                                                        softWrap = false,
                                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                                    )
                                                }
                                            } else if (hasInst) {
                                                Surface(
                                                    shape = RoundedCornerShape(4.dp),
                                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                                ) {
                                                    Text(
                                                        text = "${tx.installmentIndex}/${tx.installmentCount}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.primary,
                                                        maxLines = 1,
                                                        softWrap = false,
                                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = "${tx.category} • ${itemDateFmt.format(Date(tx.dateTimestamp))}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = formatMoney(tx.amount),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = ExpenseRed,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                    IconButton(
                                        onClick = { editingTransaction = tx },
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Edit,
                                            contentDescription = "Editar item",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            onDeleteTransaction(tx.id)
                                            val msg = if (tx.isRecurring) {
                                                "Assinatura encerrada a partir de $currentMonthLabel"
                                            } else if (tx.installmentCount > 1) {
                                                "Parcela e seguintes removidas"
                                            } else {
                                                "Item removido da fatura"
                                            }
                                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                        },
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.DeleteOutline,
                                            contentDescription = "Excluir item",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider()

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                cardToDetailDialog = null
                                editingCardDialog = selectedCard
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Config. Cartão", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = {
                                cardToDetailDialog = null
                                cardToDeleteConfirm = selectedCard
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Excluir Cartão", color = ExpenseRed, maxLines = 1)
                        }
                    }
                }
            },
            confirmButton = {
                if (!isFullyPaid && remainingAmt > 0.0) {
                    Button(
                        onClick = {
                            cardToDetailDialog = null
                            cardToPayDialog = selectedCard
                        }
                    ) {
                        Text("Pagar Fatura")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { cardToDetailDialog = null }) {
                    Text("Fechar")
                }
            }
        )
    }

    // Modal: Lançar Conta Fixa / Assinatura ou Compra / Parcelado direto no Cartão de Crédito
    if (cardToAddItemDialog != null) {
        val targetCard = cardToAddItemDialog!!
        var itemMode by remember(targetCard.id) { mutableStateOf("Compra / Parcelado") }
        val isFixedMode = itemMode == "Fixa / Assinatura"
        var itemTitle by remember(targetCard.id) { mutableStateOf("") }
        var itemAmountDigits by remember(targetCard.id) { mutableStateOf("") }
        var itemCategory by remember(targetCard.id) { mutableStateOf(TransactionCategory.COMPRAS.label) }
        var userPickedCat by remember(targetCard.id) { mutableStateOf(false) }
        var itemDateTs by remember(targetCard.id, selectedMonth, selectedYear) {
            mutableLongStateOf(
                CreditCardInvoiceCalculator.defaultPurchaseTimestampForCycle(
                    selectedMonth = selectedMonth,
                    selectedYear = selectedYear,
                    closingDay = targetCard.closingDay
                )
            )
        }
        var itemNotes by remember(targetCard.id) { mutableStateOf("") }
        var installmentCount by remember(targetCard.id) { mutableIntStateOf(1) }
        var isCustomInst by remember(targetCard.id) { mutableStateOf(false) }
        var customInstText by remember(targetCard.id) { mutableStateOf("1") }
        var instAmountMode by remember(targetCard.id) { mutableStateOf(InstallmentAmountMode.TOTAL_AMOUNT) }
        var startInstText by remember(targetCard.id) { mutableStateOf("1") }

        val instOptions = remember {
            listOf(
                "À vista (1x)", "2x parcelas", "3x parcelas", "4x parcelas", "5x parcelas",
                "6x parcelas", "8x parcelas", "10x parcelas", "12x parcelas", "18x parcelas",
                "24x parcelas", "Personalizado..."
            )
        }
        val parsedEntered = CurrencyInputFormatter.doubleFromDigits(itemAmountDigits)
        val parsedStart = (startInstText.toIntOrNull() ?: 1).coerceIn(1, installmentCount.coerceAtLeast(1))
        val plan = remember(parsedEntered, installmentCount, instAmountMode, parsedStart) {
            InstallmentPlanCalculator.calculate(
                enteredAmount = parsedEntered,
                totalInstallments = installmentCount,
                mode = instAmountMode,
                startInstallmentIndex = parsedStart
            )
        }
        val cardCatOptions = remember(customCategories) {
            AccountScopeResolver.availableCategoriesForMode(customCategories, expensesOnly = true)
        }

        AlertDialog(
            onDismissRequest = { cardToAddItemDialog = null },
            title = {
                Column {
                    Text("Lançar no ${targetCard.name}", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        text = "Vai direto para a fatura (sem poluir o histórico do Início)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FinancIASegmentedFilter(
                        options = listOf("Fixa / Assinatura", "Compra / Parcelado"),
                        selectedOption = itemMode,
                        onOptionSelected = { next ->
                            itemMode = next
                            if (next == "Fixa / Assinatura") {
                                installmentCount = 1
                                isCustomInst = false
                                if (!userPickedCat) itemCategory = TransactionCategory.ASSINATURAS.label
                            } else if (!userPickedCat) {
                                itemCategory = TransactionCategory.COMPRAS.label
                            }
                        }
                    )

                    if (isFixedMode) {
                        Text(
                            text = "🔄 Repete todo mês automaticamente nesta fatura (ex.: Netflix, Academia, Spotify).",
                            style = MaterialTheme.typography.labelSmall,
                            color = AiPurple
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("Netflix", "Spotify", "Academia", "Amazon Prime", "YouTube", "iCloud", "Internet").forEach { preset ->
                                AssistChip(
                                    onClick = {
                                        itemTitle = preset
                                        if (!userPickedCat) {
                                            itemCategory = if (preset == "Academia") TransactionCategory.SAUDE.label
                                            else TransactionCategory.ASSINATURAS.label
                                        }
                                    },
                                    label = { Text(preset, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                    }

                    FinancIATextField(
                        value = itemTitle,
                        onValueChange = { nextTitle ->
                            itemTitle = nextTitle
                            if (!userPickedCat && nextTitle.trim().length >= 3) {
                                val detected = SmartEntryParser.detectCategory(nextTitle)
                                if (detected != TransactionCategory.OUTROS && !detected.isIncomeDefault) {
                                    itemCategory = detected.label
                                }
                            }
                        },
                        label = if (isFixedMode) "Nome da Assinatura / Fixa" else "Descrição da Compra",
                        placeholder = if (isFixedMode) "Ex: Netflix, Academia, Spotify" else "Ex: Pneu, Mercado, Tênis"
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FinancIACurrencyField(
                            valueDigits = itemAmountDigits,
                            onValueDigitsChange = { itemAmountDigits = it },
                            label = when {
                                isFixedMode -> "Valor Mensal"
                                installmentCount > 1 && instAmountMode == InstallmentAmountMode.PER_INSTALLMENT -> "Valor Parcela"
                                installmentCount > 1 -> "Valor Total"
                                else -> "Valor"
                            },
                            modifier = Modifier.weight(1f)
                        )
                        FinancIADatePickerField(
                            label = "Data",
                            selectedTimestamp = itemDateTs,
                            onDateSelected = { itemDateTs = it },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (!isFixedMode && InstallmentSeriesHelper.shouldSuggestNextInvoiceMonth(itemDateTs, targetCard.closingDay)) {
                        val nextTs = InstallmentSeriesHelper.nextInvoiceMonthTimestamp(itemDateTs)
                        val nextLbl = InstallmentSeriesHelper.shortMonthYearLabel(nextTs)
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            color = AiPurple.copy(alpha = 0.12f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Fecha dia ${targetCard.closingDay} • Cai na fatura de $nextLbl",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AiPurple,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    FinancIADropdownField(
                        label = "Categoria",
                        selectedValue = itemCategory,
                        options = cardCatOptions,
                        onOptionSelected = {
                            itemCategory = it
                            userPickedCat = true
                        },
                        optionIconProvider = { CategoryIconMapper.getIcon(it) }
                    )

                    if (!isFixedMode) {
                        val instLabel = when {
                            isCustomInst -> "Personalizado (${installmentCount}x)"
                            installmentCount == 1 -> "À vista (1x)"
                            else -> "${installmentCount}x parcelas"
                        }
                        FinancIADropdownField(
                            label = "Parcelamento",
                            selectedValue = instLabel,
                            options = instOptions,
                            onOptionSelected = { opt ->
                                if (opt.startsWith("Personalizado")) {
                                    isCustomInst = true
                                } else {
                                    isCustomInst = false
                                    val digits = Regex("""(\d+)""").find(opt)?.value?.toIntOrNull() ?: 1
                                    installmentCount = digits.coerceIn(1, 360)
                                    customInstText = installmentCount.toString()
                                }
                            }
                        )

                        if (isCustomInst) {
                            FinancIATextField(
                                value = customInstText,
                                onValueChange = {
                                    customInstText = it.filter { ch -> ch.isDigit() }.take(3)
                                    customInstText.toIntOrNull()?.coerceIn(1, 360)?.let { n -> installmentCount = n }
                                },
                                label = "Número de parcelas (1 a 360)",
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                            )
                        }

                        if (installmentCount > 1) {
                            FinancIASegmentedFilter(
                                options = InstallmentAmountMode.entries.map { it.label },
                                selectedOption = instAmountMode.label,
                                onOptionSelected = { chosen ->
                                    instAmountMode = InstallmentAmountMode.entries.firstOrNull { it.label == chosen }
                                        ?: InstallmentAmountMode.TOTAL_AMOUNT
                                }
                            )
                            FinancIATextField(
                                value = startInstText,
                                onValueChange = { startInstText = it.filter { ch -> ch.isDigit() }.take(3) },
                                label = "Começar da parcela nº (1 a $installmentCount)",
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                            )
                            if (parsedEntered > 0.0) {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                                ) {
                                    Text(
                                        text = "📅 ${plan.installmentsToCreate}x de ${formatMoney(plan.perInstallmentAmount)} (Total: ${formatMoney(plan.totalContractAmount)})",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                        }
                    }

                    FinancIATextField(
                        value = itemNotes,
                        onValueChange = { itemNotes = it },
                        label = "Observações (opcional)",
                        singleLine = false,
                        maxLines = 2
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = itemTitle.isNotBlank() && parsedEntered > 0.0,
                    onClick = {
                        val finalAmount = if (!isFixedMode && installmentCount > 1) {
                            plan.totalContractAmount
                        } else {
                            parsedEntered
                        }
                        onAddCreditCardItem(
                            targetCard,
                            itemTitle.trim(),
                            finalAmount,
                            itemCategory,
                            itemDateTs,
                            itemNotes.trim(),
                            isFixedMode,
                            if (isFixedMode) 1 else installmentCount,
                            if (isFixedMode || installmentCount <= 1) 1 else plan.startInstallmentIndex
                        )
                        Toast.makeText(
                            context,
                            if (isFixedMode) "Assinatura adicionada ao ${targetCard.name}!"
                            else "Compra lançada na fatura do ${targetCard.name}!",
                            Toast.LENGTH_SHORT
                        ).show()
                        cardToAddItemDialog = null
                    }
                ) {
                    Text("Salvar na Fatura")
                }
            },
            dismissButton = {
                TextButton(onClick = { cardToAddItemDialog = null }) {
                    Text("Cancelar")
                }
            }
        )
    }

    // Modal: Ativar Salário / Receita Fixa Mensal (para projeção automática nos meses futuros)
    if (showQuickSalaryDialog) {
        var salaryTitle by remember { mutableStateOf("Salário") }
        var salaryDigits by remember { mutableStateOf("") }
        var salaryDayText by remember { mutableStateOf(payDay.coerceIn(1, 31).toString()) }
        val salaryAccountOptions = remember(isCoupleMode, customAccounts) {
            AccountScopeResolver.availableAccountsForMode(
                isCoupleMode = isCoupleMode,
                creditCards = emptyList(),
                customAccounts = customAccounts
            )
        }
        var salaryAccount by remember(salaryAccountOptions) {
            mutableStateOf(
                if (isCoupleMode) BankAccountOption.CONTA_CASAL.label
                else salaryAccountOptions.firstOrNull() ?: BankAccountOption.NUBANK.label
            )
        }

        AlertDialog(
            onDismissRequest = { showQuickSalaryDialog = false },
            title = { Text("Ativar Salário / Receita Fixa") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Cadastre seu salário ou renda fixa mensal uma vez: ele entrará automaticamente em $currentMonthLabel e em todos os meses seguintes para projetar seu saldo real!",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FinancIATextField(
                        value = salaryTitle,
                        onValueChange = { salaryTitle = it },
                        label = "Descrição (ex: Salário, Adiantamento, Aluguel)"
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FinancIACurrencyField(
                            valueDigits = salaryDigits,
                            onValueDigitsChange = { salaryDigits = it },
                            label = "Valor Mensal",
                            modifier = Modifier.weight(1.3f)
                        )
                        FinancIATextField(
                            value = salaryDayText,
                            onValueChange = { salaryDayText = it.filter { ch -> ch.isDigit() }.take(2) },
                            label = "Dia",
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(0.7f)
                        )
                    }
                    FinancIADropdownField(
                        label = "Conta de Recebimento",
                        selectedValue = salaryAccount,
                        options = salaryAccountOptions,
                        onOptionSelected = { salaryAccount = it }
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = salaryTitle.isNotBlank() && CurrencyInputFormatter.doubleFromDigits(salaryDigits) > 0.0,
                    onClick = {
                        val amt = CurrencyInputFormatter.doubleFromDigits(salaryDigits)
                        val day = (salaryDayText.toIntOrNull() ?: payDay).coerceIn(1, 31)
                        onAddRecurringIncomeQuick(salaryTitle.trim(), amt, day, salaryAccount)
                        Toast.makeText(
                            context,
                            "Receita fixa mensal ativada! Já projetada nos próximos meses.",
                            Toast.LENGTH_SHORT
                        ).show()
                        showQuickSalaryDialog = false
                    }
                ) {
                    Text("Ativar Receita Fixa")
                }
            },
            dismissButton = {
                TextButton(onClick = { showQuickSalaryDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }

    // Modal: Confirmação de Exclusão de Cartão
    if (cardToDeleteConfirm != null) {
        val card = cardToDeleteConfirm!!
        AlertDialog(
            onDismissRequest = { cardToDeleteConfirm = null },
            title = { Text("Excluir Cartão?") },
            text = {
                Text(
                    "Deseja remover o cartão '${card.name}'? Suas transações já lançadas continuarão salvas normalmente.",
                    style = MaterialTheme.typography.bodySmall
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteCreditCard(card.id)
                        cardToDeleteConfirm = null
                    }
                ) {
                    Text("Confirmar Exclusão")
                }
            },
            dismissButton = {
                TextButton(onClick = { cardToDeleteConfirm = null }) {
                    Text("Cancelar")
                }
            }
        )
    }

    // Modal: Balanço Anual Consolidado
    if (showAnnualSummaryDialog) {
        AlertDialog(
            onDismissRequest = { showAnnualSummaryDialog = false },
            title = { Text("Balanço Anual • ${annualSummary.year}") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            color = IncomeGreen.copy(alpha = 0.14f)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text("Receitas no Ano", style = MaterialTheme.typography.labelSmall)
                                Text(
                                    formatMoney(annualSummary.totalIncome),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = IncomeGreen,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            color = ExpenseRed.copy(alpha = 0.14f)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text("Despesas no Ano", style = MaterialTheme.typography.labelSmall)
                                Text(
                                    formatMoney(annualSummary.totalExpense),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = ExpenseRed,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Saldo Acumulado: ${formatMoney(annualSummary.netSavings)} (${annualSummary.savingsRatePercent}% poupado)",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = if (annualSummary.netSavings >= 0) IncomeGreen else ExpenseRed
                            )
                            annualSummary.bestSavingMonthLabel?.let { m ->
                                Text(
                                    text = "🏆 Mês mais econômico: $m (${formatMoney(annualSummary.bestSavingMonthAmount)})",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                            annualSummary.highestExpenseMonthLabel?.let { m ->
                                Text(
                                    text = "📌 Maior gasto mensal: $m (${formatMoney(annualSummary.highestExpenseMonthAmount)})",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                            Text(
                                text = "Total de lançamentos analisados: ${annualSummary.transactionCount}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (annualSummary.topCategories.isNotEmpty()) {
                        Text(
                            text = "Top Categorias de ${annualSummary.year}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        annualSummary.topCategories.forEach { (cat, sum) ->
                            val pct = if (annualSummary.totalExpense > 0) ((sum / annualSummary.totalExpense) * 100).toInt() else 0
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(cat, style = MaterialTheme.typography.bodySmall)
                                Text(
                                    "${formatMoney(sum)} ($pct%)",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAnnualSummaryDialog = false }) {
                    Text("Fechar")
                }
            }
        )
    }

    // Modal: Pagar Fatura do Cartão
    if (cardToPayDialog != null) {
        val card = cardToPayDialog!!
        var payAmountDigits by remember(card) {
            mutableStateOf(CurrencyInputFormatter.digitsFromDouble(card.currentInvoice))
        }

        AlertDialog(
            onDismissRequest = { cardToPayDialog = null },
            title = { Text("Pagar Fatura de ${card.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Fatura atual em aberto: ${formatMoney(card.currentInvoice)}\nLimite total: ${formatMoney(card.limitTotal)}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    FinancIACurrencyField(
                        valueDigits = payAmountDigits,
                        onValueDigitsChange = { payAmountDigits = it },
                        label = "Valor do Pagamento"
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = CurrencyInputFormatter.doubleFromDigits(payAmountDigits)
                        if (amt > 0.0) {
                            onPayCreditCardInvoice(card, amt)
                            cardToPayDialog = null
                            Toast.makeText(context, "Fatura paga e limite liberado!", Toast.LENGTH_SHORT).show()
                        }
                    }
                ) {
                    Text("Confirmar Pagamento")
                }
            },
            dismissButton = {
                TextButton(onClick = { cardToPayDialog = null }) {
                    Text("Cancelar")
                }
            }
        )
    }

    // Modal: Guardar Dinheiro na Caixinha direto pelo Dashboard
    if (goalToDepositDialog != null) {
        val goal = goalToDepositDialog!!
        var depositAmountDigits by remember(goal) { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { goalToDepositDialog = null },
            title = { Text("Guardar em ${goal.title}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Saldo atual: ${currencyFormatter.format(goal.currentAmount)} / Meta: ${currencyFormatter.format(goal.targetAmount)}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    FinancIACurrencyField(
                        valueDigits = depositAmountDigits,
                        onValueDigitsChange = { depositAmountDigits = it },
                        label = "Quanto quer guardar agora?"
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = CurrencyInputFormatter.doubleFromDigits(depositAmountDigits)
                        if (amt > 0.0) {
                            onDepositSavingsGoal(goal, amt)
                            goalToDepositDialog = null
                            Toast.makeText(context, "Valor guardado na caixinha!", Toast.LENGTH_SHORT).show()
                        }
                    }
                ) {
                    Text("Guardar Saldo")
                }
            },
            dismissButton = {
                TextButton(onClick = { goalToDepositDialog = null }) {
                    Text("Cancelar")
                }
            }
        )
    }

    // Modal: Detalhes do Dia no Calendário Mensal
    if (selectedCalendarDay != null) {
        val day = selectedCalendarDay!!
        val isSalarioDay = (day == payDay)
        val dayBills = fixedBills.filter { it.dueDay == day }
        val dayLoans = loans.filter { it.dueDay == day && it.remainingInstallments > 0 }
        val dayCards = creditCards.filter { it.dueDay == day }

        AlertDialog(
            onDismissRequest = { selectedCalendarDay = null },
            title = { Text("Compromissos do Dia $day de $currentMonthLabel") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (isSalarioDay) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = IncomeGreen.copy(alpha = 0.15f)),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text("💰", style = MaterialTheme.typography.titleMedium)
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text("Dia de Pagamento / Salário", fontWeight = FontWeight.Bold, color = IncomeGreen)
                                    Text("Recebimento do mês configurado no seu perfil", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }

                    if (dayBills.isNotEmpty()) {
                        Text("Contas Fixas Vencendo:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                        dayBills.forEach { bill ->
                            val isPaid = bill.isPaidInMonth(monthKey)
                            Card(
                                shape = RoundedCornerShape(10.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(bill.name, fontWeight = FontWeight.SemiBold)
                                        Text(if (isPaid) "✅ Paga este mês" else "⏳ Aguardando pagamento", style = MaterialTheme.typography.labelSmall)
                                    }
                                    Text(
                                        text = currencyFormatter.format(bill.amountForMonth(monthKey)),
                                        fontWeight = FontWeight.Bold,
                                        color = if (isPaid) IncomeGreen else ExpenseRed
                                    )
                                }
                            }
                        }
                    }

                    if (dayLoans.isNotEmpty()) {
                        Text("Parcelas / Empréstimos Vencendo:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                        dayLoans.forEach { loan ->
                            val isPaid = loan.isPaidInMonth(monthKey)
                            Card(
                                shape = RoundedCornerShape(10.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(loan.title, fontWeight = FontWeight.SemiBold)
                                        Text("${loan.paidInstallments}/${loan.totalInstallments} parcelas", style = MaterialTheme.typography.labelSmall)
                                    }
                                    Text(
                                        text = currencyFormatter.format(loan.installmentAmount),
                                        fontWeight = FontWeight.Bold,
                                        color = if (isPaid) IncomeGreen else WarningAmber
                                    )
                                }
                            }
                        }
                    }

                    if (dayCards.isNotEmpty()) {
                        Text("Faturas de Cartão com Vencimento Hoje:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                        dayCards.forEach { card ->
                            Card(
                                shape = RoundedCornerShape(10.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${card.name} (•••• ${card.lastDigits.ifBlank { "0000" }})", fontWeight = FontWeight.SemiBold)
                                        Text("Fecha dia ${card.closingDay}", style = MaterialTheme.typography.labelSmall)
                                    }
                                    Text(
                                        text = currencyFormatter.format(card.currentInvoice),
                                        fontWeight = FontWeight.Bold,
                                        color = ExpenseRed
                                    )
                                }
                            }
                        }
                    }

                    if (!isSalarioDay && dayBills.isEmpty() && dayLoans.isEmpty() && dayCards.isEmpty()) {
                        Text(
                            text = "Nenhum vencimento ou conta fixa programada para o dia $day.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = { selectedCalendarDay = null }) {
                    Text("OK")
                }
            }
        )
    }

    // --- Modal: Calculadora Inteligente "Posso Comprar?" ---
    if (showCanIBuyDialog) {
        var itemName by remember { mutableStateOf("") }
        var itemTotalPriceDigits by remember { mutableStateOf("") }
        var itemInstallmentsText by remember { mutableStateOf("10") }

        val price = CurrencyInputFormatter.doubleFromDigits(itemTotalPriceDigits)
        val count = itemInstallmentsText.toIntOrNull()?.coerceIn(1, 120) ?: 1
        val monthlyInstallment = if (count > 0) price / count else price
        val projectedBalanceAfter = balance - monthlyInstallment
        val projectedExpenseWithNew = totalExpense + monthlyInstallment

        AlertDialog(
            onDismissRequest = { showCanIBuyDialog = false },
            title = { Text("Simulador: Posso Comprar?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Teste se uma nova compra à vista ou parcelada cabe no seu orçamento considerando suas contas fixas e empréstimos:",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = itemName,
                        onValueChange = { itemName = it },
                        label = { Text("O que você quer comprar? (ex: TV, Celular)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FinancIACurrencyField(
                            valueDigits = itemTotalPriceDigits,
                            onValueDigitsChange = { itemTotalPriceDigits = it },
                            label = "Valor Total",
                            modifier = Modifier.weight(1.3f)
                        )
                        OutlinedTextField(
                            value = itemInstallmentsText,
                            onValueChange = { itemInstallmentsText = it.filter { ch -> ch.isDigit() }.take(3) },
                            label = { Text("Parcelas") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(0.7f)
                        )
                    }

                    if (price > 0.0) {
                        val verdictText = when {
                            projectedBalanceAfter < 0 ->
                                "🔴 Risco Alto: A parcela de ${currencyFormatter.format(monthlyInstallment)} deixaria seu saldo mensal negativo em ${currencyFormatter.format(projectedBalanceAfter)}."
                            monthlyBudget > 0 && projectedExpenseWithNew > monthlyBudget ->
                                "🟡 Atenção: Cabe no saldo, mas ultrapassa sua Meta de Teto Mensal (${currencyFormatter.format(monthlyBudget)})."
                            else ->
                                "🟢 Cabe no Orçamento! Parcela de ${currencyFormatter.format(monthlyInstallment)}/mês • Saldo livre projetado: ${currencyFormatter.format(projectedBalanceAfter)}."
                        }
                        val verdictColor = when {
                            projectedBalanceAfter < 0 -> ExpenseRed
                            monthlyBudget > 0 && projectedExpenseWithNew > monthlyBudget -> WarningAmber
                            else -> IncomeGreen
                        }
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = verdictColor.copy(alpha = 0.12f)
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = verdictText,
                                modifier = Modifier.padding(12.dp),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = verdictColor
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            if (price > 0.0) {
                                val bestMonth = futureProjections.minByOrNull { it.totalCommitted }?.monthLabel
                                    ?: "Próximo mês com menor comprometimento"
                                onSaveWishlistItem(
                                    WishlistItem(
                                        title = itemName.ifBlank { "Item Planejado" },
                                        totalPrice = price,
                                        installments = count,
                                        bestMonthHint = "Melhor mês projetado: $bestMonth"
                                    )
                                )
                                showCanIBuyDialog = false
                                Toast.makeText(context, "Salvo na sua Lista de Desejos!", Toast.LENGTH_SHORT).show()
                            }
                        },
                        enabled = price > 0.0
                    ) {
                        Icon(Icons.Default.ShoppingCart, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Salvar Desejo")
                    }

                    Button(
                        onClick = {
                            val query = "Estou pensando em comprar '${itemName.ifBlank { "um item" }}' por ${currencyFormatter.format(price)} em ${count}x (${currencyFormatter.format(monthlyInstallment)}/mês). Analisando minhas contas fixas, empréstimos e saldo, vale a pena comprar agora ou melhor esperar?"
                            showCanIBuyDialog = false
                            onAskAiCanIBuy(query)
                        },
                        enabled = price > 0.0
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("IA")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showCanIBuyDialog = false }) {
                    Text("Fechar")
                }
            }
        )
    }

    // Modal de Renegociação da Fatura do Cartão
    if (showRenegotiateCardDialog) {
        var cardName by remember { mutableStateOf("Renegociação Fatura Cartão ($currentMonthLabel)") }
        var instValueDigits by remember {
            mutableStateOf(CurrencyInputFormatter.digitsFromDouble(creditCardTotal / 12.0))
        }
        var countText by remember { mutableStateOf("12") }
        var dueDayText by remember { mutableStateOf("10") }
        val renegotiateCount = countText.toIntOrNull()?.coerceIn(1, 360) ?: 12
        val renegotiateInst = CurrencyInputFormatter.doubleFromDigits(instValueDigits)
        val renegotiateTotal = renegotiateInst * renegotiateCount

        AlertDialog(
            onDismissRequest = { showRenegotiateCardDialog = false },
            title = { Text("Parcelar / Renegociar Fatura do Cartão") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Transforme a fatura atual (${currencyFormatter.format(creditCardTotal)}) em um contrato de parcelamento ou renegociação na aba 'Fixas & Dívidas':",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = cardName,
                        onValueChange = { cardName = it },
                        label = { Text("Descrição do Acordo / Fatura") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = countText,
                        onValueChange = { countText = it.filter { ch -> ch.isDigit() }.take(3) },
                        label = { Text("Número de Parcelas (ex: 12, 24, 36)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    FinancIACurrencyField(
                        valueDigits = instValueDigits,
                        onValueDigitsChange = { instValueDigits = it },
                        label = "Valor Fixo da Parcela Mensal"
                    )
                    if (renegotiateInst > 0.0) {
                        Text(
                            text = "Total do acordo (${renegotiateCount}x): ${currencyFormatter.format(renegotiateTotal)}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = ExpenseRed
                        )
                    }
                    OutlinedTextField(
                        value = dueDayText,
                        onValueChange = { dueDayText = it.filter { ch -> ch.isDigit() }.take(2) },
                        label = { Text("Dia do Vencimento") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val instAmt = CurrencyInputFormatter.doubleFromDigits(instValueDigits)
                        val total = countText.toIntOrNull()?.coerceIn(1, 360) ?: 12
                        val day = dueDayText.toIntOrNull()?.coerceIn(1, 31) ?: 10
                        if (cardName.isNotBlank() && instAmt > 0.0) {
                            onConvertCardInvoiceToRenegotiation(
                                LoanContract(
                                    title = cardName.trim(),
                                    loanType = LoanType.RENEGOCIACAO_CARTAO.label,
                                    installmentAmount = instAmt,
                                    totalInstallments = total,
                                    paidInstallments = 0,
                                    dueDay = day
                                )
                            )
                            showRenegotiateCardDialog = false
                            onOpenFixedAndDebts()
                        }
                    }
                ) {
                    Text("Criar Renegociação")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRenegotiateCardDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }

    // Modal de Meta de Orçamento Individual por Categoria
    if (showCategoryBudgetDialog) {
        var selectedCatForBudget by remember { mutableStateOf(TransactionCategory.ALIMENTACAO.label) }
        var catLimitDigits by remember(selectedCatForBudget) {
            mutableStateOf(CurrencyInputFormatter.digitsFromDouble(categoryBudgets[selectedCatForBudget] ?: 0.0))
        }

        AlertDialog(
            onDismissRequest = { showCategoryBudgetDialog = false },
            title = { Text("Teto de Gastos por Categoria") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Escolha a categoria na caixa abaixo e defina o limite mensal para ela (deixe vazio para remover o limite):",
                        style = MaterialTheme.typography.bodySmall
                    )
                    FinancIADropdownField(
                        label = "Categoria",
                        selectedValue = selectedCatForBudget,
                        options = AccountScopeResolver.availableCategoriesForMode(
                            customCategories = customCategories,
                            expensesOnly = true
                        ),
                        onOptionSelected = {
                            selectedCatForBudget = it
                            catLimitDigits = CurrencyInputFormatter.digitsFromDouble(categoryBudgets[it] ?: 0.0)
                        },
                        optionIconProvider = { CategoryIconMapper.getIcon(it) }
                    )
                    FinancIACurrencyField(
                        valueDigits = catLimitDigits,
                        onValueDigitsChange = { catLimitDigits = it },
                        label = "Limite Mensal da Categoria"
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val lim = CurrencyInputFormatter.doubleFromDigits(catLimitDigits)
                        onSaveCategoryBudget(selectedCatForBudget, lim)
                        showCategoryBudgetDialog = false
                    }
                ) {
                    Text("Salvar Limite da Categoria")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCategoryBudgetDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }

    // Modal de Meta de Orçamento Mensal
    if (showBudgetDialog) {
        var budgetDigits by remember {
            mutableStateOf(CurrencyInputFormatter.digitsFromDouble(monthlyBudget))
        }
        AlertDialog(
            onDismissRequest = { showBudgetDialog = false },
            title = { Text("Meta de Teto de Gastos Mensal") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Defina quanto você planeja gastar no máximo por mês. O FinancIA exibirá alertas visuais conforme seus gastos avançarem.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    FinancIACurrencyField(
                        valueDigits = budgetDigits,
                        onValueDigitsChange = { budgetDigits = it },
                        label = "Limite Mensal"
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val value = CurrencyInputFormatter.doubleFromDigits(budgetDigits)
                    onSaveMonthlyBudget(value)
                    showBudgetDialog = false
                }) {
                    Text("Salvar Meta")
                }
            },
            dismissButton = {
                TextButton(onClick = { showBudgetDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }

    // Modal de Edição de Transação (com DatePicker, Seletor de Conta/Banco e Propagação em Série)
    if (editingTransaction != null) {
        val txToEdit = editingTransaction!!
        val seriesCount = remember(txToEdit) { seriesCountProvider(txToEdit) }
        var applyToAllInstallments by remember(txToEdit) { mutableStateOf(true) }
        var editTitle by remember(txToEdit) { mutableStateOf(txToEdit.title) }
        var editAmountDigits by remember(txToEdit) {
            mutableStateOf(CurrencyInputFormatter.digitsFromDouble(txToEdit.amount))
        }
        var editCategory by remember(txToEdit) { mutableStateOf(txToEdit.category) }
        var editPayment by remember(txToEdit) { mutableStateOf(txToEdit.paymentMethod) }
        var editAccount by remember(txToEdit) { mutableStateOf(txToEdit.displayAccountGroup) }
        var editDateTimestamp by remember(txToEdit) { mutableLongStateOf(txToEdit.dateTimestamp) }
        var editNotes by remember(txToEdit) { mutableStateOf(txToEdit.notes) }

        AlertDialog(
            onDismissRequest = { editingTransaction = null },
            title = { Text("Editar Lançamento") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (seriesCount > 1) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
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
                                        text = "Editar todas as $seriesCount parcelas",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = if (applyToAllInstallments) {
                                            "Atualiza valor, nome e dados em todos os meses da série"
                                        } else {
                                            "Altera somente este mês"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Switch(
                                    checked = applyToAllInstallments,
                                    onCheckedChange = { applyToAllInstallments = it }
                                )
                            }
                        }
                    }
                    FinancIATextField(
                        value = editTitle,
                        onValueChange = { editTitle = it },
                        label = "Descrição"
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FinancIACurrencyField(
                            valueDigits = editAmountDigits,
                            onValueDigitsChange = { editAmountDigits = it },
                            label = "Valor",
                            modifier = Modifier.weight(1f)
                        )
                        FinancIADatePickerField(
                            label = "Data",
                            selectedTimestamp = editDateTimestamp,
                            onDateSelected = { editDateTimestamp = it },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    FinancIADropdownField(
                        label = "Categoria",
                        selectedValue = editCategory,
                        options = AccountScopeResolver.availableCategoriesForMode(customCategories),
                        onOptionSelected = { editCategory = it },
                        optionIconProvider = { CategoryIconMapper.getIcon(it) }
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (!txToEdit.isFixedBillEntry) {
                            val editAccountOptions = AccountScopeResolver.availableAccountsForMode(
                                isCoupleMode = isCoupleMode,
                                creditCards = creditCards,
                                customAccounts = customAccounts
                            )
                            FinancIADropdownField(
                                label = if (editPayment.equals("Cartão de Crédito", ignoreCase = true) && creditCards.isNotEmpty()) {
                                    "Cartão / Conta"
                                } else {
                                    "Conta / Banco"
                                },
                                selectedValue = editAccount,
                                options = editAccountOptions,
                                onOptionSelected = { editAccount = it },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        FinancIADropdownField(
                            label = "Pagamento",
                            selectedValue = editPayment,
                            options = listOf("Pix", "Cartão de Crédito", "Cartão de Débito", "Boleto", "Dinheiro"),
                            onOptionSelected = { editPayment = it },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    FinancIATextField(
                        value = editNotes,
                        onValueChange = { editNotes = it },
                        label = "Observações",
                        singleLine = false,
                        maxLines = 2
                    )
                    OutlinedButton(
                        onClick = {
                            onDuplicateTransaction(txToEdit)
                            editingTransaction = null
                            Toast.makeText(
                                context,
                                "Cópia de '${txToEdit.title}' criada para hoje!",
                                Toast.LENGTH_SHORT
                            ).show()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Duplicar para Hoje (criar cópia)", maxLines = 1)
                    }
                    if (sharedSpaceId.isNotBlank()) {
                        val targetLabel = if (isCoupleMode) "Conta Pessoal" else "Conta Conjunta"
                        OutlinedButton(
                            onClick = {
                                onMoveTransactionToOtherSpace(txToEdit)
                                editingTransaction = null
                                Toast.makeText(
                                    context,
                                    "Lançamento movido para $targetLabel!",
                                    Toast.LENGTH_SHORT
                                ).show()
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = if (isCoupleMode) Icons.Default.Person else Icons.Default.Favorite,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Mover para $targetLabel", maxLines = 1)
                        }
                    }
                    if (txToEdit.isRecurring && txToEdit.recurrenceEndTimestamp == 0L) {
                        OutlinedButton(
                            onClick = {
                                onStopRecurringTransaction(txToEdit)
                                editingTransaction = null
                                Toast.makeText(
                                    context,
                                    "Recorrência encerrada a partir de $currentMonthLabel (histórico preservado).",
                                    Toast.LENGTH_LONG
                                ).show()
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Repeat,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Parar recorrência a partir deste mês",
                                color = MaterialTheme.colorScheme.error,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val parsedAmt = CurrencyInputFormatter.doubleFromDigits(editAmountDigits)
                    val newAmt = if (parsedAmt > 0.0) parsedAmt else txToEdit.amount
                    if (editTitle.isNotBlank() && newAmt > 0) {
                        onEditTransaction(
                            txToEdit,
                            txToEdit.copy(
                                title = editTitle.trim(),
                                amount = newAmt,
                                category = editCategory.trim(),
                                paymentMethod = editPayment.trim(),
                                accountName = editAccount.trim(),
                                dateTimestamp = editDateTimestamp,
                                notes = editNotes.trim()
                            ),
                            seriesCount > 1 && applyToAllInstallments
                        )
                        editingTransaction = null
                    }
                }) {
                    Text("Salvar Alterações")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingTransaction = null }) {
                    Text("Cancelar")
                }
            }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Cabeçalho Premium com Avatar/Iniciais + Saudação Dinâmica + Botão "Posso Comprar?"
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val initial = userName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "F"
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(colors = listOf(EmeraldPrimary, AiPurple))
                            )
                            .clickable { onOpenProfile() },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = initial,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onOpenProfile() }
                    ) {
                        Text(
                            text = "$greeting, ${userName.split(" ").firstOrNull() ?: "Alisson"} 👋",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val quickStatus = when {
                            sharedSpaceId.isNotBlank() && isViewingSharedSpace -> "💑 Conta Conjunta • $sharedSpaceId"
                            sharedSpaceId.isNotBlank() && !isViewingSharedSpace -> "👤 Conta Pessoal"
                            pendingFixedBillsCount > 0 -> "$pendingFixedBillsCount conta(s) fixa(s) no mês"
                            pendingLoansCount > 0 -> "$pendingLoansCount parcela(s) ativa(s) no mês"
                            else -> "Toque para abrir Perfil & Idioma"
                        }
                        Text(
                            text = quickStatus,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (sharedSpaceId.isNotBlank() && isViewingSharedSpace) Color(0xFFEC4899)
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // 2. Seletor de Mês/Ano Split + Simulador "Posso Comprar?" (PDF/CSV/Extrato movidos para Configurações)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FinancIAPeriodSplitSelector(
                    periodLabel = currentMonthLabel,
                    onPrevious = onPreviousMonth,
                    onNext = onNextMonth,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AssistChip(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            showCanIBuyDialog = true
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Calculate,
                                contentDescription = null,
                                tint = AiPurple,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = AiPurple.copy(alpha = 0.12f),
                            labelColor = MaterialTheme.colorScheme.onSurface
                        ),
                        border = BorderStroke(1.dp, AiPurple.copy(alpha = 0.45f)),
                        label = {
                            Text(
                                text = "Posso Comprar?",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    )

                    AssistChip(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            showAnnualSummaryDialog = true
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Timeline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = {
                            Text(
                                text = "Balanço $selectedYear",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    )

                    AssistChip(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            val msg = InstallmentSeriesHelper.buildMonthlyWhatsAppSummary(
                                monthLabel = currentMonthLabel,
                                isCoupleMode = isCoupleMode,
                                totalIncome = totalIncome,
                                paidExpense = paidExpense,
                                pendingExpense = pendingExpense,
                                categoryBreakdown = categoryBreakdown.map { it.key to it.value }
                            )
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, msg)
                            }
                            context.startActivity(
                                Intent.createChooser(sendIntent, "Compartilhar resumo no WhatsApp").apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = null,
                                tint = IncomeGreen,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = {
                            Text(
                                text = "Resumo WhatsApp",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    )
                }
            }
        }

        // 3. Cartão de Saldo Principal com Modo Privacidade (Olhinho)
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
                        .padding(22.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (pendingExpense > 0.0) {
                                    "Saldo Previsto de $currentMonthLabel"
                                } else {
                                    "Saldo de $currentMonthLabel"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                            IconButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onTogglePrivacyMode()
                                },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = if (isPrivacyMode) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = "Alternar Modo Privacidade",
                                    tint = Color.White
                                )
                            }
                        }

                        Text(
                            text = formatMoney(balance),
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )

                        Spacer(modifier = Modifier.height(18.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            SummaryMetricItem(
                                label = "Receitas",
                                amountText = formatMoney(totalIncome),
                                isIncome = true
                            )
                            SummaryMetricItem(
                                label = "Despesas",
                                amountText = formatMoney(totalExpense),
                                isIncome = false
                            )
                        }

                        if (pendingExpense > 0.0) {
                            Spacer(modifier = Modifier.height(14.dp))
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                color = Color.White.copy(alpha = 0.14f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "✅ Pago: ${formatMoney(paidExpense)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color(0xFFA7F3D0),
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                        Text(
                                            text = "⏳ A pagar: ${formatMoney(pendingExpense)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color(0xFFFDE68A),
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                    Text(
                                        text = "Saldo atual (só pagos): ${formatMoney(currentPaidBalance)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.9f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        if (totalIncome <= 0.0) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                onClick = { showQuickSalaryDialog = true },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = Color.White.copy(alpha = 0.16f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "💡 + Ativar Salário / Receita Fixa Mensal",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFA7F3D0),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(
                                        imageVector = Icons.Default.ChevronRight,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3c. Radar "Próximos Vencimentos (7 dias)" — Contas Fixas + Dívidas + Faturas de Cartão
        if (upcomingDueRadar.items.isNotEmpty()) {
            item {
                val hasUrgent = upcomingDueRadar.overdueCount > 0 || upcomingDueRadar.dueTodayCount > 0
                val accentColor = if (upcomingDueRadar.overdueCount > 0) ExpenseRed
                else if (upcomingDueRadar.dueTodayCount > 0) WarningAmber
                else MaterialTheme.colorScheme.primary

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (hasUrgent) "⏰ Vencimentos Próximos (7 dias)" else "📅 Próximos Vencimentos (7 dias)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = accentColor
                                )
                                Text(
                                    text = "Você vai precisar de ${formatMoney(upcomingDueRadar.totalAmount)} nos próximos dias",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = formatMoney(upcomingDueRadar.totalAmount),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = accentColor,
                                maxLines = 1,
                                softWrap = false
                            )
                        }

                        upcomingDueRadar.items.take(4).forEach { dueItem ->
                            val dotColor = when {
                                dueItem.daysUntilDue < 0 -> ExpenseRed
                                dueItem.daysUntilDue == 0 -> WarningAmber
                                else -> MaterialTheme.colorScheme.primary
                            }
                            Surface(
                                onClick = {
                                    if (dueItem.sourceType == UpcomingDueSource.CREDIT_CARD) {
                                        creditCards.firstOrNull { it.id == dueItem.cardId }?.let { cardToDetailDialog = it }
                                    } else {
                                        onOpenFixedAndDebts()
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(dotColor)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column {
                                            Text(
                                                text = dueItem.title,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = UpcomingDueRadarCalculator.dueLabel(dueItem),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = dotColor
                                            )
                                        }
                                    }
                                    Text(
                                        text = if (dueItem.amount > 0.0) formatMoney(dueItem.amount) else "Informar valor",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (dueItem.amount > 0.0) ExpenseRed else WarningAmber,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3b. Fila de Revisão de Notificações Bancárias (Pix / Compras capturadas para confirmar ou ignorar)
        if (pendingBankCaptures.isNotEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, AiPurple.copy(alpha = 0.45f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.NotificationsActive,
                                    contentDescription = null,
                                    tint = AiPurple,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Revisar Notificações (${pendingBankCaptures.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (pendingBankCaptures.size > 1) {
                                TextButton(onClick = onClearAllPendingBankCaptures) {
                                    Text(
                                        text = "Limpar",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }

                        pendingBankCaptures.take(5).forEach { capture ->
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = capture.title,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${formatMoney(capture.amount)} • ${capture.accountName} • ${capture.category}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (capture.type.equals("INCOME", ignoreCase = true)) IncomeGreen else ExpenseRed,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(
                                        onClick = { onApprovePendingBankCapture(capture) },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "Confirmar lançamento",
                                            tint = IncomeGreen,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDismissPendingBankCapture(capture.id) },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Ignorar notificação",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3.00 Alertas Inteligentes (Duplicidades & Variações acima da média)
        if (spendingAlerts.isNotEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = WarningAmber.copy(alpha = 0.12f)
                    ),
                    border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.4f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = null,
                                tint = WarningAmber,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Alertas Inteligentes (${spendingAlerts.size})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = WarningAmber
                            )
                        }
                        spendingAlerts.forEach { alert ->
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "• ${alert.title}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (alert.severity == SpendingAlertSeverity.WARNING) ExpenseRed
                                    else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = alert.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3.01 Calendário Financeiro Mensal de Vencimentos (exibido dentro de Análises Avançadas)
        if (isAdvancedAnalyticsExpanded && dashboardVisibility.showCalendar) item {
            val cal = remember(selectedMonth, selectedYear) {
                Calendar.getInstance().apply {
                    set(Calendar.YEAR, selectedYear)
                    set(Calendar.MONTH, selectedMonth)
                    set(Calendar.DAY_OF_MONTH, 1)
                }
            }
            val daysInMonth = remember(selectedMonth, selectedYear) {
                cal.getActualMaximum(Calendar.DAY_OF_MONTH)
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.CalendarMonth,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Calendário de Vencimentos ($currentMonthLabel)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        IconButton(
                            onClick = { isCalendarExpanded = !isCalendarExpanded },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = if (isCalendarExpanded) Icons.Default.ChevronLeft else Icons.Default.ChevronRight,
                                contentDescription = "Expandir ou recolher calendário"
                            )
                        }
                    }

                    if (isCalendarExpanded) {
                        Text(
                            text = "Toque em qualquer dia para ver o que vence ou foi pago naquela data:",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        // Legenda rápida
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(IncomeGreen))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Salário (Dia $payDay)", style = MaterialTheme.typography.labelSmall)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(ExpenseRed))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Conta Fixa", style = MaterialTheme.typography.labelSmall)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(WarningAmber))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Parcela / Dívida", style = MaterialTheme.typography.labelSmall)
                            }
                        }

                        // Carrossel horizontal de dias do mês
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            for (day in 1..daysInMonth) {
                                val isToday = (day == todayDay && selectedMonth == Calendar.getInstance().get(Calendar.MONTH) && selectedYear == Calendar.getInstance().get(Calendar.YEAR))
                                val isSalario = (day == payDay)
                                val hasFixed = fixedBills.any { it.dueDay == day }
                                val hasLoan = loans.any { it.dueDay == day && it.remainingInstallments > 0 }
                                val hasCard = creditCards.any { it.dueDay == day }

                                Card(
                                    onClick = { selectedCalendarDay = day },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isToday) MaterialTheme.colorScheme.primaryContainer
                                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                    ),
                                    modifier = Modifier
                                        .size(width = 48.dp, height = 62.dp)
                                        .border(
                                            width = if (isToday) 2.dp else 1.dp,
                                            color = if (isToday) MaterialTheme.colorScheme.primary else Color.Transparent,
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxSize().padding(4.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = day.toString(),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = if (isToday) FontWeight.ExtraBold else FontWeight.Bold,
                                            color = if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                        )
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (isSalario) {
                                                Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(IncomeGreen))
                                            }
                                            if (hasFixed) {
                                                Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(ExpenseRed))
                                            }
                                            if (hasLoan) {
                                                Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(WarningAmber))
                                            }
                                            if (hasCard) {
                                                Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(AiPurple))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3.02 Carrossel Visual de Cartões de Crédito (Apple Wallet / Nubank Style)
        if (dashboardVisibility.showCreditCards) item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.CreditCard,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Meus Cartões de Crédito (${creditCards.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    TextButton(onClick = { showAddCardDialog = true }) {
                        Text("+ Novo Cartão", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (creditCards.isEmpty()) {
                        // Card de incentivo / exemplo
                        Card(
                            onClick = { showAddCardDialog = true },
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                            modifier = Modifier.width(260.dp).height(145.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize().padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(Icons.Default.CreditCard, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
                                Spacer(modifier = Modifier.height(6.dp))
                                Text("Cadastrar Cartão de Crédito", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("Acompanhe limite, fatura e vencimento", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    } else {
                        creditCards.forEach { card ->
                            val cardColor = Color(card.colorHex)
                            val usagePct = (card.usageFraction * 100).toInt()

                            Card(
                                onClick = { cardToDetailDialog = card },
                                shape = RoundedCornerShape(18.dp),
                                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                                modifier = Modifier.width(270.dp).height(155.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.linearGradient(
                                                colors = listOf(cardColor, cardColor.copy(alpha = 0.75f), Color(0xFF0F172A))
                                            )
                                        )
                                        .padding(14.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxSize(),
                                        verticalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                // Chip dourado virtual desenhado
                                                Box(
                                                    modifier = Modifier
                                                        .size(width = 24.dp, height = 18.dp)
                                                        .clip(RoundedCornerShape(4.dp))
                                                        .background(Color(0xFFFFD700))
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = card.name,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color.White,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Text(
                                                text = "•••• ${card.lastDigits.ifBlank { "0000" }}",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White.copy(alpha = 0.85f)
                                            )
                                        }

                                        Column {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = "Fatura: ${formatMoney(card.currentInvoice)}",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color.White
                                                )
                                                Text(
                                                    text = "Disp: ${formatMoney(card.limitAvailable)}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color.White.copy(alpha = 0.8f)
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(4.dp))
                                            LinearProgressIndicator(
                                                progress = { card.usageFraction },
                                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                                                color = if (usagePct > 80) ExpenseRed else IncomeGreen,
                                                trackColor = Color.White.copy(alpha = 0.25f)
                                            )
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "Fecha ${card.closingDay} • Vence ${card.dueDay}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White.copy(alpha = 0.78f),
                                                maxLines = 1
                                            )
                                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                                TextButton(
                                                    onClick = { cardToAddItemDialog = card },
                                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                                                ) {
                                                    Text("+ Lançar", color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
                                                }
                                                TextButton(
                                                    onClick = { cardToPayDialog = card },
                                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                                                ) {
                                                    Text("Pagar", color = Color(0xFFA7F3D0), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Card extra para adicionar mais
                        Card(
                            onClick = { showAddCardDialog = true },
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
                            modifier = Modifier.width(110.dp).height(155.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize().padding(8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(Icons.Default.CreditCard, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("+ Cartão", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // 3.03 Caixinhas & Metas de Economia (exibido dentro de Análises Avançadas)
        if (isAdvancedAnalyticsExpanded && dashboardVisibility.showSavingsGoals && savingsGoals.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("🐷", style = MaterialTheme.typography.titleMedium)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Caixinhas & Metas de Sonhos (${savingsGoals.size})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        TextButton(onClick = onOpenFixedAndDebts) {
                            Text("Ver Todas", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        savingsGoals.forEach { goal ->
                            val pct = (goal.progressFraction * 100).toInt()
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                modifier = Modifier
                                    .width(220.dp)
                                    .border(1.dp, IncomeGreen.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = goal.title,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = "$pct%",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = IncomeGreen
                                        )
                                    }

                                    LinearProgressIndicator(
                                        progress = { goal.progressFraction },
                                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                                        color = IncomeGreen
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(
                                                text = formatMoney(goal.currentAmount),
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = IncomeGreen
                                            )
                                            Text(
                                                text = "Meta: ${formatMoney(goal.targetAmount)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Button(
                                            onClick = { goalToDepositDialog = goal },
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text("+ Guardar", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3.1 Mini-Cards Coloridos de Saldo por Banco / Conta (Nubank, Inter, Itaú, Carteira...)
        if (bankAccountsSummary.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Movimentação por Conta / Banco (Toque para filtrar)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        if (selectedAccountFilter != "Todas") {
                            TextButton(onClick = { selectedAccountFilter = "Todas" }) {
                                Text("Mostrar Todas", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        bankAccountsSummary.forEach { (accName, accIncome, accExpense) ->
                            val bankOpt = BankAccountOption.fromLabel(accName)
                            val bankColor = Color(bankOpt.colorHex)
                            val isSelected = selectedAccountFilter.equals(accName, ignoreCase = true)
                            val netAcc = accIncome - accExpense

                            Card(
                                onClick = {
                                    selectedAccountFilter = if (isSelected) "Todas" else accName
                                },
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isSelected) {
                                        bankColor.copy(alpha = 0.25f)
                                    } else {
                                        MaterialTheme.colorScheme.surface
                                    }
                                ),
                                modifier = Modifier
                                    .width(155.dp)
                                    .border(
                                        width = if (isSelected) 2.dp else 1.dp,
                                        color = if (isSelected) bankColor else bankColor.copy(alpha = 0.4f),
                                        shape = RoundedCornerShape(16.dp)
                                    )
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(bankColor)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = accName,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = formatMoney(netAcc),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (netAcc >= 0) IncomeGreen else ExpenseRed
                                    )
                                    Text(
                                        text = "Saídas: ${formatMoney(accExpense)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Botão recolhível "Análises Avançadas & Extras" — deixa o Início limpo e focado no dia a dia
        item {
            Surface(
                onClick = { isAdvancedAnalyticsExpanded = !isAdvancedAnalyticsExpanded },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isAdvancedAnalyticsExpanded) "📊 Ocultar Análises Avançadas" else "📊 Análises Avançadas & Metas",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Calendário, Projeção 3 Meses, Regra 50-30-20, 6 Meses, Caixinhas e Orçamento",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = if (isAdvancedAnalyticsExpanded) "▲" else "▼",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // 3.2 Projeção de Saldo Futuro (Próximos 3 Meses: Fixas + Empréstimos + Parcelas)
        if (isAdvancedAnalyticsExpanded && dashboardVisibility.showFutureProjection && futureProjections.any { it.totalCommitted > 0 }) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Timeline,
                                contentDescription = null,
                                tint = AiPurple,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Projeção dos Próximos 3 Meses (Fixas + Parcelas)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            futureProjections.forEach { proj ->
                                Card(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                    )
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = proj.monthLabel,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = formatMoney(proj.totalCommitted),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                        if (proj.finishingInstallmentsCount > 0) {
                                            Text(
                                                text = "🎉 ${proj.finishingInstallmentsCount} parc. acaba!",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = IncomeGreen
                                            )
                                        } else {
                                            Text(
                                                text = "Comprometido",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3.3 Lista de Compras / Desejos Planejados (Wishlist)
        if (isAdvancedAnalyticsExpanded && dashboardVisibility.showWishlist && wishlist.isNotEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.ShoppingCart,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Lista de Compras Planejadas (${wishlist.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            TextButton(onClick = { showCanIBuyDialog = true }) {
                                Text("+ Simular Item", style = MaterialTheme.typography.labelSmall)
                            }
                        }

                        wishlist.forEach { wish ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${wish.title} (${wish.installments}x de ${formatMoney(wish.monthlyInstallment)})",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (wish.bestMonthHint.isNotBlank()) {
                                        Text(
                                            text = "💡 ${wish.bestMonthHint}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = IncomeGreen
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { onDeleteWishlistItem(wish.id) },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.DeleteOutline,
                                        contentDescription = "Remover desejo",
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 5. Termômetro Fixas vs. Variáveis + Regra 50-30-20 Automatizada
        if (isAdvancedAnalyticsExpanded && dashboardVisibility.showRule503020) item {
            val fixedRatioTarget = if (totalExpense > 0) (fixedAndDebtExpense / totalExpense).toFloat().coerceIn(0f, 1f) else 0.5f
            val animatedFixedRatio by animateFloatAsState(
                targetValue = fixedRatioTarget,
                animationSpec = tween(700),
                label = "fixedRatio"
            )

            Card(
                onClick = onOpenFixedAndDebts,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.WaterDrop,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Termômetro Fixas vs. Variáveis & Regra 50-30-20",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "50% Fixas Essenciais",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = formatMoney(essentialFixedExpense),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF8B5CF6)
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "30% Variáveis",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = formatMoney(variableExpense),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFF97316)
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "20% Dívidas/Metas",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = formatMoney(debtExpense + totalSavedInGoals),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFE11D48)
                            )
                        }
                    }

                    LinearProgressIndicator(
                        progress = { animatedFixedRatio },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = Color(0xFF8B5CF6),
                        trackColor = Color(0xFFF97316).copy(alpha = 0.35f)
                    )

                    val alertText = buildString {
                        if (pendingFixedBillsCount > 0) {
                            append("⏳ $pendingFixedBillsCount conta(s) fixa(s) pendente(s) de pagamento ")
                        }
                        if (pendingLoansCount > 0) {
                            append("• $pendingLoansCount parcela(s) de empréstimo em aberto")
                        }
                        if (isEmpty()) {
                            append("Toque para abrir Contas Fixas (Água/Luz), Empréstimos, Caixinhas e Quem te Deve")
                        }
                    }
                    Text(
                        text = alertText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        // 6. Gráfico de Barras Comparativo (Evolução dos Últimos 6 Meses)
        if (isAdvancedAnalyticsExpanded && dashboardVisibility.showSixMonthsChart && sixMonthsStats.any { it.income > 0 || it.totalExpense > 0 }) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.PieChart,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Evolução Mensal (Últimos 6 Meses)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        val maxBarValue = remember(sixMonthsStats) {
                            sixMonthsStats.maxOfOrNull { maxOf(it.income, it.totalExpense) }?.coerceAtLeast(1.0) ?: 1.0
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(110.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            sixMonthsStats.forEach { stat ->
                                val incomeFrac = (stat.income / maxBarValue).toFloat().coerceIn(0.04f, 1f)
                                val expFrac = (stat.totalExpense / maxBarValue).toFloat().coerceIn(0.04f, 1f)

                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Bottom,
                                    modifier = Modifier.fillMaxHeight()
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.Bottom,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        // Barra de Receita
                                        Box(
                                            modifier = Modifier
                                                .width(10.dp)
                                                .fillMaxHeight(if (stat.income > 0) incomeFrac else 0.03f)
                                                .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                                .background(IncomeGreen)
                                        )
                                        // Barra de Despesa Total
                                        Box(
                                            modifier = Modifier
                                                .width(10.dp)
                                                .fillMaxHeight(if (stat.totalExpense > 0) expFrac else 0.03f)
                                                .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                                .background(ExpenseRed)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = stat.monthLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(IncomeGreen))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Receitas", style = MaterialTheme.typography.labelSmall)
                            Spacer(modifier = Modifier.width(16.dp))
                            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(ExpenseRed))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Despesas (Fixas + Variáveis)", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }

        // 7. Card de Fatura do Cartão de Crédito
        if (isAdvancedAnalyticsExpanded && creditCardTotal > 0.0) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFD97706).copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CreditCard,
                                    contentDescription = null,
                                    tint = Color(0xFFD97706)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Fatura Cartão de Crédito",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = formatMoney(creditCardTotal),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = ExpenseRed
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = { showRenegotiateCardDialog = true },
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Renegociar / Parcelar", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }

        // 8. Card de Meta de Orçamento Mensal + Score de Saúde Financeira IA
        if (isAdvancedAnalyticsExpanded) item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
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
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = AiPurple,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Saúde Financeira: $healthScore/100",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        TextButton(onClick = { showBudgetDialog = true }) {
                            Text(if (monthlyBudget > 0) "Editar Meta" else "Definir Meta Mensal")
                        }
                    }

                    if (monthlyBudget > 0) {
                        val budgetProgressTarget = (totalExpense / monthlyBudget).toFloat().coerceIn(0f, 1f)
                        val animatedBudgetProgress by animateFloatAsState(
                            targetValue = budgetProgressTarget,
                            animationSpec = tween(700),
                            label = "budgetProgress"
                        )
                        val barColor = when {
                            budgetProgressTarget >= 0.9f -> ExpenseRed
                            budgetProgressTarget >= 0.75f -> WarningAmber
                            else -> IncomeGreen
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Gasto: ${formatMoney(totalExpense)}",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Text(
                                text = "Teto: ${formatMoney(monthlyBudget)} (${((totalExpense / monthlyBudget) * 100).toInt()}%)",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = barColor
                            )
                        }
                        LinearProgressIndicator(
                            progress = { animatedBudgetProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = barColor
                        )
                    } else {
                        Text(
                            text = "Toque em 'Definir Meta Mensal' para acompanhar seu limite de gastos com alertas automáticos.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // 9. Card de Automação Zero-Toque (Leitura Automática de Notificações Bancárias)
        if (isAdvancedAnalyticsExpanded || !isNotificationAccessEnabled) item {
            Card(
                onClick = {
                    if (!isNotificationAccessEnabled) {
                        BankNotificationService.openNotificationAccessSettings(context)
                    } else {
                        onOpenSmartAdd()
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(AiPurple.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isNotificationAccessEnabled) Icons.Default.AutoAwesome else Icons.Default.NotificationsActive,
                            contentDescription = null,
                            tint = AiPurple
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isNotificationAccessEnabled) {
                                "Automação Bancária Ativa + Lançamento IA"
                            } else {
                                "Ativar Captura Automática de Bancos (Nubank, Inter, Itaú...)"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isNotificationAccessEnabled) {
                                "Notificações de Pix/Cartão são lidas automaticamente. Toque para lançar por voz ou foto!"
                            } else {
                                "Toque aqui para autorizar o FinancIA a ler notificações de Pix e compras e lançar sozinho com IA."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // 10. Gráfico de Rosca (Donut Chart) + Despesas por Categoria
        if (categoryBreakdown.isNotEmpty() && totalExpense > 0) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Distribuição e Tetos por Categoria",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            TextButton(onClick = { showCategoryBudgetDialog = true }) {
                                Text(
                                    text = "Limite Categoria",
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier.size(112.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(modifier = Modifier.size(96.dp)) {
                                    var startAngle = -90f
                                    categoryBreakdown.forEach { (catName, sum) ->
                                        val sweep = ((sum / totalExpense) * 360f).toFloat()
                                        val catColor = Color(TransactionCategory.fromLabelOrName(catName).colorHex)
                                        drawArc(
                                            color = catColor,
                                            startAngle = startAngle,
                                            sweepAngle = sweep,
                                            useCenter = false,
                                            style = Stroke(width = 18.dp.toPx(), cap = StrokeCap.Butt)
                                        )
                                        startAngle += sweep
                                    }
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "${categoryBreakdown.size}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = "categ.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                categoryBreakdown.take(5).forEach { (category, sum) ->
                                    val pct = ((sum / totalExpense) * 100).toInt()
                                    val catColor = Color(TransactionCategory.fromLabelOrName(category).colorHex)
                                    val catLimit = categoryBudgets[category] ?: 0.0
                                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .padding(top = 4.dp)
                                                    .size(10.dp)
                                                    .clip(CircleShape)
                                                    .background(catColor)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(1.dp)
                                            ) {
                                                Text(
                                                    text = category,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = if (catLimit > 0) {
                                                        "${formatMoney(sum)} / ${formatMoney(catLimit)} ($pct%)"
                                                    } else {
                                                        "${formatMoney(sum)} ($pct%)"
                                                    },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Medium,
                                                    color = if (catLimit > 0 && sum > catLimit) ExpenseRed
                                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        if (catLimit > 0) {
                                            val catRatio = (sum / catLimit).toFloat().coerceIn(0f, 1f)
                                            LinearProgressIndicator(
                                                progress = { catRatio },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(4.dp)
                                                    .clip(RoundedCornerShape(2.dp)),
                                                color = when {
                                                    catRatio >= 1f -> ExpenseRed
                                                    catRatio >= 0.8f -> WarningAmber
                                                    else -> IncomeGreen
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 11. Busca + Filtros que abrem a Caixa para Selecionar (Dropdowns de Categoria, Tipo e Ordenação)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Filtrar e Pesquisar Lançamentos",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )

                    // Filtro Split Segmentado de 1 Toque (Todos | Despesas | Receitas | Dívidas) com Contadores
                    FinancIASegmentedFilter(
                        options = listOf("Todos", "Despesas", "Receitas", "Dívidas"),
                        selectedOption = when (selectedNatureFilter) {
                            "Apenas Despesas" -> "Despesas"
                            "Apenas Receitas" -> "Receitas"
                            "Empréstimos & Dívidas" -> "Dívidas"
                            else -> "Todos"
                        },
                        onOptionSelected = { chosen ->
                            selectedNatureFilter = when (chosen) {
                                "Despesas" -> "Apenas Despesas"
                                "Receitas" -> "Apenas Receitas"
                                "Dívidas" -> "Empréstimos & Dívidas"
                                else -> "Todos os Tipos"
                            }
                        },
                        counts = mapOf(
                            "Todos" to (nonCardTransactions.size + activeCardSummaries.size),
                            "Despesas" to (nonCardTransactions.count { !it.isIncome } + activeCardSummaries.size),
                            "Receitas" to nonCardTransactions.count { it.isIncome },
                            "Dívidas" to nonCardTransactions.count { it.isDebtNature }
                        ),
                        optionColors = mapOf(
                            "Todos" to MaterialTheme.colorScheme.primary,
                            "Despesas" to ExpenseRed,
                            "Receitas" to IncomeGreen,
                            "Dívidas" to AiPurple
                        )
                    )

                    FinancIATextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        label = "Pesquisar lançamento",
                        placeholder = "Digite nome, categoria ou observação...",
                        leadingIcon = Icons.Default.Search
                    )

                    // Caixa de Seleção Dropdown: Categoria + Conta/Banco
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FinancIADropdownField(
                            label = "Categoria",
                            selectedValue = selectedCategory ?: "Todas",
                            options = categoryDropdownOptions,
                            onOptionSelected = { chosen ->
                                onSelectCategory(if (chosen == "Todas") null else chosen)
                            },
                            optionIconProvider = { opt ->
                                if (opt == "Todas") Icons.Default.PieChart
                                else CategoryIconMapper.getIcon(opt)
                            },
                            optionColorProvider = { opt ->
                                if (opt == "Todas") EmeraldPrimary
                                else Color(TransactionCategory.fromLabelOrName(opt).colorHex)
                            },
                            modifier = Modifier.weight(1.05f)
                        )

                        FinancIADropdownField(
                            label = "Conta / Banco",
                            selectedValue = selectedAccountFilter,
                            options = accountDropdownOptions,
                            onOptionSelected = { selectedAccountFilter = it },
                            modifier = Modifier.weight(0.95f)
                        )
                    }

                    // Caixas de Seleção Lado a Lado: Tipo (Fixas/Variáveis/Receitas) + Ordenação
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FinancIADropdownField(
                            label = "Tipo",
                            selectedValue = selectedNatureFilter,
                            options = natureFilterOptions,
                            onOptionSelected = { selectedNatureFilter = it },
                            modifier = Modifier.weight(1f)
                        )
                        FinancIADropdownField(
                            label = "Ordenar por",
                            selectedValue = selectedSortOption,
                            options = sortOptions,
                            onOptionSelected = { selectedSortOption = it },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        if (filteredTransactions.isEmpty() && filteredCardInvoices.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Nenhum lançamento em $currentMonthLabel",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Use 'Meus Cartões' para lançar faturas e assinaturas, 'Fixas/Dívidas' para Água/Luz/Empréstimos, ou 'Lançar IA' para gastos do dia a dia.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            // Faturas consolidadas dos cartões cadastrados (1 linha limpa por cartão no histórico do mês)
            items(filteredCardInvoices, key = { "card_invoice_${it.card.id}" }) { summary ->
                val matchedSearchItem = if (searchQuery.isNotBlank()) {
                    summary.invoiceItems.firstOrNull {
                        it.title.contains(searchQuery, ignoreCase = true) ||
                            it.category.contains(searchQuery, ignoreCase = true)
                    }
                } else null

                CreditCardInvoiceRowCard(
                    summary = summary,
                    formattedGrossAmount = formatMoney(summary.grossInvoiceTotal),
                    formattedRemainingAmount = formatMoney(summary.remainingToPay),
                    matchedSearchTitle = matchedSearchItem?.title,
                    onOpenDetails = { cardToDetailDialog = summary.card },
                    onPayInvoice = { cardToPayDialog = summary.card }
                )
            }

            items(filteredTransactions, key = { it.id }) { tx ->
                val currentTx by rememberUpdatedState(tx)
                val dismissState = rememberSwipeToDismissBoxState(
                    confirmValueChange = { dismissValue ->
                        when (dismissValue) {
                            SwipeToDismissBoxValue.EndToStart -> {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onDeleteTransaction(currentTx.id)
                                true
                            }
                            SwipeToDismissBoxValue.StartToEnd -> {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                editingTransaction = currentTx
                                false
                            }
                            SwipeToDismissBoxValue.Settled -> false
                        }
                    }
                )

                SwipeToDismissBox(
                    state = dismissState,
                    enableDismissFromStartToEnd = true,
                    enableDismissFromEndToStart = true,
                    backgroundContent = {
                        val direction = dismissState.dismissDirection
                        val color by animateColorAsState(
                            targetValue = when (dismissState.targetValue) {
                                SwipeToDismissBoxValue.EndToStart -> ExpenseRed
                                SwipeToDismissBoxValue.StartToEnd -> MaterialTheme.colorScheme.primary
                                else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            },
                            label = "swipeBg"
                        )
                        val icon = when (direction) {
                            SwipeToDismissBoxValue.StartToEnd -> Icons.Default.Edit
                            SwipeToDismissBoxValue.EndToStart -> Icons.Default.Delete
                            else -> null
                        }
                        val alignment = when (direction) {
                            SwipeToDismissBoxValue.StartToEnd -> Alignment.CenterStart
                            SwipeToDismissBoxValue.EndToStart -> Alignment.CenterEnd
                            else -> Alignment.Center
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(16.dp))
                                .background(color)
                                .padding(horizontal = 20.dp),
                            contentAlignment = alignment
                        ) {
                            if (icon != null) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }
                ) {
                    TransactionRowCard(
                        transaction = tx,
                        formattedAmount = formatMoney(tx.amount),
                        formattedDate = dateFormatter.format(Date(tx.dateTimestamp)),
                        onEdit = { editingTransaction = tx },
                        onDelete = { onDeleteTransaction(tx.id) },
                        onTogglePaid = { onToggleTransactionPaid(tx) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryMetricItem(
    label: String,
    amountText: String,
    isIncome: Boolean
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.2f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isIncome) Icons.Default.ArrowUpward else Icons.Default.ArrowDownward,
                contentDescription = label,
                tint = if (isIncome) Color(0xFFA7F3D0) else Color(0xFFFECACA),
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.8f),
                maxLines = 1
            )
            Text(
                text = amountText,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun TransactionRowCard(
    transaction: FinancialTransaction,
    formattedAmount: String,
    formattedDate: String,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onTogglePaid: () -> Unit = {}
) {
    val categoryEnum = TransactionCategory.fromLabelOrName(transaction.category)
    val categoryColor = Color(categoryEnum.colorHex)
    val categoryIcon = CategoryIconMapper.getIcon(transaction.category)
    val amountColor = if (transaction.isIncome) IncomeGreen else ExpenseRed
    val hasInstallments = transaction.installmentCount > 1
    val cleanDisplayTitle = if (hasInstallments) {
        InstallmentSeriesHelper.stripInstallmentSuffix(transaction.title).ifBlank { transaction.title }
    } else {
        transaction.title
    }
    val showPaidChip = !transaction.isIncome && (hasInstallments || transaction.loanId.isNotBlank() || !transaction.isPaid)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onEdit() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Ícone Colorido Real da Categoria
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(categoryColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = categoryIcon,
                    contentDescription = transaction.category,
                    tint = categoryColor,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = cleanDisplayTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (hasInstallments) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = "${transaction.installmentIndex}/${transaction.installmentCount}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                    if (transaction.createdByAi) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = "Criado com IA",
                            tint = AiPurple,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    if (transaction.isFixedOrDebt && !hasInstallments) {
                        Icon(
                            imageVector = Icons.Default.Repeat,
                            contentDescription = "Despesa Fixa ou Parcela",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                val authorTag = if (transaction.authorName.isNotBlank()) " • ${transaction.authorName}" else ""
                val accountTag = if (transaction.isFixedBillEntry) "Fixa" else transaction.accountName
                Text(
                    text = "${transaction.category} • $accountTag • ${transaction.paymentMethod}$authorTag",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = formattedDate,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                        maxLines = 1
                    )
                    if (showPaidChip) {
                        val chipColor = if (transaction.isPaid) IncomeGreen else WarningAmber
                        Surface(
                            onClick = onTogglePaid,
                            shape = RoundedCornerShape(6.dp),
                            color = chipColor.copy(alpha = 0.16f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = if (transaction.isPaid) Icons.Default.CheckCircle else Icons.Default.Schedule,
                                    contentDescription = if (transaction.isPaid) "Pago" else "A pagar",
                                    tint = chipColor,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = if (transaction.isPaid) "Pago" else "A pagar",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = chipColor,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = (if (transaction.isIncome) "+ " else "- ") + formattedAmount,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = amountColor,
                    maxLines = 1,
                    softWrap = false
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Editar",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "Excluir",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CreditCardInvoiceRowCard(
    summary: CreditCardMonthlySummary,
    formattedGrossAmount: String,
    formattedRemainingAmount: String,
    matchedSearchTitle: String?,
    onOpenDetails: () -> Unit,
    onPayInvoice: () -> Unit
) {
    val card = summary.card
    val cardColor = Color(card.colorHex)
    val fixedCount = summary.fixedItems.size
    val varCount = summary.variableItems.size
    val totalCount = summary.invoiceItems.size
    val statusColor = if (summary.isFullyPaid) IncomeGreen else WarningAmber

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpenDetails() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, cardColor.copy(alpha = 0.35f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(cardColor.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.CreditCard,
                    contentDescription = "Fatura ${card.name}",
                    tint = cardColor,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Fatura ${card.name}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (totalCount > 0) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = cardColor.copy(alpha = 0.18f)
                        ) {
                            Text(
                                text = "$totalCount ${if (totalCount == 1) "item" else "itens"}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = cardColor,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                }

                val breakdownLine = buildList {
                    if (fixedCount > 0) add("$fixedCount fixa${if (fixedCount > 1) "s" else ""}")
                    if (varCount > 0) add("$varCount compra${if (varCount > 1) "s" else ""}")
                    add("Vence dia ${card.dueDay}")
                }.joinToString(" • ")

                Text(
                    text = breakdownLine,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (!matchedSearchTitle.isNullOrBlank()) {
                    Text(
                        text = "🔍 Contém: $matchedSearchTitle",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        onClick = { if (!summary.isFullyPaid) onPayInvoice() else onOpenDetails() },
                        shape = RoundedCornerShape(6.dp),
                        color = statusColor.copy(alpha = 0.16f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = if (summary.isFullyPaid) Icons.Default.CheckCircle else Icons.Default.Schedule,
                                contentDescription = if (summary.isFullyPaid) "Fatura paga" else "Fatura a pagar",
                                tint = statusColor,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = when {
                                    summary.isFullyPaid -> "Fatura Paga"
                                    summary.paidAmount > 0.0 -> "Falta $formattedRemainingAmount"
                                    else -> "A pagar"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = statusColor,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                    Text(
                        text = "Toque p/ gerenciar",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        maxLines = 1
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "- $formattedGrossAmount",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (summary.isFullyPaid) IncomeGreen else ExpenseRed,
                    maxLines = 1,
                    softWrap = false
                )
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = "Abrir itens da fatura",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
