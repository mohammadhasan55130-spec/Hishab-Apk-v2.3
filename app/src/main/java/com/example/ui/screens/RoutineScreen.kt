package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Weekend
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.localization.AppLanguage
import com.example.data.localization.AppStrings
import com.example.data.model.CollegeRoutineRepository
import com.example.data.model.RoutineBlock
import com.example.data.model.TeacherInfo
import com.example.notifications.NotificationHelper
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldPrimary
import java.util.Calendar

private val LabBadgeColor = Color(0xFF2563EB)
private val TheoryAccentColor = Color(0xFF0F6B4E)

@Composable
fun RoutineScreen(
    strings: AppStrings,
    routineAlertsEnabled: Boolean,
    routineLeadMinutes: Int,
    hasNotificationPermission: Boolean,
    onToggleAlerts: (Boolean) -> Unit,
    onSelectLeadMinutes: (Int) -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val isBn = strings.lang == AppLanguage.BN

    val initialDow = remember {
        val today = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
        if (today == Calendar.FRIDAY || today == Calendar.SATURDAY) Calendar.FRIDAY else today
    }
    var selectedDow by remember { mutableIntStateOf(initialDow) }

    val nextClass = remember(routineLeadMinutes) {
        CollegeRoutineRepository.findNextUpcomingClass(leadMinutes = routineLeadMinutes)
    }

    val selectedDayRoutine = remember(selectedDow) {
        CollegeRoutineRepository.weeklySchedule.firstOrNull { it.calendarDayOfWeek == selectedDow }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 720.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Institute Hero Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.large)
                    .background(Brush.linearGradient(listOf(EmeraldPrimary, EmeraldDark)))
                    .padding(18.dp)
                    .testTag("routine_institute_banner")
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.School,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isBn) CollegeRoutineRepository.INSTITUTE_NAME_BN else CollegeRoutineRepository.INSTITUTE_NAME_EN,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = if (isBn) CollegeRoutineRepository.LOCATION_BN else CollegeRoutineRepository.LOCATION_EN,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color.White.copy(alpha = 0.15f)
                    ) {
                        Text(
                            text = if (isBn) CollegeRoutineRepository.SHIFT_HEADER_BN else CollegeRoutineRepository.SHIFT_HEADER_EN,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }

                    if (nextClass != null) {
                        val teacher = CollegeRoutineRepository.teacherForCode(nextClass.block.teacherCode)
                        val subjectName = if (isBn) nextClass.block.subjectBn else nextClass.block.subjectEn
                        val dayName = if (isBn) nextClass.dayRoutine.dayNameBn else nextClass.dayRoutine.dayNameEn
                        val startTime = if (isBn) nextClass.startPeriodSlot.timeRangeBn else nextClass.startPeriodSlot.timeRangeEn
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White.copy(alpha = 0.14f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Schedule,
                                    contentDescription = null,
                                    tint = Color(0xFFA7F3D0),
                                    modifier = Modifier.size(18.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${strings.routineNextClassLabel} • $dayName ($startTime)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFFA7F3D0)
                                    )
                                    Text(
                                        text = "${subjectName.orEmpty()} (${if (isBn) nextClass.block.subjectCodeBn else nextClass.block.subjectCodeEn})" +
                                            if (teacher != null) " • ${teacher.shortCode}" else "",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. Class Start Notification / Alarm Settings Card
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.large)
                    .testTag("routine_alerts_card")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (routineAlertsEnabled) MaterialTheme.colorScheme.primaryContainer
                                        else MaterialTheme.colorScheme.surfaceVariant
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (routineAlertsEnabled) {
                                        Icons.Rounded.NotificationsActive
                                    } else {
                                        Icons.Rounded.NotificationsOff
                                    },
                                    contentDescription = null,
                                    tint = if (routineAlertsEnabled) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.routineAlertsTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = strings.routineAlertsSubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        Switch(
                            checked = routineAlertsEnabled,
                            onCheckedChange = { enabled ->
                                if (enabled && !hasNotificationPermission) {
                                    onRequestNotificationPermission()
                                }
                                onToggleAlerts(enabled)
                            },
                            modifier = Modifier.testTag("routine_alerts_switch")
                        )
                    }

                    if (!hasNotificationPermission) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFFEF3C7),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = strings.notificationPermHint,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color(0xFF78350F),
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(8.dp))
                                Button(
                                    onClick = onRequestNotificationPermission,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFFD97706),
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("routine_grant_notif_btn")
                                ) {
                                    Text(strings.confirmLabel)
                                }
                            }
                        }
                    }

                    if (routineAlertsEnabled) {
                        Text(
                            text = strings.routineLeadTimeLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                0 to strings.routineLeadOnTime,
                                5 to strings.routineLead5Min,
                                10 to strings.routineLead10Min
                            ).forEach { (mins, label) ->
                                FilterChip(
                                    selected = routineLeadMinutes == mins,
                                    onClick = { onSelectLeadMinutes(mins) },
                                    label = { Text(label) },
                                    modifier = Modifier.testTag("routine_lead_$mins")
                                )
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            if (!hasNotificationPermission) {
                                onRequestNotificationPermission()
                                return@OutlinedButton
                            }
                            val sample = nextClass
                            val block = sample?.block ?: CollegeRoutineRepository.weeklySchedule.first().blocks.first()
                            val startSlot = sample?.startPeriodSlot ?: CollegeRoutineRepository.periodSlot(block.startPeriod)
                            val endSlot = sample?.endPeriodSlot ?: CollegeRoutineRepository.periodSlot(block.endPeriod)
                            val teacher = CollegeRoutineRepository.teacherForCode(block.teacherCode)
                            val subject = if (isBn) {
                                "${block.subjectBn} (${block.subjectCodeBn ?: ""})"
                            } else {
                                "${block.subjectEn} (${block.subjectCodeEn ?: ""})"
                            }
                            val timeText = if (isBn) {
                                "${startSlot.timeRangeBn.substringBefore("–")}–${endSlot.timeRangeBn.substringAfter("–")}"
                            } else {
                                "${startSlot.timeRangeEn.substringBefore("–")}–${endSlot.timeRangeEn.substringAfter("–")}"
                            }
                            val teacherText = if (teacher != null) {
                                "${if (isBn) teacher.fullNameBn else teacher.fullNameEn} (${teacher.shortCode})"
                            } else {
                                block.teacherCode.orEmpty()
                            }
                            NotificationHelper.showClassNotification(
                                context = context,
                                notificationId = 99001,
                                subjectTitle = subject,
                                periodTimeText = timeText,
                                teacherInfoText = teacherText,
                                teacherPhone = teacher?.mobile,
                                isBn = isBn
                            )
                            onShowMessage(strings.routineAlertTestSent)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("routine_test_alert_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(strings.routineTestAlertLabel)
                    }
                }
            }
        }

        // 3. Weekly Class Routine Header + Day Selector Chips
        item {
            Text(
                text = strings.routineScreenTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        item {
            val dayTabs = remember(isBn) {
                CollegeRoutineRepository.weeklySchedule.map { day ->
                    day.calendarDayOfWeek to (if (isBn) day.shortTabBn else day.shortTabEn)
                } + listOf(
                    Calendar.FRIDAY to (if (isBn) "শুক্র/শনি" else "Fri/Sat")
                )
            }
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(dayTabs, key = { it.first }) { (dow, label) ->
                    val isSelected = selectedDow == dow ||
                        (dow == Calendar.FRIDAY && selectedDow == Calendar.SATURDAY)
                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedDow = dow },
                        label = { Text(label) },
                        modifier = Modifier.testTag("routine_day_chip_$dow")
                    )
                }
            }
        }

        // 4. Day Schedule Cards
        item {
            AnimatedContent(
                targetState = selectedDow,
                transitionSpec = {
                    fadeIn(tween(150, easing = FastOutSlowInEasing)) togetherWith
                        fadeOut(tween(110, easing = FastOutSlowInEasing))
                },
                label = "routine_day_transition"
            ) { dow ->
                val dayRoutine = CollegeRoutineRepository.weeklySchedule.firstOrNull {
                    it.calendarDayOfWeek == dow
                }
                if (dayRoutine == null) {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.large)
                            .testTag("routine_holiday_card")
                    ) {
                        Row(
                            modifier = Modifier.padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Weekend,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.routineHolidayTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = strings.routineHolidayBody,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        dayRoutine.blocks.forEach { block ->
                            RoutineBlockCard(
                                block = block,
                                isBn = isBn,
                                strings = strings
                            )
                        }
                    }
                }
            }
        }

        // 5. Faculty Directory Header & Cards
        item {
            Text(
                text = "${strings.teachersDirectoryTitle} (${CollegeRoutineRepository.teachers.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(top = 6.dp)
            )
        }

        items(CollegeRoutineRepository.teachers, key = { it.shortCode }) { teacher ->
            TeacherInfoCard(
                teacher = teacher,
                isBn = isBn,
                strings = strings,
                onCopyNumber = { number ->
                    clipboard.setText(AnnotatedString(number))
                    Toast.makeText(context, "${strings.copiedNumberToast}: $number", Toast.LENGTH_SHORT).show()
                },
                onCallTeacher = { number ->
                    runCatching {
                        val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number"))
                        context.startActivity(dialIntent)
                    }
                }
            )
        }
    }
}

