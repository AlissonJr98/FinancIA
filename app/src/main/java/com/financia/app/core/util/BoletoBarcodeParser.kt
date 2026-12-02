package com.financia.app.core.util

import com.financia.app.data.model.ExpenseNature
import com.financia.app.data.model.TransactionCategory
import java.util.Calendar
import java.util.TimeZone

data class ParsedBoleto(
    val title: String,
    val amount: Double,
    val dueDateTimestamp: Long?,
    val category: TransactionCategory,
    val expenseNature: ExpenseNature,
    val notes: String
)

/**
 * Decodificador 100% offline de Linha Digitável e Código de Barras brasileiro (padrão FEBRABAN/BACEN).
 * Suporta:
 * - Boletos Bancários (47 dígitos na linha digitável ou 44 no código de barras);
 * - Contas de Concessionárias / Tributos (48 dígitos começando com '8' ou 44 no código de barras:
 *   Água, Luz, Gás, Internet/Telecom, IPTU).
 */
object BoletoBarcodeParser {

    private val bankNames = mapOf(
        "001" to "Banco do Brasil",
        "033" to "Santander",
        "077" to "Banco Inter",
        "104" to "Caixa",
        "208" to "BTG Pactual",
        "212" to "Banco Original",
        "237" to "Bradesco",
        "260" to "Nubank",
        "290" to "PagBank",
        "323" to "Mercado Pago",
        "336" to "C6 Bank",
        "341" to "Itaú",
        "380" to "PicPay",
        "422" to "Safra",
        "748" to "Sicredi",
        "756" to "Sicoob"
    )

    fun parse(rawInput: String): ParsedBoleto? {
        val digits = rawInput.filter { it.isDigit() }
        return when {
            digits.length == 47 -> parseBankLinhaDigitavel(digits)
            digits.length == 48 && digits.startsWith("8") -> parseConcessionariaLinhaDigitavel(digits)
            digits.length == 44 && digits.startsWith("8") -> parseConcessionariaBarcode(digits)
            digits.length == 44 -> parseBankBarcode(digits)
            else -> null
        }
    }

    private fun parseBankLinhaDigitavel(digits: String): ParsedBoleto {
        // Linha digitável bancária (47 dígitos):
        // Posições 0..2 = código do banco
        // Posições 33..36 (4 dígitos) = fator de vencimento
        // Posições 37..46 (10 dígitos) = valor em centavos
        val bankCode = digits.substring(0, 3)
        val dueFactor = digits.substring(33, 37).toIntOrNull() ?: 0
        val amountCents = digits.substring(37, 47).toLongOrNull() ?: 0L
        return buildBankBoleto(bankCode, dueFactor, amountCents)
    }

    private fun parseBankBarcode(digits: String): ParsedBoleto {
        // Código de barras bancário (44 dígitos):
        // Posições 0..2 = código do banco
        // Posições 5..8 = fator de vencimento
        // Posições 9..18 = valor em centavos
        val bankCode = digits.substring(0, 3)
        val dueFactor = digits.substring(5, 9).toIntOrNull() ?: 0
        val amountCents = digits.substring(9, 19).toLongOrNull() ?: 0L
        return buildBankBoleto(bankCode, dueFactor, amountCents)
    }

    private fun buildBankBoleto(bankCode: String, dueFactor: Int, amountCents: Long): ParsedBoleto {
        val bankName = bankNames[bankCode]
        val title = if (bankName != null) "Boleto $bankName" else "Boleto Bancário ($bankCode)"
        val amount = amountCents / 100.0
        val dueTs = decodeDueFactor(dueFactor)
        return ParsedBoleto(
            title = title,
            amount = amount,
            dueDateTimestamp = dueTs,
            category = TransactionCategory.OUTROS,
            expenseNature = ExpenseNature.VARIABLE,
            notes = "Extraído via linha digitável FEBRABAN (Banco $bankCode)"
        )
    }

    private fun parseConcessionariaLinhaDigitavel(digits: String): ParsedBoleto {
        // 4 blocos de 12 dígitos (11 dados + 1 DV cada) -> remove os 4 DVs para virar 44 dígitos
        val barcode44 = digits.substring(0, 11) +
            digits.substring(12, 23) +
            digits.substring(24, 35) +
            digits.substring(36, 47)
        return parseConcessionariaBarcode(barcode44)
    }

    private fun parseConcessionariaBarcode(digits44: String): ParsedBoleto {
        // Padrão arrecadação/concessionárias (começa com '8'):
        // Índice 1 = segmento:
        //   1 = Prefeitura / IPTU, 2 = Saneamento (Água), 3 = Energia Elétrica / Gás,
        //   4 = Telecomunicações (Internet/Celular), 5 = Órgãos Governamentais, 6 = Carnês/Outros
        // Índice 2 = valor efetivo ('6' ou '8' indica valor em reais nos dígitos 4..14)
        val segment = digits44[1]
        val valueIndicator = digits44[2]
        val amountCents = if (valueIndicator == '6' || valueIndicator == '8') {
            digits44.substring(4, 15).toLongOrNull() ?: 0L
        } else {
            0L
        }
        val amount = amountCents / 100.0

        val (title, category, nature) = when (segment) {
            '1' -> Triple("Imposto / IPTU", TransactionCategory.MORADIA, ExpenseNature.FIXED)
            '2' -> Triple("Conta de Água / Saneamento", TransactionCategory.MORADIA, ExpenseNature.FIXED)
            '3' -> Triple("Conta de Luz / Energia", TransactionCategory.MORADIA, ExpenseNature.FIXED)
            '4' -> Triple("Conta de Internet / Telefone", TransactionCategory.MORADIA, ExpenseNature.FIXED)
            '5' -> Triple("Guia Governamental", TransactionCategory.OUTROS, ExpenseNature.VARIABLE)
            else -> Triple("Conta Concessionária", TransactionCategory.MORADIA, ExpenseNature.FIXED)
        }

        return ParsedBoleto(
            title = title,
            amount = amount,
            dueDateTimestamp = null,
            category = category,
            expenseNature = nature,
            notes = "Extraído via código de barras de conta/tributo (FEBRABAN seg. $segment)"
        )
    }

    /**
     * Decodifica o fator de vencimento FEBRABAN (4 dígitos).
     * Desde 22/02/2025, o fator reiniciou em 1000 (= 22/02/2025).
     */
    fun decodeDueFactor(factor: Int): Long? {
        if (factor < 1000) return null
        val cal = Calendar.getInstance(TimeZone.getTimeZone("America/Sao_Paulo"))
        // Nova base FEBRABAN pós-virada: 22/02/2025 corresponde ao fator 1000
        cal.set(2025, Calendar.FEBRUARY, 22, 12, 0, 0)
        cal.set(Calendar.MILLISECOND, 0)
        cal.add(Calendar.DAY_OF_YEAR, factor - 1000)
        return cal.timeInMillis
    }
}
