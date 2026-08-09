package com.habitvault.core.util

import com.habitvault.core.domain.model.Completion
import com.habitvault.core.domain.model.CompletionStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/**
 * Tests for TimesPerWeek (weekly consistency) streak calculation.
 *
 * Week is defined as Monday–Sunday.
 * A week is "successful" if completions >= target (adjusted for paused days).
 * Current streak = consecutive successful weeks counting backwards from the most recent completed/current week.
 */
class TimesPerWeekStreakTest {

    private fun completion(date: String): Completion = Completion(
        habitId = "test-habit",
        date = LocalDate.parse(date),
        status = CompletionStatus.COMPLETED
    )

    private fun completions(vararg dates: String): List<Completion> = dates.map { completion(it) }

    // ─── 1. 1×/week ─────────────────────────────────────────────────────────────

    @Test
    fun `1x per week - single completion makes week successful`() {
        val today = LocalDate.parse("2024-05-12") // Sunday
        val result = StreakCalculator.calculateWeeklyConsistency(
            completions("2024-05-08"), // Wednesday of that week
            timesPerWeek = 1, today = today
        )
        assertEquals("current weeks should be 1", 1, result.currentWeeks)
        assertEquals("this week count", 1, result.thisWeekCount)
        assertEquals("this week target", 1, result.thisWeekTarget)
        assertTrue(result.isActive)
    }

    // ─── 2. 2×/week ─────────────────────────────────────────────────────────────

    @Test
    fun `2x per week - 2 completions in week = successful`() {
        val today = LocalDate.parse("2024-05-12") // Sunday
        val result = StreakCalculator.calculateWeeklyConsistency(
            completions("2024-05-07", "2024-05-10"),
            timesPerWeek = 2, today = today
        )
        assertEquals(1, result.currentWeeks)
        assertEquals(2, result.thisWeekCount)
    }

    @Test
    fun `2x per week - only 1 completion = failed week`() {
        val today = LocalDate.parse("2024-05-12") // Sunday
        val result = StreakCalculator.calculateWeeklyConsistency(
            completions("2024-05-07"),
            timesPerWeek = 2, today = today
        )
        assertEquals("Current week in progress, streak=0 unless target met", 0, result.currentWeeks)
        assertFalse(result.isActive)
    }

    // ─── 3. 4×/week ─────────────────────────────────────────────────────────────

    @Test
    fun `4x per week - exact target met = successful week`() {
        val today = LocalDate.parse("2024-05-12") // Sunday
        val result = StreakCalculator.calculateWeeklyConsistency(
            completions("2024-05-06", "2024-05-08", "2024-05-10", "2024-05-11"),
            timesPerWeek = 4, today = today
        )
        assertEquals(1, result.currentWeeks)
        assertEquals(4, result.thisWeekCount)
        assertEquals(4, result.thisWeekTarget)
        assertTrue(result.isActive)
    }

    // ─── 4. 7×/week ─────────────────────────────────────────────────────────────

    @Test
    fun `7x per week - all 7 days completed = successful`() {
        val today = LocalDate.parse("2024-05-12") // Sunday
        val result = StreakCalculator.calculateWeeklyConsistency(
            completions(
                "2024-05-06", "2024-05-07", "2024-05-08",
                "2024-05-09", "2024-05-10", "2024-05-11", "2024-05-12"
            ),
            timesPerWeek = 7, today = today
        )
        assertEquals(1, result.currentWeeks)
        assertEquals(7, result.thisWeekCount)
    }

    @Test
    fun `7x per week - 6 completions = failed (one missing)`() {
        val today = LocalDate.parse("2024-05-12") // Sunday
        val result = StreakCalculator.calculateWeeklyConsistency(
            completions(
                "2024-05-06", "2024-05-07", "2024-05-08",
                "2024-05-09", "2024-05-10", "2024-05-11"
                // Missing 2024-05-12
            ),
            timesPerWeek = 7, today = today
        )
        // Current week: 6/7 — not yet failed (week not finished, today not yet counted)
        // But since today (Sunday) is not completed, target 7 cannot be met → not active
        assertEquals(0, result.currentWeeks)
    }

    // ─── 5. More completions than target = still successful ──────────────────────

    @Test
    fun `more completions than target still counts as successful`() {
        val today = LocalDate.parse("2024-05-12") // Sunday
        // 4x target but did 6 this week
        val result = StreakCalculator.calculateWeeklyConsistency(
            completions(
                "2024-05-06", "2024-05-07", "2024-05-08",
                "2024-05-09", "2024-05-10", "2024-05-11"
            ),
            timesPerWeek = 4, today = today
        )
        assertEquals(1, result.currentWeeks)
        assertEquals(6, result.thisWeekCount)
        assertEquals(4, result.thisWeekTarget)
    }

    // ─── 6. Incomplete partial week mid-week ─────────────────────────────────────

    @Test
    fun `incomplete week mid-week does not break previous streak`() {
        // today is Thursday — only 2/4 done this week, but last week was successful
        val today = LocalDate.parse("2024-05-16") // Thursday
        val result = StreakCalculator.calculateWeeklyConsistency(
            completions(
                // Previous week (May 6-12): 4/4 success
                "2024-05-06", "2024-05-08", "2024-05-10", "2024-05-11",
                // Current week (May 13-16, partial): only 2 done so far
                "2024-05-13", "2024-05-15"
            ),
            timesPerWeek = 4, today = today
        )
        // Previous full week: success (streak=1), current week incomplete (0/4 remaining available days=4)
        // The streak from previous week should be preserved as longestWeeks=1
        assertEquals(1, result.longestWeeks)
        // Current partial week not yet successful → current streak = 0 (pending)
        // thisWeekCount = 2, thisWeekTarget = 4
        assertEquals(2, result.thisWeekCount)
        assertEquals(4, result.thisWeekTarget)
    }

