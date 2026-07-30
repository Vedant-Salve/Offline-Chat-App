package com.meshlink.utils

import android.content.Context
import android.os.Build

object Prefs {
    private const val PREFS_NAME = "meshlink_prefs"
    private const val KEY_DEVICE_NAME = "device_name"

    fun getDeviceName(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_DEVICE_NAME, null) ?: Build.MODEL
    }

    fun setDeviceName(context: Context, name: String) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_DEVICE_NAME, name).apply()
    }
}