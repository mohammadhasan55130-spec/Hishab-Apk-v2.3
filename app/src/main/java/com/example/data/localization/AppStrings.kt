package com.example.data.localization

import com.example.data.model.MessEntryType
import com.example.data.model.TransactionCategory
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs

enum class AppLanguage {
    EN,
    BN
}

object LedgerFormatter {
    private val enLocale = Locale.Builder().setLanguage("en").setRegion("BD").build()
    private val intFormatter = ThreadLocal.withInitial {
        NumberFormat.getNumberInstance(enLocale).apply {
            maximumFractionDigits = 0
            minimumFractionDigits = 0
        }
    }
    private val decFormatter = ThreadLocal.withInitial {
        NumberFormat.getNumberInstance(enLocale).apply {
            maximumFractionDigits = 2
            minimumFractionDigits = 0
        }
    }

    fun formatTaka(amount: Double, showSign: Boolean = false): String {
        val formatter = if (abs(amount - amount.toLong()) < 0.01) {
            intFormatter.get()
        } else {
            decFormatter.get()
        } ?: NumberFormat.getNumberInstance(enLocale)
        val formatted = formatter.format(abs(amount))
        val prefix = when {
            amount < -0.005 -> "-৳"
            showSign && amount > 0.005 -> "+৳"
            else -> "৳"
        }
        return "$prefix$formatted"
    }

    fun formatDecimal(value: Double): String {
        return if (abs(value - value.toLong()) < 0.01) {
            value.toLong().toString()
        } else {
            String.format(Locale.US, "%.1f", value)
        }
    }

    fun currentMonthKey(): String {
        val cal = Calendar.getInstance()
        return String.format(
            Locale.US,
            "%04d-%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1
        )
    }

    fun currentDateKey(): String {
        val cal = Calendar.getInstance()
        return String.format(
            Locale.US,
            "%04d-%02d-%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun shiftMonthKey(monthKey: String, deltaMonths: Int): String {
        val parts = monthKey.split("-")
        val year = parts.getOrNull(0)?.toIntOrNull() ?: 2026
        val month = parts.getOrNull(1)?.toIntOrNull() ?: 1
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, (month - 1).coerceIn(0, 11))
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, deltaMonths)
        }
        return String.format(
            Locale.US,
            "%04d-%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1
        )
    }

    fun shiftDateKey(dateKey: String, deltaDays: Int): String {
        val parts = dateKey.split("-")
        val year = parts.getOrNull(0)?.toIntOrNull() ?: 2026
        val month = parts.getOrNull(1)?.toIntOrNull() ?: 1
        val day = parts.getOrNull(2)?.toIntOrNull() ?: 1
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, (month - 1).coerceIn(0, 11))
            set(Calendar.DAY_OF_MONTH, day.coerceIn(1, 31))
            add(Calendar.DAY_OF_MONTH, deltaDays)
        }
        return String.format(
            Locale.US,
            "%04d-%02d-%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun monthKeyFromMillis(millis: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        return String.format(
            Locale.US,
            "%04d-%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1
        )
    }

    fun formatMonthLabel(monthKey: String): String {
        val parts = monthKey.split("-")
        val year = parts.getOrNull(0)?.toIntOrNull() ?: 2026
        val month = parts.getOrNull(1)?.toIntOrNull() ?: 1
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, (month - 1).coerceIn(0, 11))
            set(Calendar.DAY_OF_MONTH, 1)
        }
        return SimpleDateFormat("MMM yyyy", Locale.US).format(cal.time)
    }

    fun formatDateKeyLabel(dateKey: String): String {
        val parts = dateKey.split("-")
        val year = parts.getOrNull(0)?.toIntOrNull() ?: 2026
        val month = parts.getOrNull(1)?.toIntOrNull() ?: 1
        val day = parts.getOrNull(2)?.toIntOrNull() ?: 1
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, (month - 1).coerceIn(0, 11))
            set(Calendar.DAY_OF_MONTH, day.coerceIn(1, 31))
        }
        return SimpleDateFormat("EEE, dd MMM", Locale.US).format(cal.time)
    }

    private val shortDateFormat = ThreadLocal.withInitial {
        SimpleDateFormat("dd MMM", Locale.US)
    }
    private val shortDateTimeFormat = ThreadLocal.withInitial {
        SimpleDateFormat("dd MMM, hh:mm a", Locale.US)
    }
    private val dateKeyFormat = ThreadLocal.withInitial {
        SimpleDateFormat("yyyy-MM-dd", Locale.US)
    }

    fun formatShortDate(millis: Long): String {
        if (millis <= 0L) return ""
        return shortDateFormat.get()?.format(Date(millis)) ?: ""
    }

    fun formatShortDateTime(millis: Long): String {
        if (millis <= 0L) return ""
        return shortDateTimeFormat.get()?.format(Date(millis)) ?: ""
    }

    fun dateKeyFromMillis(millis: Long): String {
        if (millis <= 0L) return currentDateKey()
        return dateKeyFormat.get()?.format(Date(millis)) ?: currentDateKey()
    }

    fun defaultDateMillisForMonth(monthKey: String): Long {
        val currentMonth = currentMonthKey()
        if (monthKey == currentMonth) return System.currentTimeMillis()
        val parts = monthKey.split("-")
        val year = parts.getOrNull(0)?.toIntOrNull() ?: 2026
        val month = parts.getOrNull(1)?.toIntOrNull() ?: 1
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, (month - 1).coerceIn(0, 11))
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
        }
        return cal.timeInMillis
    }

    fun localMillisToUtcMidnight(localMillis: Long): Long {
        val localCal = Calendar.getInstance().apply {
            if (localMillis > 0L) timeInMillis = localMillis
        }
        return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(
                localCal.get(Calendar.YEAR),
                localCal.get(Calendar.MONTH),
                localCal.get(Calendar.DAY_OF_MONTH)
            )
        }.timeInMillis
    }

    fun utcMidnightToLocalMillis(utcMillis: Long, referenceLocalMillis: Long = System.currentTimeMillis()): Long {
        val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = utcMillis
        }
        val refCal = Calendar.getInstance().apply {
            if (referenceLocalMillis > 0L) timeInMillis = referenceLocalMillis
        }
        return Calendar.getInstance().apply {
            set(Calendar.YEAR, utcCal.get(Calendar.YEAR))
            set(Calendar.MONTH, utcCal.get(Calendar.MONTH))
            set(Calendar.DAY_OF_MONTH, utcCal.get(Calendar.DAY_OF_MONTH))
            set(Calendar.HOUR_OF_DAY, refCal.get(Calendar.HOUR_OF_DAY))
            set(Calendar.MINUTE, refCal.get(Calendar.MINUTE))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun dateKeyToUtcMidnight(dateKey: String): Long {
        val parts = dateKey.split("-")
        val year = parts.getOrNull(0)?.toIntOrNull() ?: 2026
        val month = parts.getOrNull(1)?.toIntOrNull() ?: 1
        val day = parts.getOrNull(2)?.toIntOrNull() ?: 1
        return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(year, (month - 1).coerceIn(0, 11), day.coerceIn(1, 31))
        }.timeInMillis
    }

    fun utcMidnightToDateKey(utcMillis: Long): String {
        val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = utcMillis
        }
        return String.format(
            Locale.US,
            "%04d-%02d-%02d",
            utcCal.get(Calendar.YEAR),
            utcCal.get(Calendar.MONTH) + 1,
            utcCal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun monthStartDateKey(monthKey: String): String = "$monthKey-01"

    fun monthEndDateKey(monthKey: String): String {
        val parts = monthKey.split("-")
        val year = parts.getOrNull(0)?.toIntOrNull() ?: 2026
        val month = parts.getOrNull(1)?.toIntOrNull() ?: 1
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, (month - 1).coerceIn(0, 11))
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        return String.format(Locale.US, "%04d-%02d-%02d", year, month, maxDay)
    }
}

