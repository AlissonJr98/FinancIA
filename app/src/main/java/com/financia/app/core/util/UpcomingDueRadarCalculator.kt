package com.financia.app.core.util

import com.financia.app.data.model.FixedBillTemplate
import com.financia.app.data.model.LoanContract
import java.util.Locale

enum class UpcomingDueSource {
    FIXED_BILL,
    LOAN,
    CREDIT_CARD
}

data class UpcomingDueItem(
    val id: String,
    val title: String,
    val amount: Double,
    val dueDay: Int,
    val daysUntilDue: Int,
    val sourceType: UpcomingDueSource,
    val cardId: String = ""
)

data class UpcomingDueRadar(
    val items: List<UpcomingDueItem>,
    val totalAmount: Double,
    val overdueCount: Int,
    val dueTodayCount: Int
)

/**
 * Calcula o radar de vencimentos próximos (próximos 7 dias + eventuais vencidos nos últimos 5 dias)
 * combinando Contas Fixas pendentes, Parcelas de Dívidas e Faturas de Cartão de Crédito.
 */
object UpcomingDueRadarCalculator {

    fun calculate(
        selectedMonth: Int,
        selectedYear: Int,
        todayMonth: Int,
        todayYear: Int,
        todayDay: Int,
        fixedBills: List<FixedBillTemplate>,
        loans: List<LoanContract>,
        cardSummaries: List<CreditCardMonthlySummary>,
        windowDaysAhead: Int = 7,
        overdueLookbackDays: Int = 5
    ): UpcomingDueRadar {
        // O radar de "próximos 7 dias" faz sentido apenas quando o usuário está vendo o mês atual
        if (selectedMonth != todayMonth || selectedYear != todayYear) {
            return UpcomingDueRadar(emptyList(), 0.0, 0, 0)
        }

        val monthKey = String.format(Locale.US, "%04d-%02d", selectedYear, selectedMonth + 1)
        val items = mutableListOf<UpcomingDueItem>()

        fixedBills.forEach { bill ->
            if (!bill.isPaidInMonth(monthKey)) {
                val diff = bill.dueDay - todayDay
                if (diff in -overdueLookbackDays..windowDaysAhead) {
                    val amt = bill.amountForMonth(monthKey)
                    // Inclui se já tem valor OU se vence em até 3 dias (lembrete p/ informar valor)
                    if (amt > 0.0 || diff <= 3) {
                        items.add(
                            UpcomingDueItem(
                                id = "bill_${bill.id}",
                                title = bill.name,
                                amount = amt,
                                dueDay = bill.dueDay,
                                daysUntilDue = diff,
                                sourceType = UpcomingDueSource.FIXED_BILL
                            )
                        )
                    }
                }
            }
        }

        loans.forEach { loan ->
            if (loan.remainingInstallments > 0 && !loan.isPaidInMonth(monthKey)) {
                val diff = loan.dueDay - todayDay
                if (diff in -overdueLookbackDays..windowDaysAhead) {
                    items.add(
                        UpcomingDueItem(
                            id = "loan_${loan.id}",
                            title = loan.title,
                            amount = loan.installmentAmount,
                            dueDay = loan.dueDay,
                            daysUntilDue = diff,
                            sourceType = UpcomingDueSource.LOAN
                        )
                    )
                }
            }
        }

        cardSummaries.forEach { summary ->
            if (!summary.isFullyPaid && summary.remainingToPay > 0.0) {
                val diff = summary.card.dueDay - todayDay
                if (diff in -overdueLookbackDays..windowDaysAhead) {
                    items.add(
                        UpcomingDueItem(
                            id = "card_${summary.card.id}",
                            title = "Fatura ${summary.card.name}",
                            amount = summary.remainingToPay,
                            dueDay = summary.card.dueDay,
                            daysUntilDue = diff,
                            sourceType = UpcomingDueSource.CREDIT_CARD,
                            cardId = summary.card.id
                        )
                    )
                }
            }
        }

        val sorted = items.sortedWith(compareBy<UpcomingDueItem>({ it.daysUntilDue }, { -it.amount }))
        return UpcomingDueRadar(
            items = sorted,
            totalAmount = sorted.sumOf { it.amount },
            overdueCount = sorted.count { it.daysUntilDue < 0 },
            dueTodayCount = sorted.count { it.daysUntilDue == 0 }
        )
    }

    fun dueLabel(item: UpcomingDueItem): String = when {
        item.daysUntilDue < 0 -> "Venceu dia ${item.dueDay}"
        item.daysUntilDue == 0 -> "Vence HOJE"
        item.daysUntilDue == 1 -> "Vence amanhã (dia ${item.dueDay})"
        else -> "Em ${item.daysUntilDue} dias (dia ${item.dueDay})"
    }
}
