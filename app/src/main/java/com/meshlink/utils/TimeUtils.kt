package com.meshlink.utils

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object TimeUtils {
    private val formatter = SimpleDateFormat("hh:mm a", Locale.getDefault())

    fun format(timestamp: Long): String = formatter.format(Date(timestamp))
}