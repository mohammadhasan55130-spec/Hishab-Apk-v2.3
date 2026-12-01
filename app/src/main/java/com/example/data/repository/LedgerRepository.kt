package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.AppReleaseInfo
import com.example.data.model.CloudMealCycleDoc
import com.example.data.model.CloudMealRateSetting
import com.example.data.model.MealRateCycle
import com.example.data.model.MessEntryType
import com.example.data.model.MessLedgerEntry
import com.example.data.model.MessMealEntry
import com.example.data.model.MessMember
import com.example.data.model.PersonalTransaction
import com.example.data.model.TransactionCategory
import com.example.data.model.TransactionType
import com.example.data.model.WalletType
import com.google.android.gms.tasks.Task
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

class LedgerRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    private suspend fun Task<Void>.awaitQueuedWrite(op: OperationType, docPath: String) {
        addOnFailureListener { e ->
            handleFirestoreError(e, op, docPath)
        }
        // When online, wait briefly for server ACK (catches permission/validation errors immediately).
        // When offline, Firestore persists the mutation locally in <5ms and auto-syncs when online.
        withTimeoutOrNull(450L) {
            this@awaitQueuedWrite.await()
        }
    }

    private suspend fun docExistsOfflineFriendly(docRef: DocumentReference): Boolean {
        val cachedExists = runCatching { docRef.get(Source.CACHE).await().exists() }.getOrDefault(false)
        if (cachedExists) return true
        return withTimeoutOrNull(650L) {
            runCatching { docRef.get(Source.DEFAULT).await().exists() }.getOrDefault(false)
        } ?: false
    }

    fun observePersonalTransactions(userId: String): Flow<List<PersonalTransaction>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank." }
        val path = "users/$userId/personal_transactions"
        emitAll(
            userDoc(userId).collection("personal_transactions")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        PersonalTransaction::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    logStreamErrorIfActive(error, userId, path)
                    throw error
                }
        )
    }

    fun observeMessMembers(userId: String): Flow<List<MessMember>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank." }
        val path = "users/$userId/mess_members"
        emitAll(
            userDoc(userId).collection("mess_members")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        MessMember::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    logStreamErrorIfActive(error, userId, path)
                    throw error
                }
        )
    }

    fun observeMessMeals(userId: String): Flow<List<MessMealEntry>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank." }
        val path = "users/$userId/mess_meals"
        emitAll(
            userDoc(userId).collection("mess_meals")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        MessMealEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    logStreamErrorIfActive(error, userId, path)
                    throw error
                }
        )
    }

    fun observeMessEntries(userId: String): Flow<List<MessLedgerEntry>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank." }
        val path = "users/$userId/mess_entries"
        emitAll(
            userDoc(userId).collection("mess_entries")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        MessLedgerEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    logStreamErrorIfActive(error, userId, path)
                    throw error
                }
        )
    }

    fun observeMealRates(userId: String): Flow<List<CloudMealRateSetting>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank." }
        val path = "users/$userId/meal_rates"
        emitAll(
            userDoc(userId).collection("meal_rates")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CloudMealRateSetting::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    logStreamErrorIfActive(error, userId, path)
                    throw error
                }
        )
    }

    fun observeMealCycles(userId: String): Flow<List<CloudMealCycleDoc>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank." }
        val path = "users/$userId/meal_cycles"
        emitAll(
            userDoc(userId).collection("meal_cycles")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CloudMealCycleDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    logStreamErrorIfActive(error, userId, path)
                    throw error
                }
        )
    }

    private fun logStreamErrorIfActive(error: Throwable, userId: String, path: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == userId) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
        }
    }

    suspend fun ensureDefaultSelfMember(userId: String, defaultName: String): Result<Unit> {
        val docPath = "users/$userId/mess_members/self"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
            val collectionRef = userDoc(uid).collection("mess_members")
            val cachedDocs = runCatching { collectionRef.limit(1).get(Source.CACHE).await() }.getOrNull()
            if (cachedDocs != null && !cachedDocs.isEmpty) {
                return Result.success(Unit)
            }
            val serverDocs = withTimeoutOrNull(750L) {
                runCatching { collectionRef.limit(1).get(Source.DEFAULT).await() }.getOrNull()
            }
            if (serverDocs == null || serverDocs.isEmpty) {
                val safeName = defaultName.trim().take(40).ifEmpty { "Me" }
                val payload = mapOf(
                    "userId" to uid,
                    "name" to safeName,
                    "selfMember" to true,
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                collectionRef.document("self").set(payload).awaitQueuedWrite(OperationType.CREATE, docPath)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addPersonalTransaction(
        type: TransactionType,
        category: TransactionCategory,
        amount: Double,
        note: String,
        monthKey: String,
        dateMillis: Long,
        wallet: WalletType = WalletType.CASH,
        dueDateMillis: Long = 0L,
        loanSettled: Boolean = false,
        settledDateMillis: Long = 0L,
        documentId: String? = null
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/personal_transactions"
        return try {
            val uid = requireUserId()
            require(amount > 0.0 && amount <= 10_000_000.0) { "Amount must be between 0 and 10,000,000" }
            val trimmedNote = note.trim().take(140)
            val col = userDoc(uid).collection("personal_transactions")
            val docRef = if (!documentId.isNullOrBlank()) col.document(documentId) else col.document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "type" to type.name,
                "category" to category.name,
                "amount" to amount,
                "note" to trimmedNote,
                "monthKey" to monthKey,
                "dateMillis" to dateMillis.coerceAtLeast(0L),
                "wallet" to wallet.name,
                "dueDateMillis" to dueDateMillis.coerceAtLeast(0L),
                "loanSettled" to loanSettled,
                "settledDateMillis" to settledDateMillis.coerceAtLeast(0L),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).awaitQueuedWrite(OperationType.CREATE, docPath)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updatePersonalTransaction(
        txId: String,
        type: TransactionType,
        category: TransactionCategory,
        amount: Double,
        note: String,
        monthKey: String,
        dateMillis: Long,
        wallet: WalletType = WalletType.CASH,
        dueDateMillis: Long = 0L,
        loanSettled: Boolean = false,
        settledDateMillis: Long = 0L
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/personal_transactions/$txId"
        return try {
            val uid = requireUserId()
            require(txId.isNotBlank()) { "Transaction ID must not be blank" }
            require(amount > 0.0 && amount <= 10_000_000.0) { "Amount must be between 0 and 10,000,000" }
            val trimmedNote = note.trim().take(140)
            val docRef = userDoc(uid).collection("personal_transactions").document(txId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "type" to type.name,
                    "category" to category.name,
                    "amount" to amount,
                    "note" to trimmedNote,
                    "monthKey" to monthKey,
                    "dateMillis" to dateMillis.coerceAtLeast(0L),
                    "wallet" to wallet.name,
                    "dueDateMillis" to dueDateMillis.coerceAtLeast(0L),
                    "loanSettled" to loanSettled,
                    "settledDateMillis" to settledDateMillis.coerceAtLeast(0L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).awaitQueuedWrite(OperationType.UPDATE, docPath)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun markLoanSettled(
        txId: String,
        settled: Boolean = true,
        settledDateMillis: Long = if (settled) System.currentTimeMillis() else 0L
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/personal_transactions/$txId"
        return try {
            val uid = requireUserId()
            require(txId.isNotBlank()) { "Transaction ID must not be blank" }
            val docRef = userDoc(uid).collection("personal_transactions").document(txId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "loanSettled" to settled,
                    "settledDateMillis" to settledDateMillis.coerceAtLeast(0L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).awaitQueuedWrite(OperationType.UPDATE, docPath)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deletePersonalTransaction(txId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/personal_transactions/$txId"
        return try {
            val uid = requireUserId()
            require(txId.isNotBlank()) { "Transaction ID must not be blank" }
            val docRef = userDoc(uid).collection("personal_transactions").document(txId)
            docPath = docRef.path
            docRef.delete().awaitQueuedWrite(OperationType.DELETE, docPath)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addMessMember(name: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/mess_members"
        return try {
            val uid = requireUserId()
            val trimmed = name.trim()
            require(trimmed.isNotEmpty() && trimmed.length <= 40) { "Member name must be 1 to 40 characters" }
            val docRef = userDoc(uid).collection("mess_members").document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "name" to trimmed,
                    "selfMember" to false,
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).awaitQueuedWrite(OperationType.CREATE, docPath)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateMessMember(memberId: String, name: String, selfMember: Boolean, active: Boolean): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/mess_members/$memberId"
        return try {
            val uid = requireUserId()
            val trimmed = name.trim()
            require(memberId.isNotBlank()) { "Member ID must not be blank" }
            require(trimmed.isNotEmpty() && trimmed.length <= 40) { "Member name must be 1 to 40 characters" }
            val docRef = userDoc(uid).collection("mess_members").document(memberId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "name" to trimmed,
                    "selfMember" to selfMember,
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).awaitQueuedWrite(OperationType.UPDATE, docPath)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteMessMember(memberId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/mess_members/$memberId"
        return try {
            val uid = requireUserId()
            require(memberId.isNotBlank()) { "Member ID must not be blank" }
            val docRef = userDoc(uid).collection("mess_members").document(memberId)
            docPath = docRef.path
            docRef.delete().awaitQueuedWrite(OperationType.DELETE, docPath)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun upsertMealEntry(
        memberId: String,
        monthKey: String,
        dateKey: String,
        breakfast: Double,
        lunch: Double,
        dinner: Double
    ): Result<Unit> {
        val mealDocId = "${monthKey}_${dateKey}_${memberId}"
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/mess_meals/$mealDocId"
        return try {
            val uid = requireUserId()
            require(memberId.isNotBlank() && mealDocId.length <= 128) { "Invalid meal member ID" }
            val safeBreakfast = breakfast.coerceIn(0.0, 10.0)
            val safeLunch = lunch.coerceIn(0.0, 10.0)
            val safeDinner = dinner.coerceIn(0.0, 10.0)
            val docRef = userDoc(uid).collection("mess_meals").document(mealDocId)
            docPath = docRef.path

            val exists = docExistsOfflineFriendly(docRef)

            if (exists) {
                docRef.update(
                    mapOf(
                        "breakfast" to safeBreakfast,
                        "lunch" to safeLunch,
                        "dinner" to safeDinner,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).awaitQueuedWrite(OperationType.UPDATE, docPath)
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "memberId" to memberId,
                        "monthKey" to monthKey,
                        "dateKey" to dateKey,
                        "breakfast" to safeBreakfast,
                        "lunch" to safeLunch,
                        "dinner" to safeDinner,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).awaitQueuedWrite(OperationType.CREATE, docPath)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addMessEntry(
        monthKey: String,
        entryType: MessEntryType,
        title: String,
        memberId: String,
        amount: Double,
        dateMillis: Long,
        wallet: WalletType = WalletType.CASH,
        documentId: String? = null
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/mess_entries"
        return try {
            val uid = requireUserId()
            val trimmedTitle = title.trim().take(100)
            require(trimmedTitle.isNotEmpty()) { "Title must not be empty" }
            require(memberId.isNotBlank()) { "Member must be selected" }
            require(amount > 0.0 && amount <= 10_000_000.0) { "Amount must be between 0 and 10,000,000" }
            val col = userDoc(uid).collection("mess_entries")
            val docRef = if (!documentId.isNullOrBlank()) col.document(documentId) else col.document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "monthKey" to monthKey,
                    "entryType" to entryType.name,
                    "title" to trimmedTitle,
                    "memberId" to memberId,
                    "amount" to amount,
                    "dateMillis" to dateMillis.coerceAtLeast(0L),
                    "wallet" to wallet.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).awaitQueuedWrite(OperationType.CREATE, docPath)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateMessEntry(
        entryId: String,
        monthKey: String,
        entryType: MessEntryType,
        title: String,
        memberId: String,
        amount: Double,
        dateMillis: Long,
        wallet: WalletType = WalletType.CASH
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/mess_entries/$entryId"
        return try {
            val uid = requireUserId()
            require(entryId.isNotBlank()) { "Entry ID must not be blank" }
            val trimmedTitle = title.trim().take(100)
            require(trimmedTitle.isNotEmpty()) { "Title must not be empty" }
            require(memberId.isNotBlank()) { "Member must be selected" }
            require(amount > 0.0 && amount <= 10_000_000.0) { "Amount must be between 0 and 10,000,000" }
            val docRef = userDoc(uid).collection("mess_entries").document(entryId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "monthKey" to monthKey,
                    "entryType" to entryType.name,
                    "title" to trimmedTitle,
                    "memberId" to memberId,
                    "amount" to amount,
                    "dateMillis" to dateMillis.coerceAtLeast(0L),
                    "wallet" to wallet.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).awaitQueuedWrite(OperationType.UPDATE, docPath)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteMessEntry(entryId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/mess_entries/$entryId"
        return try {
            val uid = requireUserId()
            require(entryId.isNotBlank()) { "Entry ID must not be blank" }
            val docRef = userDoc(uid).collection("mess_entries").document(entryId)
            docPath = docRef.path
            docRef.delete().awaitQueuedWrite(OperationType.DELETE, docPath)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun upsertMealRateSetting(
        scope: String,
        targetKey: String,
        rate: Double?
    ): Result<Unit> {
        val rateId = "${scope.lowercase()}_$targetKey"
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/meal_rates/$rateId"
        return try {
            val uid = requireUserId()
            val docRef = userDoc(uid).collection("meal_rates").document(rateId)
            docPath = docRef.path
            if (rate == null || rate <= 0.0) {
                docRef.delete().awaitQueuedWrite(OperationType.DELETE, docPath)
                return Result.success(Unit)
            }
            val safeRate = rate.coerceIn(0.01, 100_000.0)
            val exists = docExistsOfflineFriendly(docRef)
            if (exists) {
                docRef.update(
                    mapOf(
                        "scope" to scope,
                        "targetKey" to targetKey,
                        "rate" to safeRate,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).awaitQueuedWrite(OperationType.UPDATE, docPath)
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "scope" to scope,
                        "targetKey" to targetKey,
                        "rate" to safeRate,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).awaitQueuedWrite(OperationType.CREATE, docPath)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun upsertMealCycle(cycle: MealRateCycle): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/meal_cycles/${cycle.id}"
        return try {
            val uid = requireUserId()
            require(cycle.id.isNotBlank()) { "Cycle ID must not be blank" }
            val docRef = userDoc(uid).collection("meal_cycles").document(cycle.id)
            docPath = docRef.path
            val safeLabel = cycle.label.trim().take(40)
            val safeRate = (cycle.rate ?: 0.0).coerceIn(0.0, 100_000.0)
            val exists = docExistsOfflineFriendly(docRef)
            if (exists) {
                docRef.update(
                    mapOf(
                        "label" to safeLabel,
                        "startDateKey" to cycle.startDateKey,
                        "endDateKey" to cycle.endDateKey,
                        "rate" to safeRate,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).awaitQueuedWrite(OperationType.UPDATE, docPath)
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "label" to safeLabel,
                        "startDateKey" to cycle.startDateKey,
                        "endDateKey" to cycle.endDateKey,
                        "rate" to safeRate,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).awaitQueuedWrite(OperationType.CREATE, docPath)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteMealCycle(cycleId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/meal_cycles/$cycleId"
        return try {
            val uid = requireUserId()
            require(cycleId.isNotBlank()) { "Cycle ID must not be blank" }
            val docRef = userDoc(uid).collection("meal_cycles").document(cycleId)
            docPath = docRef.path
            docRef.delete().awaitQueuedWrite(OperationType.DELETE, docPath)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun forceSyncFromServer(userId: String): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed" }
            val root = userDoc(uid)
            val synced = withTimeoutOrNull(4500L) {
                coroutineScope {
                    listOf(
                        "personal_transactions",
                        "mess_members",
                        "mess_meals",
                        "mess_entries",
                        "meal_rates",
                        "meal_cycles"
                    ).map { col ->
                        async { root.collection(col).get(Source.SERVER).await() }
                    }.awaitAll()
                }
                true
            }
            if (synced == true) {
                Result.success(Unit)
            } else {
                Result.failure(IllegalStateException("Offline: local data is safe and will auto-sync online."))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, docPath)
            Result.failure(e)
        }
    }

    suspend fun fetchLatestAppRelease(): AppReleaseInfo? {
        return try {
            val snap = withTimeoutOrNull(4500L) {
                db.collection("app_config").document("latest_release").get(Source.SERVER).await()
            } ?: return null
            if (!snap.exists()) {
                return AppReleaseInfo(latestVersionCode = 0)
            }
            AppReleaseInfo(
                latestVersionCode = (snap.getLong("latestVersionCode") ?: 0L).toInt(),
                latestVersionName = snap.getString("latestVersionName") ?: "",
                updateUrl = snap.getString("updateUrl") ?: "",
                releaseNotesBn = snap.getString("releaseNotesBn") ?: "",
                releaseNotesEn = snap.getString("releaseNotesEn") ?: "",
                mandatory = snap.getBoolean("mandatory") ?: false
            )
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    suspend fun saveUpdateSourceConfig(githubRepo: String, jsonUrl: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/app_settings/update_config"
        return try {
            val uid = requireUserId()
            val docRef = userDoc(uid).collection("app_settings").document("update_config")
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "githubRepo" to githubRepo.trim().take(120),
                    "jsonUrl" to jsonUrl.trim().take(300),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).awaitQueuedWrite(OperationType.WRITE, docPath)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun fetchUpdateSourceConfig(): Pair<String, String>? {
        return try {
            val uid = auth.currentUser?.uid ?: return null
            val docRef = userDoc(uid).collection("app_settings").document("update_config")
            val snap = withTimeoutOrNull(2500L) {
                docRef.get(Source.DEFAULT).await()
            } ?: return null
            if (!snap.exists()) return null
            val repo = snap.getString("githubRepo") ?: ""
            val url = snap.getString("jsonUrl") ?: ""
            repo to url
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }
}
