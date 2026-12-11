package com.example.util

import android.util.Log
import com.example.BuildConfig

/**
 * Debug-gated logger that prevents sensitive runtime metadata (notification text,
 * notification keys, shell stdout/stderr, SSIDs, or package names) from being emitted
 * to Android Logcat in release builds.
 */
object SafeLog {
    @PublishedApi
    @Volatile
    internal var debugLoggingEnabled: Boolean = BuildConfig.DEBUG

    inline fun d(tag: String, message: () -> String) {
        if (debugLoggingEnabled) {
            Log.d(tag, message())
        }
    }

    inline fun i(tag: String, message: () -> String) {
        if (debugLoggingEnabled) {
            Log.i(tag, message())
        }
    }
}
