package com.mutable_dan.lsd

import android.os.Process
import android.os.SystemClock
import android.util.Log

/**
 * Timing of the startup and loading steps, written to Logcat under the tag "lsd" (works in release builds too).
 * Each line gives how long the step took and how old the app's process was when it finished; on a cold start
 * the process age shows how long it took from tapping the icon to that point.
 */
object StartupLog {
    private const val TAG = "lsd"

    /** Logs [name] as having run from [startMs] (a [SystemClock.elapsedRealtime] reading) until now. */
    fun step(name: String, startMs: Long = SystemClock.elapsedRealtime(), detail: String = "") {
        val now = SystemClock.elapsedRealtime()
        val processAge = now - Process.getStartElapsedRealtime()
        val extra = if (detail.isEmpty()) "" else ", $detail"
        Log.i(TAG, "$name: ${now - startMs} ms$extra (process age $processAge ms)")
    }
}
