package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.Fastfood
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.localization.AppLanguage
import com.example.data.localization.AppStrings
import com.example.data.localization.LedgerFormatter
import com.example.data.model.CategoryBreakdownItem
import com.example.data.model.DashboardData
import com.example.data.model.MessEntryType
import com.example.data.model.MonthlyRollup
import com.example.data.model.PeriodMode
import com.example.data.model.PersonalTransaction
import com.example.data.model.RecentActivityItem
import com.example.data.model.TransactionCategory
import com.example.data.model.TransactionType
import com.example.data.model.WalletType
import com.example.data.model.YearlySummary
import com.example.ui.components.AnimatedDecimalText
import com.example.ui.components.AnimatedTakaText
import com.example.ui.components.BkashAccent
import com.example.ui.components.BkashWalletCard
import com.example.ui.components.DayGroupHeader
import com.example.ui.components.EmptyLedgerState
import com.example.ui.components.EntryMode
import com.example.ui.components.LoanSummaryBanner
import com.example.ui.components.MessEntryCard
import com.example.ui.components.OverdueLoansNoticeCard
import com.example.ui.components.PeriodModeSwitcher
import com.example.ui.components.PersonalTransactionCard
import com.example.ui.components.SheetTarget
import com.example.ui.components.categoryColor
import com.example.ui.components.rememberSoftPressScale
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.ExpenseRose
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.TabularAmountLarge
import com.example.ui.theme.TabularAmountMedium
import com.example.ui.theme.TabularAmountSmall
import kotlin.math.abs

private enum class DetailedLedgerFilter {
    ALL,
    INCOME,
    MESS_PAID,
    OUTSIDE_EXPENSE
}

