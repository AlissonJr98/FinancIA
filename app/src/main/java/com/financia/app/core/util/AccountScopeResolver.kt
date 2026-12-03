package com.financia.app.core.util

import com.financia.app.data.model.BankAccountOption
import com.financia.app.data.model.CreditCardItem
import com.financia.app.data.model.TransactionCategory

/**
 * Regras centrais de isolamento estrito entre Conta Pessoal e Conta Casal.
 * Garante que contas, cartões, categorias e identificadores de espaço nunca se misturem.
 */
object AccountScopeResolver {

    /**
     * Resolve o ID do espaço ativo.
     * - Modo Casal: retorna o código do espaço compartilhado em maiúsculas (somente se conectado e ativo).
     * - Modo Pessoal: retorna string vazia "" (aponta para /users/{uid}).
     */
    fun resolveActiveSpaceId(
        isViewingSharedCoupleSpace: Boolean,
        configuredSharedSpaceId: String
    ): String {
        val clean = configuredSharedSpaceId.trim().uppercase()
        return if (isViewingSharedCoupleSpace && clean.isNotBlank()) clean else ""
    }

    /**
     * Indica se o usuário está efetivamente operando na Conta Casal.
     */
    fun isCoupleModeActive(
        isViewingSharedCoupleSpace: Boolean,
        configuredSharedSpaceId: String
    ): Boolean = resolveActiveSpaceId(isViewingSharedCoupleSpace, configuredSharedSpaceId).isNotBlank()

    /**
     * Chave estável para isolar estados de UI (Compose `key(...)`) por conta ativa.
     */
    fun uiScopeKey(
        isViewingSharedCoupleSpace: Boolean,
        configuredSharedSpaceId: String
    ): String {
        val activeSpaceId = resolveActiveSpaceId(isViewingSharedCoupleSpace, configuredSharedSpaceId)
        return if (activeSpaceId.isNotBlank()) "COUPLE:$activeSpaceId" else "PERSONAL"
    }

    /**
     * Retorna as contas bancárias padrão permitidas no modo atual.
     * No Modo Pessoal, remove "Conta Conjunta Casal" para evitar mistura visual ou de lançamentos.
     */
    fun defaultBankAccountOptions(isCoupleMode: Boolean): List<String> {
        return BankAccountOption.entries
            .filter { option ->
                option != BankAccountOption.CONTAS_FIXAS &&
                    (isCoupleMode || option != BankAccountOption.CONTA_CASAL)
            }
            .map { it.label }
    }

    private fun isJointAccountLabel(value: String): Boolean {
        return value.equals(BankAccountOption.CONTA_CASAL.label, ignoreCase = true) ||
            value.equals("Conta Conjunta Casal", ignoreCase = true)
    }

    /**
     * Lista completa de contas/cartões disponíveis para seleção no modo ativo.
     */
    fun availableAccountsForMode(
        isCoupleMode: Boolean,
        creditCards: List<CreditCardItem> = emptyList(),
        customAccounts: List<String> = emptyList()
    ): List<String> {
        val defaultAccounts = defaultBankAccountOptions(isCoupleMode)
        val filteredCustom = customAccounts
            .map { it.trim() }
            .filter {
                it.isNotBlank() && (isCoupleMode || !isJointAccountLabel(it))
            }
        return if (isCoupleMode) {
            (listOf(BankAccountOption.CONTA_CASAL.label) + creditCards.map { it.name } + filteredCustom + defaultAccounts).distinct()
        } else {
            (creditCards.map { it.name } + defaultAccounts + filteredCustom).distinct()
        }
    }

    /**
     * Lista completa de categorias disponíveis para seleção no modo ativo.
     */
    fun availableCategoriesForMode(
        customCategories: List<String> = emptyList(),
        expensesOnly: Boolean = false
    ): List<String> {
        val base = TransactionCategory.entries
            .filter { !expensesOnly || !it.isIncomeDefault }
            .map { it.label }
        val custom = customCategories.map { it.trim() }.filter { it.isNotBlank() }
        return (base + custom).distinct()
    }

    /**
     * Impede que uma transação no Modo Pessoal seja salva com "Conta Conjunta"
     * (por exemplo, extraída automaticamente por voz/IA).
     */
    fun sanitizeAccountForMode(accountName: String, isCoupleMode: Boolean): String {
        val trimmed = accountName.trim()
        if (trimmed.isBlank()) {
            return if (isCoupleMode) BankAccountOption.CONTA_CASAL.label else BankAccountOption.NUBANK.label
        }
        if (!isCoupleMode && isJointAccountLabel(trimmed)) {
            return BankAccountOption.NUBANK.label
        }
        return trimmed
    }
}
