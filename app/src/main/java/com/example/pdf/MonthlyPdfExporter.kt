package com.example.pdf

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.example.data.localization.AppStrings
import com.example.data.localization.LedgerFormatter
import com.example.data.model.CategoryBreakdownItem
import com.example.data.model.DashboardData
import com.example.data.model.MessEntryType
import com.example.data.model.MonthlyRollup
import com.example.data.model.RecentActivityItem
import com.example.data.model.TransactionCategory
import com.example.data.model.TransactionType
import com.example.data.model.WalletType
import com.example.data.model.YearlySummary
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

object MonthlyPdfExporter {
    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN_X = 32f
    private const val CONTENT_WIDTH = PAGE_WIDTH - MARGIN_X * 2f
    private const val BOTTOM_LIMIT = PAGE_HEIGHT - 44f

    private const val EMERALD = 0xFF0F6B4E.toInt()
    private const val EMERALD_DARK = 0xFF0A4D38.toInt()
    private const val EMERALD_LIGHT = 0xFFE6F6EF.toInt()
    private const val BKASH_PINK = 0xFFE2136E.toInt()
    private const val BKASH_LIGHT = 0xFFFCE7F3.toInt()
    private const val AMBER_TEXT = 0xFFB45309.toInt()
    private const val INK = 0xFF18221E.toInt()
    private const val MUTED = 0xFF5A6861.toInt()
    private const val BORDER = 0xFFD9D6CD.toInt()
    private const val SURFACE_ALT = 0xFFF7F5F0.toInt()
    private const val ROW_STRIPE = 0xFFF3F4F1.toInt()
    private const val GREEN_TEXT = 0xFF059669.toInt()
    private const val RED_TEXT = 0xFFDC2626.toInt()

    fun suggestedFileName(monthKey: String): String = "ByaktigotoHisab_$monthKey.pdf"

    fun suggestedYearlyFileName(year: String): String = "ByaktigotoHisab_Year_$year.pdf"

    fun writePdfToUri(
        context: Context,
        uri: Uri,
        data: DashboardData,
        strings: AppStrings,
        accountLabel: String
    ): Result<Unit> = runCatching {
        val doc = buildPdfDocument(data, strings, accountLabel)
        try {
            val out: OutputStream = context.contentResolver.openOutputStream(uri)
                ?: throw IllegalStateException("Unable to open output stream for PDF.")
            out.use { stream ->
                doc.writeTo(stream)
            }
        } finally {
            doc.close()
        }
    }

    fun writeYearlyPdfToUri(
        context: Context,
        uri: Uri,
        yearly: YearlySummary,
        strings: AppStrings,
        accountLabel: String
    ): Result<Unit> = runCatching {
        val doc = buildYearlyPdfDocument(yearly, strings, accountLabel)
        try {
            val out: OutputStream = context.contentResolver.openOutputStream(uri)
                ?: throw IllegalStateException("Unable to open output stream for PDF.")
            out.use { stream ->
                doc.writeTo(stream)
            }
        } finally {
            doc.close()
        }
    }

    fun createShareablePdfUri(
        context: Context,
        data: DashboardData,
        strings: AppStrings,
        accountLabel: String
    ): Result<Uri> = runCatching {
        val dir = File(context.cacheDir, "pdfs").apply { mkdirs() }
        val file = File(dir, suggestedFileName(data.selectedMonthKey))
        val doc = buildPdfDocument(data, strings, accountLabel)
        try {
            FileOutputStream(file).use { stream ->
                doc.writeTo(stream)
            }
        } finally {
            doc.close()
        }
        FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
    }

    fun createShareableYearlyPdfUri(
        context: Context,
        yearly: YearlySummary,
        strings: AppStrings,
        accountLabel: String
    ): Result<Uri> = runCatching {
        val dir = File(context.cacheDir, "pdfs").apply { mkdirs() }
        val file = File(dir, suggestedYearlyFileName(yearly.year))
        val doc = buildYearlyPdfDocument(yearly, strings, accountLabel)
        try {
            FileOutputStream(file).use { stream ->
                doc.writeTo(stream)
            }
        } finally {
            doc.close()
        }
        FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
    }

    private fun buildPdfDocument(
        data: DashboardData,
        strings: AppStrings,
        accountLabel: String
    ): PdfDocument {
        val doc = PdfDocument()
        val monthLabel = LedgerFormatter.formatMonthLabel(data.selectedMonthKey)
        val generatedOn = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US).format(Date())

        val state = PageCursor(doc, monthLabel, strings)
        state.startNewPage()

        // 0. Executive Header Banner
        val headerRect = RectF(MARGIN_X, state.y, PAGE_WIDTH - MARGIN_X, state.y + 82f)
        state.fillPaint.color = EMERALD
        state.canvas.drawRoundRect(headerRect, 12f, 12f, state.fillPaint)

        val accentBar = RectF(MARGIN_X, state.y, MARGIN_X + 7f, state.y + 82f)
        state.fillPaint.color = EMERALD_DARK
        state.canvas.drawRoundRect(accentBar, 4f, 4f, state.fillPaint)

        state.titlePaint.color = Color.WHITE
        state.titlePaint.textSize = 18f
        state.canvas.drawText(
            "${strings.appTitle} — ${strings.pdfReportTitle}",
            MARGIN_X + 18f,
            state.y + 28f,
            state.titlePaint
        )

        state.bodyPaint.color = 0xFFE2F7EE.toInt()
        state.bodyPaint.textSize = 10.5f
        state.canvas.drawText(
            "$monthLabel  •  $accountLabel",
            MARGIN_X + 18f,
            state.y + 47f,
            state.bodyPaint
        )
        state.bodyPaint.textSize = 9f
        state.canvas.drawText(
            "${strings.pdfGeneratedOn}: $generatedOn  •  ${strings.creditLabel}",
            MARGIN_X + 18f,
            state.y + 66f,
            state.bodyPaint
        )
        state.y += 94f

        // Top 4 KPI Summary Strip
        state.drawKpiStrip(
            listOf(
                KpiBox(
                    label = strings.cashInHand,
                    value = LedgerFormatter.formatTaka(data.cashInHand),
                    accentColor = if (data.cashInHand >= 0.0) GREEN_TEXT else RED_TEXT,
                    bgColor = EMERALD_LIGHT
                ),
                KpiBox(
                    label = strings.bkashBalanceLabel,
                    value = LedgerFormatter.formatTaka(data.bkashSummary.balance),
                    accentColor = BKASH_PINK,
                    bgColor = BKASH_LIGHT
                ),
                KpiBox(
                    label = strings.totalIncome,
                    value = LedgerFormatter.formatTaka(data.totalPersonalIncome),
                    accentColor = GREEN_TEXT,
                    bgColor = SURFACE_ALT
                ),
                KpiBox(
                    label = strings.totalSpent,
                    value = LedgerFormatter.formatTaka(data.totalMonthSpent),
                    accentColor = RED_TEXT,
                    bgColor = SURFACE_ALT
                )
            )
        )

