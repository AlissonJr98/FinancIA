package com.financia.app.core.util

import com.financia.app.data.model.FinancialTransaction
import com.financia.app.data.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class TransactionInsightsHelperTest {

    private fun dateMs(year: Int, monthZeroBased: Int, day: Int = 10): Long {
        return Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    @Test
    fun testRecurringTransactionStoppedPreservesPastMonthsAndHidesFutureMonths() {
        // Assinatura iniciada em Janeiro/2026 e encerrada a partir de Abril/2026
        val endTs = TransactionInsightsHelper.endOfPreviousMonthTimestamp(
            selectedMonth = Calendar.APRIL,
            selectedYear = 2026
        )
        val netflix = FinancialTransaction(
            id = "sub1",
            title = "Netflix",
            amount = 55.90,
            type = TransactionType.EXPENSE.name,
            dateTimestamp = dateMs(2026, Calendar.JANUARY, 5),
            isRecurring = true,
            recurrenceEndTimestamp = endTs
        )

        // Deve aparecer em Jan, Fev e Mar (histórico preservado!)
        assertTrue(TransactionInsightsHelper.isTransactionVisibleInMonth(netflix, Calendar.JANUARY, 2026))
        assertTrue(TransactionInsightsHelper.isTransactionVisibleInMonth(netflix, Calendar.FEBRUARY, 2026))
        assertTrue(TransactionInsightsHelper.isTransactionVisibleInMonth(netflix, Calendar.MARCH, 2026))

        // Não deve aparecer em Abril nem meses futuros
        assertFalse(TransactionInsightsHelper.isTransactionVisibleInMonth(netflix, Calendar.APRIL, 2026))
        assertFalse(TransactionInsightsHelper.isTransactionVisibleInMonth(netflix, Calendar.MAY, 2026))
        // Nem antes do início
        assertFalse(TransactionInsightsHelper.isTransactionVisibleInMonth(netflix, Calendar.DECEMBER, 2025))
    }

    @Test
    fun testActiveRecurringTransactionAppearsInCurrentAndFutureMonths() {
        val spotify = FinancialTransaction(
            id = "sub2",
            title = "Spotify",
            amount = 21.90,
            type = TransactionType.EXPENSE.name,
            dateTimestamp = dateMs(2026, Calendar.FEBRUARY, 15),
            isRecurring = true,
            recurrenceEndTimestamp = 0L
        )

        assertFalse(TransactionInsightsHelper.isTransactionVisibleInMonth(spotify, Calendar.JANUARY, 2026))
        assertTrue(TransactionInsightsHelper.isTransactionVisibleInMonth(spotify, Calendar.FEBRUARY, 2026))
        assertTrue(TransactionInsightsHelper.isTransactionVisibleInMonth(spotify, Calendar.AUGUST, 2026))
    }

    @Test
    fun testFrequentTemplatesRanksMostRepeatedAndExcludesIncomesAndInvoicePayments() {
        val txs = listOf(
            FinancialTransaction(id = "1", title = "Almoço", amount = 32.0, dateTimestamp = dateMs(2026, Calendar.MARCH, 1)),
            FinancialTransaction(id = "2", title = "Almoco", amount = 38.0, dateTimestamp = dateMs(2026, Calendar.MARCH, 5)),
            FinancialTransaction(id = "3", title = "Almoço", amount = 40.0, dateTimestamp = dateMs(2026, Calendar.MARCH, 12)),
            FinancialTransaction(id = "4", title = "Gasolina", amount = 150.0, dateTimestamp = dateMs(2026, Calendar.MARCH, 2)),
            FinancialTransaction(id = "5", title = "Gasolina", amount = 180.0, dateTimestamp = dateMs(2026, Calendar.MARCH, 10)),
            FinancialTransaction(id = "6", title = "Salário", amount = 5000.0, type = TransactionType.INCOME.name, dateTimestamp = dateMs(2026, Calendar.MARCH, 5)),
            FinancialTransaction(id = "7", title = "Pagamento de Fatura - Nubank", amount = 900.0, dateTimestamp = dateMs(2026, Calendar.MARCH, 8)),
            FinancialTransaction(id = "8", title = "Financiamento Carro - Parcela 1/48", amount = 1200.0, loanId = "loan1", dateTimestamp = dateMs(2026, Calendar.MARCH, 9))
        )

        val templates = TransactionInsightsHelper.computeFrequentTemplates(txs, limit = 4)

        assertEquals(2, templates.size)
        assertEquals("Almoço", templates[0].title)
        assertEquals(3, templates[0].occurrences)
        assertEquals(40.0, templates[0].amount, 0.01) // pega o valor mais recente
        assertEquals("Gasolina", templates[1].title)
        assertEquals(2, templates[1].occurrences)
        assertEquals(180.0, templates[1].amount, 0.01)
    }

    @Test
    fun testAnnualSummaryPopulatesAllTwelveMonthlyRows() {
        val txs = listOf(
            FinancialTransaction(id = "a", title = "Salário", amount = 4000.0, type = TransactionType.INCOME.name, dateTimestamp = dateMs(2026, Calendar.JANUARY, 5)),
            FinancialTransaction(id = "b", title = "Mercado", amount = 800.0, type = TransactionType.EXPENSE.name, dateTimestamp = dateMs(2026, Calendar.JANUARY, 12)),
            FinancialTransaction(id = "c", title = "Luz", amount = 250.0, type = TransactionType.EXPENSE.name, dateTimestamp = dateMs(2026, Calendar.JUNE, 20))
        )

        val summary = AnnualSummaryCalculator.calculate(txs, 2026)

        assertEquals(12, summary.monthlyRows.size)
        assertEquals(4000.0, summary.monthlyRows[Calendar.JANUARY].income, 0.01)
        assertEquals(800.0, summary.monthlyRows[Calendar.JANUARY].expense, 0.01)
        assertEquals(3200.0, summary.monthlyRows[Calendar.JANUARY].balance, 0.01)
        assertEquals(250.0, summary.monthlyRows[Calendar.JUNE].expense, 0.01)
    }
}
