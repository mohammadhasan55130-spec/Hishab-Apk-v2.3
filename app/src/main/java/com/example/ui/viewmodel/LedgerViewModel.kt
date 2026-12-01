package com.example.ui.viewmodel

import android.content.SharedPreferences
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.localization.AppLanguage
import com.example.data.localization.AppStrings
import com.example.data.localization.LedgerFormatter
import com.example.data.model.AppThemeMode
import com.example.data.model.BkashSummary
import com.example.data.model.CategoryBreakdownItem
import com.example.data.model.DashboardData
import com.example.data.model.MealCycleSummary
import com.example.data.model.MealRateCycle
import com.example.data.model.MemberSettlement
import com.example.data.model.MessEntryType
import com.example.data.model.MessLedgerEntry
import com.example.data.model.MessMealEntry
import com.example.data.model.MessMember
import com.example.data.model.MessSummary
import com.example.data.model.MonthlyRollup
import com.example.data.model.PersonalTransaction
import com.example.data.model.RecentActivityItem
import com.example.data.model.TransactionCategory
import com.example.data.model.TransactionType
import com.example.data.model.UiState
import com.example.data.model.WalletType
import com.example.data.model.YearlySummary
import com.example.data.repository.LedgerDataSource
import com.example.notifications.ReminderScheduler
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID

