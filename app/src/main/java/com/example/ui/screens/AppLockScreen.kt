package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.security.AppLockConfig
import com.example.security.AppLockManager
import com.example.security.PinVerifyResult
import com.example.ui.components.FrostedGlassButton
import com.example.ui.components.LocalLaunchHeroAnchor
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun AppLockScreen(
    config: AppLockConfig,
    appLockManager: AppLockManager,
    onUnlockSuccess: () -> Unit,
    onRequestBiometricPrompt: () -> Unit,
    biometricErrorMessage: String? = null,
    allowAutoBiometricPrompt: Boolean = true,
    onEmblemPositioned: (centerInRoot: Offset, sizePx: Float) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    var enteredPin by remember { mutableStateOf("") }
    var errorMessage by remember(biometricErrorMessage) { mutableStateOf(biometricErrorMessage) }
    var lockoutSeconds by remember { mutableIntStateOf(appLockManager.getRemainingLockoutSeconds()) }

    val shakeOffset = remember { Animatable(0f) }
    val coroutineScope = rememberCoroutineScope()
    val heroAnchor = LocalLaunchHeroAnchor.current

    // Auto-trigger biometric / device lock prompt once the launch hero has landed cleanly
    LaunchedEffect(config.isBiometricEnabled, allowAutoBiometricPrompt) {
        if (config.isBiometricEnabled && allowAutoBiometricPrompt) {
            delay(60L)
            onRequestBiometricPrompt()
        }
    }

    // Countdown timer when temporarily locked out after repeated failed PIN attempts
    LaunchedEffect(lockoutSeconds) {
        if (lockoutSeconds > 0) {
            delay(1000L)
            lockoutSeconds = appLockManager.getRemainingLockoutSeconds()
            if (lockoutSeconds == 0) {
                errorMessage = null
            }
        }
    }

    fun triggerShake() {
        coroutineScope.launch {
            listOf(-16f, 16f, -12f, 12f, -6f, 6f, 0f).forEach { target ->
                shakeOffset.animateTo(target, animationSpec = tween(durationMillis = 42))
            }
        }
    }

    fun handleDigit(digit: String) {
        if (lockoutSeconds > 0 || enteredPin.length >= AppLockManager.PIN_LENGTH) return
        errorMessage = null
        val updated = enteredPin + digit
        enteredPin = updated

        if (updated.length == AppLockManager.PIN_LENGTH) {
            when (appLockManager.verifyPin(updated)) {
                PinVerifyResult.SUCCESS -> {
                    enteredPin = ""
                    onUnlockSuccess()
                }
                PinVerifyResult.INVALID -> {
                    enteredPin = ""
                    errorMessage = "Incorrect PIN. Try again."
                    triggerShake()
                }
                PinVerifyResult.LOCKED_OUT -> {
                    enteredPin = ""
                    lockoutSeconds = appLockManager.getRemainingLockoutSeconds().coerceAtLeast(1)
                    errorMessage = "Too many attempts. Wait ${lockoutSeconds}s."
                    triggerShake()
                }
            }
        }
    }

    fun handleBackspace() {
        if (enteredPin.isNotEmpty()) {
            enteredPin = enteredPin.dropLast(1)
            errorMessage = null
        }
    }

    val canvasBg = Color(0xFF0B0F17)
    val skyPrimary = Color(0xFF0284C7)
    val skyAccent = Color(0xFF38BDF8)
    val mutedText = Color(0xFF94A3B8)
    val dangerHighlight = Color(0xFFFF8A80)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0F1828),
                        canvasBg,
                        canvasBg
                    )
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("app_lock_screen"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 420.dp)
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Brand & Lock Status Header
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = 18.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .onGloballyPositioned { coords ->
                            val pos = coords.positionInRoot()
                            val sz = coords.size
                            if (sz.width > 0 && sz.height > 0) {
                                val center = Offset(
                                    x = pos.x + sz.width * 0.5f,
                                    y = pos.y + sz.height * 0.5f
                                )
                                val sizePx = sz.width.toFloat()
                                onEmblemPositioned(center, sizePx)
                                if (heroAnchor != null) {
                                    heroAnchor.targetCenterInRoot = center
                                    heroAnchor.targetSizePx = sizePx
                                }
                            }
                        }
                        .graphicsLayer {
                            alpha = if (heroAnchor?.overlayCoversEmblem == true) 0f else 1f
                        }
                        .clip(CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_paisa_hero_emblem),
                        contentDescription = "Paisa",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = skyAccent,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Paisa Locked",
                        style = MaterialTheme.typography.headlineSmall.copy(fontSize = 22.sp),
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = when {
                        config.hasPinConfigured && config.isBiometricEnabled ->
                            "Enter your 4-digit PIN or verify with biometrics"
                        config.hasPinConfigured ->
                            "Enter your 4-digit PIN to view your ledger"
                        else ->
                            "Verify with fingerprint or device PIN to unlock"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = mutedText,
                    textAlign = TextAlign.Center
                )

                if (config.hasPinConfigured) {
                    Spacer(modifier = Modifier.height(26.dp))

                    // Animated 4-dot PIN indicator
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .offset { IntOffset(shakeOffset.value.roundToInt(), 0) }
                            .testTag("pin_dots_row")
                    ) {
                        repeat(AppLockManager.PIN_LENGTH) { index ->
                            val filled = index < enteredPin.length
                            val dotColor by animateColorAsState(
                                targetValue = when {
                                    errorMessage != null -> dangerHighlight
                                    filled -> skyAccent
                                    else -> Color(0xFF1E293B)
                                },
                                animationSpec = tween(140),
                                label = "pin_dot_color"
                            )
                            Box(
                                modifier = Modifier
                                    .size(if (filled) 15.dp else 14.dp)
                                    .clip(CircleShape)
                                    .background(dotColor)
                                    .border(
                                        width = 1.2.dp,
                                        color = if (filled) skyAccent else Color.White.copy(alpha = 0.22f),
                                        shape = CircleShape
                                    )
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                val statusText = when {
                    lockoutSeconds > 0 -> "Locked temporarily. Try again in ${lockoutSeconds}s"
                    !errorMessage.isNullOrBlank() -> errorMessage
                    else -> null
                }
                if (statusText != null) {
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = dangerHighlight,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.testTag("lock_error_text")
                    )
                } else {
                    Spacer(modifier = Modifier.height(18.dp))
                }
            }

            // Center/Bottom Authentication Controls
            if (config.hasPinConfigured) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    val rows = listOf(
                        listOf("1", "2", "3"),
                        listOf("4", "5", "6"),
                        listOf("7", "8", "9")
                    )
                    rows.forEach { rowDigits ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(22.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            rowDigits.forEach { digit ->
                                LockKeypadDigitButton(
                                    digit = digit,
                                    enabled = lockoutSeconds == 0,
                                    onClick = { handleDigit(digit) }
                                )
                            }
                        }
                    }

                    // Bottom Keypad Row: Biometric | 0 | Backspace
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(22.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (config.isBiometricEnabled) {
                            Surface(
                                shape = CircleShape,
                                color = skyPrimary.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, skyAccent.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .size(68.dp)
                                    .clip(CircleShape)
                                    .clickable { onRequestBiometricPrompt() }
                                    .testTag("lock_biometric_key")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Fingerprint,
                                        contentDescription = "Unlock with Biometrics",
                                        tint = skyAccent,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                            }
                        } else {
                            Spacer(modifier = Modifier.size(68.dp))
                        }

                        LockKeypadDigitButton(
                            digit = "0",
                            enabled = lockoutSeconds == 0,
                            onClick = { handleDigit("0") }
                        )

                        Surface(
                            shape = CircleShape,
                            color = Color(0xFF131923),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
                            modifier = Modifier
                                .size(68.dp)
                                .clip(CircleShape)
                                .clickable(enabled = enteredPin.isNotEmpty()) { handleBackspace() }
                                .testTag("lock_backspace_key")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Backspace,
                                    contentDescription = "Delete Digit",
                                    tint = if (enteredPin.isNotEmpty()) Color.White else mutedText.copy(alpha = 0.45f),
                                    modifier = Modifier.size(23.dp)
                                )
                            }
                        }
                    }

                    if (config.isBiometricEnabled) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Tap fingerprint icon to unlock with device security",
                            style = MaterialTheme.typography.labelSmall,
                            color = mutedText.copy(alpha = 0.8f)
                        )
                    }
                }
            } else {
                // Device Biometric / System PIN Only Unlock View
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(
                        shape = CircleShape,
                        color = skyPrimary.copy(alpha = 0.14f),
                        border = BorderStroke(1.2.dp, skyAccent.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .size(86.dp)
                            .clip(CircleShape)
                            .clickable { onRequestBiometricPrompt() }
                            .testTag("unlock_biometric_circle_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Fingerprint,
                                contentDescription = "Unlock Paisa",
                                tint = skyAccent,
                                modifier = Modifier.size(44.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    FrostedGlassButton(
                        onClick = onRequestBiometricPrompt,
                        accentColor = skyPrimary,
                        contentColor = Color.White,
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 0.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("unlock_device_auth_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Fingerprint,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Unlock with Biometrics / PIN",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LockKeypadDigitButton(
    digit: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = Color(0xFF131923),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
        modifier = Modifier
            .size(68.dp)
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .clickable(enabled = enabled, onClick = onClick)
            .testTag("lock_key_$digit")
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = digit,
                style = MaterialTheme.typography.headlineSmall.copy(fontSize = 24.sp),
                fontWeight = FontWeight.SemiBold,
                color = if (enabled) Color.White else Color(0xFF64748B)
            )
        }
    }
}
