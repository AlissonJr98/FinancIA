package com.financia.app.core.util

import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs

enum class SettlementDirection {
    PARTNER_OWES_ME,
    I_OWE_PARTNER,
    BALANCED
}

data class CoupleSettlementResult(
    val myTargetContribution: Double,
    val partnerTargetContribution: Double,
    val myPaidAmount: Double,
    val partnerPaidAmount: Double,
    val transferAmount: Double,
    val direction: SettlementDirection,
    val summaryMessage: String
)

/**
 * Calcula o acerto de contas exato do casal no mês:
 * cruza a cota justa de cada um (50/50 ou Proporcional) com o que cada um pagou na prática.
 */
object CoupleSettlementCalculator {

    fun calculate(
        totalMonthExpenses: Double,
        myShareFraction: Float,
        myPaidAmount: Double,
        partnerPaidAmount: Double,
        myName: String,
        partnerName: String = "Parceiro(a)",
        locale: Locale = Locale("pt", "BR")
    ): CoupleSettlementResult {
        val safeFraction = myShareFraction.coerceIn(0.05f, 0.95f)
        val myTarget = totalMonthExpenses * safeFraction
        val partnerTarget = totalMonthExpenses * (1f - safeFraction)
        val fmt = NumberFormat.getCurrencyInstance(locale)

        val diff = myPaidAmount - myTarget
        val absDiff = abs(diff)

        val direction = when {
            absDiff < 1.0 -> SettlementDirection.BALANCED
            diff > 0 -> SettlementDirection.PARTNER_OWES_ME
            else -> SettlementDirection.I_OWE_PARTNER
        }

        val cleanMyName = myName.ifBlank { "Você" }
        val cleanPartner = partnerName.ifBlank { "Parceiro(a)" }

        val message = when (direction) {
            SettlementDirection.BALANCED ->
                "Conta Conjunta equilibrada este mês! Nenhuma transferência necessária."
            SettlementDirection.PARTNER_OWES_ME ->
                "$cleanMyName pagou ${fmt.format(absDiff)} a mais que sua cota → $cleanPartner transfere ${fmt.format(absDiff)} para zerar o mês."
            SettlementDirection.I_OWE_PARTNER ->
                "$cleanPartner pagou ${fmt.format(absDiff)} a mais → $cleanMyName transfere ${fmt.format(absDiff)} para zerar o mês."
        }

        return CoupleSettlementResult(
            myTargetContribution = myTarget,
            partnerTargetContribution = partnerTarget,
            myPaidAmount = myPaidAmount,
            partnerPaidAmount = partnerPaidAmount,
            transferAmount = if (direction == SettlementDirection.BALANCED) 0.0 else absDiff,
            direction = direction,
            summaryMessage = message
        )
    }

    fun buildWhatsAppMessage(
        result: CoupleSettlementResult,
        totalMonthExpenses: Double,
        splitModeLabel: String,
        locale: Locale = Locale("pt", "BR")
    ): String {
        val fmt = NumberFormat.getCurrencyInstance(locale)
        return buildString {
            appendLine("💑 *Resumo de Acerto da Conta Conjunta — FinancIA*")
            appendLine()
            appendLine("📊 Total de despesas do mês: *${fmt.format(totalMonthExpenses)}*")
            appendLine("⚖️ Regra aplicada: $splitModeLabel")
            appendLine("• Cota esperada (Você): ${fmt.format(result.myTargetContribution)} | Pago: ${fmt.format(result.myPaidAmount)}")
            appendLine("• Cota esperada (Parceiro): ${fmt.format(result.partnerTargetContribution)} | Pago: ${fmt.format(result.partnerPaidAmount)}")
            appendLine()
            appendLine("✅ *Conclusão:* ${result.summaryMessage}")
        }
    }
}
