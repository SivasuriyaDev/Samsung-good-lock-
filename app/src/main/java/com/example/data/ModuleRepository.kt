package com.example.data

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import com.example.model.GoodLockModule
import com.example.model.ModuleCategory
import com.example.model.ModuleLaunchResult
import com.example.model.ModuleUiItem

class ModuleRepository(private val context: Context) {

    companion object {
        const val GOOD_LOCK_PACKAGE = "com.samsung.android.goodlock"
    }

    private val officialModules: List<GoodLockModule> = listOf(
        GoodLockModule(
            id = "quickstar",
            name = "QuickStar",
            packageName = "com.samsung.android.qstuner",
            description = "Customize Quick Settings layout, color themes, clock position, and status bar icons.",
            category = ModuleCategory.SYSTEM_UI,
            supportsOneUiCore = false,
            minAndroidSdk = 33,
            knownLaunchActivities = listOf(
                "com.samsung.android.qstuner.MainActivity",
                "com.samsung.android.qstuner.QsTunerActivity",
                "com.samsung.android.qstuner.setting.MainActivity"
            ),
            apkMirrorQuery = "Samsung QuickStar",
            accentHex = 0xFF3B82F6
        ),
        GoodLockModule(
            id = "themepark",
            name = "Theme Park",
            packageName = "com.samsung.android.themepark",
            description = "Craft bespoke system themes, icon packs, Quick Panel palettes, and volume panels.",
            category = ModuleCategory.CUSTOMIZATION,
            supportsOneUiCore = false,
            minAndroidSdk = 33,
            knownLaunchActivities = listOf(
                "com.samsung.android.themepark.ThemeParkMainActivity",
                "com.samsung.android.themepark.MainActivity"
            ),
            apkMirrorQuery = "Samsung Theme Park",
            accentHex = 0xFF8B5CF6
        ),
        GoodLockModule(
            id = "homeup",
            name = "Home Up",
            packageName = "com.samsung.android.app.homestar",
            description = "Expand One UI Home grid sizes, customize Task Changer, folder popups, and share sheet.",
            category = ModuleCategory.SYSTEM_UI,
            supportsOneUiCore = false,
            minAndroidSdk = 33,
            knownLaunchActivities = listOf(
                "com.samsung.android.app.homestar.HomeStarActivity",
                "com.samsung.android.app.homestar.MainActivity"
            ),
            apkMirrorQuery = "Samsung Home Up",
            accentHex = 0xFF0EA5E9
        ),
        GoodLockModule(
            id = "lockstar",
            name = "LockStar",
            packageName = "com.samsung.systemui.lockstar",
            description = "Freely arrange lock screen clocks, widgets, notifications, and Always On Display items.",
            category = ModuleCategory.SYSTEM_UI,
            supportsOneUiCore = false,
            minAndroidSdk = 33,
            knownLaunchActivities = listOf(
                "com.samsung.systemui.lockstar.MainActivity",
                "com.samsung.systemui.lockstar.LockStarMainActivity"
            ),
            apkMirrorQuery = "Samsung LockStar",
            accentHex = 0xFF6366F1
        ),
        GoodLockModule(
            id = "wonderland",
            name = "Wonderland",
            packageName = "com.samsung.android.wonderland.wallpaper",
            description = "Build parallax 3D motion wallpapers, particle effects, and custom lock-to-home transitions.",
            category = ModuleCategory.CUSTOMIZATION,
            supportsOneUiCore = false,
            minAndroidSdk = 33,
            knownLaunchActivities = listOf(
                "com.samsung.android.wonderland.wallpaper.MainActivity",
                "com.samsung.android.wonderland.wallpaper.view.MainActivity"
            ),
            apkMirrorQuery = "Samsung Wonderland",
            accentHex = 0xFFEC4899
        ),
        GoodLockModule(
            id = "soundassistant",
            name = "Sound Assistant",
            packageName = "com.samsung.android.soundassistant",
            description = "Fine-grained per-app volume sliders, multi-sound playback, and floating volume themes.",
            category = ModuleCategory.GESTURES_AUDIO,
            supportsOneUiCore = true,
            minAndroidSdk = 31,
            knownLaunchActivities = listOf(
                "com.samsung.android.soundassistant.MainActivity",
                "com.samsung.android.soundassistant.activities.MainActivity"
            ),
            apkMirrorQuery = "Samsung Sound Assistant",
            accentHex = 0xFF10B981
        ),
        GoodLockModule(
            id = "onehand",
            name = "One Hand Operation+",
            packageName = "com.samsung.android.sidegesturepad",
            description = "Configure diagonal edge swipe handles for quick tools, virtual touchpad, and navigation.",
            category = ModuleCategory.GESTURES_AUDIO,
            supportsOneUiCore = true,
            minAndroidSdk = 31,
            knownLaunchActivities = listOf(
                "com.samsung.android.sidegesturepad.MainActivity",
                "com.samsung.android.sidegesturepad.settings.MainActivity"
            ),
            apkMirrorQuery = "One Hand Operation +",
            accentHex = 0xFF06B6D4
        ),
        GoodLockModule(
            id = "goodguardians",
            name = "Good Guardians",
            packageName = "com.android.samsung.utilityapp",
            description = "Official Galaxy optimization suite housing Battery Tracker, Thermal Guardian, and App Booster.",
            category = ModuleCategory.UTILITIES,
            supportsOneUiCore = false,
            minAndroidSdk = 31,
            knownLaunchActivities = listOf(
                "com.android.samsung.utilityapp.MainActivity",
                "com.android.samsung.utilityapp.SplashActivity"
            ),
            apkMirrorQuery = "Samsung Good Guardians",
            accentHex = 0xFFF59E0B
        )
    )

