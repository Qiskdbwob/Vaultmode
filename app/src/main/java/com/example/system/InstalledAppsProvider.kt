package com.example.system

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class InstalledAppInfo(
    val packageName: String,
    val label: String,
    val icon: Drawable?,
    val isSystemApp: Boolean,
    val isSensitive: Boolean,
    val sensitiveReason: String? = null
)

object InstalledAppsProvider {

    private val SENSITIVE_PACKAGES = mapOf(
        "com.android.settings" to "Pengaturan Sistem",
        "com.android.vending" to "Google Play Store",
        "com.google.android.documentsui" to "Pengelola File",
        "com.android.documentsui" to "Pengelola File",
        "com.sec.android.app.myfiles" to "Pengelola File",
        "com.mi.android.globalFileexplorer" to "Pengelola File",
        "com.android.packageinstaller" to "Pemasang Paket",
        "com.google.android.packageinstaller" to "Pemasang Paket",
        "com.google.android.googlequicksearchbox" to "Asisten Suara / Google",
        "com.google.android.apps.googleassistant" to "Asisten Suara",
        "com.android.chrome" to "Peramban Utama"
    )

    val WATCHDOG_ALWAYS_BLOCKED_UNLESS_WHITELISTED = setOf(
        "com.android.settings",
        "com.android.packageinstaller",
        "com.google.android.packageinstaller",
        "com.google.android.googlequicksearchbox",
        "com.google.android.apps.googleassistant"
    )

    suspend fun loadLaunchableApps(context: Context): List<InstalledAppInfo> =
        withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val homePackages = getHomeLauncherPackages(pm) - context.packageName

            val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
            }
            val activities = pm.queryIntentActivities(mainIntent, PackageManager.MATCH_ALL)
            val seen = HashSet<String>()
            val results = mutableListOf<InstalledAppInfo>()

            for (resolveInfo in activities) {
                val pkg = resolveInfo.activityInfo?.packageName ?: continue
                if (pkg == context.packageName || !seen.add(pkg)) continue

                val appInfo = resolveInfo.activityInfo.applicationInfo
                val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                val label = resolveInfo.loadLabel(pm)?.toString()?.trim().takeUnless { it.isNullOrBlank() } ?: pkg
                val icon = runCatching { resolveInfo.loadIcon(pm) }.getOrNull()

                val isLauncher = pkg in homePackages
                val sensitiveReason = when {
                    isLauncher -> "Launcher Bawaan Perangkat"
                    SENSITIVE_PACKAGES.containsKey(pkg) -> SENSITIVE_PACKAGES[pkg]
                    pkg.contains("filemanager", ignoreCase = true) ||
                        pkg.contains("files", ignoreCase = true) -> "Pengelola File"
                    pkg.contains("settings", ignoreCase = true) -> "Pengaturan Sistem"
                    else -> null
                }

                results.add(
                    InstalledAppInfo(
                        packageName = pkg,
                        label = label,
                        icon = icon,
                        isSystemApp = isSystem,
                        isSensitive = sensitiveReason != null,
                        sensitiveReason = sensitiveReason
                    )
                )
            }

            results.sortedWith(
                compareBy<InstalledAppInfo> { it.isSensitive }
                    .thenBy { it.label.lowercase() }
            )
        }

    fun getHomeLauncherPackages(pm: PackageManager): Set<String> {
        val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        return runCatching {
            pm.queryIntentActivities(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
                .mapNotNull { it.activityInfo?.packageName }
                .toSet()
        }.getOrDefault(emptySet())
    }

    fun getAppLabel(context: Context, packageName: String): String {
        return runCatching {
            val pm = context.packageManager
            val info = pm.getApplicationInfo(packageName, 0)
            pm.getApplicationLabel(info).toString()
        }.getOrDefault(packageName)
    }

    fun launchApp(context: Context, packageName: String): Boolean {
        return runCatching {
            val intent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return false
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }
}