class AppStrings(val lang: AppLanguage) {
    private val isBn: Boolean get() = lang == AppLanguage.BN

    val appTitle: String get() = "ব্যক্তিগত হিসাব"
    val creditLabel: String get() = if (isBn) "ক্রেডিট: হাসান" else "Credit: Hasan"
    val authTagline: String
        get() = if (isBn) "ছাত্রাবাস ও ব্যক্তিগত খরচের সম্পূর্ণ হিসাব" else "Student Mess & Personal Ledger"
    val authSubtitle: String
        get() = if (isBn) {
            "ছাত্রজীবনের মেস, কলেজ, কোচিং ও ব্যক্তিগত সব খরচ অফলাইনেও লিখে রাখুন—নেট পেলেই Google একাউন্টে অটো সিঙ্ক হবে।"
        } else {
            "Track mess meals, college, coaching, and daily personal expenses offline—auto-syncs with Google when connected."
        }
    val authFeature1: String
        get() = if (isBn) "প্রতিদিনের মিল, মেসে দেওয়া ও মাসিক মিল রেট" else "Daily meals, mess payments & monthly meal rate"
    val authFeature2: String
        get() = if (isBn) "বাসা ভাড়া, কলেজ, কোচিং, গাড়ি ভাড়া ও মেডিকেল হিসাব" else "Rent, college, coaching, transport & medical tracking"
    val authFeature3: String
        get() = if (isBn) "অফলাইনেও এন্ট্রি + Google একাউন্টে অটো সিঙ্ক" else "Offline entry + auto cloud sync via Google"
    val signInWithGoogle: String
        get() = if (isBn) "Google দিয়ে সাইন ইন করুন" else "Sign in with Google"
    val continueAsGuest: String
        get() = if (isBn) "অতিথি হিসেবে চালিয়ে যান (Guest)" else "Continue as Guest"
    val guestModeHint: String
        get() = if (isBn) "এই ডিভাইসে হিসাব সেভ হবে • যেকোনো সময় Google-এ সিঙ্ক করুন" else "Saved locally on this device • Sign in anytime for cloud backup"
    val guestProfileTitle: String
        get() = if (isBn) "অতিথি মোড (লোকাল)" else "Guest Mode (Local)"
    val exitGuestLabel: String
        get() = if (isBn) "গেস্ট মোড থেকে বের হন" else "Back to Sign-In"
    val cloudSyncActiveTitle: String
        get() = if (isBn) "Google ক্লাউড ব্যাকআপ চালু" else "Google Cloud Sync Active"
    val cloudSyncActiveBody: String
        get() = if (isBn) "পুরোনো ভার্সন বা অন্য ফোনের সব হিসাব, মিল এবং মিল-রেট এই Google একাউন্টের মাধ্যমে অটো চলে আসবে ও সেভ থাকবে।" else "All entries, meals, and meal rates from older versions or other devices stay synced with this Google account."
    val syncNowLabel: String
        get() = if (isBn) "Google থেকে সিঙ্ক / রিস্টোর করুন" else "Sync & Restore from Google"
    val syncSuccessMessage: String
        get() = if (isBn) "Google থেকে সব হিসাব সফলভাবে সিঙ্ক হয়েছে" else "All data synced & restored from Google"
    val appVersionPrefix: String get() = if (isBn) "অ্যাপ ভার্সন:" else "App Version:"
    val checkUpdateLabel: String get() = if (isBn) "অনলাইন আপডেট চেক করুন" else "Check for App Update"
    val checkingUpdateLabel: String get() = if (isBn) "আপডেট খোঁজা হচ্ছে..." else "Checking for updates..."
    val updateAvailableTitle: String get() = if (isBn) "নতুন ভার্সন আপডেট পাওয়া গেছে" else "New App Update Available"
    val updateAvailableSubtitle: String
        get() = if (isBn) "পুরোনো সব হিসাব অক্ষুণ্ণ রেখেই নতুন আপডেট ইনস্টল করতে পারবেন।" else "Install the latest version seamlessly—all your data stays safe."
    val updateNowLabel: String get() = if (isBn) "এখনই আপডেট করুন" else "Update Now"
    val updateLaterLabel: String get() = if (isBn) "পরে করবো" else "Later"
    val alreadyUpToDateToast: String
        get() = if (isBn) "আপনি সর্বশেষ ভার্সন ব্যবহার করছেন" else "You are already on the latest version"
    val updateOfflineToast: String
        get() = if (isBn) "আপডেট চেক করতে ইন্টারনেট সংযোগ চালু করুন" else "Connect to the internet to check for updates"
    val updateSourceSetupLabel: String
        get() = if (isBn) "আপডেট সোর্স সেটআপ (GitHub / URL)" else "Update Source Setup (GitHub / URL)"
    val updateSourceDialogTitle: String
        get() = if (isBn) "অনলাইন আপডেট সোর্স সেট করুন" else "Configure Online Update Source"
    val updateSourceHelperText: String
        get() = if (isBn) {
            "একবার GitHub রিপোজিটরি (যেমন: username/repo) অথবা version.json লিংক সেট করলে, নতুন ভার্সন আপলোড করলেই অ্যাপ খুললে অটো আপডেট নোটিস আসবে—আর OTG ক্যাবল লাগবে না।"
        } else {
            "Set your GitHub repository (e.g. username/repo) or a version.json URL once. Whenever you publish a new release online, the app will auto-detect and update without OTG."
        }
    val updateGithubRepoLabel: String
        get() = if (isBn) "GitHub রিপোজিটরি (owner/repo বা লিংক)" else "GitHub Repository (owner/repo or URL)"
    val updateGithubRepoPlaceholder: String
        get() = if (isBn) "যেমন: hasan/byaktigoto-hisab" else "e.g. hasan/messkhata"
    val updateJsonUrlLabel: String
        get() = if (isBn) "অথবা Version JSON লিংক (ঐচ্ছিক)" else "Or Version JSON URL (Optional)"
    val updateJsonUrlPlaceholder: String
        get() = "https://.../version.json"
    val updateSourceSavedToast: String
        get() = if (isBn) "আপডেট সোর্স সেভ হয়েছে" else "Update source saved"
    val updateOpenBrowserFailedToast: String
        get() = if (isBn) "ডাউনলোড লিংক খোলা যায়নি" else "Could not open update link"
    val cycleBasedRateLabel: String
        get() = if (isBn) "তারিখের ধাপ অনুযায়ী নির্ধারিত" else "Calculated by Date Periods"

