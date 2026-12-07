package com.financia.app.core.util

import com.financia.app.data.model.FinancialTransaction
import java.text.DateFormatSymbols
import java.util.Calendar
import java.util.Locale

data class AnnualMonthRow(
    val monthIndex: Int,
    val monthLabel: String,
    val income: Double,
    val expense: Double
) {
    val balance: Double get() = income - expense
}

data class AnnualSummary(
    val year: Int,
    val totalIncome: Double,
    val totalExpense: Double,
    val netSavings: Double,
    val savingsRatePercent: Int,
    val transactionCount: Int,
    val bestSavingMonthLabel: String?,
    val bestSavingMonthAmount: Double,
    val highestExpenseMonthLabel: String?,
    val highestExpenseMonthAmount: Double,
    val topCategories: List<Pair<String, Double>>,
    val monthlyRows: List<AnnualMonthRow> = emptyList()
)

/**
 * Consolida o Balanço Anual (Receitas, Despesas, Economia Líquida, Meses extremos e Top Categorias).
 */
object AnnualSummaryCalculator {

    fun calculate(allTransactions: List<FinancialTransaction>, year: Int): AnnualSummary {
        val cal = Calendar.getInstance()
        val yearTx = allTransactions.filter { tx ->
            cal.timeInMillis = tx.dateTimestamp
            cal.get(Calendar.YEAR) == year &&
                !CreditCardInvoiceCalculator.isInvoicePaymentTransaction(tx)
        }

        val totalIncome = yearTx.filter { it.isIncome }.sumOf { it.amount }
        val totalExpense = yearTx.filter { !it.isIncome }.sumOf { it.amount }
        val netSavings = totalIncome - totalExpense
        val savingsRate = if (totalIncome > 0.0) {
            ((netSavings / totalIncome) * 100.0).toInt().coerceIn(-999, 100)
        } else {
            0
        }

        val ptBr = Locale("pt", "BR")
        val monthsNames = DateFormatSymbols(ptBr).months

        val byMonth = yearTx.groupBy { tx ->
            cal.timeInMillis = tx.dateTimestamp
            cal.get(Calendar.MONTH)
        }

        var bestMonth: Pair<String, Double>? = null
        var worstExpenseMonth: Pair<String, Double>? = null

        byMonth.forEach { (monthIdx, list) ->
            val mIncome = list.filter { it.isIncome }.sumOf { it.amount }
            val mExpense = list.filter { !it.isIncome }.sumOf { it.amount }
            val mNet = mIncome - mExpense
            val mLabel = (monthsNames.getOrNull(monthIdx) ?: "")
                .replaceFirstChar { it.titlecase(ptBr) }

            if (bestMonth == null || mNet > bestMonth!!.second) {
                bestMonth = mLabel to mNet
            }
            if (mExpense > 0.0 && (worstExpenseMonth == null || mExpense > worstExpenseMonth!!.second)) {
                worstExpenseMonth = mLabel to mExpense
            }
        }

        val topCategories = yearTx
            .filter { !it.isIncome }
            .groupBy { it.category }
            .mapValues { (_, list) -> list.sumOf { it.amount } }
            .entries
            .sortedByDescending { it.value }
            .take(5)
            .map { it.key to it.value }

        val monthlyRows = (0..11).map { monthIdx ->
            val list = byMonth[monthIdx].orEmpty()
            val mIncome = list.filter { it.isIncome }.sumOf { it.amount }
            val mExpense = list.filter { !it.isIncome }.sumOf { it.amount }
            val mLabel = (monthsNames.getOrNull(monthIdx) ?: "")
                .replaceFirstChar { it.titlecase(ptBr) }
            AnnualMonthRow(
                monthIndex = monthIdx,
                monthLabel = mLabel,
                income = mIncome,
                expense = mExpense
            )
        }

        return AnnualSummary(
            year = year,
            totalIncome = totalIncome,
            totalExpense = totalExpense,
            netSavings = netSavings,
            savingsRatePercent = savingsRate,
            transactionCount = yearTx.size,
            bestSavingMonthLabel = bestMonth?.first,
            bestSavingMonthAmount = bestMonth?.second ?: 0.0,
            highestExpenseMonthLabel = worstExpenseMonth?.first,
            highestExpenseMonthAmount = worstExpenseMonth?.second ?: 0.0,
            topCategories = topCategories,
            monthlyRows = monthlyRows
        )
    }
}
