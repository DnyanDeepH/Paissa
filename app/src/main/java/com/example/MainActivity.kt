package com.example

import android.os.Build
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.example.data.local.AppDatabase
import com.example.data.repository.PaisaRepository
import com.example.reminder.DailyReminderScheduler
import com.example.security.AppLockManager
import com.example.settings.PaisaPreferencesManager
import com.example.ui.PaisaApp
import com.example.ui.components.HeroFlightMode
import com.example.ui.components.LaunchHeroAnchorState
import com.example.ui.components.LocalLaunchHeroAnchor
import com.example.ui.components.PaisaLaunchHeroOverlay
import com.example.ui.screens.AppLockScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.PaisaViewModel
import com.example.ui.viewmodel.PaisaViewModelFactory
import com.example.util.BrandIconCache
import com.example.widget.PaisaWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

private enum class HeroOverlayStage {
    COLD_LAUNCH,
    UNLOCK_TO_TOP_BAR,
    NONE
}

class MainActivity : FragmentActivity() {

    private val database by lazy { AppDatabase.getDatabase(this) }
    private val repository by lazy {
        PaisaRepository(
            accountDao = database.accountDao(),
            transactionDao = database.transactionDao(),
            budgetDao = database.budgetDao(),
            recurringEntryDao = database.recurringEntryDao(),
            deletedTransactionDao = database.deletedTransactionDao()
        )
    }
    private val viewModel by viewModels<PaisaViewModel> {
        PaisaViewModelFactory(repository, applicationContext)
    }
    private val appLockManager by lazy { AppLockManager(this) }
    private val preferencesManager by lazy { PaisaPreferencesManager.getInstance(this) }

