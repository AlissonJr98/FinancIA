package com.financia.app.core.util

import com.financia.app.data.model.FinancialTransaction
import com.financia.app.data.model.TransactionCategory
import com.financia.app.data.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class V2CalculatorsTest {

    @Test
    fun testBoletoBankLinhaDigitavel47Digits() {
        // Banco 260 (Nubank), fator vencimento 1005 (27/02/2025), valor 0000015090 (R$ 150,90)
        val linha47 = "26090000000000000000000000000000010050000015090"
        assertEquals(47, linha47.length)
        val parsed = BoletoBarcodeParser.parse(linha47)
        assertNotNull(parsed)
        assertEquals("Boleto Nubank", parsed!!.title)
        assertEquals(150.90, parsed.amount, 0.001)
        assertNotNull(parsed.dueDateTimestamp)
    }

    @Test
    fun testBoletoConcessionaria48DigitsWaterBill() {
        // Segmento 2 (Água/Saneamento), indicador 6 (valor real), valor 00000008490 (R$ 84,90)
        // 4 blocos de 12 dígitos (11 dados + 1 DV):
        // Dados 44 = "82600000000" + "8490" + 29 zeros
        val b1 = "82600000000" + "0" // indices 0..10 (11 dados) + DV
        val b2 = "84900000000" + "0" // indices 11..21 -> wait: valor fica em 4..14 nos 44 dados!
        // Vamos construir os 44 dados certos: [0]='8', [1]='2', [2]='6', [3]='0', [4..14]="00000008490"
        val data44 = "8260" + "00000008490" + "0".repeat(29)
        assertEquals(44, data44.length)
        val linha48 = data44.substring(0, 11) + "0" +
            data44.substring(11, 22) + "0" +
            data44.substring(22, 33) + "0" +
            data44.substring(33, 44) + "0"
        assertEquals(48, linha48.length)

        val parsed = BoletoBarcodeParser.parse(linha48)
        assertNotNull(parsed)
        assertEquals("Conta de Água / Saneamento", parsed!!.title)
        assertEquals(84.90, parsed.amount, 0.001)
        assertEquals(TransactionCategory.MORADIA, parsed.category)
        assertNull(BoletoBarcodeParser.parse("12345"))
    }

    @Test
    fun testCoupleSettlementCalculator() {
        val result = CoupleSettlementCalculator.calculate(
            totalMonthExpenses = 2000.0,
            myShareFraction = 0.5f,
            myPaidAmount = 1350.0,
            partnerPaidAmount = 650.0,
            myName = "Alisson",
            partnerName = "Maria"
        )
        assertEquals(1000.0, result.myTargetContribution, 0.001)
        assertEquals(350.0, result.transferAmount, 0.001)
        assertEquals(SettlementDirection.PARTNER_OWES_ME, result.direction)
        assertTrue(result.summaryMessage.contains("Maria"))
    }

    @Test
    fun testAnnualSummaryCalculator() {
        val jan = Calendar.getInstance().apply { set(2026, Calendar.JANUARY, 10) }.timeInMillis
        val feb = Calendar.getInstance().apply { set(2026, Calendar.FEBRUARY, 10) }.timeInMillis
        val list = listOf(
            FinancialTransaction(id = "1", title = "Salário", amount = 5000.0, type = TransactionType.INCOME.name, dateTimestamp = jan),
            FinancialTransaction(id = "2", title = "Mercado", amount = 1000.0, type = TransactionType.EXPENSE.name, category = "Alimentação", dateTimestamp = jan),
            FinancialTransaction(id = "3", title = "Salário", amount = 5000.0, type = TransactionType.INCOME.name, dateTimestamp = feb),
            FinancialTransaction(id = "4", title = "Aluguel", amount = 2500.0, type = TransactionType.EXPENSE.name, category = "Moradia", dateTimestamp = feb)
        )
        val summary = AnnualSummaryCalculator.calculate(list, 2026)
        assertEquals(10000.0, summary.totalIncome, 0.001)
        assertEquals(3500.0, summary.totalExpense, 0.001)
        assertEquals(6500.0, summary.netSavings, 0.001)
        assertEquals(65, summary.savingsRatePercent)
        assertEquals("Moradia", summary.topCategories.first().first)
    }

    @Test
    fun testSpendingAnomalyDetectorCatchesDuplicateAndSpike() {
        val oct = Calendar.getInstance().apply { set(2026, Calendar.OCTOBER, 15, 10, 0) }.timeInMillis
        val nov1 = Calendar.getInstance().apply { set(2026, Calendar.NOVEMBER, 15, 10, 0) }.timeInMillis
        val nov2 = Calendar.getInstance().apply { set(2026, Calendar.NOVEMBER, 15, 14, 0) }.timeInMillis

        val historical = FinancialTransaction(
            id = "h1",
            title = "Conta de Luz",
            amount = 150.0,
            type = TransactionType.EXPENSE.name,
            category = "Moradia",
            dateTimestamp = oct
        )
        val current1 = FinancialTransaction(
            id = "c1",
            title = "Conta de Luz",
            amount = 240.0,
            type = TransactionType.EXPENSE.name,
            category = "Moradia",
            dateTimestamp = nov1
        )
        val dup1 = FinancialTransaction(
            id = "d1",
            title = "Netflix",
            amount = 55.90,
            type = TransactionType.EXPENSE.name,
            category = "Assinaturas",
            dateTimestamp = nov1
        )
        val dup2 = FinancialTransaction(
            id = "d2",
            title = "netflix",
            amount = 55.90,
            type = TransactionType.EXPENSE.name,
            category = "Assinaturas",
            dateTimestamp = nov2
        )

        val alerts = SpendingAnomalyDetector.detect(
            currentMonthTransactions = listOf(current1, dup1, dup2),
            allTransactions = listOf(historical, current1, dup1, dup2),
            selectedMonth = Calendar.NOVEMBER,
            selectedYear = 2026
        )

        assertTrue(alerts.any { it.title.contains("duplicado", ignoreCase = true) })
        assertTrue(alerts.any { it.title.contains("Moradia", ignoreCase = true) })
    }
}
