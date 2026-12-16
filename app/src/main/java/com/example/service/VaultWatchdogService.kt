package com.example.service

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.VaultBlockedActivity
import com.example.data.SecurityEventType
import com.example.data.SecurityLogEntity
import com.example.data.VaultDatabase
import com.example.security.RestrictedSessionState
import com.example.security.VaultCryptoStore
import com.example.system.InstalledAppsProvider
import com.example.system.PermissionHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

/**
 * Three-layer non-accessibility Foreground Service:
 *  - Layer 2: Status Bar Shield (TYPE_APPLICATION_OVERLAY over top status bar)
 *  - Layer 3: High-speed UsageStatsManager Watchdog (80ms) with DUAL defense:
 *      (a) Real full-screen VaultBlockedActivity eviction (cannot be hidden by Android 12+
 *          HIDE_NON_SYSTEM_OVERLAY_WINDOWS used by com.android.settings / Quick Settings!)
 *      (b) Pre-warmed TYPE_APPLICATION_OVERLAY shield for instantaneous non-system blocking.
 *  - Auto-Expire Timer monitor for anti-lockout safety.
 */
class VaultWatchdogService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val mainHandler = Handler(Looper.getMainLooper())

    private lateinit var cryptoStore: VaultCryptoStore
    private lateinit var windowManager: WindowManager
    private lateinit var notificationManager: NotificationManager

    private var statusBarShieldView: View? = null
    private var lockOverlayView: View? = null
    private var lockOverlaySubtitleView: TextView? = null
    private var isLockOverlayAttached = false

    private var watchdogJob: Job? = null
    private var timerJob: Job? = null

    @Volatile
    private var cachedSession: RestrictedSessionState = RestrictedSessionState()

    @Volatile
    private var currentForegroundPackage: String? = null

    private val labelCache = ConcurrentHashMap<String, String>()
    private var lastBlockedPackage: String? = null
    private var lastBlockedLogTimeMs: Long = 0L
    private var lastEvictionLaunchTimeMs: Long = 0L
    private var suppressBlockingUntilMs: Long = 0L

    override fun onCreate() {
        super.onCreate()
        cryptoStore = VaultCryptoStore(applicationContext)
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        seedKnownLabels()
        createNotificationChannel()
        mainHandler.post { prebuildLockOverlayView() }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                teardownAndStop()
                return START_NOT_STICKY
            }
            ACTION_DISMISS_LOCK_OVERLAY -> {
                mainHandler.post { removeLockOverlay() }
                return START_STICKY
            }
        }

        val session = cryptoStore.getSessionState()
        cachedSession = session
        if (!session.isRestrictedActive) {
            teardownAndStop()
            return START_NOT_STICKY
        }

        val notification = buildNotification(session.activeProfileName, session.sessionExpiresAtMs)
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        }

        mainHandler.post {
            prebuildLockOverlayView()
            attachStatusBarShield()
        }
        startWatchdogLoop()
        startAutoExpireLoop()

        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        watchdogJob?.cancel()
        timerJob?.cancel()
        mainHandler.post {
            removeStatusBarShield()
            removeLockOverlay()
        }
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun teardownAndStop() {
        watchdogJob?.cancel()
        timerJob?.cancel()
        cachedSession = RestrictedSessionState(isRestrictedActive = false)
        mainHandler.post {
            removeStatusBarShield()
            removeLockOverlay()
        }
        runCatching { stopForeground(STOP_FOREGROUND_REMOVE) }
        stopSelf()
    }

    private fun seedKnownLabels() {
        labelCache["com.android.settings"] = "Pengaturan Sistem"
        labelCache["com.google.android.settings.intelligence"] = "Pengaturan Sistem"
        labelCache["com.android.permissioncontroller"] = "Izin Sistem"
        labelCache["com.google.android.permissioncontroller"] = "Izin Sistem"
        labelCache["com.android.vending"] = "Google Play Store"
        labelCache["com.android.packageinstaller"] = "Pemasang Paket"
        labelCache["com.google.android.packageinstaller"] = "Pemasang Paket"
        labelCache["com.google.android.googlequicksearchbox"] = "Google Assistant"
        labelCache["com.google.android.apps.googleassistant"] = "Google Assistant"
        labelCache["com.android.documentsui"] = "Pengelola File"
        labelCache["com.google.android.documentsui"] = "Pengelola File"
    }

    // --- Layer 2: Status Bar Shield ---

    @SuppressLint("ClickableViewAccessibility")
    private fun attachStatusBarShield() {
        if (statusBarShieldView != null) return
        if (!Settings.canDrawOverlays(this)) return

        val statusBarHeight = resolveStatusBarHeightPx()
        val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            statusBarHeight + dpToPx(8),
            overlayType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 0
            y = 0
        }

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.TRANSPARENT)
            setOnTouchListener { _, event ->
                event.action == MotionEvent.ACTION_DOWN ||
                    event.action == MotionEvent.ACTION_MOVE ||
                    event.action == MotionEvent.ACTION_UP
            }
        }
        val indicatorStrip = View(this).apply {
            setBackgroundColor(Color.parseColor("#CCF59E0B"))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dpToPx(3)
            )
        }
        container.addView(indicatorStrip)

        runCatching {
            windowManager.addView(container, params)
            statusBarShieldView = container
        }
    }

    private fun removeStatusBarShield() {
        statusBarShieldView?.let { view ->
            runCatching { windowManager.removeView(view) }
            statusBarShieldView = null
        }
    }

    // --- Layer 3: High-Speed UsageStatsManager Watchdog (80ms) ---

    private fun startWatchdogLoop() {
        watchdogJob?.cancel()
        currentForegroundPackage = packageName
        lastEvictionLaunchTimeMs = 0L

        watchdogJob = serviceScope.launch {
            val usageStatsManager =
                getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager ?: return@launch

            var hasUsagePerm = PermissionHelper.hasUsageStatsPermission(applicationContext)
            var tickCounter = 0

            while (isActive) {
                val session = cachedSession
                if (!session.isRestrictedActive) {
                    teardownAndStop()
                    break
                }

                // Refresh permission & persisted session periodically (~every 1.6s)
                tickCounter++
                if (tickCounter % 20 == 0) {
                    hasUsagePerm = PermissionHelper.hasUsageStatsPermission(applicationContext)
                    val refreshed = cryptoStore.getSessionState()
                    cachedSession = refreshed
                    if (!refreshed.isRestrictedActive) {
                        teardownAndStop()
                        break
                    }
                }

                if (hasUsagePerm) {
                    val fgPkg = detectForegroundPackageReliably(usageStatsManager)
                    if (!fgPkg.isNullOrBlank()) {
                        val isAllowed = fgPkg == packageName ||
                            fgPkg in session.allowedPackages

                        if (!isAllowed) {
                            if (System.currentTimeMillis() >= suppressBlockingUntilMs) {
                                handleUnauthorizedPackageFast(fgPkg)
                            }
                        } else if (fgPkg == packageName && isLockOverlayAttached) {
                            mainHandler.postAtFrontOfQueue { removeLockOverlay() }
                        }
                    }
                }

                delay(WATCHDOG_INTERVAL_MS)
            }
        }
    }

    /**
     * Queries a rolling 4-second UsageEvents window every 80ms so delayed OS event flushes
     * are NEVER skipped, AND filters out transient system UI packages (like com.android.systemui
     * when Notification Shade collapses) INSIDE the loop so Quick Settings can never mask
     * com.android.settings!
     */
    private fun detectForegroundPackageReliably(usageStatsManager: UsageStatsManager): String? {
        val now = System.currentTimeMillis()
        val events = runCatching {
            usageStatsManager.queryEvents(now - 4_000L, now)
        }.getOrNull() ?: return currentForegroundPackage

        val event = UsageEvents.Event()
        var latestPkg: String? = null
        var latestTime = 0L

        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            val pkg = event.packageName ?: continue
            // Never let notification shade / keyboard events overwrite or mask the actual foreground app
            if (isTransientSystemPackage(pkg)) continue

            val isForegroundEvent =
                event.eventType == UsageEvents.Event.ACTIVITY_RESUMED ||
                    @Suppress("DEPRECATION")
                    (event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND) ||
                    (event.eventType == UsageEvents.Event.USER_INTERACTION &&
                        isHighRiskSettingsPackage(pkg))

            if (isForegroundEvent && event.timeStamp >= latestTime) {
                latestTime = event.timeStamp
                latestPkg = pkg
            }
        }

        if (!latestPkg.isNullOrBlank()) {
            currentForegroundPackage = latestPkg
        }
        return currentForegroundPackage
    }

    private fun isHighRiskSettingsPackage(pkg: String): Boolean {
        return pkg in InstalledAppsProvider.WATCHDOG_ALWAYS_BLOCKED_UNLESS_WHITELISTED ||
            pkg.contains("settings", ignoreCase = true) ||
            pkg.contains("permissioncontroller", ignoreCase = true)
    }

    private fun isTransientSystemPackage(pkg: String): Boolean {
        if (isHighRiskSettingsPackage(pkg)) return false
        return pkg == "android" ||
            pkg == "com.android.systemui" ||
            pkg.contains("inputmethod", ignoreCase = true) ||
            pkg.contains("keyboard", ignoreCase = true)
    }

    /**
     * Dual instant-blocking strategy:
     *  1. Immediately launch VaultBlockedActivity (a real Activity that CANNOT be hidden by
     *     com.android.settings's Android 12+ HIDE_NON_SYSTEM_OVERLAY_WINDOWS flag!), re-enforcing
     *     every 350ms if the blocked app remains in foreground.
     *  2. Also show pre-warmed TYPE_APPLICATION_OVERLAY on non-Settings apps for 0ms visual lock.
     *  3. Resolve unknown app labels and write audit logs asynchronously on Dispatchers.IO.
     */
    private fun handleUnauthorizedPackageFast(blockedPackage: String) {
        val now = System.currentTimeMillis()
        val cachedLabel = labelCache[blockedPackage]
        val immediateLabel = cachedLabel ?: if (blockedPackage.contains("settings", ignoreCase = true)) {
            "Pengaturan Sistem"
        } else {
            "Aplikasi Tidak Diizinkan"
        }

        val shouldLaunchActivity = now - lastEvictionLaunchTimeMs >= EVICTION_THROTTLE_MS
        if (shouldLaunchActivity) {
            lastEvictionLaunchTimeMs = now
            launchBlockedEvictionActivity(immediateLabel)
        }

        // For non-Settings apps (which don't hide overlays), also attach instant overlay backup
        if (!isHighRiskSettingsPackage(blockedPackage)) {
            mainHandler.postAtFrontOfQueue {
                showFullScreenLockOverlay(immediateLabel)
            }
        }

        // Resolve label (if uncached) & write audit log asynchronously on IO thread
        val shouldLog = blockedPackage != lastBlockedPackage || now - lastBlockedLogTimeMs > 4_000L
        if (cachedLabel == null || shouldLog) {
            if (shouldLog) {
                lastBlockedPackage = blockedPackage
                lastBlockedLogTimeMs = now
            }
            serviceScope.launch(Dispatchers.IO) {
                val resolvedLabel = cachedLabel ?: InstalledAppsProvider.getAppLabel(
                    applicationContext,
                    blockedPackage
                ).also { labelCache[blockedPackage] = it }

                if (cachedLabel == null) {
                    mainHandler.post { updateLockOverlayLabel(resolvedLabel) }
                }

                if (shouldLog) {
                    runCatching {
                        VaultDatabase.getInstance(applicationContext).vaultDao().insertLog(
                            SecurityLogEntity(
                                eventType = SecurityEventType.BLOCKED_APP,
                                title = "Akses $resolvedLabel Diblokir",
                                detail = "Watchdog mencegah pembukaan paket tidak terdaftar ($blockedPackage).",
                                packageName = blockedPackage,
                                timestamp = now
                            )
                        )
                    }
                    VaultServiceBus.emit(VaultServiceEvent.AppBlocked(blockedPackage, resolvedLabel))
                }
            }
        }
    }

    private fun launchBlockedEvictionActivity(blockedAppLabel: String) {
        val intent = Intent(this, VaultBlockedActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or
                    Intent.FLAG_ACTIVITY_NO_ANIMATION
            )
            putExtra(VaultBlockedActivity.EXTRA_BLOCKED_LABEL, blockedAppLabel)
        }
        runCatching { startActivity(intent) }
    }

    private fun prebuildLockOverlayView() {
        if (lockOverlayView != null) return

        val root = object : LinearLayout(this) {
            override fun dispatchKeyEvent(event: KeyEvent): Boolean {
                if (event.keyCode == KeyEvent.KEYCODE_BACK) {
                    return true
                }
                return super.dispatchKeyEvent(event)
            }
        }.apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            isFocusable = true
            isFocusableInTouchMode = true
            setBackgroundColor(Color.parseColor("#F50B1120"))
            setPadding(dpToPx(28), dpToPx(48), dpToPx(28), dpToPx(48))
        }

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dpToPx(24), dpToPx(28), dpToPx(24), dpToPx(28))
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#1E293B"))
                cornerRadius = dpToPx(24).toFloat()
                setStroke(dpToPx(1), Color.parseColor("#F59E0B"))
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        val badge = TextView(this).apply {
            text = "VAULTMODE WATCHDOG"
            setTextColor(Color.parseColor("#F59E0B"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            setTypeface(Typeface.DEFAULT_BOLD)
            letterSpacing = 0.12f
        }

        val title = TextView(this).apply {
            text = getString(R.string.overlay_blocked_title)
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 24f)
            setTypeface(Typeface.DEFAULT_BOLD)
            gravity = Gravity.CENTER
            setPadding(0, dpToPx(12), 0, dpToPx(8))
        }

        val subtitle = TextView(this).apply {
            text = getString(R.string.overlay_blocked_subtitle)
            setTextColor(Color.parseColor("#CBD5E1"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dpToPx(24))
        }
        lockOverlaySubtitleView = subtitle

        val returnBtn = TextView(this).apply {
            text = getString(R.string.overlay_return_launcher)
            setTextColor(Color.parseColor("#0B1120"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            setTypeface(Typeface.DEFAULT_BOLD)
            gravity = Gravity.CENTER
            setPadding(dpToPx(20), dpToPx(14), dpToPx(20), dpToPx(14))
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#10B981"))
                cornerRadius = dpToPx(14).toFloat()
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            setOnClickListener {
                suppressBlockingUntilMs = System.currentTimeMillis() + 350L
                currentForegroundPackage = packageName
                bringVaultLauncherToFront(openUnlock = false)
                mainHandler.postDelayed({ removeLockOverlay() }, 140L)
            }
        }

        val unlockBtn = TextView(this).apply {
            text = getString(R.string.overlay_unlock_owner)
            setTextColor(Color.parseColor("#E2E8F0"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setTypeface(Typeface.DEFAULT_BOLD)
            gravity = Gravity.CENTER
            setPadding(dpToPx(20), dpToPx(14), dpToPx(20), dpToPx(14))
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#0F172A"))
                cornerRadius = dpToPx(14).toFloat()
                setStroke(dpToPx(1), Color.parseColor("#334155"))
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dpToPx(12)
            }
            setOnClickListener {
                suppressBlockingUntilMs = System.currentTimeMillis() + 450L
                currentForegroundPackage = packageName
                bringVaultLauncherToFront(openUnlock = true)
                mainHandler.postDelayed({ removeLockOverlay() }, 140L)
            }
        }

        card.addView(badge)
        card.addView(title)
        card.addView(subtitle)
        card.addView(returnBtn)
        card.addView(unlockBtn)
        root.addView(card)

        lockOverlayView = root
    }

    private fun updateLockOverlayLabel(blockedAppLabel: String) {
        lockOverlaySubtitleView?.text =
            "\"$blockedAppLabel\" tidak termasuk dalam daftar aplikasi yang diizinkan pemilik perangkat."
    }

    private fun showFullScreenLockOverlay(blockedAppLabel: String) {
        updateLockOverlayLabel(blockedAppLabel)
        if (isLockOverlayAttached) return

        if (!Settings.canDrawOverlays(this)) return

        prebuildLockOverlayView()
        val view = lockOverlayView ?: return
        updateLockOverlayLabel(blockedAppLabel)

        val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            overlayType,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.CENTER
            windowAnimations = 0
        }

        runCatching {
            windowManager.addView(view, params)
            isLockOverlayAttached = true
            view.requestFocus()
        }
    }

    private fun removeLockOverlay() {
        if (!isLockOverlayAttached) return
        lockOverlayView?.let { view ->
            runCatching { windowManager.removeViewImmediate(view) }
        }
        isLockOverlayAttached = false
    }

    private fun bringVaultLauncherToFront(openUnlock: Boolean) {
        if (openUnlock) {
            VaultServiceBus.emit(VaultServiceEvent.RequestOwnerUnlock)
        }
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_NO_ANIMATION
            )
            putExtra(EXTRA_OPEN_UNLOCK, openUnlock)
        }
        runCatching { startActivity(intent) }
    }

    // --- Anti-Lockout Auto-Expire Timer ---

    private fun startAutoExpireLoop() {
        timerJob?.cancel()
        timerJob = serviceScope.launch {
            while (isActive) {
                val session = cachedSession
                if (!session.isRestrictedActive) {
                    teardownAndStop()
                    break
                }

                if (session.sessionExpiresAtMs > 0L) {
                    val remaining = session.sessionExpiresAtMs - System.currentTimeMillis()
                    if (remaining <= 0L) {
                        cryptoStore.deactivateRestrictedSession()
                        cachedSession = RestrictedSessionState(isRestrictedActive = false)
                        runCatching {
                            VaultDatabase.getInstance(applicationContext).vaultDao().insertLog(
                                SecurityLogEntity(
                                    eventType = SecurityEventType.AUTO_EXPIRED,
                                    title = "Mode Terbatas Berakhir Otomatis",
                                    detail = "Batas waktu profil \"${session.activeProfileName}\" telah tercapai (Anti-Lockout)."
                                )
                            )
                        }
                        VaultServiceBus.emit(VaultServiceEvent.SessionAutoExpired)
                        teardownAndStop()
                        break
                    } else {
                        runCatching {
                            notificationManager.notify(
                                NOTIFICATION_ID,
                                buildNotification(session.activeProfileName, session.sessionExpiresAtMs)
                            )
                        }
                    }
                }
                delay(15_000L)
            }
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.notification_channel_desc)
                setShowBadge(false)
            }
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(profileName: String, expiresAtMs: Long): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val contentText = if (expiresAtMs > 0L) {
            val remainingMin = ((expiresAtMs - System.currentTimeMillis()).coerceAtLeast(0L) / 60_000L) + 1
            "Profil $profileName • Otomatis berakhir dlm ~$remainingMin mnt"
        } else {
            "Profil $profileName • Tanpa batas waktu"
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_vault_shield)
            .setColor(Color.parseColor("#F59E0B"))
            .setContentTitle(getString(R.string.notification_active_title))
            .setContentText(contentText)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setContentIntent(pendingIntent)
            .build()
    }

    @SuppressLint("InternalInsetResource", "DiscouragedApi")
    private fun resolveStatusBarHeightPx(): Int {
        val resId = resources.getIdentifier("status_bar_height", "dimen", "android")
        return if (resId > 0) resources.getDimensionPixelSize(resId) else dpToPx(32)
    }

    private fun dpToPx(dp: Int): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            dp.toFloat(),
            resources.displayMetrics
        ).toInt()
    }

    companion object {
        private const val CHANNEL_ID = "vaultmode_shield_channel"
        private const val NOTIFICATION_ID = 4091
        private const val WATCHDOG_INTERVAL_MS = 80L
        private const val EVICTION_THROTTLE_MS = 350L

        const val ACTION_START = "com.example.action.START_WATCHDOG"
        const val ACTION_STOP = "com.example.action.STOP_WATCHDOG"
        const val ACTION_DISMISS_LOCK_OVERLAY = "com.example.action.DISMISS_LOCK_OVERLAY"
        const val EXTRA_OPEN_UNLOCK = "extra_open_unlock"

        fun start(context: Context) {
            val intent = Intent(context, VaultWatchdogService::class.java).apply {
                action = ACTION_START
            }
            runCatching {
                ContextCompat.startForegroundService(context, intent)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, VaultWatchdogService::class.java).apply {
                action = ACTION_STOP
            }
            runCatching {
                context.startService(intent)
            }
        }
    }
}