        // 1. Personal & Cash Summary
        state.drawSectionHeader(strings.pdfPersonalSummaryTitle)
        val personalRows = buildList {
            if (abs(data.openingCashInHand) > 0.5) {
                add(
                    PdfKvRow(
                        "${strings.openingBalanceLabel} (${strings.walletCashLabel})",
                        LedgerFormatter.formatTaka(data.openingCashInHand),
                        if (data.openingCashInHand >= 0.0) EMERALD else RED_TEXT
                    )
                )
            }
            add(PdfKvRow(strings.totalIncome, LedgerFormatter.formatTaka(data.totalPersonalIncome), GREEN_TEXT))
            add(PdfKvRow(strings.personalExpense, LedgerFormatter.formatTaka(data.totalPersonalExpenses), RED_TEXT))
            add(PdfKvRow(strings.myDepositLabel, LedgerFormatter.formatTaka(data.myMessDepositsPaid), INK))
            add(PdfKvRow(strings.totalSpent, LedgerFormatter.formatTaka(data.totalMonthSpent), INK))
            add(
                PdfKvRow(
                    "${strings.cashInHand} (${strings.closingBalanceLabel})",
                    LedgerFormatter.formatTaka(data.cashInHand),
                    if (data.cashInHand >= 0.0) GREEN_TEXT else RED_TEXT,
                    highlight = true,
                    highlightBg = EMERALD_LIGHT
                )
            )
        }
        state.drawStyledKvTable(personalRows)

        // 2. bKash Wallet Accounting
        val bk = data.bkashSummary
        if (abs(bk.openingBalance) > 0.5 ||
            bk.totalReceived > 0.0 ||
            bk.totalCashInFromHand > 0.0 ||
            bk.totalCashOutToHand > 0.0 ||
            bk.totalDirectSpent > 0.0
        ) {
            state.drawSectionHeader(strings.bkashSectionTitle)
            val bkashRows = buildList {
                if (abs(bk.openingBalance) > 0.5) {
                    add(
                        PdfKvRow(
                            "${strings.openingBalanceLabel} (${strings.walletBkashLabel})",
                            LedgerFormatter.formatTaka(bk.openingBalance),
                            if (bk.openingBalance >= 0.0) BKASH_PINK else RED_TEXT
                        )
                    )
                }
                add(PdfKvRow(strings.bkashReceivedLabel, LedgerFormatter.formatTaka(bk.totalReceived), GREEN_TEXT))
                add(PdfKvRow(strings.bkashCashInLabel, LedgerFormatter.formatTaka(bk.totalCashInFromHand), 0xFFC026D3.toInt()))
                add(PdfKvRow(strings.bkashCashOutLabel, LedgerFormatter.formatTaka(bk.totalCashOutToHand), INK))
                add(PdfKvRow(strings.bkashSpentLabel, LedgerFormatter.formatTaka(bk.totalDirectSpent), RED_TEXT))
                add(
                    PdfKvRow(
                        "${strings.bkashBalanceLabel} (${strings.closingBalanceLabel})",
                        LedgerFormatter.formatTaka(bk.balance),
                        if (bk.balance >= 0.0) BKASH_PINK else RED_TEXT,
                        highlight = true,
                        highlightBg = BKASH_LIGHT
                    )
                )
            }
            state.drawStyledKvTable(bkashRows)
        }

        // 3. Mess & Meal Summary
        state.drawSectionHeader(strings.pdfMessSummaryTitle)
        val selfNet = data.messSummary.closingBalance
        val settlementLabel = when {
            selfNet > 0.5 -> "${strings.youWillGetBackLabel}: ${LedgerFormatter.formatTaka(selfNet)}"
            selfNet < -0.5 -> "${strings.youNeedToPayLabel}: ${LedgerFormatter.formatTaka(abs(selfNet))}"
            else -> strings.settled
        }
        val explicitMonthlyRate = data.messSummary.monthlyCustomRate?.takeIf { it > 0.0 }
        val hasAnyPricing = data.messSummary.hasAnyPricing
        val mealFoodCost = data.messSummary.selfSettlement?.mealCost ?: 0.0
        val messRows = buildList {
            if (abs(data.messSummary.openingBalance) > 0.5) {
                add(
                    PdfKvRow(
                        "${strings.openingBalanceLabel} (${strings.messBalance})",
                        LedgerFormatter.formatTaka(data.messSummary.openingBalance, showSign = true),
                        if (data.messSummary.openingBalance >= 0.0) GREEN_TEXT else RED_TEXT
                    )
                )
            }
            add(PdfKvRow(strings.mealsEatenLabel, LedgerFormatter.formatDecimal(data.messSummary.totalMeals), INK))
            if (explicitMonthlyRate != null) {
                add(
                    PdfKvRow(
                        strings.mealRateLabel,
                        "${LedgerFormatter.formatTaka(explicitMonthlyRate)} (${strings.customRateBadge})",
                        EMERALD
                    )
                )
            } else if (!hasAnyPricing) {
                add(
                    PdfKvRow(
                        strings.mealRateLabel,
                        "${strings.mealRateNotSetLabel} (${strings.setRateAtMonthEndHint})",
                        AMBER_TEXT
                    )
                )
            }
            add(
                PdfKvRow(
                    strings.activeRoommatesLabel,
                    if (hasAnyPricing || mealFoodCost > 0.0) LedgerFormatter.formatTaka(mealFoodCost) else "—",
                    INK
                )
            )
            if (data.messSummary.totalFixedBills > 0.0) {
                add(PdfKvRow(strings.fixedBillsLabel, LedgerFormatter.formatTaka(data.messSummary.totalFixedBills), INK))
            }
            add(PdfKvRow(strings.totalMessExpenses, LedgerFormatter.formatTaka(data.myMessCost), INK))
            add(PdfKvRow(strings.messFoodPaidLabel, LedgerFormatter.formatTaka(data.myMessDepositsPaid), GREEN_TEXT))
            add(
                PdfKvRow(
                    "${strings.messBalance} (${strings.closingBalanceLabel})",
                    settlementLabel,
                    when {
                        selfNet > 0.5 -> GREEN_TEXT
                        selfNet < -0.5 -> RED_TEXT
                        else -> INK
                    },
                    highlight = true,
                    highlightBg = EMERALD_LIGHT
                )
            )
        }
        state.drawStyledKvTable(messRows)

