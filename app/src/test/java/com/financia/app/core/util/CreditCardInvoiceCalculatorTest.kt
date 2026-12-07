package com.financia.app.core.util

import com.financia.app.data.model.CreditCardItem
import com.financia.app.data.model.ExpenseNature
import com.financia.app.data.model.FinancialTransaction
import com.financia.app.data.model.TransactionCategory
import com.financia.app.data.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CreditCardInvoiceCalculatorTest {

    private val nubankCard = CreditCardItem(
        id = "card_nu",
        name = "Nubank Roxo",
        limitTotal = 3000.0,
        currentInvoice = 0.0
    )

    private val interCard = CreditCardItem(
        id = "card_inter",
        name = "Inter Black",
        limitTotal = 5000.0,
        currentInvoice = 0.0
    )

    @Test
    fun testInvoiceSumsOnlyCreditCardExpenses() {
        val transactions = listOf(
            // VÁLIDA: compra no Cartão de Crédito Nubank
            FinancialTransaction(
                id = "tx1",
                title = "Fone de ouvido",
                amount = 150.0,
                type = TransactionType.EXPENSE.name,
                category = TransactionCategory.COMPRAS.label,
                paymentMethod = "Cartão de Crédito",
                accountName = "Nubank Roxo",
                expenseNature = ExpenseNature.VARIABLE.name
            ),
            // VÁLIDA: compra no Cartão de Crédito usando nome do banco "Nubank" (match por marca)
            FinancialTransaction(
                id = "tx2",
                title = "Almoço",
                amount = 50.0,
                type = TransactionType.EXPENSE.name,
                category = TransactionCategory.ALIMENTACAO.label,
                paymentMethod = "Cartão de Crédito",
                accountName = "Nubank",
                expenseNature = ExpenseNature.VARIABLE.name
            ),
            // IGNORAR: Pix
            FinancialTransaction(
                id = "tx3",
                title = "Mercado",
                amount = 300.0,
                type = TransactionType.EXPENSE.name,
                category = TransactionCategory.ALIMENTACAO.label,
                paymentMethod = "Pix",
                accountName = "Nubank",
                expenseNature = ExpenseNature.VARIABLE.name
            ),
            // IGNORAR: Cartão de Débito
            FinancialTransaction(
                id = "tx4",
                title = "Padaria",
                amount = 25.0,
                type = TransactionType.EXPENSE.name,
                category = TransactionCategory.ALIMENTACAO.label,
                paymentMethod = "Cartão de Débito",
                accountName = "Nubank",
                expenseNature = ExpenseNature.VARIABLE.name
            ),
            // IGNORAR: Receita
            FinancialTransaction(
                id = "tx5",
                title = "Salário",
                amount = 4000.0,
                type = TransactionType.INCOME.name,
                category = TransactionCategory.SALARIO.label,
                paymentMethod = "Cartão de Crédito",
                accountName = "Nubank Roxo"
            )
        )

        val enriched = CreditCardInvoiceCalculator.enrichCardsWithMonthlyInvoices(
            cards = listOf(nubankCard),
            monthTransactions = transactions
        )

        assertEquals(1, enriched.size)
        assertEquals(200.0, enriched[0].currentInvoice, 0.001)
        assertEquals(2800.0, enriched[0].limitAvailable, 0.001)
    }

    @Test
    fun testNeverMixesLoansFinancingsOrFixedBillsIntoCreditCardInvoice() {
        val loanExpenseEvenWithCreditMethod = FinancialTransaction(
            id = "loan1",
            title = "Empréstimo Pessoal",
            amount = 800.0,
            type = TransactionType.EXPENSE.name,
            category = TransactionCategory.EMPRESTIMOS.label,
            paymentMethod = "Cartão de Crédito",
            accountName = "Nubank Roxo",
            expenseNature = ExpenseNature.DEBT.name,
            loanId = "loan_abc"
        )
        val renegotiationExpense = FinancialTransaction(
            id = "reneg1",
            title = "Renegociação Acordo",
            amount = 400.0,
            type = TransactionType.EXPENSE.name,
            category = TransactionCategory.RENEGOCIACAO.label,
            paymentMethod = "Cartão de Crédito",
            accountName = "Nubank Roxo",
            expenseNature = ExpenseNature.DEBT.name
        )
        val fixedBillFromTemplate = FinancialTransaction(
            id = "fix1",
            title = "Conta de Água",
            amount = 120.0,
            type = TransactionType.EXPENSE.name,
            category = TransactionCategory.MORADIA.label,
            paymentMethod = "Cartão de Crédito",
            accountName = "Nubank Roxo",
            expenseNature = ExpenseNature.FIXED.name,
            fixedBillId = "bill_agua"
        )
        val normalCardPurchase = FinancialTransaction(
            id = "buy1",
            title = "Camisa",
            amount = 99.90,
            type = TransactionType.EXPENSE.name,
            category = TransactionCategory.COMPRAS.label,
            paymentMethod = "Cartão de Crédito",
            accountName = "Nubank Roxo",
            expenseNature = ExpenseNature.VARIABLE.name
        )

        assertFalse(CreditCardInvoiceCalculator.isEligibleCreditCardPurchase(loanExpenseEvenWithCreditMethod))
        assertFalse(CreditCardInvoiceCalculator.isEligibleCreditCardPurchase(renegotiationExpense))
        assertFalse(CreditCardInvoiceCalculator.isEligibleCreditCardPurchase(fixedBillFromTemplate))
        assertTrue(CreditCardInvoiceCalculator.isEligibleCreditCardPurchase(normalCardPurchase))

        val enriched = CreditCardInvoiceCalculator.enrichCardsWithMonthlyInvoices(
            cards = listOf(nubankCard),
            monthTransactions = listOf(
                loanExpenseEvenWithCreditMethod,
                renegotiationExpense,
                fixedBillFromTemplate,
                normalCardPurchase
            )
        )

        assertEquals(99.90, enriched[0].currentInvoice, 0.001)
    }

    @Test
    fun testSeparatesExpensesCorrectlyAcrossMultipleCards() {
        val transactions = listOf(
            FinancialTransaction(
                id = "t1",
                title = "Uber",
                amount = 40.0,
                type = TransactionType.EXPENSE.name,
                paymentMethod = "Cartão de Crédito",
                accountName = "Nubank Roxo"
            ),
            FinancialTransaction(
                id = "t2",
                title = "Passagem Aérea",
                amount = 650.0,
                type = TransactionType.EXPENSE.name,
                paymentMethod = "Cartão de Crédito",
                accountName = "Banco Inter"
            )
        )

        val enriched = CreditCardInvoiceCalculator.enrichCardsWithMonthlyInvoices(
            cards = listOf(nubankCard, interCard),
            monthTransactions = transactions
        )

        val nu = enriched.first { it.id == "card_nu" }
        val inter = enriched.first { it.id == "card_inter" }
        assertEquals(40.0, nu.currentInvoice, 0.001)
        assertEquals(650.0, inter.currentInvoice, 0.001)
    }

    @Test
    fun testInvoicePaymentReducesCardInvoiceProperly() {
        val transactions = listOf(
            FinancialTransaction(
                id = "t1",
                title = "Supermercado",
                amount = 500.0,
                type = TransactionType.EXPENSE.name,
                paymentMethod = "Cartão de Crédito",
                accountName = "Nubank Roxo"
            ),
            FinancialTransaction(
                id = "pay1",
                title = "Pagamento de Fatura - Nubank Roxo (•••• 1234)",
                amount = 300.0,
                type = TransactionType.EXPENSE.name,
                category = TransactionCategory.RENEGOCIACAO.label,
                paymentMethod = "Boleto / Pix",
                accountName = "Nubank Roxo"
            )
        )

        val enriched = CreditCardInvoiceCalculator.enrichCardsWithMonthlyInvoices(
            cards = listOf(nubankCard),
            monthTransactions = transactions
        )

        assertEquals(200.0, enriched[0].currentInvoice, 0.001)
    }

    @Test
    fun testClosingDayShiftsLatePurchaseToNextMonthInvoiceAndProjectsFuture() {
        val cardClosing25 = CreditCardItem(
            id = "card_c25",
            name = "Nubank Roxo",
            limitTotal = 3000.0,
            closingDay = 25,
            dueDay = 5,
            currentInvoice = 0.0
        )

        val calBefore = java.util.Calendar.getInstance().apply {
            set(2026, java.util.Calendar.NOVEMBER, 20, 12, 0, 0)
        }
        val calAfter = java.util.Calendar.getInstance().apply {
            set(2026, java.util.Calendar.NOVEMBER, 27, 12, 0, 0)
        }
        val calJan = java.util.Calendar.getInstance().apply {
            set(2027, java.util.Calendar.JANUARY, 10, 12, 0, 0)
        }

        val allTx = listOf(
            FinancialTransaction(
                id = "p_nov",
                title = "Compra dia 20/11",
                amount = 100.0,
                type = TransactionType.EXPENSE.name,
                paymentMethod = "Cartão de Crédito",
                accountName = "Nubank Roxo",
                dateTimestamp = calBefore.timeInMillis
            ),
            FinancialTransaction(
                id = "p_after_close",
                title = "Compra dia 27/11 (após fechamento 25)",
                amount = 250.0,
                type = TransactionType.EXPENSE.name,
                paymentMethod = "Cartão de Crédito",
                accountName = "Nubank Roxo",
                dateTimestamp = calAfter.timeInMillis
            ),
            FinancialTransaction(
                id = "p_jan",
                title = "Parcela Jan",
                amount = 80.0,
                type = TransactionType.EXPENSE.name,
                paymentMethod = "Cartão de Crédito",
                accountName = "Nubank Roxo",
                dateTimestamp = calJan.timeInMillis
            )
        )

        val novSummaries = CreditCardInvoiceCalculator.buildCardSummariesForCycle(
            cards = listOf(cardClosing25),
            allTransactions = allTx,
            selectedMonth = java.util.Calendar.NOVEMBER,
            selectedYear = 2026
        )
        val novSummary = novSummaries["card_c25"]!!
        assertEquals(100.0, novSummary.card.currentInvoice, 0.001)
        assertEquals(1, novSummary.invoiceItems.size)
        assertEquals(26, novSummary.bestPurchaseDay)
        // Próximo mês (Dez) deve conter a compra de 27/11 (250.0) e Jan (80.0)
        assertEquals(250.0, novSummary.next3MonthsProjection[0].second, 0.001)
        assertEquals(80.0, novSummary.next3MonthsProjection[1].second, 0.001)
    }

    @Test
    fun testSeparatesFixedSubscriptionsAndVariablePurchasesAndRespectsRecurrenceEnd() {
        val card = CreditCardItem(
            id = "card_sub",
            name = "Nubank Roxo",
            limitTotal = 3000.0,
            closingDay = 25,
            dueDay = 5,
            currentInvoice = 0.0
        )

        val decStart = InstallmentSeriesHelper.buildTimestampForMonth(2026, java.util.Calendar.DECEMBER, 5)
        val endOfJan = TransactionInsightsHelper.endOfPreviousMonthTimestamp(
            selectedMonth = java.util.Calendar.FEBRUARY,
            selectedYear = 2027
        )
        val janPurchaseDate = InstallmentSeriesHelper.buildTimestampForMonth(2027, java.util.Calendar.JANUARY, 10)

        val netflixCancelledInFeb = FinancialTransaction(
            id = "sub_netflix",
            title = "Netflix",
            amount = 45.0,
            type = TransactionType.EXPENSE.name,
            category = TransactionCategory.ASSINATURAS.label,
            paymentMethod = "Cartão de Crédito",
            accountName = "Nubank Roxo",
            dateTimestamp = decStart,
            isRecurring = true,
            recurrenceEndTimestamp = endOfJan,
            expenseNature = ExpenseNature.FIXED.name
        )
        val gymActive = FinancialTransaction(
            id = "sub_gym",
            title = "Academia",
            amount = 100.0,
            type = TransactionType.EXPENSE.name,
            category = TransactionCategory.SAUDE.label,
            paymentMethod = "Cartão de Crédito",
            accountName = "Nubank Roxo",
            dateTimestamp = decStart,
            isRecurring = true,
            expenseNature = ExpenseNature.FIXED.name
        )
        val sneakerPurchase = FinancialTransaction(
            id = "buy_sneaker",
            title = "Tênis (1/2)",
            amount = 150.0,
            type = TransactionType.EXPENSE.name,
            category = TransactionCategory.COMPRAS.label,
            paymentMethod = "Cartão de Crédito",
            accountName = "Nubank Roxo",
            dateTimestamp = janPurchaseDate,
            installmentCount = 2,
            installmentIndex = 1,
            expenseNature = ExpenseNature.VARIABLE.name
        )
        val janPayment = FinancialTransaction(
            id = "pay_jan",
            title = "Pagamento de Fatura - Nubank Roxo (•••• 1234)",
            amount = 295.0,
            type = TransactionType.EXPENSE.name,
            category = TransactionCategory.RENEGOCIACAO.label,
            paymentMethod = "Boleto / Pix",
            accountName = "Nubank Roxo",
            dateTimestamp = janPurchaseDate
        )

        val allTx = listOf(netflixCancelledInFeb, gymActive, sneakerPurchase, janPayment)

        // Em Jan/2027: Netflix (45) + Academia (100) + Tênis (150) = 295 bruto, 295 pago -> Paga ✅
        val janSummary = CreditCardInvoiceCalculator.buildCardSummariesForCycle(
            cards = listOf(card),
            allTransactions = allTx,
            selectedMonth = java.util.Calendar.JANUARY,
            selectedYear = 2027
        )["card_sub"]!!

        assertEquals(2, janSummary.fixedItems.size)
        assertEquals(1, janSummary.variableItems.size)
        assertEquals(145.0, janSummary.fixedTotal, 0.001)
        assertEquals(150.0, janSummary.variableTotal, 0.001)
        assertEquals(295.0, janSummary.grossInvoiceTotal, 0.001)
        assertEquals(295.0, janSummary.paidAmount, 0.001)
        assertEquals(0.0, janSummary.remainingToPay, 0.001)
        assertTrue(janSummary.isFullyPaid)

        // Em Fev/2027: Netflix foi encerrada em Jan -> só Academia (100) aparece!
        val febSummary = CreditCardInvoiceCalculator.buildCardSummariesForCycle(
            cards = listOf(card),
            allTransactions = allTx,
            selectedMonth = java.util.Calendar.FEBRUARY,
            selectedYear = 2027
        )["card_sub"]!!

        assertEquals(1, febSummary.fixedItems.size)
        assertEquals("Academia", febSummary.fixedItems.first().title)
        assertEquals(100.0, febSummary.grossInvoiceTotal, 0.001)
        assertFalse(febSummary.isFullyPaid)

        // Balanço anual 2027 NÃO deve somar `janPayment` (295) como despesa extra duplicada!
        val annual2027 = AnnualSummaryCalculator.calculate(allTx, 2027)
        assertEquals(150.0, annual2027.totalExpense, 0.001)
    }
}
