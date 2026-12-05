package com.financia.app.data.repository

import com.financia.app.core.util.AccountScopeResolver
import com.financia.app.core.util.InstallmentSeriesHelper
import com.financia.app.data.model.BankAccountOption
import com.financia.app.data.model.ChatMessage
import com.financia.app.data.model.CoupleSplitConfig
import com.financia.app.data.model.CoupleSplitMode
import com.financia.app.data.model.CreditCardItem
import com.financia.app.data.model.ExpenseNature
import com.financia.app.data.model.FinancialTransaction
import com.financia.app.data.model.FixedBillTemplate
import com.financia.app.data.model.LoanContract
import com.financia.app.data.model.LoanType
import com.financia.app.data.model.ReceivableItem
import com.financia.app.data.model.SavingsGoal
import com.financia.app.data.model.TransactionCategory
import com.financia.app.data.model.TransactionType
import com.financia.app.data.model.WishlistItem
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.util.Calendar
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TransactionRepository @Inject constructor(
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore
) {
    /**
     * Resolve automaticamente a raiz dos dados:
     * - Se `sharedSpaceId` estiver preenchido (ex: "CASAL-4829"), lê e salva em `/sharedSpaces/{spaceId}`
     *   (sincronizado em tempo real entre o casal / família).
     * - Caso contrário, usa `/users/{userId}` (carteira individual).
     */
    private fun rootDoc(userId: String, sharedSpaceId: String = ""): DocumentReference {
        val cleanSpace = sharedSpaceId.trim().uppercase()
        return if (cleanSpace.isNotBlank()) {
            firestore.collection("sharedSpaces").document(cleanSpace)
        } else {
            firestore.collection("users").document(userId)
        }
    }

    private fun currentAuthorName(): String {
        val user = auth.currentUser
        return user?.displayName?.takeIf { it.isNotBlank() }
            ?: user?.email?.substringBefore("@")?.takeIf { it.isNotBlank() }
            ?: "Alisson"
    }

    suspend fun createOrJoinSharedSpace(spaceId: String, partnerNameHint: String = ""): Result<String> = runCatching {
        val user = auth.currentUser ?: error("Usuário não autenticado.")
        val code = spaceId.trim().uppercase()
        require(code.length >= 4) { "Código do Espaço Compartilhado deve ter pelo menos 4 caracteres." }

        val spaceDoc = firestore.collection("sharedSpaces").document(code)
        val snapshot = runCatching { spaceDoc.get().await() }.getOrNull()
        val exists = snapshot != null && snapshot.exists()

        val meta = mutableMapOf<String, Any>(
            "spaceId" to code,
            "spaceName" to "Espaço Casal & Família ($code)",
            "updatedAt" to System.currentTimeMillis(),
            "memberUids" to FieldValue.arrayUnion(user.uid)
        )
        if (!exists) {
            meta["ownerUid"] = user.uid
            meta["ownerName"] = currentAuthorName()
            meta["createdAt"] = System.currentTimeMillis()
        }
        if (partnerNameHint.isNotBlank()) {
            meta["partnerName"] = partnerNameHint.trim().take(120)
        }
        spaceDoc.set(meta, SetOptions.merge()).await()

        // Vincula o perfil do usuário ao código do casal
        firestore.collection("users")
            .document(user.uid)
            .set(
                mapOf(
                    "sharedSpaceId" to code,
                    "updatedAt" to System.currentTimeMillis()
                ),
                SetOptions.merge()
            )
            .await()
        code
    }

    suspend fun leaveSharedSpace(): Result<Unit> = runCatching {
        val user = auth.currentUser ?: error("Usuário não autenticado.")
        val userDoc = runCatching {
            firestore.collection("users").document(user.uid).get().await()
        }.getOrNull()
        val currentSpaceId = userDoc?.getString("sharedSpaceId").orEmpty().trim().uppercase()

        if (currentSpaceId.isNotBlank()) {
            runCatching {
                firestore.collection("sharedSpaces")
                    .document(currentSpaceId)
                    .update("memberUids", FieldValue.arrayRemove(user.uid))
                    .await()
            }
        }

        firestore.collection("users")
            .document(user.uid)
            .set(
                mapOf(
                    "sharedSpaceId" to "",
                    "updatedAt" to System.currentTimeMillis()
                ),
                SetOptions.merge()
            )
            .await()
    }

    fun observeTransactions(userId: String, sharedSpaceId: String = ""): Flow<List<FinancialTransaction>> = callbackFlow {
        val subscription = rootDoc(userId, sharedSpaceId)
            .collection("transactions")
            .orderBy("dateTimestamp", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val items = snapshot?.documents?.mapNotNull { doc ->
                    val title = doc.getString("title") ?: return@mapNotNull null
                    val amount = doc.getDouble("amount") ?: 0.0
                    val type = doc.getString("type") ?: TransactionType.EXPENSE.name
                    val category = doc.getString("category") ?: TransactionCategory.OUTROS.label
                    val dateTimestamp = doc.getLong("dateTimestamp") ?: System.currentTimeMillis()
                    val paymentMethod = doc.getString("paymentMethod") ?: "Pix"
                    val accountName = doc.getString("accountName") ?: "Nubank"
                    val notes = doc.getString("notes") ?: ""
                    val createdByAi = doc.getBoolean("createdByAi") ?: false
                    val isRecurring = doc.getBoolean("isRecurring") ?: false
                    val recurrenceEndTimestamp = doc.getLong("recurrenceEndTimestamp") ?: 0L
                    val installmentCount = (doc.getLong("installmentCount") ?: 1L).toInt()
                    val installmentIndex = (doc.getLong("installmentIndex") ?: 1L).toInt()
                    val expenseNature = doc.getString("expenseNature")
                        ?: if (isRecurring) ExpenseNature.FIXED.name else ExpenseNature.VARIABLE.name
                    val fixedBillId = doc.getString("fixedBillId") ?: ""
                    val loanId = doc.getString("loanId") ?: ""
                    val isPaid = doc.getBoolean("isPaid") ?: InstallmentSeriesHelper.defaultIsPaidForDate(
                        dateTimestamp = dateTimestamp,
                        isLoanOrInstallment = loanId.isNotBlank() || installmentCount > 1
                    )
                    val authorName = doc.getString("authorName") ?: ""
                    val authorUid = doc.getString("authorUid") ?: ""
                    val createdAt = doc.getLong("createdAt") ?: dateTimestamp

                    FinancialTransaction(
                        id = doc.id,
                        title = title,
                        amount = amount,
                        type = type,
                        category = category,
                        dateTimestamp = dateTimestamp,
                        paymentMethod = paymentMethod,
                        accountName = accountName,
                        notes = notes,
                        createdByAi = createdByAi,
                        isRecurring = isRecurring,
                        recurrenceEndTimestamp = recurrenceEndTimestamp,
                        installmentCount = installmentCount,
                        installmentIndex = installmentIndex,
                        expenseNature = expenseNature,
                        fixedBillId = fixedBillId,
                        loanId = loanId,
                        isPaid = isPaid,
                        authorName = authorName,
                        authorUid = authorUid,
                        createdAt = createdAt
                    )
                } ?: emptyList()
                trySend(items)
            }
        awaitClose { subscription.remove() }
    }

    suspend fun addTransaction(transaction: FinancialTransaction, sharedSpaceId: String = ""): Result<String> = runCatching {
        val uid = auth.currentUser?.uid ?: error("Usuário não autenticado.")
        val author = transaction.authorName.ifBlank { currentAuthorName() }
        val colRef = rootDoc(uid, sharedSpaceId).collection("transactions")

        val totalInstallments = transaction.installmentCount.coerceIn(1, 360)
        if (totalInstallments <= 1) {
            val docRef = colRef.document()
            val withId = transaction.copy(
                id = docRef.id,
                installmentCount = 1,
                installmentIndex = 1,
                authorName = author,
                authorUid = uid,
                createdAt = System.currentTimeMillis()
            )
            docRef.set(withId.toFirestoreMap()).await()
            docRef.id
        } else {
            val perInstallmentAmount = kotlin.math.round((transaction.amount / totalInstallments) * 100.0) / 100.0
            val startIdx = transaction.installmentIndex.coerceIn(1, totalInstallments)
            val groupId = InstallmentSeriesHelper.newInstallmentGroupId()
            val batchCreatedAt = System.currentTimeMillis()
            var firstId = ""
            val cal = Calendar.getInstance().apply { timeInMillis = transaction.dateTimestamp }

            val itemsToCreate = mutableListOf<Pair<DocumentReference, Map<String, Any>>>()
            for (idx in startIdx..totalInstallments) {
                val txId = InstallmentSeriesHelper.installmentGroupTxId(groupId, idx)
                val docRef = colRef.document(txId)
                if (firstId.isBlank()) firstId = docRef.id
                val txDate = cal.timeInMillis
                val instTitle = InstallmentSeriesHelper.buildInstallmentTitle(transaction.title, idx, totalInstallments)
                val instTx = transaction.copy(
                    id = docRef.id,
                    title = instTitle,
                    amount = if (perInstallmentAmount > 0) perInstallmentAmount else transaction.amount,
                    dateTimestamp = txDate,
                    installmentCount = totalInstallments,
                    installmentIndex = idx,
                    isPaid = InstallmentSeriesHelper.defaultIsPaidForDate(txDate, isLoanOrInstallment = true),
                    authorName = author,
                    authorUid = uid,
                    createdAt = batchCreatedAt
                )
                itemsToCreate.add(docRef to instTx.toFirestoreMap())
                cal.add(Calendar.MONTH, 1)
            }
            itemsToCreate.chunked(400).forEach { chunk ->
                val batch = firestore.batch()
                chunk.forEach { (ref, data) -> batch.set(ref, data) }
                batch.commit().await()
            }
            firstId
        }
    }

    suspend fun updateTransaction(transaction: FinancialTransaction, sharedSpaceId: String = ""): Result<Unit> = runCatching {
        updateTransactionsBatch(listOf(transaction), sharedSpaceId).getOrThrow()
    }

    suspend fun toggleTransactionPaidStatus(
        transactionId: String,
        isPaid: Boolean,
        sharedSpaceId: String = ""
    ): Result<Unit> = runCatching {
        val uid = auth.currentUser?.uid ?: error("Usuário não autenticado.")
        require(transactionId.isNotBlank()) { "ID da transação inválido." }
        rootDoc(uid, sharedSpaceId)
            .collection("transactions")
            .document(transactionId)
            .update("isPaid", isPaid)
            .await()
    }

    suspend fun updateTransactionsBatch(
        transactions: List<FinancialTransaction>,
        sharedSpaceId: String = ""
    ): Result<Int> = runCatching {
        val uid = auth.currentUser?.uid ?: error("Usuário não autenticado.")
        val valid = transactions.filter { it.id.isNotBlank() && it.amount > 0.0 && it.title.isNotBlank() }
        if (valid.isEmpty()) return@runCatching 0

        val col = rootDoc(uid, sharedSpaceId).collection("transactions")
        valid.chunked(400).forEach { chunk ->
            val batch = firestore.batch()
            chunk.forEach { tx ->
                val updates = mapOf<String, Any>(
                    "title" to tx.title.take(200),
                    "amount" to tx.amount,
                    "type" to if (tx.isIncome) "INCOME" else "EXPENSE",
                    "category" to tx.category.take(80),
                    "dateTimestamp" to tx.dateTimestamp,
                    "paymentMethod" to tx.paymentMethod.take(60),
                    "accountName" to tx.accountName.ifBlank { BankAccountOption.NUBANK.label }.take(80),
                    "notes" to tx.notes.take(500),
                    "expenseNature" to tx.expenseNature
                )
                batch.update(col.document(tx.id), updates)
            }
            batch.commit().await()
        }
        valid.size
    }

    suspend fun deleteTransaction(transactionId: String, sharedSpaceId: String = ""): Result<Unit> = runCatching {
        deleteTransactionsBatch(listOf(transactionId), sharedSpaceId).getOrThrow()
    }

    suspend fun deleteTransactionsBatch(
        transactionIds: List<String>,
        sharedSpaceId: String = ""
    ): Result<Int> = runCatching {
        val uid = auth.currentUser?.uid ?: error("Usuário não autenticado.")
        val cleanIds = transactionIds.filter { it.isNotBlank() }.distinct()
        if (cleanIds.isEmpty()) return@runCatching 0

        val col = rootDoc(uid, sharedSpaceId).collection("transactions")
        cleanIds.chunked(400).forEach { chunk ->
            val batch = firestore.batch()
            chunk.forEach { txId -> batch.delete(col.document(txId)) }
            batch.commit().await()
        }
        cleanIds.size
    }

    suspend fun restoreTransactionsBatch(
        transactions: List<FinancialTransaction>,
        sharedSpaceId: String = ""
    ): Result<Int> = runCatching {
        val uid = auth.currentUser?.uid ?: error("Usuário não autenticado.")
        if (transactions.isEmpty()) return@runCatching 0
        val col = rootDoc(uid, sharedSpaceId).collection("transactions")
        transactions.chunked(400).forEach { chunk ->
            val batch = firestore.batch()
            chunk.forEach { tx ->
                val docRef = if (tx.id.isNotBlank()) col.document(tx.id) else col.document()
                val restored = tx.copy(
                    id = docRef.id,
                    authorName = tx.authorName.ifBlank { currentAuthorName() },
                    authorUid = tx.authorUid.ifBlank { uid }
                )
                batch.set(docRef, restored.toFirestoreMap())
            }
            batch.commit().await()
        }
        transactions.size
    }

    /**
     * Move atomicamente (via Firestore batch) uma transação entre Conta Pessoal ("") e Conta Casal (spaceId),
     * sanitizando o nome da conta para o espaço de destino e preservando zero duplicidade.
     */
    suspend fun moveTransactionBetweenSpaces(
        transaction: FinancialTransaction,
        fromSpaceId: String,
        toSpaceId: String
    ): Result<Unit> = runCatching {
        val uid = auth.currentUser?.uid ?: error("Usuário não autenticado.")
        require(transaction.id.isNotBlank()) { "ID da transação inválido." }
        if (fromSpaceId.trim().uppercase() == toSpaceId.trim().uppercase()) return@runCatching

        val sourceRef = rootDoc(uid, fromSpaceId)
            .collection("transactions")
            .document(transaction.id)
        val destRef = rootDoc(uid, toSpaceId)
            .collection("transactions")
            .document()

        val movedTx = transaction.copy(
            id = destRef.id,
            accountName = AccountScopeResolver.sanitizeAccountForMode(
                transaction.accountName,
                isCoupleMode = toSpaceId.isNotBlank()
            ),
            authorName = transaction.authorName.ifBlank { currentAuthorName() },
            authorUid = transaction.authorUid.ifBlank { uid },
            createdAt = System.currentTimeMillis()
        )

        val batch = firestore.batch()
        batch.set(destRef, movedTx.toFirestoreMap())
        batch.delete(sourceRef)
        batch.commit().await()
    }

    suspend fun stopRecurringTransaction(
        transaction: FinancialTransaction,
        endTimestamp: Long,
        sharedSpaceId: String = ""
    ): Result<Unit> = runCatching {
        val uid = auth.currentUser?.uid ?: error("Usuário não autenticado.")
        require(transaction.id.isNotBlank()) { "ID da transação inválido." }
        val updated = transaction.copy(recurrenceEndTimestamp = endTimestamp)
        rootDoc(uid, sharedSpaceId)
            .collection("transactions")
            .document(transaction.id)
            .set(updated.toFirestoreMap())
            .await()
    }

    // --- Contas Fixas Mensais (Água, Luz, Internet...) ---

    @Suppress("UNCHECKED_CAST")
    fun observeFixedBills(userId: String, sharedSpaceId: String = ""): Flow<List<FixedBillTemplate>> = callbackFlow {
        val subscription = rootDoc(userId, sharedSpaceId)
            .collection("fixedBills")
            .orderBy("dueDay", Query.Direction.ASCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snapshot?.documents?.mapNotNull { doc ->
                    val name = doc.getString("name") ?: return@mapNotNull null
                    val category = doc.getString("category") ?: TransactionCategory.MORADIA.label
                    val dueDay = (doc.getLong("dueDay") ?: 10L).toInt()
                    val defaultAmount = doc.getDouble("defaultAmount") ?: 0.0
                    val isFixedValue = doc.getBoolean("isFixedValue") ?: false
                    val authorName = doc.getString("authorName") ?: ""

                    val rawMonthly = doc.get("monthlyValues") as? Map<String, Any> ?: emptyMap()
                    val monthlyValues = rawMonthly.mapNotNull { (k, v) ->
                        val num = (v as? Number)?.toDouble() ?: return@mapNotNull null
                        k to num
                    }.toMap()

                    val rawPaid = doc.get("paidMonths") as? Map<String, Any> ?: emptyMap()
                    val paidMonths = rawPaid.mapNotNull { (k, v) ->
                        val b = v as? Boolean ?: return@mapNotNull null
                        k to b
                    }.toMap()

                    FixedBillTemplate(
                        id = doc.id,
                        name = name,
                        category = category,
                        dueDay = dueDay,
                        defaultAmount = defaultAmount,
                        isFixedValue = isFixedValue,
                        monthlyValues = monthlyValues,
                        paidMonths = paidMonths,
                        authorName = authorName,
                        createdAt = doc.getLong("createdAt") ?: System.currentTimeMillis()
                    )
                } ?: emptyList()
                trySend(list)
            }
        awaitClose { subscription.remove() }
    }

    suspend fun saveFixedBill(bill: FixedBillTemplate, sharedSpaceId: String = ""): Result<Unit> = runCatching {
        val uid = auth.currentUser?.uid ?: error("Usuário não autenticado.")
        val col = rootDoc(uid, sharedSpaceId).collection("fixedBills")
        val docRef = if (bill.id.isBlank()) col.document() else col.document(bill.id)
        val withId = bill.copy(id = docRef.id, authorName = bill.authorName.ifBlank { currentAuthorName() })
        docRef.set(withId.toFirestoreMap()).await()
    }

    private fun fixedBillTxId(billId: String, monthKey: String): String =
        "fixed_${billId}_$monthKey".take(128)

    /**
     * Salva/atualiza apenas o valor da conta fixa para o mês selecionado, SEM alterar o status de pagamento.
     * Se a conta já estiver marcada como paga naquele mês, atualiza também o valor da despesa vinculada.
     */
    suspend fun updateFixedBillAmountForMonth(
        bill: FixedBillTemplate,
        monthKey: String,
        amountForThisMonth: Double,
        sharedSpaceId: String = ""
    ): Result<Unit> = runCatching {
        val uid = auth.currentUser?.uid ?: error("Usuário não autenticado.")
        val updatedMonthly = bill.monthlyValues.toMutableMap().apply {
            put(monthKey, amountForThisMonth)
        }
        val updatedBill = bill.copy(monthlyValues = updatedMonthly)
        val root = rootDoc(uid, sharedSpaceId)
        val billRef = root.collection("fixedBills").document(bill.id)

        if (!bill.isPaidInMonth(monthKey)) {
            billRef.set(updatedBill.toFirestoreMap()).await()
            return@runCatching
        }

        val batch = firestore.batch()
        batch.set(billRef, updatedBill.toFirestoreMap())

        val deterministicRef = root.collection("transactions").document(fixedBillTxId(bill.id, monthKey))
        val detSnap = runCatching { deterministicRef.get().await() }.getOrNull()
        if (detSnap != null && detSnap.exists()) {
            batch.update(deterministicRef, "amount", amountForThisMonth)
        } else {
            val legacyQuery = runCatching {
                root.collection("transactions")
                    .whereEqualTo("fixedBillId", bill.id)
                    .get()
                    .await()
            }.getOrNull()
            legacyQuery?.documents
                ?.filter { doc -> doc.getString("title").orEmpty().contains(monthKey) }
                ?.forEach { doc -> batch.update(doc.reference, "amount", amountForThisMonth) }
        }
        batch.commit().await()
    }

    suspend fun payFixedBillForMonth(
        bill: FixedBillTemplate,
        monthKey: String,
        amountForThisMonth: Double,
        targetTimestamp: Long,
        sharedSpaceId: String = ""
    ): Result<Unit> = runCatching {
        val uid = auth.currentUser?.uid ?: error("Usuário não autenticado.")
        val updatedMonthly = bill.monthlyValues.toMutableMap().apply {
            put(monthKey, amountForThisMonth)
        }
        val updatedPaid = bill.paidMonths.toMutableMap().apply {
            put(monthKey, true)
        }
        val updatedBill = bill.copy(
            monthlyValues = updatedMonthly,
            paidMonths = updatedPaid
        )

        val root = rootDoc(uid, sharedSpaceId)
        val billRef = root.collection("fixedBills").document(bill.id)
        val txId = fixedBillTxId(bill.id, monthKey)
        val txDoc = root.collection("transactions").document(txId)
        val existingTx = runCatching { txDoc.get().await() }.getOrNull()

        // Também verifica se já existe algum lançamento legado (ID aleatório) dessa conta fixa no mês
        val legacyTxDoc = if (existingTx == null || !existingTx.exists()) {
            runCatching {
                root.collection("transactions")
                    .whereEqualTo("fixedBillId", bill.id)
                    .get()
                    .await()
            }.getOrNull()?.documents?.firstOrNull { doc ->
                doc.getString("title").orEmpty().contains(monthKey)
            }
        } else null

        val batch = firestore.batch()
        batch.set(billRef, updatedBill.toFirestoreMap())

        if (existingTx != null && existingTx.exists()) {
            batch.update(
                txDoc,
                mapOf(
                    "amount" to amountForThisMonth,
                    "accountName" to BankAccountOption.CONTAS_FIXAS.label,
                    "expenseNature" to ExpenseNature.FIXED.name,
                    "dateTimestamp" to targetTimestamp
                )
            )
        } else if (legacyTxDoc != null) {
            batch.update(
                legacyTxDoc.reference,
                mapOf(
                    "amount" to amountForThisMonth,
                    "accountName" to BankAccountOption.CONTAS_FIXAS.label,
                    "expenseNature" to ExpenseNature.FIXED.name,
                    "dateTimestamp" to targetTimestamp
                )
            )
        } else {
            val tx = FinancialTransaction(
                id = txId,
                title = "${bill.name} (Conta Fixa $monthKey)",
                amount = amountForThisMonth,
                type = TransactionType.EXPENSE.name,
                category = bill.category,
                dateTimestamp = targetTimestamp,
                paymentMethod = "Boleto / Pix",
                accountName = BankAccountOption.CONTAS_FIXAS.label,
                notes = "Conta fixa mensal vencimento dia ${bill.dueDay}",
                createdByAi = false,
                isRecurring = false,
                installmentCount = 1,
                installmentIndex = 1,
                expenseNature = ExpenseNature.FIXED.name,
                fixedBillId = bill.id,
                authorName = currentAuthorName(),
                authorUid = uid
            )
            batch.set(txDoc, tx.toFirestoreMap())
        }
        batch.commit().await()
    }

    /**
     * Reverte o status da conta fixa no mês para Pendente (preservando o valor informado)
     * e remove o lançamento de despesa criado automaticamente na baixa.
     */
    suspend fun unpayFixedBillForMonth(
        bill: FixedBillTemplate,
        monthKey: String,
        sharedSpaceId: String = ""
    ): Result<Unit> = runCatching {
        val uid = auth.currentUser?.uid ?: error("Usuário não autenticado.")
        val updatedPaid = bill.paidMonths.toMutableMap().apply {
            put(monthKey, false)
        }
        val updatedBill = bill.copy(paidMonths = updatedPaid)
        val root = rootDoc(uid, sharedSpaceId)
        val billRef = root.collection("fixedBills").document(bill.id)

        val batch = firestore.batch()
        batch.set(billRef, updatedBill.toFirestoreMap())

        val deterministicRef = root.collection("transactions").document(fixedBillTxId(bill.id, monthKey))
        batch.delete(deterministicRef)

        val legacyQuery = runCatching {
            root.collection("transactions")
                .whereEqualTo("fixedBillId", bill.id)
                .get()
                .await()
        }.getOrNull()
        legacyQuery?.documents
            ?.filter { doc -> doc.id != deterministicRef.id && doc.getString("title").orEmpty().contains(monthKey) }
            ?.forEach { doc -> batch.delete(doc.reference) }

        batch.commit().await()
    }

    suspend fun deleteFixedBill(billId: String, sharedSpaceId: String = ""): Result<Unit> = runCatching {
        val uid = auth.currentUser?.uid ?: error("Usuário não autenticado.")
        rootDoc(uid, sharedSpaceId)
            .collection("fixedBills")
            .document(billId)
            .delete()
            .await()
    }

    // --- Empréstimos, Financiamentos e Renegociações ---

    fun observeLoans(userId: String, sharedSpaceId: String = ""): Flow<List<LoanContract>> = callbackFlow {
        val subscription = rootDoc(userId, sharedSpaceId)
            .collection("loans")
            .orderBy("dueDay", Query.Direction.ASCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snapshot?.documents?.mapNotNull { doc ->
                    val title = doc.getString("title") ?: return@mapNotNull null
                    val loanType = doc.getString("loanType") ?: LoanType.EMPRESTIMO.label
                    val installmentAmount = doc.getDouble("installmentAmount") ?: 0.0
                    val totalInstallments = (doc.getLong("totalInstallments") ?: 12L).toInt()
                    val paidInstallments = (doc.getLong("paidInstallments") ?: 0L).toInt()
                    val dueDay = (doc.getLong("dueDay") ?: 15L).toInt()
                    val interestRateMonthly = doc.getDouble("interestRateMonthly") ?: 0.0
                    val accountName = doc.getString("accountName") ?: ""
                    val notes = doc.getString("notes") ?: ""
                    val lastPaidMonthKey = doc.getString("lastPaidMonthKey") ?: ""
                    val authorName = doc.getString("authorName") ?: ""

                    LoanContract(
                        id = doc.id,
                        title = title,
                        loanType = loanType,
                        installmentAmount = installmentAmount,
                        totalInstallments = totalInstallments,
                        paidInstallments = paidInstallments,
                        dueDay = dueDay,
                        interestRateMonthly = interestRateMonthly,
                        accountName = accountName,
                        notes = notes,
                        lastPaidMonthKey = lastPaidMonthKey,
                        authorName = authorName,
                        createdAt = doc.getLong("createdAt") ?: System.currentTimeMillis()
                    )
                } ?: emptyList()
                trySend(list)
            }
        awaitClose { subscription.remove() }
    }

    suspend fun saveLoanContract(
        loan: LoanContract,
        startMonth: Int = Calendar.getInstance().get(Calendar.MONTH),
        startYear: Int = Calendar.getInstance().get(Calendar.YEAR),
        sharedSpaceId: String = ""
    ): Result<String> = runCatching {
        val uid = auth.currentUser?.uid ?: error("Usuário não autenticado.")
        val col = rootDoc(uid, sharedSpaceId).collection("loans")
        val savedLoan = if (loan.id.isNotBlank()) {
            val updates = mapOf<String, Any>(
                "title" to loan.title.take(150),
                "loanType" to loan.loanType.take(80),
                "installmentAmount" to loan.installmentAmount,
                "totalInstallments" to loan.totalInstallments.coerceIn(1, 480),
                "paidInstallments" to loan.paidInstallments.coerceIn(0, 480),
                "dueDay" to loan.dueDay.coerceIn(1, 31),
                "interestRateMonthly" to loan.interestRateMonthly.coerceAtLeast(0.0),
                "accountName" to loan.accountName.take(80),
                "notes" to loan.notes.take(500),
                "lastPaidMonthKey" to loan.lastPaidMonthKey.take(20)
            )
            col.document(loan.id).update(updates).await()
            loan
        } else {
            val docRef = col.document()
            val withId = loan.copy(id = docRef.id, authorName = loan.authorName.ifBlank { currentAuthorName() })
            docRef.set(withId.toFirestoreMap()).await()
            withId
        }

        // Sincroniza todas as parcelas mensais restantes na coleção `transactions`
        // para que apareçam automaticamente no Início mês a mês e contem no saldo.
        syncLoanScheduledTransactions(
            loan = savedLoan,
            startMonth = startMonth,
            startYear = startYear,
            sharedSpaceId = sharedSpaceId
        ).getOrThrow()

        savedLoan.id
    }

    suspend fun syncLoanScheduledTransactions(
        loan: LoanContract,
        startMonth: Int,
        startYear: Int,
        sharedSpaceId: String = ""
    ): Result<Unit> = runCatching {
        val uid = auth.currentUser?.uid ?: error("Usuário não autenticado.")
        if (loan.id.isBlank() || loan.installmentAmount <= 0.0) return@runCatching

        val txCol = rootDoc(uid, sharedSpaceId).collection("transactions")
        val existingSnap = runCatching {
            txCol.whereEqualTo("loanId", loan.id).get().await()
        }.getOrNull()
        val existingDocs = existingSnap?.documents.orEmpty()

        val total = loan.totalInstallments.coerceIn(1, 480)
        val paid = loan.paidInstallments.coerceIn(0, total)
        val startIdx = paid + 1

        // Descobre o mês-âncora da primeira parcela restante: se já existirem parcelas programadas,
        // preserva o calendário original em vez de empurrar todas para frente.
        val existingByIndex = existingDocs.associateBy { doc ->
            (doc.getLong("installmentIndex") ?: 0L).toInt()
        }
        val anchorDoc = existingByIndex[startIdx]
            ?: existingDocs
                .filter { ((it.getLong("installmentIndex") ?: 0L).toInt()) >= startIdx }
                .minByOrNull { (it.getLong("installmentIndex") ?: Int.MAX_VALUE.toLong()).toInt() }

        val (anchorMonth, anchorYear) = if (anchorDoc != null) {
            val anchorIdx = (anchorDoc.getLong("installmentIndex") ?: startIdx.toLong()).toInt()
            val anchorTs = anchorDoc.getLong("dateTimestamp") ?: System.currentTimeMillis()
            val cal = Calendar.getInstance().apply {
                timeInMillis = anchorTs
                add(Calendar.MONTH, startIdx - anchorIdx)
            }
            cal.get(Calendar.MONTH) to cal.get(Calendar.YEAR)
        } else {
            startMonth to startYear
        }

        val defaultAccount = if (sharedSpaceId.isNotBlank()) {
            BankAccountOption.CONTA_CASAL.label
        } else {
            InstallmentSeriesHelper.LOAN_DEFAULT_ACCOUNT
        }

        val desiredSchedule = InstallmentSeriesHelper.buildLoanScheduleTransactions(
            loan = loan,
            startMonth = anchorMonth,
            startYear = anchorYear,
            authorName = loan.authorName.ifBlank { currentAuthorName() },
            authorUid = uid,
            accountName = defaultAccount
        )

        val operations = mutableListOf<(com.google.firebase.firestore.WriteBatch) -> Unit>()

        desiredSchedule.forEach { scheduledTx ->
            val existingForIdx = existingByIndex[scheduledTx.installmentIndex]
            if (existingForIdx != null) {
                val resolvedAccount = if (loan.accountName.isNotBlank()) {
                    loan.accountName.take(80)
                } else {
                    existingForIdx.getString("accountName")?.takeIf { it.isNotBlank() } ?: scheduledTx.accountName
                }
                val updates = mapOf<String, Any>(
                    "title" to scheduledTx.title,
                    "amount" to scheduledTx.amount,
                    "category" to scheduledTx.category,
                    "dateTimestamp" to scheduledTx.dateTimestamp,
                    "installmentCount" to scheduledTx.installmentCount,
                    "accountName" to resolvedAccount,
                    "notes" to scheduledTx.notes,
                    "expenseNature" to ExpenseNature.DEBT.name
                )
                operations.add { batch -> batch.update(existingForIdx.reference, updates) }
            } else {
                val docRef = txCol.document(scheduledTx.id)
                operations.add { batch -> batch.set(docRef, scheduledTx.toFirestoreMap()) }
            }
        }

        // Remove eventuais parcelas acima do novo total (se o usuário reduziu a quantidade de parcelas)
        existingDocs.forEach { doc ->
            val idx = (doc.getLong("installmentIndex") ?: 0L).toInt()
            if (idx > total) {
                operations.add { batch -> batch.delete(doc.reference) }
            }
        }

        operations.chunked(400).forEach { chunk ->
            val batch = firestore.batch()
            chunk.forEach { op -> op(batch) }
            batch.commit().await()
        }
    }

    suspend fun updateLoanBasicFields(
        loanId: String,
        title: String,
        installmentAmount: Double,
        dueDay: Int? = null,
        sharedSpaceId: String = ""
    ): Result<Unit> = runCatching {
        val uid = auth.currentUser?.uid ?: error("Usuário não autenticado.")
        if (loanId.isBlank() || title.isBlank() || installmentAmount <= 0.0) return@runCatching
        val updates = mutableMapOf<String, Any>(
            "title" to title.take(150),
            "installmentAmount" to installmentAmount
        )
        if (dueDay != null) {
            updates["dueDay"] = dueDay.coerceIn(1, 31)
        }
        rootDoc(uid, sharedSpaceId)
            .collection("loans")
            .document(loanId)
            .update(updates)
            .await()
    }

    suspend fun payOrAmortizeLoanInstallment(
        loan: LoanContract,
        installmentsPaidNow: Int = 1,
        customPaidAmount: Double = loan.installmentAmount * installmentsPaidNow,
        monthKey: String,
        targetTimestamp: Long,
        isAmortization: Boolean = false,
        sharedSpaceId: String = ""
    ): Result<Unit> = runCatching {
        val uid = auth.currentUser?.uid ?: error("Usuário não autenticado.")
        val newPaidCount = (loan.paidInstallments + installmentsPaidNow).coerceAtMost(loan.totalInstallments)
        val remainingAfter = (loan.totalInstallments - newPaidCount).coerceAtLeast(0)

        val root = rootDoc(uid, sharedSpaceId)
        val loanRef = root.collection("loans").document(loan.id)
        val txCol = root.collection("transactions")
        val category = InstallmentSeriesHelper.categoryForLoan(loan)
        val defaultAccount = loan.accountName.ifBlank {
            if (sharedSpaceId.isNotBlank()) {
                BankAccountOption.CONTA_CASAL.label
            } else {
                InstallmentSeriesHelper.LOAN_DEFAULT_ACCOUNT
            }
        }

        val loanUpdates = mapOf<String, Any>(
            "paidInstallments" to newPaidCount,
            "lastPaidMonthKey" to (if (!isAmortization) monthKey else loan.lastPaidMonthKey).take(20)
        )

        val batch = firestore.batch()
        batch.update(loanRef, loanUpdates)

        if (!isAmortization) {
            val detId = InstallmentSeriesHelper.loanInstallmentTxId(loan.id, newPaidCount)
            val detRef = txCol.document(detId)
            val detSnap = runCatching { detRef.get().await() }.getOrNull()

            if (detSnap != null && detSnap.exists()) {
                batch.update(
                    detRef,
                    mapOf(
                        "title" to InstallmentSeriesHelper.buildInstallmentTitle(loan.title, newPaidCount, loan.totalInstallments),
                        "amount" to customPaidAmount,
                        "isPaid" to true,
                        "notes" to "${loan.loanType} • Parcela paga ✅ • Restam $remainingAfter parcelas"
                    )
                )
            } else {
                val tx = FinancialTransaction(
                    id = detId,
                    title = InstallmentSeriesHelper.buildInstallmentTitle(loan.title, newPaidCount, loan.totalInstallments),
                    amount = customPaidAmount,
                    type = TransactionType.EXPENSE.name,
                    category = category,
                    dateTimestamp = targetTimestamp,
                    paymentMethod = "Boleto / Débito",
                    accountName = defaultAccount,
                    notes = "${loan.loanType} • Parcela paga ✅ • Restam $remainingAfter parcelas",
                    createdByAi = false,
                    isRecurring = false,
                    installmentCount = loan.totalInstallments,
                    installmentIndex = newPaidCount,
                    expenseNature = ExpenseNature.DEBT.name,
                    loanId = loan.id,
                    isPaid = true,
                    authorName = currentAuthorName(),
                    authorUid = uid
                )
                batch.set(detRef, tx.toFirestoreMap())
            }
        } else {
            // Na amortização, remove as últimas parcelas futuras antecipadas e lança o valor com desconto neste mês
            val existingSnap = runCatching {
                txCol.whereEqualTo("loanId", loan.id).get().await()
            }.getOrNull()
            existingSnap?.documents.orEmpty()
                .filter { ((it.getLong("installmentIndex") ?: 0L).toInt()) > loan.paidInstallments }
                .sortedByDescending { (it.getLong("installmentIndex") ?: 0L).toInt() }
                .take(installmentsPaidNow)
                .forEach { tailDoc -> batch.delete(tailDoc.reference) }

            val amortDoc = txCol.document()
            val tx = FinancialTransaction(
                id = amortDoc.id,
                title = "${loan.title} - Amortização +${installmentsPaidNow}x ($newPaidCount/${loan.totalInstallments})".take(200),
                amount = customPaidAmount,
                type = TransactionType.EXPENSE.name,
                category = category,
                dateTimestamp = targetTimestamp,
                paymentMethod = "Boleto / Débito",
                accountName = defaultAccount,
                notes = "${loan.loanType} • Restam $remainingAfter parcelas",
                createdByAi = false,
                isRecurring = false,
                installmentCount = loan.totalInstallments,
                installmentIndex = newPaidCount,
                expenseNature = ExpenseNature.DEBT.name,
                loanId = loan.id,
                authorName = currentAuthorName(),
                authorUid = uid
            )
            batch.set(amortDoc, tx.toFirestoreMap())
        }

        batch.commit().await()
    }

    suspend fun deleteLoanContract(loanId: String, sharedSpaceId: String = ""): Result<Unit> = runCatching {
        val uid = auth.currentUser?.uid ?: error("Usuário não autenticado.")
        val root = rootDoc(uid, sharedSpaceId)
        val linkedSnap = runCatching {
            root.collection("transactions").whereEqualTo("loanId", loanId).get().await()
        }.getOrNull()

        val ops = mutableListOf<(com.google.firebase.firestore.WriteBatch) -> Unit>()
        ops.add { batch -> batch.delete(root.collection("loans").document(loanId)) }
        linkedSnap?.documents.orEmpty().forEach { doc ->
            ops.add { batch -> batch.delete(doc.reference) }
        }
        ops.chunked(400).forEach { chunk ->
            val batch = firestore.batch()
            chunk.forEach { op -> op(batch) }
            batch.commit().await()
        }
    }

    // --- Caixinhas / Metas de Economia ---

    fun observeSavingsGoals(userId: String, sharedSpaceId: String = ""): Flow<List<SavingsGoal>> = callbackFlow {
        val subscription = rootDoc(userId, sharedSpaceId)
            .collection("savingsGoals")
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snapshot?.documents?.mapNotNull { doc ->
                    val title = doc.getString("title") ?: return@mapNotNull null
                    val targetAmount = doc.getDouble("targetAmount") ?: 1000.0
                    val currentAmount = doc.getDouble("currentAmount") ?: 0.0
                    val deadlineNote = doc.getString("deadlineNote") ?: ""

                    SavingsGoal(
                        id = doc.id,
                        title = title,
                        targetAmount = targetAmount,
                        currentAmount = currentAmount,
                        deadlineNote = deadlineNote,
                        createdAt = doc.getLong("createdAt") ?: System.currentTimeMillis()
                    )
                } ?: emptyList()
                trySend(list)
            }
        awaitClose { subscription.remove() }
    }

    suspend fun saveSavingsGoal(goal: SavingsGoal, sharedSpaceId: String = ""): Result<Unit> = runCatching {
        val uid = auth.currentUser?.uid ?: error("Usuário não autenticado.")
        val col = rootDoc(uid, sharedSpaceId).collection("savingsGoals")
        val docRef = if (goal.id.isBlank()) col.document() else col.document(goal.id)
        val withId = goal.copy(id = docRef.id)
        docRef.set(withId.toFirestoreMap()).await()
    }

    suspend fun deleteSavingsGoal(goalId: String, sharedSpaceId: String = ""): Result<Unit> = runCatching {
        val uid = auth.currentUser?.uid ?: error("Usuário não autenticado.")
        rootDoc(uid, sharedSpaceId)
            .collection("savingsGoals")
            .document(goalId)
            .delete()
            .await()
    }

    // --- Cartões de Crédito Virtuais & Faturas ---

    fun observeCreditCards(userId: String, sharedSpaceId: String = ""): Flow<List<CreditCardItem>> = callbackFlow {
        val subscription = rootDoc(userId, sharedSpaceId)
            .collection("creditCards")
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snapshot?.documents?.mapNotNull { doc ->
                    val name = doc.getString("name") ?: return@mapNotNull null
                    val lastDigits = doc.getString("lastDigits") ?: ""
                    val limitTotal = doc.getDouble("limitTotal") ?: 3000.0
                    val closingDay = (doc.getLong("closingDay") ?: 25L).toInt().coerceIn(1, 31)
                    val dueDay = (doc.getLong("dueDay") ?: 5L).toInt().coerceIn(1, 31)
                    val currentInvoice = doc.getDouble("currentInvoice") ?: 0.0
                    val colorHex = doc.getLong("colorHex") ?: 0xFF8A05BEL
                    val authorName = doc.getString("authorName") ?: ""
                    val createdAt = doc.getLong("createdAt") ?: System.currentTimeMillis()

                    CreditCardItem(
                        id = doc.id,
                        name = name,
                        lastDigits = lastDigits,
                        limitTotal = limitTotal,
                        closingDay = closingDay,
                        dueDay = dueDay,
                        currentInvoice = currentInvoice,
                        colorHex = colorHex,
                        authorName = authorName,
                        createdAt = createdAt
                    )
                } ?: emptyList()
                trySend(list)
            }
        awaitClose { subscription.remove() }
    }

    suspend fun saveCreditCard(card: CreditCardItem, sharedSpaceId: String = ""): Result<Unit> = runCatching {
        val uid = auth.currentUser?.uid ?: error("Usuário não autenticado.")
        val col = rootDoc(uid, sharedSpaceId).collection("creditCards")
        if (card.id.isNotBlank()) {
            val updates = mapOf<String, Any>(
                "name" to card.name.take(100),
                "lastDigits" to card.lastDigits.take(10),
                "limitTotal" to card.limitTotal.coerceAtLeast(0.0),
                "closingDay" to card.closingDay.coerceIn(1, 31),
                "dueDay" to card.dueDay.coerceIn(1, 31),
                "currentInvoice" to card.currentInvoice.coerceAtLeast(0.0),
                "colorHex" to card.colorHex
            )
            col.document(card.id).update(updates).await()
        } else {
            val docRef = col.document()
            val withId = card.copy(id = docRef.id, authorName = card.authorName.ifBlank { currentAuthorName() })
            docRef.set(withId.toFirestoreMap()).await()
        }
    }

    suspend fun deleteCreditCard(cardId: String, sharedSpaceId: String = ""): Result<Unit> = runCatching {
        val uid = auth.currentUser?.uid ?: error("Usuário não autenticado.")
        rootDoc(uid, sharedSpaceId)
            .collection("creditCards")
            .document(cardId)
            .delete()
            .await()
    }

    suspend fun payCreditCardInvoice(
        card: CreditCardItem,
        amountToPay: Double,
        targetTimestamp: Long = System.currentTimeMillis(),
        sharedSpaceId: String = ""
    ): Result<Unit> = runCatching {
        val uid = auth.currentUser?.uid ?: error("Usuário não autenticado.")
        val batch = firestore.batch()
        val txDoc = rootDoc(uid, sharedSpaceId).collection("transactions").document()
        val cardDoc = rootDoc(uid, sharedSpaceId).collection("creditCards").document(card.id)
        val author = currentAuthorName()

        val tx = FinancialTransaction(
            id = txDoc.id,
            title = "Pagamento de Fatura - ${card.name} (•••• ${card.lastDigits.ifBlank { "0000" }})",
            amount = amountToPay,
            type = TransactionType.EXPENSE.name,
            category = TransactionCategory.RENEGOCIACAO.label,
            dateTimestamp = targetTimestamp,
            paymentMethod = "Boleto / Pix",
            accountName = card.name,
            notes = "Fatura paga via app • Limite liberado",
            createdByAi = false,
            isRecurring = false,
            installmentCount = 1,
            installmentIndex = 1,
            expenseNature = ExpenseNature.VARIABLE.name,
            authorName = author,
            authorUid = uid
        )

        // Mantém o saldo base do cartão inalterado porque o cálculo reativo da fatura
        // já deduz esta transação "Pagamento de Fatura" automaticamente no mês.
        batch.set(txDoc, tx.toFirestoreMap())
        batch.commit().await()
    }

    // --- Quem me deve / Valores A Receber ---

    fun observeReceivables(userId: String, sharedSpaceId: String = ""): Flow<List<ReceivableItem>> = callbackFlow {
        val subscription = rootDoc(userId, sharedSpaceId)
            .collection("receivables")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snapshot?.documents?.mapNotNull { doc ->
                    val personName = doc.getString("personName") ?: return@mapNotNull null
                    val description = doc.getString("description") ?: ""
                    val amount = doc.getDouble("amount") ?: 0.0
                    val dueDateNote = doc.getString("dueDateNote") ?: ""
                    val isReceived = doc.getBoolean("isReceived") ?: false

                    ReceivableItem(
                        id = doc.id,
                        personName = personName,
                        description = description,
                        amount = amount,
                        dueDateNote = dueDateNote,
                        isReceived = isReceived,
                        createdAt = doc.getLong("createdAt") ?: System.currentTimeMillis()
                    )
                } ?: emptyList()
                trySend(list)
            }
        awaitClose { subscription.remove() }
    }

    suspend fun saveReceivable(item: ReceivableItem, sharedSpaceId: String = ""): Result<Unit> = runCatching {
        val uid = auth.currentUser?.uid ?: error("Usuário não autenticado.")
        val col = rootDoc(uid, sharedSpaceId).collection("receivables")
        val docRef = if (item.id.isBlank()) col.document() else col.document(item.id)
        val withId = item.copy(id = docRef.id)
        docRef.set(withId.toFirestoreMap()).await()
    }

    suspend fun markReceivableAsPaid(item: ReceivableItem, targetTimestamp: Long, sharedSpaceId: String = ""): Result<Unit> = runCatching {
        val uid = auth.currentUser?.uid ?: error("Usuário não autenticado.")
        val updated = item.copy(isReceived = true)

        val batch = firestore.batch()
        val recDoc = rootDoc(uid, sharedSpaceId).collection("receivables").document(item.id)
        val txDoc = rootDoc(uid, sharedSpaceId).collection("transactions").document()

        val tx = FinancialTransaction(
            id = txDoc.id,
            title = "Recebido de ${item.personName} (${item.description})",
            amount = item.amount,
            type = TransactionType.INCOME.name,
            category = TransactionCategory.OUTROS.label,
            dateTimestamp = targetTimestamp,
            paymentMethod = "Pix",
            notes = "Reembolso / valor que ${item.personName} devia",
            createdByAi = false,
            authorName = currentAuthorName(),
            authorUid = uid
        )

        batch.set(recDoc, updated.toFirestoreMap())
        batch.set(txDoc, tx.toFirestoreMap())
        batch.commit().await()
    }

    suspend fun deleteReceivable(itemId: String, sharedSpaceId: String = ""): Result<Unit> = runCatching {
        val uid = auth.currentUser?.uid ?: error("Usuário não autenticado.")
        rootDoc(uid, sharedSpaceId)
            .collection("receivables")
            .document(itemId)
            .delete()
            .await()
    }

    // --- Lista de Compras Planejadas (Wishlist) ---

    fun observeWishlist(userId: String, sharedSpaceId: String = ""): Flow<List<WishlistItem>> = callbackFlow {
        val subscription = rootDoc(userId, sharedSpaceId)
            .collection("wishlist")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snapshot?.documents?.mapNotNull { doc ->
                    val title = doc.getString("title") ?: return@mapNotNull null
                    val totalPrice = doc.getDouble("totalPrice") ?: 0.0
                    val installments = (doc.getLong("installments") ?: 1L).toInt()
                    val priority = doc.getString("priority") ?: "Média"
                    val bestMonthHint = doc.getString("bestMonthHint") ?: ""

                    WishlistItem(
                        id = doc.id,
                        title = title,
                        totalPrice = totalPrice,
                        installments = installments,
                        priority = priority,
                        bestMonthHint = bestMonthHint,
                        createdAt = doc.getLong("createdAt") ?: System.currentTimeMillis()
                    )
                } ?: emptyList()
                trySend(list)
            }
        awaitClose { subscription.remove() }
    }

    suspend fun saveWishlistItem(item: WishlistItem, sharedSpaceId: String = ""): Result<Unit> = runCatching {
        val uid = auth.currentUser?.uid ?: error("Usuário não autenticado.")
        val col = rootDoc(uid, sharedSpaceId).collection("wishlist")
        val docRef = if (item.id.isBlank()) col.document() else col.document(item.id)
        val withId = item.copy(id = docRef.id)
        docRef.set(withId.toFirestoreMap()).await()
    }

    suspend fun deleteWishlistItem(itemId: String, sharedSpaceId: String = ""): Result<Unit> = runCatching {
        val uid = auth.currentUser?.uid ?: error("Usuário não autenticado.")
        rootDoc(uid, sharedSpaceId)
            .collection("wishlist")
            .document(itemId)
            .delete()
            .await()
    }

    // --- Chat Messages ---

    fun observeChatMessages(userId: String, sharedSpaceId: String = ""): Flow<List<ChatMessage>> = callbackFlow {
        val subscription = rootDoc(userId, sharedSpaceId)
            .collection("chatMessages")
            .orderBy("timestamp", Query.Direction.ASCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val messages = snapshot?.documents?.mapNotNull { doc ->
                    val role = doc.getString("role") ?: "model"
                    val content = doc.getString("content") ?: return@mapNotNull null
                    val timestamp = doc.getLong("timestamp") ?: System.currentTimeMillis()
                    ChatMessage(
                        id = doc.id,
                        role = role,
                        content = content,
                        timestamp = timestamp
                    )
                } ?: emptyList()
                trySend(messages)
            }
        awaitClose { subscription.remove() }
    }

    suspend fun saveChatMessage(message: ChatMessage, sharedSpaceId: String = ""): Result<Unit> = runCatching {
        val uid = auth.currentUser?.uid ?: error("Usuário não autenticado.")
        rootDoc(uid, sharedSpaceId)
            .collection("chatMessages")
            .add(message.toFirestoreMap())
            .await()
    }

    suspend fun clearChatHistory(sharedSpaceId: String = ""): Result<Unit> = runCatching {
        val uid = auth.currentUser?.uid ?: error("Usuário não autenticado.")
        val snapshot = rootDoc(uid, sharedSpaceId)
            .collection("chatMessages")
            .get()
            .await()
        val batch = firestore.batch()
        snapshot.documents.forEach { batch.delete(it.reference) }
        batch.commit().await()
    }

    // --- Configurações Financeiras Isoladas por Espaço (Pessoal vs. Casal) ---

    fun observeSpaceMonthlyBudget(userId: String, sharedSpaceId: String = ""): Flow<Double> = callbackFlow {
        val subscription = rootDoc(userId, sharedSpaceId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(0.0)
                    return@addSnapshotListener
                }
                val budget = snapshot?.getDouble("monthlyBudget") ?: 0.0
                trySend(budget)
            }
        awaitClose { subscription.remove() }
    }

    suspend fun updateSpaceMonthlyBudget(budget: Double, sharedSpaceId: String = ""): Result<Unit> = runCatching {
        val uid = auth.currentUser?.uid ?: error("Usuário não autenticado.")
        val data = mapOf(
            "monthlyBudget" to budget.coerceAtLeast(0.0),
            "updatedAt" to System.currentTimeMillis()
        )
        rootDoc(uid, sharedSpaceId)
            .set(data, SetOptions.merge())
            .await()
    }

    @Suppress("UNCHECKED_CAST")
    fun observeSpaceCategoryBudgets(userId: String, sharedSpaceId: String = ""): Flow<Map<String, Double>> = callbackFlow {
        val subscription = rootDoc(userId, sharedSpaceId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(emptyMap())
                    return@addSnapshotListener
                }
                val rawMap = snapshot?.get("categoryBudgets") as? Map<String, Any> ?: emptyMap()
                val parsed = rawMap.mapNotNull { (k, v) ->
                    val num = (v as? Number)?.toDouble() ?: return@mapNotNull null
                    k to num
                }.toMap()
                trySend(parsed)
            }
        awaitClose { subscription.remove() }
    }

    suspend fun updateSpaceCategoryBudget(
        categoryName: String,
        limit: Double,
        existing: Map<String, Double>,
        sharedSpaceId: String = ""
    ): Result<Unit> = runCatching {
        val uid = auth.currentUser?.uid ?: error("Usuário não autenticado.")
        val newMap = existing.toMutableMap().apply {
            if (limit <= 0.0) remove(categoryName) else put(categoryName, limit)
        }
        val data = mapOf(
            "categoryBudgets" to newMap,
            "updatedAt" to System.currentTimeMillis()
        )
        rootDoc(uid, sharedSpaceId)
            .set(data, SetOptions.merge())
            .await()
    }

    fun observeSpaceCustomLists(userId: String, sharedSpaceId: String = ""): Flow<Pair<List<String>, List<String>>> = callbackFlow {
        val subscription = rootDoc(userId, sharedSpaceId)
            .addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null) {
                    trySend(emptyList<String>() to emptyList())
                    return@addSnapshotListener
                }
                val accounts = (snapshot.get("customAccounts") as? List<*>)
                    ?.mapNotNull { it as? String }
                    ?.filter { it.isNotBlank() }
                    ?: emptyList()
                val categories = (snapshot.get("customCategories") as? List<*>)
                    ?.mapNotNull { it as? String }
                    ?.filter { it.isNotBlank() }
                    ?: emptyList()
                trySend(accounts to categories)
            }
        awaitClose { subscription.remove() }
    }

    suspend fun saveSpaceCustomAccounts(accounts: List<String>, sharedSpaceId: String = ""): Result<Unit> = runCatching {
        val uid = auth.currentUser?.uid ?: error("Usuário não autenticado.")
        val clean = accounts.map { it.trim() }.filter { it.isNotBlank() }.distinct().take(30)
        val data = mapOf(
            "customAccounts" to clean,
            "updatedAt" to System.currentTimeMillis()
        )
        rootDoc(uid, sharedSpaceId)
            .set(data, SetOptions.merge())
            .await()
    }

    suspend fun saveSpaceCustomCategories(categories: List<String>, sharedSpaceId: String = ""): Result<Unit> = runCatching {
        val uid = auth.currentUser?.uid ?: error("Usuário não autenticado.")
        val clean = categories.map { it.trim() }.filter { it.isNotBlank() }.distinct().take(30)
        val data = mapOf(
            "customCategories" to clean,
            "updatedAt" to System.currentTimeMillis()
        )
        rootDoc(uid, sharedSpaceId)
            .set(data, SetOptions.merge())
            .await()
    }

    // --- Regra de Divisão & Rendas do Casal sincronizadas em /sharedSpaces/{spaceId} ---

    fun observeCoupleSplitConfig(spaceId: String): Flow<CoupleSplitConfig> = callbackFlow {
        val cleanSpace = spaceId.trim().uppercase()
        if (cleanSpace.isBlank()) {
            trySend(CoupleSplitConfig())
            close()
            return@callbackFlow
        }
        val subscription = firestore.collection("sharedSpaces")
            .document(cleanSpace)
            .addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null) {
                    trySend(CoupleSplitConfig())
                    return@addSnapshotListener
                }
                val splitMode = snapshot.getString("splitMode") ?: CoupleSplitMode.FIFTY_FIFTY.name
                val ownerIncome = snapshot.getDouble("ownerIncome") ?: 0.0
                val partnerIncome = snapshot.getDouble("partnerIncome") ?: 0.0
                trySend(
                    CoupleSplitConfig(
                        splitMode = splitMode,
                        ownerIncome = ownerIncome,
                        partnerIncome = partnerIncome
                    )
                )
            }
        awaitClose { subscription.remove() }
    }

    suspend fun saveCoupleSplitConfig(spaceId: String, config: CoupleSplitConfig): Result<Unit> = runCatching {
        val cleanSpace = spaceId.trim().uppercase()
        require(cleanSpace.isNotBlank()) { "Espaço do casal inválido." }
        val data = mapOf(
            "splitMode" to config.splitMode.take(30),
            "ownerIncome" to config.ownerIncome.coerceAtLeast(0.0),
            "partnerIncome" to config.partnerIncome.coerceAtLeast(0.0),
            "updatedAt" to System.currentTimeMillis()
        )
        firestore.collection("sharedSpaces")
            .document(cleanSpace)
            .set(data, SetOptions.merge())
            .await()
    }
}