    private var isFirstFrameCommitted by mutableStateOf(false)
    private var heroStage by mutableStateOf(HeroOverlayStage.COLD_LAUNCH)
    private var heroRunId by mutableIntStateOf(0)
    private var isSplashDismissed by mutableStateOf(Build.VERSION.SDK_INT < Build.VERSION_CODES.S)
    private var measuredSplashEmblemPx by mutableStateOf<Float?>(null)
    private var measuredSplashCenterInWindow by mutableStateOf<Offset?>(null)
    private var lockEmblemCenterInRoot: Offset? = null
    private var lockEmblemSizePx: Float? = null
    private var unlockStartCenter by mutableStateOf<Offset?>(null)
    private var unlockStartSizePx by mutableStateOf<Float?>(null)
    private var isAppLocked by mutableStateOf(false)
    private var biometricErrorMessage by mutableStateOf<String?>(null)
    private var lastBackgroundedAt: Long = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            splashScreen.setOnExitAnimationListener { splashScreenView ->
                val iconView = splashScreenView.iconView
                if (iconView != null && iconView.width > 0) {
                    val renderedWidth = iconView.width * iconView.scaleX
                    val renderedHeight = iconView.height * iconView.scaleY
                    // ic_splash_paisa_round.png is 864x864 with a centered 276x276 circular emblem
                    measuredSplashEmblemPx = renderedWidth * (276f / 864f)
                    val loc = IntArray(2)
                    iconView.getLocationInWindow(loc)
                    measuredSplashCenterInWindow = Offset(
                        x = loc[0] + renderedWidth * 0.5f,
                        y = loc[1] + renderedHeight * 0.5f
                    )
                }
                isSplashDismissed = true
                splashScreenView.remove()
            }
        }
        enableEdgeToEdge(
            statusBarStyle = androidx.activity.SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = androidx.activity.SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        setContent {
            MyApplicationTheme {
                val launchHeroAnchor = remember { LaunchHeroAnchorState() }
                val activeHeroAnchor = if (heroStage != HeroOverlayStage.NONE) launchHeroAnchor else null

                val handleUnlockSuccess = {
                    biometricErrorMessage = null
                    launchHeroAnchor.targetCenterInRoot = null
                    launchHeroAnchor.targetSizePx = 0f
                    launchHeroAnchor.overlayCoversEmblem = true
                    unlockStartCenter = lockEmblemCenterInRoot
                    unlockStartSizePx = lockEmblemSizePx
                    heroRunId += 1
                    heroStage = HeroOverlayStage.UNLOCK_TO_TOP_BAR
                    isAppLocked = false
                }

                LaunchedEffect(Unit) {
                    // Let Frame 1 (just PaisaLaunchHeroOverlay) commit immediately so
                    // SurfaceSyncGroup(wmsSync-VRI[MainActivity]#0) and VRI[MainActivity]#1
                    // finish well under 1000ms without blocking on Room or SharedPreferences.
                    withFrameNanos { }
                    withFrameNanos { }
                    val locked = withContext(Dispatchers.IO) {
                        val fastLockConfig = appLockManager.loadFastConfig()
                        AppDatabase.getDatabase(applicationContext)
                        preferencesManager.getSettingsBlocking()
                        val density = resources.displayMetrics.density
                        val topBarIconPx = (48f * density).roundToInt().coerceAtLeast(64)
                        BrandIconCache.loadSampled(
                            context = applicationContext,
                            resId = R.drawable.paisa_app_icon_1795088252077,
                            targetPx = topBarIconPx
                        )
                        fastLockConfig.isLockEnabled
                    }
                    // Spread VM creation onto its own frame before mounting PaisaApp so
                    // no single Choreographer frame stalls SurfaceSyncGroup(wmsSync-VRI[MainActivity]#2).
                    if (!locked) {
                        viewModel
                        withFrameNanos { }
                    }
                    isAppLocked = locked
                    isFirstFrameCommitted = true
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    if (isFirstFrameCommitted) {
                        val lockConfig by appLockManager.config.collectAsStateWithLifecycle()

                        CompositionLocalProvider(LocalLaunchHeroAnchor provides activeHeroAnchor) {
                            if (isAppLocked && lockConfig.isLockEnabled) {
                                AppLockScreen(
                                    config = lockConfig,
                                    appLockManager = appLockManager,
                                    biometricErrorMessage = biometricErrorMessage,
                                    allowAutoBiometricPrompt = heroStage == HeroOverlayStage.NONE,
                                    onEmblemPositioned = { center, sizePx ->
                                        lockEmblemCenterInRoot = center
                                        lockEmblemSizePx = sizePx
                                    },
                                    onUnlockSuccess = handleUnlockSuccess,
                                    onRequestBiometricPrompt = {
                                        triggerDeviceAuth(
                                            hasPinFallback = lockConfig.hasPinConfigured,
                                            onUnlocked = handleUnlockSuccess
                                        )
                                    }
                                )
                            } else {
                                PaisaApp(
                                    viewModel = viewModel,
                                    appLockManager = appLockManager,
                                    lockConfig = lockConfig,
                                    onLockNow = {
                                        if (appLockManager.config.value.isLockEnabled) {
                                            biometricErrorMessage = null
                                            heroStage = HeroOverlayStage.NONE
                                            launchHeroAnchor.overlayCoversEmblem = false
                                            isAppLocked = true
                                        }
                                    },
                                    onSecurityChanged = {
                                        PaisaWidgetProvider.updateAllWidgets(applicationContext)
                                    }
                                )
                            }
                        }
                    }

                    if (heroStage != HeroOverlayStage.NONE) {
                        val currentMode = when {
                            heroStage == HeroOverlayStage.UNLOCK_TO_TOP_BAR -> HeroFlightMode.UNLOCK_TO_TOP_BAR
                            isAppLocked -> HeroFlightMode.COLD_LAUNCH_TO_LOCK_SCREEN
                            else -> HeroFlightMode.COLD_LAUNCH_TO_TOP_BAR
                        }
                        val startSizePx = if (heroStage == HeroOverlayStage.UNLOCK_TO_TOP_BAR) {
                            unlockStartSizePx
                        } else {
                            measuredSplashEmblemPx
                        }
                        val startCenter = if (heroStage == HeroOverlayStage.UNLOCK_TO_TOP_BAR) {
                            unlockStartCenter
                        } else {
                            measuredSplashCenterInWindow
                        }
                        key(heroRunId) {
                            PaisaLaunchHeroOverlay(
                                heroAnchor = launchHeroAnchor,
                                isContentReady = isFirstFrameCommitted,
                                isSplashDismissed = if (heroStage == HeroOverlayStage.UNLOCK_TO_TOP_BAR) true else isSplashDismissed,
                                measuredStartSizePx = startSizePx,
                                measuredStartCenter = startCenter,
                                flightMode = currentMode,
                                onFinished = { heroStage = HeroOverlayStage.NONE }
                            )
                        }
                    }
                }
            }
        }

        // Defer non-urgent startup Binder IPCs (biometrics, alarms, home widgets) well past
        // initial frame sync and launch animation so every flight frame stays buttery smooth.
        window.decorView.post {
            lifecycleScope.launch(Dispatchers.IO) {
                delay(1300L)
                appLockManager.refreshCapabilities()
                val currentSettings = preferencesManager.getSettingsBlocking()
                if (currentSettings.dailyReminderEnabled) {
                    DailyReminderScheduler.ensureNotificationChannel(applicationContext)
                    DailyReminderScheduler.scheduleDailyReminder(
                        context = applicationContext,
                        hour = currentSettings.dailyReminderHour,
                        minute = currentSettings.dailyReminderMinute
                    )
                }
                delay(250L)
                PaisaWidgetProvider.updateAllWidgets(applicationContext)
            }
        }
    }

    override fun onStart() {
        super.onStart()
        val resumedFromBackground = lastBackgroundedAt > 0L
        if (resumedFromBackground) {
            if (appLockManager.isLockEnabledFast()) {
                val awayDuration = System.currentTimeMillis() - lastBackgroundedAt
                val delayMs = preferencesManager.settings.value.autoLockDelaySeconds.coerceAtLeast(0) * 1000L
                if (awayDuration >= delayMs) {
                    biometricErrorMessage = null
                    heroStage = HeroOverlayStage.NONE
                    isAppLocked = true
                }
            }
        }
        lastBackgroundedAt = 0L
        if (resumedFromBackground) {
            lifecycleScope.launch(Dispatchers.IO) {
                appLockManager.refreshCapabilities()
                PaisaWidgetProvider.updateAllWidgets(applicationContext)
            }
        }
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) {
            lastBackgroundedAt = System.currentTimeMillis()
        }
    }

    private fun triggerDeviceAuth(
        hasPinFallback: Boolean,
        onUnlocked: () -> Unit
    ) {
        biometricErrorMessage = null
        // Allow Device PIN/Pattern fallback when no custom App PIN is set (or when biometric hardware isn't enrolled)
        val allowDeviceCredential = !hasPinFallback || !appLockManager.canAuthenticateBiometricOnly()
        appLockManager.showBiometricPrompt(
            activity = this,
            title = "Unlock Paisa",
            subtitle = "Authenticate to access your private ledger",
            allowDeviceCredentialFallback = allowDeviceCredential,
            onSuccess = onUnlocked,
            onCancelOrUsePin = {
                // Keep lock screen visible so user can enter PIN or retry
            },
            onError = { message ->
                biometricErrorMessage = message
            }
        )
    }
}
