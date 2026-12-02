package com.financia.app.core.util

import com.financia.app.data.model.FinancialTransaction
import java.text.NumberFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs

enum class SpendingAlertSeverity { WARNING, INFO }

data class SpendingAlert(
    val title: String,
    val description: String,
    val severity: SpendingAlertSeverity
)

/**
 * Detector inteligente de anomalias financeiras:
 * 1. Possíveis cobranças/lançamentos duplicados (mesmo título, mesmo valor, dentro de 24h);
 * 2. Alta incomum de gastos em contas fixas/categorias comparando o mês atual com a média histórica.
 */
object SpendingAnomalyDetector {

    private const val ONE_DAY_MS = 24L * 60L * 60L * 1000L

    fun detect(
        currentMonthTransactions: List<FinancialTransaction>,
        allTransactions: List<FinancialTransaction>,
        selectedMonth: Int,
        selectedYear: Int,
        locale: Locale = Locale("pt", "BR")
    ): List<SpendingAlert> {
        val alerts = mutableListOf<SpendingAlert>()
        val fmt = NumberFormat.getCurrencyInstance(locale)

        // 1. Detecção de possíveis duplicidades no mês atual
        val expenses = currentMonthTransactions.filter { !it.isIncome && it.amount > 0.0 }
        val reportedDuplicates = mutableSetOf<String>()
        for (i in expenses.indices) {
            for (j in i + 1 until expenses.size) {
                val a = expenses[i]
                val b = expenses[j]
                val sameAmount = abs(a.amount - b.amount) < 0.01
                val sameTitle = SmartEntryParser.normalizeForMatch(a.title) ==
                    SmartEntryParser.normalizeForMatch(b.title)
                val within24h = abs(a.dateTimestamp - b.dateTimestamp) <= ONE_DAY_MS
                if (sameAmount && sameTitle && within24h) {
                    val key = "${SmartEntryParser.normalizeForMatch(a.title)}_${a.amount}"
                    if (reportedDuplicates.add(key)) {
                        alerts.add(
                            SpendingAlert(
                                title = "Possível lançamento duplicado",
                                description = "'${a.title}' (${fmt.format(a.amount)}) aparece mais de uma vez em 24h.",
                                severity = SpendingAlertSeverity.WARNING
                            )
                        )
                    }
                }
            }
        }

        // 2. Detecção de variação brusca em categorias comparando com a média dos meses anteriores
        val cal = Calendar.getInstance()
        val historicalExpenses = allTransactions.filter { tx ->
            if (tx.isIncome || tx.amount <= 0.0) return@filter false
            cal.timeInMillis = tx.dateTimestamp
            val y = cal.get(Calendar.YEAR)
            val m = cal.get(Calendar.MONTH)
            y < selectedYear || (y == selectedYear && m < selectedMonth)
        }

        if (historicalExpenses.isNotEmpty()) {
            val currentByCategory = expenses
                .groupBy { it.category }
                .mapValues { (_, list) -> list.sumOf { it.amount } }

            val historicalByCategoryMonth = historicalExpenses
                .groupBy { it.category }
                .mapValues { (_, catList) ->
                    catList.groupBy { tx ->
                        cal.timeInMillis = tx.dateTimestamp
                        "${cal.get(Calendar.YEAR)}-${cal.get(Calendar.MONTH)}"
                    }.mapValues { (_, mList) -> mList.sumOf { it.amount } }
                }

            currentByCategory.forEach { (category, currentTotal) ->
                val pastMonths = historicalByCategoryMonth[category].orEmpty()
                if (pastMonths.isNotEmpty()) {
                    val avg = pastMonths.values.average()
                    val diff = currentTotal - avg
                    if (avg >= 30.0 && diff >= 25.0 && (diff / avg) >= 0.25) {
                        val pctAbove = ((diff / avg) * 100.0).toInt()
                        alerts.add(
                            SpendingAlert(
                                title = "$category +$pctAbove% acima da média",
                                description = "Atual ${fmt.format(currentTotal)} vs. média anterior ${fmt.format(avg)}.",
                                severity = SpendingAlertSeverity.INFO
                            )
                        )
                    }
                }
            }
        }

        return alerts.take(3)
    }
}
