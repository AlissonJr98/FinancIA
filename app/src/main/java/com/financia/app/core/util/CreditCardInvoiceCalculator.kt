package com.financia.app.core.util

import com.financia.app.data.model.CreditCardItem
import com.financia.app.data.model.ExpenseNature
import com.financia.app.data.model.FinancialTransaction
import java.text.DateFormatSymbols
import java.text.Normalizer
import java.util.Calendar
import java.util.Locale

data class CreditCardMonthlySummary(
    val card: CreditCardItem,
    val invoiceItems: List<FinancialTransaction>,
    val next3MonthsProjection: List<Pair<String, Double>>,
    val bestPurchaseDay: Int,
    val fixedItems: List<FinancialTransaction> = emptyList(),
    val variableItems: List<FinancialTransaction> = emptyList(),
    val grossInvoiceTotal: Double = card.currentInvoice,
    val paidAmount: Double = 0.0,
    val remainingToPay: Double = card.currentInvoice,
    val isFullyPaid: Boolean = false
) {
    val fixedTotal: Double get() = fixedItems.sumOf { it.amount }
    val variableTotal: Double get() = variableItems.sumOf { it.amount }
}

/**
 * Calcula dinamicamente a fatura de cada Cartão de Crédito a partir das despesas,
 * respeitando o ciclo real de fechamento (`closingDay`) e projeção futura de parcelas.
 *
 * Regras estritas:
 * - Considera SOMENTE despesas (nunca receitas) com forma de pagamento "Cartão de Crédito".
 * - NUNCA mistura empréstimos, financiamentos, renegociações, contas fixas vinculadas,
 *   Pix, Cartão de Débito, Dinheiro ou Boleto.
 * - Compras feitas APÓS o dia de fechamento (`day > closingDay`) entram na fatura do mês seguinte.
 * - Deduz automaticamente pagamentos de fatura registrados no mês da fatura.
 */
object CreditCardInvoiceCalculator {

    private val diacriticsRegex = Regex("\\p{InCombiningDiacriticalMarks}+")

    private val knownBrands = listOf(
        "nubank",
        "inter",
        "itau",
        "bradesco",
        "santander",
        "banco do brasil",
        "caixa",
        "c6",
        "picpay",
        "mercado pago",
        "xp",
        "sicredi",
        "sicoob",
        "btg",
        "will",
        "neon",
        "pan",
        "original",
        "next",
        "digio",
        "pagbank",
        "pagseguro",
        "porto",
        "atacadao",
        "carrefour",
        "magalu",
        "renner",
        "riachuelo",
        "american express",
        "amex"
    )

    private fun normalize(value: String): String {
        val decomposed = Normalizer.normalize(value.trim().lowercase(Locale.ROOT), Normalizer.Form.NFD)
        return diacriticsRegex.replace(decomposed, "")
            .replace(Regex("""\s+"""), " ")
            .trim()
    }

    private fun extractBrand(name: String): String? {
        val norm = normalize(name)
        if (norm.isBlank()) return null
        return knownBrands.firstOrNull { brand ->
            Regex("""\b${Regex.escape(brand)}\b""").containsMatchIn(norm) || norm.contains(brand)
        }
    }

    /**
     * Retorna o "Melhor dia de compra" (dia imediatamente após o fechamento da fatura).
     */
    fun bestPurchaseDay(closingDay: Int): Int {
        val clamped = closingDay.coerceIn(1, 31)
        return if (clamped >= 31) 1 else clamped + 1
    }

    /**
     * Determina em qual ciclo de fatura (ano, mês 0..11) uma compra no cartão cai,
     * considerando o dia de fechamento (`closingDay`).
     * Compras com `day > closingDay` avançam para a fatura do mês seguinte.
     */
    fun billingCycleForPurchase(dateTimestamp: Long, closingDay: Int): Pair<Int, Int> {
        val cal = Calendar.getInstance().apply { timeInMillis = dateTimestamp }
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val safeClosing = closingDay.coerceIn(1, 31)
        if (day > safeClosing) {
            cal.set(Calendar.DAY_OF_MONTH, 1)
            cal.add(Calendar.MONTH, 1)
        }
        return cal.get(Calendar.YEAR) to cal.get(Calendar.MONTH)
    }

    /**
     * Retorna true somente se a transação for uma compra legítima no Cartão de Crédito,
     * excluindo estritamente receitas, empréstimos, financiamentos, renegociações,
     * contas fixas de molde e pagamentos de fatura.
     */
    fun isEligibleCreditCardPurchase(tx: FinancialTransaction): Boolean {
        if (tx.isIncome) return false
        if (tx.amount <= 0.0) return false
        if (tx.isDebtNature) return false
        if (tx.loanId.isNotBlank()) return false
        if (tx.fixedBillId.isNotBlank()) return false

        val normPayment = normalize(tx.paymentMethod)
        if (normPayment != "cartao de credito") return false

        val normTitle = normalize(tx.title)
        if (normTitle.startsWith("pagamento de fatura")) return false

        return true
    }