@Composable
private fun RoutineBlockCard(
    block: RoutineBlock,
    isBn: Boolean,
    strings: AppStrings
) {
    val startSlot = CollegeRoutineRepository.periodSlot(block.startPeriod)
    val endSlot = CollegeRoutineRepository.periodSlot(block.endPeriod)

    val periodLabel = if (block.startPeriod == block.endPeriod) {
        if (isBn) "${startSlot.labelBn} পিরিয়ড" else "${startSlot.labelEn} Period"
    } else {
        if (isBn) "${startSlot.labelBn}–${endSlot.labelBn} পিরিয়ড" else "${startSlot.labelEn}–${endSlot.labelEn} Period"
    }
    val timeRange = if (block.startPeriod == block.endPeriod) {
        if (isBn) startSlot.timeRangeBn else startSlot.timeRangeEn
    } else {
        if (isBn) {
            "${startSlot.timeRangeBn.substringBefore("–")}–${endSlot.timeRangeBn.substringAfter("–")}"
        } else {
            "${startSlot.timeRangeEn.substringBefore("–")}–${endSlot.timeRangeEn.substringAfter("–")}"
        }
    }

    if (block.isFreePeriod) {
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f), MaterialTheme.shapes.medium)
                .testTag("routine_free_${block.startPeriod}")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "$periodLabel • $timeRange",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "— ${strings.routineFreePeriodLabel}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        return
    }

    val teacher = CollegeRoutineRepository.teacherForCode(block.teacherCode)
    val accent = if (block.isContinuousOrLab) LabBadgeColor else TheoryAccentColor
    val subjectName = if (isBn) block.subjectBn.orEmpty() else block.subjectEn.orEmpty()
    val subjectCode = if (isBn) block.subjectCodeBn.orEmpty() else block.subjectCodeEn.orEmpty()

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = if (block.isContinuousOrLab) 1.3.dp else 1.dp,
                color = if (block.isContinuousOrLab) accent.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outline,
                shape = MaterialTheme.shapes.medium
            )
            .testTag("routine_block_${block.startPeriod}_${block.endPeriod}")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(48.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(accent)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = periodLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = accent
                    )
                    Text(
                        text = "• $timeRange",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (block.isContinuousOrLab) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = accent.copy(alpha = 0.12f)
                        ) {
                            Text(
                                text = "→ ${strings.routineLabContinuousBadge} ←",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = accent,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(
                    text = "$subjectName ($subjectCode)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (teacher != null) {
                    val teacherLabel = if (isBn) {
                        "${teacher.fullNameBn} (${teacher.shortCode})"
                    } else {
                        "${teacher.fullNameEn} (${teacher.shortCode})"
                    }
                    Text(
                        text = teacherLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun TeacherInfoCard(
    teacher: TeacherInfo,
    isBn: Boolean,
    strings: AppStrings,
    onCopyNumber: (String) -> Unit,
    onCallTeacher: (String) -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.medium)
            .testTag("teacher_card_${teacher.shortCode.lowercase()}")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = teacher.serialBn,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (isBn) teacher.fullNameBn else teacher.fullNameEn,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            text = teacher.shortCode,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = if (isBn) teacher.fullNameEn else teacher.fullNameBn,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = teacher.mobile,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            IconButton(
                onClick = { onCopyNumber(teacher.mobile) },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("teacher_copy_${teacher.shortCode.lowercase()}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.ContentCopy,
                    contentDescription = "${strings.copiedNumberToast}: ${teacher.mobile}",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(
                onClick = { onCallTeacher(teacher.mobile) },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("teacher_call_${teacher.shortCode.lowercase()}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Call,
                    contentDescription = "${strings.callTeacherLabel} ${teacher.fullNameEn}",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
