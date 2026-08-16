package com.personal.tracker

import android.content.Context

object Prefs {
    private const val NAME = "tracker_prefs"

    fun get(context: Context) = context.getSharedPreferences(NAME, Context.MODE_PRIVATE)

    fun serverUrl(c: Context): String = get(c).getString("server_url", "") ?: ""
    fun telegramToken(c: Context): String = get(c).getString("tg_token", "") ?: ""
    fun chatId(c: Context): String = get(c).getString("tg_chat", "") ?: ""
    fun intervalSec(c: Context): Int = get(c).getInt("gps_interval", 30).coerceAtLeast(5)
    fun autoSend(c: Context): Boolean = get(c).getBoolean("auto_send", false)
    fun bootStart(c: Context): Boolean = get(c).getBoolean("boot_start", false)

    fun saveServerUrl(c: Context, v: String) = get(c).edit().putString("server_url", v.trim()).apply()
    fun saveTelegramToken(c: Context, v: String) = get(c).edit().putString("tg_token", v.trim()).apply()
    fun saveChatId(c: Context, v: String) = get(c).edit().putString("tg_chat", v.trim()).apply()
    fun saveInterval(c: Context, v: Int) = get(c).edit().putInt("gps_interval", v.coerceAtLeast(5)).apply()
    fun saveAutoSend(c: Context, v: Boolean) = get(c).edit().putBoolean("auto_send", v).apply()
    fun saveBootStart(c: Context, v: Boolean) = get(c).edit().putBoolean("boot_start", v).apply()
}