    /**
     * Retorna true se o item do cartão representa uma conta fixa / assinatura mensal recorrente.
     */
    fun isCardFixedItem(tx: FinancialTransaction): Boolean {
        return tx.isRecurring || tx.expenseNature == ExpenseNature.FIXED.name
    }

    /**
     * Retorna true se a transação for um pagamento de fatura (usado para evitar contagem dupla nas despesas).
     */
    fun isInvoicePaymentTransaction(tx: FinancialTransaction): Boolean {
        if (tx.isIncome || tx.amount <= 0.0) return false
        return normalize(tx.title).startsWith("pagamento de fatura")
    }

    /**
     * Calcula uma data padrão que caia exatamente no ciclo de fatura do mês/ano selecionado.
     */
    fun defaultPurchaseTimestampForCycle(
        selectedMonth: Int,
        selectedYear: Int,
        closingDay: Int
    ): Long {
        val now = Calendar.getInstance()
        val safeClosing = closingDay.coerceIn(1, 31)
        if (now.get(Calendar.YEAR) == selectedYear &&
            now.get(Calendar.MONTH) == selectedMonth &&
            now.get(Calendar.DAY_OF_MONTH) <= safeClosing
        ) {
            return now.timeInMillis
        }
        val safeDay = minOf(safeClosing, 10).coerceAtLeast(1)
        return InstallmentSeriesHelper.buildTimestampForMonth(selectedYear, selectedMonth, safeDay)
    }

    /**
     * Retorna true se a transação representar um pagamento de fatura direcionado a este cartão.
     */
    fun isInvoicePaymentForCard(tx: FinancialTransaction, card: CreditCardItem): Boolean {
        if (tx.isIncome || tx.amount <= 0.0) return false
        val normTitle = normalize(tx.title)
        if (!normTitle.startsWith("pagamento de fatura")) return false

        val normCardName = normalize(card.name)
        val normAccount = normalize(tx.accountName)
        if (normAccount.isNotBlank() && normAccount == normCardName) return true
        if (normCardName.isNotBlank() && normTitle.contains(normCardName)) return true
        return false
    }

    /**
     * Determina de forma determinística a qual cartão cadastrado pertence uma compra no crédito.
     */
    fun resolveCardForTransaction(
        tx: FinancialTransaction,
        cards: List<CreditCardItem>
    ): CreditCardItem? {
        if (cards.isEmpty() || !isEligibleCreditCardPurchase(tx)) return null

        val normAccount = normalize(tx.accountName)

        if (normAccount.isNotBlank()) {
            cards.firstOrNull { normalize(it.name) == normAccount }?.let { return it }
        }

        if (normAccount.isNotBlank()) {
            cards.firstOrNull { card ->
                val normCard = normalize(card.name)
                normCard.isNotBlank() && (normCard.contains(normAccount) || normAccount.contains(normCard))
            }?.let { return it }
        }

        val txBrand = extractBrand(tx.accountName)
        if (txBrand != null) {
            cards.firstOrNull { card -> extractBrand(card.name) == txBrand }?.let { return it }
        }

        if (cards.size == 1) {
            return cards.first()
        }

        return null
    }

    /**
     * Encontra o cartão cadastrado mais compatível com um nome de conta/banco.
     */
    fun findMatchingCardName(accountName: String, cards: List<CreditCardItem>): String? {
        if (cards.isEmpty()) return null
        val normAccount = normalize(accountName)
        cards.firstOrNull { normalize(it.name) == normAccount }?.let { return it.name }
        cards.firstOrNull { card ->
            val normCard = normalize(card.name)
            normAccount.isNotBlank() && (normCard.contains(normAccount) || normAccount.contains(normCard))
        }?.let { return it.name }
        val brand = extractBrand(accountName)
        if (brand != null) {
            cards.firstOrNull { extractBrand(it.name) == brand }?.let { return it.name }
        }
        return cards.first().name
    }

    /**
     * Versão direta para um conjunto já filtrado de transações do mês (mantida por compatibilidade).
     */
    fun enrichCardsWithMonthlyInvoices(
        cards: List<CreditCardItem>,
        monthTransactions: List<FinancialTransaction>
    ): List<CreditCardItem> {
        if (cards.isEmpty()) return emptyList()

        val purchasesByCardId = mutableMapOf<String, Double>()
        monthTransactions.forEach { tx ->
            val matchedCard = resolveCardForTransaction(tx, cards)
            if (matchedCard != null) {
                purchasesByCardId[matchedCard.id] = (purchasesByCardId[matchedCard.id] ?: 0.0) + tx.amount
            }
        }

        return cards.map { card ->
            val purchasesSum = purchasesByCardId[card.id] ?: 0.0
            val paymentsSum = monthTransactions
                .filter { isInvoicePaymentForCard(it, card) }
                .sumOf { it.amount }
            val effectiveInvoice = (card.currentInvoice + purchasesSum - paymentsSum).coerceAtLeast(0.0)
            card.copy(currentInvoice = effectiveInvoice)
        }
    }

