package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.localization.AppStrings
import com.example.data.localization.LedgerFormatter
import com.example.data.model.DashboardData
import com.example.data.model.PeriodMode
import com.example.data.model.PersonalTransaction
import com.example.data.model.RecentActivityItem
import com.example.data.model.TransactionCategory
import com.example.ui.components.BkashAccent
import com.example.ui.components.EmptyLedgerState
import com.example.ui.components.EntryMode
import com.example.ui.components.MessEntryCard
import com.example.ui.components.PeriodModeSwitcher
import com.example.ui.components.PersonalTransactionCard
import com.example.ui.components.SheetTarget
import com.example.ui.components.categoryColor
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.ExpenseRose
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.TabularAmountSmall
import kotlin.math.abs

@Composable
fun PdfReportScreen(
    data: DashboardData,
    strings: AppStrings,
    onSavePdf: () -> Unit,
    onSharePdf: () -> Unit,
    onOpenSheet: (SheetTarget) -> Unit,
    onDeletePersonal: (String) -> Unit,
    onDeleteMess: (String) -> Unit,
    onSettleLoan: (PersonalTransaction) -> Unit,
    modifier: Modifier = Modifier,
    periodMode: PeriodMode = PeriodMode.MONTHLY,
    onPeriodModeChange: (PeriodMode) -> Unit = {},
    onShiftYear: (Int) -> Unit = {}
) {
    val monthLabel = LedgerFormatter.formatMonthLabel(data.selectedMonthKey)
    val selfNet = data.messSummary.closingBalance
    val settlementStatus = when {
        selfNet > 0.5 -> "${strings.youWillGetBackLabel} ${LedgerFormatter.formatTaka(selfNet)}"
        selfNet < -0.5 -> "${strings.youNeedToPayLabel} ${LedgerFormatter.formatTaka(abs(selfNet))}"
        else -> strings.settled
    }
    val settlementColor = when {
        selfNet > 0.5 -> IncomeGreen
        selfNet < -0.5 -> ExpenseRose
        else -> MaterialTheme.colorScheme.onSurface
    }
    val explicitMonthlyRate = data.messSummary.monthlyCustomRate?.takeIf { it > 0.0 }
    val hasAnyPricing = data.messSummary.hasAnyPricing
    val mealFoodCost = data.messSummary.selfSettlement?.mealCost ?: 0.0
    val monthLoansOrigin = data.monthPersonalTransactions
        .filter { it.transactionCategory.isTrackableLoanOrigin }
    val totalLoanGiven = data.monthPersonalTransactions
        .filter { it.transactionCategory == TransactionCategory.LOAN_GIVEN }
        .sumOf { it.amount }
    val totalLoanReturned = data.monthPersonalTransactions
        .filter { it.transactionCategory == TransactionCategory.LOAN_RETURNED }
        .sumOf { it.amount }
    val totalLoanTaken = data.monthPersonalTransactions
        .filter { it.transactionCategory == TransactionCategory.LOAN_TAKEN }
        .sumOf { it.amount }
    val totalLoanRepaid = data.monthPersonalTransactions
        .filter { it.transactionCategory == TransactionCategory.LOAN_REPAID }
        .sumOf { it.amount }
    val pendingReceivable = data.allPendingLoans
        .filter { it.transactionCategory == TransactionCategory.LOAN_GIVEN }
        .sumOf { it.amount }
    val pendingPayable = data.allPendingLoans
        .filter { it.transactionCategory == TransactionCategory.LOAN_TAKEN }
        .sumOf { it.amount }
    val bk = data.bkashSummary
    val hasBkashActivity = abs(bk.openingBalance) > 0.5 ||
        bk.totalReceived > 0.0 ||
        bk.totalCashInFromHand > 0.0 ||
        bk.totalCashOutToHand > 0.0 ||
        bk.totalDirectSpent > 0.0
    val nowMs = remember(data) { System.currentTimeMillis() }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 720.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "pdf_period_switcher", contentType = "period_switcher") {
            PeriodModeSwitcher(
                periodMode = periodMode,
                strings = strings,
                onPeriodModeChange = onPeriodModeChange
            )
        }

        if (periodMode == PeriodMode.YEARLY && data.yearlySummary != null) {
            val yearly = data.yearlySummary
            item {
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
                            onClick = { onShiftYear(-1) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("pdf_prev_year_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous year")
                        }
                        Text(
                            text = yearly.year,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        IconButton(
                            onClick = { onShiftYear(1) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("pdf_next_year_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next year")
                        }
                    }
                }
            }

            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.large)
                        .background(Brush.linearGradient(listOf(EmeraldPrimary, EmeraldDark)))
                        .padding(18.dp)
                        .testTag("yearly_pdf_export_banner")
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.White.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PictureAsPdf,
                                    contentDescription = strings.navPdfReport,
                                    tint = Color.White,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${strings.yearlyPdfReportTitle} • ${yearly.year}",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White
                                )
                                Text(
                                    text = strings.yearlyPdfReportSubtitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = onSavePdf,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.White,
                                    contentColor = EmeraldDark
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("save_yearly_pdf_button")
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.savePdfLabel)
                            }
                            OutlinedButton(
                                onClick = onSharePdf,
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = Color.White,
                                    containerColor = Color.White.copy(alpha = 0.12f)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("share_yearly_pdf_button")
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.sharePdfLabel)
                            }
                        }
                    }
                }
            }

            item {
                StatementCard(title = strings.yearlyCashReconciliationTitle) {
                    StatementRow("${strings.yearlyOpeningLabel} (${strings.walletCashLabel})", LedgerFormatter.formatTaka(yearly.openingCashInHand), MaterialTheme.colorScheme.onSurface)
                    StatementRow("${strings.yearlyOpeningLabel} (${strings.walletBkashLabel})", LedgerFormatter.formatTaka(yearly.openingBkashBalance), BkashAccent)
                    StatementRow(strings.yearlyIncomeLabel, LedgerFormatter.formatTaka(yearly.totalIncome), IncomeGreen)
                    StatementRow(strings.yearlyPersonalSpendLabel, LedgerFormatter.formatTaka(yearly.totalPersonalExpenses), ExpenseRose)
                    StatementRow(strings.messFoodPaidLabel, LedgerFormatter.formatTaka(yearly.totalMessDepositsPaid), MaterialTheme.colorScheme.onSurface)
                    StatementRow(strings.yearlyTotalSpendLabel, LedgerFormatter.formatTaka(yearly.totalYearSpent), ExpenseRose)
                    StatementRow(
                        strings.yearlyNetSavingsLabel,
                        LedgerFormatter.formatTaka(yearly.netYearSavings, showSign = true),
                        if (yearly.netYearSavings >= 0.0) IncomeGreen else ExpenseRose
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline, modifier = Modifier.padding(vertical = 4.dp))
                    StatementRow("${strings.yearlyClosingLabel} (${strings.walletCashLabel})", LedgerFormatter.formatTaka(yearly.closingCashInHand), if (yearly.closingCashInHand >= 0.0) IncomeGreen else ExpenseRose, isBold = true)
                    StatementRow("${strings.yearlyClosingLabel} (${strings.walletBkashLabel})", LedgerFormatter.formatTaka(yearly.closingBkashBalance), if (yearly.closingBkashBalance >= 0.0) BkashAccent else ExpenseRose, isBold = true)
                }
            }

            item {
                val yrMessStatus = when {
                    yearly.closingMessBalance > 0.5 -> "${strings.youWillGetBackLabel} ${LedgerFormatter.formatTaka(yearly.closingMessBalance)}"
                    yearly.closingMessBalance < -0.5 -> "${strings.youNeedToPayLabel} ${LedgerFormatter.formatTaka(abs(yearly.closingMessBalance))}"
                    else -> strings.settled
                }
                StatementCard(title = strings.yearlyMessReconciliationTitle) {
                    if (abs(yearly.openingMessBalance) > 0.5) {
                        StatementRow(strings.yearlyOpeningLabel, LedgerFormatter.formatTaka(yearly.openingMessBalance, showSign = true), if (yearly.openingMessBalance >= 0.0) IncomeGreen else ExpenseRose)
                    }
                    StatementRow(strings.mealsEatenLabel, "${LedgerFormatter.formatDecimal(yearly.totalMessMeals)} ${strings.mealsUnit}", MaterialTheme.colorScheme.onSurface)
                    StatementRow(strings.messFoodPaidLabel, LedgerFormatter.formatTaka(yearly.totalMessDepositsPaid), IncomeGreen)
                    StatementRow(strings.yearlyMessCostLabel, LedgerFormatter.formatTaka(yearly.totalMessCost), ExpenseRose)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline, modifier = Modifier.padding(vertical = 4.dp))
                    StatementRow("${strings.yearlyClosingLabel} (${strings.messBalance})", yrMessStatus, if (yearly.closingMessBalance > 0.5) IncomeGreen else if (yearly.closingMessBalance < -0.5) ExpenseRose else MaterialTheme.colorScheme.onSurface, isBold = true)
                }
            }

            item {
                StatementCard(title = "${strings.yearlyBreakdownTitle} (${yearly.year})") {
                    yearly.months.forEach { m ->
                        StatementRow(
                            label = "${LedgerFormatter.formatMonthLabel(m.monthKey)} (${strings.incomeShortLabel} ${LedgerFormatter.formatTaka(m.totalIncome)} • ${strings.yearlyTotalSpendLabel} ${LedgerFormatter.formatTaka(m.totalSpent)})",
                            value = "${LedgerFormatter.formatTaka(m.closingCashInHand)} / ${LedgerFormatter.formatTaka(m.closingBkashBalance)}",
                            valueColor = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            if (yearly.spendingMix.isNotEmpty()) {
                item {
                    StatementCard(title = strings.spendingMixTitle) {
                        yearly.spendingMix.forEach { item ->
                            val catLabel = if (item.isMess) strings.navMess else strings.categoryLabel(TransactionCategory.fromRaw(item.key))
                            val swatch = categoryColor(item.key, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.tertiary, MaterialTheme.colorScheme.secondary)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(swatch))
                                    Text(text = "$catLabel (${(item.ratio * 100).toInt()}%)", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                                }
                                Text(text = LedgerFormatter.formatTaka(item.amount), style = TabularAmountSmall, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }
                }
            }

            if (yearly.yearLoans.isNotEmpty() || yearly.totalLoanGiven > 0.0 || yearly.totalLoanTaken > 0.0) {
                item {
                    StatementCard(title = strings.yearlyLoanLedgerTitle) {
                        StatementRow(strings.loanTotalGivenLabel, LedgerFormatter.formatTaka(yearly.totalLoanGiven), ExpenseRose)
                        StatementRow(strings.loanTotalReturnedLabel, LedgerFormatter.formatTaka(yearly.totalLoanReturned), IncomeGreen)
                        StatementRow(strings.loanReceivableDueLabel, LedgerFormatter.formatTaka(yearly.unsettledLentAmount), if (yearly.unsettledLentAmount > 0.5) Color(0xFFD97706) else IncomeGreen, isBold = true)
                        StatementRow(strings.loanTotalBorrowedLabel, LedgerFormatter.formatTaka(yearly.totalLoanTaken), Color(0xFFB45309))
                        StatementRow(strings.loanTotalRepaidLabel, LedgerFormatter.formatTaka(yearly.totalLoanRepaid), IncomeGreen)
                        StatementRow(strings.loanPayableDueLabel, LedgerFormatter.formatTaka(yearly.unsettledBorrowedAmount), if (yearly.unsettledBorrowedAmount > 0.5) ExpenseRose else IncomeGreen, isBold = true)
                    }
                }
            }
        } else {
        // Export Header & Actions Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.large)
                    .background(Brush.linearGradient(listOf(EmeraldPrimary, EmeraldDark)))
                    .padding(18.dp)
                    .testTag("pdf_export_banner")
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PictureAsPdf,
                                contentDescription = strings.navPdfReport,
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${strings.pdfReportTitle} • $monthLabel",
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White
                            )
                            Text(
                                text = strings.pdfReportSubtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onSavePdf,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = EmeraldDark
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("save_pdf_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(strings.savePdfLabel)
                        }

                        OutlinedButton(
                            onClick = onSharePdf,
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = Color.White,
                                containerColor = Color.White.copy(alpha = 0.12f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("share_pdf_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(strings.sharePdfLabel)
                        }
                    }
                }
            }
        }

        // Personal & Cash Summary Table Preview
        item {
            StatementCard(title = strings.pdfPersonalSummaryTitle) {
                if (abs(data.openingCashInHand) > 0.5) {
                    StatementRow(
                        label = "${strings.openingBalanceLabel} (${strings.walletCashLabel})",
                        value = LedgerFormatter.formatTaka(data.openingCashInHand),
                        valueColor = if (data.openingCashInHand >= 0.0) MaterialTheme.colorScheme.primary else ExpenseRose
                    )
                }
                StatementRow(
                    label = strings.totalIncome,
                    value = LedgerFormatter.formatTaka(data.totalPersonalIncome),
                    valueColor = IncomeGreen
                )
                StatementRow(
                    label = strings.personalExpense,
                    value = LedgerFormatter.formatTaka(data.totalPersonalExpenses),
                    valueColor = ExpenseRose
                )
                StatementRow(
                    label = strings.messFoodPaidLabel,
                    value = LedgerFormatter.formatTaka(data.myMessDepositsPaid),
                    valueColor = MaterialTheme.colorScheme.onSurface
                )
                StatementRow(
                    label = strings.totalSpent,
                    value = LedgerFormatter.formatTaka(data.totalMonthSpent),
                    valueColor = MaterialTheme.colorScheme.onSurface
                )
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outline,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
                StatementRow(
                    label = strings.cashInHand,
                    value = LedgerFormatter.formatTaka(data.cashInHand),
                    valueColor = if (data.cashInHand >= 0.0) IncomeGreen else ExpenseRose,
                    isBold = true
                )
                StatementRow(
                    label = strings.bkashBalanceLabel,
                    value = LedgerFormatter.formatTaka(bk.balance),
                    valueColor = if (bk.balance >= 0.0) BkashAccent else ExpenseRose,
                    isBold = true
                )
            }
        }

        if (hasBkashActivity) {
            item(key = "pdf_bkash_card", contentType = "statement_card") {
                StatementCard(title = strings.bkashSectionTitle) {
                    if (abs(bk.openingBalance) > 0.5) {
                        StatementRow(
                            label = "${strings.openingBalanceLabel} (${strings.walletBkashLabel})",
                            value = LedgerFormatter.formatTaka(bk.openingBalance),
                            valueColor = if (bk.openingBalance >= 0.0) BkashAccent else ExpenseRose
                        )
                    }
                    StatementRow(
                        label = strings.bkashReceivedLabel,
                        value = LedgerFormatter.formatTaka(bk.totalReceived),
                        valueColor = IncomeGreen
                    )
                    StatementRow(
                        label = strings.bkashCashInLabel,
                        value = LedgerFormatter.formatTaka(bk.totalCashInFromHand),
                        valueColor = Color(0xFFC026D3)
                    )
                    StatementRow(
                        label = strings.bkashCashOutLabel,
                        value = LedgerFormatter.formatTaka(bk.totalCashOutToHand),
                        valueColor = MaterialTheme.colorScheme.onSurface
                    )
                    StatementRow(
                        label = strings.bkashSpentLabel,
                        value = LedgerFormatter.formatTaka(bk.totalDirectSpent),
                        valueColor = ExpenseRose
                    )
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outline,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                    StatementRow(
                        label = strings.bkashBalanceLabel,
                        value = LedgerFormatter.formatTaka(bk.balance),
                        valueColor = if (bk.balance >= 0.0) BkashAccent else ExpenseRose,
                        isBold = true
                    )
                }
            }
        }

        if (totalLoanGiven > 0.0 ||
            totalLoanReturned > 0.0 ||
            totalLoanTaken > 0.0 ||
            totalLoanRepaid > 0.0 ||
            data.carriedLoans.isNotEmpty() ||
            data.allPendingLoans.isNotEmpty()
        ) {
            item {
                StatementCard(title = strings.loanSummaryTitle) {
                    StatementRow(
                        label = strings.loanTotalGivenLabel,
                        value = LedgerFormatter.formatTaka(totalLoanGiven),
                        valueColor = ExpenseRose
                    )
                    StatementRow(
                        label = strings.loanTotalReturnedLabel,
                        value = LedgerFormatter.formatTaka(totalLoanReturned),
                        valueColor = IncomeGreen
                    )
                    StatementRow(
                        label = strings.loanReceivableDueLabel,
                        value = LedgerFormatter.formatTaka(pendingReceivable),
                        valueColor = if (pendingReceivable > 0.5) Color(0xFFD97706) else IncomeGreen,
                        isBold = true
                    )
                    if (totalLoanTaken > 0.0 || totalLoanRepaid > 0.0 || pendingPayable > 0.5) {
                        StatementRow(
                            label = strings.loanTotalBorrowedLabel,
                            value = LedgerFormatter.formatTaka(totalLoanTaken),
                            valueColor = Color(0xFFB45309)
                        )
                        StatementRow(
                            label = strings.loanTotalRepaidLabel,
                            value = LedgerFormatter.formatTaka(totalLoanRepaid),
                            valueColor = IncomeGreen
                        )
                        StatementRow(
                            label = strings.loanPayableDueLabel,
                            value = LedgerFormatter.formatTaka(pendingPayable),
                            valueColor = if (pendingPayable > 0.5) ExpenseRose else IncomeGreen,
                            isBold = true
                        )
                    }
                    val itemized = (data.carriedLoans + monthLoansOrigin + data.allPendingLoans)
                        .distinctBy { it.id }
                        .sortedByDescending { it.dateMillis }
                    if (itemized.isNotEmpty()) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outline,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                        itemized.forEach { loan ->
                            val isBorrowed = loan.transactionCategory == TransactionCategory.LOAN_TAKEN
                            val typeTag = if (isBorrowed) strings.modeLoanTaken else strings.modeLoanGiven
                            val name = loan.note.ifBlank { typeTag }
                            val carriedTag = if (loan.monthKey.isNotBlank() && loan.monthKey < data.selectedMonthKey) {
                                " [${strings.loanCarriedBadge}]"
                            } else ""
                            val status = when {
                                loan.loanSettled && loan.settledDateMillis > 0L ->
                                    "✓ ${strings.loanSettledBadge} (${LedgerFormatter.formatShortDate(loan.settledDateMillis)})"
                                loan.loanSettled -> "✓ ${strings.loanSettledBadge}"
                                loan.dueDateMillis > 0L && loan.dueDateMillis <= nowMs ->
                                    "${strings.loanOverduePrefix} ${LedgerFormatter.formatShortDateTime(loan.dueDateMillis)}"
                                loan.dueDateMillis > 0L ->
                                    "${strings.loanExpectedPrefix} ${LedgerFormatter.formatShortDateTime(loan.dueDateMillis)}"
                                else -> if (isBorrowed) strings.loanPayableDueLabel else strings.loanPendingLabel
                            }
                            StatementRow(
                                label = "$name ($typeTag)$carriedTag • $status",
                                value = LedgerFormatter.formatTaka(loan.amount),
                                valueColor = if (loan.loanSettled) IncomeGreen else Color(0xFFD97706)
                            )
                        }
                    }
                }
            }
        }

        // Mess & Meals Statement Preview
        item {
            StatementCard(title = strings.pdfMessSummaryTitle) {
                if (abs(data.messSummary.openingBalance) > 0.5) {
                    StatementRow(
                        label = "${strings.openingBalanceLabel} (${strings.messBalance})",
                        value = LedgerFormatter.formatTaka(data.messSummary.openingBalance, showSign = true),
                        valueColor = if (data.messSummary.openingBalance >= 0.0) IncomeGreen else ExpenseRose
                    )
                }
                StatementRow(
                    label = strings.mealsEatenLabel,
                    value = LedgerFormatter.formatDecimal(data.messSummary.totalMeals),
                    valueColor = MaterialTheme.colorScheme.onSurface
                )
                if (explicitMonthlyRate != null) {
                    StatementRow(
                        label = strings.mealRateLabel,
                        value = "${LedgerFormatter.formatTaka(explicitMonthlyRate)} (${strings.customRateBadge})",
                        valueColor = MaterialTheme.colorScheme.primary
                    )
                } else if (!hasAnyPricing) {
                    StatementRow(
                        label = strings.mealRateLabel,
                        value = strings.mealRateNotSetLabel,
                        valueColor = Color(0xFFD97706)
                    )
                }
                StatementRow(
                    label = strings.activeRoommatesLabel,
                    value = if (hasAnyPricing || mealFoodCost > 0.0) LedgerFormatter.formatTaka(mealFoodCost) else "—",
                    valueColor = MaterialTheme.colorScheme.onSurface
                )
                if (data.messSummary.totalFixedBills > 0.0) {
                    StatementRow(
                        label = strings.fixedBillsLabel,
                        value = LedgerFormatter.formatTaka(data.messSummary.totalFixedBills),
                        valueColor = MaterialTheme.colorScheme.onSurface
                    )
                }
                StatementRow(
                    label = strings.totalMessExpenses,
                    value = LedgerFormatter.formatTaka(data.myMessCost),
                    valueColor = MaterialTheme.colorScheme.onSurface
                )
                StatementRow(
                    label = strings.messFoodPaidLabel,
                    value = LedgerFormatter.formatTaka(data.myMessDepositsPaid),
                    valueColor = IncomeGreen
                )
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outline,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
                StatementRow(
                    label = strings.messBalance,
                    value = settlementStatus,
                    valueColor = settlementColor,
                    isBold = true
                )
            }
        }

        // Date-Range Meal Periods Preview
        if (data.messSummary.mealCycles.isNotEmpty()) {
            item {
                StatementCard(title = strings.mealCyclesTitle) {
                    data.messSummary.mealCycles.forEach { summary ->
                        val cycle = summary.cycle
                        val rangeText = "${LedgerFormatter.formatDateKeyLabel(cycle.startDateKey)} – ${LedgerFormatter.formatDateKeyLabel(cycle.endDateKey)}"
                        val left = if (cycle.label.isNotBlank()) "$rangeText (${cycle.label})" else rangeText
                        val right = if (cycle.rate != null && cycle.rate > 0.0) {
                            "${LedgerFormatter.formatDecimal(summary.mealsInMonth)} ${strings.mealsUnit} × ${LedgerFormatter.formatTaka(cycle.rate)} = ${LedgerFormatter.formatTaka(summary.costInMonth)}"
                        } else {
                            "${LedgerFormatter.formatDecimal(summary.mealsInMonth)} ${strings.mealsUnit} (${strings.pendingRateBadge})"
                        }
                        StatementRow(
                            label = left,
                            value = right,
                            valueColor = if (cycle.rate != null && cycle.rate > 0.0) MaterialTheme.colorScheme.primary else Color(0xFFD97706)
                        )
                    }
                }
            }
        }

        // Daily Meals Breakdown Preview
        val loggedMeals = data.monthMeals.filter { it.totalMeals > 0.0 }.sortedByDescending { it.dateKey }
        if (loggedMeals.isNotEmpty()) {
            item {
                StatementCard(title = "${strings.dailyMealListTitle} (${loggedMeals.size})") {
                    loggedMeals.forEach { meal ->
                        val dayOverride = data.messSummary.dailyRates[meal.dateKey]
                        val matchingCycle = data.messSummary.matchingCycleForDate(meal.dateKey)
                        val isPending = dayOverride == null && matchingCycle != null && matchingCycle.rate == null
                        val dayRate = data.messSummary.effectiveRateForDate(meal.dateKey) ?: 0.0
                        val mealBreakdown = buildList {
                            if (meal.breakfast > 0.0) add("${strings.breakfastLabel} ${LedgerFormatter.formatDecimal(meal.breakfast)}")
                            if (meal.lunch > 0.0) add("${strings.lunchLabel} ${LedgerFormatter.formatDecimal(meal.lunch)}")
                            if (meal.dinner > 0.0) add("${strings.dinnerLabel} ${LedgerFormatter.formatDecimal(meal.dinner)}")
                        }.joinToString(", ")
                        val rightText = when {
                            isPending -> "${LedgerFormatter.formatDecimal(meal.totalMeals)} ${strings.mealsUnit} (${strings.pendingRateBadge})"
                            dayRate > 0.0 -> "${LedgerFormatter.formatDecimal(meal.totalMeals)} ${strings.mealsUnit} (${LedgerFormatter.formatTaka(meal.totalMeals * dayRate)})"
                            else -> "${LedgerFormatter.formatDecimal(meal.totalMeals)} ${strings.mealsUnit}"
                        }
                        StatementRow(
                            label = "${LedgerFormatter.formatDateKeyLabel(meal.dateKey)} ($mealBreakdown)",
                            value = rightText,
                            valueColor = if (isPending) Color(0xFFD97706) else MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // Category Breakdown Preview
        if (data.spendingMix.isNotEmpty()) {
            item {
                StatementCard(title = strings.spendingMixTitle) {
                    data.spendingMix.forEach { item ->
                        val catLabel = if (item.isMess) {
                            strings.navMess
                        } else {
                            strings.categoryLabel(TransactionCategory.fromRaw(item.key))
                        }
                        val swatch = categoryColor(
                            item.key,
                            MaterialTheme.colorScheme.primary,
                            MaterialTheme.colorScheme.tertiary,
                            MaterialTheme.colorScheme.secondary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(swatch)
                                )
                                Text(
                                    text = "$catLabel (${(item.ratio * 100).toInt()}%)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Text(
                                text = LedgerFormatter.formatTaka(item.amount),
                                style = TabularAmountSmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // Monthly Entries Preview Header
        item {
            Text(
                text = "${strings.allEntriesTitle} (${data.monthMessEntries.size + data.monthPersonalTransactions.size})",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        val combinedEntries = (
            data.monthPersonalTransactions.map { RecentActivityItem.Personal(it) } +
                data.monthMessEntries.map { RecentActivityItem.Mess(it, strings.defaultMeName) }
            ).sortedByDescending { it.dateMillis }

        if (combinedEntries.isEmpty()) {
            item {
                EmptyLedgerState(
                    title = strings.emptyOverviewTitle,
                    body = strings.emptyOverviewBody,
                    ctaLabel = strings.addFirstEntry,
                    onCtaClick = { onOpenSheet(SheetTarget.Create(EntryMode.EXPENSE)) }
                )
            }
        } else {
            items(
                items = combinedEntries,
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
                            nowMillis = nowMs,
                            onClick = { onOpenSheet(SheetTarget.EditPersonal(item.tx)) },
                            onDelete = { onDeletePersonal(item.tx.id) },
                            onReturnLoan = if (item.tx.transactionCategory.isTrackableLoanOrigin && !item.tx.loanSettled) {
                                { onSettleLoan(item.tx) }
                            } else null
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
    }
}

@Composable
private fun StatementCard(
    title: String,
    content: @Composable () -> Unit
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
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(2.dp))
            content()
        }
    }
}

@Composable
private fun StatementRow(
    label: String,
    value: String,
    valueColor: Color,
    isBold: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = if (isBold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
            fontWeight = if (isBold) FontWeight.Bold else FontWeight.Normal,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = TabularAmountSmall,
            fontWeight = if (isBold) FontWeight.Bold else FontWeight.Medium,
            color = valueColor
        )
    }
}
