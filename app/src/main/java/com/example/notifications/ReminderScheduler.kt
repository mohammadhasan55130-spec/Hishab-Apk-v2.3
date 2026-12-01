package com.example.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Build
import com.example.data.localization.AppLanguage
import com.example.data.model.CollegeRoutineRepository
import com.example.data.model.PersonalTransaction
import com.example.data.model.TransactionCategory
import org.json.JSONArray
import org.json.JSONObject

object ReminderScheduler {
    private const val PREFS_NAME = "messkhata_prefs"
    private const val KEY_LANG = "messkhata_lang"
    const val KEY_ROUTINE_ALERTS_ENABLED = "routine_alerts_enabled"
    const val KEY_ROUTINE_LEAD_MINUTES = "routine_alerts_lead_minutes"
    private const val KEY_SCHEDULED_LOANS = "scheduled_loan_alarms_json"
    private const val KEY_NOTIFIED_LOAN_IDS = "notified_loan_ids_json"

    private const val REQUEST_CODE_CLASS_ALARM = 41001
    private const val MAX_RECENT_GRACE_MS = 24L * 60L * 60L * 1000L

    fun isRoutineEnabled(prefs: SharedPreferences): Boolean =
        prefs.getBoolean(KEY_ROUTINE_ALERTS_ENABLED, true)

    fun routineLeadMinutes(prefs: SharedPreferences): Int =
        prefs.getInt(KEY_ROUTINE_LEAD_MINUTES, 5).coerceIn(0, 30)

    fun currentLanguage(prefs: SharedPreferences): AppLanguage =
        if (prefs.getString(KEY_LANG, "EN") == "BN") AppLanguage.BN else AppLanguage.EN

    fun scheduleNextClassAlarm(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return

        val cancelIntent = Intent(context, ReminderReceiver::class.java).apply {
            action = ReminderReceiver.ACTION_CLASS_REMINDER
        }
        val existingPending = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_CLASS_ALARM,
            cancelIntent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (existingPending != null) {
            alarmManager.cancel(existingPending)
            existingPending.cancel()
        }

        if (!isRoutineEnabled(prefs)) return

        val leadMin = routineLeadMinutes(prefs)
        val next = CollegeRoutineRepository.findNextUpcomingClass(
            nowMillis = System.currentTimeMillis(),
            leadMinutes = leadMin
        ) ?: return

        val teacher = CollegeRoutineRepository.teacherForCode(next.block.teacherCode)
        val triggerIntent = Intent(context, ReminderReceiver::class.java).apply {
            action = ReminderReceiver.ACTION_CLASS_REMINDER
            putExtra(ReminderReceiver.EXTRA_SUBJECT_BN, "${next.block.subjectBn} (${next.block.subjectCodeBn ?: ""})")
            putExtra(ReminderReceiver.EXTRA_SUBJECT_EN, "${next.block.subjectEn} (${next.block.subjectCodeEn ?: ""})")
            putExtra(
                ReminderReceiver.EXTRA_TIME_BN,
                "${next.startPeriodSlot.timeRangeBn.substringBefore("–")} – ${next.endPeriodSlot.timeRangeBn.substringAfter("–")}"
            )
            putExtra(
                ReminderReceiver.EXTRA_TIME_EN,
                "${next.startPeriodSlot.timeRangeEn.substringBefore("–")} – ${next.endPeriodSlot.timeRangeEn.substringAfter("–")}"
            )
            putExtra(
                ReminderReceiver.EXTRA_TEACHER_BN,
                if (teacher != null) "${teacher.fullNameBn} (${teacher.shortCode})" else (next.block.teacherCode ?: "")
            )
            putExtra(
                ReminderReceiver.EXTRA_TEACHER_EN,
                if (teacher != null) "${teacher.fullNameEn} (${teacher.shortCode})" else (next.block.teacherCode ?: "")
            )
            putExtra(ReminderReceiver.EXTRA_TEACHER_PHONE, teacher?.mobile ?: "")
        }

        val pending = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_CLASS_ALARM,
            triggerIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        scheduleAlarmCompat(alarmManager, next.triggerMillis, pending)
    }

    fun syncLoanReminders(context: Context, transactions: List<PersonalTransaction>) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val now = System.currentTimeMillis()
        val lang = currentLanguage(prefs)

        val activeLoans = transactions.filter {
            it.transactionCategory.isTrackableLoanOrigin &&
                !it.loanSettled &&
                it.dueDateMillis > 0L
        }
        val activeIds = activeLoans.map { it.id }.toSet()

        // Cancel alarms for settled/deleted loans
        val previouslyStored = loadStoredLoans(prefs)
        previouslyStored.forEach { old ->
            if (old.id !in activeIds) {
                cancelLoanAlarm(context, alarmManager, old.id)
            }
        }

        val notifiedIds = loadNotifiedLoanIds(prefs).toMutableSet()
        // Clear notified tracking for loans that got settled so re-opening works if ever edited
        notifiedIds.retainAll(activeIds)

