package com.example.data.model

import java.util.Calendar

data class TeacherInfo(
    val serialBn: String,
    val fullNameBn: String,
    val fullNameEn: String,
    val shortCode: String,
    val mobile: String
)

data class PeriodSlot(
    val periodNumber: Int,
    val labelBn: String,
    val labelEn: String,
    val timeRangeBn: String,
    val timeRangeEn: String,
    val startHour: Int,
    val startMinute: Int,
    val endHour: Int,
    val endMinute: Int
)

data class RoutineBlock(
    val startPeriod: Int,
    val endPeriod: Int,
    val subjectBn: String?,
    val subjectEn: String?,
    val subjectCodeBn: String? = null,
    val subjectCodeEn: String? = null,
    val teacherCode: String? = null,
    val isContinuousOrLab: Boolean = false
) {
    val isFreePeriod: Boolean get() = subjectBn == null
}

data class DayRoutine(
    val calendarDayOfWeek: Int,
    val shortTabBn: String,
    val shortTabEn: String,
    val dayNameBn: String,
    val dayNameEn: String,
    val blocks: List<RoutineBlock>
)

data class UpcomingClassInfo(
    val dayRoutine: DayRoutine,
    val block: RoutineBlock,
    val startPeriodSlot: PeriodSlot,
    val endPeriodSlot: PeriodSlot,
    val classStartMillis: Long,
    val triggerMillis: Long
)

object CollegeRoutineRepository {
    const val INSTITUTE_NAME_BN = "কিশোরগঞ্জ সরকারি পলিটেকনিক ইনস্টিটিউট"
    const val INSTITUTE_NAME_EN = "Kishoreganj Polytechnic Institute"
    const val LOCATION_BN = "করিমগঞ্জ, কিশোরগঞ্জ"
    const val LOCATION_EN = "Karimganj, Kishoreganj"
    const val SHIFT_HEADER_BN = "ক্লাস রুটিন - ২০২৬ | শিফট - ২য়"
    const val SHIFT_HEADER_EN = "Class Routine - 2026 | 2nd Shift"

    val teachers: List<TeacherInfo> = listOf(
        TeacherInfo(
            serialBn = "০১",
            fullNameBn = "মো. নাদিম মিয়া",
            fullNameEn = "Md. Nadim Mia",
            shortCode = "Nadim",
            mobile = "01517849935"
        ),
        TeacherInfo(
            serialBn = "০২",
            fullNameBn = "নাইমা সুলতানা",
            fullNameEn = "Naima Sultana",
            shortCode = "NS",
            mobile = "01635636062"
        ),
        TeacherInfo(
            serialBn = "০৩",
            fullNameBn = "আবু বক্কার সিদ্দিক",
            fullNameEn = "Abu Bakkar Sidque",
            shortCode = "ABS",
            mobile = "01575098722"
        ),
        TeacherInfo(
            serialBn = "০৪",
            fullNameBn = "হাবিবুর রহমান",
            fullNameEn = "Habibur Rahman",
            shortCode = "HR",
            mobile = "01917176807"
        ),
        TeacherInfo(
            serialBn = "০৫",
            fullNameBn = "মোহাম্মদ তফিউল শামস রাব্বি",
            fullNameEn = "Mohammad Trafiul Shams Rabbi",
            shortCode = "MTSR",
            mobile = "01752743070"
        ),
        TeacherInfo(
            serialBn = "০৬",
            fullNameBn = "মো. রাকিবুল হাসান সোহেল",
            fullNameEn = "Md. Rakibul Hasan Shohel",
            shortCode = "RHS",
            mobile = "01611551326"
        )
    )

    val periods: List<PeriodSlot> = listOf(
        PeriodSlot(1, "১ম", "1st", "১.২০–২.০০ PM", "1:20–2:00 PM", 13, 20, 14, 0),
        PeriodSlot(2, "২য়", "2nd", "২.০০–২.৪০ PM", "2:00–2:40 PM", 14, 0, 14, 40),
        PeriodSlot(3, "৩য়", "3rd", "২.৪০–৩.২০ PM", "2:40–3:20 PM", 14, 40, 15, 20),
        PeriodSlot(4, "৪র্থ", "4th", "৩.২০–৪.০০ PM", "3:20–4:00 PM", 15, 20, 16, 0),
        PeriodSlot(5, "৫ম", "5th", "৪.০০–৪.৪০ PM", "4:00–4:40 PM", 16, 0, 16, 40),
        PeriodSlot(6, "৬ষ্ঠ", "6th", "৪.৪০–৫.২০ PM", "4:40–5:20 PM", 16, 40, 17, 20),
        PeriodSlot(7, "৭ম", "7th", "৫.২০–৬.০০ PM", "5:20–6:00 PM", 17, 20, 18, 0)
    )

