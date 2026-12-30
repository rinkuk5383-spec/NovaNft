package com.example.data.local

import android.app.Activity
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.os.Build
import android.os.Debug
import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CoralCrimson
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.io.File
import java.security.MessageDigest

data class SecurityIntegrityReport(
    val isCompromised: Boolean,
    val primaryReason: String?,
    val signals: List<String>
)

/**
 * Multi-layer runtime defense-in-depth shield shared by both LunaNFT Customer (:app) and Admin (:admin):
 * 1. Hardware-enforced screenshot, screen-recording, & Recents snapshot blocking (FLAG_SECURE + setRecentsScreenshotEnabled(false)).
 * 2. Tapjacking & malicious overlay window protection (setHideOverlayWindows(true) + filterTouchesWhenObscured).
 * 3. Live Android 15+ screen-recording state monitor + focus-loss privacy curtain.
 * 4. Runtime hooking / code-injection detection (Frida, Xposed/LSPosed, Substrate, Cycript, Gadget).
 * 5. Root / Magisk / KernelSU / patcher & MITM packet-sniffer app detection (Lucky Patcher, HTTP Canary, SSL Capture).
 * 6. Active HTTP MITM proxy detection on physical devices.
 * 7. Anti-debugger, TracerPid, and APK signing certificate SHA-256 tamper verification on release builds.
 */
object AppSecurityShield {

    // Official LunaNFT signing certificate SHA-256 (uppercase colon-delimited)
    private val TRUSTED_CERT_SHA256 = setOf(
        "E9:33:64:5A:40:11:B2:22:D2:5D:13:32:4B:78:49:A6:28:ED:10:19:97:7C:C6:F4:4B:DD:1D:06:87:23:93:0F"
    )

    private val ROOT_BINARY_PATHS = listOf(
        "/system/app/Superuser.apk",
        "/sbin/su",
        "/system/bin/su",
        "/system/xbin/su",
        "/data/local/xbin/su",
        "/data/local/bin/su",
        "/system/sd/xbin/su",
        "/system/bin/failsafe/su",
        "/data/local/su",
        "/su/bin/su",
        "/sbin/.magisk",
        "/data/adb/magisk",
        "/data/adb/ksu",
        "/data/adb/ap"
    )

    private val HOOKING_MAP_MARKERS = listOf(
        "frida",
        "re.frida.server",
        "xposed",
        "lsposed",
        "edxposed",
        "substrate",
        "cycript",
        "libgadget",
        "riru",
        "zygisk"
    )

    private val SUSPICIOUS_SECURITY_PACKAGES = listOf(
        "de.robv.android.xposed.installer",
        "org.lsposed.manager",
        "org.meowcat.edxposed.manager",
        "com.topjohnwu.magisk",
        "io.github.vvb2060.magisk",
        "me.weishu.kernelsu",
        "eu.chainfire.supersu",
        "com.koushikdutta.superuser",
        "com.saurik.substrate",
        "com.chelpus.lackypatch",
        "com.dimonvideo.luckypatcher",
        "com.forpda.lp",
        "com.guoshi.httpcanary",
        "com.guoshi.httpcanary.premium",
        "app.greyshirts.sslcapture",
        "com.minhui.networkcapture",
        "com.emanuelef.remote_capture"
    )

