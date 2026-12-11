package com.example

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ManifestSecurityTest {

    @Test
    fun `merged manifest does not request unintended INTERNET or GSERVICES permissions`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        @Suppress("DEPRECATION")
        val pkgInfo = context.packageManager.getPackageInfo(
            context.packageName,
            PackageManager.GET_PERMISSIONS
        )
        val requested = pkgInfo.requestedPermissions?.toSet().orEmpty()
        assertNotNull(pkgInfo.requestedPermissions)
        assertFalse(
            "INTERNET permission must not be merged from unused dependencies",
            Manifest.permission.INTERNET in requested
        )
        assertFalse(
            "READ_GSERVICES permission must not be merged from unused Firebase/Play dependencies",
            "com.google.android.providers.gsf.permission.READ_GSERVICES" in requested
        )
    }
}