class LedgerViewModel(
    private val dataSource: LedgerDataSource,
    private val prefs: SharedPreferences
) : ViewModel() {

    private val _language = MutableStateFlow(
        if (prefs.getString(KEY_LANG, "EN") == "BN") AppLanguage.BN else AppLanguage.EN
    )
    val language: StateFlow<AppLanguage> = _language.asStateFlow()

    private val _themeMode = MutableStateFlow(
        AppThemeMode.fromRaw(prefs.getString(KEY_THEME_MODE, AppThemeMode.SYSTEM.name))
    )
    val themeMode: StateFlow<AppThemeMode> = _themeMode.asStateFlow()

    private val _selectedMonthKey = MutableStateFlow(LedgerFormatter.currentMonthKey())
    private val _selectedDateKey = MutableStateFlow(LedgerFormatter.currentDateKey())

    private val _routineAlertsEnabled = MutableStateFlow(ReminderScheduler.isRoutineEnabled(prefs))
    val routineAlertsEnabled: StateFlow<Boolean> = _routineAlertsEnabled.asStateFlow()

    private val _routineLeadMinutes = MutableStateFlow(ReminderScheduler.routineLeadMinutes(prefs))
    val routineLeadMinutes: StateFlow<Int> = _routineLeadMinutes.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private val rateSettingsFlow = combine(
        dataSource.observeMealRates(),
        dataSource.observeMealCycles()
    ) { rateDocs, cycleDocs ->
        val customRates = mutableMapOf<String, Double>()
        val dailyRates = mutableMapOf<String, Double>()
        rateDocs.forEach { doc ->
            if (doc.rate > 0.0 && doc.targetKey.isNotBlank()) {
                if (doc.scope == "DAY") {
                    dailyRates[doc.targetKey] = doc.rate
                } else {
                    customRates[doc.targetKey] = doc.rate
                }
            }
        }
        val cycles = cycleDocs
            .filter { it.id.isNotBlank() && it.startDateKey.isNotBlank() && it.endDateKey.isNotBlank() }
            .map { doc ->
                MealRateCycle(
                    id = doc.id,
                    label = doc.label,
                    startDateKey = doc.startDateKey,
                    endDateKey = doc.endDateKey,
                    rate = doc.rate.takeIf { it > 0.0 }
                )
            }
            .sortedBy { it.startDateKey }
        Triple(customRates.toMap(), dailyRates.toMap(), cycles)
    }

    val dashboardState: StateFlow<UiState<DashboardData>> = combine(
        _selectedMonthKey,
        _selectedDateKey,
        rateSettingsFlow,
        dataSource.observePersonalTransactions(),
        dataSource.observeMessMembers(),
        dataSource.observeMessMeals(),
        dataSource.observeMessEntries()
    ) { values ->
        val monthKey = values[0] as String
        val dateKey = values[1] as String
        @Suppress("UNCHECKED_CAST")
        val rateSettings = values[2] as Triple<Map<String, Double>, Map<String, Double>, List<MealRateCycle>>
        val customRates = rateSettings.first
        val dailyRates = rateSettings.second
        val mealCycles = rateSettings.third
        @Suppress("UNCHECKED_CAST")
        val allPersonal = values[3] as List<PersonalTransaction>
        @Suppress("UNCHECKED_CAST")
        val allMembers = values[4] as List<MessMember>
        @Suppress("UNCHECKED_CAST")
        val allMeals = values[5] as List<MessMealEntry>
        @Suppress("UNCHECKED_CAST")
        val allMessEntries = values[6] as List<MessLedgerEntry>

        UiState.Success(
            LedgerCalculator.computeDashboard(
                monthKey = monthKey,
                dateKey = dateKey,
                customMealRates = customRates,
                dailyMealRates = dailyRates,
                mealRateCycles = mealCycles,
                allPersonal = allPersonal,
                allMembers = allMembers,
                allMeals = allMeals,
                allMessEntries = allMessEntries,
                defaultSelfName = AppStrings(_language.value).defaultMeName
            )
        ) as UiState<DashboardData>
    }
        .flowOn(Dispatchers.Default)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing ledger streams", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "Failed to load ledger data"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    init {
        viewModelScope.launch {
            dataSource.ensureDefaultSelfMember(
                defaultName = AppStrings(_language.value).defaultMeName
            )
        }
    }

    fun toggleLanguage() {
        val next = if (_language.value == AppLanguage.EN) AppLanguage.BN else AppLanguage.EN
        setLanguage(next)
    }

    fun setLanguage(next: AppLanguage) {
        _language.value = next
        prefs.edit().putString(KEY_LANG, next.name).apply()
    }

    fun setThemeMode(mode: AppThemeMode) {
        _themeMode.value = mode
        prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
    }

    fun shiftMonth(deltaMonths: Int) {
        _selectedMonthKey.value = LedgerFormatter.shiftMonthKey(_selectedMonthKey.value, deltaMonths)
    }

    fun shiftYear(deltaYears: Int) {
        val current = _selectedMonthKey.value
        val year = (current.take(4).toIntOrNull() ?: 2026) + deltaYears
        val monthPart = current.drop(5).take(2).ifBlank { "01" }
        _selectedMonthKey.value = String.format(Locale.US, "%04d-%s", year.coerceIn(1970, 2100), monthPart)
    }

    fun selectMonthKey(monthKey: String) {
        if (monthKey.length == 7 && monthKey[4] == '-') {
            _selectedMonthKey.value = monthKey
        }
    }

    fun shiftDate(deltaDays: Int) {
        val nextDate = LedgerFormatter.shiftDateKey(_selectedDateKey.value, deltaDays)
        _selectedDateKey.value = nextDate
        _selectedMonthKey.value = nextDate.take(7)
    }

    fun selectDate(dateKey: String) {
        _selectedDateKey.value = dateKey
        _selectedMonthKey.value = dateKey.take(7)
    }

    fun selectToday() {
        _selectedDateKey.value = LedgerFormatter.currentDateKey()
        _selectedMonthKey.value = LedgerFormatter.currentMonthKey()
    }

    fun setCustomMealRate(monthKey: String, rate: Double?) {
        viewModelScope.launch {
            handleMutationResult(dataSource.upsertMealRate("MONTH", monthKey, rate))
        }
    }

    fun setDailyMealRate(dateKey: String, rate: Double?) {
        viewModelScope.launch {
            handleMutationResult(dataSource.upsertMealRate("DAY", dateKey, rate))
        }
    }

    fun saveMealCycle(
        editingId: String?,
        label: String,
        startDateKey: String,
        endDateKey: String,
        rate: Double?
    ) {
        val orderedStart = minOf(startDateKey, endDateKey)
        val orderedEnd = maxOf(startDateKey, endDateKey)
        val safeRate = rate?.takeIf { it > 0.0 }
        val trimmedLabel = label.trim().take(40)
        val cycle = MealRateCycle(
            id = editingId ?: UUID.randomUUID().toString().replace("-", "").take(16),
            label = trimmedLabel,
            startDateKey = orderedStart,
            endDateKey = orderedEnd,
            rate = safeRate
        )
        viewModelScope.launch {
            handleMutationResult(dataSource.upsertMealCycle(cycle))
        }
    }

    fun deleteMealCycle(cycleId: String) {
        viewModelScope.launch {
            handleMutationResult(dataSource.deleteMealCycle(cycleId))
        }
    }

    fun syncWithGoogleCloud(
        successMessage: String,
        offlineMessage: String? = null
    ) {
        viewModelScope.launch {
            val result = dataSource.syncFromServer()
            if (result.isSuccess) {
                _messages.tryEmit(successMessage)
            } else {
                val err = result.exceptionOrNull()
                val isOffline = err is IllegalStateException ||
                    (err is FirebaseFirestoreException &&
                        (err.code == FirebaseFirestoreException.Code.UNAVAILABLE ||
                            err.code == FirebaseFirestoreException.Code.DEADLINE_EXCEEDED))
                if (isOffline && offlineMessage != null) {
                    _messages.tryEmit(offlineMessage)
                } else {
                    handleMutationResult(result)
                }
            }
        }
    }

    fun setRoutineAlertsEnabled(enabled: Boolean) {
        _routineAlertsEnabled.value = enabled
        prefs.edit().putBoolean(ReminderScheduler.KEY_ROUTINE_ALERTS_ENABLED, enabled).apply()
    }

    fun setRoutineLeadMinutes(minutes: Int) {
        val safe = minutes.coerceIn(0, 30)
        _routineLeadMinutes.value = safe
        prefs.edit().putInt(ReminderScheduler.KEY_ROUTINE_LEAD_MINUTES, safe).apply()
    }

    fun savePersonalTransaction(
        editingId: String?,
        type: TransactionType,
        category: TransactionCategory,
        amount: Double,
        note: String,
        dateMillis: Long,
        wallet: WalletType = WalletType.CASH,
        dueDateMillis: Long = 0L,
        loanSettled: Boolean = false,
        settledDateMillis: Long = 0L
    ) {
        viewModelScope.launch {
            val monthKey = LedgerFormatter.monthKeyFromMillis(dateMillis)
            val result = if (editingId == null) {
                dataSource.addPersonalTransaction(
                    type = type,
                    category = category,
                    amount = amount,
                    note = note,
                    monthKey = monthKey,
                    dateMillis = dateMillis,
                    wallet = wallet,
                    dueDateMillis = dueDateMillis,
                    loanSettled = loanSettled,
                    settledDateMillis = settledDateMillis
                )
            } else {
                dataSource.updatePersonalTransaction(
                    txId = editingId,
                    type = type,
                    category = category,
                    amount = amount,
                    note = note,
                    monthKey = monthKey,
                    dateMillis = dateMillis,
                    wallet = wallet,
                    dueDateMillis = dueDateMillis,
                    loanSettled = loanSettled,
                    settledDateMillis = settledDateMillis
                )
            }
            handleMutationResult(result)
        }
    }

    fun markLoanSettledAndRecordReturn(
        loanTx: PersonalTransaction,
        settledToast: String,
        wallet: WalletType = loanTx.walletType,
        settledAtMillis: Long = System.currentTimeMillis()
    ) {
        if (loanTx.loanSettled || !loanTx.transactionCategory.isTrackableLoanOrigin) return
        val isLent = loanTx.transactionCategory == TransactionCategory.LOAN_GIVEN
        val offsetType = if (isLent) TransactionType.INCOME else TransactionType.EXPENSE
        val offsetCategory = if (isLent) TransactionCategory.LOAN_RETURNED else TransactionCategory.LOAN_REPAID
        viewModelScope.launch {
            val settleResult = dataSource.markLoanSettled(
                txId = loanTx.id,
                settled = true,
                settledDateMillis = settledAtMillis
            )
            if (settleResult.isFailure) {
                handleMutationResult(settleResult)
                return@launch
            }
            val monthKey = LedgerFormatter.monthKeyFromMillis(settledAtMillis)
            val offsetResult = dataSource.addPersonalTransaction(
                type = offsetType,
                category = offsetCategory,
                amount = loanTx.amount,
                note = loanTx.note,
                monthKey = monthKey,
                dateMillis = settledAtMillis,
                wallet = wallet,
                dueDateMillis = 0L,
                loanSettled = true,
                settledDateMillis = settledAtMillis
            )
            if (offsetResult.isSuccess) {
                _messages.tryEmit(settledToast)
            } else {
                handleMutationResult(offsetResult)
            }
        }
    }

    fun deletePersonalTransaction(txId: String) {
        viewModelScope.launch {
            handleMutationResult(dataSource.deletePersonalTransaction(txId))
        }
    }

    fun saveMessEntry(
        editingId: String?,
        entryType: MessEntryType,
        title: String,
        memberId: String,
        amount: Double,
        dateMillis: Long,
        wallet: WalletType = WalletType.CASH
    ) {
        viewModelScope.launch {
            val monthKey = LedgerFormatter.monthKeyFromMillis(dateMillis)
            val result = if (editingId == null) {
                dataSource.addMessEntry(monthKey, entryType, title, memberId, amount, dateMillis, wallet)
            } else {
                dataSource.updateMessEntry(editingId, monthKey, entryType, title, memberId, amount, dateMillis, wallet)
            }
            handleMutationResult(result)
        }
    }

    fun deleteMessEntry(entryId: String) {
        viewModelScope.launch {
            handleMutationResult(dataSource.deleteMessEntry(entryId))
        }
    }

    fun adjustMeal(
        memberId: String,
        dateKey: String,
        currentMeal: MessMealEntry?,
        breakfastDelta: Double = 0.0,
        lunchDelta: Double = 0.0,
        dinnerDelta: Double = 0.0
    ) {
        viewModelScope.launch {
            val monthKey = dateKey.take(7)
            val nextBreakfast = ((currentMeal?.breakfast ?: 0.0) + breakfastDelta).coerceIn(0.0, 10.0)
            val nextLunch = ((currentMeal?.lunch ?: 0.0) + lunchDelta).coerceIn(0.0, 10.0)
            val nextDinner = ((currentMeal?.dinner ?: 0.0) + dinnerDelta).coerceIn(0.0, 10.0)
            val result = dataSource.upsertMealEntry(
                memberId = memberId,
                monthKey = monthKey,
                dateKey = dateKey,
                breakfast = nextBreakfast,
                lunch = nextLunch,
                dinner = nextDinner
            )
            if (result.isFailure) {
                _messages.tryEmit(result.exceptionOrNull()?.localizedMessage ?: "Could not update meal")
            }
        }
    }

    fun addMessMember(name: String) {
        viewModelScope.launch {
            handleMutationResult(dataSource.addMessMember(name))
        }
    }

    fun toggleMemberActive(member: MessMember) {
        viewModelScope.launch {
            handleMutationResult(
                dataSource.updateMessMember(
                    memberId = member.id,
                    name = member.name,
                    selfMember = member.selfMember,
                    active = !member.active
                )
            )
        }
    }

    fun deleteMessMember(memberId: String) {
        viewModelScope.launch {
            handleMutationResult(dataSource.deleteMessMember(memberId))
        }
    }

    private fun handleMutationResult(result: Result<Unit>) {
        if (result.isFailure) {
            _messages.tryEmit(result.exceptionOrNull()?.localizedMessage ?: "Action failed")
        }
    }

    private companion object {
        const val TAG = "LedgerVM"
        const val KEY_LANG = "messkhata_lang"
        const val KEY_THEME_MODE = "messkhata_theme_mode"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}

