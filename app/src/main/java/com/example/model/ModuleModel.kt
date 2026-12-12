package com.example.model

enum class ModuleCategory(val displayName: String) {
    SYSTEM_UI("System UI"),
    CUSTOMIZATION("Visuals & Theme"),
    GESTURES_AUDIO("Gestures & Audio"),
    UTILITIES("Device Care")
}

data class GoodLockModule(
    val id: String,
    val name: String,
    val packageName: String,
    val description: String,
    val category: ModuleCategory,
    val supportsOneUiCore: Boolean,
    val minAndroidSdk: Int = 33,
    val knownLaunchActivities: List<String> = emptyList(),
    val apkMirrorQuery: String,
    val accentHex: Long
)

data class ModuleUiItem(
    val module: GoodLockModule,
    val isInstalled: Boolean,
    val installedVersionName: String?,
    val installedVersionCode: Long?,
    val isCompatibleWithDevice: Boolean,
    val compatibilityReason: String
)

sealed interface ModuleLaunchResult {
    data class Launched(val moduleName: String) : ModuleLaunchResult
    data class LaunchedViaGoodLock(val moduleName: String) : ModuleLaunchResult
    data class Failed(val moduleName: String, val reason: String) : ModuleLaunchResult
}