    val navOverview: String get() = if (isBn) "হিসাব" else "Overview"
    val navMess: String get() = if (isBn) "মেস" else "Mess"
    val navPersonal: String get() = if (isBn) "ব্যক্তিগত" else "Personal"
    val navRoutine: String get() = if (isBn) "রুটিন" else "Routine"
    val navPdfReport: String get() = if (isBn) "PDF" else "PDF"

    val cashInHand: String get() = if (isBn) "হাতে নগদ টাকা" else "Cash in Hand"
    val cashInHandFormula: String
        get() = if (isBn) "হাতে আয় + ক্যাশ আউট − নগদ খরচ − ক্যাশ ইন" else "Cash In + Cash Out − Cash Expenses − Cash In to bKash"
    val totalIncome: String get() = if (isBn) "বাড়ি থেকে / আয়" else "From Home / Income"
    val totalMessExpenses: String get() = if (isBn) "মোট মেস খরচ" else "Mess Expenses"
    val totalSpent: String get() = if (isBn) "মোট খরচ" else "Total Spent"
    val remainingBalance: String get() = if (isBn) "হাতে থাকা টাকা" else "Cash in Hand"
    val messBalance: String get() = if (isBn) "মেস হিসাব" else "Mess Balance"
    val messSummaryCardTitle: String get() = if (isBn) "আমার মেস ও মিল হিসাব" else "My Mess & Meals"
    val messFoodPaidLabel: String get() = if (isBn) "মেসে খাবার বাবদ দেওয়া" else "Paid for Mess Food"
    val mealsEatenLabel: String get() = if (isBn) "মোট মিল খেয়েছি" else "Meals Eaten"
    val youWillGetBackLabel: String get() = if (isBn) "আপনি পাবেন" else "Will Get Back"
    val youNeedToPayLabel: String get() = if (isBn) "আরো দিতে হবে" else "Need to Pay"
    val refundable: String get() = if (isBn) "পাবেন" else "Get Back"
    val payable: String get() = if (isBn) "দিতে হবে" else "Need to Pay"
    val settled: String get() = if (isBn) "হিসাব সমান" else "Settled"
    val featuredCategoriesTitle: String get() = if (isBn) "খরচের ক্যাটাগরি" else "Expense Categories"
    val categoryFoodLabel: String get() = if (isBn) "বাহিরে খাওয়া" else "Outside Food"
    val categoryRentLabel: String get() = if (isBn) "বাসা ভাড়া" else "Home Rent"
    val categoryCollegeLabel: String get() = if (isBn) "কলেজ খরচ" else "College"
    val categoryCoachingLabel: String get() = if (isBn) "কোচিং খরচ" else "Coaching"
    val categoryTransportLabel: String get() = if (isBn) "গাড়ি ভাড়া" else "Transport"
    val categoryMedicalLabel: String get() = if (isBn) "মেডিকেল খরচ" else "Medical"
    val categoryUtilityLabel: String get() = if (isBn) "বিল ও নেট" else "Bills & Net"
    val categoryShoppingLabel: String get() = if (isBn) "ব্যক্তিগত কেনাকাটা" else "Shopping"

    val quickActionExpense: String get() = if (isBn) "খুচরা খরচ" else "Pocket Expense"
    val quickActionOutsideFood: String get() = if (isBn) "বাহিরে খাওয়া" else "Outside Food"
    val quickActionIncome: String get() = if (isBn) "বাড়ি থেকে টাকা" else "From Home"
    val quickActionMess: String get() = if (isBn) "মেসে দেওয়া" else "Paid to Mess"
    val quickActionMeal: String get() = if (isBn) "মিল ও দাম" else "Meals & Rate"
    val quickActionLoan: String get() = if (isBn) "হাওলাত হিসাব" else "Loan"
    val quickActionPdf: String get() = if (isBn) "মাসিক PDF" else "PDF Report"

    val mealRateLabel: String get() = if (isBn) "১ মিলের দাম" else "Meal Rate"
    val monthlyMealRateLabel: String get() = if (isBn) "মাসিক মিল রেট" else "Monthly Meal Rate"
    val setMealRateLabel: String get() = if (isBn) "মাসিক মিলের দাম সেট করুন" else "Set Monthly Meal Rate"
    val mealRateHint: String get() = if (isBn) "এই মাসের প্রতি মিলের দাম লিখুন (যেমন: ৫০ বা ৬০)" else "Enter per-meal price for this month (e.g. 50 or 60)"
    val autoRateLabel: String get() = if (isBn) "রিসেট" else "Reset"
    val customRateBadge: String get() = if (isBn) "নির্ধারিত" else "Custom"
    val mealRateNotSetLabel: String get() = if (isBn) "মিল রেট বসানো হয়নি" else "Meal rate not set"
    val setRateAtMonthEndHint: String
        get() = if (isBn) "বাজার শেষে হিসাব বের হলে মিলের দাম বসান" else "Set per-meal price when bazar ends"
    val dailyMealRateLabel: String get() = if (isBn) "এই দিনের মিলের দাম" else "Day's Meal Price"
    val setDailyMealRateTitle: String get() = if (isBn) "এই দিনের মিলের দাম সেট করুন" else "Set Meal Price for This Day"
    val dailyMealRateHint: String get() = if (isBn) "শুধু এই তারিখের প্রতি মিলের দাম (খালি রাখলে মাসিক রেট প্রযোজ্য হবে)" else "Price per meal for this date only (leave blank to use monthly rate)"
    val useMonthlyRateLabel: String get() = if (isBn) "মাসিক রেট ব্যবহার" else "Use Monthly Rate"
    val todayMealCostLabel: String get() = if (isBn) "এই দিনের মিল খরচ" else "Day's Cost"
    val changeRateLabel: String get() = if (isBn) "দাম বদলান" else "Change Price"
    val mealCyclesTitle: String get() = if (isBn) "তারিখ অনুযায়ী মিলের ধাপ" else "Date-Range Meal Periods"
    val addMealCycleLabel: String get() = if (isBn) "+ নতুন ধাপ" else "+ Add Period"
    val editMealCycleTitle: String get() = if (isBn) "মিলের ধাপ এডিট করুন" else "Edit Meal Period"
    val newMealCycleTitle: String get() = if (isBn) "নতুন মিলের ধাপ / বাজার" else "New Meal Period / Bazar"
    val mealCycleEmptyHint: String
        get() = if (isBn) {
            "যেমন: ১–২৭ তারিখ এক রেট, ২৮ তারিখ থেকে নতুন বাজারের রেট। দাম খালি রেখে পরেও সেট করা যাবে।"
        } else {
            "e.g. 1st–27th at one rate, 28th onward a new bazar rate. You can leave price blank and fill it later."
        }
    val startDateLabel: String get() = if (isBn) "শুরুর তারিখ" else "Start Date"
    val endDateLabel: String get() = if (isBn) "শেষের তারিখ" else "End Date"
    val cycleRateLabel: String get() = if (isBn) "প্রতি মিলের দাম (খালি রাখতে পারেন)" else "Rate per Meal (Optional)"
    val cycleRateHint: String
        get() = if (isBn) {
            "দাম এখনো জানা না থাকলে খালি রেখে সেভ করুন—পরে হিসাব বের হলে বসাতে পারবেন।"
        } else {
            "Leave blank if rate isn't settled yet—you can enter or edit it anytime later."
        }
    val cycleNameLabel: String get() = if (isBn) "ধাপের নাম (ঐচ্ছিক)" else "Period Name (Optional)"
    val cycleNamePlaceholder: String get() = if (isBn) "যেমন: ১ম বাজার, নতুন বাজার" else "e.g. 1st Bazar, New Cycle"
    val pendingRateBadge: String get() = if (isBn) "দাম বাকি (পরে দিন)" else "Rate Pending"
    val setRateActionLabel: String get() = if (isBn) "দাম বসান" else "Set Rate"
    val myMealsLabel: String get() = if (isBn) "মিল খেয়েছি" else "Meals Eaten"
    val myDepositLabel: String get() = if (isBn) "মেসে দেওয়া" else "Mess Paid"
    val totalMealsLabel: String get() = if (isBn) "মোট মিল" else "Total Meals"
    val totalBazarLabel: String get() = if (isBn) "মোট বাজার" else "Total Bazar"
    val fixedBillsLabel: String get() = if (isBn) "মেস বিল/ভাড়া" else "Mess Bills"
    val fixedShareLabel: String get() = if (isBn) "বিল" else "Bills"

