package com.financia.app.core.util

import com.financia.app.data.model.BankAccountOption
import com.financia.app.data.model.CreditCardItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Testes unitários garantindo isolamento 100% estrito entre Conta Pessoal e Conta Casal.
 */
class AccountScopeResolverTest {

    @Test
    fun testPersonalModeAlwaysResolvesEmptySpaceIdEvenWhenCoupleConfigured() {
        val activeSpace = AccountScopeResolver.resolveActiveSpaceId(
            isViewingSharedCoupleSpace = false,
            configuredSharedSpaceId = "CASAL-7K9M-X2P4"
        )
        assertEquals("", activeSpace)
        assertFalse(
            AccountScopeResolver.isCoupleModeActive(
                isViewingSharedCoupleSpace = false,
                configuredSharedSpaceId = "CASAL-7K9M-X2P4"
            )
        )
        assertEquals(
            "PERSONAL",
            AccountScopeResolver.uiScopeKey(
                isViewingSharedCoupleSpace = false,
                configuredSharedSpaceId = "CASAL-7K9M-X2P4"
            )
        )
    }

    @Test
    fun testCoupleModeResolvesUppercaseCodeOnlyWhenEnabledAndConfigured() {
        val activeSpace = AccountScopeResolver.resolveActiveSpaceId(
            isViewingSharedCoupleSpace = true,
            configuredSharedSpaceId = "  casal-7k9m-x2p4  "
        )
        assertEquals("CASAL-7K9M-X2P4", activeSpace)
        assertTrue(
            AccountScopeResolver.isCoupleModeActive(
                isViewingSharedCoupleSpace = true,
                configuredSharedSpaceId = "casal-7k9m-x2p4"
            )
        )
        assertEquals(
            "COUPLE:CASAL-7K9M-X2P4",
            AccountScopeResolver.uiScopeKey(
                isViewingSharedCoupleSpace = true,
                configuredSharedSpaceId = "casal-7k9m-x2p4"
            )
        )
    }

    @Test
    fun testCoupleToggleTrueWithoutConfiguredSpaceFallsBackToPersonal() {
        val activeSpace = AccountScopeResolver.resolveActiveSpaceId(
            isViewingSharedCoupleSpace = true,
            configuredSharedSpaceId = "   "
        )
        assertEquals("", activeSpace)
        assertFalse(
            AccountScopeResolver.isCoupleModeActive(
                isViewingSharedCoupleSpace = true,
                configuredSharedSpaceId = ""
            )
        )
        assertEquals(
            "PERSONAL",
            AccountScopeResolver.uiScopeKey(
                isViewingSharedCoupleSpace = true,
                configuredSharedSpaceId = ""
            )
        )
    }

    @Test
    fun testPersonalModeExcludesCoupleJointAccountAndCoupleCards() {
        val personalCards = listOf(CreditCardItem(id = "p1", name = "Nubank Pessoal"))
        val personalCustom = listOf("Carteira Pessoal", BankAccountOption.CONTA_CASAL.label)

        val options = AccountScopeResolver.availableAccountsForMode(
            isCoupleMode = false,
            creditCards = personalCards,
            customAccounts = personalCustom
        )

        assertTrue(options.contains("Nubank Pessoal"))
        assertTrue(options.contains("Carteira Pessoal"))
        assertFalse(
            "Conta Conjunta Casal nunca deve aparecer no Modo Pessoal",
            options.contains(BankAccountOption.CONTA_CASAL.label)
        )
    }

    @Test
    fun testCoupleModeIncludesCoupleJointAccountFirstAndCoupleCustomAccounts() {
        val coupleCards = listOf(CreditCardItem(id = "c1", name = "Inter Casal"))
        val coupleCustom = listOf("Cofre Casal")

        val options = AccountScopeResolver.availableAccountsForMode(
            isCoupleMode = true,
            creditCards = coupleCards,
            customAccounts = coupleCustom
        )

        assertEquals(BankAccountOption.CONTA_CASAL.label, options.first())
        assertTrue(options.contains("Inter Casal"))
        assertTrue(options.contains("Cofre Casal"))
    }

    @Test
    fun testSanitizeAccountPreventsCoupleAccountLeakIntoPersonalTransactions() {
        val sanitizedPersonal = AccountScopeResolver.sanitizeAccountForMode(
            accountName = BankAccountOption.CONTA_CASAL.label,
            isCoupleMode = false
        )
        assertNotEquals(BankAccountOption.CONTA_CASAL.label, sanitizedPersonal)
        assertEquals(BankAccountOption.NUBANK.label, sanitizedPersonal)

        val sanitizedCouple = AccountScopeResolver.sanitizeAccountForMode(
            accountName = BankAccountOption.CONTA_CASAL.label,
            isCoupleMode = true
        )
        assertEquals(BankAccountOption.CONTA_CASAL.label, sanitizedCouple)
    }

    @Test
    fun testSanitizeBlankAccountUsesModeAppropriateDefault() {
        assertEquals(
            BankAccountOption.NUBANK.label,
            AccountScopeResolver.sanitizeAccountForMode("", isCoupleMode = false)
        )
        assertEquals(
            BankAccountOption.CONTA_CASAL.label,
            AccountScopeResolver.sanitizeAccountForMode("", isCoupleMode = true)
        )
    }
}