    /**
     * Enforces screenshot blocking, screen-recording blocking, task-switcher blanking,
     * overlay window hiding, and touch-hijack (tapjacking) filtering.
     * Safe to invoke in both onCreate() and onResume().
     */
    fun applyScreenProtection(activity: Activity) {
        activity.window.setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE
        )
        runCatching {
            activity.window.decorView.filterTouchesWhenObscured = true
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching { activity.window.setHideOverlayWindows(true) }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { activity.setRecentsScreenshotEnabled(false) }
        }
    }

    /**
     * Registers Android 15 (API 35+) live screen-recording listener if supported by the OS.
     * Returns an unregister lambda safe to invoke in onDestroy().
     */
    fun registerScreenRecordingGuard(
        activity: Activity,
        onRecordingStateChanged: (Boolean) -> Unit
    ): () -> Unit {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            return {}
        }
        return runCatching {
            val callback = java.util.function.Consumer<Int> { state ->
                val isVisibleRecording = state == WindowManager.SCREEN_RECORDING_STATE_VISIBLE
                onRecordingStateChanged(isVisibleRecording)
            }
            val initialState = activity.windowManager.addScreenRecordingCallback(
                activity.mainExecutor,
                callback
            )
            onRecordingStateChanged(initialState == WindowManager.SCREEN_RECORDING_STATE_VISIBLE)
            val unregister: () -> Unit = {
                runCatching { activity.windowManager.removeScreenRecordingCallback(callback) }
                Unit
            }
            unregister
        }.getOrElse { {} }
    }

    fun inspectRuntimeIntegrity(context: Context): SecurityIntegrityReport {
        val signals = mutableListOf<String>()
        val isDebuggable = (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
        val isEmulator = isStandardEmulator()

        // 1. Active memory hooking / code injection detection (always enforced)
        if (detectHookingFramework()) {
            signals += "Runtime code-injection or hooking framework detected."
        }

        // 2. Root / Magisk / KernelSU detection on physical devices (skip clean development emulators)
        if (!isEmulator && detectRootEnvironment()) {
            signals += "Rooted or modified Android system detected."
        }

        // 3. Known patcher, hooking manager, or MITM packet-sniffer app detection on physical devices
        if (!isEmulator && detectSuspiciousSecurityTools(context)) {
            signals += "Unauthorized tampering, hooking, or packet-capture tool detected on device."
        }

        // 4. Active HTTP MITM proxy detection on physical devices (blocks Burp/Charles/Fiddler interception)
        if (!isEmulator && detectActiveMitmProxy(context)) {
            signals += "Active network interception proxy detected. Disable proxy/VPN sniffers to continue."
        }

        // 5. Anti-debugger & TracerPid detection on release builds
        if (!isDebuggable && detectDebuggerOrTracer()) {
            signals += "Unauthorized debugger attachment detected."
        }

        // 6. APK signature tamper check on release builds (allow official Play Store or trusted keystore)
        if (!isDebuggable && !isSignatureTrustedOrPlayStore(context)) {
            signals += "Unofficial or tampered APK signature detected."
        }

        return SecurityIntegrityReport(
            isCompromised = signals.isNotEmpty(),
            primaryReason = signals.firstOrNull(),
            signals = signals
        )
    }

    private fun isStandardEmulator(): Boolean {
        val fingerprint = Build.FINGERPRINT.lowercase()
        val model = Build.MODEL.lowercase()
        val product = Build.PRODUCT.lowercase()
        val hardware = Build.HARDWARE.lowercase()
        return fingerprint.startsWith("generic") ||
            fingerprint.contains("emulator") ||
            model.contains("emulator") ||
            model.contains("android sdk built for") ||
            hardware.contains("goldfish") ||
            hardware.contains("ranchu") ||
            product.contains("sdk_gphone") ||
            product.contains("emulator")
    }

    private fun detectHookingFramework(): Boolean {
        val classFound = listOf(
            "de.robv.android.xposed.XposedBridge",
            "de.robv.android.xposed.XposedHelpers"
        ).any { className ->
            runCatching { Class.forName(className); true }.getOrDefault(false)
        }
        if (classFound) return true

        val stackHooked = runCatching {
            Thread.currentThread().stackTrace.any { frame ->
                val cls = frame.className.lowercase()
                cls.contains("xposed") || cls.contains("substrate") || cls.contains("frida")
            }
        }.getOrDefault(false)
        if (stackHooked) return true

        return runCatching {
            val mapsFile = File("/proc/self/maps")
            if (!mapsFile.exists() || !mapsFile.canRead()) return@runCatching false
            mapsFile.useLines { lines ->
                lines.any { rawLine ->
                    val lower = rawLine.lowercase()
                    HOOKING_MAP_MARKERS.any { marker -> lower.contains(marker) }
                }
            }
        }.getOrDefault(false)
    }

    private fun detectRootEnvironment(): Boolean {
        if (ROOT_BINARY_PATHS.any { path -> runCatching { File(path).exists() }.getOrDefault(false) }) {
            return true
        }
        val tags = Build.TAGS
        if (!tags.isNullOrBlank() && tags.contains("test-keys")) {
            return true
        }
        return false
    }

    @Suppress("DEPRECATION")
    private fun detectSuspiciousSecurityTools(context: Context): Boolean {
        val pm = context.packageManager
        return SUSPICIOUS_SECURITY_PACKAGES.any { pkg ->
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0))
                } else {
                    pm.getPackageInfo(pkg, 0)
                }
                true
            }.getOrDefault(false)
        }
    }

    private fun detectActiveMitmProxy(context: Context): Boolean {
        val sysHost = System.getProperty("http.proxyHost")?.trim().orEmpty()
        val sysPort = System.getProperty("http.proxyPort")?.trim().orEmpty()
        if (sysHost.isNotEmpty() && sysPort.isNotEmpty()) {
            return true
        }
        val httpsHost = System.getProperty("https.proxyHost")?.trim().orEmpty()
        if (httpsHost.isNotEmpty()) {
            return true
        }
        return runCatching {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            val proxy = cm?.defaultProxy
            proxy != null && !proxy.host.isNullOrBlank() && proxy.port > 0
        }.getOrDefault(false)
    }

    private fun detectDebuggerOrTracer(): Boolean {
        if (Debug.isDebuggerConnected() || Debug.waitingForDebugger()) {
            return true
        }
        return runCatching {
            val statusFile = File("/proc/self/status")
            if (!statusFile.exists() || !statusFile.canRead()) return@runCatching false
            statusFile.useLines { lines ->
                val tracerLine = lines.firstOrNull { it.startsWith("TracerPid:") } ?: return@useLines false
                val pid = tracerLine.substringAfter(":").trim().toIntOrNull() ?: 0
                pid > 0
            }
        }.getOrDefault(false)
    }

    @Suppress("DEPRECATION")
    private fun isSignatureTrustedOrPlayStore(context: Context): Boolean {
        val installer = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                context.packageManager.getInstallSourceInfo(context.packageName).installingPackageName
            } else {
                context.packageManager.getInstallerPackageName(context.packageName)
            }
        }.getOrNull()
        if (installer == "com.android.vending") return true

        val certHashes = runCatching {
            val pm = context.packageManager
            val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val info = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
                val signingInfo = info.signingInfo
                if (signingInfo == null) emptyArray()
                else if (signingInfo.hasMultipleSigners()) signingInfo.apkContentsSigners
                else signingInfo.signingCertificateHistory
            } else {
                pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES).signatures ?: emptyArray()
            }
            signatures.map { sig ->
                val digest = MessageDigest.getInstance("SHA-256").digest(sig.toByteArray())
                digest.joinToString(":") { b -> "%02X".format(b) }
            }
        }.getOrDefault(emptyList())

        return certHashes.any { it in TRUSTED_CERT_SHA256 }
    }
}