    val pdfReportTitle: String get() = if (isBn) "মাসিক হিসাব বিবরণী" else "Monthly Ledger Statement"
    val pdfReportSubtitle: String
        get() = if (isBn) "মাসিক আয়, ব্যক্তিগত খরচ, মিল ও মেসের সম্পূর্ণ হিসাব PDF আকারে সেভ বা শেয়ার করুন।" else "Download or share your complete monthly income, personal spending, meals, and mess balance as a PDF."
    val pdfPersonalSummaryTitle: String get() = if (isBn) "ব্যক্তিগত ও নগদ হিসাব" else "Personal & Cash Summary"
    val pdfMessSummaryTitle: String get() = if (isBn) "মেস ও মিল হিসাব" else "Mess Food & Meal Settlement"
    val pdfGeneratedOn: String get() = if (isBn) "তৈরির তারিখ" else "Generated"
    val savePdfLabel: String get() = if (isBn) "PDF সেভ করুন" else "Save PDF"
    val sharePdfLabel: String get() = if (isBn) "PDF শেয়ার" else "Share PDF"
    val pdfSavedMessage: String get() = if (isBn) "মাসিক হিসাব PDF সেভ হয়েছে" else "Monthly PDF saved"
    val pdfErrorMessage: String get() = if (isBn) "PDF তৈরি করা যায়নি" else "Failed to create PDF"
    val allEntriesTitle: String get() = if (isBn) "মাসের সব লেনদেন" else "Monthly Entries"

    val spendingMixTitle: String get() = if (isBn) "খরচের বিভাজন" else "Spending Breakdown"
    val recentActivityTitle: String get() = if (isBn) "সব খরচের বিস্তারিত হিসাব" else "Detailed Monthly Ledger"
    val emptyOverviewTitle: String get() = if (isBn) "এই মাসে কোনো হিসাব নেই" else "No entries for this month"
    val emptyOverviewBody: String
        get() = if (isBn) {
            "নিচের + বাটনে চাপ দিয়ে আপনার আয়, ব্যক্তিগত খরচ, মিল বা মেসের টাকা যোগ করুন।"
        } else {
            "Tap the + button below to log pocket money, personal expenses, meals, or mess payments."
        }
    val addFirstEntry: String get() = if (isBn) "হিসাব যোগ করুন" else "Add Entry"

    val messSubMeals: String get() = if (isBn) "মিল ও দাম" else "Meals & Rate"
    val messSubBazar: String get() = if (isBn) "বাজার ও বিল" else "Bazar & Bills"
    val messSubMembers: String get() = if (isBn) "খাবার বাবদ দেওয়া" else "Mess Food Paid"
    val breakfastLabel: String get() = if (isBn) "সকাল" else "Breakfast"
    val lunchLabel: String get() = if (isBn) "দুপুর" else "Lunch"
    val dinnerLabel: String get() = if (isBn) "রাত" else "Dinner"
    val todayLabel: String get() = if (isBn) "আজ" else "Today"
    val yesterdayLabel: String get() = if (isBn) "গতকাল" else "Yesterday"
    val twoDaysAgoLabel: String get() = if (isBn) "২ দিন আগে" else "2 Days Ago"
    val dateLabel: String get() = if (isBn) "তারিখ" else "Date"
    val pickDateLabel: String get() = if (isBn) "অন্য তারিখ" else "Pick Date"
    val confirmLabel: String get() = if (isBn) "ঠিক আছে" else "OK"
    val membersTitle: String get() = if (isBn) "আমার মেস ব্যালেন্স" else "My Mess Settlement"
    val depositsTitle: String get() = if (isBn) "মেসে খাবার বাবদ দেওয়া তালিকা" else "Mess Food Payment History"
    val dailyMealListTitle: String get() = if (isBn) "প্রতিদিনের মিলের তালিকা" else "Daily Meal Log"
    val dailyMealListEmpty: String get() = if (isBn) "এই মাসে এখনো কোনো মিল যোগ করা হয়নি" else "No meals logged this month yet"
    val mealsUnit: String get() = if (isBn) "মিল" else "meals"
    val dayTotalSpentLabel: String get() = if (isBn) "দিনের খরচ" else "Day Spent"
    val dailyExpenseListTitle: String get() = if (isBn) "প্রতিদিনের খরচের তালিকা" else "Daily Expense List"