object LedgerCalculator {

    private data class MonthMetrics(
        val monthKey: String,
        val monthPersonal: List<PersonalTransaction>,
        val monthMeals: List<MessMealEntry>,
        val monthMessEntries: List<MessLedgerEntry>,
        val monthDailyRates: Map<String, Double>,
        val cycleSummaries: List<MealCycleSummary>,
        val totalMeals: Double,
        val totalBazar: Double,
        val totalFixedBills: Double,
        val totalDeposits: Double,
        val mealFoodCost: Double,
        val myMessCost: Double,
        val mealRate: Double,
        val isRateConfigured: Boolean,
        val totalPersonalIncome: Double,
        val cashIncome: Double,
        val bkashReceived: Double,
        val totalPersonalExpenses: Double,
        val cashPersonalExpenses: Double,
        val bkashPersonalExpenses: Double,
        val bkashCashOutToHand: Double,
        val bkashCashInFromHand: Double,
        val messDepositsBkash: Double,
        val messDepositsCash: Double,
        val cashDelta: Double,
        val bkashDelta: Double,
        val messDelta: Double,
        val loanGiven: Double,
        val loanReturned: Double,
        val loanTaken: Double,
        val loanRepaid: Double
    )

    private fun txMonthKey(tx: PersonalTransaction): String =
        tx.monthKey.ifBlank { LedgerFormatter.monthKeyFromMillis(tx.dateMillis) }