/**
 * Non-interactive subtle drifting forensic watermark rendered over the app UI.
 * Discourages and traces external phone-camera photos (shows official LunaNFT seal + masked user/session + live clock)
 * without ever intercepting touch events or blocking readability.
 */
@Composable
fun AntiCameraForensicWatermark(
    viewerLabel: String = "AETHERNFT OFFICIAL"
) {
    val shiftTick = androidx.compose.runtime.produceState(initialValue = 0) {
        while (true) {
            kotlinx.coroutines.delay(4000L)
            value = (value + 1) % 6
        }
    }
    val timeStamp = androidx.compose.runtime.remember(shiftTick.value) {
        java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.US).format(java.util.Date())
    }
    val watermarkLine = androidx.compose.runtime.remember(viewerLabel, timeStamp) {
        val cleanViewer = viewerLabel.trim().take(24).ifBlank { "AETHERNFT OFFICIAL" }
        "AETHERNFT PROTECTED • $cleanViewer • $timeStamp"
    }
    val offsetShift = (shiftTick.value % 3) * 14

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("anti_camera_forensic_watermark")
    ) {
        Column(
            verticalArrangement = Arrangement.SpaceEvenly,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 24.dp)
        ) {
            repeat(5) { rowIndex ->
                val xPad = ((rowIndex * 22 + offsetShift) % 44).dp
                Text(
                    text = watermarkLine,
                    style = MaterialTheme.typography.labelSmall,
                    color = NeonCyan.copy(alpha = 0.065f),
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = xPad)
                )
            }
        }
    }
}

/**
 * Full-screen privacy curtain shown immediately if screen recording is detected
 * or while the app window loses focus (prevents screen leaks & app-switcher previews).
 */
@Composable
fun ScreenPrivacyCurtain(
    reason: String = "Screen capture & recording protection is active."
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .padding(28.dp)
            .testTag("screen_privacy_curtain"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = "Privacy Shield Active",
                tint = NeonCyan,
                modifier = Modifier.size(52.dp)
            )
            Text(
                text = "AetherNFT Shield Active",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                textAlign = TextAlign.Center
            )
            Text(
                text = reason,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun SecurityTamperBlockedScreen(
    report: SecurityIntegrityReport,
    onExitApp: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .padding(24.dp)
            .testTag("security_shield_blocked_screen"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = ObsidianElevated,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
        ) {
            Column(
                modifier = Modifier.padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = "Security Shield Blocked",
                    tint = CoralCrimson,
                    modifier = Modifier.size(56.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Security Shield Active",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = report.primaryReason
                        ?: "Unsafe or modified device environment detected. Access has been locked to protect your account and funds.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Please install the official AetherNFT app on an unmodified, non-rooted Android phone with no proxy or hooking tools.",
                    style = MaterialTheme.typography.bodySmall,
                    color = CoralCrimson,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(22.dp))
                Button(
                    onClick = onExitApp,
                    colors = ButtonDefaults.buttonColors(containerColor = CoralCrimson),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("security_shield_exit_button")
                ) {
                    Text("Close App", color = TextPrimary, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