    val weeklySchedule: List<DayRoutine> = listOf(
        DayRoutine(
            calendarDayOfWeek = Calendar.SUNDAY,
            shortTabBn = "রবি",
            shortTabEn = "Sun",
            dayNameBn = "রবিবার",
            dayNameEn = "Sunday",
            blocks = listOf(
                RoutineBlock(1, 3, "ইঞ্জিনিয়ারিং ড্রয়িং", "Engineering Drawing", "২১০১১", "21011", "Nadim", true),
                RoutineBlock(4, 4, "পদার্থ", "Physics", "২৫৯১২", "25912", "NS", false),
                RoutineBlock(5, 5, null, null),
                RoutineBlock(6, 6, "গণিত", "Mathematics", "২৫৯১১", "25911", "ABS", false),
                RoutineBlock(7, 7, "বাংলা", "Bangla", "২৫৭১১", "25711", "HR", false)
            )
        ),
        DayRoutine(
            calendarDayOfWeek = Calendar.MONDAY,
            shortTabBn = "সোম",
            shortTabEn = "Mon",
            dayNameBn = "সোমবার",
            dayNameEn = "Monday",
            blocks = listOf(
                RoutineBlock(1, 3, "বেসিক ইলেকট্রিসিটি", "Basic Electricity", "২৬৭১১", "26711", "MTSR", true),
                RoutineBlock(4, 4, "বাংলা", "Bangla", "২৫৭১১", "25711", "HR", false),
                RoutineBlock(5, 7, "কম্পিউটার অফিস অ্যাপ্লিকেশন", "Computer Office Application", "২৮৫১১", "28511", "RHS", true)
            )
        ),
        DayRoutine(
            calendarDayOfWeek = Calendar.TUESDAY,
            shortTabBn = "মঙ্গল",
            shortTabEn = "Tue",
            dayNameBn = "মঙ্গলবার",
            dayNameEn = "Tuesday",
            blocks = listOf(
                RoutineBlock(1, 2, "বেসিক ইলেকট্রিসিটি", "Basic Electricity", "২৬৭১১", "26711", "MTSR", true),
                RoutineBlock(3, 3, "পদার্থ", "Physics", "২৫৯১২", "25912", "NS", false),
                RoutineBlock(4, 4, null, null),
                RoutineBlock(5, 5, "গণিত", "Mathematics", "২৫৯১১", "25911", "ABS", false),
                RoutineBlock(6, 6, "ইংরেজি", "English", "২৫৭১২", "25712", "HR", false),
                RoutineBlock(7, 7, null, null)
            )
        ),
        DayRoutine(
            calendarDayOfWeek = Calendar.WEDNESDAY,
            shortTabBn = "বুধ",
            shortTabEn = "Wed",
            dayNameBn = "বুধবার",
            dayNameEn = "Wednesday",
            blocks = listOf(
                RoutineBlock(1, 3, "কম্পিউটার অফিস অ্যাপ্লিকেশন", "Computer Office Application", "২৮৫১১", "28511", "RHS", true),
                RoutineBlock(4, 4, "পদার্থ", "Physics", "২৫৯১২", "25912", "NS", false),
                RoutineBlock(5, 7, "ইঞ্জিনিয়ারিং ড্রয়িং", "Engineering Drawing", "২১০১১", "21011", "Nadim", true)
            )
        ),
        DayRoutine(
            calendarDayOfWeek = Calendar.THURSDAY,
            shortTabBn = "বৃহঃ",
            shortTabEn = "Thu",
            dayNameBn = "বৃহস্পতিবার",
            dayNameEn = "Thursday",
            blocks = listOf(
                RoutineBlock(1, 3, "পদার্থ", "Physics", "২৫৯১২", "25912", "NS", true),
                RoutineBlock(4, 4, "বেসিক ইলেকট্রিসিটি", "Basic Electricity", "২৬৭১১", "26711", "MTSR", false),
                RoutineBlock(5, 5, "ইংরেজি", "English", "২৫৭১২", "25712", "HR", false),
                RoutineBlock(6, 6, "গণিত", "Mathematics", "২৫৯১১", "25911", "ABS", false),
                RoutineBlock(7, 7, null, null)
            )
        )
    )

    fun teacherForCode(code: String?): TeacherInfo? =
        teachers.firstOrNull { it.shortCode.equals(code, ignoreCase = true) }

    fun periodSlot(periodNumber: Int): PeriodSlot =
        periods.first { it.periodNumber == periodNumber }

    fun defaultDayOfWeekForUi(nowMillis: Long = System.currentTimeMillis()): Int {
        val day = Calendar.getInstance().apply { timeInMillis = nowMillis }.get(Calendar.DAY_OF_WEEK)
        return if (day == Calendar.FRIDAY || day == Calendar.SATURDAY) day else day
    }

    fun findNextUpcomingClass(
        nowMillis: Long = System.currentTimeMillis(),
        leadMinutes: Int = 5
    ): UpcomingClassInfo? {
        val leadMs = leadMinutes.coerceAtLeast(0) * 60_000L
        var best: UpcomingClassInfo? = null
        for (dayOffset in 0..7) {
            val dayCal = Calendar.getInstance().apply {
                timeInMillis = nowMillis
                add(Calendar.DAY_OF_YEAR, dayOffset)
            }
            val dow = dayCal.get(Calendar.DAY_OF_WEEK)
            val routine = weeklySchedule.firstOrNull { it.calendarDayOfWeek == dow } ?: continue
            for (block in routine.blocks) {
                if (block.isFreePeriod) continue
                val startSlot = periodSlot(block.startPeriod)
                val endSlot = periodSlot(block.endPeriod)
                val classStartCal = (dayCal.clone() as Calendar).apply {
                    set(Calendar.HOUR_OF_DAY, startSlot.startHour)
                    set(Calendar.MINUTE, startSlot.startMinute)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                val startMillis = classStartCal.timeInMillis
                val triggerMillis = startMillis - leadMs
                if (triggerMillis > nowMillis + 1_000L) {
                    val candidate = UpcomingClassInfo(
                        dayRoutine = routine,
                        block = block,
                        startPeriodSlot = startSlot,
                        endPeriodSlot = endSlot,
                        classStartMillis = startMillis,
                        triggerMillis = triggerMillis
                    )
                    if (best == null || candidate.triggerMillis < best.triggerMillis) {
                        best = candidate
                    }
                }
            }
        }
        return best
    }
}