    private fun messMonthKey(entry: MessLedgerEntry): String =
        entry.monthKey.ifBlank { LedgerFormatter.monthKeyFromMillis(entry.dateMillis) }

    private fun mealMonthKey(meal: MessMealEntry): String =
        meal.monthKey.ifBlank { meal.dateKey.take(7) }

    private fun computeMonthMetrics(
        monthKey: String,
        selfMember: MessMember,
        customMealRate: Double?,
        dailyMealRates: Map<String, Double>,
        mealRateCycles: List<MealRateCycle>,
        allPersonal: List<PersonalTransaction>,
        allMeals: List<MessMealEntry>,
        allMessEntries: List<MessLedgerEntry>
    ): MonthMetrics {
        val monthPersonal = allPersonal
            .filter { txMonthKey(it) == monthKey }
            .sortedByDescending { it.dateMillis }
        val monthMeals = allMeals
            .filter {
                mealMonthKey(it) == monthKey &&
                    (it.memberId == selfMember.id || it.memberId == "self")
            }
            .sortedBy { it.memberId != selfMember.id }
            .distinctBy { it.dateKey }
        val monthMessEntries = allMessEntries
            .filter { messMonthKey(it) == monthKey }
            .sortedByDescending { it.dateMillis }

        val monthDailyRates = dailyMealRates.filterKeys { it.startsWith("$monthKey-") }
        val monthStart = LedgerFormatter.monthStartDateKey(monthKey)
        val monthEnd = LedgerFormatter.monthEndDateKey(monthKey)
        val overlappingCycles = mealRateCycles
            .filter { it.endDateKey >= monthStart && it.startDateKey <= monthEnd }
            .sortedBy { it.startDateKey }

        val totalMeals = monthMeals.sumOf { it.totalMeals }
        val totalBazar = monthMessEntries
            .filter { it.messType == MessEntryType.BAZAR }
            .sumOf { it.amount }
        val totalFixedBills = monthMessEntries
            .filter { it.messType == MessEntryType.FIXED_BILL }
            .sumOf { it.amount }
        val totalDeposits = monthMessEntries
            .filter { it.messType == MessEntryType.DEPOSIT }
            .sumOf { it.amount }

        val isCustomRate = customMealRate != null && customMealRate > 0.0
        val hasDailyOverrides = monthDailyRates.isNotEmpty()
        val hasCycleRate = overlappingCycles.any { it.rate != null && it.rate > 0.0 }
        val isRateConfigured = isCustomRate
        val hasAnyPricing = isCustomRate || hasDailyOverrides || hasCycleRate

        var overriddenCost = 0.0
        var cycleCost = 0.0
        var regularMeals = 0.0
        monthMeals.forEach { meal ->
            val dayRate = monthDailyRates[meal.dateKey]
            if (dayRate != null && dayRate > 0.0) {
                overriddenCost += meal.totalMeals * dayRate
            } else {
                val matchingCycle = overlappingCycles.lastOrNull {
                    meal.dateKey >= it.startDateKey && meal.dateKey <= it.endDateKey
                }
                if (matchingCycle != null) {
                    cycleCost += meal.totalMeals * (matchingCycle.rate ?: 0.0)
                } else {
                    regularMeals += meal.totalMeals
                }
            }
        }

        val regularCost = if (isCustomRate) regularMeals * customMealRate!! else 0.0
        val mealFoodCost = if (hasAnyPricing) overriddenCost + cycleCost + regularCost else 0.0
        val mealRate = if (isCustomRate) customMealRate!! else 0.0

        val cycleSummaries = overlappingCycles.map { cycle ->
            val mealsInCycle = monthMeals.filter {
                it.dateKey >= cycle.startDateKey && it.dateKey <= cycle.endDateKey
            }
            val totalCycleMeals = mealsInCycle.sumOf { it.totalMeals }
            val totalCycleCost = mealsInCycle.sumOf { meal ->
                val effective = monthDailyRates[meal.dateKey] ?: cycle.rate ?: 0.0
                meal.totalMeals * effective
            }
            MealCycleSummary(
                cycle = cycle,
                mealsInMonth = totalCycleMeals,
                costInMonth = totalCycleCost
            )
        }

        val myMessCost = mealFoodCost + totalFixedBills

        val totalPersonalIncome = monthPersonal
            .filter { it.transactionType == TransactionType.INCOME }
            .sumOf { it.amount }
        val allExpenseTransactions = monthPersonal.filter {
            it.transactionType == TransactionType.EXPENSE &&
                !it.transactionCategory.isBkashTransferCategory
        }
        val totalPersonalExpenses = allExpenseTransactions.sumOf { it.amount }
        val bkashPersonalExpenses = allExpenseTransactions
            .filter {
                it.walletType == WalletType.BKASH ||
                    it.transactionCategory.isBkashOnlyExpenseCategory
            }
            .sumOf { it.amount }
        val cashPersonalExpenses = (totalPersonalExpenses - bkashPersonalExpenses).coerceAtLeast(0.0)

        val cashIncome = monthPersonal
            .filter { it.transactionType == TransactionType.INCOME && it.walletType == WalletType.CASH }
            .sumOf { it.amount }
        val bkashReceived = monthPersonal
            .filter { it.transactionType == TransactionType.INCOME && it.walletType == WalletType.BKASH }
            .sumOf { it.amount }
        val bkashCashOutToHand = monthPersonal
            .filter { it.transactionCategory == TransactionCategory.BKASH_CASHOUT }
            .sumOf { it.amount }
        val bkashCashInFromHand = monthPersonal
            .filter { it.transactionCategory == TransactionCategory.BKASH_CASHIN }
            .sumOf { it.amount }

        val messDepositsBkash = monthMessEntries
            .filter { it.messType == MessEntryType.DEPOSIT && it.walletType == WalletType.BKASH }
            .sumOf { it.amount }
        val messDepositsCash = (totalDeposits - messDepositsBkash).coerceAtLeast(0.0)

        val cashDelta = cashIncome + bkashCashOutToHand - cashPersonalExpenses - messDepositsCash - bkashCashInFromHand
        val bkashDelta = bkashReceived + bkashCashInFromHand - bkashCashOutToHand - bkashPersonalExpenses - messDepositsBkash
        val messDelta = totalDeposits - myMessCost

        val loanGiven = monthPersonal
            .filter { it.transactionCategory == TransactionCategory.LOAN_GIVEN }
            .sumOf { it.amount }
        val loanReturned = monthPersonal
            .filter { it.transactionCategory == TransactionCategory.LOAN_RETURNED }
            .sumOf { it.amount }
        val loanTaken = monthPersonal
            .filter { it.transactionCategory == TransactionCategory.LOAN_TAKEN }
            .sumOf { it.amount }
        val loanRepaid = monthPersonal
            .filter { it.transactionCategory == TransactionCategory.LOAN_REPAID }
            .sumOf { it.amount }

        return MonthMetrics(
            monthKey = monthKey,
            monthPersonal = monthPersonal,
            monthMeals = monthMeals,
            monthMessEntries = monthMessEntries,
            monthDailyRates = monthDailyRates,
            cycleSummaries = cycleSummaries,
            totalMeals = totalMeals,
            totalBazar = totalBazar,
            totalFixedBills = totalFixedBills,
            totalDeposits = totalDeposits,
            mealFoodCost = mealFoodCost,
            myMessCost = myMessCost,
            mealRate = mealRate,
            isRateConfigured = isRateConfigured,
            totalPersonalIncome = totalPersonalIncome,
            cashIncome = cashIncome,
            bkashReceived = bkashReceived,
            totalPersonalExpenses = totalPersonalExpenses,
            cashPersonalExpenses = cashPersonalExpenses,
            bkashPersonalExpenses = bkashPersonalExpenses,
            bkashCashOutToHand = bkashCashOutToHand,
            bkashCashInFromHand = bkashCashInFromHand,
            messDepositsBkash = messDepositsBkash,
            messDepositsCash = messDepositsCash,
            cashDelta = cashDelta,
            bkashDelta = bkashDelta,
            messDelta = messDelta,
            loanGiven = loanGiven,
            loanReturned = loanReturned,
            loanTaken = loanTaken,
            loanRepaid = loanRepaid
        )
    }

