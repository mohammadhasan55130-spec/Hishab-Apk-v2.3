package com.example

import androidx.compose.ui.graphics.Color
import com.example.data.model.BkashSummary
import com.example.data.model.CollegeRoutineRepository
import com.example.data.model.MealCycleSummary
import com.example.data.model.MealRateCycle
import com.example.data.model.MessSummary
import com.example.data.model.TransactionCategory
import com.example.ui.components.categoryColor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class RoutineAndLedgerModelTest {

    @Test
    fun collegeRoutine_containsAllSixTeachersWithExactPhones() {
        assertEquals(6, CollegeRoutineRepository.teachers.size)
        val expected = mapOf(
            "Nadim" to "01517849935",
            "NS" to "01635636062",
            "ABS" to "01575098722",
            "HR" to "01917176807",
            "MTSR" to "01752743070",
            "RHS" to "01611551326"
        )
        expected.forEach { (code, phone) ->
            val t = CollegeRoutineRepository.teacherForCode(code)
            assertNotNull("Missing teacher $code", t)
            assertEquals(phone, t?.mobile)
        }
    }

    @Test
    fun collegeRoutine_hasFiveWorkingDaysAndSevenPeriods() {
        assertEquals(5, CollegeRoutineRepository.weeklySchedule.size)
        assertEquals(7, CollegeRoutineRepository.periods.size)

        val sunday = CollegeRoutineRepository.weeklySchedule.first { it.calendarDayOfWeek == Calendar.SUNDAY }
        assertEquals("Nadim", sunday.blocks.first().teacherCode)
        assertTrue(sunday.blocks.first().isContinuousOrLab)
        assertEquals(1, sunday.blocks.first().startPeriod)
        assertEquals(3, sunday.blocks.first().endPeriod)

        val thursday = CollegeRoutineRepository.weeklySchedule.first { it.calendarDayOfWeek == Calendar.THURSDAY }
        assertEquals("NS", thursday.blocks.first().teacherCode)
        assertEquals(3, thursday.blocks.first().endPeriod)
    }

    @Test
    fun collegeRoutine_findNextUpcomingClass_respectsLeadTime() {
        val sundayMorning = Calendar.getInstance().apply {
            set(2026, Calendar.NOVEMBER, 29, 10, 0, 0) // Sunday 10:00 AM
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val upcoming = CollegeRoutineRepository.findNextUpcomingClass(
            nowMillis = sundayMorning,
            leadMinutes = 5
        )
        assertNotNull(upcoming)
        assertEquals("Nadim", upcoming!!.block.teacherCode)
        assertEquals(5 * 60_000L, upcoming.classStartMillis - upcoming.triggerMillis)
    }

    @Test
    fun bkashSummary_handlesCashInFromHandAndCashOutToHand() {
        val summary = BkashSummary(
            totalReceived = 5000.0,
            totalCashInFromHand = 800.0,
            totalCashOutToHand = 2000.0,
            totalPersonalSpent = 0.0,
            totalMessPaid = 0.0
        )
        assertEquals(0.0, summary.totalDirectSpent, 0.01)
        assertEquals(3800.0, summary.balance, 0.01)

        // Cash in Hand invariant: Cash Income + bKash Cash-Out - All Personal Expenses - All Mess Deposits - Cash -> bKash
        val cashIncome = 1500.0
        val personalExpenses = 1800.0
        val messDeposits = 1000.0
        val cashInHand = cashIncome + summary.totalCashOutToHand - personalExpenses - messDeposits - summary.totalCashInFromHand
        assertEquals(-100.0, cashInHand, 0.01)
        // Total wealth across Cash + bKash equals external inflows minus external expenses/deposits
        assertEquals(cashIncome + summary.totalReceived - personalExpenses - messDeposits, cashInHand + summary.balance, 0.01)
    }

    @Test
    fun messSummary_unsetRateReturnsNullEffectiveRate() {
        val summary = MessSummary(
            totalMeals = 12.0,
            totalBazar = 600.0,
            totalFixedBills = 0.0,
            totalDeposits = 1000.0,
            mealRate = 0.0,
            fixedSharePerActiveMember = 0.0,
            memberSettlements = emptyList(),
            selfSettlement = null,
            isCustomMealRate = false,
            isRateConfigured = false,
            monthlyCustomRate = null,
            dailyRates = emptyMap(),
            mealCycles = listOf(
                MealCycleSummary(
                    cycle = MealRateCycle("c1", "Cycle 1", "2026-11-01", "2026-11-27", null),
                    mealsInMonth = 12.0,
                    costInMonth = 0.0
                )
            )
        )
        assertNull(summary.effectiveRateForDate("2026-11-10"))
    }

    @Test
    fun messSummary_cyclesDoNotInventMonthlyCustomRate() {
        val summary = MessSummary(
            totalMeals = 60.0,
            totalBazar = 0.0,
            totalFixedBills = 0.0,
            totalDeposits = 3500.0,
            mealRate = 0.0,
            fixedSharePerActiveMember = 0.0,
            memberSettlements = emptyList(),
            selfSettlement = null,
            isCustomMealRate = false,
            isRateConfigured = false,
            monthlyCustomRate = null,
            dailyRates = emptyMap(),
            mealCycles = listOf(
                MealCycleSummary(
                    cycle = MealRateCycle("c1", "১ম বাজার", "2026-11-02", "2026-11-25", 45.5),
                    mealsInMonth = 52.0,
                    costInMonth = 2366.0
                )
            )
        )
        assertNull(summary.monthlyCustomRate)
        assertEquals(0.0, summary.mealRate, 0.001)
        assertTrue(summary.hasAnyPricing)
        assertEquals(45.5, summary.effectiveRateForDate("2026-11-10")!!, 0.001)
    }

    @Test
    fun categoryColors_areAllDistinctAcrossAllCategories() {
        val keys = listOf("MESS") + TransactionCategory.entries.map { it.name }
        val colors = keys.map {
            categoryColor(it, Color.Green, Color.Cyan, Color.Gray)
        }
        assertEquals(keys.size, colors.toSet().size)
    }

    @Test
    fun appUpdateChecker_normalizesGithubReposAndComparesVersions() {
        assertEquals("hasan/messkhata", com.example.update.AppUpdateChecker.normalizeGithubRepo("hasan/messkhata"))
        assertEquals("hasan/messkhata", com.example.update.AppUpdateChecker.normalizeGithubRepo("https://github.com/hasan/messkhata/"))
        assertEquals("hasan/messkhata", com.example.update.AppUpdateChecker.normalizeGithubRepo("github.com/hasan/messkhata.git"))
        assertEquals("", com.example.update.AppUpdateChecker.normalizeGithubRepo("invalid"))

        assertTrue(com.example.update.AppUpdateChecker.compareVersions("2.1", "2.0") > 0)
        assertTrue(com.example.update.AppUpdateChecker.compareVersions("v3.0.1", "2.9") > 0)
        assertEquals(0, com.example.update.AppUpdateChecker.compareVersions("v2.0", "2.0"))
        assertTrue(com.example.update.AppUpdateChecker.compareVersions("1.9", "2.0") < 0)
    }

    @Test
    fun appUpdateChecker_parsesGithubReleaseApkAssetAndFallback() {
        val githubWithApk = """
            {
              "tag_name": "v2.1",
              "draft": false,
              "html_url": "https://github.com/hasan/messkhata/releases/tag/v2.1",
              "body": "Added new features",
              "assets": [
                {
                  "name": "app-release.apk",
                  "browser_download_url": "https://github.com/hasan/messkhata/releases/download/v2.1/app-release.apk"
                }
              ]
            }
        """.trimIndent()
        val parsed = com.example.update.AppUpdateChecker.parseGithubReleaseJson(githubWithApk)
        assertNotNull(parsed)
        assertEquals("2.1", parsed!!.latestVersionName)
        assertEquals("https://github.com/hasan/messkhata/releases/download/v2.1/app-release.apk", parsed.updateUrl)
        assertTrue(com.example.update.AppUpdateChecker.isReleaseNewer(parsed, currentVersionCode = 2, currentVersionName = "2.0"))

        val customJson = """
            {
              "latestVersionCode": 3,
              "latestVersionName": "2.2",
              "updateUrl": "https://example.com/byaktigoto-v2.2.apk",
              "releaseNotesBn": "নতুন আপডেট"
            }
        """.trimIndent()
        val parsedCustom = com.example.update.AppUpdateChecker.parseCustomVersionJson(customJson)
        assertNotNull(parsedCustom)
        assertEquals(3, parsedCustom!!.latestVersionCode)
        assertEquals("https://example.com/byaktigoto-v2.2.apk", parsedCustom.updateUrl)
        assertTrue(com.example.update.AppUpdateChecker.isReleaseNewer(parsedCustom, currentVersionCode = 2, currentVersionName = "2.0"))
    }

    @Test
    fun bkashSummary_directSpendDeductsOnlyFromBkashNotCash() {
        val summary = BkashSummary(
            totalReceived = 3000.0,
            totalCashInFromHand = 500.0,
            totalCashOutToHand = 1000.0,
            totalPersonalSpent = 450.0,
            totalMessPaid = 0.0
        )
        assertEquals(450.0, summary.totalDirectSpent, 0.01)
        assertEquals(2050.0, summary.balance, 0.01)

        // Cash in hand uses only Cash expenses & Cash mess deposits; direct bKash expenses do not reduce Cash
        val cashIncome = 1000.0
        val cashPersonalExpenses = 300.0
        val cashMessDeposits = 200.0
        val cashInHand = cashIncome + summary.totalCashOutToHand - cashPersonalExpenses - cashMessDeposits - summary.totalCashInFromHand
        assertEquals(1000.0, cashInHand, 0.01)
        assertEquals(
            cashIncome + summary.totalReceived - (cashPersonalExpenses + summary.totalPersonalSpent) - cashMessDeposits,
            cashInHand + summary.balance,
            0.01
        )
    }

    private fun millisFor(year: Int, monthOneBased: Int, day: Int): Long {
        return Calendar.getInstance().apply {
            set(year, monthOneBased - 1, day, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    @Test
    fun ledgerCalculator_autoCarriesCashBkashAndMessBalancesIntoNextMonth() {
        val self = com.example.data.model.MessMember(
            id = "self",
            name = "Hasan",
            selfMember = true,
            active = true
        )
        val personal = listOf(
            // Oct: 5000 Cash income, 2000 bKash received, 1200 Cash expense, 500 bKash expense
            com.example.data.model.PersonalTransaction(
                id = "p1",
                type = com.example.data.model.TransactionType.INCOME.name,
                category = "ALLOWANCE",
                amount = 5000.0,
                monthKey = "2026-10",
                wallet = com.example.data.model.WalletType.CASH.name,
                dateMillis = millisFor(2026, 10, 2)
            ),
            com.example.data.model.PersonalTransaction(
                id = "p2",
                type = com.example.data.model.TransactionType.INCOME.name,
                category = "ALLOWANCE",
                amount = 2000.0,
                monthKey = "2026-10",
                wallet = com.example.data.model.WalletType.BKASH.name,
                dateMillis = millisFor(2026, 10, 3)
            ),
            com.example.data.model.PersonalTransaction(
                id = "p3",
                type = com.example.data.model.TransactionType.EXPENSE.name,
                category = "FOOD_TEA",
                amount = 1200.0,
                monthKey = "2026-10",
                wallet = com.example.data.model.WalletType.CASH.name,
                dateMillis = millisFor(2026, 10, 5)
            ),
            com.example.data.model.PersonalTransaction(
                id = "p4",
                type = com.example.data.model.TransactionType.EXPENSE.name,
                category = "SHOPPING",
                amount = 500.0,
                monthKey = "2026-10",
                wallet = com.example.data.model.WalletType.BKASH.name,
                dateMillis = millisFor(2026, 10, 6)
            ),
            // Nov: 400 Cash expense only
            com.example.data.model.PersonalTransaction(
                id = "p5",
                type = com.example.data.model.TransactionType.EXPENSE.name,
                category = "TRANSPORT",
                amount = 400.0,
                monthKey = "2026-11",
                wallet = com.example.data.model.WalletType.CASH.name,
                dateMillis = millisFor(2026, 11, 4)
            )
        )
        val meals = listOf(
            // Oct: 10 meals @ 50 = 500 meal cost
            com.example.data.model.MessMealEntry(
                id = "m1",
                memberId = "self",
                monthKey = "2026-10",
                dateKey = "2026-10-10",
                breakfast = 0.0,
                lunch = 5.0,
                dinner = 5.0
            )
        )
        val messEntries = listOf(
            // Oct: 1000 deposit paid in Cash -> Mess closing = 1000 - 500 = +500; Cash closing = 5000 - 1200 - 1000 = 2800
            com.example.data.model.MessLedgerEntry(
                id = "me1",
                monthKey = "2026-10",
                entryType = com.example.data.model.MessEntryType.DEPOSIT.name,
                amount = 1000.0,
                memberId = "self",
                wallet = com.example.data.model.WalletType.CASH.name,
                dateMillis = millisFor(2026, 10, 4)
            )
        )
        val rates = mapOf("2026-10" to 50.0, "2026-11" to 50.0)

        val oct = com.example.ui.viewmodel.LedgerCalculator.computeDashboard(
            monthKey = "2026-10",
            dateKey = "2026-10-15",
            customMealRates = rates,
            dailyMealRates = emptyMap(),
            mealRateCycles = emptyList(),
            allPersonal = personal,
            allMembers = listOf(self),
            allMeals = meals,
            allMessEntries = messEntries
        )
        assertEquals(2800.0, oct.cashInHand, 0.01)
        assertEquals(1500.0, oct.bkashSummary.balance, 0.01)
        assertEquals(500.0, oct.messSummary.closingBalance, 0.01)

        val nov = com.example.ui.viewmodel.LedgerCalculator.computeDashboard(
            monthKey = "2026-11",
            dateKey = "2026-11-15",
            customMealRates = rates,
            dailyMealRates = emptyMap(),
            mealRateCycles = emptyList(),
            allPersonal = personal,
            allMembers = listOf(self),
            allMeals = meals,
            allMessEntries = messEntries
        )
        // Nov opening equals Oct closing across Cash, bKash, and Mess
        assertEquals(oct.cashInHand, nov.openingCashInHand, 0.01)
        assertEquals(oct.bkashSummary.balance, nov.bkashSummary.openingBalance, 0.01)
        assertEquals(oct.messSummary.closingBalance, nov.messSummary.openingBalance, 0.01)

        // Nov closing reflects the carried balances minus Nov 400 Cash expense
        assertEquals(2400.0, nov.cashInHand, 0.01)
        assertEquals(1500.0, nov.bkashSummary.balance, 0.01)
        assertEquals(500.0, nov.messSummary.closingBalance, 0.01)
    }

    @Test
    fun ledgerCalculator_tracksBidirectionalLoansRolloverAndSettlement() {
        val self = com.example.data.model.MessMember(
            id = "self",
            name = "Hasan",
            selfMember = true,
            active = true
        )
        val octLent = com.example.data.model.PersonalTransaction(
            id = "l_given",
            type = com.example.data.model.TransactionType.EXPENSE.name,
            category = "LOAN_GIVEN",
            amount = 1000.0,
            note = "Rahim",
            monthKey = "2026-10",
            wallet = com.example.data.model.WalletType.CASH.name,
            dueDateMillis = millisFor(2026, 10, 20),
            loanSettled = false,
            dateMillis = millisFor(2026, 10, 5)
        )
        val octBorrowed = com.example.data.model.PersonalTransaction(
            id = "l_taken",
            type = com.example.data.model.TransactionType.INCOME.name,
            category = "LOAN_TAKEN",
            amount = 1500.0,
            note = "Karim",
            monthKey = "2026-10",
            wallet = com.example.data.model.WalletType.BKASH.name,
            dueDateMillis = millisFor(2026, 11, 25),
            loanSettled = false,
            dateMillis = millisFor(2026, 10, 12)
        )

        val novBeforeSettle = com.example.ui.viewmodel.LedgerCalculator.computeDashboard(
            monthKey = "2026-11",
            dateKey = "2026-11-10",
            customMealRates = emptyMap(),
            dailyMealRates = emptyMap(),
            mealRateCycles = emptyList(),
            allPersonal = listOf(octLent, octBorrowed),
            allMembers = listOf(self),
            allMeals = emptyList(),
            allMessEntries = emptyList(),
            nowMillis = millisFor(2026, 11, 10)
        )
        assertEquals(2, novBeforeSettle.carriedLoans.size)
        assertEquals(2, novBeforeSettle.allPendingLoans.size)
        assertEquals(1, novBeforeSettle.overdueLoans.size)
        assertEquals("l_given", novBeforeSettle.overdueLoans.first().id)

        // Settle Borrowed loan in November via Cash
        val novSettledBorrowed = octBorrowed.copy(
            loanSettled = true,
            settledDateMillis = millisFor(2026, 11, 15)
        )
        val novRepaymentTx = com.example.data.model.PersonalTransaction(
            id = "l_repaid",
            type = com.example.data.model.TransactionType.EXPENSE.name,
            category = "LOAN_REPAID",
            amount = 1500.0,
            note = "Karim",
            monthKey = "2026-11",
            wallet = com.example.data.model.WalletType.CASH.name,
            dateMillis = millisFor(2026, 11, 15)
        )
        val novAfterSettle = com.example.ui.viewmodel.LedgerCalculator.computeDashboard(
            monthKey = "2026-11",
            dateKey = "2026-11-15",
            customMealRates = emptyMap(),
            dailyMealRates = emptyMap(),
            mealRateCycles = emptyList(),
            allPersonal = listOf(octLent, novSettledBorrowed, novRepaymentTx),
            allMembers = listOf(self),
            allMeals = emptyList(),
            allMessEntries = emptyList(),
            nowMillis = millisFor(2026, 11, 16)
        )
        // Only octLent remains pending, while both remain visible in Nov carriedLoans because borrowed was settled in Nov
        assertEquals(1, novAfterSettle.allPendingLoans.size)
        assertEquals("l_given", novAfterSettle.allPendingLoans.first().id)
        assertEquals(2, novAfterSettle.carriedLoans.size)
        assertEquals(-2500.0, novAfterSettle.cashInHand, 0.01) // -1000 lent in Oct - 1500 repaid in Nov
        assertEquals(1500.0, novAfterSettle.bkashSummary.balance, 0.01)
    }

    @Test
    fun ledgerCalculator_computes12MonthYearlySummaryWithRollover() {
        val self = com.example.data.model.MessMember(
            id = "self",
            name = "Hasan",
            selfMember = true,
            active = true
        )
        val personal = listOf(
            // Prior year (2025-12) leaves +500 Cash
            com.example.data.model.PersonalTransaction(
                id = "y0",
                type = com.example.data.model.TransactionType.INCOME.name,
                category = "ALLOWANCE",
                amount = 500.0,
                monthKey = "2025-12",
                wallet = com.example.data.model.WalletType.CASH.name,
                dateMillis = millisFor(2025, 12, 20)
            ),
            // 2026-01: +3000 Cash income, -1000 Food
            com.example.data.model.PersonalTransaction(
                id = "y1",
                type = com.example.data.model.TransactionType.INCOME.name,
                category = "ALLOWANCE",
                amount = 3000.0,
                monthKey = "2026-01",
                wallet = com.example.data.model.WalletType.CASH.name,
                dateMillis = millisFor(2026, 1, 5)
            ),
            com.example.data.model.PersonalTransaction(
                id = "y2",
                type = com.example.data.model.TransactionType.EXPENSE.name,
                category = "FOOD_TEA",
                amount = 1000.0,
                monthKey = "2026-01",
                wallet = com.example.data.model.WalletType.CASH.name,
                dateMillis = millisFor(2026, 1, 10)
            ),
            // 2026-06: +2000 bKash, -600 Lent (unpaid)
            com.example.data.model.PersonalTransaction(
                id = "y3",
                type = com.example.data.model.TransactionType.INCOME.name,
                category = "ALLOWANCE",
                amount = 2000.0,
                monthKey = "2026-06",
                wallet = com.example.data.model.WalletType.BKASH.name,
                dateMillis = millisFor(2026, 6, 3)
            ),
            com.example.data.model.PersonalTransaction(
                id = "y4",
                type = com.example.data.model.TransactionType.EXPENSE.name,
                category = "LOAN_GIVEN",
                amount = 600.0,
                note = "Sakib",
                monthKey = "2026-06",
                wallet = com.example.data.model.WalletType.BKASH.name,
                dateMillis = millisFor(2026, 6, 12)
            )
        )

        val dash = com.example.ui.viewmodel.LedgerCalculator.computeDashboard(
            monthKey = "2026-06",
            dateKey = "2026-06-15",
            customMealRates = emptyMap(),
            dailyMealRates = emptyMap(),
            mealRateCycles = emptyList(),
            allPersonal = personal,
            allMembers = listOf(self),
            allMeals = emptyList(),
            allMessEntries = emptyList()
        )
        val yearly = dash.yearlySummary
        assertNotNull(yearly)
        assertEquals("2026", yearly!!.year)
        assertEquals(12, yearly.months.size)
        assertEquals(500.0, yearly.openingCashInHand, 0.01)
        assertEquals(2500.0, yearly.closingCashInHand, 0.01)
        assertEquals(1400.0, yearly.closingBkashBalance, 0.01)
        assertEquals(5000.0, yearly.totalIncome, 0.01)
        assertEquals(1600.0, yearly.totalYearSpent, 0.01)
        assertEquals(600.0, yearly.unsettledLentAmount, 0.01)
        assertEquals(0.0, yearly.unsettledBorrowedAmount, 0.01)
        assertEquals(1, yearly.yearLoans.size)

        // Verify month-to-month opening/closing chain across all 12 months
        for (i in 1 until 12) {
            assertEquals(
                yearly.months[i - 1].closingCashInHand,
                yearly.months[i].openingCashInHand,
                0.01
            )
            assertEquals(
                yearly.months[i - 1].closingBkashBalance,
                yearly.months[i].openingBkashBalance,
                0.01
            )
            assertEquals(
                yearly.months[i - 1].closingMessBalance,
                yearly.months[i].openingMessBalance,
                0.01
            )
        }
    }
}
