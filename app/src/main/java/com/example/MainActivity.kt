package com.example

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.example.data.local.AppDatabase
import com.example.data.repository.PaisaRepository
import com.example.reminder.DailyReminderScheduler
import com.example.security.AppLockManager
import com.example.settings.PaisaPreferencesManager
import com.example.ui.PaisaApp
import com.example.ui.screens.AppLockScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.PaisaViewModel
import com.example.ui.viewmodel.PaisaViewModelFactory
import com.example.widget.PaisaWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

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

    private var isAppLocked by mutableStateOf(false)
    private var biometricErrorMessage by mutableStateOf<String?>(null)
    private var lastBackgroundedAt: Long = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = androidx.activity.SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = androidx.activity.SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        // Lock immediately on cold launch from fast prefs check (zero Binder IPC stall during first frame)
        isAppLocked = appLockManager.isLockEnabledFast()

        setContent {
            MyApplicationTheme {
                val lockConfig by appLockManager.config.collectAsStateWithLifecycle()

                if (isAppLocked && lockConfig.isLockEnabled) {
                    AppLockScreen(
                        config = lockConfig,
                        appLockManager = appLockManager,
                        biometricErrorMessage = biometricErrorMessage,
                        onUnlockSuccess = {
                            biometricErrorMessage = null
                            isAppLocked = false
                        },
                        onRequestBiometricPrompt = {
                            triggerDeviceAuth(hasPinFallback = lockConfig.hasPinConfigured)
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

        // Defer non-urgent startup Binder IPCs (biometrics, alarms, home widgets) until strictly
        // after the first Compose frame commits so SurfaceSyncGroup never hits its 1000ms timeout.
        window.decorView.post {
            lifecycleScope.launch(Dispatchers.IO) {
                delay(350L)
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

    private fun triggerDeviceAuth(hasPinFallback: Boolean) {
        biometricErrorMessage = null
        // Allow Device PIN/Pattern fallback when no custom App PIN is set (or when biometric hardware isn't enrolled)
        val allowDeviceCredential = !hasPinFallback || !appLockManager.canAuthenticateBiometricOnly()
        appLockManager.showBiometricPrompt(
            activity = this,
            title = "Unlock Paisa",
            subtitle = "Authenticate to access your private ledger",
            allowDeviceCredentialFallback = allowDeviceCredential,
            onSuccess = {
                biometricErrorMessage = null
                isAppLocked = false
            },
            onCancelOrUsePin = {
                // Keep lock screen visible so user can enter PIN or retry
            },
            onError = { message ->
                biometricErrorMessage = message
            }
        )
    }
}
