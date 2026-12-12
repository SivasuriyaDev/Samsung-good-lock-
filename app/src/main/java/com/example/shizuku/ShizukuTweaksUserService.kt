package com.example.shizuku

import android.os.Process
import androidx.annotation.Keep
import kotlin.system.exitProcess

@Keep
class ShizukuTweaksUserService : IShizukuTweaksService.Stub() {

    companion object {
        private val ALLOWED_NAMESPACES = setOf("global", "system", "secure")
        private val VALID_KEY_REGEX = Regex("^[a-zA-Z0-9_]+$")
        private val VALID_VALUE_REGEX = Regex("^[a-zA-Z0-9_.,:-]*$")
    }

    override fun destroy() {
        exitProcess(0)
    }

    override fun getUid(): Int = Process.myUid()

    override fun getSetting(namespace: String, key: String): String {
        if (!isValidNamespaceAndKey(namespace, key)) return ""
        return runCatching {
            val process = ProcessBuilder("settings", "get", namespace, key)
                .redirectErrorStream(true)
                .start()
            val output = process.inputStream.bufferedReader().use { it.readText().trim() }
            process.waitFor()
            if (output == "null") "" else output
        }.getOrDefault("")
    }

    override fun putSetting(namespace: String, key: String, value: String): Boolean {
        if (!isValidNamespaceAndKey(namespace, key)) return false
        if (!VALID_VALUE_REGEX.matches(value)) return false
        return runCatching {
            val process = ProcessBuilder("settings", "put", namespace, key, value)
                .redirectErrorStream(true)
                .start()
            val exitCode = process.waitFor()
            exitCode == 0
        }.getOrDefault(false)
    }

    override fun deleteSetting(namespace: String, key: String): Boolean {
        if (!isValidNamespaceAndKey(namespace, key)) return false
        return runCatching {
            val process = ProcessBuilder("settings", "delete", namespace, key)
                .redirectErrorStream(true)
                .start()
            val exitCode = process.waitFor()
            exitCode == 0
        }.getOrDefault(false)
    }

    private fun isValidNamespaceAndKey(namespace: String, key: String): Boolean {
        return namespace in ALLOWED_NAMESPACES && VALID_KEY_REGEX.matches(key)
    }
}