    /**
     * Constrói o resumo completo de cada cartão para o mês/ano selecionado, respeitando
     * o dia de fechamento (`closingDay`), incluindo os itens detalhados da fatura e a
     * projeção automática das próximas 3 faturas (parcelas futuras).
     */
    fun buildCardSummariesForCycle(
        cards: List<CreditCardItem>,
        allTransactions: List<FinancialTransaction>,
        selectedMonth: Int,
        selectedYear: Int
    ): Map<String, CreditCardMonthlySummary> {
        if (cards.isEmpty()) return emptyMap()

        val ptBr = Locale("pt", "BR")
        val shortMonths = DateFormatSymbols(ptBr).shortMonths

        val cal = Calendar.getInstance()

        // Prepara índice de compras elegíveis -> cartão dono
        val cardPurchases = mutableMapOf<String, MutableList<FinancialTransaction>>()
        cards.forEach { cardPurchases[it.id] = mutableListOf() }

        allTransactions.forEach { tx ->
            val matched = resolveCardForTransaction(tx, cards)
            if (matched != null) {
                cardPurchases[matched.id]?.add(tx)
            }
        }

        return cards.associate { card ->
            val ownedPurchases = cardPurchases[card.id].orEmpty()

            fun itemsForCycle(targetYear: Int, targetMonth: Int): List<FinancialTransaction> {
                val targetOrder = targetYear * 12 + targetMonth
                return ownedPurchases.filter { tx ->
                    val (cycleYear, cycleMonth) = billingCycleForPurchase(tx.dateTimestamp, card.closingDay)
                    val cycleOrder = cycleYear * 12 + cycleMonth
                    if (cycleOrder == targetOrder) {
                        true
                    } else if (tx.isRecurring && targetOrder > cycleOrder) {
                        if (tx.recurrenceEndTimestamp > 0L) {
                            val endCal = Calendar.getInstance().apply { timeInMillis = tx.recurrenceEndTimestamp }
                            val endOrder = endCal.get(Calendar.YEAR) * 12 + endCal.get(Calendar.MONTH)
                            targetOrder <= endOrder
                        } else {
                            true
                        }
                    } else {
                        false
                    }
                }.sortedByDescending { it.dateTimestamp }
            }

            val currentItems = itemsForCycle(selectedYear, selectedMonth)
            val fixedItems = currentItems.filter { isCardFixedItem(it) }
            val variableItems = currentItems.filterNot { isCardFixedItem(it) }
            val currentPurchasesSum = currentItems.sumOf { it.amount }

            val currentPaymentsSum = allTransactions.filter { tx ->
                if (!isInvoicePaymentForCard(tx, card)) return@filter false
                cal.timeInMillis = tx.dateTimestamp
                cal.get(Calendar.YEAR) == selectedYear && cal.get(Calendar.MONTH) == selectedMonth
            }.sumOf { it.amount }

            val grossInvoiceTotal = card.currentInvoice + currentPurchasesSum
            val remainingToPay = (grossInvoiceTotal - currentPaymentsSum).coerceAtLeast(0.0)
            val isFullyPaid = grossInvoiceTotal > 0.0 && remainingToPay <= 0.01

            // Projeção das próximas 3 faturas (ex: Jan, Fev, Mar — já somando fixas + parcelas)
            val next3 = (1..3).map { offset ->
                val projCal = Calendar.getInstance().apply {
                    set(Calendar.YEAR, selectedYear)
                    set(Calendar.MONTH, selectedMonth)
                    set(Calendar.DAY_OF_MONTH, 1)
                    add(Calendar.MONTH, offset)
                }
                val pYear = projCal.get(Calendar.YEAR)
                val pMonth = projCal.get(Calendar.MONTH)
                val label = (shortMonths.getOrNull(pMonth) ?: "")
                    .replace(".", "")
                    .replaceFirstChar { it.titlecase(ptBr) }
                val total = itemsForCycle(pYear, pMonth).sumOf { it.amount }
                label to total
            }

            val enrichedCard = card.copy(currentInvoice = remainingToPay)
            card.id to CreditCardMonthlySummary(
                card = enrichedCard,
                invoiceItems = currentItems,
                next3MonthsProjection = next3,
                bestPurchaseDay = bestPurchaseDay(card.closingDay),
                fixedItems = fixedItems,
                variableItems = variableItems,
                grossInvoiceTotal = grossInvoiceTotal,
                paidAmount = currentPaymentsSum,
                remainingToPay = remainingToPay,
                isFullyPaid = isFullyPaid
            )
        }
    }
}
