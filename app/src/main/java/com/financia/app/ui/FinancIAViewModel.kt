package com.financia.app.ui

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.financia.app.core.importer.BankStatementImporter
import com.financia.app.core.notifications.PendingBankCapture
import com.financia.app.core.notifications.PendingBankCaptureStore
import com.financia.app.core.update.AppUpdateInfo
import com.financia.app.core.update.GitHubUpdateChecker
import com.financia.app.core.util.AccountScopeResolver
import com.financia.app.core.util.AnnualSummary
import com.financia.app.core.util.AnnualSummaryCalculator
import com.financia.app.core.util.AppPreferences
import com.financia.app.core.util.CreditCardInvoiceCalculator
import com.financia.app.core.util.CreditCardMonthlySummary
import com.financia.app.core.util.DashboardVisibilityConfig
import com.financia.app.core.util.FrequentExpenseTemplate
import com.financia.app.core.util.InstallmentSeriesHelper
import com.financia.app.core.util.SpendingAlert
import com.financia.app.core.util.SpendingAnomalyDetector
import com.financia.app.core.util.TransactionInsightsHelper
import com.financia.app.data.model.AchievementBadge
import com.financia.app.data.model.AiExtractedTransaction
import com.financia.app.data.model.ChatMessage
import com.financia.app.data.model.CoupleSplitConfig
import com.financia.app.data.model.CreditCardItem
import com.financia.app.data.model.ExpenseNature
import com.financia.app.data.model.FinancialTransaction
import com.financia.app.data.model.FixedBillTemplate
import com.financia.app.data.model.FutureMonthProjection
import com.financia.app.data.model.LoanContract
import com.financia.app.data.model.MonthlyBarStat
import com.financia.app.data.model.ReceivableItem
import com.financia.app.data.model.SavingsGoal
import com.financia.app.data.model.TransactionCategory
import com.financia.app.data.model.TransactionType
import com.financia.app.data.model.UserProfileConfig
import com.financia.app.data.model.WishlistItem
import com.financia.app.data.repository.AiFinancialRepository
import com.financia.app.data.repository.AuthRepository
import com.financia.app.data.repository.TransactionRepository
import com.financia.app.ui.theme.AppThemeMode
import com.google.firebase.auth.FirebaseUser
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.text.DateFormatSymbols
import java.util.Calendar
import java.util.Locale
import javax.inject.Inject