    val walletIncome: String get() = if (isBn) "বাড়ি থেকে / আয়" else "From Home / Income"
    val personalExpense: String get() = if (isBn) "খুচরা / বাহিরে খরচ" else "Outside / Pocket"
    val netWallet: String get() = if (isBn) "ব্যক্তিগত ব্যালেন্স" else "Wallet Net"
    val filterAll: String get() = if (isBn) "সব" else "All"
    val filterIncome: String get() = if (isBn) "বাড়ি থেকে / আয়" else "From Home"
    val filterMessPaid: String get() = if (isBn) "মেসে দেওয়া" else "Paid to Mess"
    val filterExpenseOnly: String get() = if (isBn) "খুচরা / বাহিরে খরচ" else "Outside / Pocket"

    val quickAddTitle: String get() = if (isBn) "নতুন হিসাব লিখুন" else "New Entry"
    val editEntryTitle: String get() = if (isBn) "হিসাব সম্পাদনা" else "Edit Entry"
    val modeExpense: String get() = if (isBn) "খুচরা খরচ" else "Pocket Expense"
    val modeIncome: String get() = if (isBn) "বাড়ি থেকে / আয়" else "From Home"
    val modeBazar: String get() = if (isBn) "মেস বাজার" else "Mess Bazar"
    val modeBill: String get() = if (isBn) "মেস বিল" else "Mess Bill"
    val modeDeposit: String get() = if (isBn) "মেসে খাবার বাবদ দেওয়া হয়েছে" else "Paid for Mess Food"
    val modeLoanGiven: String get() = if (isBn) "হাওলাত দিলাম" else "Loan Given"
    val modeLoanReturned: String get() = if (isBn) "হাওলাত ফেরত পেলাম" else "Loan Returned"
    val modeBkashCashOut: String get() = if (isBn) "ক্যাশ আউট (বিকাশ → নগদ)" else "Cash Out (bKash → Cash)"
    val modeBkashCashIn: String get() = if (isBn) "ক্যাশ ইন (নগদ → বিকাশ)" else "Cash In (Cash → bKash)"
    val modeBkashSpend: String get() = if (isBn) "বিকাশ খরচ" else "bKash Spend"

    val walletLabel: String get() = if (isBn) "টাকার মাধ্যম" else "Payment Wallet"
    val walletCashLabel: String get() = if (isBn) "হাতে নগদ" else "Cash"
    val walletBkashLabel: String get() = if (isBn) "বিকাশ" else "bKash"
    val bkashSectionTitle: String get() = if (isBn) "বিকাশ হিসাব" else "bKash Chart"
    val bkashBalanceLabel: String get() = if (isBn) "বিকাশ ব্যালেন্স" else "bKash Balance"
    val bkashReceivedLabel: String get() = if (isBn) "বিকাশ আয়" else "Received in bKash"
    val bkashCashInLabel: String get() = if (isBn) "ক্যাশ ইন" else "Cash In"
    val bkashCashOutLabel: String get() = if (isBn) "ক্যাশ আউট" else "Cash Out"
    val bkashSpentLabel: String get() = if (isBn) "বিকাশ খরচ" else "bKash Spent"
    val bkashMessPaidLabel: String get() = if (isBn) "বিকাশ থেকে মেসে" else "Mess via bKash"
    val totalAvailableAllWallets: String get() = if (isBn) "হাতে + বিকাশ মোট" else "Cash + bKash Total"
    val filterBkashOnly: String get() = if (isBn) "শুধু বিকাশ" else "bKash Only"
    val bkashCashOutNotePlaceholder: String get() = if (isBn) "যেমন: বিকাশ এজেন্ট থেকে তোলা" else "e.g. Cashed out from agent"
    val bkashCashInNotePlaceholder: String get() = if (isBn) "যেমন: হাতের টাকা বিকাশে জমা" else "e.g. Deposited cash to bKash"
    val bkashSpendNotePlaceholder: String get() = if (isBn) "যেমন: সেন্ড মানি, রিচার্জ বা দোকানে পেমেন্ট" else "e.g. Send money, mobile recharge, or payment"
    val bkashCashInHint: String
        get() = if (isBn) "হাতে নগদ টাকা কমবে এবং বিকাশ ব্যালেন্স বাড়বে" else "Deducts from Cash in Hand and adds to bKash Balance"
    val bkashDirectSpendHint: String
        get() = if (isBn) "সরাসরি বিকাশ ব্যালেন্স থেকে কাটা হবে • হাতে নগদ টাকা কমবে না" else "Deducted directly from bKash Balance • Cash in Hand unchanged"
    val bkashReceiveAction: String get() = if (isBn) "বিকাশ আয়" else "+ bKash In"
    val bkashCashInAction: String get() = if (isBn) "ক্যাশ ইন" else "Cash In"
    val bkashCashOutAction: String get() = if (isBn) "ক্যাশ আউট" else "Cash Out"
    val bkashSpendAction: String get() = if (isBn) "বিকাশ খরচ (সেন্ড / রিচার্জ / পেমেন্ট)" else "bKash Spend (Send / Recharge / Pay)"
    val bkashSendMoneyShort: String get() = if (isBn) "সেন্ড মানি" else "Send Money"
    val bkashRechargeShort: String get() = if (isBn) "মোবাইল রিচার্জ" else "Mobile Recharge"
    val bkashPaymentShort: String get() = if (isBn) "পেমেন্ট" else "Payment"
    val bkashWithdrawOnlyHint: String
        get() = if (isBn) "নগদ ও বিকাশ আলাদা হিসাব • বিকাশে সরাসরি খরচ বা পেমেন্ট করলে শুধু বিকাশ ব্যালেন্স কমবে" else "Separate Cash & bKash wallets • Direct bKash spending deducts from bKash Balance"
    val expenseFromCashHint: String
        get() = if (isBn) "টাকার মাধ্যম অনুযায়ী হাতে নগদ অথবা বিকাশ ব্যালেন্স থেকে কাটা হবে" else "Deducted from Cash in Hand or bKash Balance based on selected wallet"
    val syncOfflineQueuedHint: String
        get() = if (isBn) "অফলাইনে সব হিসাব ডিভাইসে সেভ আছে • নেট পেলেই অটো সিঙ্ক হবে" else "All entries saved offline • Will auto-sync when online"