        // Date-Range Meal Periods
        if (data.messSummary.mealCycles.isNotEmpty()) {
            state.drawSectionHeader(strings.mealCyclesTitle)
            val cycleRows = data.messSummary.mealCycles.map { summary ->
                val cycle = summary.cycle
                val rangeText = "${LedgerFormatter.formatDateKeyLabel(cycle.startDateKey)} – ${LedgerFormatter.formatDateKeyLabel(cycle.endDateKey)}"
                val left = if (cycle.label.isNotBlank()) "$rangeText (${cycle.label})" else rangeText
                val right = if (cycle.rate != null && cycle.rate > 0.0) {
                    "${LedgerFormatter.formatDecimal(summary.mealsInMonth)} ${strings.mealsUnit} × ${LedgerFormatter.formatTaka(cycle.rate)} = ${LedgerFormatter.formatTaka(summary.costInMonth)}"
                } else {
                    "${LedgerFormatter.formatDecimal(summary.mealsInMonth)} ${strings.mealsUnit} (${strings.pendingRateBadge})"
                }
                PdfKvRow(
                    left,
                    right,
                    if (cycle.rate != null && cycle.rate > 0.0) EMERALD else AMBER_TEXT
                )
            }
            state.drawStyledKvTable(cycleRows)
        }

        // 4. Color-Coded Expense Breakdown
        if (data.spendingMix.isNotEmpty()) {
            state.drawSectionHeader(strings.spendingMixTitle)
            state.drawColorBreakdownTable(data.spendingMix, strings)
        }

        // 5. Bidirectional Loan Ledger Table (Lent & Borrowed + Rollover)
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
        if (totalLoanGiven > 0.0 ||
            totalLoanReturned > 0.0 ||
            totalLoanTaken > 0.0 ||
            totalLoanRepaid > 0.0 ||
            data.carriedLoans.isNotEmpty() ||
            data.allPendingLoans.isNotEmpty()
        ) {
            state.drawSectionHeader(strings.loanSummaryTitle)
            val loanSummaryRows = buildList {
                add(PdfKvRow(strings.loanTotalGivenLabel, LedgerFormatter.formatTaka(totalLoanGiven), RED_TEXT))
                add(PdfKvRow(strings.loanTotalReturnedLabel, LedgerFormatter.formatTaka(totalLoanReturned), GREEN_TEXT))
                add(
                    PdfKvRow(
                        strings.loanReceivableDueLabel,
                        LedgerFormatter.formatTaka(pendingReceivable),
                        if (pendingReceivable > 0.5) AMBER_TEXT else GREEN_TEXT,
                        highlight = true,
                        highlightBg = SURFACE_ALT
                    )
                )
                if (totalLoanTaken > 0.0 || totalLoanRepaid > 0.0 || pendingPayable > 0.5) {
                    add(PdfKvRow(strings.loanTotalBorrowedLabel, LedgerFormatter.formatTaka(totalLoanTaken), AMBER_TEXT))
                    add(PdfKvRow(strings.loanTotalRepaidLabel, LedgerFormatter.formatTaka(totalLoanRepaid), GREEN_TEXT))
                    add(
                        PdfKvRow(
                            strings.loanPayableDueLabel,
                            LedgerFormatter.formatTaka(pendingPayable),
                            if (pendingPayable > 0.5) RED_TEXT else GREEN_TEXT,
                            highlight = true,
                            highlightBg = SURFACE_ALT
                        )
                    )
                }
            }
            state.drawStyledKvTable(loanSummaryRows)

            val nowMs = System.currentTimeMillis()
            val loansToDisplay = (data.carriedLoans + monthLoansOrigin + data.allPendingLoans)
                .distinctBy { it.id }
                .sortedByDescending { it.dateMillis }
            loansToDisplay.forEachIndexed { idx, loan ->
                val isBorrowed = loan.transactionCategory == TransactionCategory.LOAN_TAKEN
                val typeTag = if (isBorrowed) strings.modeLoanTaken else strings.modeLoanGiven
                val name = loan.note.ifBlank { typeTag }
                val datePart = LedgerFormatter.formatShortDateTime(loan.dateMillis)
                val carriedTag = if (loan.monthKey.isNotBlank() && loan.monthKey < data.selectedMonthKey) {
                    " [${strings.loanCarriedBadge}]"
                } else ""
                val duePart = if (loan.dueDateMillis > 0L && !loan.loanSettled) {
                    " • ${strings.loanExpectedPrefix} ${LedgerFormatter.formatShortDateTime(loan.dueDateMillis)}"
                } else ""
                val settledPart = if (loan.loanSettled && loan.settledDateMillis > 0L) {
                    " (${LedgerFormatter.formatShortDate(loan.settledDateMillis)})"
                } else ""
                val walletPart = if (loan.walletType == WalletType.BKASH) strings.walletBkashLabel else strings.walletCashLabel
                val isOverdue = !loan.loanSettled && loan.dueDateMillis > 0L && loan.dueDateMillis <= nowMs
                val statusLabel = when {
                    loan.loanSettled -> "✓ ${strings.loanSettledBadge}$settledPart"
                    isOverdue -> strings.loanOverduePrefix.trimEnd(':')
                    else -> if (isBorrowed) strings.loanPayableDueLabel else strings.loanPendingLabel
                }
                val statusColor = when {
                    loan.loanSettled -> GREEN_TEXT
                    isOverdue -> RED_TEXT
                    else -> AMBER_TEXT
                }
                state.drawLedgerRow(
                    index = idx,
                    leftTitle = "$name ($typeTag • $walletPart)$carriedTag",
                    leftSubtitle = "$datePart$duePart  •  $statusLabel",
                    rightAmount = LedgerFormatter.formatTaka(loan.amount),
                    amountColor = statusColor
                )
            }
            state.y += 6f
        }

        // 6. Daily Meals Table
        val loggedMeals = data.monthMeals.filter { it.totalMeals > 0.0 }.sortedByDescending { it.dateKey }
        if (loggedMeals.isNotEmpty()) {
            state.drawSectionHeader("${strings.dailyMealListTitle} (${loggedMeals.size})")
            state.drawDailyMealsTable(loggedMeals, data, strings)
        }

        // 7. Chronological Combined Detailed Entries (Mess + Personal) with Wallet Badge
        val combined = (
            data.monthPersonalTransactions.map { RecentActivityItem.Personal(it) } +
                data.monthMessEntries.map { RecentActivityItem.Mess(it, strings.defaultMeName) }
            ).sortedByDescending { it.dateMillis }

