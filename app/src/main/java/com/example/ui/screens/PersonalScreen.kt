package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.Fastfood
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.localization.AppStrings
import com.example.data.localization.LedgerFormatter
import com.example.data.model.DashboardData
import com.example.data.model.PersonalTransaction
import com.example.data.model.TransactionCategory
import com.example.data.model.TransactionType
import com.example.data.model.WalletType
import com.example.ui.components.AnimatedTakaText
import com.example.ui.components.BkashAccent
import com.example.ui.components.BkashWalletCard
import com.example.ui.components.DayGroupHeader
import com.example.ui.components.EmptyLedgerState
import com.example.ui.components.EntryMode
import com.example.ui.components.LoanSummaryBanner
import com.example.ui.components.OverdueLoansNoticeCard
import com.example.ui.components.PersonalTransactionCard
import com.example.ui.components.SheetTarget
import com.example.ui.components.categoryColor
import com.example.ui.theme.ExpenseRose
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.TabularAmountLarge
import com.example.ui.theme.TabularAmountMedium
import com.example.ui.theme.TabularAmountSmall
import kotlin.math.abs

private enum class PersonalFilter {
    ALL,
    INCOME,
    EXPENSE_ONLY,
    BKASH_ONLY
}

@Composable
fun PersonalScreen(
    data: DashboardData,
    strings: AppStrings,
    onOpenSheet: (SheetTarget) -> Unit,
    onDeletePersonal: (String) -> Unit,
    onSettleLoan: (PersonalTransaction) -> Unit,
    modifier: Modifier = Modifier
) {
    var filterMode by remember { mutableStateOf(PersonalFilter.ALL) }
    var selectedCategory by remember { mutableStateOf<TransactionCategory?>(null) }
    val nowMillis = remember(data) { System.currentTimeMillis() }

    val filteredTransactions = remember(data.monthPersonalTransactions, filterMode, selectedCategory) {
        data.monthPersonalTransactions.filter { tx ->
            val matchesMode = when (filterMode) {
                PersonalFilter.ALL -> true
                PersonalFilter.INCOME -> tx.transactionType == TransactionType.INCOME
                PersonalFilter.EXPENSE_ONLY -> tx.transactionType == TransactionType.EXPENSE &&
                    !tx.transactionCategory.isBkashTransferCategory
                PersonalFilter.BKASH_ONLY ->
                    tx.walletType == WalletType.BKASH ||
                        tx.transactionCategory.isBkashTransferCategory ||
                        tx.transactionCategory.isBkashOnlyExpenseCategory
            }
            val matchesCat = selectedCategory == null || tx.transactionCategory == selectedCategory
            matchesMode && matchesCat
        }
    }

    val groupedTransactions = remember(filteredTransactions) {
        filteredTransactions.groupBy { LedgerFormatter.dateKeyFromMillis(it.dateMillis) }
            .entries
            .sortedByDescending { it.key }
            .map { (dayKey, txs) ->
                val daySpent = txs
                    .filter {
                        it.transactionType == TransactionType.EXPENSE &&
                            !it.transactionCategory.isBkashTransferCategory
                    }
                    .sumOf { it.amount }
                Triple(dayKey, daySpent, txs)
            }
    }

    val personalExpenseCategories = remember(data.monthPersonalTransactions) {
        val expenses = data.monthPersonalTransactions.filter {
            it.transactionType == TransactionType.EXPENSE &&
                !it.transactionCategory.isBkashTransferCategory
        }
        val total = expenses.sumOf { it.amount }.coerceAtLeast(1.0)
        expenses.groupBy { it.transactionCategory }
            .mapValues { (_, list) -> list.sumOf { it.amount } }
            .entries
            .sortedByDescending { it.value }
            .map { Triple(it.key, it.value, (it.value / total).toFloat()) }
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
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "personal_wallet_summary", contentType = "wallet_summary") {
            WalletSummaryCard(
                income = data.totalPersonalIncome,
                expense = data.totalPersonalExpenses,
                messPaid = data.myMessDepositsPaid,
                cashInHand = data.cashInHand,
                bkashBalance = data.bkashSummary.balance,
                openingCashInHand = data.openingCashInHand,
                openingBkashBalance = data.bkashSummary.openingBalance,
                strings = strings
            )
        }

        if (data.overdueLoans.isNotEmpty()) {
            item(key = "personal_overdue_loans", contentType = "overdue_loans") {
                OverdueLoansNoticeCard(
                    overdueLoans = data.overdueLoans,
                    strings = strings,
                    onSettleLoan = onSettleLoan
                )
            }
        }

        item(key = "personal_quick_actions", contentType = "quick_actions") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            onOpenSheet(
                                SheetTarget.Create(
                                    initialMode = EntryMode.INCOME,
                                    initialCategory = TransactionCategory.ALLOWANCE
                                )
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("personal_quick_income_button")
                    ) {
                        Icon(Icons.Rounded.ArrowDownward, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.quickActionIncome, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Button(
                        onClick = {
                            onOpenSheet(
                                SheetTarget.Create(
                                    initialMode = EntryMode.EXPENSE,
                                    initialCategory = TransactionCategory.FOOD_TEA
                                )
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("personal_quick_outside_food_button")
                    ) {
                        Icon(Icons.Rounded.Fastfood, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.quickActionOutsideFood, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { onOpenSheet(SheetTarget.Create(EntryMode.EXPENSE)) },
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("personal_quick_expense_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.quickActionExpense, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = { onOpenSheet(SheetTarget.Create(EntryMode.LOAN_GIVEN)) },
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("personal_quick_loan_button")
                    ) {
                        Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.quickActionLoan, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { onOpenSheet(SheetTarget.Create(EntryMode.LOAN_TAKEN)) },
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("personal_quick_borrow_button")
                    ) {
                        Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.modeLoanTaken, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = { onOpenSheet(SheetTarget.Create(EntryMode.LOAN_REPAID)) },
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("personal_quick_repay_button")
                    ) {
                        Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.modeLoanRepaid, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        item(key = "personal_bkash", contentType = "bkash_card") {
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
            item(key = "personal_loan_banner", contentType = "loan_banner") {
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
            item(key = "personal_carried_loans_hdr", contentType = "section_header") {
                Text(
                    text = "${strings.carriedLoansTitle} (${data.carriedLoans.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            items(
                items = data.carriedLoans,
                key = { "personal_carried_${it.id}" },
                contentType = { "personal_tx" }
            ) { loan ->
                PersonalTransactionCard(
                    tx = loan,
                    strings = strings,
                    onClick = { onOpenSheet(SheetTarget.EditPersonal(loan)) },
                    onDelete = { onDeletePersonal(loan.id) },
                    onReturnLoan = if (loan.transactionCategory.isTrackableLoanOrigin && !loan.loanSettled) {
                        { onSettleLoan(loan) }
                    } else null,
                    nowMillis = nowMillis,
                    isCarriedFromPrior = true
                )
            }
        }

        if (personalExpenseCategories.isNotEmpty()) {
            item(key = "personal_cat_breakdown", contentType = "cat_breakdown") {
                val p = MaterialTheme.colorScheme.primary
                val t = MaterialTheme.colorScheme.tertiary
                val s = MaterialTheme.colorScheme.secondary
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.large)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = strings.personalExpense,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        personalExpenseCategories.forEach { (cat, amt, ratio) ->
                            val barColor = categoryColor(cat.name, p, t, s)
                            val animatedRatio by animateFloatAsState(
                                targetValue = ratio.coerceIn(0f, 1f),
                                animationSpec = tween(240, easing = FastOutSlowInEasing),
                                label = "cat_progress_${cat.name}"
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = strings.categoryLabel(cat),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    AnimatedTakaText(
                                        amount = amt,
                                        style = TabularAmountSmall,
                                        color = barColor
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { animatedRatio },
                                    color = barColor,
                                    trackColor = barColor.copy(alpha = 0.14f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(MaterialTheme.shapes.small)
                                )
                            }
                        }
                    }
                }
            }
        }

        item(key = "personal_filter_strip", contentType = "filter_strip") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = filterMode == PersonalFilter.ALL && selectedCategory == null,
                    onClick = {
                        filterMode = PersonalFilter.ALL
                        selectedCategory = null
                    },
                    label = { Text(strings.filterAll) },
                    modifier = Modifier.testTag("personal_filter_all")
                )
                FilterChip(
                    selected = filterMode == PersonalFilter.BKASH_ONLY && selectedCategory == null,
                    onClick = {
                        filterMode = PersonalFilter.BKASH_ONLY
                        selectedCategory = null
                    },
                    leadingIcon = {
                        Icon(Icons.Rounded.PhoneAndroid, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    label = { Text(strings.filterBkashOnly) },
                    modifier = Modifier.testTag("personal_filter_bkash")
                )
                FilterChip(
                    selected = filterMode == PersonalFilter.INCOME && selectedCategory == null,
                    onClick = {
                        filterMode = PersonalFilter.INCOME
                        selectedCategory = null
                    },
                    label = { Text(strings.filterIncome) },
                    modifier = Modifier.testTag("personal_filter_income")
                )
                listOf(
                    TransactionCategory.BKASH_SEND_MONEY,
                    TransactionCategory.BKASH_RECHARGE,
                    TransactionCategory.BKASH_PAYMENT,
                    TransactionCategory.FOOD_TEA,
                    TransactionCategory.RENT,
                    TransactionCategory.COLLEGE,
                    TransactionCategory.COACHING,
                    TransactionCategory.TRANSPORT,
                    TransactionCategory.HEALTH,
                    TransactionCategory.SHOPPING,
                    TransactionCategory.MOBILE_NET,
                    TransactionCategory.STUDY,
                    TransactionCategory.LOAN_GIVEN,
                    TransactionCategory.LOAN_RETURNED,
                    TransactionCategory.LOAN_TAKEN,
                    TransactionCategory.LOAN_REPAID,
                    TransactionCategory.BKASH_CASHIN,
                    TransactionCategory.BKASH_CASHOUT,
                    TransactionCategory.OTHER
                ).forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = {
                            val next = if (selectedCategory == cat) null else cat
                            selectedCategory = next
                            filterMode = when {
                                next == null -> PersonalFilter.ALL
                                next.isIncomeCategory -> PersonalFilter.INCOME
                                next.isBkashTransferCategory || next.isBkashOnlyExpenseCategory -> PersonalFilter.BKASH_ONLY
                                else -> PersonalFilter.EXPENSE_ONLY
                            }
                        },
                        label = { Text(strings.categoryLabel(cat)) },
                        modifier = Modifier.testTag("personal_filter_${cat.name.lowercase()}")
                    )
                }
            }
        }

        if (filteredTransactions.isEmpty()) {
            item(key = "personal_empty", contentType = "empty_state") {
                EmptyLedgerState(
                    title = strings.personalExpense,
                    body = strings.emptyOverviewBody,
                    ctaLabel = strings.addFirstEntry,
                    onCtaClick = { onOpenSheet(SheetTarget.Create(EntryMode.EXPENSE)) }
                )
            }
        } else {
            item(key = "personal_list_hdr", contentType = "section_header") {
                Text(
                    text = "${strings.dailyExpenseListTitle} (${filteredTransactions.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            groupedTransactions.forEach { (dayKey, daySpent, dayTxs) ->
                item(key = "personal_day_hdr_$dayKey", contentType = "day_header") {
                    DayGroupHeader(
                        dateKey = dayKey,
                        daySpent = daySpent,
                        strings = strings
                    )
                }
                items(
                    items = dayTxs,
                    key = { it.id },
                    contentType = { "personal_tx" }
                ) { tx ->
                    Box(
                        modifier = Modifier.animateItem(
                            fadeInSpec = tween(160, easing = FastOutSlowInEasing),
                            placementSpec = spring(stiffness = Spring.StiffnessMediumLow),
                            fadeOutSpec = tween(120, easing = FastOutSlowInEasing)
                        )
                    ) {
                        PersonalTransactionCard(
                            tx = tx,
                            strings = strings,
                            onClick = { onOpenSheet(SheetTarget.EditPersonal(tx)) },
                            onDelete = { onDeletePersonal(tx.id) },
                            onReturnLoan = if (tx.transactionCategory.isTrackableLoanOrigin && !tx.loanSettled) {
                                { onSettleLoan(tx) }
                            } else {
                                null
                            },
                            nowMillis = nowMillis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WalletSummaryCard(
    income: Double,
    expense: Double,
    messPaid: Double,
    cashInHand: Double,
    bkashBalance: Double,
    openingCashInHand: Double,
    openingBkashBalance: Double,
    strings: AppStrings
) {
    val hasOpening = abs(openingCashInHand) > 0.5 || abs(openingBkashBalance) > 0.5
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.large)
            .testTag("personal_wallet_summary_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = strings.cashInHand,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    AnimatedTakaText(
                        amount = cashInHand,
                        style = TabularAmountMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (cashInHand < 0.0) ExpenseRose else IncomeGreen
                    )
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(BkashAccent.copy(alpha = 0.1f))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = strings.bkashBalanceLabel,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = BkashAccent
                    )
                    AnimatedTakaText(
                        amount = bkashBalance,
                        style = TabularAmountMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (bkashBalance < 0.0) ExpenseRose else BkashAccent
                    )
                }
            }

            if (hasOpening) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "${strings.openingBalanceLabel}: ${strings.walletCashLabel} ${LedgerFormatter.formatTaka(openingCashInHand)} • ${strings.walletBkashLabel} ${LedgerFormatter.formatTaka(openingBkashBalance)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = strings.walletIncome,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    AnimatedTakaText(
                        amount = income,
                        style = TabularAmountMedium,
                        color = IncomeGreen
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = strings.personalExpense,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    AnimatedTakaText(
                        amount = expense,
                        style = TabularAmountMedium,
                        color = ExpenseRose
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = strings.quickActionMess,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    AnimatedTakaText(
                        amount = messPaid,
                        style = TabularAmountMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}
