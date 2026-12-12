package com.example.shizuku

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import rikka.shizuku.Shizuku
import kotlin.coroutines.resume

enum class ShizukuStatus {
    CONNECTED,
    PERMISSION_REQUIRED,
    NOT_RUNNING,
    NOT_INSTALLED
}

data class ShizukuConnectionInfo(
    val status: ShizukuStatus = ShizukuStatus.NOT_INSTALLED,
    val isServiceBound: Boolean = false,
    val privilegeUid: Int? = null
) {
    val isReady: Boolean
        get() = status == ShizukuStatus.CONNECTED
}

data class StatusBarIconOption(
    val key: String,
    val label: String,
    val description: String
)

data class SystemTweaksState(
    val animationScale: Float = 1.0f,
    val minRefreshRate: Float? = null,
    val peakRefreshRate: Float? = null,
    val hiddenStatusIcons: Set<String> = emptySet(),
    val isApplying: Boolean = false
)

class ShizukuHelper(private val context: Context) {

    companion object {
        const val SHIZUKU_PACKAGE = "moe.shizuku.privileged.api"
        private const val REQUEST_CODE_SHIZUKU = 4102

        val STATUS_BAR_ICON_OPTIONS = listOf(
            StatusBarIconOption("volte", "VoLTE / HD Voice", "Hide carrier IMS / VoLTE badge"),
            StatusBarIconOption("nfc", "NFC Icon", "Hide NFC active indicator in status bar"),
            StatusBarIconOption("alarm_clock", "Alarm Clock", "Hide upcoming alarm bell icon"),
            StatusBarIconOption("bluetooth", "Bluetooth", "Hide Bluetooth icon when idle/connected"),
            StatusBarIconOption("wifi_calling", "Wi-Fi Calling", "Hide Wi-Fi Calling carrier indicator"),
            StatusBarIconOption("headset", "Headset / Earphones", "Hide wired/BT headset icon")
        )
    }

    private val _connectionInfo = MutableStateFlow(ShizukuConnectionInfo())
    val connectionInfo: StateFlow<ShizukuConnectionInfo> = _connectionInfo.asStateFlow()

    @Volatile
    private var userService: IShizukuTweaksService? = null
    private var isBindRequested = false
    private val pendingServiceWaiters = mutableListOf<(IShizukuTweaksService?) -> Unit>()

