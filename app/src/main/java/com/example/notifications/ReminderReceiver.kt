package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.localization.AppLanguage

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val prefs = context.getSharedPreferences("messkhata_prefs", Context.MODE_PRIVATE)
        val lang = ReminderScheduler.currentLanguage(prefs)
        val isBn = lang == AppLanguage.BN

        when (intent?.action) {
            ACTION_CLASS_REMINDER -> {
                val subject = if (isBn) {
                    intent.getStringExtra(EXTRA_SUBJECT_BN)
                } else {
                    intent.getStringExtra(EXTRA_SUBJECT_EN)
                }.orEmpty()
                val timeText = if (isBn) {
                    intent.getStringExtra(EXTRA_TIME_BN)
                } else {
                    intent.getStringExtra(EXTRA_TIME_EN)
                }.orEmpty()
                val teacherText = if (isBn) {
                    intent.getStringExtra(EXTRA_TEACHER_BN)
                } else {
                    intent.getStringExtra(EXTRA_TEACHER_EN)
                }.orEmpty()
                val phone = intent.getStringExtra(EXTRA_TEACHER_PHONE)

                if (subject.isNotBlank()) {
                    NotificationHelper.showClassNotification(
                        context = context,
                        notificationId = 41002,
                        subjectTitle = subject,
                        periodTimeText = timeText,
                        teacherInfoText = teacherText,
                        teacherPhone = phone,
                        isBn = isBn
                    )
                }
                ReminderScheduler.scheduleNextClassAlarm(context)
            }

            ACTION_LOAN_REMINDER -> {
                val loanId = intent.getStringExtra(EXTRA_LOAN_ID).orEmpty()
                val name = intent.getStringExtra(EXTRA_LOAN_NAME).orEmpty()
                val amount = intent.getDoubleExtra(EXTRA_LOAN_AMOUNT, 0.0)
                val dueMillis = intent.getLongExtra(EXTRA_LOAN_DUE_MILLIS, 0L)
                val isBorrowed = intent.getBooleanExtra(EXTRA_LOAN_IS_BORROWED, false)
                if (loanId.isNotBlank() && amount > 0.0) {
                    NotificationHelper.showLoanOverdueNotification(
                        context = context,
                        loanId = loanId,
                        borrowerName = name,
                        amount = amount,
                        dueMillis = dueMillis,
                        lang = lang,
                        isBorrowed = isBorrowed
                    )
                    ReminderScheduler.markLoanNotified(context, loanId)
                }
            }

            Intent.ACTION_BOOT_COMPLETED -> {
                ReminderScheduler.scheduleNextClassAlarm(context)
                ReminderScheduler.rescheduleStoredLoanAlarmsAfterBoot(context)
            }
        }
    }

    companion object {
        const val ACTION_CLASS_REMINDER = "com.example.notifications.ACTION_CLASS_REMINDER"
        const val ACTION_LOAN_REMINDER = "com.example.notifications.ACTION_LOAN_REMINDER"

        const val EXTRA_SUBJECT_BN = "extra_subject_bn"
        const val EXTRA_SUBJECT_EN = "extra_subject_en"
        const val EXTRA_TIME_BN = "extra_time_bn"
        const val EXTRA_TIME_EN = "extra_time_en"
        const val EXTRA_TEACHER_BN = "extra_teacher_bn"
        const val EXTRA_TEACHER_EN = "extra_teacher_en"
        const val EXTRA_TEACHER_PHONE = "extra_teacher_phone"

        const val EXTRA_LOAN_ID = "extra_loan_id"
        const val EXTRA_LOAN_NAME = "extra_loan_name"
        const val EXTRA_LOAN_AMOUNT = "extra_loan_amount"
        const val EXTRA_LOAN_DUE_MILLIS = "extra_loan_due_millis"
        const val EXTRA_LOAN_IS_BORROWED = "extra_loan_is_borrowed"
    }
}
