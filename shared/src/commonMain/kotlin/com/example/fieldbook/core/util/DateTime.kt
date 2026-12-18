package com.example.fieldbook.core.util

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/** Start and end of a local day, as [start, end). */
data class DayRange(val start: Instant, val end: Instant)

fun dayRangeOf(now: Instant, timeZone: TimeZone = TimeZone.currentSystemDefault()): DayRange {
    val today = now.toLocalDateTime(timeZone).date
    return DayRange(
        start = today.atStartOfDayIn(timeZone),
        end = today.plus(1, DateTimeUnit.DAY).atStartOfDayIn(timeZone),
    )
}

/** Local time as HH:mm. */
fun Instant.formatTime(timeZone: TimeZone = TimeZone.currentSystemDefault()): String {
    val time = toLocalDateTime(timeZone)
    return "${time.hour.toString().padStart(2, '0')}:${time.minute.toString().padStart(2, '0')}"
}