    // Settings Panel
    val settingsTitle: String get() = if (isBn) "সেটিংস ও কন্ট্রোল প্যানেল" else "Settings & Control Panel"
    val accountSectionTitle: String get() = if (isBn) "একাউন্ট ও সিঙ্ক" else "Account & Cloud Sync"
    val switchAccountLabel: String get() = if (isBn) "Google একাউন্ট পরিবর্তন করুন" else "Switch Google Account"
    val themeSectionTitle: String get() = if (isBn) "অ্যাপ থিম (উজ্জ্বল / ডার্ক)" else "App Appearance (Theme)"
    val themeSystemLabel: String get() = if (isBn) "অটো (ফোন)" else "System"
    val themeLightLabel: String get() = if (isBn) "উজ্জ্বল (Bright)" else "Bright"
    val themeDarkLabel: String get() = if (isBn) "ডার্ক (Dark)" else "Dark"
    val notifSoundSectionTitle: String get() = if (isBn) "নোটিফিকেশন সাউন্ড" else "Notification Sound"
    val notifSoundCurrentLabel: String get() = if (isBn) "বর্তমান সাউন্ড:" else "Current Sound:"
    val notifSoundChangeLabel: String get() = if (isBn) "সাউন্ড পরিবর্তন" else "Change Sound"
    val notifSoundDefaultLabel: String get() = if (isBn) "ডিফল্ট নোটিফিকেশন সাউন্ড" else "Default Notification Sound"
    val notifSoundSilentLabel: String get() = if (isBn) "সাইলেন্ট (শব্দহীন)" else "Silent"
    val notifSoundCustomLabel: String get() = if (isBn) "কাস্টম সাউন্ড" else "Custom Sound"
    val notifSoundTestLabel: String get() = if (isBn) "বাজিয়ে দেখুন" else "Test Sound"
    val notifSoundUpdatedToast: String get() = if (isBn) "নোটিফিকেশন সাউন্ড পরিবর্তন হয়েছে" else "Notification sound updated"
    val updateSectionTitle: String get() = if (isBn) "অনলাইন অ্যাপ আপডেট" else "Online App Update"
    val languageSectionTitle: String get() = if (isBn) "অ্যাপের ভাষা" else "App Language"

    val loanSummaryTitle: String get() = if (isBn) "হাওলাত হিসাব" else "Loan Chart"
    val loanTotalGivenLabel: String get() = if (isBn) "হাওলাত দিলাম" else "Lent"
    val loanTotalReturnedLabel: String get() = if (isBn) "ফেরত পেলাম" else "Returned"
    val loanPendingLabel: String get() = if (isBn) "এখনো পাবো" else "Still Due"
    val markLoanReturnedLabel: String get() = if (isBn) "ফেরত পেলাম" else "Got Back"
    val loanSettledBadge: String get() = if (isBn) "পরিশোধিত" else "Paid Back"
    val loanDueTimeTitle: String get() = if (isBn) "ফেরত পাওয়ার সম্ভাব্য সময়" else "Expected Return Date & Time"
    val loanDueOptionalHint: String get() = if (isBn) "সময় পার হলে অ্যাপ থেকে নোটিফিকেশন পাবেন" else "Get notified automatically if overdue"
    val loanDuePickTimeLabel: String get() = if (isBn) "সময় বাছুন" else "Pick Time"
    val loanDueClearLabel: String get() = if (isBn) "সময় বাদ দিন" else "No Reminder"
    val loanDueIn3Days: String get() = if (isBn) "৩ দিন পর" else "+3 Days"
    val loanDueIn7Days: String get() = if (isBn) "৭ দিন পর" else "+7 Days"
    val loanDueIn15Days: String get() = if (isBn) "১৫ দিন পর" else "+15 Days"
    val loanOverdueNoticeTitle: String get() = if (isBn) "হাওলাত ফেরতের সময় পার হয়েছে" else "Overdue Loan Reminder"
    val loanOverduePrefix: String get() = if (isBn) "সময় শেষ:" else "Overdue:"
    val loanExpectedPrefix: String get() = if (isBn) "ফেরত সময়:" else "Due:"
    val loanMarkedSettledToast: String get() = if (isBn) "হাওলাত পরিশোধিত হিসেবে সেভ হয়েছে" else "Loan marked as paid back"

    val routineScreenTitle: String get() = if (isBn) "কলেজ ক্লাস রুটিন ও শিক্ষক" else "College Routine & Faculty"
    val routineAlertsTitle: String get() = if (isBn) "ক্লাস শুরুর অ্যালার্ম / নোটিফিকেশন" else "Class Start Alerts"
    val routineAlertsSubtitle: String get() = if (isBn) "প্রতিদিন প্রতিটি ক্লাস শুরুর আগে বা সময়ে নোটিফিকেশন" else "Get notified automatically before or when classes start"
    val routineLeadTimeLabel: String get() = if (isBn) "কখন নোটিফিকেশন পাবেন:" else "Notify before class:"
    val routineLeadOnTime: String get() = if (isBn) "ঠিক সময়ে" else "On Time"
    val routineLead5Min: String get() = if (isBn) "৫ মিনিট আগে" else "5 min early"
    val routineLead10Min: String get() = if (isBn) "১০ মিনিট আগে" else "10 min early"
    val routineTestAlertLabel: String get() = if (isBn) "টেস্ট নোটিফিকেশন" else "Test Alert"
    val routineNextClassLabel: String get() = if (isBn) "পরবর্তী ক্লাস" else "Next Class"
    val routineFreePeriodLabel: String get() = if (isBn) "বিরতি / নির্ধারিত ক্লাস নেই" else "Free Period / No Class"
    val routineLabContinuousBadge: String get() = if (isBn) "ধারাবাহিক / ল্যাব" else "Continuous / Lab"
    val routineHolidayTitle: String get() = if (isBn) "সাপ্তাহিক ছুটি" else "Weekly Holiday"
    val routineHolidayBody: String get() = if (isBn) "শুক্রবার ও শনিবার কোনো নিয়মিত ক্লাস নেই।" else "No scheduled classes on Friday or Saturday."
    val teachersDirectoryTitle: String get() = if (isBn) "শিক্ষক ও শিক্ষিকাদের তালিকা" else "Faculty Directory"
    val callTeacherLabel: String get() = if (isBn) "কল" else "Call"
    val copiedNumberToast: String get() = if (isBn) "নম্বর কপি হয়েছে" else "Number copied"
    val routineAlertTestSent: String get() = if (isBn) "টেস্ট নোটিফিকেশন পাঠানো হয়েছে" else "Test notification sent"
    val notificationPermHint: String get() = if (isBn) "ক্লাস ও হাওলাত রিমাইন্ডারের জন্য নোটিফিকেশন অনুমতি দিন" else "Allow notifications for class & loan reminders"

    val loanGivenNoteLabel: String get() = if (isBn) "কাকে হাওলাত দিলেন? (ব্যক্তির নাম)" else "Who did you lend to? (Name)"
    val loanReturnedNoteLabel: String get() = if (isBn) "কার কাছ থেকে ফেরত পেলেন? (নাম)" else "Returned by whom? (Name)"
    val loanGivenPlaceholder: String get() = if (isBn) "যেমন: রহিম, ফাহিম" else "e.g. Rahim, Fahim"
    val loanReturnedPlaceholder: String get() = if (isBn) "যেমন: রহিম ফেরত দিয়েছে" else "e.g. Rahim returned"

