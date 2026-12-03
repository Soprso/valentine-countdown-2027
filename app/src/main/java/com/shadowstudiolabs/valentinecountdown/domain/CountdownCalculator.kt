package com.shadowstudiolabs.valentinecountdown.domain

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.Month
import java.time.ZoneId

sealed interface CountdownState {
    /** A live countdown towards the next Valentine's Day (14 February). */
    data class Counting(
        val targetYear: Int,
        val days: Long,
        val hours: Int,
        val minutes: Int,
        val seconds: Int
    ) : CountdownState

    /** Valentine's Day itself — displayed all day local time. */
    data object Celebrating : CountdownState
}

/**
 * Pure, timezone-aware annual recurring countdown calculator for Valentine's Day.
 *
 * Rules:
 *  - On 14 February (local date) the celebration message is shown all day.
 *  - The target is dynamically calculated each second from the current instant,
 *    so the countdown always rolls forward across year boundaries without
 *    any hardcoded permanent year.
 *  - Values are never negative.
 */
class CountdownCalculator {

    private val VALENTINES_MONTH = Month.FEBRUARY
    private val VALENTINES_DAY = 14

    fun calculate(
        now: Instant = Instant.now(),
        zone: ZoneId = ZoneId.systemDefault()
    ): CountdownState {
        val localDate = now.atZone(zone).toLocalDate()

        if (isValentines(localDate)) {
            return CountdownState.Celebrating
        }

        val targetYear = valentinesYearFor(localDate)
        val target = targetInstant(targetYear, zone)
        val remainingMillis = Duration.between(now, target).toMillis().coerceAtLeast(0L)

        // Ceil to the next whole second so the display reads 00:00:01 for the
        // final second instead of jumping to zero half a second early.
        val totalSeconds = (remainingMillis + 999L) / 1000L
        val days = totalSeconds / 86_400L
        val hours = ((totalSeconds % 86_400L) / 3_600L).toInt()
        val minutes = ((totalSeconds % 3_600L) / 60L).toInt()
        val seconds = (totalSeconds % 60L).toInt()

        return CountdownState.Counting(
            targetYear = targetYear,
            days = days,
            hours = hours,
            minutes = minutes,
            seconds = seconds
        )
    }

    fun targetInstant(year: Int, zone: ZoneId = ZoneId.systemDefault()): Instant =
        LocalDate.of(year, VALENTINES_MONTH, VALENTINES_DAY)
            .atStartOfDay(zone)
            .toInstant()

    private fun isValentines(date: LocalDate): Boolean =
        date.month == VALENTINES_MONTH && date.dayOfMonth == VALENTINES_DAY

    private fun valentinesYearFor(date: LocalDate): Int {
        val thisValentines = LocalDate.of(date.year, VALENTINES_MONTH, VALENTINES_DAY)
        return if (date.isAfter(thisValentines)) date.year + 1 else date.year
    }
}