        state.drawSectionHeader("${strings.allEntriesTitle} (${combined.size})")
        if (combined.isEmpty()) {
            state.drawEmptyLine(strings.emptyOverviewTitle)
        } else {
            combined.forEachIndexed { index, item ->
                when (item) {
                    is RecentActivityItem.Personal -> {
                        val tx = item.tx
                        val isCashOut = tx.transactionCategory == TransactionCategory.BKASH_CASHOUT
                        val isCashIn = tx.transactionCategory == TransactionCategory.BKASH_CASHIN
                        val isBkashTransfer = tx.transactionCategory.isBkashTransferCategory
                        val isIncome = tx.transactionType == TransactionType.INCOME
                        val walletBadge = if (tx.walletType == WalletType.BKASH ||
                            isBkashTransfer ||
                            tx.transactionCategory.isBkashOnlyExpenseCategory
                        ) {
                            strings.walletBkashLabel
                        } else {
                            strings.walletCashLabel
                        }
                        val title = tx.note.ifBlank { strings.categoryLabel(tx.transactionCategory) }
                        val loanTag = if (tx.transactionCategory.isTrackableLoanOrigin) {
                            when {
                                tx.loanSettled && tx.settledDateMillis > 0L ->
                                    " • ✓ ${strings.loanSettledBadge} (${LedgerFormatter.formatShortDate(tx.settledDateMillis)})"
                                tx.loanSettled -> " • ✓ ${strings.loanSettledBadge}"
                                tx.dueDateMillis > 0L ->
                                    " • ${strings.loanExpectedPrefix} ${LedgerFormatter.formatShortDateTime(tx.dueDateMillis)}"
                                else -> ""
                            }
                        } else ""
                        val sub = "${strings.categoryLabel(tx.transactionCategory)} • $walletBadge • ${LedgerFormatter.formatShortDateTime(tx.dateMillis)}$loanTag"
                        val amountStr = when {
                            isBkashTransfer -> LedgerFormatter.formatTaka(tx.amount)
                            isIncome -> "+" + LedgerFormatter.formatTaka(tx.amount)
                            else -> "-" + LedgerFormatter.formatTaka(tx.amount)
                        }
                        val color = when {
                            isCashOut -> BKASH_PINK
                            isCashIn -> 0xFFC026D3.toInt()
                            isIncome -> GREEN_TEXT
                            else -> RED_TEXT
                        }
                        state.drawLedgerRow(
                            index = index,
                            leftTitle = title,
                            leftSubtitle = sub,
                            rightAmount = amountStr,
                            amountColor = color
                        )
                    }

                    is RecentActivityItem.Mess -> {
                        val entry = item.entry
                        val walletBadge = strings.walletCashLabel
                        val dateStr = LedgerFormatter.formatShortDateTime(entry.dateMillis)
                        val typeStr = strings.messTypeLabel(entry.messType)
                        state.drawLedgerRow(
                            index = index,
                            leftTitle = entry.title,
                            leftSubtitle = "$typeStr • $walletBadge • $dateStr",
                            rightAmount = LedgerFormatter.formatTaka(entry.amount),
                            amountColor = if (entry.messType == MessEntryType.DEPOSIT) GREEN_TEXT else INK
                        )
                    }
                }
            }
        }