data class FinancIAUiState(
    val isLoadingAuth: Boolean = false,
    val authError: String? = null,
    val isProcessingAi: Boolean = false,
    val aiStatusMessage: String? = null,
    val pendingAiDraft: AiExtractedTransaction? = null,
    val isAdvisorThinking: Boolean = false,
    val selectedCategoryFilter: String? = null,
    val searchQuery: String = "",
    val selectedMonth: Int = Calendar.getInstance().get(Calendar.MONTH),
    val selectedYear: Int = Calendar.getInstance().get(Calendar.YEAR),
    val isPrivacyMode: Boolean = false,
    val themeMode: AppThemeMode = AppThemeMode.EMERALD_DARK,
    val isViewingSharedCoupleSpace: Boolean = false,
    val dashboardVisibility: DashboardVisibilityConfig = DashboardVisibilityConfig(),
    val lastDeletedTransactions: List<FinancialTransaction> = emptyList(),
    val lastDeletedSpaceId: String = "",
    // OTA Update States
    val updateInfo: AppUpdateInfo? = null,
    val showUpdateDialog: Boolean = false,
    val isDownloadingUpdate: Boolean = false,
    val updateProgress: Float = 0f,
    val updateProgressText: String = "",
    val downloadedApkFile: File? = null,
    val updateError: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class FinancIAViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val transactionRepository: TransactionRepository,
    private val aiRepository: AiFinancialRepository,
    private val updateChecker: GitHubUpdateChecker,
    private val appPreferences: AppPreferences,
    private val pendingBankCaptureStore: PendingBankCaptureStore
) : ViewModel() {

    val pendingBankCaptures: StateFlow<List<PendingBankCapture>> = pendingBankCaptureStore.pendingCaptures

    private val _uiState = MutableStateFlow(
        FinancIAUiState(
            isViewingSharedCoupleSpace = appPreferences.isViewingSharedCoupleSpace,
            isPrivacyMode = appPreferences.isPrivacyMode,
            themeMode = AppThemeMode.fromName(appPreferences.lastThemeMode),
            dashboardVisibility = appPreferences.getDashboardVisibility()
        )
    )
    val uiState: StateFlow<FinancIAUiState> = _uiState.asStateFlow()

    val currentUser: StateFlow<FirebaseUser?> = authRepository.authStateFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), authRepository.currentUser)

    val userProfileConfig: StateFlow<UserProfileConfig> = currentUser
        .flatMapLatest { user ->
            if (user != null) {
                authRepository.observeUserProfileConfig(user.uid)
            } else {
                flowOf(UserProfileConfig())
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserProfileConfig())

    /**
     * Resolve o `sharedSpaceId` ativo (se o usuário está conectado a um espaço de casal e com o modo Casal ativado).
     * Usa `distinctUntilChanged` + `SharingStarted.Eagerly` para evitar qualquer atraso na troca de conta.
     */
    private val activeSpaceFlow: StateFlow<Pair<String?, String>> = combine(
        currentUser,
        userProfileConfig,
        _uiState
    ) { user, profile, state ->
        val uid = user?.uid
        val spaceId = AccountScopeResolver.resolveActiveSpaceId(
            isViewingSharedCoupleSpace = state.isViewingSharedCoupleSpace,
            configuredSharedSpaceId = profile.sharedSpaceId
        )
        uid to spaceId
    }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, null to "")

    private val rawTransactionsSnapshot: StateFlow<List<FinancialTransaction>?> = activeSpaceFlow
        .flatMapLatest { (uid, spaceId) ->
            if (uid != null) {
                transactionRepository.observeTransactions(uid, spaceId)
                    .map<List<FinancialTransaction>, List<FinancialTransaction>?> { it }
                    .onStart { emit(null) }
            } else {
                flowOf(null)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val allTransactions: StateFlow<List<FinancialTransaction>> = rawTransactionsSnapshot
        .map { it.orEmpty() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val currentMonthTransactions: StateFlow<List<FinancialTransaction>> = combine(
        allTransactions,
        _uiState
    ) { list, state ->
        list.filter { tx ->
            TransactionInsightsHelper.isTransactionVisibleInMonth(
                tx = tx,
                targetMonth = state.selectedMonth,
                targetYear = state.selectedYear
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val frequentExpenseTemplates: StateFlow<List<FrequentExpenseTemplate>> = allTransactions
        .map { list -> TransactionInsightsHelper.computeFrequentTemplates(list, limit = 4) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val sixMonthsHistoryStats: StateFlow<List<MonthlyBarStat>> = combine(
        allTransactions,
        _uiState
    ) { list, state ->
        val shortMonths = DateFormatSymbols(Locale("pt", "BR")).shortMonths
        val stats = mutableListOf<MonthlyBarStat>()

        for (offset in 5 downTo 0) {
            val targetCal = Calendar.getInstance().apply {
                set(Calendar.YEAR, state.selectedYear)
                set(Calendar.MONTH, state.selectedMonth)
                set(Calendar.DAY_OF_MONTH, 1)
                add(Calendar.MONTH, -offset)
            }
            val m = targetCal.get(Calendar.MONTH)
            val y = targetCal.get(Calendar.YEAR)
            val label = shortMonths.getOrElse(m) { "" }.replace(".", "").take(3)
                .replaceFirstChar { it.titlecase(Locale("pt", "BR")) }

            val monthTx = list.filter { tx ->
                !CreditCardInvoiceCalculator.isInvoicePaymentTransaction(tx) &&
                    TransactionInsightsHelper.isTransactionVisibleInMonth(
                        tx = tx,
                        targetMonth = m,
                        targetYear = y
                    )
            }

            val income = monthTx.filter { it.isIncome }.sumOf { it.amount }
            val fixedDebt = monthTx.filter { !it.isIncome && it.isFixedOrDebt }.sumOf { it.amount }
            val variable = monthTx.filter { !it.isIncome && !it.isFixedOrDebt }.sumOf { it.amount }

            stats.add(
                MonthlyBarStat(
                    monthLabel = label,
                    income = income,
                    fixedAndDebt = fixedDebt,
                    variable = variable
                )
            )
        }
        stats
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val fixedBills: StateFlow<List<FixedBillTemplate>> = activeSpaceFlow
        .flatMapLatest { (uid, spaceId) ->
            if (uid != null) {
                transactionRepository.observeFixedBills(uid, spaceId)
                    .onStart { emit(emptyList()) }
            } else {
                flowOf(emptyList())
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val rawLoansSnapshot: StateFlow<List<LoanContract>?> = activeSpaceFlow
        .flatMapLatest { (uid, spaceId) ->
            if (uid != null) {
                transactionRepository.observeLoans(uid, spaceId)
                    .map<List<LoanContract>, List<LoanContract>?> { it }
                    .onStart { emit(null) }
            } else {
                flowOf(null)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val loans: StateFlow<List<LoanContract>> = rawLoansSnapshot
        .map { it.orEmpty() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val savingsGoals: StateFlow<List<SavingsGoal>> = activeSpaceFlow
        .flatMapLatest { (uid, spaceId) ->
            if (uid != null) {
                transactionRepository.observeSavingsGoals(uid, spaceId)
                    .onStart { emit(emptyList()) }
            } else {
                flowOf(emptyList())
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val receivables: StateFlow<List<ReceivableItem>> = activeSpaceFlow
        .flatMapLatest { (uid, spaceId) ->
            if (uid != null) {
                transactionRepository.observeReceivables(uid, spaceId)
                    .onStart { emit(emptyList()) }
            } else {
                flowOf(emptyList())
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val wishlist: StateFlow<List<WishlistItem>> = activeSpaceFlow
        .flatMapLatest { (uid, spaceId) ->
            if (uid != null) {
                transactionRepository.observeWishlist(uid, spaceId)
                    .onStart { emit(emptyList()) }
            } else {
                flowOf(emptyList())
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val rawCreditCards: StateFlow<List<CreditCardItem>> = activeSpaceFlow
        .flatMapLatest { (uid, spaceId) ->
            if (uid != null) {
                transactionRepository.observeCreditCards(uid, spaceId)
                    .onStart { emit(emptyList()) }
            } else {
                flowOf(emptyList())
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /**
     * Resumo completo de cada cartão de crédito (fatura real pelo dia de fechamento,
     * lista exclusiva de compras no crédito do ciclo e projeção das próximas 3 faturas).
     */
    val creditCardSummaries: StateFlow<Map<String, CreditCardMonthlySummary>> = combine(
        rawCreditCards,
        allTransactions,
        _uiState
    ) { cards, allTx, state ->
        CreditCardInvoiceCalculator.buildCardSummariesForCycle(
            cards = cards,
            allTransactions = allTx,
            selectedMonth = state.selectedMonth,
            selectedYear = state.selectedYear
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    /**
     * Cartões de crédito com a fatura calculada automaticamente a partir das despesas
     * exclusivamente lançadas no "Cartão de Crédito" do ciclo do mês selecionado.
     */
    val creditCards: StateFlow<List<CreditCardItem>> = combine(
        rawCreditCards,
        creditCardSummaries
    ) { rawCards, summaries ->
        rawCards.map { card -> summaries[card.id]?.card ?: card }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /**
     * Balanço consolidado do ano selecionado.
     */
    val annualSummary: StateFlow<AnnualSummary> = combine(
        allTransactions,
        _uiState
    ) { allTx, state ->
        AnnualSummaryCalculator.calculate(allTx, state.selectedYear)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        AnnualSummaryCalculator.calculate(emptyList(), Calendar.getInstance().get(Calendar.YEAR))
    )

    /**
     * Alertas inteligentes de possíveis lançamentos duplicados e variações acima da média.
     */
    val spendingAlerts: StateFlow<List<SpendingAlert>> = combine(
        currentMonthTransactions,
        allTransactions,
        _uiState
    ) { monthTx, allTx, state ->
        SpendingAnomalyDetector.detect(
            currentMonthTransactions = monthTx,
            allTransactions = allTx,
            selectedMonth = state.selectedMonth,
            selectedYear = state.selectedYear
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val monthlyBudget: StateFlow<Double> = activeSpaceFlow
        .flatMapLatest { (uid, spaceId) ->
            if (uid != null) {
                transactionRepository.observeSpaceMonthlyBudget(uid, spaceId)
                    .onStart { emit(0.0) }
            } else {
                flowOf(0.0)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val categoryBudgets: StateFlow<Map<String, Double>> = activeSpaceFlow
        .flatMapLatest { (uid, spaceId) ->
            if (uid != null) {
                transactionRepository.observeSpaceCategoryBudgets(uid, spaceId)
                    .onStart { emit(emptyMap()) }
            } else {
                flowOf(emptyMap())
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    private val activeCustomLists: StateFlow<Pair<List<String>, List<String>>> = activeSpaceFlow
        .flatMapLatest { (uid, spaceId) ->
            if (uid != null) {
                transactionRepository.observeSpaceCustomLists(uid, spaceId)
                    .onStart { emit(emptyList<String>() to emptyList()) }
            } else {
                flowOf(emptyList<String>() to emptyList())
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList<String>() to emptyList())

    val activeCustomAccounts: StateFlow<List<String>> = activeCustomLists
        .map { it.first }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeCustomCategories: StateFlow<List<String>> = activeCustomLists
        .map { it.second }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val coupleSplitConfig: StateFlow<CoupleSplitConfig> = activeSpaceFlow
        .flatMapLatest { (_, spaceId) ->
            if (spaceId.isNotBlank()) {
                transactionRepository.observeCoupleSplitConfig(spaceId)
                    .onStart { emit(CoupleSplitConfig()) }
            } else {
                flowOf(CoupleSplitConfig())
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CoupleSplitConfig())

    val futureProjections: StateFlow<List<FutureMonthProjection>> = combine(
        allTransactions,
        fixedBills,
        loans,
        _uiState
    ) { allTx, bills, loanList, state ->
        val monthNames = DateFormatSymbols(Locale("pt", "BR")).months
        val cal = Calendar.getInstance()
        val projections = mutableListOf<FutureMonthProjection>()

        val fixedBillsSum = bills.sumOf { bill ->
            if (bill.defaultAmount > 0) bill.defaultAmount
            else bill.monthlyValues.values.filter { it > 0 }.average().takeIf { !it.isNaN() } ?: 0.0
        }
        val syncedLoanIds = allTx.mapNotNull { it.loanId.takeIf { id -> id.isNotBlank() } }.toSet()
        val unsyncedLoans = loanList.filter { it.id !in syncedLoanIds }

        for (ahead in 1..3) {
            val targetCal = Calendar.getInstance().apply {
                set(Calendar.YEAR, state.selectedYear)
                set(Calendar.MONTH, state.selectedMonth)
                set(Calendar.DAY_OF_MONTH, 1)
                add(Calendar.MONTH, ahead)
            }
            val m = targetCal.get(Calendar.MONTH)
            val y = targetCal.get(Calendar.YEAR)
            val rawM = monthNames.getOrElse(m) { "" }
            val label = "${rawM.replaceFirstChar { it.titlecase(Locale("pt", "BR")) }}/$y"

            val futureTxInMonth = allTx.filter { tx ->
                cal.timeInMillis = tx.dateTimestamp
                !tx.isIncome && cal.get(Calendar.MONTH) == m && cal.get(Calendar.YEAR) == y
            }
            val loanTxInMonth = futureTxInMonth.filter { it.loanId.isNotBlank() }
            val nonLoanTxInMonth = futureTxInMonth.filter { it.loanId.isBlank() }

            val activeLoansSum = loanTxInMonth.sumOf { it.amount } +
                unsyncedLoans
                    .filter { it.remainingInstallments >= ahead }
                    .sumOf { it.installmentAmount }

            val finishingLoans = loanTxInMonth.count { it.installmentIndex == it.installmentCount } +
                unsyncedLoans.count { it.remainingInstallments == ahead }

            val cardInstallmentsSum = nonLoanTxInMonth.sumOf { it.amount }
            val finishingCardTx = nonLoanTxInMonth.count { it.installmentCount > 1 && it.installmentIndex == it.installmentCount }

            projections.add(
                FutureMonthProjection(
                    monthLabel = label,
                    fixedBillsEstimate = fixedBillsSum,
                    loansInstallmentsTotal = activeLoansSum,
                    cardInstallmentsTotal = cardInstallmentsSum,
                    finishingInstallmentsCount = finishingLoans + finishingCardTx
                )
            )
        }
        projections
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /**
     * Conquistas & Gamificação Financeira exibidas no Perfil.
     */
    val achievements: StateFlow<List<AchievementBadge>> = combine(
        currentMonthTransactions,
        fixedBills,
        loans,
        savingsGoals,
        userProfileConfig
    ) { monthTx, bills, loanList, goals, profile ->
        val inc = monthTx.filter { it.isIncome }.sumOf { it.amount }
        val exp = monthTx.filter { !it.isIncome }.sumOf { it.amount }
        listOf(
            AchievementBadge(
                id = "blue_month",
                title = "Mês no Azul",
                description = "Receitas maiores que as despesas no mês atual",
                emoji = "🏅",
                isUnlocked = inc > 0 && inc >= exp
            ),
            AchievementBadge(
                id = "fixed_bills_setup",
                title = "Contas Fixas Organizadas",
                description = "Cadastrou suas contas fixas (Água, Luz, Internet...)",
                emoji = "💧",
                isUnlocked = bills.isNotEmpty()
            ),
            AchievementBadge(
                id = "debt_tracker",
                title = "Estrategista de Dívidas",
                description = "Controlando ou amortizando empréstimos e financiamentos",
                emoji = "📉",
                isUnlocked = loanList.any { it.paidInstallments > 0 }
            ),
            AchievementBadge(
                id = "saver_box",
                title = "Investidor do Futuro",
                description = "Guardou dinheiro em pelo menos uma Caixinha/Meta",
                emoji = "🐷",
                isUnlocked = goals.any { it.currentAmount > 0 }
            ),
            AchievementBadge(
                id = "couple_mode",
                title = "Conta Conjunta Sincronizada",
                description = "Ativou a Conta Conjunta em tempo real",
                emoji = "💑",
                isUnlocked = profile.sharedSpaceId.isNotBlank()
            )
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val chatMessages: StateFlow<List<ChatMessage>> = activeSpaceFlow
        .flatMapLatest { (uid, spaceId) ->
            if (uid != null) {
                transactionRepository.observeChatMessages(uid, spaceId)
                    .onStart { emit(emptyList()) }
            } else {
                flowOf(emptyList())
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        checkForGitHubUpdates(silent = true)
        viewModelScope.launch {
            userProfileConfig.collect { profile ->
                if (profile.selectedTheme.isNotBlank()) {
                    val mode = AppThemeMode.fromName(profile.selectedTheme)
                    appPreferences.lastThemeMode = mode.name
                    _uiState.update { it.copy(themeMode = mode) }
                }
            }
        }
        // Migração automática única: garante que empréstimos/renegociações já cadastrados
        // tenham suas parcelas restantes projetadas nos lançamentos do Início mês a mês.
        viewModelScope.launch {
            combine(
                activeSpaceFlow,
                rawLoansSnapshot,
                rawTransactionsSnapshot
            ) { spaceInfo, loanList, txList ->
                Triple(spaceInfo, loanList, txList)
            }.collect { (spaceInfo, loanList, txList) ->
                val (uid, spaceId) = spaceInfo
                if (uid == null || loanList == null || txList == null) return@collect
                val spaceKey = if (spaceId.isNotBlank()) "COUPLE:$spaceId" else "PERSONAL"
                val nowCal = Calendar.getInstance()
                val startMonth = nowCal.get(Calendar.MONTH)
                val startYear = nowCal.get(Calendar.YEAR)

                loanList.forEach { loan ->
                    if (loan.id.isNotBlank() &&
                        loan.remainingInstallments > 0 &&
                        loan.installmentAmount > 0.0 &&
                        txList.none { it.loanId == loan.id } &&
                        !appPreferences.isLoanScheduleSynced(spaceKey, loan.id)
                    ) {
                        appPreferences.markLoanScheduleSynced(spaceKey, loan.id)
                        transactionRepository.syncLoanScheduledTransactions(
                            loan = loan,
                            startMonth = startMonth,
                            startYear = startYear,
                            sharedSpaceId = spaceId
                        )
                    }
                }
            }
        }
    }

    private fun currentActiveSpaceKey(): String {
        val spaceId = currentActiveSpaceId()
        return if (spaceId.isNotBlank()) "COUPLE:$spaceId" else "PERSONAL"
    }

    fun getSeriesCountFor(tx: FinancialTransaction): Int {
        return InstallmentSeriesHelper.findSeriesTransactions(tx, allTransactions.value).size
    }

    private fun currentActiveSpaceId(): String {
        return AccountScopeResolver.resolveActiveSpaceId(
            isViewingSharedCoupleSpace = _uiState.value.isViewingSharedCoupleSpace,
            configuredSharedSpaceId = userProfileConfig.value.sharedSpaceId
        )
    }

    fun getLastActiveTab(): String = appPreferences.lastActiveTab

    fun setLastActiveTab(tabName: String) {
        appPreferences.lastActiveTab = tabName
    }

    fun updateDashboardVisibility(config: DashboardVisibilityConfig) {
        appPreferences.saveDashboardVisibility(config)
        _uiState.update { it.copy(dashboardVisibility = config) }
    }

    fun setSharedCoupleView(enabled: Boolean) {
        val canEnable = enabled && userProfileConfig.value.sharedSpaceId.isNotBlank()
        if (_uiState.value.isViewingSharedCoupleSpace == canEnable) return
        appPreferences.isViewingSharedCoupleSpace = canEnable
        _uiState.update {
            it.copy(
                isViewingSharedCoupleSpace = canEnable,
                selectedCategoryFilter = null,
                searchQuery = "",
                pendingAiDraft = null,
                aiStatusMessage = null,
                lastDeletedTransactions = emptyList(),
                lastDeletedSpaceId = ""
            )
        }
    }

    fun toggleSharedCoupleView() {
        setSharedCoupleView(!_uiState.value.isViewingSharedCoupleSpace)
    }

    fun saveUserProfileConfig(config: UserProfileConfig) {
        viewModelScope.launch {
            authRepository.saveUserProfileConfig(config)
        }
    }

    fun createOrJoinSharedSpace(code: String, partnerName: String = "") {
        viewModelScope.launch {
            transactionRepository.createOrJoinSharedSpace(code, partnerName)
            appPreferences.isViewingSharedCoupleSpace = true
            _uiState.update {
                it.copy(
                    isViewingSharedCoupleSpace = true,
                    selectedCategoryFilter = null,
                    searchQuery = "",
                    pendingAiDraft = null,
                    aiStatusMessage = null,
                    lastDeletedTransactions = emptyList(),
                    lastDeletedSpaceId = ""
                )
            }
        }
    }

    fun leaveSharedSpace() {
        viewModelScope.launch {
            transactionRepository.leaveSharedSpace()
            appPreferences.isViewingSharedCoupleSpace = false
            _uiState.update {
                it.copy(
                    isViewingSharedCoupleSpace = false,
                    selectedCategoryFilter = null,
                    searchQuery = "",
                    pendingAiDraft = null,
                    aiStatusMessage = null,
                    lastDeletedTransactions = emptyList(),
                    lastDeletedSpaceId = ""
                )
            }
        }
    }

    fun setThemeMode(mode: AppThemeMode) {
        appPreferences.lastThemeMode = mode.name
        _uiState.update { it.copy(themeMode = mode) }
        viewModelScope.launch {
            val current = userProfileConfig.value
            if (current.selectedTheme != mode.name) {
                saveUserProfileConfig(current.copy(selectedTheme = mode.name))
            }
        }
    }

    fun cycleThemeMode() {
        val next = when (_uiState.value.themeMode) {
            AppThemeMode.EMERALD_DARK -> AppThemeMode.ULTRAVIOLET
            AppThemeMode.ULTRAVIOLET -> AppThemeMode.GOLD_BLACK
            AppThemeMode.GOLD_BLACK -> AppThemeMode.LIGHT
            AppThemeMode.LIGHT -> AppThemeMode.EMERALD_DARK
        }
        setThemeMode(next)
    }

    // --- Cartões de Crédito & Faturas ---

    fun saveCreditCard(card: CreditCardItem) {
        viewModelScope.launch {
            val spaceId = currentActiveSpaceId()
            val existingBase = if (card.id.isNotBlank()) {
                rawCreditCards.value.firstOrNull { it.id == card.id }?.currentInvoice
            } else {
                null
            }
            val safeCard = if (existingBase != null) {
                card.copy(currentInvoice = existingBase)
            } else {
                card
            }
            transactionRepository.saveCreditCard(safeCard, spaceId)
        }
    }

    fun deleteCreditCard(cardId: String) {
        viewModelScope.launch {
            val spaceId = currentActiveSpaceId()
            transactionRepository.deleteCreditCard(cardId, spaceId)
        }
    }

    fun payCreditCardInvoice(card: CreditCardItem, amountToPay: Double) {
        viewModelScope.launch {
            val spaceId = currentActiveSpaceId()
            transactionRepository.payCreditCardInvoice(card, amountToPay, selectedMonthTimestamp(), spaceId)
        }
    }

    fun unpayCreditCardInvoice(card: CreditCardItem) {
        viewModelScope.launch {
            val spaceId = currentActiveSpaceId()
            val state = _uiState.value
            val cal = Calendar.getInstance()
            val paymentIds = allTransactions.value
                .filter { tx ->
                    if (!CreditCardInvoiceCalculator.isInvoicePaymentForCard(tx, card)) return@filter false
                    cal.timeInMillis = tx.dateTimestamp
                    cal.get(Calendar.MONTH) == state.selectedMonth && cal.get(Calendar.YEAR) == state.selectedYear
                }
                .map { it.id }
            if (paymentIds.isNotEmpty()) {
                transactionRepository.deleteTransactionsBatch(paymentIds, spaceId)
            }
        }
    }

    fun importCreditCardStatementFile(
        context: Context,
        uri: Uri,
        card: CreditCardItem,
        onComplete: (Int) -> Unit
    ) {
        viewModelScope.launch {
            val spaceId = currentActiveSpaceId()
            val state = _uiState.value
            val parsedList = BankStatementImporter.parseStatementUri(
                context = context,
                uri = uri,
                defaultAccountName = card.name,
                aiRepository = aiRepository
            ).filter { !it.isIncome && it.amount > 0.0 && !CreditCardInvoiceCalculator.isInvoicePaymentTransaction(it) }

            val targetTime = CreditCardInvoiceCalculator.defaultPurchaseTimestampForCycle(
                selectedMonth = state.selectedMonth,
                selectedYear = state.selectedYear,
                closingDay = card.closingDay
            )
            parsedList.forEach { tx ->
                transactionRepository.addTransaction(
                    tx.copy(
                        paymentMethod = "Cartão de Crédito",
                        accountName = card.name,
                        dateTimestamp = targetTime,
                        isPaid = false,
                        notes = "Importado na fatura ${card.name}",
                        authorName = userProfileConfig.value.displayName
                    ),
                    spaceId
                )
            }
            onComplete(parsedList.size)
        }
    }

    fun addRecurringIncomeQuick(
        title: String,
        amount: Double,
        dayOfMonth: Int,
        accountName: String
    ) {
        if (title.isBlank() || amount <= 0.0) return
        viewModelScope.launch {
            val spaceId = currentActiveSpaceId()
            val state = _uiState.value
            val safeAccount = AccountScopeResolver.sanitizeAccountForMode(accountName, spaceId.isNotBlank())
            val ts = InstallmentSeriesHelper.buildTimestampForMonth(
                year = state.selectedYear,
                month = state.selectedMonth,
                desiredDay = dayOfMonth.coerceIn(1, 31)
            )
            val tx = FinancialTransaction(
                title = title.trim(),
                amount = amount,
                type = TransactionType.INCOME.name,
                category = TransactionCategory.SALARIO.label,
                dateTimestamp = ts,
                paymentMethod = "Pix",
                accountName = safeAccount,
                notes = "Receita fixa mensal recorrente (dia ${dayOfMonth.coerceIn(1, 31)})",
                createdByAi = false,
                isRecurring = true,
                installmentCount = 1,
                installmentIndex = 1,
                expenseNature = ExpenseNature.FIXED.name,
                isPaid = true,
                authorName = userProfileConfig.value.displayName
            )
            transactionRepository.addTransaction(tx, spaceId)
        }
    }

    fun addCreditCardItem(
        card: CreditCardItem,
        title: String,
        amount: Double,
        category: String,
        dateTimestamp: Long,
        notes: String,
        isFixedRecurring: Boolean,
        installmentCount: Int = 1,
        installmentStartIndex: Int = 1
    ) {
        if (title.isBlank() || amount <= 0.0) return
        viewModelScope.launch {
            val spaceId = currentActiveSpaceId()
            val safeCount = if (isFixedRecurring) 1 else installmentCount.coerceIn(1, 360)
            val safeStartIndex = if (isFixedRecurring) 1 else installmentStartIndex.coerceIn(1, safeCount)
            val tx = FinancialTransaction(
                title = title.trim(),
                amount = amount,
                type = TransactionType.EXPENSE.name,
                category = category,
                dateTimestamp = dateTimestamp,
                paymentMethod = "Cartão de Crédito",
                accountName = card.name,
                notes = notes.trim(),
                createdByAi = false,
                isRecurring = isFixedRecurring,
                installmentCount = safeCount,
                installmentIndex = safeStartIndex,
                expenseNature = if (isFixedRecurring) ExpenseNature.FIXED.name else ExpenseNature.VARIABLE.name,
                isPaid = false,
                authorName = userProfileConfig.value.displayName
            )
            transactionRepository.addTransaction(tx, spaceId)
        }
    }

    // --- OTA Auto-Update ---

    fun checkForGitHubUpdates(silent: Boolean = false) {
        viewModelScope.launch {
            updateChecker.checkForUpdates()
                .onSuccess { info ->
                    if (!silent || info.hasUpdate) {
                        _uiState.update {
                            it.copy(
                                updateInfo = info,
                                showUpdateDialog = true,
                                updateError = null
                            )
                        }
                    } else {
                        _uiState.update { it.copy(updateInfo = info) }
                    }
                }
                .onFailure { err ->
                    if (!silent) {
                        _uiState.update {
                            it.copy(
                                updateError = err.localizedMessage ?: "Não foi possível verificar atualizações.",
                                showUpdateDialog = true
                            )
                        }
                    }
                }
        }
    }

    fun startUpdateDownload(apkUrl: String) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isDownloadingUpdate = true,
                    updateProgress = 0f,
                    updateProgressText = "Iniciando download da atualização...",
                    updateError = null,
                    downloadedApkFile = null
                )
            }

            updateChecker.downloadApkInApp(
                apkUrl = apkUrl,
                onProgress = { progress, downloadedMb, totalMb ->
                    val pct = (progress * 100).toInt()
                    val text = String.format(Locale.US, "%.1f MB / %.1f MB (%d%%)", downloadedMb, totalMb, pct)
                    _uiState.update {
                        it.copy(
                            updateProgress = progress,
                            updateProgressText = text
                        )
                    }
                },
                onSuccess = { file ->
                    _uiState.update {
                        it.copy(
                            isDownloadingUpdate = false,
                            updateProgress = 1f,
                            downloadedApkFile = file
                        )
                    }
                    if (updateChecker.canRequestPackageInstalls()) {
                        updateChecker.installApk(file)
                    }
                },
                onError = { errorMsg ->
                    _uiState.update {
                        it.copy(
                            isDownloadingUpdate = false,
                            updateError = errorMsg
                        )
                    }
                }
            )
        }
    }

    fun canRequestPackageInstalls(): Boolean = updateChecker.canRequestPackageInstalls()

    fun requestInstallPermission() {
        updateChecker.openInstallPermissionSettings()
    }

    fun installDownloadedApk() {
        val file = _uiState.value.downloadedApkFile ?: return
        updateChecker.installApk(file)
    }

    fun dismissUpdateDialog() {
        _uiState.update { it.copy(showUpdateDialog = false, updateError = null) }
    }

    // --- Authentication ---

    fun signIn(email: String, pass: String) {
        if (email.isBlank() || pass.isBlank()) {
            _uiState.update { it.copy(authError = "Preencha e-mail e senha.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingAuth = true, authError = null) }
            authRepository.signInWithEmail(email, pass)
                .onFailure { err ->
                    _uiState.update {
                        it.copy(authError = err.localizedMessage ?: "Falha na autenticação.")
                    }
                }
            _uiState.update { it.copy(isLoadingAuth = false) }
        }
    }

    fun signUp(name: String, email: String, pass: String) {
        if (email.isBlank() || pass.length < 6) {
            _uiState.update { it.copy(authError = "Informe um e-mail válido e senha com 6+ caracteres.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingAuth = true, authError = null) }
            authRepository.signUpWithEmail(name, email, pass)
                .onFailure { err ->
                    _uiState.update {
                        it.copy(authError = err.localizedMessage ?: "Não foi possível criar a conta.")
                    }
                }
            _uiState.update { it.copy(isLoadingAuth = false) }
        }
    }

    fun signInWithGoogle(idToken: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingAuth = true, authError = null) }
            authRepository.signInWithGoogleIdToken(idToken)
                .onFailure { err ->
                    _uiState.update {
                        it.copy(authError = err.localizedMessage ?: "Falha ao autenticar com o Google.")
                    }
                }
            _uiState.update { it.copy(isLoadingAuth = false) }
        }
    }

    fun setAuthError(message: String) {
        _uiState.update { it.copy(authError = message, isLoadingAuth = false) }
    }

    fun signInAsGuest() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingAuth = true, authError = null) }
            authRepository.signInAnonymously()
                .onFailure { err ->
                    _uiState.update {
                        it.copy(authError = err.localizedMessage ?: "Erro ao entrar como convidado.")
                    }
                }
            _uiState.update { it.copy(isLoadingAuth = false) }
        }
    }

    fun signOut() {
        appPreferences.isViewingSharedCoupleSpace = false
        _uiState.update {
            it.copy(
                isViewingSharedCoupleSpace = false,
                selectedCategoryFilter = null,
                searchQuery = "",
                pendingAiDraft = null,
                aiStatusMessage = null,
                lastDeletedTransactions = emptyList(),
                lastDeletedSpaceId = ""
            )
        }
        authRepository.signOut()
    }

    fun clearAuthError() {
        _uiState.update { it.copy(authError = null) }
    }

    // --- Dashboard Filters, Privacy & Budget ---

    fun setCategoryFilter(category: String?) {
        _uiState.update { it.copy(selectedCategoryFilter = category) }
    }

    fun setSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun togglePrivacyMode() {
        val next = !_uiState.value.isPrivacyMode
        appPreferences.isPrivacyMode = next
        _uiState.update { it.copy(isPrivacyMode = next) }
    }

    fun previousMonth() {
        _uiState.update { state ->
            if (state.selectedMonth == 0) {
                state.copy(selectedMonth = 11, selectedYear = state.selectedYear - 1)
            } else {
                state.copy(selectedMonth = state.selectedMonth - 1)
            }
        }
    }

    fun nextMonth() {
        _uiState.update { state ->
            if (state.selectedMonth == 11) {
                state.copy(selectedMonth = 0, selectedYear = state.selectedYear + 1)
            } else {
                state.copy(selectedMonth = state.selectedMonth + 1)
            }
        }
    }

    fun updateMonthlyBudget(newBudget: Double) {
        viewModelScope.launch {
            transactionRepository.updateSpaceMonthlyBudget(newBudget, currentActiveSpaceId())
        }
    }

    fun updateCategoryBudget(categoryName: String, limit: Double) {
        viewModelScope.launch {
            transactionRepository.updateSpaceCategoryBudget(
                categoryName = categoryName,
                limit = limit,
                existing = categoryBudgets.value,
                sharedSpaceId = currentActiveSpaceId()
            )
        }
    }

    fun updateCustomAccounts(accounts: List<String>) {
        viewModelScope.launch {
            transactionRepository.saveSpaceCustomAccounts(accounts, currentActiveSpaceId())
        }
    }

    fun updateCustomCategories(categories: List<String>) {
        viewModelScope.launch {
            transactionRepository.saveSpaceCustomCategories(categories, currentActiveSpaceId())
        }
    }

    fun saveCoupleSplitConfig(config: CoupleSplitConfig) {
        viewModelScope.launch {
            val spaceId = currentActiveSpaceId()
            if (spaceId.isNotBlank()) {
                transactionRepository.saveCoupleSplitConfig(spaceId, config)
            }
        }
    }

    fun moveTransactionToOtherSpace(transaction: FinancialTransaction) {
        viewModelScope.launch {
            val fromSpaceId = currentActiveSpaceId()
            val configuredCoupleId = userProfileConfig.value.sharedSpaceId.trim().uppercase()
            if (configuredCoupleId.isBlank()) return@launch
            val toSpaceId = if (fromSpaceId.isBlank()) configuredCoupleId else ""
            transactionRepository.moveTransactionBetweenSpaces(
                transaction = transaction,
                fromSpaceId = fromSpaceId,
                toSpaceId = toSpaceId
            )
        }
    }

    fun stopRecurringFromSelectedMonth(transaction: FinancialTransaction) {
        viewModelScope.launch {
            val state = _uiState.value
            val endTs = TransactionInsightsHelper.endOfPreviousMonthTimestamp(
                selectedMonth = state.selectedMonth,
                selectedYear = state.selectedYear
            )
            transactionRepository.stopRecurringTransaction(
                transaction = transaction,
                endTimestamp = endTs,
                sharedSpaceId = currentActiveSpaceId()
            )
        }
    }

    private fun selectedMonthTimestamp(): Long {
        val state = _uiState.value
        val cal = Calendar.getInstance()
        val nowMonth = cal.get(Calendar.MONTH)
        val nowYear = cal.get(Calendar.YEAR)
        if (state.selectedMonth == nowMonth && state.selectedYear == nowYear) {
            return System.currentTimeMillis()
        }
        cal.set(Calendar.YEAR, state.selectedYear)
        cal.set(Calendar.MONTH, state.selectedMonth)
        cal.set(Calendar.DAY_OF_MONTH, 15)
        return cal.timeInMillis
    }

    // --- Transactions CRUD (Space-Aware) ---

    fun addManualTransaction(
        title: String,
        amount: Double,
        isIncome: Boolean,
        category: String,
        paymentMethod: String,
        accountName: String = "Nubank",
        dateTimestamp: Long = selectedMonthTimestamp(),
        notes: String,
        createdByAi: Boolean = false,
        isRecurring: Boolean = false,
        installmentCount: Int = 1,
        installmentStartIndex: Int = 1,
        expenseNature: String = ExpenseNature.VARIABLE.name
    ) {
        if (title.isBlank() || amount <= 0.0) return
        viewModelScope.launch {
            val spaceId = currentActiveSpaceId()
            val isCoupleMode = spaceId.isNotBlank()
            val safeAccount = AccountScopeResolver.sanitizeAccountForMode(accountName, isCoupleMode)
            val safeCount = installmentCount.coerceIn(1, 360)
            val safeStartIndex = installmentStartIndex.coerceIn(1, safeCount)
            val tx = FinancialTransaction(
                title = title.trim(),
                amount = amount,
                type = if (isIncome) TransactionType.INCOME.name else TransactionType.EXPENSE.name,
                category = category,
                dateTimestamp = dateTimestamp,
                paymentMethod = paymentMethod,
                accountName = safeAccount,
                notes = notes.trim(),
                createdByAi = createdByAi,
                isRecurring = isRecurring,
                installmentCount = safeCount,
                installmentIndex = safeStartIndex,
                expenseNature = expenseNature,
                authorName = userProfileConfig.value.displayName
            )
            transactionRepository.addTransaction(tx, spaceId)
            val destLabel = if (isCoupleMode) "Conta Conjunta" else "Conta Pessoal"
            _uiState.update { it.copy(pendingAiDraft = null, aiStatusMessage = "Lançamento salvo na $destLabel!") }
        }
    }

    fun importBankStatementFile(
        context: Context,
        uri: Uri,
        accountName: String,
        onComplete: (Int) -> Unit
    ) {
        viewModelScope.launch {
            val spaceId = currentActiveSpaceId()
            val safeAccount = AccountScopeResolver.sanitizeAccountForMode(accountName, spaceId.isNotBlank())
            val parsedList = BankStatementImporter.parseStatementUri(
                context = context,
                uri = uri,
                defaultAccountName = safeAccount,
                aiRepository = aiRepository
            )
            val targetTime = selectedMonthTimestamp()
            parsedList.forEach { tx ->
                transactionRepository.addTransaction(
                    tx.copy(
                        accountName = AccountScopeResolver.sanitizeAccountForMode(tx.accountName, spaceId.isNotBlank()),
                        dateTimestamp = targetTime,
                        authorName = userProfileConfig.value.displayName
                    ),
                    spaceId
                )
            }
            onComplete(parsedList.size)
        }
    }

    fun updateExistingTransaction(
        original: FinancialTransaction,
        edited: FinancialTransaction,
        applyToAllInstallments: Boolean = true,
        onResult: (Result<Int>) -> Unit = {}
    ) {
        viewModelScope.launch {
            val spaceId = currentActiveSpaceId()
            val sanitizedEdited = edited.copy(
                accountName = AccountScopeResolver.sanitizeAccountForMode(edited.accountName, spaceId.isNotBlank())
            )
            val series = if (applyToAllInstallments) {
                InstallmentSeriesHelper.findSeriesTransactions(original, allTransactions.value)
            } else {
                listOf(original)
            }
            val updatedList = InstallmentSeriesHelper.buildUpdatedSeriesTransactions(
                original = original,
                edited = sanitizedEdited,
                series = series
            )
            val result = transactionRepository.updateTransactionsBatch(updatedList, spaceId)
            if (result.isSuccess && applyToAllInstallments && original.loanId.isNotBlank()) {
                val cleanTitle = InstallmentSeriesHelper.stripInstallmentSuffix(sanitizedEdited.title)
                    .ifBlank { sanitizedEdited.title.trim() }
                val oldDay = InstallmentSeriesHelper.dayOfMonth(original.dateTimestamp)
                val newDay = InstallmentSeriesHelper.dayOfMonth(sanitizedEdited.dateTimestamp)
                transactionRepository.updateLoanBasicFields(
                    loanId = original.loanId,
                    title = cleanTitle,
                    installmentAmount = sanitizedEdited.amount,
                    dueDay = if (oldDay != newDay) newDay else null,
                    sharedSpaceId = spaceId
                )
            }
            onResult(result)
        }
    }

    fun deleteTransaction(id: String) {
        val toDelete = allTransactions.value.firstOrNull { it.id == id } ?: return
        val spaceId = currentActiveSpaceId()
        val spaceKey = currentActiveSpaceKey()
        val state = _uiState.value

        viewModelScope.launch {
            if (toDelete.isRecurring) {
                val matchedCard = CreditCardInvoiceCalculator.resolveCardForTransaction(toDelete, rawCreditCards.value)
                val startOrder = if (matchedCard != null) {
                    val (cy, cm) = CreditCardInvoiceCalculator.billingCycleForPurchase(toDelete.dateTimestamp, matchedCard.closingDay)
                    cy * 12 + cm
                } else {
                    InstallmentSeriesHelper.monthOrder(toDelete.dateTimestamp)
                }
                val selectedOrder = state.selectedYear * 12 + state.selectedMonth
                if (selectedOrder > startOrder) {
                    val endTs = TransactionInsightsHelper.endOfPreviousMonthTimestamp(
                        selectedMonth = state.selectedMonth,
                        selectedYear = state.selectedYear
                    )
                    transactionRepository.stopRecurringTransaction(
                        transaction = toDelete,
                        endTimestamp = endTs,
                        sharedSpaceId = spaceId
                    )
                    return@launch
                }
            }

            val toDeleteList = InstallmentSeriesHelper.findThisAndFollowing(toDelete, allTransactions.value)
            if (toDelete.loanId.isNotBlank()) {
                appPreferences.markLoanScheduleSynced(spaceKey, toDelete.loanId)
            }
            transactionRepository.deleteTransactionsBatch(toDeleteList.map { it.id }, spaceId)
            _uiState.update {
                it.copy(
                    lastDeletedTransactions = toDeleteList,
                    lastDeletedSpaceId = spaceId
                )
            }
        }
    }

    fun undoDeleteTransaction() {
        val lastDeleted = _uiState.value.lastDeletedTransactions
        if (lastDeleted.isEmpty()) return
        val originSpaceId = _uiState.value.lastDeletedSpaceId
        viewModelScope.launch {
            transactionRepository.restoreTransactionsBatch(lastDeleted, originSpaceId)
            _uiState.update { it.copy(lastDeletedTransactions = emptyList(), lastDeletedSpaceId = "") }
        }
    }

    fun clearLastDeletedTransaction() {
        _uiState.update { it.copy(lastDeletedTransactions = emptyList(), lastDeletedSpaceId = "") }
    }

    fun toggleTransactionPaid(tx: FinancialTransaction) {
        viewModelScope.launch {
            transactionRepository.toggleTransactionPaidStatus(
                transactionId = tx.id,
                isPaid = !tx.isPaid,
                sharedSpaceId = currentActiveSpaceId()
            )
        }
    }

    fun approvePendingBankCapture(capture: PendingBankCapture, saveInCurrentSpace: Boolean = true) {
        viewModelScope.launch {
            val spaceId = if (saveInCurrentSpace) currentActiveSpaceId() else ""
            val isCoupleMode = spaceId.isNotBlank()
            val tx = FinancialTransaction(
                title = capture.title.trim(),
                amount = capture.amount,
                type = capture.type,
                category = capture.category,
                dateTimestamp = capture.capturedAt,
                paymentMethod = capture.paymentMethod,
                accountName = AccountScopeResolver.sanitizeAccountForMode(capture.accountName, isCoupleMode),
                notes = "Confirmado da notificação bancária: \"${capture.rawMessage}\"".take(500),
                createdByAi = true,
                isRecurring = capture.isRecurring,
                installmentCount = capture.installmentCount.coerceIn(1, 48),
                isPaid = true,
                authorName = userProfileConfig.value.displayName
            )
            transactionRepository.addTransaction(tx, spaceId).onSuccess {
                pendingBankCaptureStore.remove(capture.id)
            }
        }
    }

    fun dismissPendingBankCapture(captureId: String) {
        pendingBankCaptureStore.remove(captureId)
    }

    fun clearAllPendingBankCaptures() {
        pendingBankCaptureStore.clearAll()
    }

    fun duplicateTransaction(tx: FinancialTransaction) {
        viewModelScope.launch {
            val spaceId = currentActiveSpaceId()
            val copyTx = tx.copy(
                id = "",
                accountName = AccountScopeResolver.sanitizeAccountForMode(tx.accountName, spaceId.isNotBlank()),
                dateTimestamp = System.currentTimeMillis(),
                installmentCount = 1,
                installmentIndex = 1,
                authorName = userProfileConfig.value.displayName,
                createdAt = System.currentTimeMillis()
            )
            transactionRepository.addTransaction(copyTx, spaceId)
        }
    }

    // --- Contas Fixas, Empréstimos, Caixinhas, A Receber & Wishlist ---

    fun saveFixedBill(bill: FixedBillTemplate) {
        viewModelScope.launch {
            transactionRepository.saveFixedBill(bill, currentActiveSpaceId())
        }
    }

    fun updateFixedBillAmountForMonth(bill: FixedBillTemplate, monthKey: String, amount: Double) {
        viewModelScope.launch {
            transactionRepository.updateFixedBillAmountForMonth(
                bill = bill,
                monthKey = monthKey,
                amountForThisMonth = amount,
                sharedSpaceId = currentActiveSpaceId()
            )
        }
    }

    fun payFixedBillForMonth(bill: FixedBillTemplate, monthKey: String, amount: Double) {
        viewModelScope.launch {
            transactionRepository.payFixedBillForMonth(
                bill = bill,
                monthKey = monthKey,
                amountForThisMonth = amount,
                targetTimestamp = selectedMonthTimestamp(),
                sharedSpaceId = currentActiveSpaceId()
            )
        }
    }

    fun unpayFixedBillForMonth(bill: FixedBillTemplate, monthKey: String) {
        viewModelScope.launch {
            transactionRepository.unpayFixedBillForMonth(
                bill = bill,
                monthKey = monthKey,
                sharedSpaceId = currentActiveSpaceId()
            )
        }
    }

    fun deleteFixedBill(billId: String) {
        viewModelScope.launch {
            transactionRepository.deleteFixedBill(billId, currentActiveSpaceId())
        }
    }

    fun saveLoanContract(loan: LoanContract) {
        viewModelScope.launch {
            val spaceId = currentActiveSpaceId()
            val spaceKey = currentActiveSpaceKey()
            val state = _uiState.value
            transactionRepository.saveLoanContract(
                loan = loan,
                startMonth = state.selectedMonth,
                startYear = state.selectedYear,
                sharedSpaceId = spaceId
            ).onSuccess { savedLoanId ->
                appPreferences.markLoanScheduleSynced(spaceKey, savedLoanId)
            }
        }
    }

    fun payOrAmortizeLoan(
        loan: LoanContract,
        installmentsPaidNow: Int,
        customPaidAmount: Double,
        monthKey: String,
        isAmortization: Boolean
    ) {
        viewModelScope.launch {
            transactionRepository.payOrAmortizeLoanInstallment(
                loan = loan,
                installmentsPaidNow = installmentsPaidNow,
                customPaidAmount = customPaidAmount,
                monthKey = monthKey,
                targetTimestamp = selectedMonthTimestamp(),
                isAmortization = isAmortization,
                sharedSpaceId = currentActiveSpaceId()
            )
        }
    }

    fun deleteLoanContract(loanId: String) {
        viewModelScope.launch {
            transactionRepository.deleteLoanContract(loanId, currentActiveSpaceId())
        }
    }

    fun saveSavingsGoal(goal: SavingsGoal) {
        viewModelScope.launch {
            transactionRepository.saveSavingsGoal(goal, currentActiveSpaceId())
        }
    }

    fun deleteSavingsGoal(goalId: String) {
        viewModelScope.launch {
            transactionRepository.deleteSavingsGoal(goalId, currentActiveSpaceId())
        }
    }

    fun saveReceivable(item: ReceivableItem) {
        viewModelScope.launch {
            transactionRepository.saveReceivable(item, currentActiveSpaceId())
        }
    }

    fun markReceivableAsPaid(item: ReceivableItem) {
        viewModelScope.launch {
            transactionRepository.markReceivableAsPaid(item, selectedMonthTimestamp(), currentActiveSpaceId())
        }
    }

    fun deleteReceivable(itemId: String) {
        viewModelScope.launch {
            transactionRepository.deleteReceivable(itemId, currentActiveSpaceId())
        }
    }

    fun saveWishlistItem(item: WishlistItem) {
        viewModelScope.launch {
            transactionRepository.saveWishlistItem(item, currentActiveSpaceId())
        }
    }

    fun deleteWishlistItem(itemId: String) {
        viewModelScope.launch {
            transactionRepository.deleteWishlistItem(itemId, currentActiveSpaceId())
        }
    }

    // --- AI Smart Entry ---

    fun processNaturalLanguageInput(text: String) {
        if (text.isBlank()) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isProcessingAi = true,
                    aiStatusMessage = "Analisando com Gemini IA..."
                )
            }
            val result = aiRepository.parseNaturalLanguageTransaction(text)
            val extracted = result.getOrElse {
                aiRepository.fallbackHeuristicParse(text)
            }
            val amountSummary = if (extracted.amount > 0.0) {
                " • R$ ${String.format(Locale("pt", "BR"), "%.2f", extracted.amount)}"
            } else {
                ""
            }
            _uiState.update {
                it.copy(
                    isProcessingAi = false,
                    pendingAiDraft = extracted,
                    aiStatusMessage = "✨ Extraído: \"${extracted.title}\"$amountSummary • ${extracted.category} (pode editar abaixo)"
                )
            }
        }
    }

    fun processReceiptPhoto(bitmap: Bitmap) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isProcessingAi = true,
                    aiStatusMessage = "Lendo comprovante com Visão Computacional Gemini..."
                )
            }
            aiRepository.parseReceiptImage(bitmap)
                .onSuccess { extracted ->
                    _uiState.update {
                        it.copy(
                            isProcessingAi = false,
                            pendingAiDraft = extracted,
                            aiStatusMessage = "Comprovante analisado com sucesso! Revise os dados."
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isProcessingAi = false,
                            aiStatusMessage = "Não foi possível ler o comprovante: ${err.localizedMessage ?: "tente novamente"}"
                        )
                    }
                }
        }
    }

    fun autoCategorizeTitle(title: String, onCategorySuggested: (TransactionCategory) -> Unit) {
        if (title.length < 3) return
        viewModelScope.launch {
            aiRepository.suggestCategory(title)
                .onSuccess { onCategorySuggested(it) }
                .onFailure {
                    val fallback = aiRepository.fallbackHeuristicParse(title)
                    onCategorySuggested(TransactionCategory.fromLabelOrName(fallback.category))
                }
        }
    }

    fun clearPendingAiDraft() {
        _uiState.update { it.copy(pendingAiDraft = null, aiStatusMessage = null) }
    }

    // --- AI Financial Advisor & Couple Advisor ---

    fun sendAdvisorMessage(question: String) {
        if (question.isBlank()) return
        viewModelScope.launch {
            val spaceId = currentActiveSpaceId()
            val profile = userProfileConfig.value
            val userMsg = ChatMessage(role = "user", content = question.trim())
            transactionRepository.saveChatMessage(userMsg, spaceId)
            _uiState.update { it.copy(isAdvisorThinking = true) }

            val currentTx = currentMonthTransactions.value
            val currentBills = fixedBills.value
            val currentLoans = loans.value
            val budget = monthlyBudget.value

            val langInstruction = when (profile.languageCode) {
                "en-US" -> "Please reply in English (en-US)."
                "es-ES" -> "Por favor responde en Español (es-ES)."
                else -> "Responda em Português do Brasil (pt-BR)."
            }

            val spaceContextInstruction = if (spaceId.isNotBlank()) {
                "Contexto ativo: CONTA CONJUNTA compartilhada ($spaceId). Considere apenas os dados desta conta conjunta."
            } else {
                "Contexto ativo: CONTA PESSOAL individual. Considere apenas os dados pessoais do usuário."
            }

            val responseResult = aiRepository.askFinancialAdvisorWithActions(
                userQuestion = "$question ($spaceContextInstruction $langInstruction)",
                transactions = currentTx,
                fixedBills = currentBills,
                loans = currentLoans,
                monthlyBudget = budget
            )

            val answerText = responseResult.fold(
                onSuccess = { actionResponse ->
                    actionResponse.transactionsToCreate.forEach { extracted ->
                        if (extracted.amount > 0.0 && extracted.title.isNotBlank()) {
                            val tx = FinancialTransaction(
                                title = extracted.title,
                                amount = extracted.amount,
                                type = if (extracted.type.equals("INCOME", ignoreCase = true)) {
                                    TransactionType.INCOME.name
                                } else {
                                    TransactionType.EXPENSE.name
                                },
                                category = extracted.category,
                                dateTimestamp = selectedMonthTimestamp(),
                                paymentMethod = extracted.paymentMethod,
                                accountName = AccountScopeResolver.sanitizeAccountForMode(
                                    extracted.accountName,
                                    spaceId.isNotBlank()
                                ),
                                notes = extracted.notes.ifBlank { "Lançado via Chat Consultor IA" },
                                createdByAi = true,
                                isRecurring = extracted.isRecurring,
                                installmentCount = extracted.installmentCount.coerceIn(1, 360),
                                expenseNature = extracted.expenseNature,
                                authorName = profile.displayName
                            )
                            transactionRepository.addTransaction(tx, spaceId)
                        }
                    }
                    actionResponse.reply
                },
                onFailure = {
                    val lower = question.lowercase()
                    if (listOf("registra", "lança", "lanca", "anota", "gastei", "paguei", "recebi").any { lower.contains(it) }) {
                        val parts = question.split(Regex("""(?i)\s+e\s+|,""")).filter { it.isNotBlank() }
                        val createdList = mutableListOf<String>()
                        parts.forEach { part ->
                            val parsed = aiRepository.fallbackHeuristicParse(part)
                            if (parsed.amount > 0.0) {
                                val tx = FinancialTransaction(
                                    title = parsed.title,
                                    amount = parsed.amount,
                                    type = parsed.type,
                                    category = parsed.category,
                                    dateTimestamp = selectedMonthTimestamp(),
                                    paymentMethod = parsed.paymentMethod,
                                    accountName = AccountScopeResolver.sanitizeAccountForMode(
                                        parsed.accountName,
                                        spaceId.isNotBlank()
                                    ),
                                    notes = "Lançado via Chat IA",
                                    createdByAi = true,
                                    isRecurring = parsed.isRecurring,
                                    installmentCount = parsed.installmentCount,
                                    expenseNature = parsed.expenseNature,
                                    authorName = profile.displayName
                                )
                                transactionRepository.addTransaction(tx, spaceId)
                                createdList.add("• ${parsed.title}: R$ ${parsed.amount} (${parsed.category})")
                            }
                        }
                        if (createdList.isNotEmpty()) {
                            "Pronto! Registrei automaticamente para você:\n${createdList.joinToString("\n")}"
                        } else {
                            "Não consegui conectar ao Gemini no momento. Verifique sua conexão."
                        }
                    } else {
                        "Não consegui conectar ao Gemini no momento. Verifique sua conexão."
                    }
                }
            )

            val aiMsg = ChatMessage(role = "model", content = answerText)
            transactionRepository.saveChatMessage(aiMsg, spaceId)
            _uiState.update { it.copy(isAdvisorThinking = false) }
        }
    }

    fun clearAdvisorChat() {
        viewModelScope.launch {
            transactionRepository.clearChatHistory(currentActiveSpaceId())
        }
    }
}
