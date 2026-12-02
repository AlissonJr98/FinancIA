package com.financia.app.core.util

import com.financia.app.data.model.TransactionCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class SmartEntryParserTest {

    @Test
    fun testExtractsOnlyProductNameFromFullSpeech() {
        val parsed = SmartEntryParser.parseHeuristic(
            "Eu comprei um fone de ouvido por 120 reais no cartão de crédito do Nubank"
        )
        assertEquals("Fone de ouvido", parsed.title)
        assertEquals(120.0, parsed.amount, 0.001)
        assertEquals(TransactionCategory.COMPRAS.label, parsed.category)
        assertEquals("Cartão de Crédito", parsed.paymentMethod)
        assertEquals("Nubank", parsed.accountName)
        assertFalse(parsed.title.contains("comprei", ignoreCase = true))
        assertFalse(parsed.title.contains("reais", ignoreCase = true))
    }

    @Test
    fun testExtractsFoodProductAndCategory() {
        val parsed = SmartEntryParser.parseHeuristic(
            "Gastei 18,50 reais comprando pão de queijo e café hoje no Pix"
        )
        assertEquals("Pão de queijo e café", parsed.title)
        assertEquals(18.50, parsed.amount, 0.001)
        assertEquals(TransactionCategory.ALIMENTACAO.label, parsed.category)
        assertEquals("Pix", parsed.paymentMethod)
    }

    @Test
    fun testExtractsHealthProductAndCategory() {
        val parsed = SmartEntryParser.parseHeuristic(
            "Paguei R$ 15,90 em dipirona no débito"
        )
        assertEquals("Dipirona", parsed.title)
        assertEquals(15.90, parsed.amount, 0.001)
        assertEquals(TransactionCategory.SAUDE.label, parsed.category)
        assertEquals("Cartão de Débito", parsed.paymentMethod)
    }

    @Test
    fun testExtractsBillAndFixedNature() {
        val parsed = SmartEntryParser.parseHeuristic(
            "Acabei de pagar a conta de água deste mês por 84,90 no boleto"
        )
        assertEquals("Conta de água", parsed.title)
        assertEquals(84.90, parsed.amount, 0.001)
        assertEquals(TransactionCategory.MORADIA.label, parsed.category)
        assertEquals("FIXED", parsed.expenseNature)
    }

    @Test
    fun testCleansVerboseAiTitleIfModelReturnsFullSentence() {
        val cleaned = SmartEntryParser.cleanAiTitle(
            aiTitle = "Comprei uma camisa por 89,90 reais no Pix",
            originalInput = "Comprei uma camisa por 89,90 reais no Pix",
            isIncome = false
        )
        assertEquals("Camisa", cleaned)
    }

    @Test
    fun testCategoryMatchingWithoutAccents() {
        assertEquals(TransactionCategory.SAUDE, TransactionCategory.fromLabelOrName("Saude"))
        assertEquals(TransactionCategory.EDUCACAO, TransactionCategory.fromLabelOrName("Educacao"))
        assertEquals(TransactionCategory.ALIMENTACAO, TransactionCategory.fromLabelOrName("Alimentacao"))
        assertEquals(TransactionCategory.SALARIO, TransactionCategory.fromLabelOrName("Salario"))
        assertEquals(TransactionCategory.EMPRESTIMOS, TransactionCategory.fromLabelOrName("Emprestimos"))
    }
}
