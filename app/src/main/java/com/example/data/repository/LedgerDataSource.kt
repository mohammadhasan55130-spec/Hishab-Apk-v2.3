package com.example.data.repository

import android.content.SharedPreferences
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
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

interface LedgerDataSource {
    fun observePersonalTransactions(): Flow<List<PersonalTransaction>>
    fun observeMessMembers(): Flow<List<MessMember>>
    fun observeMessMeals(): Flow<List<MessMealEntry>>
    fun observeMessEntries(): Flow<List<MessLedgerEntry>>
    fun observeMealRates(): Flow<List<CloudMealRateSetting>>
    fun observeMealCycles(): Flow<List<CloudMealCycleDoc>>

    suspend fun ensureDefaultSelfMember(defaultName: String): Result<Unit>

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
        settledDateMillis: Long = 0L
    ): Result<Unit>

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
    ): Result<Unit>

    suspend fun markLoanSettled(
        txId: String,
        settled: Boolean = true,
        settledDateMillis: Long = if (settled) System.currentTimeMillis() else 0L
    ): Result<Unit>

    suspend fun deletePersonalTransaction(txId: String): Result<Unit>

    suspend fun addMessMember(name: String): Result<Unit>

    suspend fun updateMessMember(
        memberId: String,
        name: String,
        selfMember: Boolean,
        active: Boolean
    ): Result<Unit>

    suspend fun deleteMessMember(memberId: String): Result<Unit>

    suspend fun upsertMealEntry(
        memberId: String,
        monthKey: String,
        dateKey: String,
        breakfast: Double,
        lunch: Double,
        dinner: Double
    ): Result<Unit>

    suspend fun addMessEntry(
        monthKey: String,
        entryType: MessEntryType,
        title: String,
        memberId: String,
        amount: Double,
        dateMillis: Long,
        wallet: WalletType = WalletType.CASH
    ): Result<Unit>

    suspend fun updateMessEntry(
        entryId: String,
        monthKey: String,
        entryType: MessEntryType,
        title: String,
        memberId: String,
        amount: Double,
        dateMillis: Long,
        wallet: WalletType = WalletType.CASH
    ): Result<Unit>

    suspend fun deleteMessEntry(entryId: String): Result<Unit>

    suspend fun upsertMealRate(scope: String, targetKey: String, rate: Double?): Result<Unit>
    suspend fun upsertMealCycle(cycle: MealRateCycle): Result<Unit>
    suspend fun deleteMealCycle(cycleId: String): Result<Unit>
    suspend fun syncFromServer(): Result<Unit>
}

