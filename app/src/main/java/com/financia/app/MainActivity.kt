package com.financia.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.hilt.navigation.compose.hiltViewModel
import com.financia.app.core.notifications.BillReminderNotifier
import com.financia.app.core.security.BiometricAuthHelper
import com.financia.app.core.util.AccountScopeResolver
import com.financia.app.core.widget.FinancIAWidgetProvider
import com.financia.app.ui.FinancIAViewModel
import com.financia.app.ui.components.UpdateDialog
import com.financia.app.ui.screens.AdvisorChatScreen
import com.financia.app.ui.screens.AuthScreen
import com.financia.app.ui.screens.DashboardScreen
import com.financia.app.ui.screens.FixedAndDebtsScreen
import com.financia.app.ui.screens.ProfileAndSharingScreen
import com.financia.app.ui.screens.SmartEntryScreen
import com.financia.app.ui.theme.AppThemeMode
import com.financia.app.ui.theme.FinancIATheme
import dagger.hilt.android.AndroidEntryPoint

enum class MainTab(val titlePt: String, val titleEn: String, val titleEs: String) {
    DASHBOARD("Início", "Home", "Inicio"),
    FIXED_AND_DEBTS("Fixas/Dívidas", "Bills/Debts", "Fijos/Deudas"),
    SMART_ADD("Lançar IA", "AI Entry", "Lanzar IA"),
    ADVISOR("Consultor", "Advisor", "Asesor"),
    PROFILE("Perfil", "Profile", "Perfil");

    fun labelForLanguage(langCode: String): String = when (langCode) {
        "en-US" -> titleEn
        "es-ES" -> titleEs
        else -> titlePt
    }
}

