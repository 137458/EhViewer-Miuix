package com.hippo.ehviewer.updater

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AppUpdaterTest {
    @Test
    fun `compareVersions treats missing patch as zero`() {
        assertEquals(0, AppUpdater.compareVersions("1.16.0", "1.16"))
        assertEquals(0, AppUpdater.compareVersions("v1.16", "1.16.0"))
        assertEquals(0, AppUpdater.compareVersions("1.16", "1.16.0.0"))
    }

    @Test
    fun `compareVersions compares prerelease counters numerically`() {
        assertTrue(AppUpdater.compareVersions("1.16.0-beta2", "1.16.0-beta10") < 0)
        assertTrue(AppUpdater.compareVersions("1.16.0-beta10", "1.16.0-beta2") > 0)
        assertEquals(0, AppUpdater.compareVersions("1.16.0-beta2", "1.16.0-beta2"))
    }

    @Test
    fun `compareVersions ranks prerelease below release`() {
        assertTrue(AppUpdater.compareVersions("1.16.0", "1.16.0-beta10") > 0)
        assertTrue(AppUpdater.compareVersions("1.16.0-rc1", "1.16.0") < 0)
    }

    @Test
    fun `compareVersions still ranks releases by number`() {
        assertTrue(AppUpdater.compareVersions("1.17.0", "1.16.9") > 0)
        assertTrue(AppUpdater.compareVersions("1.16.0", "1.17.0") < 0)
    }

    @Test
    fun `compareVersions compares numeric base segments beyond Int range by value`() {
        val larger = AppUpdater.compareVersions("1.10000000000.0", "1.9999999999.0")
        assertTrue(larger > 0, "10000000000 must be greater than 9999999999, sign=$larger")
        val smaller = AppUpdater.compareVersions("1.9999999999.0", "1.10000000000.0")
        assertTrue(smaller < 0, "9999999999 must be less than 10000000000, sign=$smaller")
        val beyondInt = AppUpdater.compareVersions("1.2147483648", "1.5")
        assertTrue(beyondInt > 0, "2147483648 must be greater than 5, sign=$beyondInt")
        val belowInt = AppUpdater.compareVersions("1.5", "1.2147483648")
        assertTrue(belowInt < 0, "5 must be less than 2147483648, sign=$belowInt")
        val padded = AppUpdater.compareVersions("1.00000000000000000001", "1.1")
        assertEquals(0, padded, "leading zeros must not change the numeric value")
    }

    @Test
    fun `compareVersions compares numeric prerelease identifiers beyond Int range by value`() {
        assertTrue(
            AppUpdater.compareVersions("1.0.0-00000000000000000001", "1.0.0-2") < 0,
            "padded numeric prerelease 1 must be smaller than 2",
        )
        assertTrue(
            AppUpdater.compareVersions("1.0.0-2", "1.0.0-00000000000000000001") > 0,
            "numeric prerelease 2 must be greater than padded 1",
        )
        assertEquals(
            0,
            AppUpdater.compareVersions("1.0.0-00000000000000000001", "1.0.0-1"),
        )
        assertTrue(
            AppUpdater.compareVersions("1.0.0-99999999999999999999", "1.0.0-100000000000000000000") < 0,
        )
        assertTrue(
            AppUpdater.compareVersions("1.0.0-20261224140900", "1.0.0-alpha") < 0,
            "pure numeric prerelease identifiers must sort below alphanumeric identifiers even beyond Int range",
        )
        assertTrue(
            AppUpdater.compareVersions("1.0.0-2147483648", "1.0.0-0a") < 0,
            "pure numeric prerelease identifiers beyond Int range must still sort below digit-prefixed alphanumeric identifiers",
        )
    }

    @Test
    fun `compareVersions keeps missing numeric segments as zero`() {
        assertEquals(0, AppUpdater.compareVersions("1.16", "1.16.0"))
        assertTrue(AppUpdater.compareVersions("1.16.1", "1.16") > 0)
        assertTrue(AppUpdater.compareVersions("1.16", "1.16.1") < 0)
    }

    @Test
    fun `only https github hosts are accepted as update source`() {
        assertTrue(AppUpdater.isAllowedUpdateUrl("https://github.com/o/r/releases/download/v1/app.apk"))
        assertTrue(AppUpdater.isAllowedUpdateUrl("https://api.github.com/repos/o/r/actions/artifacts/1/zip"))
        assertTrue(AppUpdater.isAllowedUpdateUrl("https://objects.githubusercontent.com/o/r/app.apk"))
        assertFalse(AppUpdater.isAllowedUpdateUrl("http://github.com/o/r/app.apk"))
        assertFalse(AppUpdater.isAllowedUpdateUrl("https://evil.example.com/app.apk"))
        assertFalse(AppUpdater.isAllowedUpdateUrl("https://github.com.evil.example.com/app.apk"))
        assertFalse(AppUpdater.isAllowedUpdateUrl("not a url"))
    }

    @Test
    fun `archive detection follows content type before url`() {
        assertTrue(AppUpdater.isZipResponse("application/zip; charset=binary", "https://api.github.com/repos/o/r/actions/artifacts/1/zip"))
        assertTrue(AppUpdater.isZipResponse("application/zip", "https://github.com/o/r/app.apk"))
        assertFalse(AppUpdater.isZipResponse("application/vnd.android.package-archive", "https://github.com/o/r/app.zip"))
        assertTrue(AppUpdater.isZipResponse(null, "https://github.com/o/r/app.zip?x=1"))
        assertFalse(AppUpdater.isZipResponse(null, "https://github.com/o/r/app.apk"))
    }

    @Test
    fun `apk entry selection skips directories and other files`() {
        assertTrue(AppUpdater.isApkEntry("app-default-release.apk", false))
        assertTrue(AppUpdater.isApkEntry("APP.APK", false))
        assertFalse(AppUpdater.isApkEntry("mapping.txt", false))
        assertFalse(AppUpdater.isApkEntry("app.apk", true))
    }
}
