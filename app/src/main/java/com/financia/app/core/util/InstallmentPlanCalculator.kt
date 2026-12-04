package com.financia.app.core.util

import kotlin.math.round

enum class InstallmentAmountMode(val label: String) {
    TOTAL_AMOUNT("Valor Total"),
    PER_INSTALLMENT("Valor da Parcela")
}

data class InstallmentPlanSummary(
    val perInstallmentAmount: Double,
    val totalInstallments: Int,
    val startInstallmentIndex: Int,
    val installmentsToCreate: Int,
    val totalContractAmount: Double,
    val totalRemainingToCreate: Double
)

/**
 * Calculadora pura de parcelamentos suportando entrada por "Valor Total" ou "Valor da Parcela"
 * e início em parcela intermediária (ex.: lançar apenas de 4/10 até 10/10 para compras já em andamento).
 */
object InstallmentPlanCalculator {

    fun calculate(
        enteredAmount: Double,
        totalInstallments: Int,
        mode: InstallmentAmountMode,
        startInstallmentIndex: Int = 1
    ): InstallmentPlanSummary {
        val safeTotalInst = totalInstallments.coerceIn(1, 360)
        val safeStartIdx = startInstallmentIndex.coerceIn(1, safeTotalInst)
        val countToCreate = (safeTotalInst - safeStartIdx + 1).coerceAtLeast(1)
        val safeEntered = enteredAmount.coerceAtLeast(0.0)

        val perInstallment = when (mode) {
            InstallmentAmountMode.TOTAL_AMOUNT ->
                round((safeEntered / safeTotalInst) * 100.0) / 100.0
            InstallmentAmountMode.PER_INSTALLMENT ->
                round(safeEntered * 100.0) / 100.0
        }

        val totalContract = when (mode) {
            InstallmentAmountMode.TOTAL_AMOUNT -> round(safeEntered * 100.0) / 100.0
            InstallmentAmountMode.PER_INSTALLMENT -> round(perInstallment * safeTotalInst * 100.0) / 100.0
        }

        val totalRemaining = round(perInstallment * countToCreate * 100.0) / 100.0

        return InstallmentPlanSummary(
            perInstallmentAmount = perInstallment,
            totalInstallments = safeTotalInst,
            startInstallmentIndex = safeStartIdx,
            installmentsToCreate = countToCreate,
            totalContractAmount = totalContract,
            totalRemainingToCreate = totalRemaining
        )
    }
}