class FirestoreLedgerDataSource(
    private val repository: LedgerRepository,
    private val userId: String
) : LedgerDataSource {
    override fun observePersonalTransactions(): Flow<List<PersonalTransaction>> =
        repository.observePersonalTransactions(userId)

    override fun observeMessMembers(): Flow<List<MessMember>> =
        repository.observeMessMembers(userId)

    override fun observeMessMeals(): Flow<List<MessMealEntry>> =
        repository.observeMessMeals(userId)

    override fun observeMessEntries(): Flow<List<MessLedgerEntry>> =
        repository.observeMessEntries(userId)

    override fun observeMealRates(): Flow<List<CloudMealRateSetting>> =
        repository.observeMealRates(userId)

    override fun observeMealCycles(): Flow<List<CloudMealCycleDoc>> =
        repository.observeMealCycles(userId)

    override suspend fun ensureDefaultSelfMember(defaultName: String): Result<Unit> =
        repository.ensureDefaultSelfMember(userId, defaultName)

    override suspend fun addPersonalTransaction(
        type: TransactionType,
        category: TransactionCategory,
        amount: Double,
        note: String,
        monthKey: String,
        dateMillis: Long,
        wallet: WalletType,
        dueDateMillis: Long,
        loanSettled: Boolean,
        settledDateMillis: Long
    ): Result<Unit> = repository.addPersonalTransaction(
        type, category, amount, note, monthKey, dateMillis, wallet, dueDateMillis, loanSettled, settledDateMillis
    )

    override suspend fun updatePersonalTransaction(
        txId: String,
        type: TransactionType,
        category: TransactionCategory,
        amount: Double,
        note: String,
        monthKey: String,
        dateMillis: Long,
        wallet: WalletType,
        dueDateMillis: Long,
        loanSettled: Boolean,
        settledDateMillis: Long
    ): Result<Unit> = repository.updatePersonalTransaction(
        txId, type, category, amount, note, monthKey, dateMillis, wallet, dueDateMillis, loanSettled, settledDateMillis
    )

    override suspend fun markLoanSettled(txId: String, settled: Boolean, settledDateMillis: Long): Result<Unit> =
        repository.markLoanSettled(txId, settled, settledDateMillis)

    override suspend fun deletePersonalTransaction(txId: String): Result<Unit> =
        repository.deletePersonalTransaction(txId)

    override suspend fun addMessMember(name: String): Result<Unit> =
        repository.addMessMember(name)

    override suspend fun updateMessMember(
        memberId: String,
        name: String,
        selfMember: Boolean,
        active: Boolean
    ): Result<Unit> = repository.updateMessMember(memberId, name, selfMember, active)

    override suspend fun deleteMessMember(memberId: String): Result<Unit> =
        repository.deleteMessMember(memberId)

    override suspend fun upsertMealEntry(
        memberId: String,
        monthKey: String,
        dateKey: String,
        breakfast: Double,
        lunch: Double,
        dinner: Double
    ): Result<Unit> = repository.upsertMealEntry(memberId, monthKey, dateKey, breakfast, lunch, dinner)

    override suspend fun addMessEntry(
        monthKey: String,
        entryType: MessEntryType,
        title: String,
        memberId: String,
        amount: Double,
        dateMillis: Long,
        wallet: WalletType
    ): Result<Unit> = repository.addMessEntry(monthKey, entryType, title, memberId, amount, dateMillis, wallet)

    override suspend fun updateMessEntry(
        entryId: String,
        monthKey: String,
        entryType: MessEntryType,
        title: String,
        memberId: String,
        amount: Double,
        dateMillis: Long,
        wallet: WalletType
    ): Result<Unit> = repository.updateMessEntry(entryId, monthKey, entryType, title, memberId, amount, dateMillis, wallet)

    override suspend fun deleteMessEntry(entryId: String): Result<Unit> =
        repository.deleteMessEntry(entryId)

    override suspend fun upsertMealRate(scope: String, targetKey: String, rate: Double?): Result<Unit> =
        repository.upsertMealRateSetting(scope, targetKey, rate)

    override suspend fun upsertMealCycle(cycle: MealRateCycle): Result<Unit> =
        repository.upsertMealCycle(cycle)

    override suspend fun deleteMealCycle(cycleId: String): Result<Unit> =
        repository.deleteMealCycle(cycleId)

    override suspend fun syncFromServer(): Result<Unit> =
        repository.forceSyncFromServer(userId)
}

