package com.example.data.local

import android.app.Activity
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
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
 * Runtime defense-in-depth shield shared by both LunaNFT Customer (:app) and Admin (:admin) apps:
 * - Blocks screenshots, screen recording, and task-switcher snapshots (FLAG_SECURE).
 * - Detects runtime instrumentation/hooking frameworks (Frida, Xposed/LSPosed, Substrate).
 * - Detects rooted/Magisk environments on physical devices (exempting clean dev emulators).
 * - Verifies APK signing certificate SHA-256 and active debugger attachment on release builds.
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
        "/data/adb/ksu"
    )

    private val HOOKING_MAP_MARKERS = listOf(
        "frida",
        "re.frida.server",
        "xposed",
        "lsposed",
        "edxposed",
        "substrate",
        "cycript",
        "libgadget"
    )

    fun applyScreenProtection(activity: Activity) {
        activity.window.setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { activity.setRecentsScreenshotEnabled(false) }
        }
    }

    fun inspectRuntimeIntegrity(context: Context): SecurityIntegrityReport {
        val signals = mutableListOf<String>()
        val isDebuggable = (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
        val isEmulator = isStandardEmulator()

        // 1. Active memory hooking / instrumentation detection (always enforced)
        if (detectHookingFramework()) {
            signals += "Runtime code-injection or hooking framework detected."
        }

        // 2. Root / Magisk detection on physical devices (skip clean development emulators)
        if (!isEmulator && detectRootEnvironment()) {
            signals += "Rooted or modified Android system detected."
        }

        // 3. Anti-debugger & TracerPid detection on release builds
        if (!isDebuggable && detectDebuggerOrTracer()) {
            signals += "Unauthorized debugger attachment detected."
        }

        // 4. APK signature tamper check on release builds (allow official Play Store or trusted keystore)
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
                    text = "Please install the official LunaNFT app on an unmodified, non-rooted Android phone.",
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
