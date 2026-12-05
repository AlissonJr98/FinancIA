package com.financia.app.core.util

import com.financia.app.data.model.ExpenseNature
import com.financia.app.data.model.FinancialTransaction
import com.financia.app.data.model.LoanContract
import com.financia.app.data.model.TransactionCategory
import com.financia.app.data.model.TransactionType
import java.text.Normalizer
import java.util.Calendar
import java.util.UUID
import kotlin.math.abs

/**
 * Regras puras para gerenciar séries de lançamentos parcelados e cronograma mensal
 * de Empréstimos / Financiamentos / Renegociações no Início.
 */
object InstallmentSeriesHelper {

    private val diacriticsRegex = Regex("\\p{InCombiningDiacriticalMarks}+")
    private val parenInstallmentSuffixRegex = Regex("""\s*\(\d+/\d+\)\s*$""")
    private val dashInstallmentSuffixRegex = Regex("""\s*-\s*Parcela\s+\d+/\d+\s*$""", RegexOption.IGNORE_CASE)
    private val instGroupIdRegex = Regex("""^(inst_[A-Za-z0-9-]+_)p\d+$""")

    const val LOAN_DEFAULT_ACCOUNT = "Dívidas & Parcelas"

    fun newInstallmentGroupId(): String = UUID.randomUUID().toString().replace("-", "").take(12)

    fun installmentGroupTxId(groupId: String, installmentIndex: Int): String =
        "inst_${groupId}_p$installmentIndex".take(128)

    fun loanInstallmentTxId(loanId: String, installmentIndex: Int): String =
        "loan_${loanId}_p$installmentIndex".take(128)

    fun extractInstallmentGroupPrefix(txId: String): String? =
        instGroupIdRegex.matchEntire(txId)?.groupValues?.getOrNull(1)

    fun stripInstallmentSuffix(title: String): String {
        val step1 = parenInstallmentSuffixRegex.replace(title.trim(), "")
        val step2 = dashInstallmentSuffixRegex.replace(step1.trim(), "")
        return step2.trim()
    }

    fun buildInstallmentTitle(baseTitle: String, index: Int, total: Int): String {
        val clean = stripInstallmentSuffix(baseTitle).ifBlank { baseTitle.trim() }
        return if (total > 1) {
            "$clean ($index/$total)".take(200)
        } else {
            clean.take(200)
        }
    }

    private fun normalizeKey(text: String): String {
        val cleaned = stripInstallmentSuffix(text).lowercase()
        val decomposed = Normalizer.normalize(cleaned, Normalizer.Form.NFD)
        return diacriticsRegex.replace(decomposed, "").replace(Regex("""\s+"""), " ").trim()
    }

    fun monthOrder(timestamp: Long): Int {
        val cal = Calendar.getInstance().apply { timeInMillis = timestamp }
        return cal.get(Calendar.YEAR) * 12 + cal.get(Calendar.MONTH)
    }

    fun dayOfMonth(timestamp: Long): Int {
        val cal = Calendar.getInstance().apply { timeInMillis = timestamp }
        return cal.get(Calendar.DAY_OF_MONTH)
    }

    fun buildTimestampForMonth(year: Int, month: Int, desiredDay: Int, hourOfDay: Int = 12): Long {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month)
            set(Calendar.DAY_OF_MONTH, 1)
            val maxDay = getActualMaximum(Calendar.DAY_OF_MONTH)
            set(Calendar.DAY_OF_MONTH, desiredDay.coerceIn(1, maxDay))
            set(Calendar.HOUR_OF_DAY, hourOfDay)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    /**
     * Encontra todas as parcelas pertencentes à mesma série do lançamento alvo:
     * 1. Mesmo `loanId` (Empréstimos / Financiamentos / Renegociações)
     * 2. Mesmo prefixo determinístico `inst_<grupo>_`
     * 3. Heurística segura para parcelamentos legados (mesmo título base, total de parcelas, tipo e
     *    criados juntos ou alinhados mês a mês com `installmentIndex`).
     */
    fun findSeriesTransactions(
        target: FinancialTransaction,
        allTransactions: List<FinancialTransaction>
    ): List<FinancialTransaction> {
        val comparator = compareBy<FinancialTransaction>({ it.installmentIndex }, { it.dateTimestamp }, { it.id })

        if (target.loanId.isNotBlank()) {
            val matches = allTransactions.filter { it.loanId == target.loanId }
            return if (matches.isEmpty()) listOf(target) else matches.sortedWith(comparator)
        }

        val groupPrefix = extractInstallmentGroupPrefix(target.id)
        if (groupPrefix != null) {
            val matches = allTransactions.filter { it.id.startsWith(groupPrefix) }
            return if (matches.isEmpty()) listOf(target) else matches.sortedWith(comparator)
        }

        if (target.installmentCount > 1) {
            val targetBaseKey = normalizeKey(target.title)
            val targetMonthOrder = monthOrder(target.dateTimestamp)
            val matches = allTransactions.filter { other ->
                if (other.id == target.id) return@filter true
                if (other.loanId.isNotBlank()) return@filter false
                if (other.installmentCount != target.installmentCount) return@filter false
                if (!other.type.equals(target.type, ignoreCase = true)) return@filter false
                if (normalizeKey(other.title) != targetBaseKey) return@filter false

                val createdTogether = target.createdAt > 0L && other.createdAt > 0L &&
                    abs(other.createdAt - target.createdAt) <= 60_000L
                val alignedByMonth = other.installmentIndex != target.installmentIndex &&
                    (monthOrder(other.dateTimestamp) - targetMonthOrder) == (other.installmentIndex - target.installmentIndex)

                createdTogether || alignedByMonth
            }
            return if (matches.isEmpty()) listOf(target) else matches.sortedWith(comparator)
        }

        return listOf(target)
    }

