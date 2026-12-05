package com.financia.app.core.util

import com.financia.app.data.model.ExpenseNature
import com.financia.app.data.model.FinancialTransaction
import com.financia.app.data.model.LoanContract
import com.financia.app.data.model.LoanType
import com.financia.app.data.model.TransactionCategory
import com.financia.app.data.model.TransactionType
import org.junit.Assert.assertEquals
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
}
