package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.DeviceInfoHelper
import com.example.data.ModuleRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app name matches OneTweak`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("OneTweak", appName)
    }

    @Test
    fun `module repository loads all 8 official Good Lock modules`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val deviceInfo = DeviceInfoHelper(context).detect()
        val repo = ModuleRepository(context)
        val modules = repo.loadModules(deviceInfo)

        assertEquals(8, modules.size)
        val packages = modules.map { it.module.packageName }.toSet()
        assertTrue("com.samsung.android.qstuner" in packages)
        assertTrue("com.samsung.android.themepark" in packages)
        assertTrue("com.samsung.android.app.homestar" in packages)
        assertTrue("com.samsung.systemui.lockstar" in packages)
        assertTrue("com.samsung.android.wonderland.wallpaper" in packages)
        assertTrue("com.samsung.android.soundassistant" in packages)
        assertTrue("com.samsung.android.sidegesturepad" in packages)
        assertTrue("com.android.samsung.utilityapp" in packages)
    }

    @Test
    fun `smart APKMirror URL includes module query and minapi`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val deviceInfo = DeviceInfoHelper(context).detect()
        val repo = ModuleRepository(context)
        val quickStar = repo.loadModules(deviceInfo).first { it.module.id == "quickstar" }.module

        val url = repo.buildSmartApkMirrorUrl(quickStar, deviceInfo)
        assertTrue(url.startsWith("https://www.apkmirror.com/"))
        assertTrue(url.contains("QuickStar"))
        assertTrue(url.contains("minapi=${deviceInfo.sdkInt}"))
    }
}
