package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.localization.AppLanguage
import com.example.data.localization.AppStrings
import com.example.data.localization.LedgerFormatter

object NotificationHelper {
    private const val PREFS_NAME = "messkhata_prefs"
    private const val KEY_SOUND_URI = "notif_sound_uri"
    private const val KEY_SOUND_REV = "notif_sound_rev"
    private const val SILENT_SENTINEL = "SILENT"

    private const val LEGACY_CHANNEL_ROUTINE = "class_routine_alerts_v1"
    private const val LEGACY_CHANNEL_LOAN = "loan_due_alerts_v1"

    const val EXTRA_OPEN_TAB = "extra_open_tab"
    const val TAB_ROUTINE = "routine"
    const val TAB_PERSONAL = "personal"

    private const val EMERALD_ARGB = 0xFF0F6B4E.toInt()
    private const val AMBER_ARGB = 0xFFD97706.toInt()

    private fun soundRevision(context: Context): Int =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getInt(KEY_SOUND_REV, 1)
            .coerceAtLeast(1)

    fun currentRoutineChannelId(context: Context): String =
        "class_routine_alerts_s${soundRevision(context)}"

    fun currentLoanChannelId(context: Context): String =
        "loan_due_alerts_s${soundRevision(context)}"

    fun getSavedNotificationSoundUri(context: Context): Uri? {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_SOUND_URI, "")
            .orEmpty()
        return when {
            raw == SILENT_SENTINEL -> null
            raw.isBlank() -> RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            else -> runCatching { Uri.parse(raw) }.getOrNull()
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        }
    }

    fun getNotificationSoundTitle(context: Context, strings: AppStrings): String {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_SOUND_URI, "")
            .orEmpty()
        if (raw == SILENT_SENTINEL) return strings.notifSoundSilentLabel
        if (raw.isBlank()) return strings.notifSoundDefaultLabel
        val uri = runCatching { Uri.parse(raw) }.getOrNull() ?: return strings.notifSoundDefaultLabel
        return runCatching {
            RingtoneManager.getRingtone(context, uri)?.getTitle(context)
        }.getOrNull()?.takeIf { it.isNotBlank() } ?: strings.notifSoundCustomLabel
    }

    fun setNotificationSoundUri(context: Context, uri: Uri?) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val oldRev = prefs.getInt(KEY_SOUND_REV, 1).coerceAtLeast(1)
        val newRev = oldRev + 1
        val stored = uri?.toString() ?: SILENT_SENTINEL

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            nm?.deleteNotificationChannel(LEGACY_CHANNEL_ROUTINE)
            nm?.deleteNotificationChannel(LEGACY_CHANNEL_LOAN)
            nm?.deleteNotificationChannel("class_routine_alerts_s$oldRev")
            nm?.deleteNotificationChannel("loan_due_alerts_s$oldRev")
        }

        prefs.edit()
            .putString(KEY_SOUND_URI, stored)
            .putInt(KEY_SOUND_REV, newRev)
            .apply()

        ensureChannels(context)
    }

    fun resetToDefaultNotificationSound(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val oldRev = prefs.getInt(KEY_SOUND_REV, 1).coerceAtLeast(1)
        val newRev = oldRev + 1
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            nm?.deleteNotificationChannel("class_routine_alerts_s$oldRev")
            nm?.deleteNotificationChannel("loan_due_alerts_s$oldRev")
        }
        prefs.edit()
            .remove(KEY_SOUND_URI)
            .putInt(KEY_SOUND_REV, newRev)
            .apply()
        ensureChannels(context)
    }

    fun playTestNotificationSound(context: Context) {
        val uri = getSavedNotificationSoundUri(context) ?: return
        runCatching {
            RingtoneManager.getRingtone(context, uri)?.play()
        }
    }

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val soundUri = getSavedNotificationSoundUri(context)
        val audioAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val routineChannel = NotificationChannel(
            currentRoutineChannelId(context),
            "ক্লাস রুটিন অ্যালার্ম / Class Alerts",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "কিশোরগঞ্জ সরকারি পলিটেকনিক ইনস্টিটিউট ক্লাস শুরুর রিমাইন্ডার"
            enableVibration(true)
            setSound(soundUri, if (soundUri != null) audioAttrs else null)
        }

        val loanChannel = NotificationChannel(
            currentLoanChannelId(context),
            "হাওলাত ফেরত নোটিশ / Loan Reminders",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "নির্ধারিত সময়ে হাওলাতের টাকা ফেরত না পেলে নোটিফিকেশন"
            enableVibration(true)
            setSound(soundUri, if (soundUri != null) audioAttrs else null)
        }

        nm.createNotificationChannel(routineChannel)
        nm.createNotificationChannel(loanChannel)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun showClassNotification(
        context: Context,
        notificationId: Int,
        subjectTitle: String,
        periodTimeText: String,
        teacherInfoText: String,
        teacherPhone: String?,
        isBn: Boolean
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)

        val title = if (isBn) "ক্লাস শুরু: $subjectTitle" else "Class Starting: $subjectTitle"
        val shortBody = "$periodTimeText • $teacherInfoText"
        val bigText = buildString {
            append(if (isBn) "সময়: " else "Time: ").append(periodTimeText)
            append("\n")
            append(if (isBn) "শিক্ষক: " else "Faculty: ").append(teacherInfoText)
            if (!teacherPhone.isNullOrBlank()) {
                append("\n")
                append(if (isBn) "মোবাইল: " else "Phone: ").append(teacherPhone)
            }
        }

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_TAB, TAB_ROUTINE)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, currentRoutineChannelId(context))
            .setSmallIcon(R.drawable.ic_stat_hisab)
            .setColor(EMERALD_ARGB)
            .setContentTitle(title)
            .setContentText(shortBody)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .setBigContentTitle(title)
                    .bigText(bigText)
                    .setSummaryText("ক্লাস রুটিন - ২০২৬ (শিফট ২য়)")
            )
            .setSound(getSavedNotificationSoundUri(context))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        }
    }

    fun showLoanOverdueNotification(
        context: Context,
        loanId: String,
        borrowerName: String,
        amount: Double,
        dueMillis: Long,
        lang: AppLanguage,
        isBorrowed: Boolean = false
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)

        val isBn = lang == AppLanguage.BN
        val cleanName = borrowerName.ifBlank {
            if (isBn) "একজন ব্যক্তি" else if (isBorrowed) "Lender" else "Borrower"
        }
        val amountStr = LedgerFormatter.formatTaka(amount)
        val dueStr = LedgerFormatter.formatShortDateTime(dueMillis)

        val title = when {
            isBorrowed && isBn -> "হাওলাত পরিশোধের সময় হয়েছে ($amountStr)"
            isBorrowed -> "Borrowed Loan Due ($amountStr)"
            isBn -> "হাওলাত ফেরতের সময় হয়েছে ($amountStr)"
            else -> "Loan Return Due ($amountStr)"
        }
        val shortText = when {
            isBorrowed && isBn -> "$cleanName কে $amountStr ফেরত দেওয়ার সময় হয়েছে"
            isBorrowed -> "$amountStr due to $cleanName"
            isBn -> "$cleanName এর কাছ থেকে $amountStr ফেরত নেওয়ার সময় হয়েছে"
            else -> "$amountStr due from $cleanName"
        }
        val bigText = when {
            isBorrowed && isBn -> "$cleanName এর কাছ থেকে নেওয়া $amountStr হাওলাতের নির্ধারিত সময় ($dueStr) পূর্ণ হয়েছে। পরিশোধ করলে অ্যাপে 'পরিশোধ করলাম' বাটনে চাপ দিন।"
            isBorrowed -> "$amountStr borrowed from $cleanName reached its due time ($dueStr). Tap 'Repay Now' in the app once repaid."
            isBn -> "$cleanName কে দেওয়া $amountStr হাওলাতের নির্ধারিত সময় ($dueStr) পূর্ণ হয়েছে। টাকা পেলে অ্যাপে 'ফেরত পেলাম' বাটনে চাপ দিন।"
            else -> "$amountStr lent to $cleanName reached its due time ($dueStr). Tap 'Got Back' in the app once returned."
        }

        val notificationId = ("loan_$loanId").hashCode()
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_TAB, TAB_PERSONAL)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, currentLoanChannelId(context))
            .setSmallIcon(R.drawable.ic_stat_hisab)
            .setColor(AMBER_ARGB)
            .setContentTitle(title)
            .setContentText(shortText)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .setBigContentTitle(title)
                    .bigText(bigText)
                    .setSummaryText("ব্যক্তিগত হিসাব • হাওলাত")
            )
            .setSound(getSavedNotificationSoundUri(context))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        }
    }
}