    private fun collectAllMonthKeys(
        allPersonal: List<PersonalTransaction>,
        allMeals: List<MessMealEntry>,
        allMessEntries: List<MessLedgerEntry>,
        customMealRates: Map<String, Double>,
        dailyMealRates: Map<String, Double>
    ): List<String> {
        val keys = sortedSetOf<String>()
        allPersonal.forEach { k -> txMonthKey(k).takeIf { it.length == 7 }?.let(keys::add) }
        allMeals.forEach { m -> mealMonthKey(m).takeIf { it.length == 7 }?.let(keys::add) }
        allMessEntries.forEach { e -> messMonthKey(e).takeIf { it.length == 7 }?.let(keys::add) }
        customMealRates.keys.filter { it.length == 7 }.forEach(keys::add)
        dailyMealRates.keys.mapNotNull { it.take(7).takeIf { mk -> mk.length == 7 } }.forEach(keys::add)
        return keys.toList()
    }

    private fun buildSpendingMix(
        personalList: List<PersonalTransaction>,
        totalMessCost: Double
    ): List<CategoryBreakdownItem> {
        val breakdownRaw = mutableListOf<Pair<String, Double>>()
        if (totalMessCost > 0.0) {
            breakdownRaw.add("MESS" to totalMessCost)
        }
        personalList
            .filter {
                it.transactionType == TransactionType.EXPENSE &&
                    !it.transactionCategory.isBkashTransferCategory
            }
            .groupBy { it.transactionCategory }
            .forEach { (cat, txs) ->
                val sum = txs.sumOf { it.amount }
                if (sum > 0.0) breakdownRaw.add(cat.name to sum)
            }
        val mixTotal = breakdownRaw.sumOf { it.second }.coerceAtLeast(1.0)
        return breakdownRaw
            .sortedByDescending { it.second }
            .map { (key, amt) ->
                CategoryBreakdownItem(
                    key = key,
                    amount = amt,
                    ratio = (amt / mixTotal).toFloat(),
                    isMess = key == "MESS"
                )
            }
    }

