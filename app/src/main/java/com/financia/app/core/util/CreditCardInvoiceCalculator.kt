package com.financia.app.core.util

import com.financia.app.data.model.CreditCardItem
import com.financia.app.data.model.FinancialTransaction
import java.text.Normalizer
import java.util.Locale

/**
 * Calcula dinamicamente a fatura de cada Cartão de Crédito a partir das despesas do mês.
 *
 * Regras estritas:
 * - Considera SOMENTE despesas (nunca receitas) com forma de pagamento "Cartão de Crédito".
 * - NUNCA mistura empréstimos, financiamentos, renegociações, contas fixas vinculadas,
 *   Pix, Cartão de Débito, Dinheiro ou Boleto.
 * - Deduz automaticamente pagamentos de fatura registrados no mesmo mês para aquele cartão.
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

        // 1. Match exato pelo nome do cartão
        if (normAccount.isNotBlank()) {
            cards.firstOrNull { normalize(it.name) == normAccount }?.let { return it }
        }

        // 2. Match por nome contido (ex: "Nubank" dentro de "Nubank Roxo" ou vice-versa)
        if (normAccount.isNotBlank()) {
            cards.firstOrNull { card ->
                val normCard = normalize(card.name)
                normCard.isNotBlank() && (normCard.contains(normAccount) || normAccount.contains(normCard))
            }?.let { return it }
        }

        // 3. Match por marca bancária reconhecida (ex: "Banco Inter" -> "Inter Black")
        val txBrand = extractBrand(tx.accountName)
        if (txBrand != null) {
            cards.firstOrNull { card -> extractBrand(card.name) == txBrand }?.let { return it }
        }

        // 4. Se o usuário só possui 1 cartão cadastrado, compras no Cartão de Crédito vão para ele
        if (cards.size == 1) {
            return cards.first()
        }

        return null
    }

    /**
     * Encontra o cartão cadastrado mais compatível com um nome de conta/banco (para auto-seleção no formulário).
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
     * Retorna os cartões enriquecidos com o valor real da fatura do mês selecionado:
     * faturaEfetiva = max(0.0, saldoInicialBase + comprasNoCartaoDeCreditoNoMes - pagamentosDeFaturaNoMes).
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
}
