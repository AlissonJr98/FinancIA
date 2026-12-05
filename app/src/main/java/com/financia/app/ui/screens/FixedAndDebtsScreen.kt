package com.financia.app.ui.screens

import android.content.Intent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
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
import androidx.compose.ui.text.style.TextDecoration
import kotlin.math.pow
import com.financia.app.core.util.CurrencyInputFormatter
import com.financia.app.core.util.InstallmentSeriesHelper
import com.financia.app.ui.components.FinancIACurrencyField
import com.financia.app.ui.components.FinancIASegmentedFilter
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.financia.app.data.model.FixedBillTemplate
import com.financia.app.data.model.LoanContract
import com.financia.app.data.model.LoanType
import com.financia.app.data.model.ReceivableItem
import com.financia.app.data.model.SavingsGoal
import com.financia.app.data.model.TransactionCategory
import com.financia.app.ui.components.FinancIADropdownField
import com.financia.app.ui.components.FinancIATextField
import com.financia.app.ui.theme.AiPurple
import com.financia.app.ui.theme.ExpenseRed
import com.financia.app.ui.theme.IncomeGreen
import java.text.DateFormatSymbols
import java.text.NumberFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs

@Composable
fun FixedAndDebtsScreen(
    selectedMonth: Int,
    selectedYear: Int,
    fixedBills: List<FixedBillTemplate>,
    loans: List<LoanContract>,
    savingsGoals: List<SavingsGoal>,
    receivables: List<ReceivableItem>,
    availableAccounts: List<String> = emptyList(),
    onSaveFixedBill: (FixedBillTemplate) -> Unit,
    onUpdateFixedBillAmountForMonth: (FixedBillTemplate, String, Double) -> Unit = { _, _, _ -> },
    onPayFixedBillForMonth: (FixedBillTemplate, String, Double) -> Unit,
    onUnpayFixedBillForMonth: (FixedBillTemplate, String) -> Unit = { _, _ -> },
    onDeleteFixedBill: (String) -> Unit,
    onSaveLoanContract: (LoanContract) -> Unit,
    onPayOrAmortizeLoan: (LoanContract, Int, Double, String, Boolean) -> Unit,
    onDeleteLoanContract: (String) -> Unit,
    onSaveSavingsGoal: (SavingsGoal) -> Unit,
    onDeleteSavingsGoal: (String) -> Unit,
    onSaveReceivable: (ReceivableItem) -> Unit,
    onMarkReceivableAsPaid: (ReceivableItem) -> Unit,
    onDeleteReceivable: (String) -> Unit,
    onSimulatePayoffInAiChat: () -> Unit
) {
    val context = LocalContext.current
    val currencyFormatter = remember { NumberFormat.getCurrencyInstance(Locale("pt", "BR")) }
    val monthKey = remember(selectedMonth, selectedYear) {
        String.format(Locale.US, "%04d-%02d", selectedYear, selectedMonth + 1)
    }
    val monthNames = remember { DateFormatSymbols(Locale("pt", "BR")).months }
    val currentMonthLabel = remember(selectedMonth, selectedYear) {
        val raw = monthNames.getOrElse(selectedMonth) { "Mês" }
        "${raw.replaceFirstChar { it.titlecase(Locale("pt", "BR")) }} $selectedYear"
    }

    val todayDay = remember { Calendar.getInstance().get(Calendar.DAY_OF_MONTH) }

    // 0 = Contas Fixas, 1 = Empréstimos/Renegociação, 2 = Caixinhas, 3 = Quem me Deve (A Receber)
    var activeSection by remember { mutableIntStateOf(0) }

    var showAddFixedBillDialog by remember { mutableStateOf(false) }
    var billToEditAmountDialog by remember { mutableStateOf<FixedBillTemplate?>(null) }
    var markPaidAfterSavingAmount by remember { mutableStateOf(false) }

    var showAddLoanDialog by remember { mutableStateOf(false) }
    var editingLoanDialog by remember { mutableStateOf<LoanContract?>(null) }
    var loanToAmortizeDialog by remember { mutableStateOf<LoanContract?>(null) }

    var showAddGoalDialog by remember { mutableStateOf(false) }
    var goalToDepositDialog by remember { mutableStateOf<SavingsGoal?>(null) }

    var showAddReceivableDialog by remember { mutableStateOf(false) }

    // --- Modal: Nova Conta Fixa (Água, Luz, Internet, Aluguel...) ---
    if (showAddFixedBillDialog) {
        var billName by remember { mutableStateOf("") }
        var billDueDay by remember { mutableStateOf("10") }
        var billDefaultDigits by remember { mutableStateOf("") }
        var resetsEachMonth by remember { mutableStateOf(false) }
        var userTouchedResetSwitch by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showAddFixedBillDialog = false },
            title = { Text("Nova Conta Fixa Mensal") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Ex: Água, Energia (Luz), Internet, Gás, Condomínio ou Aluguel. Contas de Água e Luz zeram automaticamente no próximo mês!",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("Água", "Energia (Luz)", "Internet", "Gás", "Aluguel").forEach { preset ->
                            AssistChip(
                                onClick = {
                                    billName = preset
                                    if (!userTouchedResetSwitch) {
                                        resetsEachMonth = FixedBillTemplate.isVariableUtilityName(preset)
                                    }
                                },
                                label = { Text(preset, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = billName,
                        onValueChange = { nextName ->
                            billName = nextName
                            if (!userTouchedResetSwitch) {
                                resetsEachMonth = FixedBillTemplate.isVariableUtilityName(nextName)
                            }
                        },
                        label = { Text("Nome da Conta (ex: Água, Luz, Internet)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = billDueDay,
                        onValueChange = { billDueDay = it.filter { ch -> ch.isDigit() }.take(2) },
                        label = { Text("Dia do Vencimento (1 a 31)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Valor muda todo mês",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (resetsEachMonth) "Zera no mês seguinte (ideal p/ Água e Luz)"
                                else "Repete o valor fixo todo mês",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = resetsEachMonth,
                            onCheckedChange = {
                                userTouchedResetSwitch = true
                                resetsEachMonth = it
                            }
                        )
                    }
                    if (!resetsEachMonth) {
                        FinancIACurrencyField(
                            valueDigits = billDefaultDigits,
                            onValueDigitsChange = { billDefaultDigits = it },
                            label = "Valor Fixo Mensal (opcional)"
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (billName.isNotBlank()) {
                            val day = billDueDay.toIntOrNull()?.coerceIn(1, 31) ?: 10
                            val baseAmt = if (resetsEachMonth) 0.0 else CurrencyInputFormatter.doubleFromDigits(billDefaultDigits)
                            onSaveFixedBill(
                                FixedBillTemplate(
                                    name = billName.trim(),
                                    category = TransactionCategory.MORADIA.label,
                                    dueDay = day,
                                    defaultAmount = baseAmt,
                                    isFixedValue = !resetsEachMonth
                                )
                            )
                            showAddFixedBillDialog = false
                        }
                    }
                ) {
                    Text("Criar Conta Fixa")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddFixedBillDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }

    // --- Modal: Informar/Editar Valor do Mês (SEM dar baixa automática como paga!) ---
    if (billToEditAmountDialog != null) {
        val bill = billToEditAmountDialog!!
        val initialDigits = CurrencyInputFormatter.digitsFromDouble(bill.amountForMonth(monthKey))
        var monthAmountDigits by remember(bill) { mutableStateOf(initialDigits) }
        val avgPrev = bill.averagePreviousAmount(monthKey)

        AlertDialog(
            onDismissRequest = {
                billToEditAmountDialog = null
                markPaidAfterSavingAmount = false
            },
            title = {
                Text(
                    if (markPaidAfterSavingAmount) "Pagar ${bill.name} em $currentMonthLabel"
                    else "Valor de ${bill.name} em $currentMonthLabel"
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (markPaidAfterSavingAmount) {
                            "Informe o valor final para marcar ${bill.name} como Paga ✅ e lançar nas despesas de $currentMonthLabel."
                        } else if (bill.isPaidInMonth(monthKey)) {
                            "Atualize o valor de ${bill.name} neste mês. A despesa vinculada também será atualizada."
                        } else {
                            "Informe o valor da conta de ${bill.name} neste mês. Ela continuará como Pendente até você tocar em \"Marcar Pago\" quando realmente pagar."
                        },
                        style = MaterialTheme.typography.bodySmall
                    )
                    if (avgPrev > 0) {
                        Text(
                            text = "Média/Base anterior: ${currencyFormatter.format(avgPrev)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = AiPurple,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    FinancIACurrencyField(
                        valueDigits = monthAmountDigits,
                        onValueDigitsChange = { monthAmountDigits = it },
                        label = "Valor deste mês"
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = CurrencyInputFormatter.doubleFromDigits(monthAmountDigits)
                        if (amt > 0.0) {
                            if (markPaidAfterSavingAmount) {
                                onPayFixedBillForMonth(bill, monthKey, amt)
                            } else {
                                onUpdateFixedBillAmountForMonth(bill, monthKey, amt)
                            }
                            billToEditAmountDialog = null
                            markPaidAfterSavingAmount = false
                        }
                    }
                ) {
                    Text(if (markPaidAfterSavingAmount) "Confirmar Pagamento" else "Salvar Valor")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        billToEditAmountDialog = null
                        markPaidAfterSavingAmount = false
                    }
                ) {
                    Text("Cancelar")
                }
            }
        )
    }

    // --- Modal: Novo ou Editar Empréstimo, Financiamento ou Renegociação ---
    if (showAddLoanDialog || editingLoanDialog != null) {
        val editingLoan = editingLoanDialog
        var loanTitle by remember(editingLoan) { mutableStateOf(editingLoan?.title ?: "") }
        var selectedLoanType by remember(editingLoan) { mutableStateOf(editingLoan?.loanType ?: LoanType.EMPRESTIMO.label) }
        val loanAccountOptions = remember(availableAccounts) {
            (listOf(InstallmentSeriesHelper.LOAN_DEFAULT_ACCOUNT) + availableAccounts).distinct()
        }
        var selectedLoanAccount by remember(editingLoan, loanAccountOptions) {
            mutableStateOf(
                editingLoan?.accountName?.takeIf { it.isNotBlank() }
                    ?: InstallmentSeriesHelper.LOAN_DEFAULT_ACCOUNT
            )
        }
        var inputMode by remember(editingLoan) { mutableStateOf("Por Parcela") }
        var amountDigits by remember(editingLoan) {
            mutableStateOf(CurrencyInputFormatter.digitsFromDouble(editingLoan?.installmentAmount ?: 0.0))
        }
        var totalInstallmentsText by remember(editingLoan) {
            mutableStateOf((editingLoan?.totalInstallments ?: 48).toString())
        }
        var paidInstallmentsText by remember(editingLoan) {
            mutableStateOf((editingLoan?.paidInstallments ?: 0).toString())
        }
        var dueDayText by remember(editingLoan) {
            mutableStateOf((editingLoan?.dueDay ?: 15).toString())
        }
        var interestText by remember(editingLoan) {
            val rate = editingLoan?.interestRateMonthly ?: 0.0
            mutableStateOf(if (rate > 0.0) rate.toString() else "")
        }

        val parsedTotalInst = (totalInstallmentsText.toIntOrNull() ?: 1).coerceIn(1, 480)
        val parsedPaidInst = (paidInstallmentsText.toIntOrNull() ?: 0).coerceIn(0, parsedTotalInst)
        val parsedRemainingInst = (parsedTotalInst - parsedPaidInst).coerceAtLeast(0)
        val enteredMoney = CurrencyInputFormatter.doubleFromDigits(amountDigits)
        val computedInstallment = if (inputMode == "Por Total") {
            if (parsedTotalInst > 0) enteredMoney / parsedTotalInst else 0.0
        } else {
            enteredMoney
        }
        val computedTotalContract = computedInstallment * parsedTotalInst
        val computedPaidTotal = computedInstallment * parsedPaidInst
        val computedRemainingTotal = computedInstallment * parsedRemainingInst

        AlertDialog(
            onDismissRequest = {
                showAddLoanDialog = false
                editingLoanDialog = null
            },
            title = {
                Text(
                    if (editingLoan != null) "Editar Empréstimo / Renegociação"
                    else "Novo Empréstimo / Renegociação"
                )
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FinancIADropdownField(
                        label = "Tipo de Contrato / Dívida",
                        selectedValue = selectedLoanType,
                        options = LoanType.entries.map { it.label },
                        onOptionSelected = { selectedLoanType = it }
                    )
                    OutlinedTextField(
                        value = loanTitle,
                        onValueChange = { loanTitle = it },
                        label = { Text("Descrição (ex: Financiamento Carro / Renegociação)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    FinancIADropdownField(
                        label = "Conta / Banco Vinculado",
                        selectedValue = selectedLoanAccount,
                        options = loanAccountOptions,
                        onOptionSelected = { selectedLoanAccount = it }
                    )
                    FinancIASegmentedFilter(
                        options = listOf("Por Parcela", "Por Total"),
                        selectedOption = inputMode,
                        onOptionSelected = { nextMode ->
                            if (nextMode != inputMode) {
                                val nextVal = if (nextMode == "Por Total") computedTotalContract else computedInstallment
                                amountDigits = CurrencyInputFormatter.digitsFromDouble(nextVal)
                                inputMode = nextMode
                            }
                        }
                    )
                    FinancIACurrencyField(
                        valueDigits = amountDigits,
                        onValueDigitsChange = { amountDigits = it },
                        label = if (inputMode == "Por Total") "Valor Total do Contrato" else "Valor da Parcela Mensal"
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = totalInstallmentsText,
                            onValueChange = { totalInstallmentsText = it.filter { ch -> ch.isDigit() }.take(3) },
                            label = { Text("Total Parcelas") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = paidInstallmentsText,
                            onValueChange = { paidInstallmentsText = it.filter { ch -> ch.isDigit() }.take(3) },
                            label = { Text("Já Pagas") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = dueDayText,
                            onValueChange = { dueDayText = it.filter { ch -> ch.isDigit() }.take(2) },
                            label = { Text("Dia Venc.") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = interestText,
                            onValueChange = { interestText = it },
                            label = { Text("Juros % a.m. (opc.)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Resumo em tempo real da soma total e saldo restante a pagar
                    if (computedInstallment > 0.0) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Resumo Calculado do Contrato",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Parcela (${parsedTotalInst}x):", style = MaterialTheme.typography.bodySmall)
                                    Text(
                                        currencyFormatter.format(computedInstallment),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Valor Total Somado:", style = MaterialTheme.typography.bodySmall)
                                    Text(
                                        currencyFormatter.format(computedTotalContract),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                if (parsedPaidInst > 0) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("Já Pago (${parsedPaidInst}x):", style = MaterialTheme.typography.bodySmall, color = IncomeGreen)
                                        Text(
                                            currencyFormatter.format(computedPaidTotal),
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Bold,
                                            color = IncomeGreen
                                        )
                                    }
                                }
                                HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        "Falta Pagar (${parsedRemainingInst}x):",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = ExpenseRed
                                    )
                                    Text(
                                        currencyFormatter.format(computedRemainingTotal),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = ExpenseRed
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val dueDay = dueDayText.toIntOrNull()?.coerceIn(1, 31) ?: 15
                        val interest = interestText.replace(",", ".").toDoubleOrNull() ?: 0.0

                        if (loanTitle.isNotBlank() && computedInstallment > 0.0) {
                            val contract = (editingLoan ?: LoanContract()).copy(
                                title = loanTitle.trim(),
                                loanType = selectedLoanType,
                                installmentAmount = computedInstallment,
                                totalInstallments = parsedTotalInst,
                                paidInstallments = parsedPaidInst,
                                dueDay = dueDay,
                                interestRateMonthly = interest,
                                accountName = selectedLoanAccount.trim()
                            )
                            onSaveLoanContract(contract)
                            showAddLoanDialog = false
                            editingLoanDialog = null
                        }
                    }
                ) {
                    Text(if (editingLoan != null) "Salvar Alterações" else "Salvar Contrato")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showAddLoanDialog = false
                        editingLoanDialog = null
                    }
                ) {
                    Text("Cancelar")
                }
            }
        )
    }

    // --- Modal: Simulador de Desconto & Amortização de Parcelas (Estilo Nubank) ---
    if (loanToAmortizeDialog != null) {
        val loan = loanToAmortizeDialog!!
        val maxRemaining = loan.remainingInstallments.coerceAtLeast(1)
        var extraCount by remember(loan) { mutableIntStateOf(1.coerceAtMost(maxRemaining)) }
        val customRate = remember(loan) {
            if (loan.interestRateMonthly > 0) loan.interestRateMonthly else 1.8
        }
        val monthlyRate = customRate / 100.0
        val nominalTotal = extraCount * loan.installmentAmount

        // Cálculo a Valor Presente: desconto composto das últimas parcelas
        val simulatedPresentValue = remember(extraCount, monthlyRate, loan.installmentAmount, loan.remainingInstallments) {
            var sumPv = 0.0
            val startFromEnd = loan.remainingInstallments
            for (step in 0 until extraCount) {
                val monthsAhead = (startFromEnd - step).coerceAtLeast(1)
                sumPv += loan.installmentAmount / (1.0 + monthlyRate).pow(monthsAhead.toDouble())
            }
            sumPv
        }
        val simulatedSavings = (nominalTotal - simulatedPresentValue).coerceAtLeast(0.0)
        var paidValueDigits by remember(simulatedPresentValue) {
            mutableStateOf(CurrencyInputFormatter.digitsFromDouble(simulatedPresentValue))
        }

        AlertDialog(
            onDismissRequest = { loanToAmortizeDialog = null },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Savings,
                        contentDescription = null,
                        tint = IncomeGreen,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Simulador de Desconto")
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Antecipe parcelas de '${loan.title}' com desconto a valor presente. Quanto mais parcelas do final você antecipa, mais juros economiza!",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    // Seletor de quantidade de parcelas
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Parcelas: $extraCount de $maxRemaining",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            OutlinedButton(
                                onClick = {
                                    if (extraCount > 1) {
                                        extraCount--
                                    }
                                },
                                enabled = extraCount > 1
                            ) {
                                Text("-", fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = {
                                    if (extraCount < maxRemaining) {
                                        extraCount++
                                    }
                                },
                                enabled = extraCount < maxRemaining
                            ) {
                                Text("+", fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    // Card de Economia / Comparativo
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = IncomeGreen.copy(alpha = 0.12f)
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Valor sem desconto:", style = MaterialTheme.typography.bodySmall)
                                Text(
                                    currencyFormatter.format(nominalTotal),
                                    style = MaterialTheme.typography.bodySmall,
                                    textDecoration = TextDecoration.LineThrough
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Com desconto hoje:", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    currencyFormatter.format(simulatedPresentValue),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = IncomeGreen
                                )
                            }
                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Economia em juros:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = IncomeGreen)
                                Text(
                                    "Economiza ${currencyFormatter.format(simulatedSavings)} 🎉",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = IncomeGreen
                                )
                            }
                        }
                    }

                    FinancIACurrencyField(
                        valueDigits = paidValueDigits,
                        onValueDigitsChange = { paidValueDigits = it },
                        label = "Valor Efetivamente Pago com Desconto"
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val count = extraCount.coerceIn(1, maxRemaining)
                        val parsedPaid = CurrencyInputFormatter.doubleFromDigits(paidValueDigits)
                        val valuePaid = if (parsedPaid > 0.0) parsedPaid else simulatedPresentValue
                        onPayOrAmortizeLoan(loan, count, valuePaid, monthKey, true)
                        loanToAmortizeDialog = null
                    }
                ) {
                    Text("Confirmar Amortização")
                }
            },
            dismissButton = {
                TextButton(onClick = { loanToAmortizeDialog = null }) {
                    Text("Cancelar")
                }
            }
        )
    }

    // --- Modal: Nova Caixinha ---
    if (showAddGoalDialog) {
        var goalTitle by remember { mutableStateOf("") }
        var targetAmtDigits by remember { mutableStateOf("") }
        var currentAmtDigits by remember { mutableStateOf("") }
        var deadlineNote by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddGoalDialog = false },
            title = { Text("Nova Caixinha / Meta Financeira") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = goalTitle,
                        onValueChange = { goalTitle = it },
                        label = { Text("Objetivo (ex: Reserva de Emergência, Quitar Moto)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    FinancIACurrencyField(
                        valueDigits = targetAmtDigits,
                        onValueDigitsChange = { targetAmtDigits = it },
                        label = "Valor da Meta"
                    )
                    FinancIACurrencyField(
                        valueDigits = currentAmtDigits,
                        onValueDigitsChange = { currentAmtDigits = it },
                        label = "Já Guardado (opcional)"
                    )
                    OutlinedTextField(
                        value = deadlineNote,
                        onValueChange = { deadlineNote = it },
                        label = { Text("Prazo / Observação (ex: Até Dezembro)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val target = CurrencyInputFormatter.doubleFromDigits(targetAmtDigits)
                        val curr = CurrencyInputFormatter.doubleFromDigits(currentAmtDigits)
                        if (goalTitle.isNotBlank() && target > 0.0) {
                            onSaveSavingsGoal(
                                SavingsGoal(
                                    title = goalTitle.trim(),
                                    targetAmount = target,
                                    currentAmount = curr,
                                    deadlineNote = deadlineNote.trim()
                                )
                            )
                            showAddGoalDialog = false
                        }
                    }
                ) {
                    Text("Criar Caixinha")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddGoalDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }

    // --- Modal: Guardar Dinheiro na Caixinha ---
    if (goalToDepositDialog != null) {
        val goal = goalToDepositDialog!!
        var addValueDigits by remember(goal) { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { goalToDepositDialog = null },
            title = { Text("Guardar em ${goal.title}") },
            text = {
                FinancIACurrencyField(
                    valueDigits = addValueDigits,
                    onValueDigitsChange = { addValueDigits = it },
                    label = "Valor para adicionar"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val add = CurrencyInputFormatter.doubleFromDigits(addValueDigits)
                        if (add > 0.0) {
                            onSaveSavingsGoal(goal.copy(currentAmount = goal.currentAmount + add))
                            goalToDepositDialog = null
                        }
                    }
                ) {
                    Text("Adicionar Saldo")
                }
            },
            dismissButton = {
                TextButton(onClick = { goalToDepositDialog = null }) {
                    Text("Cancelar")
                }
            }
        )
    }

    // --- Modal: Novo Valor A Receber ("Quem me Deve / Emprestei") ---
    if (showAddReceivableDialog) {
        var personName by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var amountDigits by remember { mutableStateOf("") }
        var dueNote by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddReceivableDialog = false },
            title = { Text("Registrar Valor A Receber") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Emprestou dinheiro, dividiu um jantar ou passou o cartão para alguém? Anote aqui para cobrar pelo WhatsApp e dar baixa quando receber!",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = personName,
                        onValueChange = { personName = it },
                        label = { Text("Nome da Pessoa (ex: João, Maria)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = desc,
                        onValueChange = { desc = it },
                        label = { Text("Motivo (ex: Racha churrasco / Compra no cartão)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    FinancIACurrencyField(
                        valueDigits = amountDigits,
                        onValueDigitsChange = { amountDigits = it },
                        label = "Valor a Receber"
                    )
                    OutlinedTextField(
                        value = dueNote,
                        onValueChange = { dueNote = it },
                        label = { Text("Quando combinou de pagar? (ex: Dia 05)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = CurrencyInputFormatter.doubleFromDigits(amountDigits)
                        if (personName.isNotBlank() && amt > 0.0) {
                            onSaveReceivable(
                                ReceivableItem(
                                    personName = personName.trim(),
                                    description = desc.trim().ifBlank { "Empréstimo / Divisão" },
                                    amount = amt,
                                    dueDateNote = dueNote.trim()
                                )
                            )
                            showAddReceivableDialog = false
                        }
                    }
                ) {
                    Text("Salvar Cobrança")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddReceivableDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }

    val totalMonthlyDebtCommitment = remember(loans) {
        loans.filter { it.remainingInstallments > 0 }.sumOf { it.installmentAmount }
    }
    val totalContractsAmount = remember(loans) {
        loans.sumOf { it.totalContractAmount }
    }
    val totalPaidDebtBalance = remember(loans) {
        loans.sumOf { it.paidAmount }
    }
    val totalRemainingDebtBalance = remember(loans) {
        loans.sumOf { it.remainingBalance }
    }
    val totalPendingReceivables = remember(receivables) {
        receivables.filter { !it.isReceived }.sumOf { it.amount }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Seletor de Sub-Abas (Split Filter)
        item {
            val sections = listOf("Contas Fixas", "Dívidas & Parcelas", "Caixinhas", "A Receber")
            val counts = mapOf(
                "Contas Fixas" to fixedBills.size,
                "Dívidas & Parcelas" to loans.size,
                "Caixinhas" to savingsGoals.size,
                "A Receber" to receivables.count { !it.isReceived }
            )
            FinancIASegmentedFilter(
                options = sections,
                selectedOption = sections.getOrElse(activeSection) { sections[0] },
                counts = counts,
                isScrollable = true,
                onOptionSelected = { selected ->
                    activeSection = sections.indexOf(selected).coerceAtLeast(0)
                },
                modifier = Modifier.fillMaxWidth()
            )
        }

        // =========================================================================
        // SEÇÃO 0: CONTAS FIXAS MENSAIS COM VALOR VARIÁVEL (ÁGUA, LUZ, INTERNET...)
        // =========================================================================
        if (activeSection == 0) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Contas Fixas de $currentMonthLabel",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Cadastre o valor da conta assim que ela chegar (sem dar baixa). Quando pagar de verdade, toque em 'Marcar Pago'!",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(onClick = { showAddFixedBillDialog = true }) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Nova Fixa")
                        }
                    }
                }
            }

            if (fixedBills.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Default.WaterDrop,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Nenhuma conta fixa cadastrada ainda",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Toque em '+ Nova Fixa' acima para cadastrar Água, Luz, Internet ou Aluguel.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(fixedBills, key = { it.id }) { bill ->
                    val isPaid = bill.isPaidInMonth(monthKey)
                    val monthVal = bill.amountForMonth(monthKey)
                    val avgPrev = bill.averagePreviousAmount(monthKey)
                    val diffFromAvg = if (monthVal > 0 && avgPrev > 0) monthVal - avgPrev else 0.0

                    val statusBadgeText = when {
                        isPaid -> "🟢 Paga em $currentMonthLabel"
                        todayDay > bill.dueDay -> "🔴 Venceu dia ${bill.dueDay}"
                        (bill.dueDay - todayDay) in 0..3 -> "🟡 Vence dia ${bill.dueDay} (em breve)"
                        else -> "⏳ Vence dia ${bill.dueDay}"
                    }

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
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
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = bill.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = statusBadgeText,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isPaid) IncomeGreen else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = if (monthVal > 0) currencyFormatter.format(monthVal) else "Valor pendente",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isPaid) IncomeGreen else ExpenseRed
                                    )
                                    IconButton(onClick = { onDeleteFixedBill(bill.id) }) {
                                        Icon(
                                            imageVector = Icons.Default.DeleteOutline,
                                            contentDescription = "Remover molde",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }

                            val pctVsPrev = bill.percentChangeVsPreviousMonth(monthKey)
                            val prevMonthAmt = bill.previousMonthAmount(monthKey)
                            if (pctVsPrev != null && monthVal > 0.0 && abs(pctVsPrev) >= 0.5) {
                                val isHigher = pctVsPrev > 0
                                val arrow = if (isHigher) "▲ +" else "▼ "
                                val pctColor = if (isHigher) ExpenseRed else IncomeGreen
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = pctColor.copy(alpha = 0.12f)
                                ) {
                                    Text(
                                        text = "$arrow${String.format(Locale("pt", "BR"), "%.0f", pctVsPrev)}% vs. mês anterior (${currencyFormatter.format(prevMonthAmt)})",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = pctColor,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            if (abs(diffFromAvg) >= 1.0 && monthVal > 0.0) {
                                val comparisonText = if (diffFromAvg > 0) {
                                    "💡 Veio ${currencyFormatter.format(diffFromAvg)} acima da média anterior (${currencyFormatter.format(avgPrev)})"
                                } else {
                                    "🎉 Você economizou ${currencyFormatter.format(abs(diffFromAvg))} comparado à média (${currencyFormatter.format(avgPrev)})!"
                                }
                                Text(
                                    text = comparisonText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (diffFromAvg > 0) ExpenseRed else IncomeGreen
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val hasMonthValue = (bill.monthlyValues[monthKey] ?: 0.0) > 0.0 || monthVal > 0.0
                                OutlinedButton(
                                    onClick = {
                                        markPaidAfterSavingAmount = false
                                        billToEditAmountDialog = bill
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (hasMonthValue) "Editar Valor" else "Informar Valor",
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                if (isPaid) {
                                    OutlinedButton(
                                        onClick = { onUnpayFixedBillForMonth(bill, monthKey) },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1f),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Restore,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "Desmarcar Pago",
                                            style = MaterialTheme.typography.labelMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                } else {
                                    Button(
                                        onClick = {
                                            if (monthVal > 0.0) {
                                                onPayFixedBillForMonth(bill, monthKey, monthVal)
                                            } else {
                                                markPaidAfterSavingAmount = true
                                                billToEditAmountDialog = bill
                                            }
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1f),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = null,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "Marcar Pago",
                                            style = MaterialTheme.typography.labelMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // =========================================================================
        // SEÇÃO 1: EMPRÉSTIMOS, FINANCIAMENTOS E RENEGOCIAÇÃO DE CARTÃO (LONGO PRAZO)
        // =========================================================================
        if (activeSection == 1) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
                    )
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
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Empréstimos, Financiamentos & Renegociações",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Parcelas no mês: ${currencyFormatter.format(totalMonthlyDebtCommitment)}\nTotal dos contratos: ${currencyFormatter.format(totalContractsAmount)} • Já pago: ${currencyFormatter.format(totalPaidDebtBalance)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "Falta pagar no total: ${currencyFormatter.format(totalRemainingDebtBalance)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = ExpenseRed
                                )
                            }
                            Button(onClick = { showAddLoanDialog = true }) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Adicionar")
                            }
                        }

                        if (loans.isNotEmpty()) {
                            OutlinedButton(
                                onClick = onSimulatePayoffInAiChat,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = AiPurple,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Simular Plano de Quitação Rápida com Gemini IA")
                            }
                        }
                    }
                }
            }

            if (loans.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Default.AccountBalance,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Nenhum empréstimo ou financiamento cadastrado",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Toque em '+ Adicionar' para controlar financiamentos longos (carro, moto, casa), empréstimos ou renegociações de cartão.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(loans, key = { it.id }) { loan ->
                    val isPaidThisMonth = loan.isPaidInMonth(monthKey)
                    val pct = (loan.progressFraction * 100).toInt()
                    val animatedProgress by animateFloatAsState(
                        targetValue = loan.progressFraction,
                        animationSpec = tween(700),
                        label = "loanProgress"
                    )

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
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = loan.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    val bankSuffix = if (loan.accountName.isNotBlank()) " • ${loan.accountName}" else ""
                                    Text(
                                        text = "${loan.loanType} • Vence dia ${loan.dueDay}$bankSuffix",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    val payoffText = InstallmentSeriesHelper.payoffMonthLabel(
                                        remainingInstallments = loan.remainingInstallments,
                                        referenceMonth = selectedMonth,
                                        referenceYear = selectedYear
                                    )
                                    Surface(
                                        modifier = Modifier.padding(top = 4.dp),
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (loan.remainingInstallments == 0) {
                                            IncomeGreen.copy(alpha = 0.14f)
                                        } else {
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                                        }
                                    ) {
                                        Text(
                                            text = "🏁 $payoffText",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (loan.remainingInstallments == 0) IncomeGreen else MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = { editingLoanDialog = loan }) {
                                        Icon(
                                            imageVector = Icons.Default.Edit,
                                            contentDescription = "Editar contrato",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    IconButton(onClick = { onDeleteLoanContract(loan.id) }) {
                                        Icon(
                                            imageVector = Icons.Default.DeleteOutline,
                                            contentDescription = "Excluir contrato"
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Parcela: ${currencyFormatter.format(loan.installmentAmount)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = ExpenseRed
                                )
                                Text(
                                    text = "Pagas: ${loan.paidInstallments}/${loan.totalInstallments} ($pct%)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            LinearProgressIndicator(
                                progress = { animatedProgress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = MaterialTheme.colorScheme.primary
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                ) {
                                    Column(modifier = Modifier.padding(8.dp)) {
                                        Text(
                                            text = "Total (${loan.totalInstallments}x)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = currencyFormatter.format(loan.totalContractAmount),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Surface(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp),
                                    color = IncomeGreen.copy(alpha = 0.12f)
                                ) {
                                    Column(modifier = Modifier.padding(8.dp)) {
                                        Text(
                                            text = "Já Pago",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = IncomeGreen,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = currencyFormatter.format(loan.paidAmount),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = IncomeGreen,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Surface(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp),
                                    color = ExpenseRed.copy(alpha = 0.12f)
                                ) {
                                    Column(modifier = Modifier.padding(8.dp)) {
                                        Text(
                                            text = "Falta (${loan.remainingInstallments}x)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ExpenseRed,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = currencyFormatter.format(loan.remainingBalance),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = ExpenseRed,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            if (loan.remainingInstallments > 0) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            onPayOrAmortizeLoan(
                                                loan,
                                                1,
                                                loan.installmentAmount,
                                                monthKey,
                                                false
                                            )
                                        },
                                        enabled = !isPaidThisMonth,
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            if (isPaidThisMonth) "Paga no Mês ✅"
                                            else "Pagar Parcela ${loan.paidInstallments + 1}",
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    OutlinedButton(
                                        onClick = { loanToAmortizeDialog = loan },
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Icon(Icons.Default.Savings, contentDescription = null, modifier = Modifier.size(16.dp), tint = IncomeGreen)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Simular Desconto", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            } else {
                                Text(
                                    text = "🎉 Contrato 100% Quitado! Parabéns!",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = IncomeGreen
                                )
                            }
                        }
                    }
                }
            }
        }

        // =========================================================================
        // SEÇÃO 2: CAIXINHAS / METAS DE ECONOMIA
        // =========================================================================
        if (activeSection == 2) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Caixinhas & Metas de Economia",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Acompanhe sua Reserva de Emergência, fundo para amortizar dívidas ou objetivos pessoais.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(onClick = { showAddGoalDialog = true }) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Nova Meta")
                        }
                    }
                }
            }

            if (savingsGoals.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Default.Savings,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Nenhuma caixinha criada ainda",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Crie metas como 'Reserva de Emergência' ou 'Quitar Cartão' para visualizar seu progresso.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(savingsGoals, key = { it.id }) { goal ->
                    val pct = (goal.progressFraction * 100).toInt()
                    val animatedGoal by animateFloatAsState(
                        targetValue = goal.progressFraction,
                        animationSpec = tween(700),
                        label = "goalProgress"
                    )
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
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
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = goal.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (goal.deadlineNote.isNotBlank()) {
                                        Text(
                                            text = goal.deadlineNote,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                IconButton(onClick = { onDeleteSavingsGoal(goal.id) }) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = "Excluir meta")
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Guardado: ${currencyFormatter.format(goal.currentAmount)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = IncomeGreen
                                )
                                Text(
                                    text = "Meta: ${currencyFormatter.format(goal.targetAmount)} ($pct%)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            LinearProgressIndicator(
                                progress = { animatedGoal },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = IncomeGreen
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                Button(
                                    onClick = { goalToDepositDialog = goal },
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Guardar Valor")
                                }
                            }
                        }
                    }
                }
            }
        }

        // =========================================================================
        // SEÇÃO 3: QUEM ME DEVE / VALORES A RECEBER (+ COBRANÇA WHATSAPP)
        // =========================================================================
        if (activeSection == 3) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Quem te Deve (Valores A Receber)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Total pendente a receber: ${currencyFormatter.format(totalPendingReceivables)}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = IncomeGreen
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(onClick = { showAddReceivableDialog = true }) {
                            Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Novo")
                        }
                    }
                }
            }

            if (receivables.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Default.PersonAdd,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Ninguém te devendo no momento",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Emprestou o cartão ou dividiu uma conta com amigo/familiar? Toque em '+ Novo' para anotar e enviar lembrete pelo WhatsApp.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(receivables, key = { it.id }) { item ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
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
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${item.personName} • ${item.description}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (item.isReceived) "🟢 Já recebido!"
                                        else if (item.dueDateNote.isNotBlank()) "⏳ Combinado: ${item.dueDateNote}"
                                        else "⏳ Aguardando pagamento",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (item.isReceived) IncomeGreen else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = currencyFormatter.format(item.amount),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = IncomeGreen
                                )
                                IconButton(onClick = { onDeleteReceivable(item.id) }) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = "Remover")
                                }
                            }

                            if (!item.isReceived) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            val msg = "Oi ${item.personName}, tudo bem? Passando para lembrar daquele valor de ${currencyFormatter.format(item.amount)} referente a '${item.description}' 😊"
                                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_TEXT, msg)
                                            }
                                            context.startActivity(
                                                Intent.createChooser(sendIntent, "Enviar lembrete via WhatsApp").apply {
                                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                }
                                            )
                                        },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Cobrar WhatsApp")
                                    }

                                    Button(
                                        onClick = { onMarkReceivableAsPaid(item) },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Recebi!")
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
