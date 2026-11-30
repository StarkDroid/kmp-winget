package com.velocity.kmpwinget.core

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object Formatting {

    private val dateFormatter = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.ROOT)

    fun bytes(bytes: Long): String {
        if (bytes <= 0L) return "0 B"
        if (bytes < 1024L) return "$bytes B"

        val units = arrayOf("KB", "MB", "GB", "TB", "PB")
        var value = bytes.toDouble()
        var unitIndex = -1
        while (value >= 1024.0 && unitIndex < units.lastIndex) {
            value /= 1024.0
            unitIndex++
        }

        val pattern = if (value >= 100.0) "%.0f %s" else "%.1f %s"
        return String.format(Locale.ROOT, pattern, value, units[unitIndex])
    }

    fun date(epochMillis: Long?): String {
        if (epochMillis == null || epochMillis <= 0L) return "Unknown"
        return try {
            Instant.ofEpochMilli(epochMillis)
                .atZone(ZoneId.systemDefault())
                .format(dateFormatter)
        } catch (_: Exception) {
            "Unknown"
        }
    }
}
