package com.example.data

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build

enum class CompatibilityStatus {
    OPTIMAL,
    ONE_UI_CORE,
    LEGACY_ONE_UI,
    NON_SAMSUNG
}

data class DeviceInfo(
    val manufacturer: String,
    val model: String,
    val deviceCodename: String,
    val androidVersion: String,
    val sdkInt: Int,
    val isSamsung: Boolean,
    val oneUiVersion: String?,
    val oneUiMajor: Int?,
    val oneUiMinor: Int?,
    val isOneUiCore: Boolean,
    val oneUiTierLabel: String,
    val semPlatformInt: Int?,
    val compatibilityStatus: CompatibilityStatus,
    val compatibilitySummary: String
) {
    val displayModel: String
        get() = if (model.startsWith(manufacturer, ignoreCase = true)) {
            model
        } else {
            "${manufacturer.replaceFirstChar { it.uppercase() }} $model"
        }

    val androidMajorNumber: Int
        get() = androidVersion.substringBefore('.').toIntOrNull()
            ?: when (sdkInt) {
                36 -> 16
                35 -> 15
                34 -> 14
                33 -> 13
                32, 31 -> 12
                30 -> 11
                else -> 10
            }
}

class DeviceInfoHelper(private val context: Context) {

    fun detect(): DeviceInfo {
        val manufacturer = Build.MANUFACTURER.orEmpty().ifBlank { "Unknown" }
        val model = Build.MODEL.orEmpty().ifBlank { "Device" }
        val codename = Build.DEVICE.orEmpty().ifBlank { "unknown" }
        val androidRelease = Build.VERSION.RELEASE.orEmpty().ifBlank { sdkToRelease(Build.VERSION.SDK_INT) }
        val sdkInt = Build.VERSION.SDK_INT

        val isSamsung = manufacturer.equals("samsung", ignoreCase = true) ||
            Build.BRAND.equals("samsung", ignoreCase = true)

        val semPlatformInt = readSemPlatformInt()
        val oneUiPropRaw = readSystemProperty("ro.build.version.oneui")?.toIntOrNull()
        val parsedOneUi = parseOneUiVersion(
            isSamsung = isSamsung,
            oneUiPropRaw = oneUiPropRaw,
            semPlatformInt = semPlatformInt,
            sdkInt = sdkInt
        )

        val isOneUiCore = isSamsung && detectOneUiCore()
        val oneUiTierLabel = when {
            !isSamsung -> "Stock / AOSP"
            isOneUiCore -> "One UI Core"
            else -> "Full One UI"
        }

        val status = when {
            !isSamsung -> CompatibilityStatus.NON_SAMSUNG
            isOneUiCore -> CompatibilityStatus.ONE_UI_CORE
            sdkInt >= Build.VERSION_CODES.TIRAMISU -> CompatibilityStatus.OPTIMAL
            else -> CompatibilityStatus.LEGACY_ONE_UI
        }

        val summary = when (status) {
            CompatibilityStatus.OPTIMAL ->
                "Fully compatible with Good Lock modules & Shizuku tweaks"
            CompatibilityStatus.ONE_UI_CORE ->
                "One UI Core detected — select modules & all Shizuku tweaks supported"
            CompatibilityStatus.LEGACY_ONE_UI ->
                "Android 13+ (One UI 5.1+) recommended for latest modules"
            CompatibilityStatus.NON_SAMSUNG ->
                "Non-Samsung device — Shizuku tweaks work; Good Lock requires One UI"
        }

        return DeviceInfo(
            manufacturer = manufacturer,
            model = model,
            deviceCodename = codename,
            androidVersion = androidRelease,
            sdkInt = sdkInt,
            isSamsung = isSamsung,
            oneUiVersion = parsedOneUi?.formatted,
            oneUiMajor = parsedOneUi?.major,
            oneUiMinor = parsedOneUi?.minor,
            isOneUiCore = isOneUiCore,
            oneUiTierLabel = oneUiTierLabel,
            semPlatformInt = semPlatformInt,
            compatibilityStatus = status,
            compatibilitySummary = summary
        )
    }

    private fun detectOneUiCore(): Boolean {
        val pm = context.packageManager
        val hasLiteFeature = runCatching {
            pm.hasSystemFeature("com.samsung.feature.samsung_experience_mobile_lite")
        }.getOrDefault(false)
        if (hasLiteFeature) return true

        val characteristics = readSystemProperty("ro.build.characteristics").orEmpty()
        return characteristics.contains("lite", ignoreCase = true)
    }

    private fun readSemPlatformInt(): Int? {
        val fieldValue = runCatching {
            Build.VERSION::class.java.getField("SEM_PLATFORM_INT").getInt(null)
        }.getOrNull()
        if (fieldValue != null && fieldValue > 0) return fieldValue

        return readSystemProperty("ro.build.version.sem")?.toIntOrNull()
    }

    @SuppressLint("PrivateApi")
    private fun readSystemProperty(key: String): String? {
        return runCatching {
            val clazz = Class.forName("android.os.SystemProperties")
            val method = clazz.getMethod("get", String::class.java)
            val result = method.invoke(null, key) as? String
            result?.takeIf { it.isNotBlank() }
        }.getOrNull()
    }

    private data class ParsedOneUi(val major: Int, val minor: Int, val formatted: String)

    private fun parseOneUiVersion(
        isSamsung: Boolean,
        oneUiPropRaw: Int?,
        semPlatformInt: Int?,
        sdkInt: Int
    ): ParsedOneUi? {
        if (!isSamsung) return null

        // Modern Samsung devices expose ro.build.version.oneui (e.g., 60100 = 6.1, 70000 = 7.0)
        if (oneUiPropRaw != null && oneUiPropRaw >= 10000) {
            val major = oneUiPropRaw / 10000
            val minor = (oneUiPropRaw % 10000) / 100
            val patch = oneUiPropRaw % 100
            val formatted = if (patch > 0) "$major.$minor.$patch" else "$major.$minor"
            return ParsedOneUi(major, minor, formatted)
        }

        // SEM_PLATFORM_INT mapping: One UI 1.0 = 100000, 5.1 = 140100, 6.1 = 150100, 7.0 = 160000
        if (semPlatformInt != null && semPlatformInt >= 100000) {
            val offset = semPlatformInt - 90000
            val major = offset / 10000
            val minor = (offset % 10000) / 100
            return ParsedOneUi(major, minor, "$major.$minor")
        }

        // Safe fallback estimate for Samsung devices when SEM properties are hidden
        return when (sdkInt) {
            36 -> ParsedOneUi(8, 0, "8.0")
            35 -> ParsedOneUi(7, 0, "7.0")
            34 -> ParsedOneUi(6, 0, "6.0")
            33 -> ParsedOneUi(5, 1, "5.1")
            32, 31 -> ParsedOneUi(4, 1, "4.1")
            30 -> ParsedOneUi(3, 1, "3.1")
            else -> ParsedOneUi(2, 0, "2.0")
        }
    }

    private fun sdkToRelease(sdkInt: Int): String = when (sdkInt) {
        36 -> "16"
        35 -> "15"
        34 -> "14"
        33 -> "13"
        32, 31 -> "12"
        30 -> "11"
        29 -> "10"
        else -> sdkInt.toString()
    }
}