        state.finishCurrentPage()
        return doc
    }

    private fun buildYearlyPdfDocument(
        yearly: YearlySummary,
        strings: AppStrings,
        accountLabel: String
    ): PdfDocument {
        val doc = PdfDocument()
        val generatedOn = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US).format(Date())
        val state = PageCursor(doc, yearly.year, strings)
        state.startNewPage()

        // 0. Yearly Executive Header Banner
        val headerRect = RectF(MARGIN_X, state.y, PAGE_WIDTH - MARGIN_X, state.y + 82f)
        state.fillPaint.color = EMERALD
        state.canvas.drawRoundRect(headerRect, 12f, 12f, state.fillPaint)

        val accentBar = RectF(MARGIN_X, state.y, MARGIN_X + 7f, state.y + 82f)
        state.fillPaint.color = EMERALD_DARK
        state.canvas.drawRoundRect(accentBar, 4f, 4f, state.fillPaint)

        state.titlePaint.color = Color.WHITE
        state.titlePaint.textSize = 17.5f
        state.canvas.drawText(
            "${strings.appTitle} — ${strings.yearlyPdfReportTitle}",
            MARGIN_X + 18f,
            state.y + 28f,
            state.titlePaint
        )

        state.bodyPaint.color = 0xFFE2F7EE.toInt()
        state.bodyPaint.textSize = 10.5f
        state.canvas.drawText(
            "${yearly.year}  •  $accountLabel",
            MARGIN_X + 18f,
            state.y + 47f,
            state.bodyPaint
        )
        state.bodyPaint.textSize = 9f
        state.canvas.drawText(
            "${strings.pdfGeneratedOn}: $generatedOn  •  ${strings.creditLabel}",
            MARGIN_X + 18f,
            state.y + 66f,
            state.bodyPaint
        )
        state.y += 94f

        // 4 KPI Summary Strip
        state.drawKpiStrip(
            listOf(
                KpiBox(
                    label = strings.cashEndShortLabel,
                    value = LedgerFormatter.formatTaka(yearly.closingCashInHand),
                    accentColor = if (yearly.closingCashInHand >= 0.0) GREEN_TEXT else RED_TEXT,
                    bgColor = EMERALD_LIGHT
                ),
                KpiBox(
                    label = strings.bkashEndShortLabel,
                    value = LedgerFormatter.formatTaka(yearly.closingBkashBalance),
                    accentColor = BKASH_PINK,
                    bgColor = BKASH_LIGHT
                ),
                KpiBox(
                    label = strings.yearlyIncomeLabel,
                    value = LedgerFormatter.formatTaka(yearly.totalIncome),
                    accentColor = GREEN_TEXT,
                    bgColor = SURFACE_ALT
                ),
                KpiBox(
                    label = strings.yearlyTotalSpendLabel,
                    value = LedgerFormatter.formatTaka(yearly.totalYearSpent),
                    accentColor = RED_TEXT,
                    bgColor = SURFACE_ALT
                )
            )
        )

        // 1. Annual Cash & bKash Reconciliation
        state.drawSectionHeader(strings.yearlyCashReconciliationTitle)
        state.drawStyledKvTable(
            buildList {
                add(PdfKvRow("${strings.yearlyOpeningLabel} (${strings.walletCashLabel})", LedgerFormatter.formatTaka(yearly.openingCashInHand), INK))
                add(PdfKvRow("${strings.yearlyOpeningLabel} (${strings.walletBkashLabel})", LedgerFormatter.formatTaka(yearly.openingBkashBalance), BKASH_PINK))
                add(PdfKvRow(strings.yearlyIncomeLabel, LedgerFormatter.formatTaka(yearly.totalIncome), GREEN_TEXT))
                add(PdfKvRow(strings.yearlyPersonalSpendLabel, LedgerFormatter.formatTaka(yearly.totalPersonalExpenses), RED_TEXT))
                add(PdfKvRow(strings.messFoodPaidLabel, LedgerFormatter.formatTaka(yearly.totalMessDepositsPaid), INK))
                if (yearly.totalBkashCashInFromHand > 0.0 || yearly.totalBkashCashOutToHand > 0.0) {
                    add(
                        PdfKvRow(
                            "${strings.bkashCashInLabel} / ${strings.bkashCashOutLabel}",
                            "${LedgerFormatter.formatTaka(yearly.totalBkashCashInFromHand)} / ${LedgerFormatter.formatTaka(yearly.totalBkashCashOutToHand)}",
                            BKASH_PINK
                        )
                    )
                }
                add(PdfKvRow(strings.yearlyTotalSpendLabel, LedgerFormatter.formatTaka(yearly.totalYearSpent), RED_TEXT))
                add(
                    PdfKvRow(
                        strings.yearlyNetSavingsLabel,
                        LedgerFormatter.formatTaka(yearly.netYearSavings, showSign = true),
                        if (yearly.netYearSavings >= 0.0) GREEN_TEXT else RED_TEXT
                    )
                )
                add(
                    PdfKvRow(
                        "${strings.yearlyClosingLabel} (${strings.walletCashLabel})",
                        LedgerFormatter.formatTaka(yearly.closingCashInHand),
                        if (yearly.closingCashInHand >= 0.0) GREEN_TEXT else RED_TEXT,
                        highlight = true,
                        highlightBg = EMERALD_LIGHT
                    )
                )
                add(
                    PdfKvRow(
                        "${strings.yearlyClosingLabel} (${strings.walletBkashLabel})",
                        LedgerFormatter.formatTaka(yearly.closingBkashBalance),
                        if (yearly.closingBkashBalance >= 0.0) BKASH_PINK else RED_TEXT,
                        highlight = true,
                        highlightBg = BKASH_LIGHT
                    )
                )
            }
        )

        // 2. Annual Mess & Meals Summary
        state.drawSectionHeader(strings.yearlyMessReconciliationTitle)
        val messClosingStr = when {
            yearly.closingMessBalance > 0.5 -> "${strings.youWillGetBackLabel}: ${LedgerFormatter.formatTaka(yearly.closingMessBalance)}"
            yearly.closingMessBalance < -0.5 -> "${strings.youNeedToPayLabel}: ${LedgerFormatter.formatTaka(abs(yearly.closingMessBalance))}"
            else -> strings.settled
        }
        state.drawStyledKvTable(
            buildList {
                if (abs(yearly.openingMessBalance) > 0.5) {
                    add(
                        PdfKvRow(
                            strings.yearlyOpeningLabel,
                            LedgerFormatter.formatTaka(yearly.openingMessBalance, showSign = true),
                            if (yearly.openingMessBalance >= 0.0) GREEN_TEXT else RED_TEXT
                        )
                    )
                }
                add(PdfKvRow(strings.mealsEatenLabel, "${LedgerFormatter.formatDecimal(yearly.totalMessMeals)} ${strings.mealsUnit}", INK))
                add(PdfKvRow(strings.messFoodPaidLabel, LedgerFormatter.formatTaka(yearly.totalMessDepositsPaid), GREEN_TEXT))
                if (yearly.totalMessFixedBills > 0.0) {
                    add(PdfKvRow(strings.fixedBillsLabel, LedgerFormatter.formatTaka(yearly.totalMessFixedBills), INK))
                }
                add(PdfKvRow(strings.yearlyMessCostLabel, LedgerFormatter.formatTaka(yearly.totalMessCost), RED_TEXT))
                add(
                    PdfKvRow(
                        "${strings.yearlyClosingLabel} (${strings.messBalance})",
                        messClosingStr,
                        when {
                            yearly.closingMessBalance > 0.5 -> GREEN_TEXT
                            yearly.closingMessBalance < -0.5 -> RED_TEXT
                            else -> INK
                        },
                        highlight = true,
                        highlightBg = EMERALD_LIGHT
                    )
                )
            }
        )

        // 3. 12-Month Breakdown Table
        state.drawSectionHeader("${strings.yearlyBreakdownTitle} (${yearly.year})")
        state.drawYearlyMonthsTable(yearly.months, strings)

        // 4. Annual Category Expense Breakdown
        if (yearly.spendingMix.isNotEmpty()) {
            state.drawSectionHeader(strings.spendingMixTitle)
            state.drawColorBreakdownTable(yearly.spendingMix, strings)
        }

        // 5. Annual Bidirectional Loan Ledger
        if (yearly.totalLoanGiven > 0.0 ||
            yearly.totalLoanReturned > 0.0 ||
            yearly.totalLoanTaken > 0.0 ||
            yearly.totalLoanRepaid > 0.0 ||
            yearly.yearLoans.isNotEmpty()
        ) {
            state.drawSectionHeader(strings.yearlyLoanLedgerTitle)
            state.drawStyledKvTable(
                listOf(
                    PdfKvRow(strings.loanTotalGivenLabel, LedgerFormatter.formatTaka(yearly.totalLoanGiven), RED_TEXT),
                    PdfKvRow(strings.loanTotalReturnedLabel, LedgerFormatter.formatTaka(yearly.totalLoanReturned), GREEN_TEXT),
                    PdfKvRow(
                        strings.loanReceivableDueLabel,
                        LedgerFormatter.formatTaka(yearly.unsettledLentAmount),
                        if (yearly.unsettledLentAmount > 0.5) AMBER_TEXT else GREEN_TEXT,
                        highlight = true,
                        highlightBg = SURFACE_ALT
                    ),
                    PdfKvRow(strings.loanTotalBorrowedLabel, LedgerFormatter.formatTaka(yearly.totalLoanTaken), AMBER_TEXT),
                    PdfKvRow(strings.loanTotalRepaidLabel, LedgerFormatter.formatTaka(yearly.totalLoanRepaid), GREEN_TEXT),
                    PdfKvRow(
                        strings.loanPayableDueLabel,
                        LedgerFormatter.formatTaka(yearly.unsettledBorrowedAmount),
                        if (yearly.unsettledBorrowedAmount > 0.5) RED_TEXT else GREEN_TEXT,
                        highlight = true,
                        highlightBg = SURFACE_ALT
                    )
                )
            )
            val nowMs = System.currentTimeMillis()
            yearly.yearLoans.forEachIndexed { idx, loan ->
                val isBorrowed = loan.transactionCategory == TransactionCategory.LOAN_TAKEN
                val typeTag = if (isBorrowed) strings.modeLoanTaken else strings.modeLoanGiven
                val name = loan.note.ifBlank { typeTag }
                val datePart = LedgerFormatter.formatShortDateTime(loan.dateMillis)
                val carriedTag = if (loan.monthKey.isNotBlank() && loan.monthKey < "${yearly.year}-01") {
                    " [${strings.loanCarriedBadge}]"
                } else ""
                val settledPart = if (loan.loanSettled && loan.settledDateMillis > 0L) {
                    " (${LedgerFormatter.formatShortDate(loan.settledDateMillis)})"
                } else ""
                val walletPart = if (loan.walletType == WalletType.BKASH) strings.walletBkashLabel else strings.walletCashLabel
                val isOverdue = !loan.loanSettled && loan.dueDateMillis > 0L && loan.dueDateMillis <= nowMs
                val statusLabel = when {
                    loan.loanSettled -> "✓ ${strings.loanSettledBadge}$settledPart"
                    isOverdue -> strings.loanOverduePrefix.trimEnd(':')
                    else -> if (isBorrowed) strings.loanPayableDueLabel else strings.loanPendingLabel
                }
                val statusColor = when {
                    loan.loanSettled -> GREEN_TEXT
                    isOverdue -> RED_TEXT
                    else -> AMBER_TEXT
                }
                state.drawLedgerRow(
                    index = idx,
                    leftTitle = "$name ($typeTag • $walletPart)$carriedTag",
                    leftSubtitle = "$datePart  •  $statusLabel",
                    rightAmount = LedgerFormatter.formatTaka(loan.amount),
                    amountColor = statusColor
                )
            }
        }

        state.finishCurrentPage()
        return doc
    }

    private fun categoryColorArgb(catKey: String): Int = when (catKey) {
        "MESS" -> 0xFF0F6B4E.toInt()
        TransactionCategory.FOOD_TEA.name -> 0xFFD97706.toInt()
        TransactionCategory.RENT.name -> 0xFF0284C7.toInt()
        TransactionCategory.COLLEGE.name -> 0xFF2563EB.toInt()
        TransactionCategory.COACHING.name -> 0xFF6366F1.toInt()
        TransactionCategory.TRANSPORT.name -> 0xFF0D9488.toInt()
        TransactionCategory.STUDY.name -> 0xFF06B6D4.toInt()
        TransactionCategory.MOBILE_NET.name -> 0xFF9333EA.toInt()
        TransactionCategory.SHOPPING.name -> 0xFFEC4899.toInt()
        TransactionCategory.HEALTH.name -> 0xFFDC2626.toInt()
        TransactionCategory.LOAN_GIVEN.name -> 0xFFF97316.toInt()
        TransactionCategory.LOAN_RETURNED.name -> 0xFF16A34A.toInt()
        TransactionCategory.LOAN_TAKEN.name -> 0xFFB45309.toInt()
        TransactionCategory.LOAN_REPAID.name -> 0xFF15803D.toInt()
        TransactionCategory.BKASH_CASHIN.name -> 0xFFC026D3.toInt()
        TransactionCategory.BKASH_CASHOUT.name -> 0xFFE2136E.toInt()
        TransactionCategory.BKASH_SEND_MONEY.name -> 0xFFBE185D.toInt()
        TransactionCategory.BKASH_RECHARGE.name -> 0xFF7C3AED.toInt()
        TransactionCategory.BKASH_PAYMENT.name -> 0xFFDB2777.toInt()
        TransactionCategory.ALLOWANCE.name -> 0xFF10B981.toInt()
        TransactionCategory.TUITION.name -> 0xFF0891B2.toInt()
        TransactionCategory.UTILITY_BILLS.name -> 0xFF78350F.toInt()
        else -> 0xFF64748B.toInt()
    }

    private data class KpiBox(
        val label: String,
        val value: String,
        val accentColor: Int,
        val bgColor: Int
    )

    private data class PdfKvRow(
        val label: String,
        val value: String,
        val valueColor: Int,
        val highlight: Boolean = false,
        val highlightBg: Int = EMERALD_LIGHT
    )

    private class PageCursor(
        private val doc: PdfDocument,
        private val monthLabel: String,
        private val strings: AppStrings
    ) {
        var pageNumber = 0
            private set
        private var currentPage: PdfDocument.Page? = null
        lateinit var canvas: Canvas
            private set
        var y = MARGIN_X

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 0.8f
            color = BORDER
        }
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            color = INK
            textSize = 14f
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            color = INK
            textSize = 10f
        }
        val boldBodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            color = INK
            textSize = 10f
        }
        val mutedPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            color = MUTED
            textSize = 9f
        }

        fun startNewPage() {
            finishCurrentPage()
            pageNumber += 1
            val info = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
            val page = doc.startPage(info)
            currentPage = page
            canvas = page.canvas
            y = 34f
        }

        fun ensureSpace(neededHeight: Float) {
            if (y + neededHeight > BOTTOM_LIMIT) {
                startNewPage()
            }
        }

        fun finishCurrentPage() {
            val page = currentPage ?: return
            canvas.drawLine(MARGIN_X, PAGE_HEIGHT - 34f, PAGE_WIDTH - MARGIN_X, PAGE_HEIGHT - 34f, strokePaint)
            mutedPaint.textAlign = Paint.Align.LEFT
            canvas.drawText(
                "${strings.appTitle} • $monthLabel • ${strings.creditLabel}",
                MARGIN_X,
                PAGE_HEIGHT - 19f,
                mutedPaint
            )
            mutedPaint.textAlign = Paint.Align.RIGHT
            canvas.drawText(
                "Page $pageNumber",
                PAGE_WIDTH - MARGIN_X,
                PAGE_HEIGHT - 19f,
                mutedPaint
            )
            mutedPaint.textAlign = Paint.Align.LEFT
            doc.finishPage(page)
            currentPage = null
        }

        fun drawKpiStrip(boxes: List<KpiBox>) {
            ensureSpace(58f)
            val gap = 8f
            val boxWidth = (CONTENT_WIDTH - gap * (boxes.size - 1)) / boxes.size
            val boxHeight = 48f
            boxes.forEachIndexed { idx, box ->
                val left = MARGIN_X + idx * (boxWidth + gap)
                val rect = RectF(left, y, left + boxWidth, y + boxHeight)
                fillPaint.color = box.bgColor
                canvas.drawRoundRect(rect, 9f, 9f, fillPaint)
                canvas.drawRoundRect(rect, 9f, 9f, strokePaint)

                mutedPaint.textSize = 8.5f
                canvas.drawText(box.label, left + 9f, y + 17f, mutedPaint)

                boldBodyPaint.textSize = 11.5f
                boldBodyPaint.color = box.accentColor
                canvas.drawText(box.value, left + 9f, y + 36f, boldBodyPaint)
            }
            boldBodyPaint.textSize = 10f
            boldBodyPaint.color = INK
            mutedPaint.textSize = 9f
            y += boxHeight + 14f
        }

        fun drawSectionHeader(title: String) {
            ensureSpace(34f)
            fillPaint.color = EMERALD
            canvas.drawRoundRect(RectF(MARGIN_X, y + 2f, MARGIN_X + 3.5f, y + 16f), 2f, 2f, fillPaint)
            titlePaint.color = EMERALD
            titlePaint.textSize = 12.5f
            canvas.drawText(title, MARGIN_X + 10f, y + 14f, titlePaint)
            y += 22f
        }

        fun drawEmptyLine(message: String) {
            ensureSpace(24f)
            canvas.drawText(message, MARGIN_X + 6f, y + 14f, mutedPaint)
            y += 22f
        }

        fun drawStyledKvTable(rows: List<PdfKvRow>) {
            val rowHeight = 22f
            val cardHeight = rows.size * rowHeight + 10f
            ensureSpace(cardHeight + 10f)

            val rect = RectF(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + cardHeight)
            fillPaint.color = SURFACE_ALT
            canvas.drawRoundRect(rect, 10f, 10f, fillPaint)
            canvas.drawRoundRect(rect, 10f, 10f, strokePaint)

            var rowY = y + 6f
            rows.forEachIndexed { idx, row ->
                if (row.highlight) {
                    val hlRect = RectF(MARGIN_X + 5f, rowY, PAGE_WIDTH - MARGIN_X - 5f, rowY + rowHeight - 2f)
                    fillPaint.color = row.highlightBg
                    canvas.drawRoundRect(hlRect, 6f, 6f, fillPaint)
                } else if (idx > 0) {
                    canvas.drawLine(MARGIN_X + 10f, rowY, PAGE_WIDTH - MARGIN_X - 10f, rowY, strokePaint)
                }

                val lp = if (row.highlight) boldBodyPaint else bodyPaint
                lp.color = INK
                canvas.drawText(row.label, MARGIN_X + 12f, rowY + 14f, lp)

                boldBodyPaint.textAlign = Paint.Align.RIGHT
                boldBodyPaint.color = row.valueColor
                canvas.drawText(row.value, PAGE_WIDTH - MARGIN_X - 12f, rowY + 14f, boldBodyPaint)
                boldBodyPaint.textAlign = Paint.Align.LEFT
                boldBodyPaint.color = INK

                rowY += rowHeight
            }
            y += cardHeight + 12f
        }

        fun drawColorBreakdownTable(spendingMix: List<CategoryBreakdownItem>, strings: AppStrings) {
            val rowHeight = 24f
            val cardHeight = spendingMix.size * rowHeight + 12f
            ensureSpace(cardHeight + 10f)

            val rect = RectF(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + cardHeight)
            fillPaint.color = SURFACE_ALT
            canvas.drawRoundRect(rect, 10f, 10f, fillPaint)
            canvas.drawRoundRect(rect, 10f, 10f, strokePaint)

            var rowY = y + 8f
            val barMaxW = 110f
            val barStartX = PAGE_WIDTH - MARGIN_X - 210f
            spendingMix.forEach { item ->
                val catLabel = if (item.isMess) {
                    strings.navMess
                } else {
                    strings.categoryLabel(TransactionCategory.fromRaw(item.key))
                }
                val color = categoryColorArgb(item.key)

                // Color Swatch Dot
                fillPaint.color = color
                canvas.drawCircle(MARGIN_X + 17f, rowY + 10f, 4.5f, fillPaint)

                // Category Name
                bodyPaint.color = INK
                canvas.drawText(catLabel, MARGIN_X + 28f, rowY + 14f, bodyPaint)

                // Proportional Bar Track & Fill
                val trackRect = RectF(barStartX, rowY + 6f, barStartX + barMaxW, rowY + 14f)
                fillPaint.color = 0xFFE5E7EB.toInt()
                canvas.drawRoundRect(trackRect, 4f, 4f, fillPaint)

                val fillW = (barMaxW * item.ratio.coerceIn(0.04f, 1f))
                val barRect = RectF(barStartX, rowY + 6f, barStartX + fillW, rowY + 14f)
                fillPaint.color = color
                canvas.drawRoundRect(barRect, 4f, 4f, fillPaint)

                // % + Amount
                boldBodyPaint.textAlign = Paint.Align.RIGHT
                boldBodyPaint.color = INK
                canvas.drawText(
                    "${(item.ratio * 100).toInt()}% • ${LedgerFormatter.formatTaka(item.amount)}",
                    PAGE_WIDTH - MARGIN_X - 12f,
                    rowY + 14f,
                    boldBodyPaint
                )
                boldBodyPaint.textAlign = Paint.Align.LEFT

                rowY += rowHeight
            }
            y += cardHeight + 12f
        }

        fun drawYearlyMonthsTable(months: List<MonthlyRollup>, strings: AppStrings) {
            val headerH = 22f
            val rowH = 20f
            ensureSpace(headerH + rowH * months.size + 14f)

            val shortNames = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
            val xIncome = MARGIN_X + 125f
            val xPersonal = MARGIN_X + 205f
            val xMess = MARGIN_X + 275f
            val xCashEnd = MARGIN_X + 360f
            val xBkashEnd = MARGIN_X + 445f
            val xMessEnd = PAGE_WIDTH - MARGIN_X - 8f

            val hRect = RectF(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + headerH)
            fillPaint.color = EMERALD_LIGHT
            canvas.drawRoundRect(hRect, 6f, 6f, fillPaint)
            boldBodyPaint.color = EMERALD_DARK
            boldBodyPaint.textSize = 8.5f
            canvas.drawText(strings.monthColLabel, MARGIN_X + 8f, y + 14f, boldBodyPaint)
            boldBodyPaint.textAlign = Paint.Align.RIGHT
            canvas.drawText(strings.incomeShortLabel, xIncome, y + 14f, boldBodyPaint)
            canvas.drawText(strings.personalShortLabel, xPersonal, y + 14f, boldBodyPaint)
            canvas.drawText(strings.messShortLabel, xMess, y + 14f, boldBodyPaint)
            canvas.drawText(strings.cashEndShortLabel, xCashEnd, y + 14f, boldBodyPaint)
            canvas.drawText(strings.bkashEndShortLabel, xBkashEnd, y + 14f, boldBodyPaint)
            canvas.drawText(strings.messEndShortLabel, xMessEnd, y + 14f, boldBodyPaint)
            boldBodyPaint.textAlign = Paint.Align.LEFT
            y += headerH + 3f

            bodyPaint.textSize = 8.5f
            boldBodyPaint.textSize = 8.5f
            months.forEachIndexed { idx, m ->
                if (y + rowH > BOTTOM_LIMIT) {
                    startNewPage()
                }
                if (idx % 2 == 0) {
                    fillPaint.color = ROW_STRIPE
                    canvas.drawRoundRect(RectF(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + rowH), 4f, 4f, fillPaint)
                }
                val mName = shortNames.getOrElse(m.monthNumber - 1) { "${m.monthNumber}" }
                boldBodyPaint.textAlign = Paint.Align.LEFT
                boldBodyPaint.color = INK
                canvas.drawText(mName, MARGIN_X + 8f, y + 13.5f, boldBodyPaint)

                bodyPaint.textAlign = Paint.Align.RIGHT
                bodyPaint.color = GREEN_TEXT
                canvas.drawText(LedgerFormatter.formatTaka(m.totalIncome), xIncome, y + 13.5f, bodyPaint)
                bodyPaint.color = RED_TEXT
                canvas.drawText(LedgerFormatter.formatTaka(m.personalExpenses), xPersonal, y + 13.5f, bodyPaint)
                bodyPaint.color = INK
                canvas.drawText(LedgerFormatter.formatTaka(m.messCost), xMess, y + 13.5f, bodyPaint)
                bodyPaint.color = if (m.closingCashInHand >= 0.0) EMERALD else RED_TEXT
                canvas.drawText(LedgerFormatter.formatTaka(m.closingCashInHand), xCashEnd, y + 13.5f, bodyPaint)
                bodyPaint.color = if (m.closingBkashBalance >= 0.0) BKASH_PINK else RED_TEXT
                canvas.drawText(LedgerFormatter.formatTaka(m.closingBkashBalance), xBkashEnd, y + 13.5f, bodyPaint)
                bodyPaint.color = if (m.closingMessBalance >= 0.0) GREEN_TEXT else RED_TEXT
                canvas.drawText(LedgerFormatter.formatTaka(m.closingMessBalance, showSign = true), xMessEnd, y + 13.5f, bodyPaint)
                bodyPaint.textAlign = Paint.Align.LEFT
                y += rowH + 2f
            }
            bodyPaint.textSize = 10f
            boldBodyPaint.textSize = 10f
            boldBodyPaint.color = INK
            y += 10f
        }

        fun drawDailyMealsTable(
            loggedMeals: List<com.example.data.model.MessMealEntry>,
            data: DashboardData,
            strings: AppStrings
        ) {
            val headerH = 22f
            val rowH = 20f
            ensureSpace(headerH + rowH * 2 + 12f)

            fun drawHeader() {
                val hRect = RectF(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + headerH)
                fillPaint.color = EMERALD_LIGHT
                canvas.drawRoundRect(hRect, 6f, 6f, fillPaint)
                boldBodyPaint.color = EMERALD_DARK
                boldBodyPaint.textSize = 9.5f
                canvas.drawText(strings.dateLabel, MARGIN_X + 10f, y + 14f, boldBodyPaint)
                canvas.drawText(
                    "${strings.breakfastLabel} / ${strings.lunchLabel} / ${strings.dinnerLabel}",
                    MARGIN_X + 150f,
                    y + 14f,
                    boldBodyPaint
                )
                boldBodyPaint.textAlign = Paint.Align.RIGHT
                canvas.drawText(strings.totalMealsLabel, PAGE_WIDTH - MARGIN_X - 100f, y + 14f, boldBodyPaint)
                canvas.drawText(strings.todayMealCostLabel, PAGE_WIDTH - MARGIN_X - 10f, y + 14f, boldBodyPaint)
                boldBodyPaint.textAlign = Paint.Align.LEFT
                boldBodyPaint.textSize = 10f
                y += headerH + 3f
            }

            drawHeader()

            loggedMeals.forEachIndexed { idx, meal ->
                if (y + rowH > BOTTOM_LIMIT) {
                    startNewPage()
                    drawHeader()
                }
                if (idx % 2 == 0) {
                    fillPaint.color = ROW_STRIPE
                    canvas.drawRoundRect(RectF(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + rowH), 4f, 4f, fillPaint)
                }

                val dayOverride = data.messSummary.dailyRates[meal.dateKey]
                val matchingCycle = data.messSummary.matchingCycleForDate(meal.dateKey)
                val isPending = dayOverride == null && matchingCycle != null && matchingCycle.rate == null
                val dayRateOpt = data.messSummary.effectiveRateForDate(meal.dateKey)
                val validRate = !isPending && dayRateOpt != null && dayRateOpt > 0.0

                val bld = "${LedgerFormatter.formatDecimal(meal.breakfast)} / ${LedgerFormatter.formatDecimal(meal.lunch)} / ${LedgerFormatter.formatDecimal(meal.dinner)}"
                val costText = when {
                    isPending -> strings.pendingRateBadge
                    validRate -> LedgerFormatter.formatTaka(meal.totalMeals * (dayRateOpt ?: 0.0))
                    else -> "—"
                }

                bodyPaint.color = INK
                canvas.drawText(LedgerFormatter.formatDateKeyLabel(meal.dateKey), MARGIN_X + 10f, y + 13.5f, bodyPaint)
                mutedPaint.color = MUTED
                canvas.drawText(bld, MARGIN_X + 150f, y + 13.5f, mutedPaint)

                boldBodyPaint.textAlign = Paint.Align.RIGHT
                boldBodyPaint.color = EMERALD
                canvas.drawText(
                    "${LedgerFormatter.formatDecimal(meal.totalMeals)}",
                    PAGE_WIDTH - MARGIN_X - 100f,
                    y + 13.5f,
                    boldBodyPaint
                )
                boldBodyPaint.color = if (isPending) AMBER_TEXT else INK
                canvas.drawText(costText, PAGE_WIDTH - MARGIN_X - 10f, y + 13.5f, boldBodyPaint)
                boldBodyPaint.textAlign = Paint.Align.LEFT
                boldBodyPaint.color = INK

                y += rowH + 2f
            }
            y += 10f
        }

        fun drawLedgerRow(
            index: Int,
            leftTitle: String,
            leftSubtitle: String,
            rightAmount: String,
            amountColor: Int
        ) {
            val titleWidth = (CONTENT_WIDTH * 0.68f).toInt()
            val layout = StaticLayout.Builder
                .obtain(leftTitle, 0, leftTitle.length, boldBodyPaint, titleWidth)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setMaxLines(2)
                .build()
            val rowHeight = (layout.height + 20f).coerceAtLeast(34f)
            ensureSpace(rowHeight + 4f)

            if (index % 2 == 0) {
                fillPaint.color = SURFACE_ALT
                canvas.drawRoundRect(
                    RectF(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + rowHeight),
                    6f,
                    6f,
                    fillPaint
                )
            }

            canvas.save()
            canvas.translate(MARGIN_X + 10f, y + 6f)
            layout.draw(canvas)
            canvas.restore()

            canvas.drawText(
                leftSubtitle,
                MARGIN_X + 10f,
                y + layout.height + 15f,
                mutedPaint
            )

            boldBodyPaint.textAlign = Paint.Align.RIGHT
            boldBodyPaint.color = amountColor
            canvas.drawText(
                rightAmount,
                PAGE_WIDTH - MARGIN_X - 10f,
                y + (rowHeight / 2f) + 4f,
                boldBodyPaint
            )
            boldBodyPaint.textAlign = Paint.Align.LEFT
            boldBodyPaint.color = INK

            y += rowHeight + 3f
        }
    }
}