    private val userServiceArgs by lazy {
        Shizuku.UserServiceArgs(
            ComponentName(context.packageName, ShizukuTweaksUserService::class.java.name)
        )
            .daemon(false)
            .processNameSuffix("tweaks_service")
            .debuggable(BuildConfig.DEBUG)
            .version(BuildConfig.VERSION_CODE)
    }

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            val bound = if (service != null && service.pingBinder()) {
                IShizukuTweaksService.Stub.asInterface(service)
            } else {
                null
            }
            userService = bound
            val uid = runCatching { bound?.uid }.getOrNull()
            refreshStatus(bound != null, uid)
            notifyWaiters(bound)
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            userService = null
            isBindRequested = false
            refreshStatus(serviceBound = false, uid = null)
            notifyWaiters(null)
        }
    }

    private val binderReceivedListener = Shizuku.OnBinderReceivedListener {
        refreshStatus()
        bindIfAuthorized()
    }

    private val binderDeadListener = Shizuku.OnBinderDeadListener {
        userService = null
        isBindRequested = false
        refreshStatus(serviceBound = false, uid = null)
    }

    private val permissionResultListener =
        Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
            if (requestCode == REQUEST_CODE_SHIZUKU) {
                refreshStatus()
                if (grantResult == PackageManager.PERMISSION_GRANTED) {
                    bindIfAuthorized()
                }
            }
        }

    init {
        Shizuku.addBinderReceivedListenerSticky(binderReceivedListener)
        Shizuku.addBinderDeadListener(binderDeadListener)
        Shizuku.addRequestPermissionResultListener(permissionResultListener)
        refreshStatus()
        bindIfAuthorized()
    }

    fun refreshStatus(
        serviceBound: Boolean = userService != null,
        uid: Int? = _connectionInfo.value.privilegeUid
    ) {
        val installed = isShizukuInstalled()
        val binderAlive = runCatching { Shizuku.pingBinder() }.getOrDefault(false)

        val status = when {
            !installed -> ShizukuStatus.NOT_INSTALLED
            !binderAlive -> ShizukuStatus.NOT_RUNNING
            hasPermission() -> ShizukuStatus.CONNECTED
            else -> ShizukuStatus.PERMISSION_REQUIRED
        }

        _connectionInfo.value = ShizukuConnectionInfo(
            status = status,
            isServiceBound = status == ShizukuStatus.CONNECTED && serviceBound,
            privilegeUid = if (status == ShizukuStatus.CONNECTED) uid else null
        )
    }

    fun requestPermission(): Boolean {
        val binderAlive = runCatching { Shizuku.pingBinder() }.getOrDefault(false)
        if (!binderAlive) {
            refreshStatus()
            return false
        }
        if (runCatching { Shizuku.isPreV11() }.getOrDefault(false)) {
            return false
        }
        if (hasPermission()) {
            refreshStatus()
            bindIfAuthorized()
            return true
        }
        return runCatching {
            Shizuku.requestPermission(REQUEST_CODE_SHIZUKU)
            true
        }.getOrDefault(false)
    }

    fun openShizukuApp(): Boolean {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(SHIZUKU_PACKAGE)
            ?.apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
            ?: return false
        return runCatching { context.startActivity(launchIntent) }.isSuccess
    }

    fun openShizukuStoreOrWebsite(): Boolean {
        val playIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://play.google.com/store/apps/details?id=$SHIZUKU_PACKAGE")
        ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
        return runCatching { context.startActivity(playIntent) }.isSuccess
    }

    suspend fun readCurrentTweaksState(): SystemTweaksState = withContext(Dispatchers.IO) {
        val service = ensureServiceBound()
        val windowScale = readSetting(service, "global", "window_animation_scale")
            ?.toFloatOrNull() ?: 1.0f
        val minHz = readSetting(service, "system", "min_refresh_rate")
            ?.toFloatOrNull()?.takeIf { it > 0f }
        val peakHz = readSetting(service, "system", "peak_refresh_rate")
            ?.toFloatOrNull()?.takeIf { it > 0f }
        val blacklistRaw = readSetting(service, "secure", "icon_blacklist").orEmpty()
        val hiddenIcons = blacklistRaw
            .split(',')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toSet()

        SystemTweaksState(
            animationScale = windowScale.coerceIn(0f, 1f),
            minRefreshRate = minHz,
            peakRefreshRate = peakHz,
            hiddenStatusIcons = hiddenIcons,
            isApplying = false
        )
    }

    suspend fun setAnimationScale(scale: Float): Result<Unit> = withContext(Dispatchers.IO) {
        val service = ensureServiceBound()
            ?: return@withContext Result.failure(IllegalStateException("Shizuku service is not authorized or connected."))

        val formatted = formatScaleValue(scale)
        val keys = listOf("window_animation_scale", "transition_animation_scale", "animator_duration_scale")
        val allSucceeded = keys.all { key ->
            runCatching { service.putSetting("global", key, formatted) }.getOrDefault(false)
        }
        if (allSucceeded) {
            Result.success(Unit)
        } else {
            Result.failure(IllegalStateException("Failed to update animation scale via Shizuku."))
        }
    }

    suspend fun setRefreshRate(minHz: Float, peakHz: Float): Result<Unit> = withContext(Dispatchers.IO) {
        val service = ensureServiceBound()
            ?: return@withContext Result.failure(IllegalStateException("Shizuku service is not authorized or connected."))

        val minOk = runCatching {
            service.putSetting("system", "min_refresh_rate", formatHzValue(minHz))
        }.getOrDefault(false)
        val peakOk = runCatching {
            service.putSetting("system", "peak_refresh_rate", formatHzValue(peakHz))
        }.getOrDefault(false)

        if (minOk && peakOk) {
            Result.success(Unit)
        } else {
            Result.failure(IllegalStateException("Unable to modify display refresh rate settings."))
        }
    }

    suspend fun resetRefreshRate(): Result<Unit> = withContext(Dispatchers.IO) {
        val service = ensureServiceBound()
            ?: return@withContext Result.failure(IllegalStateException("Shizuku service is not authorized or connected."))

        val minDeleted = runCatching { service.deleteSetting("system", "min_refresh_rate") }.getOrDefault(false)
        val peakDeleted = runCatching { service.deleteSetting("system", "peak_refresh_rate") }.getOrDefault(false)
        if (minDeleted && peakDeleted) {
            Result.success(Unit)
        } else {
            Result.failure(IllegalStateException("Unable to reset refresh rate defaults."))
        }
    }

    suspend fun toggleStatusBarIcon(
        iconKey: String,
        hide: Boolean,
        currentHiddenIcons: Set<String>
    ): Result<Set<String>> = withContext(Dispatchers.IO) {
        val service = ensureServiceBound()
            ?: return@withContext Result.failure(IllegalStateException("Shizuku service is not authorized or connected."))

        val updated = currentHiddenIcons.toMutableSet().apply {
            if (hide) add(iconKey) else remove(iconKey)
        }
        val serialized = updated.joinToString(",")
        val ok = runCatching {
            if (serialized.isEmpty()) {
                service.deleteSetting("secure", "icon_blacklist")
            } else {
                service.putSetting("secure", "icon_blacklist", serialized)
            }
        }.getOrDefault(false)

        if (ok) {
            Result.success(updated)
        } else {
            Result.failure(IllegalStateException("Failed to update status bar icon_blacklist."))
        }
    }

    suspend fun resetAllTweaks(): Result<Unit> = withContext(Dispatchers.IO) {
        val service = ensureServiceBound()
            ?: return@withContext Result.failure(IllegalStateException("Shizuku service is not authorized or connected."))

        val animOk = listOf(
            "window_animation_scale",
            "transition_animation_scale",
            "animator_duration_scale"
        ).all { key ->
            runCatching { service.putSetting("global", key, "1.0") }.getOrDefault(false)
        }
        val minOk = runCatching { service.deleteSetting("system", "min_refresh_rate") }.getOrDefault(false)
        val peakOk = runCatching { service.deleteSetting("system", "peak_refresh_rate") }.getOrDefault(false)
        val iconOk = runCatching { service.deleteSetting("secure", "icon_blacklist") }.getOrDefault(false)

        if (animOk && minOk && peakOk && iconOk) {
            Result.success(Unit)
        } else {
            Result.failure(IllegalStateException("Some settings could not be restored to default."))
        }
    }

    fun release() {
        runCatching { Shizuku.removeBinderReceivedListener(binderReceivedListener) }
        runCatching { Shizuku.removeBinderDeadListener(binderDeadListener) }
        runCatching { Shizuku.removeRequestPermissionResultListener(permissionResultListener) }
        if (userService != null) {
            runCatching { Shizuku.unbindUserService(userServiceArgs, serviceConnection, true) }
        }
        userService = null
        isBindRequested = false
    }

    private fun hasPermission(): Boolean {
        return runCatching {
            !Shizuku.isPreV11() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
        }.getOrDefault(false)
    }

    private fun isShizukuInstalled(): Boolean {
        val pm = context.packageManager
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(SHIZUKU_PACKAGE, PackageManager.PackageInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(SHIZUKU_PACKAGE, 0)
            }
            true
        }.getOrDefault(false)
    }

    private fun bindIfAuthorized() {
        val binderAlive = runCatching { Shizuku.pingBinder() }.getOrDefault(false)
        if (!binderAlive || !hasPermission() || userService != null || isBindRequested) return

        isBindRequested = true
        runCatching {
            Shizuku.bindUserService(userServiceArgs, serviceConnection)
        }.onFailure {
            isBindRequested = false
        }
    }

    private suspend fun ensureServiceBound(): IShizukuTweaksService? {
        userService?.let { existing ->
            if (existing.asBinder().pingBinder()) return existing
        }
        val binderAlive = runCatching { Shizuku.pingBinder() }.getOrDefault(false)
        if (!binderAlive || !hasPermission()) {
            refreshStatus()
            return null
        }

        return withTimeoutOrNull(3_000L) {
            suspendCancellableCoroutine { cont ->
                synchronized(pendingServiceWaiters) {
                    val current = userService
                    if (current != null && current.asBinder().pingBinder()) {
                        cont.resume(current)
                        return@suspendCancellableCoroutine
                    }
                    pendingServiceWaiters.add { service ->
                        if (cont.isActive) cont.resume(service)
                    }
                }
                bindIfAuthorized()
            }
        }
    }

    private fun notifyWaiters(service: IShizukuTweaksService?) {
        val waitersCopy = synchronized(pendingServiceWaiters) {
            pendingServiceWaiters.toList().also { pendingServiceWaiters.clear() }
        }
        waitersCopy.forEach { it(service) }
    }

    private fun readSetting(
        service: IShizukuTweaksService?,
        namespace: String,
        key: String
    ): String? {
        if (service != null) {
            val fromService = runCatching { service.getSetting(namespace, key) }.getOrNull()
            if (!fromService.isNullOrBlank()) return fromService
        }
        val resolver = context.contentResolver
        return runCatching {
            when (namespace) {
                "global" -> Settings.Global.getString(resolver, key)
                "system" -> Settings.System.getString(resolver, key)
                "secure" -> Settings.Secure.getString(resolver, key)
                else -> null
            }
        }.getOrNull()
    }

    private fun formatScaleValue(scale: Float): String {
        return when {
            scale <= 0.01f -> "0.0"
            scale in 0.24f..0.26f -> "0.25"
            scale in 0.49f..0.51f -> "0.5"
            scale in 0.74f..0.76f -> "0.75"
            else -> "1.0"
        }
    }

    private fun formatHzValue(hz: Float): String {
        val rounded = kotlin.math.round(hz * 10f) / 10f
        return if (rounded % 1f == 0f) "${rounded.toInt()}.0" else rounded.toString()
    }
}