class GuestLedgerDataSource(
    private val prefs: SharedPreferences
) : LedgerDataSource {

    private val personalFlow = MutableStateFlow(loadPersonal())
    private val membersFlow = MutableStateFlow(loadMembers())
    private val mealsFlow = MutableStateFlow(loadMeals())
    private val messEntriesFlow = MutableStateFlow(loadMessEntries())
    private val mealRatesFlow = MutableStateFlow(loadMealRates())
    private val mealCyclesFlow = MutableStateFlow(loadMealCycles())

    override fun observePersonalTransactions(): Flow<List<PersonalTransaction>> = personalFlow.asStateFlow()
    override fun observeMessMembers(): Flow<List<MessMember>> = membersFlow.asStateFlow()
    override fun observeMessMeals(): Flow<List<MessMealEntry>> = mealsFlow.asStateFlow()
    override fun observeMessEntries(): Flow<List<MessLedgerEntry>> = messEntriesFlow.asStateFlow()
    override fun observeMealRates(): Flow<List<CloudMealRateSetting>> = mealRatesFlow.asStateFlow()
    override fun observeMealCycles(): Flow<List<CloudMealCycleDoc>> = mealCyclesFlow.asStateFlow()

    override suspend fun ensureDefaultSelfMember(defaultName: String): Result<Unit> {
        if (membersFlow.value.isEmpty()) {
            val safeName = defaultName.trim().take(40).ifEmpty { "Me" }
            val updated = listOf(
                MessMember(
                    id = "self",
                    userId = "guest",
                    name = safeName,
                    selfMember = true,
                    active = true
                )
            )
            saveMembers(updated)
        }
        return Result.success(Unit)
    }

    override suspend fun addPersonalTransaction(
        type: TransactionType,
        category: TransactionCategory,
        amount: Double,
        note: String,
        monthKey: String,
        dateMillis: Long,
        wallet: WalletType,
        dueDateMillis: Long,
        loanSettled: Boolean,
        settledDateMillis: Long
    ): Result<Unit> {
        val next = personalFlow.value + PersonalTransaction(
            id = newId(),
            userId = "guest",
            type = type.name,
            category = category.name,
            amount = amount,
            note = note.trim().take(140),
            monthKey = monthKey,
            dateMillis = dateMillis.coerceAtLeast(0L),
            wallet = wallet.name,
            dueDateMillis = dueDateMillis.coerceAtLeast(0L),
            loanSettled = loanSettled,
            settledDateMillis = settledDateMillis.coerceAtLeast(0L)
        )
        savePersonal(next)
        return Result.success(Unit)
    }

    override suspend fun updatePersonalTransaction(
        txId: String,
        type: TransactionType,
        category: TransactionCategory,
        amount: Double,
        note: String,
        monthKey: String,
        dateMillis: Long,
        wallet: WalletType,
        dueDateMillis: Long,
        loanSettled: Boolean,
        settledDateMillis: Long
    ): Result<Unit> {
        val next = personalFlow.value.map { tx ->
            if (tx.id == txId) {
                tx.copy(
                    type = type.name,
                    category = category.name,
                    amount = amount,
                    note = note.trim().take(140),
                    monthKey = monthKey,
                    dateMillis = dateMillis.coerceAtLeast(0L),
                    wallet = wallet.name,
                    dueDateMillis = dueDateMillis.coerceAtLeast(0L),
                    loanSettled = loanSettled,
                    settledDateMillis = settledDateMillis.coerceAtLeast(0L)
                )
            } else {
                tx
            }
        }
        savePersonal(next)
        return Result.success(Unit)
    }

    override suspend fun markLoanSettled(txId: String, settled: Boolean, settledDateMillis: Long): Result<Unit> {
        val next = personalFlow.value.map { tx ->
            if (tx.id == txId) {
                tx.copy(
                    loanSettled = settled,
                    settledDateMillis = if (settled) settledDateMillis.coerceAtLeast(0L) else 0L
                )
            } else {
                tx
            }
        }
        savePersonal(next)
        return Result.success(Unit)
    }

    override suspend fun deletePersonalTransaction(txId: String): Result<Unit> {
        savePersonal(personalFlow.value.filterNot { it.id == txId })
        return Result.success(Unit)
    }

    override suspend fun addMessMember(name: String): Result<Unit> {
        val trimmed = name.trim().take(40)
        if (trimmed.isEmpty()) return Result.failure(IllegalArgumentException("Name cannot be empty"))
        val next = membersFlow.value + MessMember(
            id = newId(),
            userId = "guest",
            name = trimmed,
            selfMember = false,
            active = true
        )
        saveMembers(next)
        return Result.success(Unit)
    }

    override suspend fun updateMessMember(
        memberId: String,
        name: String,
        selfMember: Boolean,
        active: Boolean
    ): Result<Unit> {
        val next = membersFlow.value.map { m ->
            if (m.id == memberId) {
                m.copy(name = name.trim().take(40), selfMember = selfMember, active = active)
            } else {
                m
            }
        }
        saveMembers(next)
        return Result.success(Unit)
    }

    override suspend fun deleteMessMember(memberId: String): Result<Unit> {
        saveMembers(membersFlow.value.filterNot { it.id == memberId })
        return Result.success(Unit)
    }

    override suspend fun upsertMealEntry(
        memberId: String,
        monthKey: String,
        dateKey: String,
        breakfast: Double,
        lunch: Double,
        dinner: Double
    ): Result<Unit> {
        val mealId = "${monthKey}_${dateKey}_${memberId}"
        val existing = mealsFlow.value.any { it.id == mealId }
        val entry = MessMealEntry(
            id = mealId,
            userId = "guest",
            memberId = memberId,
            monthKey = monthKey,
            dateKey = dateKey,
            breakfast = breakfast.coerceIn(0.0, 10.0),
            lunch = lunch.coerceIn(0.0, 10.0),
            dinner = dinner.coerceIn(0.0, 10.0)
        )
        val next = if (existing) {
            mealsFlow.value.map { if (it.id == mealId) entry else it }
        } else {
            mealsFlow.value + entry
        }
        saveMeals(next)
        return Result.success(Unit)
    }

    override suspend fun addMessEntry(
        monthKey: String,
        entryType: MessEntryType,
        title: String,
        memberId: String,
        amount: Double,
        dateMillis: Long,
        wallet: WalletType
    ): Result<Unit> {
        val next = messEntriesFlow.value + MessLedgerEntry(
            id = newId(),
            userId = "guest",
            monthKey = monthKey,
            entryType = entryType.name,
            title = title.trim().take(100),
            memberId = memberId,
            amount = amount,
            dateMillis = dateMillis.coerceAtLeast(0L),
            wallet = wallet.name
        )
        saveMessEntries(next)
        return Result.success(Unit)
    }

    override suspend fun updateMessEntry(
        entryId: String,
        monthKey: String,
        entryType: MessEntryType,
        title: String,
        memberId: String,
        amount: Double,
        dateMillis: Long,
        wallet: WalletType
    ): Result<Unit> {
        val next = messEntriesFlow.value.map { entry ->
            if (entry.id == entryId) {
                entry.copy(
                    monthKey = monthKey,
                    entryType = entryType.name,
                    title = title.trim().take(100),
                    memberId = memberId,
                    amount = amount,
                    dateMillis = dateMillis.coerceAtLeast(0L),
                    wallet = wallet.name
                )
            } else {
                entry
            }
        }
        saveMessEntries(next)
        return Result.success(Unit)
    }

    override suspend fun deleteMessEntry(entryId: String): Result<Unit> {
        saveMessEntries(messEntriesFlow.value.filterNot { it.id == entryId })
        return Result.success(Unit)
    }

    private fun newId(): String = UUID.randomUUID().toString().replace("-", "").take(20)

    private fun loadPersonal(): List<PersonalTransaction> {
        val raw = prefs.getString(KEY_PERSONAL, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                PersonalTransaction(
                    id = o.optString("id"),
                    userId = "guest",
                    type = o.optString("type", TransactionType.EXPENSE.name),
                    category = o.optString("category", TransactionCategory.OTHER.name),
                    amount = o.optDouble("amount", 0.0),
                    note = o.optString("note", ""),
                    monthKey = o.optString("monthKey", ""),
                    dateMillis = o.optLong("dateMillis", 0L),
                    wallet = o.optString("wallet", WalletType.CASH.name),
                    dueDateMillis = o.optLong("dueDateMillis", 0L),
                    loanSettled = o.optBoolean("loanSettled", false),
                    settledDateMillis = o.optLong("settledDateMillis", 0L)
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun savePersonal(list: List<PersonalTransaction>) {
        personalFlow.value = list
        val arr = JSONArray()
        list.forEach { tx ->
            arr.put(JSONObject().apply {
                put("id", tx.id)
                put("type", tx.type)
                put("category", tx.category)
                put("amount", tx.amount)
                put("note", tx.note)
                put("monthKey", tx.monthKey)
                put("dateMillis", tx.dateMillis)
                put("wallet", tx.wallet)
                put("dueDateMillis", tx.dueDateMillis)
                put("loanSettled", tx.loanSettled)
                put("settledDateMillis", tx.settledDateMillis)
            })
        }
        prefs.edit().putString(KEY_PERSONAL, arr.toString()).apply()
    }

    private fun loadMembers(): List<MessMember> {
        val raw = prefs.getString(KEY_MEMBERS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                MessMember(
                    id = o.optString("id"),
                    userId = "guest",
                    name = o.optString("name", "Me"),
                    selfMember = o.optBoolean("selfMember", false),
                    active = o.optBoolean("active", true)
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun saveMembers(list: List<MessMember>) {
        membersFlow.value = list
        val arr = JSONArray()
        list.forEach { m ->
            arr.put(JSONObject().apply {
                put("id", m.id)
                put("name", m.name)
                put("selfMember", m.selfMember)
                put("active", m.active)
            })
        }
        prefs.edit().putString(KEY_MEMBERS, arr.toString()).apply()
    }

    private fun loadMeals(): List<MessMealEntry> {
        val raw = prefs.getString(KEY_MEALS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                MessMealEntry(
                    id = o.optString("id"),
                    userId = "guest",
                    memberId = o.optString("memberId"),
                    monthKey = o.optString("monthKey"),
                    dateKey = o.optString("dateKey"),
                    breakfast = o.optDouble("breakfast", 0.0),
                    lunch = o.optDouble("lunch", 0.0),
                    dinner = o.optDouble("dinner", 0.0)
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun saveMeals(list: List<MessMealEntry>) {
        mealsFlow.value = list
        val arr = JSONArray()
        list.forEach { m ->
            arr.put(JSONObject().apply {
                put("id", m.id)
                put("memberId", m.memberId)
                put("monthKey", m.monthKey)
                put("dateKey", m.dateKey)
                put("breakfast", m.breakfast)
                put("lunch", m.lunch)
                put("dinner", m.dinner)
            })
        }
        prefs.edit().putString(KEY_MEALS, arr.toString()).apply()
    }

    private fun loadMessEntries(): List<MessLedgerEntry> {
        val raw = prefs.getString(KEY_MESS_ENTRIES, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                MessLedgerEntry(
                    id = o.optString("id"),
                    userId = "guest",
                    monthKey = o.optString("monthKey"),
                    entryType = o.optString("entryType", MessEntryType.BAZAR.name),
                    title = o.optString("title"),
                    memberId = o.optString("memberId"),
                    amount = o.optDouble("amount", 0.0),
                    dateMillis = o.optLong("dateMillis", 0L),
                    wallet = o.optString("wallet", WalletType.CASH.name)
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun saveMessEntries(list: List<MessLedgerEntry>) {
        messEntriesFlow.value = list
        val arr = JSONArray()
        list.forEach { e ->
            arr.put(JSONObject().apply {
                put("id", e.id)
                put("monthKey", e.monthKey)
                put("entryType", e.entryType)
                put("title", e.title)
                put("memberId", e.memberId)
                put("amount", e.amount)
                put("dateMillis", e.dateMillis)
                put("wallet", e.wallet)
            })
        }
        prefs.edit().putString(KEY_MESS_ENTRIES, arr.toString()).apply()
    }

    override suspend fun upsertMealRate(scope: String, targetKey: String, rate: Double?): Result<Unit> {
        val prefKey = if (scope == "MONTH") "$KEY_MEAL_RATE_PREFIX$targetKey" else "$KEY_DAILY_RATE_PREFIX$targetKey"
        if (rate == null || rate <= 0.0) {
            prefs.edit().remove(prefKey).apply()
        } else {
            prefs.edit().putString(prefKey, rate.toString()).apply()
        }
        mealRatesFlow.value = loadMealRates()
        return Result.success(Unit)
    }

    override suspend fun upsertMealCycle(cycle: MealRateCycle): Result<Unit> {
        val current = loadMealCycles().map {
            MealRateCycle(
                id = it.id,
                label = it.label,
                startDateKey = it.startDateKey,
                endDateKey = it.endDateKey,
                rate = it.rate.takeIf { r -> r > 0.0 }
            )
        }.toMutableList()
        val idx = current.indexOfFirst { it.id == cycle.id }
        if (idx >= 0) current[idx] = cycle else current.add(cycle)
        saveMealCycles(current)
        return Result.success(Unit)
    }

    override suspend fun deleteMealCycle(cycleId: String): Result<Unit> {
        val next = loadMealCycles().map {
            MealRateCycle(
                id = it.id,
                label = it.label,
                startDateKey = it.startDateKey,
                endDateKey = it.endDateKey,
                rate = it.rate.takeIf { r -> r > 0.0 }
            )
        }.filterNot { it.id == cycleId }
        saveMealCycles(next)
        return Result.success(Unit)
    }

    override suspend fun syncFromServer(): Result<Unit> = Result.success(Unit)

    private fun loadMealRates(): List<CloudMealRateSetting> {
        val result = mutableListOf<CloudMealRateSetting>()
        prefs.all.forEach { (key, value) ->
            when {
                key.startsWith(KEY_MEAL_RATE_PREFIX) -> {
                    val target = key.removePrefix(KEY_MEAL_RATE_PREFIX)
                    val parsed = (value as? String)?.toDoubleOrNull()
                    if (parsed != null && parsed > 0.0) {
                        result.add(
                            CloudMealRateSetting(
                                id = "month_$target",
                                userId = "guest",
                                scope = "MONTH",
                                targetKey = target,
                                rate = parsed
                            )
                        )
                    }
                }
                key.startsWith(KEY_DAILY_RATE_PREFIX) -> {
                    val target = key.removePrefix(KEY_DAILY_RATE_PREFIX)
                    val parsed = (value as? String)?.toDoubleOrNull()
                    if (parsed != null && parsed > 0.0) {
                        result.add(
                            CloudMealRateSetting(
                                id = "day_$target",
                                userId = "guest",
                                scope = "DAY",
                                targetKey = target,
                                rate = parsed
                            )
                        )
                    }
                }
            }
        }
        return result
    }

    private fun loadMealCycles(): List<CloudMealCycleDoc> {
        val raw = prefs.getString(KEY_MEAL_CYCLES, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.getJSONObject(i)
                val id = o.optString("id")
                val start = o.optString("startDateKey")
                val end = o.optString("endDateKey")
                if (id.isBlank() || start.isBlank() || end.isBlank()) {
                    null
                } else {
                    val rate = if (o.isNull("rate")) 0.0 else o.optDouble("rate", 0.0).takeIf { !it.isNaN() && it >= 0.0 } ?: 0.0
                    CloudMealCycleDoc(
                        id = id,
                        userId = "guest",
                        label = o.optString("label", ""),
                        startDateKey = start,
                        endDateKey = end,
                        rate = rate
                    )
                }
            }.sortedBy { it.startDateKey }
        }.getOrDefault(emptyList())
    }

    private fun saveMealCycles(cycles: List<MealRateCycle>) {
        val sorted = cycles.sortedBy { it.startDateKey }
        val arr = JSONArray()
        sorted.forEach { cycle ->
            arr.put(
                JSONObject().apply {
                    put("id", cycle.id)
                    put("label", cycle.label)
                    put("startDateKey", cycle.startDateKey)
                    put("endDateKey", cycle.endDateKey)
                    if (cycle.rate != null) {
                        put("rate", cycle.rate)
                    } else {
                        put("rate", JSONObject.NULL)
                    }
                }
            )
        }
        prefs.edit().putString(KEY_MEAL_CYCLES, arr.toString()).apply()
        mealCyclesFlow.value = loadMealCycles()
    }

    fun snapshotForSync(): Triple<List<PersonalTransaction>, List<MessMealEntry>, List<MessLedgerEntry>> {
        return Triple(loadPersonal(), loadMeals(), loadMessEntries())
    }

    fun snapshotLocalRatesAndCycles(): Pair<List<CloudMealRateSetting>, List<MealRateCycle>> {
        val rates = loadMealRates()
        val cycles = loadMealCycles().map {
            MealRateCycle(
                id = it.id,
                label = it.label,
                startDateKey = it.startDateKey,
                endDateKey = it.endDateKey,
                rate = it.rate.takeIf { r -> r > 0.0 }
            )
        }
        return rates to cycles
    }

    fun clearSyncedEntries() {
        personalFlow.value = emptyList()
        mealsFlow.value = emptyList()
        messEntriesFlow.value = emptyList()
        prefs.edit()
            .remove(KEY_PERSONAL)
            .remove(KEY_MEALS)
            .remove(KEY_MESS_ENTRIES)
            .apply()
    }

    private companion object {
        const val KEY_PERSONAL = "guest_personal_txs"
        const val KEY_MEMBERS = "guest_mess_members"
        const val KEY_MEALS = "guest_mess_meals"
        const val KEY_MESS_ENTRIES = "guest_mess_entries"
        const val KEY_MEAL_RATE_PREFIX = "messkhata_meal_rate_"
        const val KEY_DAILY_RATE_PREFIX = "messkhata_daily_rate_"
        const val KEY_MEAL_CYCLES = "messkhata_meal_cycles"
    }
}

object GuestToCloudSync {
    suspend fun syncPendingGuestData(
        prefs: SharedPreferences,
        repository: LedgerRepository,
        defaultMemberName: String
    ): Int {
        val uid = Firebase.auth.currentUser?.uid ?: return 0
        val guestSource = GuestLedgerDataSource(prefs)
        val (personalList, mealList, messList) = guestSource.snapshotForSync()
        val ratesMigratedKey = "rates_migrated_$uid"
        val shouldMigrateRates = !prefs.getBoolean(ratesMigratedKey, false)
        val (localRates, localCycles) = if (shouldMigrateRates) {
            guestSource.snapshotLocalRatesAndCycles()
        } else {
            emptyList<CloudMealRateSetting>() to emptyList()
        }

        if (personalList.isEmpty() && mealList.isEmpty() && messList.isEmpty() && localRates.isEmpty() && localCycles.isEmpty()) {
            return 0
        }

        val syncedCount = coroutineScope {
            val jobs = mutableListOf<kotlinx.coroutines.Deferred<Boolean>>()
            jobs += async {
                repository.ensureDefaultSelfMember(uid, defaultMemberName).isSuccess
            }
            personalList.forEach { tx ->
                if (tx.amount > 0.0) {
                    jobs += async {
                        repository.addPersonalTransaction(
                            type = tx.transactionType,
                            category = tx.transactionCategory,
                            amount = tx.amount,
                            note = tx.note,
                            monthKey = tx.monthKey,
                            dateMillis = tx.dateMillis,
                            wallet = tx.walletType,
                            dueDateMillis = tx.dueDateMillis,
                            loanSettled = tx.loanSettled,
                            settledDateMillis = tx.settledDateMillis,
                            documentId = tx.id.takeIf { it.isNotBlank() }?.let { "guest_$it" }
                        ).isSuccess
                    }
                }
            }
            mealList.forEach { meal ->
                jobs += async {
                    repository.upsertMealEntry(
                        memberId = meal.memberId.ifBlank { "self" },
                        monthKey = meal.monthKey,
                        dateKey = meal.dateKey,
                        breakfast = meal.breakfast,
                        lunch = meal.lunch,
                        dinner = meal.dinner
                    ).isSuccess
                }
            }
            messList.forEach { entry ->
                if (entry.amount > 0.0 && entry.title.isNotBlank()) {
                    jobs += async {
                        repository.addMessEntry(
                            monthKey = entry.monthKey,
                            entryType = entry.messType,
                            title = entry.title,
                            memberId = entry.memberId.ifBlank { "self" },
                            amount = entry.amount,
                            dateMillis = entry.dateMillis,
                            wallet = entry.walletType,
                            documentId = entry.id.takeIf { it.isNotBlank() }?.let { "guest_$it" }
                        ).isSuccess
                    }
                }
            }
            localRates.forEach { rateDoc ->
                jobs += async {
                    repository.upsertMealRateSetting(
                        scope = rateDoc.scope,
                        targetKey = rateDoc.targetKey,
                        rate = rateDoc.rate
                    ).isSuccess
                }
            }
            localCycles.forEach { cycle ->
                jobs += async {
                    repository.upsertMealCycle(cycle).isSuccess
                }
            }
            jobs.awaitAll().count { it }
        }
        if (syncedCount > 0) {
            if (personalList.isNotEmpty() || mealList.isNotEmpty() || messList.isNotEmpty()) {
                guestSource.clearSyncedEntries()
            }
            if (shouldMigrateRates) {
                prefs.edit().putBoolean(ratesMigratedKey, true).apply()
            }
        }
        return syncedCount
    }
}