@AndroidEntryPoint
class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: FinancIAViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsState()
            FinancIATheme(themeMode = uiState.themeMode) {
                FinancIAAppRoot(activity = this, viewModel = viewModel)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FinancIAAppRoot(
    activity: FragmentActivity,
    viewModel: FinancIAViewModel
) {
    val context = LocalContext.current
    val currentUser by viewModel.currentUser.collectAsState()
    val profileConfig by viewModel.userProfileConfig.collectAsState()
    val uiState by viewModel.uiState.collectAsState()
    val monthTransactions by viewModel.currentMonthTransactions.collectAsState()
    val sixMonthsStats by viewModel.sixMonthsHistoryStats.collectAsState()
    val futureProjections by viewModel.futureProjections.collectAsState()
    val fixedBills by viewModel.fixedBills.collectAsState()
    val loans by viewModel.loans.collectAsState()
    val savingsGoals by viewModel.savingsGoals.collectAsState()
    val creditCards by viewModel.creditCards.collectAsState()
    val creditCardSummaries by viewModel.creditCardSummaries.collectAsState()
    val annualSummary by viewModel.annualSummary.collectAsState()
    val spendingAlerts by viewModel.spendingAlerts.collectAsState()
    val receivables by viewModel.receivables.collectAsState()
    val wishlist by viewModel.wishlist.collectAsState()
    val achievements by viewModel.achievements.collectAsState()
    val monthlyBudget by viewModel.monthlyBudget.collectAsState()
    val categoryBudgets by viewModel.categoryBudgets.collectAsState()
    val activeCustomAccounts by viewModel.activeCustomAccounts.collectAsState()
    val activeCustomCategories by viewModel.activeCustomCategories.collectAsState()
    val frequentExpenseTemplates by viewModel.frequentExpenseTemplates.collectAsState()
    val coupleSplitConfig by viewModel.coupleSplitConfig.collectAsState()
    val chatMessages by viewModel.chatMessages.collectAsState()
    val pendingBankCaptures by viewModel.pendingBankCaptures.collectAsState()

    val isCoupleModeActive = AccountScopeResolver.isCoupleModeActive(
        isViewingSharedCoupleSpace = uiState.isViewingSharedCoupleSpace,
        configuredSharedSpaceId = profileConfig.sharedSpaceId
    )
    val activeSpaceKey = AccountScopeResolver.uiScopeKey(
        isViewingSharedCoupleSpace = uiState.isViewingSharedCoupleSpace,
        configuredSharedSpaceId = profileConfig.sharedSpaceId
    )

    val snackbarHostState = remember { SnackbarHostState() }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> }

    LaunchedEffect(currentUser, fixedBills, loans, creditCards, isCoupleModeActive) {
        if (currentUser != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
                if (!granted) {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
            BillReminderNotifier.checkAndNotifyDueBills(
                context = context,
                fixedBills = fixedBills,
                loans = loans,
                creditCards = creditCards,
                isCoupleMode = isCoupleModeActive
            )
        }
    }

    LaunchedEffect(uiState.isPrivacyMode) {
        FinancIAWidgetProvider.refreshWidgets(context)
    }

    LaunchedEffect(uiState.lastDeletedTransactions) {
        val deletedList = uiState.lastDeletedTransactions
        if (deletedList.isNotEmpty()) {
            val message = if (deletedList.size == 1) {
                "'${deletedList.first().title}' excluído"
            } else {
                "${deletedList.size} parcelas excluídas (esta e seguintes)"
            }
            val result = snackbarHostState.showSnackbar(
                message = message,
                actionLabel = "Desfazer",
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) {
                viewModel.undoDeleteTransaction()
            } else {
                viewModel.clearLastDeletedTransaction()
            }
        }
    }

    var isBiometricEnabled by remember {
        mutableStateOf(BiometricAuthHelper.isBiometricEnabled(context))
    }
    var isAppUnlocked by rememberSaveable {
        mutableStateOf(!BiometricAuthHelper.isBiometricEnabled(context))
    }

    LaunchedEffect(currentUser, isBiometricEnabled) {
        if (currentUser != null && isBiometricEnabled && !isAppUnlocked) {
            BiometricAuthHelper.showBiometricPrompt(
                activity = activity,
                onSuccess = { isAppUnlocked = true },
                onError = {}
            )
        }
    }

    if (uiState.showUpdateDialog && uiState.updateInfo != null) {
        UpdateDialog(
            updateInfo = uiState.updateInfo!!,
            isDownloading = uiState.isDownloadingUpdate,
            downloadProgress = uiState.updateProgress,
            downloadProgressText = uiState.updateProgressText,
            downloadedFile = uiState.downloadedApkFile,
            updateError = uiState.updateError,
            canInstall = viewModel.canRequestPackageInstalls(),
            onDismiss = viewModel::dismissUpdateDialog,
            onDownload = viewModel::startUpdateDownload,
            onInstall = viewModel::installDownloadedApk,
            onRequestPermission = viewModel::requestInstallPermission
        )
    }

    if (currentUser == null) {
        AuthScreen(
            isLoading = uiState.isLoadingAuth,
            errorMessage = uiState.authError,
            onSignIn = viewModel::signIn,
            onSignUp = viewModel::signUp,
            onGoogleSignIn = viewModel::signInWithGoogle,
            onGoogleSignInError = viewModel::setAuthError,
            onGuestSignIn = viewModel::signInAsGuest,
            onClearError = viewModel::clearAuthError
        )
        return
    }

    if (isBiometricEnabled && !isAppUnlocked) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Image(
                    painter = painterResource(id = R.drawable.financia_logo),
                    contentDescription = "FinancIA Logo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(110.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .border(1.5.dp, Color(0xFFBC9A52), RoundedCornerShape(24.dp))
                )
                Spacer(modifier = Modifier.height(16.dp))
                Icon(
                    imageVector = Icons.Default.Fingerprint,
                    contentDescription = "Biometria",
                    tint = Color(0xFFD8B970),
                    modifier = Modifier.size(36.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "FinancIA Protegido",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Confirme sua digital ou PIN para acessar seus dados financeiros.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(24.dp))
                Button(
                    onClick = {
                        BiometricAuthHelper.showBiometricPrompt(
                            activity = activity,
                            onSuccess = { isAppUnlocked = true },
                            onError = { err ->
                                Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                            }
                        )
                    }
                ) {
                    Text("Desbloquear com Biometria")
                }
            }
        }
        return
    }

    var currentTab by rememberSaveable {
        val target = activity.intent?.getStringExtra("target_tab")
        val initial = when (target) {
            "SMART_ADD" -> MainTab.SMART_ADD
            "ADVISOR" -> MainTab.ADVISOR
            "FIXED_AND_DEBTS" -> MainTab.FIXED_AND_DEBTS
            "PROFILE" -> MainTab.PROFILE
            "DASHBOARD" -> MainTab.DASHBOARD
            else -> runCatching { MainTab.valueOf(viewModel.getLastActiveTab()) }
                .getOrDefault(MainTab.DASHBOARD)
        }
        mutableStateOf(initial)
    }

    LaunchedEffect(currentTab) {
        viewModel.setLastActiveTab(currentTab.name)
    }
    val displayUserName = profileConfig.displayName.takeIf { it.isNotBlank() }
        ?: currentUser?.displayName?.takeIf { it.isNotBlank() }
        ?: currentUser?.email?.substringBefore("@")
        ?: "Alisson"

    val langCode = profileConfig.languageCode

    val toggleBiometricAction = {
        if (!BiometricAuthHelper.isBiometricAvailable(context)) {
            Toast.makeText(
                context,
                "Configure uma digital ou bloqueio de tela nas configurações do Android.",
                Toast.LENGTH_LONG
            ).show()
        } else {
            val nextState = !isBiometricEnabled
            BiometricAuthHelper.setBiometricEnabled(context, nextState)
            isBiometricEnabled = nextState
            isAppUnlocked = true
            val msg = if (nextState) {
                "Proteção por Biometria ATIVADA!"
            } else {
                "Proteção por Biometria DESATIVADA."
            }
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Text(
                            text = "FinancIA • ${currentTab.labelForLanguage(langCode)}",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    actions = {
                        IconButton(onClick = { viewModel.cycleThemeMode() }) {
                            Icon(
                                imageVector = when (uiState.themeMode) {
                                    AppThemeMode.EMERALD_DARK -> Icons.Default.DarkMode
                                    AppThemeMode.ULTRAVIOLET -> Icons.Default.AutoAwesome
                                    AppThemeMode.GOLD_BLACK -> Icons.Default.DarkMode
                                    AppThemeMode.LIGHT -> Icons.Default.LightMode
                                },
                                contentDescription = "Alternar Tema (${uiState.themeMode.label})"
                            )
                        }

                        IconButton(onClick = { viewModel.checkForGitHubUpdates(silent = false) }) {
                            BadgedBox(
                                badge = {
                                    if (uiState.updateInfo?.hasUpdate == true) {
                                        Badge()
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SystemUpdate,
                                    contentDescription = "Verificar Atualização do App"
                                )
                            }
                        }

                        IconButton(onClick = { currentTab = MainTab.PROFILE }) {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = "Abrir Painel de Perfil & Casal",
                                tint = if (currentTab == MainTab.PROFILE) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                )

                // Barra persistente de separação explícita entre Conta Pessoal e Conta Casal em todas as abas
                if (profileConfig.sharedSpaceId.isNotBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 1.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val personalSelected = !isCoupleModeActive
                            val personalAccent = MaterialTheme.colorScheme.primary
                            Surface(
                                onClick = { viewModel.setSharedCoupleView(false) },
                                shape = RoundedCornerShape(12.dp),
                                color = if (personalSelected) personalAccent.copy(alpha = 0.16f)
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                border = BorderStroke(
                                    width = if (personalSelected) 1.5.dp else 1.dp,
                                    color = if (personalSelected) personalAccent
                                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 7.dp, horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Person,
                                        contentDescription = null,
                                        tint = if (personalSelected) personalAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Conta Pessoal",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (personalSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (personalSelected) personalAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                            }

                            val coupleAccent = Color(0xFFEC4899)
                            Surface(
                                onClick = { viewModel.setSharedCoupleView(true) },
                                shape = RoundedCornerShape(12.dp),
                                color = if (isCoupleModeActive) coupleAccent.copy(alpha = 0.16f)
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                border = BorderStroke(
                                    width = if (isCoupleModeActive) 1.5.dp else 1.dp,
                                    color = if (isCoupleModeActive) coupleAccent
                                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 7.dp, horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Favorite,
                                        contentDescription = null,
                                        tint = if (isCoupleModeActive) coupleAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Conta Conjunta",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (isCoupleModeActive) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isCoupleModeActive) coupleAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = currentTab == MainTab.DASHBOARD,
                    onClick = { currentTab = MainTab.DASHBOARD },
                    icon = { Icon(Icons.Default.AccountBalanceWallet, contentDescription = null) },
                    label = {
                        Text(
                            text = MainTab.DASHBOARD.labelForLanguage(langCode),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                )
                NavigationBarItem(
                    selected = currentTab == MainTab.FIXED_AND_DEBTS,
                    onClick = { currentTab = MainTab.FIXED_AND_DEBTS },
                    icon = { Icon(Icons.Default.AccountBalance, contentDescription = null) },
                    label = {
                        Text(
                            text = MainTab.FIXED_AND_DEBTS.labelForLanguage(langCode),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                )
                NavigationBarItem(
                    selected = currentTab == MainTab.SMART_ADD,
                    onClick = { currentTab = MainTab.SMART_ADD },
                    icon = { Icon(Icons.Default.AutoAwesome, contentDescription = null) },
                    label = {
                        Text(
                            text = MainTab.SMART_ADD.labelForLanguage(langCode),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                )
                NavigationBarItem(
                    selected = currentTab == MainTab.ADVISOR,
                    onClick = { currentTab = MainTab.ADVISOR },
                    icon = { Icon(Icons.Default.ChatBubbleOutline, contentDescription = null) },
                    label = {
                        Text(
                            text = MainTab.ADVISOR.labelForLanguage(langCode),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                )
                NavigationBarItem(
                    selected = currentTab == MainTab.PROFILE,
                    onClick = { currentTab = MainTab.PROFILE },
                    icon = { Icon(Icons.Default.Person, contentDescription = null) },
                    label = {
                        Text(
                            text = MainTab.PROFILE.labelForLanguage(langCode),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                )
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            when (currentTab) {
                MainTab.DASHBOARD -> {
                    key(activeSpaceKey) {
                        DashboardScreen(
                            userName = displayUserName,
                            transactions = monthTransactions,
                            sixMonthsStats = sixMonthsStats,
                            futureProjections = futureProjections,
                            fixedBills = fixedBills,
                            loans = loans,
                            savingsGoals = savingsGoals,
                            wishlist = wishlist,
                            creditCards = creditCards,
                            creditCardSummaries = creditCardSummaries,
                            annualSummary = annualSummary,
                            spendingAlerts = spendingAlerts,
                            pendingBankCaptures = pendingBankCaptures,
                            dashboardVisibility = uiState.dashboardVisibility,
                            categoryBudgets = categoryBudgets,
                            customAccounts = activeCustomAccounts,
                            customCategories = activeCustomCategories,
                            selectedMonth = uiState.selectedMonth,
                            selectedYear = uiState.selectedYear,
                            searchQuery = uiState.searchQuery,
                            selectedCategory = uiState.selectedCategoryFilter,
                            monthlyBudget = monthlyBudget,
                            payDay = profileConfig.payDay,
                            isPrivacyMode = uiState.isPrivacyMode,
                            sharedSpaceId = profileConfig.sharedSpaceId,
                            isViewingSharedSpace = isCoupleModeActive,
                            onToggleSharedSpaceView = viewModel::toggleSharedCoupleView,
                            onOpenProfile = { currentTab = MainTab.PROFILE },
                            onPreviousMonth = viewModel::previousMonth,
                            onNextMonth = viewModel::nextMonth,
                            onSearchQueryChange = viewModel::setSearchQuery,
                            onSelectCategory = viewModel::setCategoryFilter,
                            onTogglePrivacyMode = viewModel::togglePrivacyMode,
                            onSaveMonthlyBudget = viewModel::updateMonthlyBudget,
                            onSaveCategoryBudget = viewModel::updateCategoryBudget,
                            onSaveWishlistItem = viewModel::saveWishlistItem,
                            onDeleteWishlistItem = viewModel::deleteWishlistItem,
                            onSaveCreditCard = viewModel::saveCreditCard,
                            onDeleteCreditCard = viewModel::deleteCreditCard,
                            onPayCreditCardInvoice = viewModel::payCreditCardInvoice,
                            onUnpayCreditCardInvoice = viewModel::unpayCreditCardInvoice,
                            onImportCreditCardStatement = { uri, card ->
                                viewModel.importCreditCardStatementFile(context, uri, card) { count ->
                                    val msg = if (count > 0) {
                                        "$count compra(s) importada(s) na fatura ${card.name}!"
                                    } else {
                                        "Nenhuma compra válida encontrada no arquivo (use CSV ou OFX)."
                                    }
                                    Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                                }
                            },
                            onAddRecurringIncomeQuick = viewModel::addRecurringIncomeQuick,
                            onAddCreditCardItem = viewModel::addCreditCardItem,
                            onDepositSavingsGoal = { goal, amt ->
                                viewModel.saveSavingsGoal(goal.copy(currentAmount = goal.currentAmount + amt))
                            },
                            seriesCountProvider = viewModel::getSeriesCountFor,
                            onEditTransaction = { original, edited, applyToAll ->
                                viewModel.updateExistingTransaction(
                                    original = original,
                                    edited = edited,
                                    applyToAllInstallments = applyToAll
                                ) { result ->
                                    if (result.isSuccess) {
                                        val count = result.getOrDefault(1)
                                        val msg = if (count > 1) {
                                            "$count parcelas atualizadas!"
                                        } else {
                                            "Lançamento atualizado!"
                                        }
                                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                    } else {
                                        Toast.makeText(
                                            context,
                                            "Erro ao atualizar: ${result.exceptionOrNull()?.localizedMessage ?: "tente novamente"}",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                                }
                            },
                            onDuplicateTransaction = viewModel::duplicateTransaction,
                            onDeleteTransaction = viewModel::deleteTransaction,
                            onToggleTransactionPaid = viewModel::toggleTransactionPaid,
                            onApprovePendingBankCapture = { capture ->
                                viewModel.approvePendingBankCapture(capture, saveInCurrentSpace = true)
                                Toast.makeText(context, "Lançamento '${capture.title}' confirmado!", Toast.LENGTH_SHORT).show()
                            },
                            onDismissPendingBankCapture = viewModel::dismissPendingBankCapture,
                            onClearAllPendingBankCaptures = viewModel::clearAllPendingBankCaptures,
                            onMoveTransactionToOtherSpace = viewModel::moveTransactionToOtherSpace,
                            onStopRecurringTransaction = viewModel::stopRecurringFromSelectedMonth,
                            onOpenSmartAdd = { currentTab = MainTab.SMART_ADD },
                            onOpenFixedAndDebts = { currentTab = MainTab.FIXED_AND_DEBTS },
                            onConvertCardInvoiceToRenegotiation = viewModel::saveLoanContract,
                            onAskAiCanIBuy = { prompt ->
                                currentTab = MainTab.ADVISOR
                                viewModel.sendAdvisorMessage(prompt)
                            }
                        )
                    }
                }

                MainTab.FIXED_AND_DEBTS -> {
                    key(activeSpaceKey) {
                        FixedAndDebtsScreen(
                            selectedMonth = uiState.selectedMonth,
                            selectedYear = uiState.selectedYear,
                            fixedBills = fixedBills,
                            loans = loans,
                            savingsGoals = savingsGoals,
                            receivables = receivables,
                            availableAccounts = AccountScopeResolver.availableAccountsForMode(
                                isCoupleMode = isCoupleModeActive,
                                creditCards = creditCards,
                                customAccounts = activeCustomAccounts
                            ),
                            onSaveFixedBill = viewModel::saveFixedBill,
                            onUpdateFixedBillAmountForMonth = viewModel::updateFixedBillAmountForMonth,
                            onPayFixedBillForMonth = viewModel::payFixedBillForMonth,
                            onUnpayFixedBillForMonth = viewModel::unpayFixedBillForMonth,
                            onDeleteFixedBill = viewModel::deleteFixedBill,
                            onSaveLoanContract = viewModel::saveLoanContract,
                            onPayOrAmortizeLoan = viewModel::payOrAmortizeLoan,
                            onDeleteLoanContract = viewModel::deleteLoanContract,
                            onSaveSavingsGoal = viewModel::saveSavingsGoal,
                            onDeleteSavingsGoal = viewModel::deleteSavingsGoal,
                            onSaveReceivable = viewModel::saveReceivable,
                            onMarkReceivableAsPaid = viewModel::markReceivableAsPaid,
                            onDeleteReceivable = viewModel::deleteReceivable,
                            onSimulatePayoffInAiChat = {
                                currentTab = MainTab.ADVISOR
                                viewModel.sendAdvisorMessage(
                                    "Analise meus empréstimos, financiamentos e renegociações ativas e monte um plano estratégico de quitação e amortização (Efeito Bola de Neve vs. Juros) considerando meu saldo e minhas contas fixas."
                                )
                            }
                        )
                    }
                }

                MainTab.SMART_ADD -> {
                    key(activeSpaceKey) {
                        SmartEntryScreen(
                            isProcessingAi = uiState.isProcessingAi,
                            aiStatusMessage = uiState.aiStatusMessage,
                            pendingAiDraft = uiState.pendingAiDraft,
                            customAccounts = activeCustomAccounts,
                            customCategories = activeCustomCategories,
                            creditCards = creditCards,
                            frequentTemplates = frequentExpenseTemplates,
                            isCoupleMode = isCoupleModeActive,
                            sharedSpaceId = profileConfig.sharedSpaceId,
                            onAnalyzeText = viewModel::processNaturalLanguageInput,
                            onAnalyzeReceiptBitmap = viewModel::processReceiptPhoto,
                            onAutoCategorize = viewModel::autoCategorizeTitle,
                            onSaveTransaction = viewModel::addManualTransaction,
                            onTransactionSavedNavigateHome = {
                                viewModel.clearPendingAiDraft()
                                currentTab = MainTab.DASHBOARD
                            }
                        )
                    }
                }

                MainTab.ADVISOR -> {
                    key(activeSpaceKey) {
                        AdvisorChatScreen(
                            messages = chatMessages,
                            isThinking = uiState.isAdvisorThinking,
                            isCoupleMode = isCoupleModeActive,
                            sharedSpaceId = profileConfig.sharedSpaceId,
                            onSendMessage = viewModel::sendAdvisorMessage,
                            onClearChat = viewModel::clearAdvisorChat
                        )
                    }
                }

                MainTab.PROFILE -> {
                    ProfileAndSharingScreen(
                        profileConfig = profileConfig,
                        monthTransactions = monthTransactions,
                        fixedBills = fixedBills,
                        loans = loans,
                        selectedMonth = uiState.selectedMonth,
                        selectedYear = uiState.selectedYear,
                        annualSummary = annualSummary,
                        coupleSplitConfig = coupleSplitConfig,
                        achievements = achievements,
                        activeCustomAccounts = activeCustomAccounts,
                        activeCustomCategories = activeCustomCategories,
                        isViewingSharedSpace = isCoupleModeActive,
                        isPrivacyMode = uiState.isPrivacyMode,
                        isBiometricEnabled = isBiometricEnabled,
                        themeMode = uiState.themeMode,
                        dashboardVisibility = uiState.dashboardVisibility,
                        onUpdateDashboardVisibility = viewModel::updateDashboardVisibility,
                        onSaveProfile = viewModel::saveUserProfileConfig,
                        onSaveCoupleSplitConfig = viewModel::saveCoupleSplitConfig,
                        onSaveCustomAccounts = viewModel::updateCustomAccounts,
                        onSaveCustomCategories = viewModel::updateCustomCategories,
                        onCreateOrJoinSharedSpace = viewModel::createOrJoinSharedSpace,
                        onLeaveSharedSpace = viewModel::leaveSharedSpace,
                        onToggleSharedSpaceView = viewModel::toggleSharedCoupleView,
                        onSetSharedCoupleView = viewModel::setSharedCoupleView,
                        onTogglePrivacyMode = viewModel::togglePrivacyMode,
                        onToggleBiometric = toggleBiometricAction,
                        onCycleThemeMode = viewModel::cycleThemeMode,
                        onSetThemeMode = viewModel::setThemeMode,
                        onImportStatement = { uri, accName, onDone ->
                            viewModel.importBankStatementFile(context, uri, accName, onDone)
                        },
                        onRunCoupleAiMeeting = {
                            if (isCoupleModeActive) {
                                currentTab = MainTab.ADVISOR
                                viewModel.sendAdvisorMessage(
                                    "Faça nossa Reunião Financeira da Conta Conjunta deste mês! Analise nossas despesas fixas (água, luz, moradia), gastos variáveis, empréstimos e a divisão entre nós (${profileConfig.coupleSplitMode}), e dê 3 recomendações práticas para economizarmos e atingirmos nossas metas juntos."
                                )
                            }
                        },
                        onSignOut = viewModel::signOut
                    )
                }
            }
        }
    }
}