    // ─── 7. Consecutive successful weeks ─────────────────────────────────────────

    @Test
    fun `consecutive successful weeks accumulate streak`() {
        val today = LocalDate.parse("2024-05-19") // Sunday
        val result = StreakCalculator.calculateWeeklyConsistency(
            completions(
                // Week 1 (May 6-12): 4/4
                "2024-05-06", "2024-05-08", "2024-05-10", "2024-05-11",
                // Week 2 (May 13-19): 5/4
                "2024-05-13", "2024-05-15", "2024-05-16", "2024-05-18", "2024-05-19"
            ),
            timesPerWeek = 4, today = today
        )
        assertEquals(2, result.currentWeeks)
        assertEquals(2, result.longestWeeks)
        assertTrue(result.isActive)
    }

    @Test
    fun `three consecutive successful weeks`() {
        val today = LocalDate.parse("2024-05-26") // Sunday
        val result = StreakCalculator.calculateWeeklyConsistency(
            completions(
                // Week 1 (May 6-12): 4/4
                "2024-05-06", "2024-05-08", "2024-05-10", "2024-05-11",
                // Week 2 (May 13-19): 4/4
                "2024-05-13", "2024-05-15", "2024-05-16", "2024-05-18",
                // Week 3 (May 20-26): 4/4
                "2024-05-20", "2024-05-22", "2024-05-24", "2024-05-25"
            ),
            timesPerWeek = 4, today = today
        )
        assertEquals(3, result.currentWeeks)
        assertEquals(3, result.longestWeeks)
    }

    // ─── 8. Broken weekly streak ──────────────────────────────────────────────────

    @Test
    fun `broken streak resets current but preserves longest`() {
        val today = LocalDate.parse("2024-05-26") // Sunday (week 3)
        val result = StreakCalculator.calculateWeeklyConsistency(
            completions(
                // Week 1 (May 6-12): 4/4 → success
                "2024-05-06", "2024-05-08", "2024-05-10", "2024-05-11",
                // Week 2 (May 13-19): 2/4 → fail
                "2024-05-13", "2024-05-15",
                // Week 3 (May 20-26): 4/4 → success
                "2024-05-20", "2024-05-22", "2024-05-24", "2024-05-25"
            ),
            timesPerWeek = 4, today = today
        )
        assertEquals("current should reset to 1 after break", 1, result.currentWeeks)
        assertEquals("longest should be 1 (week 1 or week 3)", 1, result.longestWeeks)
    }

    // ─── 9. Week boundary (Sunday → Monday) ──────────────────────────────────────

    @Test
    fun `completions straddling week boundary counted correctly`() {
        // Sunday (end of old week) + Monday (start of new week) — both in different weeks
        val today = LocalDate.parse("2024-05-13") // Monday
        val result = StreakCalculator.calculateWeeklyConsistency(
            completions(
                // Old week (May 6-12): Sun May 12 = 1 completion (1x target)
                "2024-05-12",
                // New week (May 13): Mon May 13 = 1 completion (1x target)
                "2024-05-13"
            ),
            timesPerWeek = 1, today = today
        )
        assertEquals("both weeks should be successful", 2, result.currentWeeks)
        assertEquals(1, result.thisWeekCount) // current week: Monday only
    }

    // ─── 10. Month boundary ──────────────────────────────────────────────────────

    @Test
    fun `streak spans month boundary correctly`() {
        // April 29 - May 5 is one week, May 6-12 is next week
        val today = LocalDate.parse("2024-05-12") // Sunday
        val result = StreakCalculator.calculateWeeklyConsistency(
            completions(
                // Week Apr 29 - May 5: 2/2
                "2024-04-29", "2024-05-01",
                // Week May 6-12: 2/2
                "2024-05-06", "2024-05-08"
            ),
            timesPerWeek = 2, today = today
        )
        assertEquals(2, result.currentWeeks)
    }

    // ─── 11. Pause/resume interaction ────────────────────────────────────────────

    @Test
    fun `paused days reduce effective target for that week`() {
        // 4x/week target, but 3 days paused → effective target = max(1, 4-3) = 1
        val today = LocalDate.parse("2024-05-12") // Sunday
        val pausedDates = setOf(
            LocalDate.parse("2024-05-06"),  // Mon paused
            LocalDate.parse("2024-05-07"),  // Tue paused
            LocalDate.parse("2024-05-08"),  // Wed paused
        )
        val result = StreakCalculator.calculateWeeklyConsistency(
            completions("2024-05-09"), // Thu completed (1/1 effective target)
            timesPerWeek = 4,
            today = today,
            pausedDates = pausedDates
        )
        assertEquals("1 completion meets reduced target of 1", 1, result.currentWeeks)
        assertTrue(result.isActive)
    }

    @Test
    fun `no completions and no paused days = zero streak`() {
        val today = LocalDate.parse("2024-05-12")
        val result = StreakCalculator.calculateWeeklyConsistency(
            emptyList(),
            timesPerWeek = 4, today = today
        )
        assertEquals(0, result.currentWeeks)
        assertEquals(0, result.longestWeeks)
        assertFalse(result.isActive)
    }
}
