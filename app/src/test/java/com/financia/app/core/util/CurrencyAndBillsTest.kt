package com.financia.app.core.util

import com.financia.app.data.model.FixedBillTemplate
import com.financia.app.data.model.LoanContract
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CurrencyAndBillsTest {

    @Test
    fun testCurrencyFormatterProgressiveTypingWithoutCommaOrDot() {
        assertEquals("", CurrencyInputFormatter.formatDigits(""))
        assertEquals("0,05", CurrencyInputFormatter.formatDigits("5"))
        assertEquals("0,50", CurrencyInputFormatter.formatDigits("50"))
        assertEquals("5,00", CurrencyInputFormatter.formatDigits("500"))
        assertEquals("150,00", CurrencyInputFormatter.formatDigits("15000"))
        assertEquals("1.250,00", CurrencyInputFormatter.formatDigits("125000"))
        assertEquals("1.234.567,89", CurrencyInputFormatter.formatDigits("123456789"))

        assertEquals(1250.0, CurrencyInputFormatter.doubleFromDigits("125000"), 0.001)
        assertEquals("15050", CurrencyInputFormatter.digitsFromDouble(150.5))
    }

    @Test
    fun testCurrencyFormatterHandlesBackspaceAndPasting() {
        // Backspace em "150,00" -> "150,0" -> vira 15,00 ("1500")
        val afterBackspace = CurrencyInputFormatter.extractDigitsFromInput("150,0", previousDigits = "15000")
        assertEquals("1500", afterBackspace)
        assertEquals("15,00", CurrencyInputFormatter.formatDigits(afterBackspace))

        // Backspace em "0,05" -> "0,0" -> vira vazio
        val afterLastBackspace = CurrencyInputFormatter.extractDigitsFromInput("0,0", previousDigits = "5")
        assertEquals("", afterLastBackspace)

        // Colar valor formatado completo
        val pastedFull = CurrencyInputFormatter.extractDigitsFromInput("R$ 1.234,56", previousDigits = "")
        assertEquals("123456", pastedFull)
        assertEquals("1.234,56", CurrencyInputFormatter.formatDigits(pastedFull))

        // Colar valor com 1 casa decimal
        val pastedOneDec = CurrencyInputFormatter.extractDigitsFromInput("R$ 150,5", previousDigits = "")
        assertEquals("15050", pastedOneDec)
        assertEquals("150,50", CurrencyInputFormatter.formatDigits(pastedOneDec))
    }

    @Test
    fun testWaterAndElectricityBillsResetToZeroNextMonth() {
        val aguaLegacy = FixedBillTemplate(
            id = "b1",
            name = "Água Sabesp",
            dueDay = 10,
            defaultAmount = 95.0,
            isFixedValue = false,
            monthlyValues = mapOf("2026-11" to 88.50)
        )
        val luzLegacy = FixedBillTemplate(
            id = "b2",
            name = "Energia (Luz)",
            dueDay = 15,
            defaultAmount = 210.0,
            isFixedValue = false,
            monthlyValues = mapOf("2026-11" to 235.40)
        )
        val internetFixed = FixedBillTemplate(
            id = "b3",
            name = "Internet Fibra",
            dueDay = 5,
            defaultAmount = 119.90,
            isFixedValue = false,
            monthlyValues = mapOf("2026-11" to 119.90)
        )

        assertTrue(FixedBillTemplate.isVariableUtilityName("Água"))
        assertTrue(FixedBillTemplate.isVariableUtilityName("Energia (Luz)"))
        assertFalse(FixedBillTemplate.isVariableUtilityName("Internet Fibra"))
        assertFalse(FixedBillTemplate.isVariableUtilityName("Aluguel"))

        // Mês passado mantém o valor informado
        assertEquals(88.50, aguaLegacy.amountForMonth("2026-11"), 0.001)
        assertEquals(235.40, luzLegacy.amountForMonth("2026-11"), 0.001)

        // Próximo mês sem valor informado: Água e Luz zeram automaticamente!
        assertTrue(aguaLegacy.resetsEachMonth)
        assertEquals(0.0, aguaLegacy.amountForMonth("2026-12"), 0.001)
        assertTrue(luzLegacy.resetsEachMonth)
        assertEquals(0.0, luzLegacy.amountForMonth("2026-12"), 0.001)

        // Mas a média anterior continua funcionando como dica!
        assertEquals(88.50, aguaLegacy.averagePreviousAmount("2026-12"), 0.001)

        // Internet continua carregando o valor fixo no próximo mês!
        assertFalse(internetFixed.resetsEachMonth)
        assertEquals(119.90, internetFixed.amountForMonth("2026-12"), 0.001)
    }

    @Test
    fun testLoanContractTotalPaidAndRemainingCalculations() {
        val loan = LoanContract(
            id = "l1",
            title = "Renegociação Cartão",
            installmentAmount = 350.0,
            totalInstallments = 12,
            paidInstallments = 4,
            dueDay = 10
        )

        assertEquals(4200.0, loan.totalContractAmount, 0.001)
        assertEquals(1400.0, loan.paidAmount, 0.001)
        assertEquals(8, loan.remainingInstallments)
        assertEquals(2800.0, loan.remainingBalance, 0.001)
    }

    @Test
    fun testInstallmentPlanCalculatorTotalAndPerInstallmentModes() {
        // Modo Valor Total: R$ 1.200 em 12x -> R$ 100/mês
        val totalMode = InstallmentPlanCalculator.calculate(
            enteredAmount = 1200.0,
            totalInstallments = 12,
            mode = InstallmentAmountMode.TOTAL_AMOUNT,
            startInstallmentIndex = 1
        )
        assertEquals(100.0, totalMode.perInstallmentAmount, 0.001)
        assertEquals(12, totalMode.installmentsToCreate)
        assertEquals(1200.0, totalMode.totalContractAmount, 0.001)
        assertEquals(1200.0, totalMode.totalRemainingToCreate, 0.001)

        // Modo Valor da Parcela já em andamento: R$ 89,90 em 10x começando da parcela 4 -> lança 7x (4/10 até 10/10)
        val perInstMode = InstallmentPlanCalculator.calculate(
            enteredAmount = 89.90,
            totalInstallments = 10,
            mode = InstallmentAmountMode.PER_INSTALLMENT,
            startInstallmentIndex = 4
        )
        assertEquals(89.90, perInstMode.perInstallmentAmount, 0.001)
        assertEquals(7, perInstMode.installmentsToCreate)
        assertEquals(899.0, perInstMode.totalContractAmount, 0.001)
        assertEquals(629.30, perInstMode.totalRemainingToCreate, 0.001)
    }
}