        val futureToPersist = mutableListOf<StoredLoanAlarm>()
        activeLoans.forEach { loan ->
            val isBorrowed = loan.transactionCategory == TransactionCategory.LOAN_TAKEN
            if (loan.dueDateMillis > now + 1_000L) {
                scheduleSingleLoanAlarm(
                    context = context,
                    alarmManager = alarmManager,
                    loanId = loan.id,
                    borrowerName = loan.note,
                    amount = loan.amount,
                    dueMillis = loan.dueDateMillis,
                    isBorrowed = isBorrowed
                )
                futureToPersist.add(StoredLoanAlarm(loan.id, loan.note, loan.amount, loan.dueDateMillis, isBorrowed))
            } else if (now - loan.dueDateMillis <= MAX_RECENT_GRACE_MS && loan.id !in notifiedIds) {
                NotificationHelper.showLoanOverdueNotification(
                    context = context,
                    loanId = loan.id,
                    borrowerName = loan.note,
                    amount = loan.amount,
                    dueMillis = loan.dueDateMillis,
                    lang = lang,
                    isBorrowed = isBorrowed
                )
                notifiedIds.add(loan.id)
            }
        }

        saveStoredLoans(prefs, futureToPersist)
        saveNotifiedLoanIds(prefs, notifiedIds)
    }

    fun rescheduleStoredLoanAlarmsAfterBoot(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val now = System.currentTimeMillis()
        loadStoredLoans(prefs).forEach { loan ->
            if (loan.dueDateMillis > now + 1_000L) {
                scheduleSingleLoanAlarm(
                    context = context,
                    alarmManager = alarmManager,
                    loanId = loan.id,
                    borrowerName = loan.note,
                    amount = loan.amount,
                    dueMillis = loan.dueDateMillis,
                    isBorrowed = loan.isBorrowed
                )
            }
        }
    }

    private fun scheduleSingleLoanAlarm(
        context: Context,
        alarmManager: AlarmManager,
        loanId: String,
        borrowerName: String,
        amount: Double,
        dueMillis: Long,
        isBorrowed: Boolean
    ) {
        val reqCode = 52000 + (loanId.hashCode() and 0x7FFF)
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ReminderReceiver.ACTION_LOAN_REMINDER
            putExtra(ReminderReceiver.EXTRA_LOAN_ID, loanId)
            putExtra(ReminderReceiver.EXTRA_LOAN_NAME, borrowerName)
            putExtra(ReminderReceiver.EXTRA_LOAN_AMOUNT, amount)
            putExtra(ReminderReceiver.EXTRA_LOAN_DUE_MILLIS, dueMillis)
            putExtra(ReminderReceiver.EXTRA_LOAN_IS_BORROWED, isBorrowed)
        }
        val pending = PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        scheduleAlarmCompat(alarmManager, dueMillis, pending)
    }

    private fun cancelLoanAlarm(context: Context, alarmManager: AlarmManager, loanId: String) {
        val reqCode = 52000 + (loanId.hashCode() and 0x7FFF)
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ReminderReceiver.ACTION_LOAN_REMINDER
        }
        val existing = PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (existing != null) {
            alarmManager.cancel(existing)
            existing.cancel()
        }
    }

    private fun scheduleAlarmCompat(alarmManager: AlarmManager, triggerAtMillis: Long, pending: PendingIntent) {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
                } else {
                    alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
                }
            } else {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
            }
        }
    }

    fun markLoanNotified(context: Context, loanId: String) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val set = loadNotifiedLoanIds(prefs).toMutableSet()
        set.add(loanId)
        saveNotifiedLoanIds(prefs, set)
    }

    private data class StoredLoanAlarm(
        val id: String,
        val note: String,
        val amount: Double,
        val dueDateMillis: Long,
        val isBorrowed: Boolean = false
    )

    private fun loadStoredLoans(prefs: SharedPreferences): List<StoredLoanAlarm> {
        val raw = prefs.getString(KEY_SCHEDULED_LOANS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.getJSONObject(i)
                val id = o.optString("id")
                val due = o.optLong("due", 0L)
                if (id.isBlank() || due <= 0L) null
                else StoredLoanAlarm(
                    id = id,
                    note = o.optString("note"),
                    amount = o.optDouble("amount", 0.0),
                    dueDateMillis = due,
                    isBorrowed = o.optBoolean("borrowed", false)
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun saveStoredLoans(prefs: SharedPreferences, list: List<StoredLoanAlarm>) {
        val arr = JSONArray()
        list.forEach { item ->
            arr.put(JSONObject().apply {
                put("id", item.id)
                put("note", item.note)
                put("amount", item.amount)
                put("due", item.dueDateMillis)
                put("borrowed", item.isBorrowed)
            })
        }
        prefs.edit().putString(KEY_SCHEDULED_LOANS, arr.toString()).apply()
    }

    private fun loadNotifiedLoanIds(prefs: SharedPreferences): Set<String> {
        val raw = prefs.getString(KEY_NOTIFIED_LOAN_IDS, null) ?: return emptySet()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { arr.optString(it) }.filter { it.isNotBlank() }.toSet()
        }.getOrDefault(emptySet())
    }

    private fun saveNotifiedLoanIds(prefs: SharedPreferences, set: Set<String>) {
        val arr = JSONArray()
        set.forEach { arr.put(it) }
        prefs.edit().putString(KEY_NOTIFIED_LOAN_IDS, arr.toString()).apply()
    }
}
