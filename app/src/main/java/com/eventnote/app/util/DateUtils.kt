package com.eventnote.app.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object DateUtils {
    private val locale = Locale("id", "ID")

    fun formatDate(ms: Long): String =
        SimpleDateFormat("EEEE, d MMMM yyyy", locale).format(Date(ms))

    fun formatTime(ms: Long): String =
        SimpleDateFormat("HH:mm", locale).format(Date(ms))

    fun formatDateTime(ms: Long): String =
        SimpleDateFormat("EEE, d MMM yyyy • HH:mm", locale).format(Date(ms))
}
