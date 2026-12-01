package com.example

import com.example.data.localization.LedgerFormatter
import org.junit.Assert.assertEquals
import org.junit.Test

class LedgerFormatterTest {

    @Test
    fun formatTaka_formatsPositiveAndNegativeValues() {
        assertEquals("৳500", LedgerFormatter.formatTaka(500.0))
        assertEquals("-৳250", LedgerFormatter.formatTaka(-250.0))
        assertEquals("+৳1,200", LedgerFormatter.formatTaka(1200.0, showSign = true))
    }

    @Test
    fun shiftMonthKey_crossesYearBoundaries() {
        assertEquals("2026-12", LedgerFormatter.shiftMonthKey("2026-11", 1))
        assertEquals("2027-01", LedgerFormatter.shiftMonthKey("2026-12", 1))
        assertEquals("2025-12", LedgerFormatter.shiftMonthKey("2026-01", -1))
    }

    @Test
    fun shiftDateKey_crossesMonthBoundaries() {
        assertEquals("2026-12-01", LedgerFormatter.shiftDateKey("2026-11-30", 1))
        assertEquals("2026-11-30", LedgerFormatter.shiftDateKey("2026-12-01", -1))
    }

    @Test
    fun utcDateKeyConversions_roundTripExactDate() {
        val utcMillis = LedgerFormatter.dateKeyToUtcMidnight("2026-11-05")
        assertEquals("2026-11-05", LedgerFormatter.utcMidnightToDateKey(utcMillis))

        val localMillis = LedgerFormatter.utcMidnightToLocalMillis(utcMillis)
        assertEquals("2026-11-05", LedgerFormatter.dateKeyFromMillis(localMillis))
        assertEquals("2026-11", LedgerFormatter.monthKeyFromMillis(localMillis))
        assertEquals(utcMillis, LedgerFormatter.localMillisToUtcMidnight(localMillis))
    }

    @Test
    fun monthBoundaryKeys_handleDifferentMonthLengths() {
        assertEquals("2026-11-01", LedgerFormatter.monthStartDateKey("2026-11"))
        assertEquals("2026-11-30", LedgerFormatter.monthEndDateKey("2026-11"))
        assertEquals("2026-12-31", LedgerFormatter.monthEndDateKey("2026-12"))
        assertEquals("2024-02-29", LedgerFormatter.monthEndDateKey("2024-02"))
    }
}