    fun computeDashboard(
        monthKey: String,
        dateKey: String,
        customMealRates: Map<String, Double>,
        dailyMealRates: Map<String, Double>,
        mealRateCycles: List<MealRateCycle>,
        allPersonal: List<PersonalTransaction>,
        allMembers: List<MessMember>,
        allMeals: List<MessMealEntry>,
        allMessEntries: List<MessLedgerEntry>,
        defaultSelfName: String = "Me",
        nowMillis: Long = System.currentTimeMillis()
    ): DashboardData {
        val sortedMembers = allMembers.sortedWith(
            compareByDescending<MessMember> { it.selfMember }.thenBy { it.name.lowercase() }
        )
        val selfMember = sortedMembers.firstOrNull { it.selfMember }
            ?: sortedMembers.firstOrNull()
            ?: MessMember(id = "self", name = defaultSelfName, selfMember = true, active = true)
        val singleMemberList = listOf(selfMember)

        val allKnownMonths = collectAllMonthKeys(
            allPersonal = allPersonal,
            allMeals = allMeals,
            allMessEntries = allMessEntries,
            customMealRates = customMealRates,
            dailyMealRates = dailyMealRates
        )

        // Cumulative Opening Balances from all months strictly earlier than selected monthKey
        var openingCash = 0.0
        var openingBkash = 0.0
        var openingMess = 0.0
        allKnownMonths.filter { it < monthKey }.forEach { priorMonth ->
            val prior = computeMonthMetrics(
                monthKey = priorMonth,
                selfMember = selfMember,
                customMealRate = customMealRates[priorMonth],
                dailyMealRates = dailyMealRates,
                mealRateCycles = mealRateCycles,
                allPersonal = allPersonal,
                allMeals = allMeals,
                allMessEntries = allMessEntries
            )
            openingCash += prior.cashDelta
            openingBkash += prior.bkashDelta
            openingMess += prior.messDelta
        }

        val current = computeMonthMetrics(
            monthKey = monthKey,
            selfMember = selfMember,
            customMealRate = customMealRates[monthKey],
            dailyMealRates = dailyMealRates,
            mealRateCycles = mealRateCycles,
            allPersonal = allPersonal,
            allMeals = allMeals,
            allMessEntries = allMessEntries
        )

        val selfSettlement = MemberSettlement(
            member = selfMember,
            totalMeals = current.totalMeals,
            mealCost = current.mealFoodCost,
            fixedBillShare = current.totalFixedBills,
            totalMessCost = current.myMessCost,
            totalDeposit = current.totalDeposits,
            totalBazarPaid = current.totalBazar,
            openingBalance = openingMess
        )
        val settlements = listOf(selfSettlement)

        val cashInHand = openingCash + current.cashDelta
        val bkashSummary = BkashSummary(
            totalReceived = current.bkashReceived,
            totalCashInFromHand = current.bkashCashInFromHand,
            totalCashOutToHand = current.bkashCashOutToHand,
            totalPersonalSpent = current.bkashPersonalExpenses,
            totalMessPaid = current.messDepositsBkash,
            openingBalance = openingBkash
        )
        val totalMonthSpent = current.totalPersonalExpenses + current.myMessCost

        val allPendingLoans = allPersonal
            .filter { it.transactionCategory.isTrackableLoanOrigin && !it.loanSettled }
            .sortedBy { if (it.dueDateMillis > 0L) it.dueDateMillis else Long.MAX_VALUE }
        val overdueLoans = allPendingLoans
            .filter { it.dueDateMillis > 0L && it.dueDateMillis <= nowMillis }

        // Loans created in prior months that remain unpaid in this month or were settled in/after this month
        val carriedLoans = allPersonal
            .filter { tx ->
                tx.transactionCategory.isTrackableLoanOrigin &&
                    txMonthKey(tx) < monthKey &&
                    (!tx.loanSettled || (tx.settledDateMillis > 0L && LedgerFormatter.monthKeyFromMillis(tx.settledDateMillis) >= monthKey))
            }
            .sortedWith(
                compareBy<PersonalTransaction> { it.loanSettled }
                    .thenBy { if (it.dueDateMillis > 0L) it.dueDateMillis else Long.MAX_VALUE }
                    .thenByDescending { it.dateMillis }
            )

        val spendingMix = buildSpendingMix(current.monthPersonal, current.myMessCost)

        val recentActivities = (
            current.monthPersonal.map { RecentActivityItem.Personal(it) } +
                current.monthMessEntries.map { RecentActivityItem.Mess(it, selfMember.name) }
            ).sortedByDescending { it.dateMillis }

        val year = monthKey.take(4)
        val yearlySummary = computeYearlySummary(
            year = year,
            selfMember = selfMember,
            allKnownMonths = allKnownMonths,
            customMealRates = customMealRates,
            dailyMealRates = dailyMealRates,
            mealRateCycles = mealRateCycles,
            allPersonal = allPersonal,
            allMeals = allMeals,
            allMessEntries = allMessEntries
        )

        return DashboardData(
            selectedMonthKey = monthKey,
            selectedDateKey = dateKey,
            members = singleMemberList,
            monthMeals = current.monthMeals,
            monthMessEntries = current.monthMessEntries,
            monthPersonalTransactions = current.monthPersonal,
            messSummary = MessSummary(
                totalMeals = current.totalMeals,
                totalBazar = current.totalBazar,
                totalFixedBills = current.totalFixedBills,
                totalDeposits = current.totalDeposits,
                mealRate = current.mealRate,
                fixedSharePerActiveMember = current.totalFixedBills,
                memberSettlements = settlements,
                selfSettlement = selfSettlement,
                isCustomMealRate = current.isRateConfigured,
                isRateConfigured = current.isRateConfigured,
                monthlyCustomRate = customMealRates[monthKey],
                dailyRates = current.monthDailyRates,
                mealCycles = current.cycleSummaries,
                openingBalance = openingMess
            ),
            bkashSummary = bkashSummary,
            overdueLoans = overdueLoans,
            allPendingLoans = allPendingLoans,
            carriedLoans = carriedLoans,
            openingCashInHand = openingCash,
            totalPersonalIncome = current.totalPersonalIncome,
            totalPersonalExpenses = current.totalPersonalExpenses,
            myMessDepositsPaid = current.totalDeposits,
            myMessCost = current.myMessCost,
            cashInHand = cashInHand,
            totalMonthSpent = totalMonthSpent,
            spendingMix = spendingMix,
            recentActivities = recentActivities,
            yearlySummary = yearlySummary
        )
    }

