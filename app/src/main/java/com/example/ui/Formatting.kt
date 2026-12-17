package com.example.ui

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val shortDateFormatter = object : ThreadLocal<SimpleDateFormat>() {
    override fun initialValue(): SimpleDateFormat =
        SimpleDateFormat("MMM d, h:mm a", Locale.US)
}

fun formatFileSize(bytes: Long): String {
    if (bytes <= 0L) return "0 KB"
    val kb = bytes / 1024.0
    if (kb < 1024.0) return String.format(Locale.US, "%.0f KB", kb.coerceAtLeast(1.0))
    val mb = kb / 1024.0
    return String.format(Locale.US, "%.2f MB", mb)
}

fun formatShortDate(millis: Long): String {
    if (millis <= 0L) return ""
    val formatter = shortDateFormatter.get() ?: SimpleDateFormat("MMM d, h:mm a", Locale.US)
    return formatter.format(Date(millis))
}
