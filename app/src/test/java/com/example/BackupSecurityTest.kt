package com.example

import android.content.Context
import android.content.pm.ApplicationInfo
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BackupSecurityTest {

    @Test
    fun `application disables allowBackup in merged manifest`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val flags = context.applicationInfo.flags
        assertEquals(
            "android:allowBackup must be false to prevent unintended extraction of command/privilege prefs",
            0,
            flags and ApplicationInfo.FLAG_ALLOW_BACKUP
        )
    }
}
