package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class TransactionType {
    INCOME,
    EXPENSE;

    companion object {
        fun fromRaw(raw: String): TransactionType =
            entries.firstOrNull { it.name == raw } ?: EXPENSE
    }
}

enum class WalletType {
    CASH,
    BKASH;

    companion object {
        fun fromRaw(raw: String): WalletType =
            entries.firstOrNull { it.name == raw } ?: CASH
    }
}

enum class PeriodMode {
    MONTHLY,
    YEARLY
}

enum class TransactionCategory(val isIncomeCategory: Boolean) {
    ALLOWANCE(true),
    TUITION(true),
    FOOD_TEA(false),
    RENT(false),
    COLLEGE(false),
    COACHING(false),
    UTILITY_BILLS(false),
    TRANSPORT(false),
    STUDY(false),
    MOBILE_NET(false),
    SHOPPING(false),
    HEALTH(false),
    LOAN_GIVEN(false),
    LOAN_RETURNED(true),
    LOAN_TAKEN(true),
    LOAN_REPAID(false),
    BKASH_CASHOUT(false),
    BKASH_CASHIN(false),
    BKASH_SEND_MONEY(false),
    BKASH_RECHARGE(false),
    BKASH_PAYMENT(false),
    OTHER(false);

    val isBkashTransferCategory: Boolean
        get() = this == BKASH_CASHOUT || this == BKASH_CASHIN

    val isBkashOnlyExpenseCategory: Boolean
        get() = this == BKASH_SEND_MONEY || this == BKASH_RECHARGE || this == BKASH_PAYMENT

    val isLoanCategory: Boolean
        get() = this == LOAN_GIVEN || this == LOAN_RETURNED || this == LOAN_TAKEN || this == LOAN_REPAID

    val isTrackableLoanOrigin: Boolean
        get() = this == LOAN_GIVEN || this == LOAN_TAKEN

    val isBorrowedLoanCategory: Boolean
        get() = this == LOAN_TAKEN || this == LOAN_REPAID

    companion object {
        fun fromRaw(raw: String): TransactionCategory =
            entries.firstOrNull { it.name == raw } ?: OTHER
    }
}

enum class MessEntryType {
    BAZAR,
    FIXED_BILL,
    DEPOSIT;

    companion object {
        fun fromRaw(raw: String): MessEntryType =
            entries.firstOrNull { it.name == raw } ?: BAZAR
    }
}

@Keep
@IgnoreExtraProperties
data class PersonalTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val type: String = TransactionType.EXPENSE.name,
    val category: String = TransactionCategory.OTHER.name,
    val amount: Double = 0.0,
    val note: String = "",
    val monthKey: String = "",
    val dateMillis: Long = 0L,
    val wallet: String = WalletType.CASH.name,
    val dueDateMillis: Long = 0L,
    val loanSettled: Boolean = false,
    val settledDateMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val transactionType: TransactionType
        get() = TransactionType.fromRaw(type)

    val transactionCategory: TransactionCategory
        get() = TransactionCategory.fromRaw(category)

    val walletType: WalletType
        get() = WalletType.fromRaw(wallet)
}

@Keep
@IgnoreExtraProperties
data class MessMember(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val selfMember: Boolean = false,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MessMealEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val memberId: String = "",
    val monthKey: String = "",
    val dateKey: String = "",
    val breakfast: Double = 0.0,
    val lunch: Double = 0.0,
    val dinner: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val totalMeals: Double
        get() = breakfast + lunch + dinner
}

@Keep
@IgnoreExtraProperties
data class MessLedgerEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val monthKey: String = "",
    val entryType: String = MessEntryType.BAZAR.name,
    val title: String = "",
    val memberId: String = "",
    val amount: Double = 0.0,
    val dateMillis: Long = 0L,
    val wallet: String = WalletType.CASH.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val messType: MessEntryType
        get() = MessEntryType.fromRaw(entryType)

    val walletType: WalletType
        get() = WalletType.fromRaw(wallet)
}

data class MemberSettlement(
    val member: MessMember,
    val totalMeals: Double,
    val mealCost: Double,
    val fixedBillShare: Double,
    val totalMessCost: Double,
    val totalDeposit: Double,
    val totalBazarPaid: Double,
    val openingBalance: Double = 0.0
) {
    val netBalance: Double
        get() = totalDeposit - totalMessCost

    val closingBalance: Double
        get() = openingBalance + netBalance
}

