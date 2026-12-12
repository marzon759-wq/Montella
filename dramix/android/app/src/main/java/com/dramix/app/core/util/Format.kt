package com.dramix.app.core.util

import android.text.format.DateUtils
import java.time.Instant
import java.util.Locale

object Format {
    /** 950 -> "950", 1_250 -> "1.2K", 3_400_000 -> "3.4M" */
    fun compactCount(n: Long, locale: Locale = Locale.getDefault()): String = when {
        n < 1_000 -> n.toString()
        n < 1_000_000 -> String.format(locale, "%.1fK", n / 1_000.0).replace(".0K", "K").replace(",0K", "K")
        n < 1_000_000_000 -> String.format(locale, "%.1fM", n / 1_000_000.0).replace(".0M", "M").replace(",0M", "M")
        else -> String.format(locale, "%.1fB", n / 1_000_000_000.0)
    }

    fun duration(totalSeconds: Long): String {
        val s = totalSeconds.coerceAtLeast(0)
        return "%d:%02d".format(s / 60, s % 60)
    }

    fun relativeTime(iso: String?): String {
        if (iso == null) return ""
        val millis = runCatching { Instant.parse(iso).toEpochMilli() }.getOrNull() ?: return ""
        return DateUtils.getRelativeTimeSpanString(
            millis, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS, DateUtils.FORMAT_ABBREV_RELATIVE,
        ).toString()
    }
}