    val sharedSplitTitle: String get() = if (isBn) "আমার মেস খরচের হিসাব" else "My Mess Cost Breakdown"
    val activeRoommatesLabel: String get() = if (isBn) "মিল বাবদ খরচ" else "Meal Cost"
    val perPersonShareLabel: String get() = if (isBn) "সিট ও বিল" else "Bills & Rent"
    val presetBuaBill: String get() = if (isBn) "খাবারের বুয়ার বিল" else "Cook / Bua Bill"
    val presetGroceries: String get() = if (isBn) "মুদি বাজার" else "Groceries"
    val presetElectricity: String get() = if (isBn) "বিদ্যুৎ বিল" else "Electricity"
    val presetGas: String get() = if (isBn) "গ্যাস বিল" else "Gas"
    val presetWifi: String get() = if (isBn) "ওয়াইফাই" else "Wi-Fi"
    val presetRent: String get() = if (isBn) "সিট/রুম ভাড়া" else "Seat Rent"

    val amountLabel: String get() = if (isBn) "টাকার পরিমাণ (৳)" else "Amount (৳)"
    val titleLabel: String get() = if (isBn) "মেসের কোন বাবদ? (নিজে লিখুন)" else "Mess Payment Purpose (Write custom)"
    val messPurposeHint: String get() = if (isBn) "যেমন: খাবার বাবদ, মাছ-মাংস, অগ্রিম" else "e.g. Mess food, advance, bill"
    val messPurposeChipsTitle: String get() = if (isBn) "মেসের বাবদ বেছে নিন অথবা নিচে লিখুন" else "Pick or write mess purpose"
    val messPurposePresets: List<String>
        get() = if (isBn) {
            listOf("খাবার বাবদ", "মিলের অগ্রিম", "মাছ-মাংস বাবদ", "বুয়া বিল", "বকেয়া পরিশোধ")
        } else {
            listOf("Mess Food", "Meal Advance", "Fish & Meat", "Cook / Bua Bill", "Due Payment")
        }
    val outsideFoodPresetsTitle: String get() = if (isBn) "দ্রুত আইটেম যোগ করুন বা নিচে লিখুন" else "Quick item or write details below"
    val outsideFoodPresets: List<String>
        get() = if (isBn) {
            listOf("২টা চা", "নাস্তা ও চা", "বাহিরে দুপুরের খাবার", "বাহিরে রাতের খাবার", "বিস্কুট / পানি")
        } else {
            listOf("2 Cups Tea", "Snacks & Tea", "Outside Lunch", "Outside Dinner", "Water / Biscuit")
        }
    val noteLabel: String get() = if (isBn) "কী বাবদ খরচ? (বিস্তারিত লিখুন)" else "Item / Detail (e.g. 2 cups tea)"
    val incomeNoteLabel: String get() = if (isBn) "কোথা থেকে বা কী বাবদ পেলেন?" else "Source / Note (e.g. From father)"
    val expenseItemPlaceholder: String get() = if (isBn) "যেমন: ২টা চা, নাস্তা, রিকশা ভাড়া" else "e.g. 2 cups tea, snacks, bus fare"
    val categoryLabel: String get() = if (isBn) "ক্যাটাগরি" else "Category"
    val saveLabel: String get() = if (isBn) "সংরক্ষণ করুন" else "Save"
    val cancelLabel: String get() = if (isBn) "বাতিল" else "Cancel"
    val deleteLabel: String get() = if (isBn) "মুছুন" else "Delete"
    val signOutLabel: String get() = if (isBn) "সাইন আউট" else "Sign Out"
    val retryLabel: String get() = if (isBn) "আবার চেষ্টা" else "Retry"
    val defaultMeName: String get() = if (isBn) "আমি" else "Me"

    // Carry-Forward & Month-to-Month Rollover
    val openingBalanceLabel: String get() = if (isBn) "আগের মাসের জের" else "Opening (Carried)"
    val monthNetLabel: String get() = if (isBn) "এই মাসের নিট" else "This Month Net"
    val closingBalanceLabel: String get() = if (isBn) "শেষ জের" else "Closing Balance"
    val carryForwardHint: String
        get() = if (isBn) "আগের সব মাসের অবশিষ্ট নগদ, বিকাশ, মেস ও বাকি হাওলাত স্বয়ংক্রিয়ভাবে যুক্ত হয়েছে" else "Remaining Cash, bKash, Mess & Unpaid Loans auto-carried from prior months"

    // Bidirectional Loan Tracking (Lent & Borrowed + Repayment Dates)
    val modeLoanTaken: String get() = if (isBn) "হাওলাত নিলাম" else "Borrowed"
    val modeLoanRepaid: String get() = if (isBn) "হাওলাত পরিশোধ" else "Loan Repaid"
    val loanTakenNoteLabel: String get() = if (isBn) "কার কাছ থেকে নিলেন? (নাম)" else "Borrowed from whom? (Name)"
    val loanRepaidNoteLabel: String get() = if (isBn) "কাকে পরিশোধ করলেন? (নাম)" else "Repaid to whom? (Name)"
    val loanTakenPlaceholder: String get() = if (isBn) "যেমন: করিম, রুমমেট" else "e.g. Karim, Roommate"
    val loanRepaidPlaceholder: String get() = if (isBn) "যেমন: করিমকে পরিশোধ" else "e.g. Repaid Karim"
    val loanDueRepayTitle: String get() = if (isBn) "পরিশোধ করার সম্ভাব্য সময়" else "Repayment Due Date & Time"
    val markLoanRepaidLabel: String get() = if (isBn) "পরিশোধ করলাম" else "Repay Now"
    val loanSettledDatePrefix: String get() = if (isBn) "পরিশোধিত:" else "Settled:"
    val loanCarriedBadge: String get() = if (isBn) "আগের মাস থেকে" else "Carried"
    val carriedLoansTitle: String get() = if (isBn) "আগের মাসের বাকি হাওলাত" else "Carried Unpaid Loans"
    val loanReceivableDueLabel: String get() = if (isBn) "পাওনা বাকি" else "Receivable Due"
    val loanPayableDueLabel: String get() = if (isBn) "দেনা বাকি" else "Payable Due"
    val loanTotalBorrowedLabel: String get() = if (isBn) "হাওলাত নিলাম" else "Borrowed"
    val loanTotalRepaidLabel: String get() = if (isBn) "পরিশোধ করলাম" else "Repaid"
    val loanRepaidToast: String get() = if (isBn) "হাওলাত পরিশোধ হিসেবে সেভ হয়েছে" else "Borrowed loan marked as repaid"
    val settleLoanDialogTitleReturn: String get() = if (isBn) "হাওলাত ফেরত নিশ্চিত করুন" else "Confirm Loan Return"
    val settleLoanDialogTitleRepay: String get() = if (isBn) "হাওলাত পরিশোধ নিশ্চিত করুন" else "Confirm Loan Repayment"
    val settleLoanDateLabel: String get() = if (isBn) "পরিশোধের তারিখ" else "Repayment Date"