    fun loadModules(deviceInfo: DeviceInfo): List<ModuleUiItem> {
        val pm = context.packageManager
        return officialModules.map { module ->
            val pkgInfo = getPackageInfoSafe(pm, module.packageName, 0)
            val versionName = pkgInfo?.versionName?.takeIf { it.isNotBlank() }
            val versionCode = pkgInfo?.let { info ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    info.longVersionCode
                } else {
                    @Suppress("DEPRECATION")
                    info.versionCode.toLong()
                }
            }

            val (compatible, reason) = evaluateCompatibility(module, deviceInfo)

            ModuleUiItem(
                module = module,
                isInstalled = pkgInfo != null,
                installedVersionName = versionName,
                installedVersionCode = versionCode,
                isCompatibleWithDevice = compatible,
                compatibilityReason = reason
            )
        }
    }

    private fun evaluateCompatibility(
        module: GoodLockModule,
        deviceInfo: DeviceInfo
    ): Pair<Boolean, String> {
        if (!deviceInfo.isSamsung) {
            return false to "Requires Samsung One UI"
        }
        if (deviceInfo.isOneUiCore && !module.supportsOneUiCore) {
            return false to "Requires Full One UI (not One UI Core)"
        }
        if (deviceInfo.sdkInt < module.minAndroidSdk) {
            val targetVer = if (module.minAndroidSdk >= 33) "13 (One UI 5.1+)" else "12"
            return false to "Requires Android $targetVer"
        }
        return if (module.supportsOneUiCore) {
            true to "Compatible • Full & Core One UI"
        } else {
            true to "Compatible • Full One UI"
        }
    }

    fun launchModule(module: GoodLockModule): ModuleLaunchResult {
        val pm = context.packageManager

        // 1. Standard launcher intent
        val launcherIntent = pm.getLaunchIntentForPackage(module.packageName)
        if (launcherIntent != null) {
            launcherIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val launched = runCatching { context.startActivity(launcherIntent) }.isSuccess
            if (launched) return ModuleLaunchResult.Launched(module.name)
        }

        // 2. Known explicit activity names (handles Good Lock plugins with hidden launcher icons)
        for (activityClass in module.knownLaunchActivities) {
            val explicitIntent = Intent(Intent.ACTION_MAIN).apply {
                component = ComponentName(module.packageName, activityClass)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (pm.resolveActivity(explicitIntent, 0) != null) {
                val started = runCatching { context.startActivity(explicitIntent) }.isSuccess
                if (started) return ModuleLaunchResult.Launched(module.name)
            }
        }

        // 3. Scan PackageInfo.activities for any exported activity in the module package
        val pkgWithActivities = getPackageInfoSafe(pm, module.packageName, PackageManager.GET_ACTIVITIES)
        val exportedActivity = pkgWithActivities?.activities
            ?.firstOrNull { it.exported && it.enabled }
        if (exportedActivity != null) {
            val fallbackIntent = Intent().apply {
                component = ComponentName(module.packageName, exportedActivity.name)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val started = runCatching { context.startActivity(fallbackIntent) }.isSuccess
            if (started) return ModuleLaunchResult.Launched(module.name)
        }

        // 4. Fallback to opening Samsung Good Lock container app if installed
        val goodLockIntent = pm.getLaunchIntentForPackage(GOOD_LOCK_PACKAGE)
        if (goodLockIntent != null) {
            goodLockIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val started = runCatching { context.startActivity(goodLockIntent) }.isSuccess
            if (started) return ModuleLaunchResult.LaunchedViaGoodLock(module.name)
        }

        return ModuleLaunchResult.Failed(
            moduleName = module.name,
            reason = "${module.name} hides its launcher icon and cannot be opened directly on this system."
        )
    }

    fun buildSmartApkMirrorUrl(module: GoodLockModule, deviceInfo: DeviceInfo): String {
        val androidMajor = deviceInfo.androidMajorNumber
        val encodedQuery = Uri.encode("${module.apkMirrorQuery} Android $androidMajor")
        return "https://www.apkmirror.com/?post_type=app_release&searchtype=apk&s=$encodedQuery&minapi=${deviceInfo.sdkInt}"
    }

    fun openUrl(url: String): Boolean {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching { context.startActivity(intent) }.isSuccess
    }

    private fun getPackageInfoSafe(
        pm: PackageManager,
        packageName: String,
        flags: Int
    ): PackageInfo? {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(flags.toLong()))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(packageName, flags)
            }
        }.getOrNull()
    }
}
