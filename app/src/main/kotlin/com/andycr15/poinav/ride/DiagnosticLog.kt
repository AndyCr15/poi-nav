package com.andycr15.poinav.ride

import android.util.Log
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * In-memory ring buffer of recent diagnostic lines for beta feedback.
 * Also mirrors to logcat under tag "poi-nav".
 */
object DiagnosticLog {
    private const val TAG = "poi-nav"
    private const val MAX_LINES = 250
    private val lock = Any()
    private val lines = ArrayDeque<String>(MAX_LINES)
    private val timeFormat = SimpleDateFormat("HH:mm:ss.SSS", Locale.US)

    fun i(message: String) {
        append("I", message)
        Log.i(TAG, message)
    }

    fun w(message: String) {
        append("W", message)
        Log.w(TAG, message)
    }

    fun e(message: String, error: Throwable? = null) {
        val detail = if (error == null) message else "$message: ${error.message}"
        append("E", detail)
        if (error == null) Log.e(TAG, message) else Log.e(TAG, message, error)
    }

    fun snapshot(): List<String> = synchronized(lock) { lines.toList() }

    private fun append(level: String, message: String) {
        val line = "${timeFormat.format(Date())} $level $message"
        synchronized(lock) {
            if (lines.size >= MAX_LINES) lines.removeFirst()
            lines.addLast(line)
        }
    }
}