    /**
     * Retorna o lançamento alvo e todas as parcelas seguintes da mesma série (para exclusão em cascata).
     * Parcelas anteriores (meses já passados) são preservadas.
     */
    fun findThisAndFollowing(
        target: FinancialTransaction,
        allTransactions: List<FinancialTransaction>
    ): List<FinancialTransaction> {
        val series = findSeriesTransactions(target, allTransactions)
        if (series.size <= 1) return listOf(target)

        val targetMonth = monthOrder(target.dateTimestamp)
        return series.filter { other ->
            other.id == target.id ||
                other.installmentIndex > target.installmentIndex ||
                (other.installmentIndex == target.installmentIndex && monthOrder(other.dateTimestamp) >= targetMonth)
        }
    }

    /**
     * Aplica a edição feita em um lançamento a todas as parcelas da série, preservando
     * o número `(k/N)` e o mês/ano de cada parcela (aplicando deslocamento de mês/dia se a data foi alterada).
     */
    fun buildUpdatedSeriesTransactions(
        original: FinancialTransaction,
        edited: FinancialTransaction,
        series: List<FinancialTransaction>
    ): List<FinancialTransaction> {
        if (series.size <= 1) {
            return listOf(edited)
        }

        val cleanBaseTitle = stripInstallmentSuffix(edited.title).ifBlank { edited.title.trim() }
        val deltaMonths = monthOrder(edited.dateTimestamp) - monthOrder(original.dateTimestamp)
        val oldDay = dayOfMonth(original.dateTimestamp)
        val newDay = dayOfMonth(edited.dateTimestamp)
        val dayChanged = oldDay != newDay

        return series.map { sibling ->
            val updatedTitle = if (sibling.installmentCount > 1) {
                buildInstallmentTitle(cleanBaseTitle, sibling.installmentIndex, sibling.installmentCount)
            } else {
                edited.title.trim().take(200)
            }

            val updatedTimestamp = if (sibling.id == edited.id) {
                edited.dateTimestamp
            } else if (deltaMonths != 0 || dayChanged) {
                val cal = Calendar.getInstance().apply { timeInMillis = sibling.dateTimestamp }
                if (deltaMonths != 0) {
                    cal.add(Calendar.MONTH, deltaMonths)
                }
                if (dayChanged) {
                    val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
                    cal.set(Calendar.DAY_OF_MONTH, newDay.coerceIn(1, maxDay))
                }
                cal.timeInMillis
            } else {
                sibling.dateTimestamp
            }

            sibling.copy(
                title = updatedTitle,
                amount = edited.amount,
                type = edited.type,
                category = edited.category,
                dateTimestamp = updatedTimestamp,
                paymentMethod = edited.paymentMethod,
                accountName = edited.accountName,
                notes = edited.notes,
                expenseNature = edited.expenseNature
            )
        }
    }

    /**
     * Resolve a categoria padrão de um contrato de empréstimo/renegociação.
     */
    fun categoryForLoan(loan: LoanContract): String {
        return if (loan.loanType.contains("Renegociação", ignoreCase = true) ||
            loan.loanType.contains("Cartão", ignoreCase = true) ||
            loan.loanType.contains("Fatura", ignoreCase = true)
        ) {
            TransactionCategory.RENEGOCIACAO.label
        } else {
            TransactionCategory.EMPRESTIMOS.label
        }
    }

    /**
     * Gera todas as parcelas mensais restantes (`paidInstallments + 1` até `totalInstallments`)
     * de um `LoanContract` para aparecerem automaticamente no Início mês a mês e contarem no saldo.
     */
    fun buildLoanScheduleTransactions(
        loan: LoanContract,
        startMonth: Int,
        startYear: Int,
        authorName: String,
        authorUid: String,
        accountName: String = LOAN_DEFAULT_ACCOUNT,
        createdAt: Long = System.currentTimeMillis()
    ): List<FinancialTransaction> {
        if (loan.id.isBlank() || loan.installmentAmount <= 0.0) return emptyList()
        val total = loan.totalInstallments.coerceIn(1, 480)
        val paid = loan.paidInstallments.coerceIn(0, total)
        val startIdx = paid + 1
        if (startIdx > total) return emptyList()

        val category = categoryForLoan(loan)
        val result = mutableListOf<FinancialTransaction>()
        val anchorCal = Calendar.getInstance().apply {
            set(Calendar.YEAR, startYear)
            set(Calendar.MONTH, startMonth)
            set(Calendar.DAY_OF_MONTH, 1)
        }

        for (idx in startIdx..total) {
            val targetYear = anchorCal.get(Calendar.YEAR)
            val targetMonth = anchorCal.get(Calendar.MONTH)
            val txDate = buildTimestampForMonth(targetYear, targetMonth, loan.dueDay)
            val txId = loanInstallmentTxId(loan.id, idx)

            result.add(
                FinancialTransaction(
                    id = txId,
                    title = buildInstallmentTitle(loan.title, idx, total),
                    amount = loan.installmentAmount,
                    type = TransactionType.EXPENSE.name,
                    category = category,
                    dateTimestamp = txDate,
                    paymentMethod = "Boleto / Débito",
                    accountName = accountName.ifBlank { LOAN_DEFAULT_ACCOUNT },
                    notes = "${loan.loanType} • Vence dia ${loan.dueDay}",
                    createdByAi = false,
                    isRecurring = false,
                    installmentCount = total,
                    installmentIndex = idx,
                    expenseNature = ExpenseNature.DEBT.name,
                    loanId = loan.id,
                    authorName = authorName,
                    authorUid = authorUid,
                    createdAt = createdAt
                )
            )
            anchorCal.add(Calendar.MONTH, 1)
        }
        return result
    }
}