@Keep
@IgnoreExtraProperties
data class CloudMealRateSetting(
    @DocumentId val id: String = "",
    val userId: String = "",
    val scope: String = "MONTH",
    val targetKey: String = "",
    val rate: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudMealCycleDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val label: String = "",
    val startDateKey: String = "",
    val endDateKey: String = "",
    val rate: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class MealRateCycle(
    val id: String,
    val label: String = "",
    val startDateKey: String,
    val endDateKey: String,
    val rate: Double? = null
)

data class MealCycleSummary(
    val cycle: MealRateCycle,
    val mealsInMonth: Double,
    val costInMonth: Double
)

data class MessSummary(
    val totalMeals: Double,
    val totalBazar: Double,
    val totalFixedBills: Double,
    val totalDeposits: Double,
    val mealRate: Double,
    val fixedSharePerActiveMember: Double,
    val memberSettlements: List<MemberSettlement>,
    val selfSettlement: MemberSettlement?,
    val isCustomMealRate: Boolean = false,
    val isRateConfigured: Boolean = false,
    val monthlyCustomRate: Double? = null,
    val dailyRates: Map<String, Double> = emptyMap(),
    val mealCycles: List<MealCycleSummary> = emptyList(),
    val openingBalance: Double = 0.0
) {
    val closingBalance: Double
        get() = openingBalance + (selfSettlement?.netBalance ?: (totalDeposits - (selfSettlement?.totalMessCost ?: 0.0)))

    val hasAnyPricing: Boolean
        get() = (monthlyCustomRate != null && monthlyCustomRate > 0.0) ||
            dailyRates.isNotEmpty() ||
            mealCycles.any { (it.cycle.rate ?: 0.0) > 0.0 }

    fun matchingCycleForDate(dateKey: String): MealRateCycle? =
        mealCycles.lastOrNull {
            dateKey >= it.cycle.startDateKey && dateKey <= it.cycle.endDateKey
        }?.cycle

    fun effectiveRateForDate(dateKey: String): Double? {
        dailyRates[dateKey]?.let { return it }
        matchingCycleForDate(dateKey)?.let { return it.rate }
        return monthlyCustomRate
    }
}

data class AppReleaseInfo(
    val latestVersionCode: Int = 0,
    val latestVersionName: String = "",
    val updateUrl: String = "",
    val releaseNotesBn: String = "",
    val releaseNotesEn: String = "",
    val mandatory: Boolean = false
)

data class CategoryBreakdownItem(
    val key: String,
    val amount: Double,
    val ratio: Float,
    val isMess: Boolean
)

sealed interface RecentActivityItem {
    val id: String
    val dateMillis: Long
    val amount: Double

    data class Personal(val tx: PersonalTransaction) : RecentActivityItem {
        override val id: String get() = "p_${tx.id}"
        override val dateMillis: Long get() = tx.dateMillis
        override val amount: Double get() = tx.amount
    }

    data class Mess(val entry: MessLedgerEntry, val memberName: String) : RecentActivityItem {
        override val id: String get() = "m_${entry.id}"
        override val dateMillis: Long get() = entry.dateMillis
        override val amount: Double get() = entry.amount
    }
}

enum class AppThemeMode {
    SYSTEM,
    LIGHT,
    DARK;

    companion object {
        fun fromRaw(raw: String?): AppThemeMode =
            entries.firstOrNull { it.name == raw } ?: SYSTEM
    }
}

data class BkashSummary(
    val totalReceived: Double = 0.0,
    val totalCashInFromHand: Double = 0.0,
    val totalCashOutToHand: Double = 0.0,
    val totalPersonalSpent: Double = 0.0,
    val totalMessPaid: Double = 0.0,
    val openingBalance: Double = 0.0
) {
    val totalDirectSpent: Double get() = totalPersonalSpent + totalMessPaid
    val balance: Double get() = openingBalance + totalReceived + totalCashInFromHand - totalCashOutToHand - totalDirectSpent
}

data class MonthlyRollup(
    val monthKey: String,
    val monthNumber: Int,
    val openingCashInHand: Double,
    val openingBkashBalance: Double,
    val openingMessBalance: Double,
    val totalIncome: Double,
    val personalExpenses: Double,
    val messDepositsPaid: Double,
    val messCost: Double,
    val totalMeals: Double,
    val totalSpent: Double,
    val closingCashInHand: Double,
    val closingBkashBalance: Double,
    val closingMessBalance: Double,
    val bkashReceived: Double,
    val bkashSpent: Double,
    val loanGiven: Double,
    val loanReturned: Double,
    val loanTaken: Double,
    val loanRepaid: Double,
    val entryCount: Int
)

data class YearlySummary(
    val year: String,
    val openingCashInHand: Double,
    val openingBkashBalance: Double,
    val openingMessBalance: Double,
    val closingCashInHand: Double,
    val closingBkashBalance: Double,
    val closingMessBalance: Double,
    val totalIncome: Double,
    val totalCashIncome: Double,
    val totalBkashReceived: Double,
    val totalPersonalExpenses: Double,
    val totalCashPersonalExpenses: Double,
    val totalBkashDirectSpent: Double,
    val totalBkashCashInFromHand: Double,
    val totalBkashCashOutToHand: Double,
    val totalMessDepositsPaid: Double,
    val totalMessCost: Double,
    val totalMessMeals: Double,
    val totalMessFixedBills: Double,
    val totalYearSpent: Double,
    val netYearSavings: Double,
    val totalLoanGiven: Double,
    val totalLoanReturned: Double,
    val totalLoanTaken: Double,
    val totalLoanRepaid: Double,
    val unsettledLentAmount: Double,
    val unsettledBorrowedAmount: Double,
    val months: List<MonthlyRollup>,
    val spendingMix: List<CategoryBreakdownItem>,
    val yearLoans: List<PersonalTransaction>
)

data class DashboardData(
    val selectedMonthKey: String,
    val selectedDateKey: String,
    val members: List<MessMember>,
    val monthMeals: List<MessMealEntry>,
    val monthMessEntries: List<MessLedgerEntry>,
    val monthPersonalTransactions: List<PersonalTransaction>,
    val messSummary: MessSummary,
    val bkashSummary: BkashSummary = BkashSummary(),
    val overdueLoans: List<PersonalTransaction> = emptyList(),
    val allPendingLoans: List<PersonalTransaction> = emptyList(),
    val carriedLoans: List<PersonalTransaction> = emptyList(),
    val openingCashInHand: Double = 0.0,
    val totalPersonalIncome: Double,
    val totalPersonalExpenses: Double,
    val myMessDepositsPaid: Double,
    val myMessCost: Double,
    val cashInHand: Double,
    val totalMonthSpent: Double,
    val spendingMix: List<CategoryBreakdownItem>,
    val recentActivities: List<RecentActivityItem>,
    val yearlySummary: YearlySummary? = null
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
