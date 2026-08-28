package com.example.appblocker.data

import kotlinx.serialization.Serializable
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.util.Locale

@Serializable
data class BlockRule(
    val id: String,
    val packageName: String,
    val appLabel: String,
    val startMinuteOfDay: Int,
    val endMinuteOfDay: Int,
    val enabled: Boolean = true,
    val unblockedUntilMillis: Long = 0L
)

fun Int.toLocalTime(): LocalTime = LocalTime.of(this / 60, this % 60)

fun Int.formatAsTime(): String = String.format(Locale.getDefault(), "%02d:%02d", this / 60, this % 60)

fun LocalTime.toMinuteOfDay(): Int = hour * 60 + minute

fun BlockRule.isWithinSchedule(minuteOfDay: Int): Boolean = when {
    startMinuteOfDay == endMinuteOfDay -> true
    startMinuteOfDay < endMinuteOfDay -> minuteOfDay >= startMinuteOfDay && minuteOfDay < endMinuteOfDay
    else -> minuteOfDay >= startMinuteOfDay || minuteOfDay < endMinuteOfDay
}

fun BlockRule.crossesMidnight(): Boolean = startMinuteOfDay > endMinuteOfDay

fun BlockRule.isSnoozed(now: LocalDateTime = LocalDateTime.now()): Boolean =
    now.toEpochMillis() < unblockedUntilMillis

fun BlockRule.isBlocking(now: LocalDateTime = LocalDateTime.now()): Boolean =
    enabled && isWithinSchedule(now.toLocalTime().toMinuteOfDay()) && !isSnoozed(now)

fun BlockRule.endsAt(now: LocalDateTime = LocalDateTime.now()): LocalDateTime {
    val endToday = LocalDateTime.of(now.toLocalDate(), endMinuteOfDay.toLocalTime())
    return if (endToday.isAfter(now)) endToday else endToday.plusDays(1)
}

fun BlockRule.startsAt(now: LocalDateTime = LocalDateTime.now()): LocalDateTime {
    val startToday = LocalDateTime.of(now.toLocalDate(), startMinuteOfDay.toLocalTime())
    return if (startToday.isAfter(now)) startToday else startToday.plusDays(1)
}

fun BlockRule.durationLabel(): String {
    val total = if (endMinuteOfDay == startMinuteOfDay) {
        24 * 60
    } else {
        Math.floorMod(endMinuteOfDay - startMinuteOfDay, 24 * 60)
    }
    val hours = total / 60
    val minutes = total % 60
    return when {
        hours > 0 && minutes > 0 -> "${hours}h${String.format(Locale.getDefault(), "%02d", minutes)}"
        hours > 0 -> "${hours}h"
        else -> "${minutes}min"
    }
}

fun LocalDateTime.toEpochMillis(): Long =
    atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

fun Long.toLocalDateTime(): LocalDateTime =
    LocalDateTime.ofInstant(java.time.Instant.ofEpochMilli(this), ZoneId.systemDefault())

fun LocalDateTime.formatTime(): String = String.format(Locale.getDefault(), "%02d:%02d", hour, minute)

fun LocalDateTime.formatTimeWithDay(reference: LocalDate = LocalDate.now()): String =
    if (toLocalDate() == reference) formatTime() else "${formatTime()} (demain)"