    // Period Mode & 12-Month Yearly Summary + Yearly PDF
    val periodMonthlyLabel: String get() = if (isBn) "মাসিক" else "Monthly"
    val periodYearlyLabel: String get() = if (isBn) "বাৎসরিক" else "Yearly"
    val yearlySummaryTitle: String get() = if (isBn) "বাৎসরিক হিসাব বিবরণী" else "Yearly Financial Summary"
    val yearlyChartTitle: String get() = if (isBn) "১২ মাসের আয় ও ব্যয়" else "12-Month Income vs Expense"
    val yearlyBreakdownTitle: String get() = if (isBn) "মাসভিত্তিক ১২ মাসের হিসাব" else "Month-by-Month 12-Month Ledger"
    val yearlyOpeningLabel: String get() = if (isBn) "বছরের শুরু (১ জানু)" else "Year Start Opening"
    val yearlyClosingLabel: String get() = if (isBn) "বছর শেষে জের" else "Year-End Closing"
    val yearlyIncomeLabel: String get() = if (isBn) "বাৎসরিক মোট আয়" else "Annual Income"
    val yearlyPersonalSpendLabel: String get() = if (isBn) "বাৎসরিক ব্যক্তিগত খরচ" else "Annual Personal"
    val yearlyMessCostLabel: String get() = if (isBn) "বাৎসরিক মেস খরচ" else "Annual Mess Cost"
    val yearlyTotalSpendLabel: String get() = if (isBn) "বাৎসরিক মোট খরচ" else "Annual Total Spent"
    val yearlyNetSavingsLabel: String get() = if (isBn) "বাৎসরিক নিট সঞ্চয় / ঘাটতি" else "Annual Net Savings"
    val yearlyCashReconciliationTitle: String get() = if (isBn) "বাৎসরিক নগদ ও বিকাশ সমন্বয়" else "Annual Cash & bKash Reconciliation"
    val yearlyMessReconciliationTitle: String get() = if (isBn) "বাৎসরিক মেস ও মিল হিসাব" else "Annual Mess & Meals Summary"
    val yearlyLoanLedgerTitle: String get() = if (isBn) "বাৎসরিক হাওলাত ও দেনা-পাওনা" else "Annual Loans (Lent & Borrowed)"
    val yearlyTapMonthHint: String get() = if (isBn) "যেকোনো মাসে ট্যাপ করলে ঐ মাসের বিস্তারিত খুলবে" else "Tap any month to open that month's ledger"
    val yearlyPdfReportTitle: String get() = if (isBn) "বাৎসরিক হিসাব বিবরণী (১২ মাস)" else "Annual Financial Statement (12 Months)"
    val yearlyPdfReportSubtitle: String
        get() = if (isBn) "পুরো বছরের ১২ মাসের আয়, খরচ, মেস, নগদ, বিকাশ এবং হাওলাতের হিসাব PDF আকারে সেভ বা শেয়ার করুন।"
        else "Download or share your full 12-month annual statement including rollover balances, mess, and loans."
    val yearlyPdfSavedMessage: String get() = if (isBn) "বাৎসরিক হিসাব PDF সেভ হয়েছে" else "Yearly PDF saved"
    val monthColLabel: String get() = if (isBn) "মাস" else "Month"
    val incomeShortLabel: String get() = if (isBn) "আয়" else "Income"
    val personalShortLabel: String get() = if (isBn) "ব্যক্তিগত" else "Personal"
    val messShortLabel: String get() = if (isBn) "মেস" else "Mess"
    val cashEndShortLabel: String get() = if (isBn) "নগদ জের" else "Cash End"
    val bkashEndShortLabel: String get() = if (isBn) "বিকাশ জের" else "bKash End"
    val messEndShortLabel: String get() = if (isBn) "মেস জের" else "Mess End"

    fun categoryLabel(cat: TransactionCategory): String = when (cat) {
        TransactionCategory.ALLOWANCE -> if (isBn) "বাড়ি থেকে/ভাতা" else "Allowance"
        TransactionCategory.TUITION -> if (isBn) "টিউশন/আয়" else "Tuition/Income"
        TransactionCategory.FOOD_TEA -> if (isBn) "বাহিরে খাওয়া" else "Outside Food"
        TransactionCategory.RENT -> if (isBn) "বাসা ভাড়া" else "Home Rent"
        TransactionCategory.COLLEGE -> if (isBn) "কলেজ খরচ" else "College"
        TransactionCategory.COACHING -> if (isBn) "কোচিং খরচ" else "Coaching"
        TransactionCategory.UTILITY_BILLS -> if (isBn) "ইউটিলিটি বিল" else "Utility Bills"
        TransactionCategory.TRANSPORT -> if (isBn) "গাড়ি ভাড়া" else "Transport"
        TransactionCategory.STUDY -> if (isBn) "পড়াশোনা/বই" else "Study & Books"
        TransactionCategory.MOBILE_NET -> if (isBn) "মোবাইল ও নেট" else "Mobile & Net"
        TransactionCategory.SHOPPING -> if (isBn) "ব্যক্তিগত কেনাকাটা" else "Shopping"
        TransactionCategory.HEALTH -> if (isBn) "মেডিকেল খরচ" else "Medical"
        TransactionCategory.LOAN_GIVEN -> if (isBn) "হাওলাত দিলাম" else "Loan Given"
        TransactionCategory.LOAN_RETURNED -> if (isBn) "হাওলাত ফেরত" else "Loan Returned"
        TransactionCategory.LOAN_TAKEN -> if (isBn) "হাওলাত নিলাম" else "Borrowed"
        TransactionCategory.LOAN_REPAID -> if (isBn) "হাওলাত পরিশোধ" else "Loan Repaid"
        TransactionCategory.BKASH_CASHOUT -> if (isBn) "ক্যাশ আউট (বিকাশ → নগদ)" else "bKash Cash-Out"
        TransactionCategory.BKASH_CASHIN -> if (isBn) "ক্যাশ ইন (নগদ → বিকাশ)" else "Cash → bKash"
        TransactionCategory.BKASH_SEND_MONEY -> if (isBn) "বিকাশ সেন্ড মানি" else "bKash Send Money"
        TransactionCategory.BKASH_RECHARGE -> if (isBn) "বিকাশ মোবাইল রিচার্জ" else "bKash Recharge"
        TransactionCategory.BKASH_PAYMENT -> if (isBn) "বিকাশ পেমেন্ট" else "bKash Payment"
        TransactionCategory.OTHER -> if (isBn) "অন্যান্য" else "Other"
    }

    fun messTypeLabel(type: MessEntryType): String = when (type) {
        MessEntryType.BAZAR -> if (isBn) "মেসে খাবার বাবদ" else "Mess Food"
        MessEntryType.FIXED_BILL -> if (isBn) "মেস বিল" else "Mess Bill"
        MessEntryType.DEPOSIT -> if (isBn) "মেসে খাবার বাবদ দেওয়া হয়েছে" else "Paid for Mess Food"
    }
}