    fun computeYearlySummary(
        year: String,
        selfMember: MessMember,
        allKnownMonths: List<String>,
        customMealRates: Map<String, Double>,
        dailyMealRates: Map<String, Double>,
        mealRateCycles: List<MealRateCycle>,
        allPersonal: List<PersonalTransaction>,
        allMeals: List<MessMealEntry>,
        allMessEntries: List<MessLedgerEntry>
    ): YearlySummary {
        val janKey = "$year-01"
        val decKey = "$year-12"

        var yearOpeningCash = 0.0
        var yearOpeningBkash = 0.0
        var yearOpeningMess = 0.0

        allKnownMonths.filter { it < janKey }.forEach { priorMonth ->
            val m = computeMonthMetrics(
                monthKey = priorMonth,
                selfMember = selfMember,
                customMealRate = customMealRates[priorMonth],
                dailyMealRates = dailyMealRates,
                mealRateCycles = mealRateCycles,
                allPersonal = allPersonal,
                allMeals = allMeals,
                allMessEntries = allMessEntries
            )
            yearOpeningCash += m.cashDelta
            yearOpeningBkash += m.bkashDelta
            yearOpeningMess += m.messDelta
        }

        var runningCash = yearOpeningCash
        var runningBkash = yearOpeningBkash
        var runningMess = yearOpeningMess

        var sumIncome = 0.0
        var sumCashIncome = 0.0
        var sumBkashReceived = 0.0
        var sumPersonalExp = 0.0
        var sumCashPersonalExp = 0.0
        var sumBkashDirectSpent = 0.0
        var sumBkashCashIn = 0.0
        var sumBkashCashOut = 0.0
        var sumMessDeposits = 0.0
        var sumMessCost = 0.0
        var sumMessMeals = 0.0
        var sumMessBills = 0.0
        var sumLoanGiven = 0.0
        var sumLoanReturned = 0.0
        var sumLoanTaken = 0.0
        var sumLoanRepaid = 0.0
        val yearPersonalAll = mutableListOf<PersonalTransaction>()

        val monthlyRollups = (1..12).map { monthNum ->
            val mKey = String.format(Locale.US, "%s-%02d", year, monthNum)
            val m = computeMonthMetrics(
                monthKey = mKey,
                selfMember = selfMember,
                customMealRate = customMealRates[mKey],
                dailyMealRates = dailyMealRates,
                mealRateCycles = mealRateCycles,
                allPersonal = allPersonal,
                allMeals = allMeals,
                allMessEntries = allMessEntries
            )

            val openCash = runningCash
            val openBkash = runningBkash
            val openMess = runningMess
            val closeCash = openCash + m.cashDelta
            val closeBkash = openBkash + m.bkashDelta
            val closeMess = openMess + m.messDelta
            runningCash = closeCash
            runningBkash = closeBkash
            runningMess = closeMess

            val mTotalSpent = m.totalPersonalExpenses + m.myMessCost
            sumIncome += m.totalPersonalIncome
            sumCashIncome += m.cashIncome
            sumBkashReceived += m.bkashReceived
            sumPersonalExp += m.totalPersonalExpenses
            sumCashPersonalExp += m.cashPersonalExpenses
            sumBkashDirectSpent += (m.bkashPersonalExpenses + m.messDepositsBkash)
            sumBkashCashIn += m.bkashCashInFromHand
            sumBkashCashOut += m.bkashCashOutToHand
            sumMessDeposits += m.totalDeposits
            sumMessCost += m.myMessCost
            sumMessMeals += m.totalMeals
            sumMessBills += m.totalFixedBills
            sumLoanGiven += m.loanGiven
            sumLoanReturned += m.loanReturned
            sumLoanTaken += m.loanTaken
            sumLoanRepaid += m.loanRepaid
            yearPersonalAll.addAll(m.monthPersonal)

            MonthlyRollup(
                monthKey = mKey,
                monthNumber = monthNum,
                openingCashInHand = openCash,
                openingBkashBalance = openBkash,
                openingMessBalance = openMess,
                totalIncome = m.totalPersonalIncome,
                personalExpenses = m.totalPersonalExpenses,
                messDepositsPaid = m.totalDeposits,
                messCost = m.myMessCost,
                totalMeals = m.totalMeals,
                totalSpent = mTotalSpent,
                closingCashInHand = closeCash,
                closingBkashBalance = closeBkash,
                closingMessBalance = closeMess,
                bkashReceived = m.bkashReceived,
                bkashSpent = m.bkashPersonalExpenses + m.messDepositsBkash,
                loanGiven = m.loanGiven,
                loanReturned = m.loanReturned,
                loanTaken = m.loanTaken,
                loanRepaid = m.loanRepaid,
                entryCount = m.monthPersonal.size + m.monthMessEntries.size +
                    if (m.totalMeals > 0.0) 1 else 0
            )
        }

        val totalYearSpent = sumPersonalExp + sumMessCost
        val netYearSavings = sumIncome - totalYearSpent
        val spendingMix = buildSpendingMix(yearPersonalAll, sumMessCost)

        val yearLoans = allPersonal
            .filter { tx ->
                tx.transactionCategory.isTrackableLoanOrigin && (
                    txMonthKey(tx).startsWith("$year-") ||
                        (txMonthKey(tx) < janKey && (!tx.loanSettled || (tx.settledDateMillis > 0L && LedgerFormatter.monthKeyFromMillis(tx.settledDateMillis) >= janKey)))
                    )
            }
            .sortedByDescending { it.dateMillis }

        val unsettledLentAmount = allPersonal
            .filter {
                it.transactionCategory == TransactionCategory.LOAN_GIVEN &&
                    txMonthKey(it) <= decKey &&
                    !it.loanSettled
            }
            .sumOf { it.amount }
        val unsettledBorrowedAmount = allPersonal
            .filter {
                it.transactionCategory == TransactionCategory.LOAN_TAKEN &&
                    txMonthKey(it) <= decKey &&
                    !it.loanSettled
            }
            .sumOf { it.amount }

        return YearlySummary(
            year = year,
            openingCashInHand = yearOpeningCash,
            openingBkashBalance = yearOpeningBkash,
            openingMessBalance = yearOpeningMess,
            closingCashInHand = runningCash,
            closingBkashBalance = runningBkash,
            closingMessBalance = runningMess,
            totalIncome = sumIncome,
            totalCashIncome = sumCashIncome,
            totalBkashReceived = sumBkashReceived,
            totalPersonalExpenses = sumPersonalExp,
            totalCashPersonalExpenses = sumCashPersonalExp,
            totalBkashDirectSpent = sumBkashDirectSpent,
            totalBkashCashInFromHand = sumBkashCashIn,
            totalBkashCashOutToHand = sumBkashCashOut,
            totalMessDepositsPaid = sumMessDeposits,
            totalMessCost = sumMessCost,
            totalMessMeals = sumMessMeals,
            totalMessFixedBills = sumMessBills,
            totalYearSpent = totalYearSpent,
            netYearSavings = netYearSavings,
            totalLoanGiven = sumLoanGiven,
            totalLoanReturned = sumLoanReturned,
            totalLoanTaken = sumLoanTaken,
            totalLoanRepaid = sumLoanRepaid,
            unsettledLentAmount = unsettledLentAmount,
            unsettledBorrowedAmount = unsettledBorrowedAmount,
            months = monthlyRollups,
            spendingMix = spendingMix,
            yearLoans = yearLoans
        )
    }
}
