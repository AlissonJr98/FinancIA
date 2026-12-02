package com.financia.app.core.util

import com.financia.app.data.model.FinancialTransaction
import java.text.Normalizer
import java.util.Calendar

data class FrequentExpenseTemplate(
    val title: String,
    val amount: Double,
    val category: String,
    val paymentMethod: String,
    val accountName: String,
    val occurrences: Int
)

/**
 * Regras puras para visibilidade de transações recorrentes (incluindo encerramento sem perder histórico)
 * e sugestão de lançamentos frequentes da conta ativa.
 */
object TransactionInsightsHelper {

    private val diacriticsRegex = Regex("\\p{InCombiningDiacriticalMarks}+")
    private val installmentSuffixRegex = Regex("""\s*\(\d+/\d+\)\s*$""")

    private fun normalizeKey(text: String): String {
        val cleaned = installmentSuffixRegex.replace(text.trim(), "").lowercase()
        val decomposed = Normalizer.normalize(cleaned, Normalizer.Form.NFD)
        return diacriticsRegex.replace(decomposed, "").replace(Regex("""\s+"""), " ").trim()
    }

    /**
     * Verifica se uma transação deve aparecer no mês/ano alvo:
     * - Lançamentos normais aparecem apenas no próprio mês/ano.
     * - Lançamentos recorrentes aparecem a partir do mês/ano inicial e, se possuírem
     *   `recurrenceEndTimestamp > 0`, param de repetir após o mês/ano final (mantendo histórico anterior).
     */
    fun isTransactionVisibleInMonth(
        tx: FinancialTransaction,
        targetMonth: Int,
        targetYear: Int
    ): Boolean {
        val cal = Calendar.getInstance().apply { timeInMillis = tx.dateTimestamp }
        val txMonth = cal.get(Calendar.MONTH)
        val txYear = cal.get(Calendar.YEAR)

        if (txMonth == targetMonth && txYear == targetYear) return true
        if (!tx.isRecurring) return false

        val targetOrder = targetYear * 12 + targetMonth
        val startOrder = txYear * 12 + txMonth
        if (targetOrder < startOrder) return false

        if (tx.recurrenceEndTimestamp > 0L) {
            val endCal = Calendar.getInstance().apply { timeInMillis = tx.recurrenceEndTimestamp }
            val endOrder = endCal.get(Calendar.YEAR) * 12 + endCal.get(Calendar.MONTH)
            if (targetOrder > endOrder) return false
        }
        return true
    }

    /**
     * Retorna o timestamp do último dia do mês anterior ao mês/ano selecionado,
     * usado para encerrar uma recorrência "a partir deste mês" preservando todos os meses anteriores.
     */
    fun endOfPreviousMonthTimestamp(selectedMonth: Int, selectedYear: Int): Long {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, selectedYear)
            set(Calendar.MONTH, selectedMonth)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.MILLISECOND, -1)
        }
        return cal.timeInMillis
    }

    /**
     * Extrai os gastos mais frequentes da conta ativa para preenchimento em 1 toque em "Lançar IA".
     * Ignora receitas, pagamentos de fatura, contas fixas pagas automaticamente e parcelas de empréstimo.
     */
    fun computeFrequentTemplates(
        transactions: List<FinancialTransaction>,
        limit: Int = 4
    ): List<FrequentExpenseTemplate> {
        if (transactions.isEmpty() || limit <= 0) return emptyList()

        val eligible = transactions.filter { tx ->
            !tx.isIncome &&
                tx.amount > 0.0 &&
                tx.title.isNotBlank() &&
                tx.fixedBillId.isBlank() &&
                tx.loanId.isBlank() &&
                !tx.title.startsWith("Pagamento de Fatura", ignoreCase = true)
        }
        if (eligible.isEmpty()) return emptyList()

        return eligible
            .groupBy { normalizeKey(it.title) }
            .filterKeys { it.length >= 2 }
            .values
            .map { group ->
                val latest = group.maxByOrNull { it.dateTimestamp } ?: group.first()
                val cleanTitle = installmentSuffixRegex.replace(latest.title.trim(), "").trim()
                FrequentExpenseTemplate(
                    title = cleanTitle.ifBlank { latest.title.trim() },
                    amount = latest.amount,
                    category = latest.category,
                    paymentMethod = latest.paymentMethod,
                    accountName = latest.accountName,
                    occurrences = group.size
                )
            }
            .sortedWith(
                compareByDescending<FrequentExpenseTemplate> { it.occurrences }
                    .thenBy { it.title.lowercase() }
            )
            .take(limit)
    }
}
