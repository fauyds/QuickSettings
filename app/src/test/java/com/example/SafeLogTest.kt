package com.example

import com.example.util.SafeLog
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLog

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SafeLogTest {

    @Test
    fun `SafeLog suppresses debug and info logs when debugLoggingEnabled is false`() {
        ShadowLog.clear()
        val previous = SafeLog.debugLoggingEnabled
        try {
            SafeLog.debugLoggingEnabled = false
            var evaluated = false
            SafeLog.d("TestTag") {
                evaluated = true
                "secret-otp-123456"
            }
            SafeLog.i("TestTag") {
                evaluated = true
                "secret-shell-stdout"
            }
            assertFalse("Debug log lambda must not evaluate when disabled", evaluated)
            assertTrue(ShadowLog.getLogsForTag("TestTag").isEmpty())
        } finally {
            SafeLog.debugLoggingEnabled = previous
        }
    }

    @Test
    fun `SafeLog emits debug and info logs when debugLoggingEnabled is true`() {
        ShadowLog.clear()
        val previous = SafeLog.debugLoggingEnabled
        try {
            SafeLog.debugLoggingEnabled = true
            SafeLog.d("TestTag") { "debug-msg" }
            SafeLog.i("TestTag") { "info-msg" }
            val logs = ShadowLog.getLogsForTag("TestTag")
            assertTrue(logs.any { it.msg == "debug-msg" })
            assertTrue(logs.any { it.msg == "info-msg" })
        } finally {
            SafeLog.debugLoggingEnabled = previous
        }
    }
}
