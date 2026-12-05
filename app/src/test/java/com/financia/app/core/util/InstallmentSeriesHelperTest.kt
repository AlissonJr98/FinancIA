package com.financia.app.core.util

import com.financia.app.data.model.ExpenseNature
import com.financia.app.data.model.FinancialTransaction
import com.financia.app.data.model.FixedBillTemplate
import com.financia.app.data.model.LoanContract
import com.financia.app.data.model.LoanType
import com.financia.app.data.model.TransactionCategory
import com.financia.app.data.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class InstallmentSeriesHelperTest {

    @Test
    fun `buildLoanScheduleTransactions generates remaining monthly installments across future months`() {
        val loan = LoanContract(
            id = "loan_itau_1",
            title = "Renegociação Itaú",
            loanType = LoanType.RENEGOCIACAO_CARTAO.label,
            installmentAmount = 119.16,
            totalInstallments = 5,
            paidInstallments = 2,
            dueDay = 31
        )

        // Começando em Janeiro/2027 (mês 0 = Jan, 1 = Fev, 2 = Mar)
        val schedule = InstallmentSeriesHelper.buildLoanScheduleTransactions(
            loan = loan,
            startMonth = Calendar.JANUARY,
            startYear = 2027,
            authorName = "Alisson",
            authorUid = "uid_1"
        )

        assertEquals(3, schedule.size)
        assertEquals(listOf(3, 4, 5), schedule.map { it.installmentIndex })
        assertEquals(
            listOf("Renegociação Itaú (3/5)", "Renegociação Itaú (4/5)", "Renegociação Itaú (5/5)"),
            schedule.map { it.title }
        )
        assertEquals(
            listOf("loan_loan_itau_1_p3", "loan_loan_itau_1_p4", "loan_loan_itau_1_p5"),
            schedule.map { it.id }
        )
        assertTrue(schedule.all { it.amount == 119.16 })
        assertTrue(schedule.all { it.category == TransactionCategory.RENEGOCIACAO.label })
        assertTrue(schedule.all { it.expenseNature == ExpenseNature.DEBT.name })
        assertTrue(schedule.all { it.loanId == "loan_itau_1" })

        // Janeiro = dia 31, Fevereiro/2027 (não bissexto) = dia 28, Março = dia 31
        assertEquals(31, InstallmentSeriesHelper.dayOfMonth(schedule[0].dateTimestamp))
        assertEquals(28, InstallmentSeriesHelper.dayOfMonth(schedule[1].dateTimestamp))
        assertEquals(31, InstallmentSeriesHelper.dayOfMonth(schedule[2].dateTimestamp))
        assertEquals(2027 * 12 + Calendar.JANUARY, InstallmentSeriesHelper.monthOrder(schedule[0].dateTimestamp))
        assertEquals(2027 * 12 + Calendar.FEBRUARY, InstallmentSeriesHelper.monthOrder(schedule[1].dateTimestamp))
        assertEquals(2027 * 12 + Calendar.MARCH, InstallmentSeriesHelper.monthOrder(schedule[2].dateTimestamp))
    }

    @Test
    fun `findThisAndFollowing deletes current and future installments while preserving past months`() {
        val baseCreated = 1_700_000_000_000L
        val tx1 = FinancialTransaction(
            id = "legacy_rand_1",
            title = "Pneu (1/3)",
            amount = 66.80,
            dateTimestamp = InstallmentSeriesHelper.buildTimestampForMonth(2026, Calendar.DECEMBER, 24),
            installmentCount = 3,
            installmentIndex = 1,
            createdAt = baseCreated
        )
        val tx2 = tx1.copy(
            id = "legacy_rand_2",
            title = "Pneu (2/3)",
            dateTimestamp = InstallmentSeriesHelper.buildTimestampForMonth(2027, Calendar.JANUARY, 24),
            installmentIndex = 2,
            createdAt = baseCreated + 15L
        )
        val tx3 = tx1.copy(
            id = "legacy_rand_3",
            title = "Pneu (3/3)",
            dateTimestamp = InstallmentSeriesHelper.buildTimestampForMonth(2027, Calendar.FEBRUARY, 24),
            installmentIndex = 3,
            createdAt = baseCreated + 30L
        )
        val unrelated = FinancialTransaction(
            id = "other_1",
            title = "Mercado",
            amount = 120.0,
            dateTimestamp = InstallmentSeriesHelper.buildTimestampForMonth(2027, Calendar.JANUARY, 10),
            installmentCount = 1,
            installmentIndex = 1
        )
        val all = listOf(tx1, tx2, tx3, unrelated)

        // Apagar a parcela 2/3 deve apagar 2/3 e 3/3 (preservando 1/3)
        val toDelete = InstallmentSeriesHelper.findThisAndFollowing(tx2, all)
        assertEquals(listOf("legacy_rand_2", "legacy_rand_3"), toDelete.map { it.id })

        // Apagar a parcela 1/3 deve apagar todas as 3
        val toDeleteAll = InstallmentSeriesHelper.findThisAndFollowing(tx1, all)
        assertEquals(listOf("legacy_rand_1", "legacy_rand_2", "legacy_rand_3"), toDeleteAll.map { it.id })
    }

    @Test
    fun `buildUpdatedSeriesTransactions propagates edits to all installments preserving indices and months`() {
        val groupId = "abc12345"
        val tx1 = FinancialTransaction(
            id = InstallmentSeriesHelper.installmentGroupTxId(groupId, 1),
            title = "Renegociação Itaú (1/3)",
            amount = 3.31,
            category = TransactionCategory.EMPRESTIMOS.label,
            accountName = "Itaú",
            paymentMethod = "Boleto",
            dateTimestamp = InstallmentSeriesHelper.buildTimestampForMonth(2027, Calendar.JANUARY, 8),
            installmentCount = 3,
            installmentIndex = 1
        )
        val tx2 = tx1.copy(
            id = InstallmentSeriesHelper.installmentGroupTxId(groupId, 2),
            title = "Renegociação Itaú (2/3)",
            dateTimestamp = InstallmentSeriesHelper.buildTimestampForMonth(2027, Calendar.FEBRUARY, 8),
            installmentIndex = 2
        )
        val tx3 = tx1.copy(
            id = InstallmentSeriesHelper.installmentGroupTxId(groupId, 3),
            title = "Renegociação Itaú (3/3)",
            dateTimestamp = InstallmentSeriesHelper.buildTimestampForMonth(2027, Calendar.MARCH, 8),
            installmentIndex = 3
        )
        val all = listOf(tx1, tx2, tx3)

        // Usuário edita a parcela 2/3 corrigindo o valor de 3,31 para 119,16, mudando nome e dia para 15
        val editedTx2 = tx2.copy(
            title = "Renegociação Cartão Itaú (2/3)",
            amount = 119.16,
            category = TransactionCategory.RENEGOCIACAO.label,
            accountName = "Nubank",
            paymentMethod = "Pix",
            dateTimestamp = InstallmentSeriesHelper.buildTimestampForMonth(2027, Calendar.FEBRUARY, 15),
            notes = "Valor corrigido"
        )

        val series = InstallmentSeriesHelper.findSeriesTransactions(tx2, all)
        val updated = InstallmentSeriesHelper.buildUpdatedSeriesTransactions(tx2, editedTx2, series)

        assertEquals(3, updated.size)
        assertEquals(
            listOf(
                "Renegociação Cartão Itaú (1/3)",
                "Renegociação Cartão Itaú (2/3)",
                "Renegociação Cartão Itaú (3/3)"
            ),
            updated.map { it.title }
        )
        assertTrue(updated.all { it.amount == 119.16 })
        assertTrue(updated.all { it.category == TransactionCategory.RENEGOCIACAO.label })
        assertTrue(updated.all { it.accountName == "Nubank" })
        assertTrue(updated.all { it.paymentMethod == "Pix" })
        assertTrue(updated.all { it.notes == "Valor corrigido" })

        // Cada parcela preserva seu próprio mês, mas atualizou o dia de 8 para 15
        assertEquals(2027 * 12 + Calendar.JANUARY, InstallmentSeriesHelper.monthOrder(updated[0].dateTimestamp))
        assertEquals(2027 * 12 + Calendar.FEBRUARY, InstallmentSeriesHelper.monthOrder(updated[1].dateTimestamp))
        assertEquals(2027 * 12 + Calendar.MARCH, InstallmentSeriesHelper.monthOrder(updated[2].dateTimestamp))
        assertTrue(updated.all { InstallmentSeriesHelper.dayOfMonth(it.dateTimestamp) == 15 })
    }

    @Test
    fun `single non-installment transaction edits and deletes only itself`() {
        val single = FinancialTransaction(
            id = "tx_single",
            title = "Padaria",
            amount = 25.0,
            type = TransactionType.EXPENSE.name,
            installmentCount = 1,
            installmentIndex = 1
        )
        val series = InstallmentSeriesHelper.findSeriesTransactions(single, listOf(single))
        assertEquals(1, series.size)
        assertEquals(listOf("tx_single"), InstallmentSeriesHelper.findThisAndFollowing(single, listOf(single)).map { it.id })
    }

    @Test
    fun `payoffMonthLabel computes exact end month and year for active and paid loans`() {
        assertEquals("Quitado ✅", InstallmentSeriesHelper.payoffMonthLabel(0, Calendar.DECEMBER, 2026))
        // 1 parcela restante em Dez/2026 -> acaba em Dez/2026
        assertEquals("Acaba em Dez/2026", InstallmentSeriesHelper.payoffMonthLabel(1, Calendar.DECEMBER, 2026))
        // 12 parcelas restantes a partir de Jan/2027 -> acaba em Dez/2027
        assertEquals("Acaba em Dez/2027", InstallmentSeriesHelper.payoffMonthLabel(12, Calendar.JANUARY, 2027))
        // 24 parcelas restantes a partir de Jan/2027 -> acaba em Dez/2028
        assertEquals("Acaba em Dez/2028", InstallmentSeriesHelper.payoffMonthLabel(24, Calendar.JANUARY, 2027))
    }

    @Test
    fun `defaultIsPaidForDate marks future installments pending and today expenses paid`() {
        val now = InstallmentSeriesHelper.buildTimestampForMonth(2026, Calendar.DECEMBER, 5, hourOfDay = 13)
        val futureInstallment = InstallmentSeriesHelper.buildTimestampForMonth(2027, Calendar.JANUARY, 5)
        val todayExpense = InstallmentSeriesHelper.buildTimestampForMonth(2026, Calendar.DECEMBER, 5, hourOfDay = 15)

        assertFalse(InstallmentSeriesHelper.defaultIsPaidForDate(futureInstallment, isLoanOrInstallment = true, nowMillis = now))
        assertTrue(InstallmentSeriesHelper.defaultIsPaidForDate(todayExpense, isLoanOrInstallment = true, nowMillis = now))
        assertTrue(InstallmentSeriesHelper.defaultIsPaidForDate(futureInstallment, isLoanOrInstallment = false, nowMillis = now))
    }

    @Test
    fun `shouldSuggestNextInvoiceMonth triggers on or after card closing day`() {
        val beforeClosing = InstallmentSeriesHelper.buildTimestampForMonth(2026, Calendar.DECEMBER, 20)
        val onClosing = InstallmentSeriesHelper.buildTimestampForMonth(2026, Calendar.DECEMBER, 25)
        val afterClosing = InstallmentSeriesHelper.buildTimestampForMonth(2026, Calendar.DECEMBER, 28)

        assertFalse(InstallmentSeriesHelper.shouldSuggestNextInvoiceMonth(beforeClosing, cardClosingDay = 25))
        assertTrue(InstallmentSeriesHelper.shouldSuggestNextInvoiceMonth(onClosing, cardClosingDay = 25))
        assertTrue(InstallmentSeriesHelper.shouldSuggestNextInvoiceMonth(afterClosing, cardClosingDay = 25))

        val nextTs = InstallmentSeriesHelper.nextInvoiceMonthTimestamp(afterClosing)
        assertEquals(2027 * 12 + Calendar.JANUARY, InstallmentSeriesHelper.monthOrder(nextTs))
        assertEquals(1, InstallmentSeriesHelper.dayOfMonth(nextTs))
    }

    @Test
    fun `fixed bill percentChangeVsPreviousMonth calculates percentage across year boundary`() {
        val bill = FixedBillTemplate(
            id = "agua",
            name = "Água",
            monthlyValues = mapOf(
                "2026-12" to 100.0,
                "2027-01" to 120.0,
                "2027-02" to 90.0
            )
        )

        assertEquals("2026-12", bill.previousMonthKey("2027-01"))
        assertEquals(20.0, bill.percentChangeVsPreviousMonth("2027-01") ?: 0.0, 0.01)
        assertEquals(-25.0, bill.percentChangeVsPreviousMonth("2027-02") ?: 0.0, 0.01)
        assertNull(bill.percentChangeVsPreviousMonth("2026-12"))
    }

    @Test
    fun `buildMonthlyWhatsAppSummary formats both paid and pending balances`() {
        val summary = InstallmentSeriesHelper.buildMonthlyWhatsAppSummary(
            monthLabel = "Dezembro 2026",
            isCoupleMode = true,
            totalIncome = 5000.0,
            paidExpense = 1200.0,
            pendingExpense = 800.0,
            categoryBreakdown = listOf("Moradia" to 1200.0, "Compras" to 800.0)
        )
        assertTrue(summary.contains("Conta Conjunta"))
        assertTrue(summary.contains("Já pago"))
        assertTrue(summary.contains("A pagar"))
        assertTrue(summary.contains("Saldo Atual"))
        assertTrue(summary.contains("Saldo Previsto"))
        assertTrue(summary.contains("Moradia"))
    }
}
