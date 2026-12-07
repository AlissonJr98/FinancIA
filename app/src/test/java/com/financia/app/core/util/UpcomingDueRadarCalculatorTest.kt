package com.financia.app.core.util

import com.financia.app.data.model.CreditCardItem
import com.financia.app.data.model.FixedBillTemplate
import com.financia.app.data.model.LoanContract
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class UpcomingDueRadarCalculatorTest {

    @Test
    fun `radar combines unpaid bills, loans, and credit card invoices within 7 days and ignores paid ones`() {
        val bills = listOf(
            FixedBillTemplate(
                id = "b1",
                name = "Luz",
                dueDay = 10,
                monthlyValues = mapOf("2026-12" to 150.0)
            ),
            FixedBillTemplate(
                id = "b2",
                name = "Água",
                dueDay = 8,
                monthlyValues = mapOf("2026-12" to 80.0),
                paidMonths = mapOf("2026-12" to true) // já paga -> ignorar
            ),
            FixedBillTemplate(
                id = "b3",
                name = "Internet",
                dueDay = 25,
                defaultAmount = 120.0 // fora da janela de 7 dias
            )
        )

        val loans = listOf(
            LoanContract(
                id = "l1",
                title = "Renegociação Itaú",
                installmentAmount = 120.0,
                totalInstallments = 12,
                paidInstallments = 2,
                dueDay = 7 // vence HOJE
            )
        )

        val card = CreditCardItem(id = "c1", name = "Nubank", dueDay = 12, closingDay = 5)
        val cardSummaries = listOf(
            CreditCardMonthlySummary(
                card = card.copy(currentInvoice = 500.0),
                invoiceItems = emptyList(),
                next3MonthsProjection = emptyList(),
                bestPurchaseDay = 6,
                grossInvoiceTotal = 500.0,
                paidAmount = 0.0,
                remainingToPay = 500.0,
                isFullyPaid = false
            )
        )

        val radar = UpcomingDueRadarCalculator.calculate(
            selectedMonth = Calendar.DECEMBER,
            selectedYear = 2026,
            todayMonth = Calendar.DECEMBER,
            todayYear = 2026,
            todayDay = 7,
            fixedBills = bills,
            loans = loans,
            cardSummaries = cardSummaries
        )

        assertEquals(3, radar.items.size)
        assertEquals(770.0, radar.totalAmount, 0.001)
        assertEquals(1, radar.dueTodayCount)
        assertEquals(0, radar.overdueCount)
        assertEquals("Renegociação Itaú", radar.items[0].title)
        assertEquals("Vence HOJE", UpcomingDueRadarCalculator.dueLabel(radar.items[0]))
        assertEquals("Luz", radar.items[1].title)
        assertEquals("Fatura Nubank", radar.items[2].title)
    }

    @Test
    fun `radar returns empty for future or past months`() {
        val radar = UpcomingDueRadarCalculator.calculate(
            selectedMonth = Calendar.JANUARY,
            selectedYear = 2027,
            todayMonth = Calendar.DECEMBER,
            todayYear = 2026,
            todayDay = 7,
            fixedBills = listOf(FixedBillTemplate(id = "b1", name = "Luz", dueDay = 10, defaultAmount = 100.0)),
            loans = emptyList(),
            cardSummaries = emptyList()
        )
        assertTrue(radar.items.isEmpty())
        assertEquals(0.0, radar.totalAmount, 0.001)
    }
}