@Composable
fun OverviewScreen(
    data: DashboardData,
    strings: AppStrings,
    onOpenSheet: (SheetTarget) -> Unit,
    onDeletePersonal: (String) -> Unit,
    onDeleteMess: (String) -> Unit,
    onSettleLoan: (PersonalTransaction) -> Unit,
    onGoToMessMeals: () -> Unit,
    onGoToPdfReport: () -> Unit,
    modifier: Modifier = Modifier,
    periodMode: PeriodMode = PeriodMode.MONTHLY,
    onPeriodModeChange: (PeriodMode) -> Unit = {},
    onShiftYear: (Int) -> Unit = {},
    onSelectMonthKey: (String) -> Unit = {}
) {
    var detailFilter by remember { mutableStateOf(DetailedLedgerFilter.ALL) }
    val nowMillis = remember(data) { System.currentTimeMillis() }
    val filteredActivities = remember(data.recentActivities, detailFilter) {
        when (detailFilter) {
            DetailedLedgerFilter.ALL -> data.recentActivities
            DetailedLedgerFilter.INCOME -> data.recentActivities.filter {
                it is RecentActivityItem.Personal && it.tx.transactionType == TransactionType.INCOME
            }
            DetailedLedgerFilter.MESS_PAID -> data.recentActivities.filterIsInstance<RecentActivityItem.Mess>()
            DetailedLedgerFilter.OUTSIDE_EXPENSE -> data.recentActivities.filter {
                it is RecentActivityItem.Personal &&
                    it.tx.transactionType == TransactionType.EXPENSE &&
                    !it.tx.transactionCategory.isBkashTransferCategory
            }
        }
    }
    val groupedActivities = remember(filteredActivities) {
        filteredActivities.groupBy { LedgerFormatter.dateKeyFromMillis(it.dateMillis) }
            .entries
            .sortedByDescending { it.key }
            .map { (dayKey, items) ->
                val daySpent = items.sumOf { item ->
                    when (item) {
                        is RecentActivityItem.Personal ->
                            if (item.tx.transactionType == TransactionType.EXPENSE &&
                                !item.tx.transactionCategory.isBkashTransferCategory
                            ) item.tx.amount else 0.0
                        is RecentActivityItem.Mess -> item.entry.amount
                    }
                }
                Triple(dayKey, daySpent, items)
            }
    }
    val categoryTotals = remember(data) {
        val personalExpenses = data.monthPersonalTransactions
            .filter {
                it.transactionType == TransactionType.EXPENSE &&
                    !it.transactionCategory.isBkashTransferCategory
            }
        val fixedBills = data.monthMessEntries.filter { it.messType == MessEntryType.FIXED_BILL }
        val rentBillTotal = fixedBills
            .filter {
                val t = it.title.lowercase()
                t.contains("rent") || t.contains("seat") || t.contains("vara") || t.contains("ভাড়া")
            }
            .sumOf { it.amount }
        val utilityBillTotal = (data.messSummary.totalFixedBills - rentBillTotal).coerceAtLeast(0.0)
        val foodTotal = personalExpenses
            .filter { it.transactionCategory == TransactionCategory.FOOD_TEA }
            .sumOf { it.amount }
        val rentTotal = personalExpenses
            .filter { it.transactionCategory == TransactionCategory.RENT }
            .sumOf { it.amount } + rentBillTotal
        val collegeTotal = personalExpenses
            .filter { it.transactionCategory == TransactionCategory.COLLEGE }
            .sumOf { it.amount }
        val coachingTotal = personalExpenses
            .filter { it.transactionCategory == TransactionCategory.COACHING }
            .sumOf { it.amount }
        val transportTotal = personalExpenses
            .filter { it.transactionCategory == TransactionCategory.TRANSPORT }
            .sumOf { it.amount }
        val medicalTotal = personalExpenses
            .filter { it.transactionCategory == TransactionCategory.HEALTH }
            .sumOf { it.amount }
        val utilityTotal = personalExpenses
            .filter {
                it.transactionCategory == TransactionCategory.UTILITY_BILLS ||
                    it.transactionCategory == TransactionCategory.MOBILE_NET ||
                    it.transactionCategory == TransactionCategory.BKASH_RECHARGE
            }
            .sumOf { it.amount } + utilityBillTotal
        val shoppingTotal = personalExpenses
            .filter {
                it.transactionCategory == TransactionCategory.SHOPPING ||
                    it.transactionCategory == TransactionCategory.BKASH_PAYMENT
            }
            .sumOf { it.amount }

        DashboardCategoryTotals(
            food = foodTotal,
            rent = rentTotal,
            college = collegeTotal,
            coaching = coachingTotal,
            transport = transportTotal,
            medical = medicalTotal,
            utilityBills = utilityTotal,
            shopping = shoppingTotal
        )
    }
    val totalLoanGiven = remember(data.monthPersonalTransactions) {
        data.monthPersonalTransactions
            .filter { it.transactionCategory == TransactionCategory.LOAN_GIVEN }
            .sumOf { it.amount }
    }
    val totalLoanReturned = remember(data.monthPersonalTransactions) {
        data.monthPersonalTransactions
            .filter { it.transactionCategory == TransactionCategory.LOAN_RETURNED }
            .sumOf { it.amount }
    }
    val totalLoanTaken = remember(data.monthPersonalTransactions) {
        data.monthPersonalTransactions
            .filter { it.transactionCategory == TransactionCategory.LOAN_TAKEN }
            .sumOf { it.amount }
    }
    val totalLoanRepaid = remember(data.monthPersonalTransactions) {
        data.monthPersonalTransactions
            .filter { it.transactionCategory == TransactionCategory.LOAN_REPAID }
            .sumOf { it.amount }
    }
    val pendingReceivable = remember(data.allPendingLoans) {
        data.allPendingLoans
            .filter { it.transactionCategory == TransactionCategory.LOAN_GIVEN }
            .sumOf { it.amount }
    }
    val pendingPayable = remember(data.allPendingLoans) {
        data.allPendingLoans
            .filter { it.transactionCategory == TransactionCategory.LOAN_TAKEN }
            .sumOf { it.amount }
    }
    val unsettledCarriedCount = remember(data.carriedLoans) {
        data.carriedLoans.count { !it.loanSettled }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 720.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "overview_period_switcher", contentType = "period_switcher") {
            PeriodModeSwitcher(
                periodMode = periodMode,
                strings = strings,
                onPeriodModeChange = onPeriodModeChange
            )
        }

        if (periodMode == PeriodMode.YEARLY && data.yearlySummary != null) {
            val yearly = data.yearlySummary
            item(key = "yearly_header_stepper", contentType = "year_stepper") {
                YearStepperCard(
                    year = yearly.year,
                    strings = strings,
                    onPrevYear = { onShiftYear(-1) },
                    onNextYear = { onShiftYear(1) }
                )
            }

            item(key = "yearly_hero", contentType = "yearly_hero") {
                YearlyHeroSummaryCard(
                    yearly = yearly,
                    strings = strings
                )
            }

            item(key = "yearly_bar_chart", contentType = "yearly_chart") {
                YearlyMonthlyComparisonChartCard(
                    yearly = yearly,
                    strings = strings
                )
            }

            item(key = "yearly_cash_reconciliation", contentType = "yearly_reconciliation") {
                YearlyCashReconciliationCard(
                    yearly = yearly,
                    strings = strings
                )
            }

            item(key = "yearly_mess_reconciliation", contentType = "yearly_mess") {
                YearlyMessReconciliationCard(
                    yearly = yearly,
                    strings = strings
                )
            }

            if (yearly.spendingMix.isNotEmpty()) {
                item(key = "yearly_spending_mix", contentType = "spending_mix") {
                    SpendingMixCard(
                        spendingMix = yearly.spendingMix,
                        strings = strings
                    )
                }
            }

            if (yearly.totalLoanGiven > 0.0 ||
                yearly.totalLoanReturned > 0.0 ||
                yearly.totalLoanTaken > 0.0 ||
                yearly.totalLoanRepaid > 0.0 ||
                yearly.yearLoans.isNotEmpty()
            ) {
                item(key = "yearly_loan_banner", contentType = "loan_banner") {
                    LoanSummaryBanner(
                        totalLent = yearly.totalLoanGiven,
                        totalReturned = yearly.totalLoanReturned,
                        strings = strings,
                        onLendClick = { onOpenSheet(SheetTarget.Create(EntryMode.LOAN_GIVEN)) },
                        onReturnClick = { onOpenSheet(SheetTarget.Create(EntryMode.LOAN_RETURNED)) },
                        totalBorrowed = yearly.totalLoanTaken,
                        totalRepaid = yearly.totalLoanRepaid,
                        carriedCount = yearly.yearLoans.count {
                            !it.loanSettled && it.monthKey.isNotBlank() && it.monthKey < "${yearly.year}-01"
                        },
                        pendingReceivable = yearly.unsettledLentAmount,
                        pendingPayable = yearly.unsettledBorrowedAmount,
                        onBorrowClick = { onOpenSheet(SheetTarget.Create(EntryMode.LOAN_TAKEN)) },
                        onRepayClick = { onOpenSheet(SheetTarget.Create(EntryMode.LOAN_REPAID)) }
                    )
                }
                if (yearly.yearLoans.isNotEmpty()) {
                    item(key = "yearly_loans_hdr", contentType = "section_header") {
                        Text(
                            text = "${strings.yearlyLoanLedgerTitle} (${yearly.yearLoans.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                    items(
                        items = yearly.yearLoans,
                        key = { "yr_loan_${it.id}" },
                        contentType = { "personal_tx" }
                    ) { loan ->
                        val isCarried = loan.monthKey.isNotBlank() && loan.monthKey < "${yearly.year}-01"
                        PersonalTransactionCard(
                            tx = loan,
                            strings = strings,
                            onClick = { onOpenSheet(SheetTarget.EditPersonal(loan)) },
                            onDelete = { onDeletePersonal(loan.id) },
                            onReturnLoan = if (loan.transactionCategory.isTrackableLoanOrigin && !loan.loanSettled) {
                                { onSettleLoan(loan) }
                            } else null,
                            nowMillis = nowMillis,
                            isCarriedFromPrior = isCarried
                        )
                    }
                }
            }

            item(key = "yearly_months_hdr", contentType = "section_header") {
                Column(
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    Text(
                        text = "${strings.yearlyBreakdownTitle} (${yearly.year})",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = strings.yearlyTapMonthHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            items(
                items = yearly.months,
                key = { "yr_month_${it.monthKey}" },
                contentType = { "yearly_month_row" }
            ) { rollup ->
                YearlyMonthRollupCard(
                    rollup = rollup,
                    strings = strings,
                    onClick = {
                        onSelectMonthKey(rollup.monthKey)
                        onPeriodModeChange(PeriodMode.MONTHLY)
                    }
                )
            }

            item(key = "yearly_pdf_cta", contentType = "yearly_pdf_cta") {
                OutlinedButton(
                    onClick = onGoToPdfReport,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("yearly_go_pdf_button")
                ) {
                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("${strings.yearlyPdfReportTitle} (PDF)")
                }
            }

            item(key = "yearly_credit_footer", contentType = "footer") {
                Text(
                    text = "${strings.appTitle} • ${strings.creditLabel}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp, bottom = 4.dp)
                        .testTag("overview_credit_footer")
                )
            }
        } else {
        // 1. Hero Cash-in-Hand + bKash Wallet Card
        item(key = "overview_hero", contentType = "hero_card") {
            HeroCashWalletCard(
                cashInHand = data.cashInHand,
                bkashBalance = data.bkashSummary.balance,
                openingCashInHand = data.openingCashInHand,
                openingBkashBalance = data.bkashSummary.openingBalance,
                monthlyIncome = data.totalPersonalIncome,
                personalExpenses = data.totalPersonalExpenses,
                messPaid = data.myMessDepositsPaid,
                strings = strings
            )
        }

        // Overdue Loan Reminder Alert (in-app notice)
        if (data.overdueLoans.isNotEmpty()) {
            item(key = "overview_overdue_loans", contentType = "overdue_loans") {
                OverdueLoansNoticeCard(
                    overdueLoans = data.overdueLoans,
                    strings = strings,
                    onSettleLoan = onSettleLoan
                )
            }
        }

        // 2. Quick Actions Row
        item(key = "overview_quick_actions", contentType = "quick_actions") {
            QuickActionStrip(
                strings = strings,
                onIncome = {
                    onOpenSheet(
                        SheetTarget.Create(
                            initialMode = EntryMode.INCOME,
                            initialCategory = TransactionCategory.ALLOWANCE
                        )
                    )
                },
                onOutsideFood = {
                    onOpenSheet(
                        SheetTarget.Create(
                            initialMode = EntryMode.EXPENSE,
                            initialCategory = TransactionCategory.FOOD_TEA
                        )
                    )
                },
                onExpense = { onOpenSheet(SheetTarget.Create(EntryMode.EXPENSE)) },
                onMessDeposit = { onOpenSheet(SheetTarget.Create(EntryMode.DEPOSIT)) },
                onLoan = { onOpenSheet(SheetTarget.Create(EntryMode.LOAN_GIVEN)) },
                onPdfReport = onGoToPdfReport
            )
        }

        // 3. Crystal-Clear Mess Food & Settlement Card
        item(key = "overview_mess_card", contentType = "mess_card") {
            MessFoodSettlementCard(
                data = data,
                strings = strings,
                onLogMeal = onGoToMessMeals,
                onPayMess = { onOpenSheet(SheetTarget.Create(EntryMode.DEPOSIT)) }
            )
        }

        // bKash Chart Card
        item(key = "overview_bkash", contentType = "bkash_card") {
            BkashWalletCard(
                bkash = data.bkashSummary,
                strings = strings,
                onReceiveBkash = {
                    onOpenSheet(
                        SheetTarget.Create(
                            initialMode = EntryMode.INCOME,
                            initialCategory = TransactionCategory.ALLOWANCE,
                            initialWallet = WalletType.BKASH
                        )
                    )
                },
                onCashInBkash = {
                    onOpenSheet(
                        SheetTarget.Create(
                            initialMode = EntryMode.BKASH_CASHIN,
                            initialCategory = TransactionCategory.BKASH_CASHIN,
                            initialWallet = WalletType.BKASH
                        )
                    )
                },
                onCashOutBkash = {
                    onOpenSheet(
                        SheetTarget.Create(
                            initialMode = EntryMode.BKASH_CASHOUT,
                            initialCategory = TransactionCategory.BKASH_CASHOUT,
                            initialWallet = WalletType.BKASH
                        )
                    )
                },
                onSpendBkash = { cat ->
                    onOpenSheet(
                        SheetTarget.Create(
                            initialMode = EntryMode.BKASH_SPEND,
                            initialCategory = cat,
                            initialWallet = WalletType.BKASH
                        )
                    )
                }
            )
        }

        if (totalLoanGiven > 0.0 ||
            totalLoanReturned > 0.0 ||
            totalLoanTaken > 0.0 ||
            totalLoanRepaid > 0.0 ||
            data.carriedLoans.isNotEmpty() ||
            data.allPendingLoans.isNotEmpty()
        ) {
            item(key = "overview_loan_banner", contentType = "loan_banner") {
                LoanSummaryBanner(
                    totalLent = totalLoanGiven,
                    totalReturned = totalLoanReturned,
                    strings = strings,
                    onLendClick = { onOpenSheet(SheetTarget.Create(EntryMode.LOAN_GIVEN)) },
                    onReturnClick = { onOpenSheet(SheetTarget.Create(EntryMode.LOAN_RETURNED)) },
                    totalBorrowed = totalLoanTaken,
                    totalRepaid = totalLoanRepaid,
                    carriedCount = unsettledCarriedCount,
                    pendingReceivable = pendingReceivable,
                    pendingPayable = pendingPayable,
                    onBorrowClick = { onOpenSheet(SheetTarget.Create(EntryMode.LOAN_TAKEN)) },
                    onRepayClick = { onOpenSheet(SheetTarget.Create(EntryMode.LOAN_REPAID)) }
                )
            }
        }

        if (data.carriedLoans.isNotEmpty()) {
            item(key = "overview_carried_loans_hdr", contentType = "section_header") {
                Text(
                    text = "${strings.carriedLoansTitle} (${data.carriedLoans.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            items(
                items = data.carriedLoans,
                key = { "carried_${it.id}" },
                contentType = { "personal_tx" }
            ) { loan ->
                PersonalTransactionCard(
                    tx = loan,
                    strings = strings,
                    onClick = { onOpenSheet(SheetTarget.EditPersonal(loan)) },
                    onDelete = { onDeletePersonal(loan.id) },
                    onReturnLoan = if (loan.transactionCategory.isTrackableLoanOrigin && !loan.loanSettled) {
                        { onSettleLoan(loan) }
                    } else {
                        null
                    },
                    nowMillis = nowMillis,
                    isCarriedFromPrior = true
                )
            }
        }

        // 4. Expense Categories (Food, Rent, College, Coaching, Transport, Medical, Shopping, Mobile/Net)
        item(key = "overview_categories", contentType = "categories_grid") {
            FeaturedCategoriesSection(
                totals = categoryTotals,
                strings = strings,
                onCategoryTap = { category ->
                    onOpenSheet(SheetTarget.Create(EntryMode.EXPENSE, category))
                }
            )
        }

        // 5. Spending Mix Breakdown Bar
        if (data.spendingMix.isNotEmpty()) {
            item(key = "overview_spending_mix", contentType = "spending_mix") {
                SpendingMixCard(
                    spendingMix = data.spendingMix,
                    strings = strings
                )
            }
        }

        // 6. Detailed Itemized Monthly Ledger
        item(key = "overview_detail_hdr", contentType = "section_header") {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 4.dp)
            ) {
                Text(
                    text = "${strings.recentActivityTitle} (${filteredActivities.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = detailFilter == DetailedLedgerFilter.ALL,
                        onClick = { detailFilter = DetailedLedgerFilter.ALL },
                        label = { Text(strings.filterAll) },
                        modifier = Modifier.testTag("overview_filter_all")
                    )
                    FilterChip(
                        selected = detailFilter == DetailedLedgerFilter.INCOME,
                        onClick = { detailFilter = DetailedLedgerFilter.INCOME },
                        label = { Text(strings.filterIncome) },
                        modifier = Modifier.testTag("overview_filter_income")
                    )
                    FilterChip(
                        selected = detailFilter == DetailedLedgerFilter.MESS_PAID,
                        onClick = { detailFilter = DetailedLedgerFilter.MESS_PAID },
                        label = { Text(strings.filterMessPaid) },
                        modifier = Modifier.testTag("overview_filter_mess")
                    )
                    FilterChip(
                        selected = detailFilter == DetailedLedgerFilter.OUTSIDE_EXPENSE,
                        onClick = { detailFilter = DetailedLedgerFilter.OUTSIDE_EXPENSE },
                        label = { Text(strings.filterExpenseOnly) },
                        modifier = Modifier.testTag("overview_filter_expense")
                    )
                }
            }
        }

        if (filteredActivities.isEmpty()) {
            item(key = "overview_empty", contentType = "empty_state") {
                EmptyLedgerState(
                    title = strings.emptyOverviewTitle,
                    body = strings.emptyOverviewBody,
                    ctaLabel = strings.addFirstEntry,
                    onCtaClick = {
                        onOpenSheet(SheetTarget.Create(EntryMode.EXPENSE))
                    }
                )
            }
        } else {
            groupedActivities.forEach { (dayKey, daySpent, dayItems) ->
                item(key = "overview_day_hdr_$dayKey", contentType = "day_header") {
                    DayGroupHeader(
                        dateKey = dayKey,
                        daySpent = daySpent,
                        strings = strings
                    )
                }
                items(
                    items = dayItems,
                    key = { it.id },
                    contentType = { if (it is RecentActivityItem.Personal) "personal_tx" else "mess_entry" }
                ) { item ->
                    Box(
                        modifier = Modifier.animateItem(
                            fadeInSpec = tween(160, easing = FastOutSlowInEasing),
                            placementSpec = spring(stiffness = Spring.StiffnessMediumLow),
                            fadeOutSpec = tween(120, easing = FastOutSlowInEasing)
                        )
                    ) {
                        when (item) {
                            is RecentActivityItem.Personal -> PersonalTransactionCard(
                                tx = item.tx,
                                strings = strings,
                                onClick = { onOpenSheet(SheetTarget.EditPersonal(item.tx)) },
                                onDelete = { onDeletePersonal(item.tx.id) },
                                onReturnLoan = if (item.tx.transactionCategory.isTrackableLoanOrigin && !item.tx.loanSettled) {
                                    { onSettleLoan(item.tx) }
                                } else {
                                    null
                                },
                                nowMillis = nowMillis
                            )
                            is RecentActivityItem.Mess -> MessEntryCard(
                                entry = item.entry,
                                memberName = item.memberName,
                                strings = strings,
                                onClick = { onOpenSheet(SheetTarget.EditMess(item.entry)) },
                                onDelete = { onDeleteMess(item.entry.id) }
                            )
                        }
                    }
                }
            }
        }

        item(key = "overview_credit_footer", contentType = "footer") {
            Text(
                text = "${strings.appTitle} • ${strings.creditLabel}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 4.dp)
                    .testTag("overview_credit_footer")
            )
        }
        }
    }
}

private data class DashboardCategoryTotals(
    val food: Double,
    val rent: Double,
    val college: Double,
    val coaching: Double,
    val transport: Double,
    val medical: Double,
    val utilityBills: Double,
    val shopping: Double
)

@Composable
private fun HeroCashWalletCard(
    cashInHand: Double,
    bkashBalance: Double,
    openingCashInHand: Double,
    openingBkashBalance: Double,
    monthlyIncome: Double,
    personalExpenses: Double,
    messPaid: Double,
    strings: AppStrings
) {
    val hasOpening = abs(openingCashInHand) > 0.5 || abs(openingBkashBalance) > 0.5
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(Brush.linearGradient(colors = listOf(EmeraldPrimary, EmeraldDark)))
            .testTag("hero_cash_card")
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            drawCircle(
                color = Color.White.copy(alpha = 0.08f),
                radius = size.minDimension * 0.55f,
                center = Offset(size.width * 0.92f, size.height * 0.14f)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.05f),
                radius = size.minDimension * 0.4f,
                center = Offset(size.width * 0.12f, size.height * 0.95f)
            )
        }

        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AccountBalanceWallet,
                            contentDescription = null,
                            tint = Color(0xFFA7F3D0),
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = strings.cashInHand,
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White.copy(alpha = 0.92f)
                        )
                    }
                    AnimatedTakaText(
                        amount = cashInHand,
                        style = TabularAmountLarge,
                        color = if (cashInHand < 0.0) Color(0xFFFECACA) else Color.White
                    )
                    Text(
                        text = strings.cashInHandFormula,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(Modifier.width(10.dp))

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = BkashAccent.copy(alpha = 0.25f),
                    modifier = Modifier.border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(14.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = strings.bkashBalanceLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFFBCFE8),
                            maxLines = 1
                        )
                        AnimatedTakaText(
                            amount = bkashBalance,
                            style = TabularAmountMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }

            if (hasOpening) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color.White.copy(alpha = 0.14f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("hero_carry_forward_strip")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "${strings.openingBalanceLabel}: ${strings.walletCashLabel} ${LedgerFormatter.formatTaka(openingCashInHand)} • ${strings.walletBkashLabel} ${LedgerFormatter.formatTaka(openingBkashBalance)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFFA7F3D0),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = strings.carryForwardHint,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.78f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HeroStatPill(
                    label = strings.totalIncome,
                    amount = monthlyIncome,
                    valueColor = Color(0xFFA7F3D0),
                    modifier = Modifier.weight(1f)
                )
                HeroStatPill(
                    label = strings.personalExpense,
                    amount = personalExpenses,
                    valueColor = Color(0xFFFDE68A),
                    modifier = Modifier.weight(1f)
                )
                HeroStatPill(
                    label = strings.messFoodPaidLabel,
                    amount = messPaid,
                    valueColor = Color.White,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun HeroStatPill(
    label: String,
    amount: Double,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color.White.copy(alpha = 0.12f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.78f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            AnimatedTakaText(
                amount = amount,
                style = TabularAmountSmall,
                color = valueColor,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun QuickActionStrip(
    strings: AppStrings,
    onIncome: () -> Unit,
    onOutsideFood: () -> Unit,
    onExpense: () -> Unit,
    onMessDeposit: () -> Unit,
    onLoan: () -> Unit,
    onPdfReport: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        QuickActionPill(
            icon = Icons.Rounded.ArrowDownward,
            label = strings.quickActionIncome,
            tint = IncomeGreen,
            tag = "quick_action_income",
            onClick = onIncome
        )
        QuickActionPill(
            icon = Icons.Rounded.Fastfood,
            label = strings.quickActionOutsideFood,
            tint = MaterialTheme.colorScheme.tertiary,
            tag = "quick_action_outside_food",
            onClick = onOutsideFood
        )
        QuickActionPill(
            icon = Icons.Rounded.ArrowUpward,
            label = strings.quickActionExpense,
            tint = ExpenseRose,
            tag = "quick_action_expense",
            onClick = onExpense
        )
        QuickActionPill(
            icon = Icons.Rounded.Savings,
            label = strings.quickActionMess,
            tint = MaterialTheme.colorScheme.primary,
            tag = "quick_action_mess",
            onClick = onMessDeposit
        )
        QuickActionPill(
            icon = Icons.Rounded.SwapHoriz,
            label = strings.quickActionLoan,
            tint = Color(0xFFD97706),
            tag = "quick_action_loan",
            onClick = onLoan
        )
        QuickActionPill(
            icon = Icons.Rounded.PictureAsPdf,
            label = strings.quickActionPdf,
            tint = Color(0xFF0284C7),
            tag = "quick_action_pdf",
            onClick = onPdfReport
        )
    }
}

@Composable
private fun QuickActionPill(
    icon: ImageVector,
    label: String,
    tint: Color,
    tag: String,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val scale by rememberSoftPressScale(interactionSource, pressedScale = 0.95f)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .clickable(interactionSource = interactionSource, indication = ripple(), onClick = onClick)
            .minimumInteractiveComponentSize()
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = tint,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun MessFoodSettlementCard(
    data: DashboardData,
    strings: AppStrings,
    onLogMeal: () -> Unit,
    onPayMess: () -> Unit
) {
    val selfNet = data.messSummary.closingBalance
    val isRefundable = selfNet > 0.5
    val isDue = selfNet < -0.5

    val statusBg by animateColorAsState(
        targetValue = when {
            isRefundable -> MaterialTheme.colorScheme.primaryContainer
            isDue -> MaterialTheme.colorScheme.errorContainer
            else -> MaterialTheme.colorScheme.surfaceVariant
        },
        animationSpec = tween(280, easing = FastOutSlowInEasing),
        label = "status_bg"
    )
    val statusTextColor by animateColorAsState(
        targetValue = when {
            isRefundable -> IncomeGreen
            isDue -> ExpenseRose
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = tween(280, easing = FastOutSlowInEasing),
        label = "status_fg"
    )
    val statusTitle = when {
        isRefundable -> strings.youWillGetBackLabel
        isDue -> strings.youNeedToPayLabel
        else -> strings.messBalance
    }
    val mealFoodCost = data.messSummary.selfSettlement?.mealCost ?: data.messSummary.totalBazar

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.large)
            .testTag("mess_settlement_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Restaurant,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = strings.messSummaryCardTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = statusBg
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(
                            text = statusTitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = statusTextColor
                        )
                        if (isRefundable || isDue) {
                            AnimatedTakaText(
                                amount = abs(selfNet),
                                style = TabularAmountSmall,
                                fontWeight = FontWeight.Bold,
                                color = statusTextColor
                            )
                        } else {
                            Text(
                                text = strings.settled,
                                style = TabularAmountSmall,
                                fontWeight = FontWeight.Bold,
                                color = statusTextColor
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AnimatedTakaTile(
                    label = strings.messFoodPaidLabel,
                    amount = data.myMessDepositsPaid,
                    valueColor = IncomeGreen,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = strings.mealsEatenLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        AnimatedDecimalText(
                            value = data.messSummary.totalMeals,
                            style = TabularAmountMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            val explicitMonthlyRate = data.messSummary.monthlyCustomRate?.takeIf { it > 0.0 }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (explicitMonthlyRate != null) {
                    val rateLabel = "${strings.mealRateLabel} (${strings.customRateBadge})"
                    AnimatedTakaTile(
                        label = rateLabel,
                        amount = explicitMonthlyRate,
                        valueColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    AnimatedTakaTile(
                        label = strings.activeRoommatesLabel,
                        amount = mealFoodCost,
                        valueColor = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                } else if (data.messSummary.hasAnyPricing || mealFoodCost > 0.0) {
                    AnimatedTakaTile(
                        label = strings.activeRoommatesLabel,
                        amount = mealFoodCost,
                        valueColor = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = Color(0xFFD97706).copy(alpha = 0.1f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = strings.mealRateNotSetLabel,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFFB45309)
                            )
                            Text(
                                text = strings.setRateAtMonthEndHint,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (abs(data.messSummary.openingBalance) > 0.5) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.openingBalanceLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = LedgerFormatter.formatTaka(data.messSummary.openingBalance, showSign = true),
                        style = TabularAmountSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (data.messSummary.openingBalance >= 0.0) IncomeGreen else ExpenseRose
                    )
                }
            }

            if (data.messSummary.totalFixedBills > 0.0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${strings.fixedBillsLabel}: ${LedgerFormatter.formatTaka(data.messSummary.totalFixedBills)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${strings.totalMessExpenses}: ${LedgerFormatter.formatTaka(data.myMessCost)}",
                        style = TabularAmountSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onLogMeal,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("overview_log_meal_button")
                ) {
                    Icon(Icons.Rounded.Restaurant, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.quickActionMeal, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Button(
                    onClick = onPayMess,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("overview_pay_mess_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.quickActionMess, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun FeaturedCategoriesSection(
    totals: DashboardCategoryTotals,
    strings: AppStrings,
    onCategoryTap: (TransactionCategory) -> Unit
) {
    val p = MaterialTheme.colorScheme.primary
    val t = MaterialTheme.colorScheme.tertiary
    val s = MaterialTheme.colorScheme.secondary
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = strings.featuredCategoriesTitle,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CategoryCard(
                icon = Icons.Rounded.Home,
                label = strings.categoryRentLabel,
                amount = totals.rent,
                accentColor = categoryColor(TransactionCategory.RENT.name, p, t, s),
                tag = "cat_card_rent",
                onClick = { onCategoryTap(TransactionCategory.RENT) },
                modifier = Modifier.weight(1f)
            )
            CategoryCard(
                icon = Icons.Rounded.Fastfood,
                label = strings.categoryFoodLabel,
                amount = totals.food,
                accentColor = categoryColor(TransactionCategory.FOOD_TEA.name, p, t, s),
                tag = "cat_card_food",
                onClick = { onCategoryTap(TransactionCategory.FOOD_TEA) },
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CategoryCard(
                icon = Icons.Rounded.School,
                label = strings.categoryCollegeLabel,
                amount = totals.college,
                accentColor = categoryColor(TransactionCategory.COLLEGE.name, p, t, s),
                tag = "cat_card_college",
                onClick = { onCategoryTap(TransactionCategory.COLLEGE) },
                modifier = Modifier.weight(1f)
            )
            CategoryCard(
                icon = Icons.AutoMirrored.Rounded.MenuBook,
                label = strings.categoryCoachingLabel,
                amount = totals.coaching,
                accentColor = categoryColor(TransactionCategory.COACHING.name, p, t, s),
                tag = "cat_card_coaching",
                onClick = { onCategoryTap(TransactionCategory.COACHING) },
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CategoryCard(
                icon = Icons.Rounded.DirectionsBus,
                label = strings.categoryTransportLabel,
                amount = totals.transport,
                accentColor = categoryColor(TransactionCategory.TRANSPORT.name, p, t, s),
                tag = "cat_card_transport",
                onClick = { onCategoryTap(TransactionCategory.TRANSPORT) },
                modifier = Modifier.weight(1f)
            )
            CategoryCard(
                icon = Icons.Rounded.LocalHospital,
                label = strings.categoryMedicalLabel,
                amount = totals.medical,
                accentColor = categoryColor(TransactionCategory.HEALTH.name, p, t, s),
                tag = "cat_card_medical",
                onClick = { onCategoryTap(TransactionCategory.HEALTH) },
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CategoryCard(
                icon = Icons.Rounded.ShoppingBag,
                label = strings.categoryShoppingLabel,
                amount = totals.shopping,
                accentColor = categoryColor(TransactionCategory.SHOPPING.name, p, t, s),
                tag = "cat_card_shopping",
                onClick = { onCategoryTap(TransactionCategory.SHOPPING) },
                modifier = Modifier.weight(1f)
            )
            CategoryCard(
                icon = Icons.Rounded.Wifi,
                label = strings.categoryLabel(TransactionCategory.MOBILE_NET),
                amount = totals.utilityBills,
                accentColor = categoryColor(TransactionCategory.MOBILE_NET.name, p, t, s),
                tag = "cat_card_mobile_net",
                onClick = { onCategoryTap(TransactionCategory.MOBILE_NET) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun CategoryCard(
    icon: ImageVector,
    label: String,
    amount: Double,
    accentColor: Color,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val scale by rememberSoftPressScale(interactionSource, pressedScale = 0.965f)

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.medium)
            .clip(MaterialTheme.shapes.medium)
            .clickable(interactionSource = interactionSource, indication = ripple(), onClick = onClick)
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accentColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = accentColor,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                AnimatedTakaText(
                    amount = amount,
                    style = TabularAmountSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun AnimatedTakaTile(
    label: String,
    amount: Double,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            AnimatedTakaText(
                amount = amount,
                style = TabularAmountMedium,
                color = valueColor,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SpendingMixCard(
    spendingMix: List<CategoryBreakdownItem>,
    strings: AppStrings
) {
    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val secondary = MaterialTheme.colorScheme.secondary
    val totalAmount = remember(spendingMix) { spendingMix.sumOf { it.amount } }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.large)
            .testTag("spending_mix_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.spendingMixTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = LedgerFormatter.formatTaka(totalAmount),
                    style = TabularAmountSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            // Segmented horizontal bar with distinct color per category
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
                    .clip(RoundedCornerShape(7.dp))
            ) {
                var startX = 0f
                val gap = 3.dp.toPx()
                val totalGap = gap * (spendingMix.size - 1).coerceAtLeast(0)
                val usableWidth = (size.width - totalGap).coerceAtLeast(1f)
                spendingMix.forEachIndexed { index, item ->
                    val segWidth = (usableWidth * item.ratio).coerceAtLeast(4.dp.toPx())
                    val color = categoryColor(item.key, primary, tertiary, secondary)
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(startX, 0f),
                        size = Size(segWidth, size.height),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )
                    startX += segWidth + if (index < spendingMix.lastIndex) gap else 0f
                }
            }

            // Donut Ring + All Categories Legend (every category uses its own distinct non-colliding color)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.size(116.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(116.dp)) {
                        val strokeWidth = 18.dp.toPx()
                        val arcSize = size.minDimension - strokeWidth
                        val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)
                        val gapAngle = if (spendingMix.size > 1) 3f else 0f
                        var currentAngle = -90f
                        spendingMix.forEach { item ->
                            val sweep = (item.ratio * 360f - gapAngle).coerceAtLeast(2f)
                            val color = categoryColor(item.key, primary, tertiary, secondary)
                            drawArc(
                                color = color,
                                startAngle = currentAngle,
                                sweepAngle = sweep,
                                useCenter = false,
                                topLeft = topLeft,
                                size = Size(arcSize, arcSize),
                                style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                            )
                            currentAngle += sweep + gapAngle
                        }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${spendingMix.size}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = strings.categoryLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    spendingMix.forEach { item ->
                        val color = categoryColor(item.key, primary, tertiary, secondary)
                        val label = if (item.isMess) {
                            strings.navMess
                        } else {
                            strings.categoryLabel(TransactionCategory.fromRaw(item.key))
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(11.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(color)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "${(item.ratio * 100).toInt()}% • ${LedgerFormatter.formatTaka(item.amount)}",
                                style = TabularAmountSmall,
                                color = color
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun YearStepperCard(
    year: String,
    strings: AppStrings,
    onPrevYear: () -> Unit,
    onNextYear: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.medium)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onPrevYear,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("prev_year_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous year")
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = strings.yearlySummaryTitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = year,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            IconButton(
                onClick = onNextYear,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("next_year_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next year")
            }
        }
    }
}

@Composable
private fun YearlyHeroSummaryCard(
    yearly: YearlySummary,
    strings: AppStrings
) {
    val totalYearClosingWallet = yearly.closingCashInHand + yearly.closingBkashBalance
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(Brush.linearGradient(colors = listOf(EmeraldPrimary, EmeraldDark)))
            .testTag("yearly_hero_card")
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "${strings.totalAvailableAllWallets} (${yearly.year})",
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                    AnimatedTakaText(
                        amount = totalYearClosingWallet,
                        style = TabularAmountLarge,
                        color = if (totalYearClosingWallet < 0.0) Color(0xFFFECACA) else Color.White
                    )
                    Text(
                        text = "${strings.cashInHand}: ${LedgerFormatter.formatTaka(yearly.closingCashInHand)} • ${strings.bkashBalanceLabel}: ${LedgerFormatter.formatTaka(yearly.closingBkashBalance)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.8f),
                        maxLines = 2
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HeroStatPill(
                    label = strings.yearlyIncomeLabel,
                    amount = yearly.totalIncome,
                    valueColor = Color(0xFFA7F3D0),
                    modifier = Modifier.weight(1f)
                )
                HeroStatPill(
                    label = strings.yearlyTotalSpendLabel,
                    amount = yearly.totalYearSpent,
                    valueColor = Color(0xFFFDE68A),
                    modifier = Modifier.weight(1f)
                )
                HeroStatPill(
                    label = strings.yearlyNetSavingsLabel,
                    amount = yearly.netYearSavings,
                    valueColor = if (yearly.netYearSavings >= 0.0) Color(0xFFA7F3D0) else Color(0xFFFECACA),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun YearlyMonthlyComparisonChartCard(
    yearly: YearlySummary,
    strings: AppStrings
) {
    val maxVal = remember(yearly.months) {
        yearly.months.maxOfOrNull { maxOf(it.totalIncome, it.totalSpent) }?.coerceAtLeast(100.0) ?: 100.0
    }
    val shortNames = remember(strings.lang) {
        if (strings.lang == AppLanguage.BN) {
            listOf("জা", "ফে", "মা", "এ", "মে", "জু", "জু", "আ", "সে", "অ", "ন", "ডি")
        } else {
            listOf("J", "F", "M", "A", "M", "J", "J", "A", "S", "O", "N", "D")
        }
    }
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.large)
            .testTag("yearly_chart_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.yearlyChartTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(IncomeGreen))
                        Text(strings.incomeShortLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(ExpenseRose))
                        Text(strings.yearlyTotalSpendLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp)
            ) {
                val count = yearly.months.size.coerceAtLeast(1)
                val slotW = size.width / count
                val barW = (slotW * 0.28f).coerceIn(4.dp.toPx(), 12.dp.toPx())
                val gap = 2.dp.toPx()
                val usableH = size.height - 6.dp.toPx()
                yearly.months.forEachIndexed { idx, m ->
                    val centerX = slotW * idx + slotW / 2f
                    val incH = ((m.totalIncome / maxVal).toFloat().coerceIn(0f, 1f)) * usableH
                    val expH = ((m.totalSpent / maxVal).toFloat().coerceIn(0f, 1f)) * usableH
                    if (incH > 0f) {
                        drawRoundRect(
                            color = IncomeGreen,
                            topLeft = Offset(centerX - barW - gap / 2f, size.height - incH),
                            size = Size(barW, incH.coerceAtLeast(3.dp.toPx())),
                            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                        )
                    }
                    if (expH > 0f) {
                        drawRoundRect(
                            color = ExpenseRose,
                            topLeft = Offset(centerX + gap / 2f, size.height - expH),
                            size = Size(barW, expH.coerceAtLeast(3.dp.toPx())),
                            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                        )
                    }
                }
                drawLine(
                    color = Color.Gray.copy(alpha = 0.3f),
                    start = Offset(0f, size.height),
                    end = Offset(size.width, size.height),
                    strokeWidth = 1.dp.toPx()
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                yearly.months.forEach { m ->
                    Text(
                        text = shortNames.getOrElse(m.monthNumber - 1) { "${m.monthNumber}" },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun YearlyCashReconciliationCard(
    yearly: YearlySummary,
    strings: AppStrings
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.large)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = strings.yearlyCashReconciliationTitle,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            ReconcileRow(strings.yearlyOpeningLabel + " (${strings.walletCashLabel})", LedgerFormatter.formatTaka(yearly.openingCashInHand), MaterialTheme.colorScheme.onSurface)
            ReconcileRow(strings.yearlyOpeningLabel + " (${strings.walletBkashLabel})", LedgerFormatter.formatTaka(yearly.openingBkashBalance), BkashAccent)
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
            ReconcileRow(strings.yearlyIncomeLabel, LedgerFormatter.formatTaka(yearly.totalIncome), IncomeGreen)
            ReconcileRow(strings.yearlyPersonalSpendLabel, LedgerFormatter.formatTaka(yearly.totalPersonalExpenses), ExpenseRose)
            ReconcileRow(strings.messFoodPaidLabel, LedgerFormatter.formatTaka(yearly.totalMessDepositsPaid), MaterialTheme.colorScheme.onSurface)
            if (yearly.totalBkashCashInFromHand > 0.0 || yearly.totalBkashCashOutToHand > 0.0) {
                ReconcileRow("${strings.bkashCashInLabel} / ${strings.bkashCashOutLabel}", "${LedgerFormatter.formatTaka(yearly.totalBkashCashInFromHand)} / ${LedgerFormatter.formatTaka(yearly.totalBkashCashOutToHand)}", BkashAccent)
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
            ReconcileRow("${strings.yearlyClosingLabel} (${strings.walletCashLabel})", LedgerFormatter.formatTaka(yearly.closingCashInHand), if (yearly.closingCashInHand >= 0.0) IncomeGreen else ExpenseRose, bold = true)
            ReconcileRow("${strings.yearlyClosingLabel} (${strings.walletBkashLabel})", LedgerFormatter.formatTaka(yearly.closingBkashBalance), if (yearly.closingBkashBalance >= 0.0) BkashAccent else ExpenseRose, bold = true)
        }
    }
}

@Composable
private fun YearlyMessReconciliationCard(
    yearly: YearlySummary,
    strings: AppStrings
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.large)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = strings.yearlyMessReconciliationTitle,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            if (abs(yearly.openingMessBalance) > 0.5) {
                ReconcileRow(strings.yearlyOpeningLabel, LedgerFormatter.formatTaka(yearly.openingMessBalance, showSign = true), if (yearly.openingMessBalance >= 0.0) IncomeGreen else ExpenseRose)
            }
            ReconcileRow(strings.mealsEatenLabel, "${LedgerFormatter.formatDecimal(yearly.totalMessMeals)} ${strings.mealsUnit}", MaterialTheme.colorScheme.onSurface)
            ReconcileRow(strings.messFoodPaidLabel, LedgerFormatter.formatTaka(yearly.totalMessDepositsPaid), IncomeGreen)
            ReconcileRow(strings.yearlyMessCostLabel, LedgerFormatter.formatTaka(yearly.totalMessCost), ExpenseRose)
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
            val messClosingLabel = when {
                yearly.closingMessBalance > 0.5 -> "${strings.youWillGetBackLabel}: ${LedgerFormatter.formatTaka(yearly.closingMessBalance)}"
                yearly.closingMessBalance < -0.5 -> "${strings.youNeedToPayLabel}: ${LedgerFormatter.formatTaka(abs(yearly.closingMessBalance))}"
                else -> strings.settled
            }
            ReconcileRow(
                label = "${strings.yearlyClosingLabel} (${strings.messBalance})",
                value = messClosingLabel,
                valueColor = when {
                    yearly.closingMessBalance > 0.5 -> IncomeGreen
                    yearly.closingMessBalance < -0.5 -> ExpenseRose
                    else -> MaterialTheme.colorScheme.onSurface
                },
                bold = true
            )
        }
    }
}

@Composable
private fun YearlyMonthRollupCard(
    rollup: MonthlyRollup,
    strings: AppStrings,
    onClick: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.medium)
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .testTag("yearly_month_card_${rollup.monthKey}")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = LedgerFormatter.formatMonthLabel(rollup.monthKey),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${strings.cashEndShortLabel}: ${LedgerFormatter.formatTaka(rollup.closingCashInHand)} • ${strings.bkashEndShortLabel}: ${LedgerFormatter.formatTaka(rollup.closingBkashBalance)}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "${strings.incomeShortLabel}: ${LedgerFormatter.formatTaka(rollup.totalIncome)}",
                    style = TabularAmountSmall,
                    color = IncomeGreen,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${strings.personalShortLabel}: ${LedgerFormatter.formatTaka(rollup.personalExpenses)}",
                    style = TabularAmountSmall,
                    color = ExpenseRose,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${strings.messShortLabel}: ${LedgerFormatter.formatTaka(rollup.messCost)}",
                    style = TabularAmountSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun ReconcileRow(
    label: String,
    value: String,
    valueColor: Color,
    bold: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = TabularAmountSmall,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
            color = valueColor
        )
    }
}
