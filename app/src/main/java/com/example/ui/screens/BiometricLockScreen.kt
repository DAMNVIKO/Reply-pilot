package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Pin
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.security.BiometricAvailability
import com.example.ui.components.BrandAuraBackground
import com.example.ui.components.BusinessAvatar
import com.example.ui.components.PinKeypadAndDots
import com.example.ui.components.ReplyPilotCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalBrandTokens
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusDangerContainer
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessContainer
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningContainer

@Composable
fun BiometricLockScreen(
    businessName: String?,
    logoUrl: String?,
    availability: BiometricAvailability,
    errorMessage: String?,
    pinEnabled: Boolean = false,
    expectedPinLength: Int = 4,
    onVerifyPin: (String) -> Unit = {},
    onUnlockClick: () -> Unit,
    onOpenDeviceSecuritySettings: () -> Unit = {},
    onSignOut: () -> Unit
) {
    val tokens = LocalBrandTokens.current
    var enteredPin by remember { mutableStateOf("") }
    var showPinPad by remember(pinEnabled, availability) {
        mutableStateOf(pinEnabled && availability != BiometricAvailability.READY)
    }

    LaunchedEffect(Unit) {
        if (availability == BiometricAvailability.READY && !showPinPad) {
            onUnlockClick()
        }
    }

    BrandAuraBackground(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp)
            .testTag("biometric_lock_screen"),
        contentAlignment = Alignment.Center
    ) {
        ReplyPilotCard(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            contentPadding = androidx.compose.foundation.layout.PaddingValues(24.dp),
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(tokens.charcoalSurface),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = "ReplyPilot locked",
                        tint = tokens.heroHighlight,
                        modifier = Modifier.size(32.dp)
                    )
                }

                if (!businessName.isNullOrBlank()) {
                    Surface(
                        color = tokens.subtleSurface,
                        shape = CircleShape
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            BusinessAvatar(businessName, logoUrl, sizeDp = 24)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(businessName, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }

                Text(
                    text = "ReplyPilot is Locked",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = if (pinEnabled) {
                        "Verify with biometrics or your optional $expectedPinLength-digit App PIN to continue."
                    } else {
                        "Verify with fingerprint, face unlock, or your phone PIN to view customer chats, orders, receipts, and financial records."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.mutedText,
                    textAlign = TextAlign.Center
                )

                StatusPill(
                    label = when {
                        availability == BiometricAvailability.READY && pinEnabled -> "Biometrics & PIN Ready"
                        pinEnabled -> "App PIN Ready"
                        else -> availability.label
                    },
                    containerColor = when {
                        availability == BiometricAvailability.READY || pinEnabled -> StatusSuccessContainer
                        availability == BiometricAvailability.NONE_ENROLLED -> StatusWarningContainer
                        else -> StatusDangerContainer
                    },
                    contentColor = when {
                        availability == BiometricAvailability.READY || pinEnabled -> StatusSuccess
                        availability == BiometricAvailability.NONE_ENROLLED -> StatusWarning
                        else -> StatusDanger
                    }
                )

                if (pinEnabled && showPinPad) {
                    Spacer(modifier = Modifier.height(4.dp))
                    PinKeypadAndDots(
                        pinValue = enteredPin,
                        expectedLength = expectedPinLength,
                        errorMessage = errorMessage,
                        onPinChange = { enteredPin = it },
                        onPinComplete = { pin ->
                            onVerifyPin(pin)
                            enteredPin = ""
                        }
                    )
                } else if (!errorMessage.isNullOrBlank()) {
                    Surface(
                        color = StatusDangerContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorMessage,
                            color = StatusDanger,
                            style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                if (availability == BiometricAvailability.READY || !pinEnabled) {
                    Button(
                        onClick = onUnlockClick,
                        shape = CircleShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 52.dp)
                            .testTag("biometric_unlock_button")
                    ) {
                        Icon(Icons.Rounded.Fingerprint, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Unlock with Biometrics")
                    }
                }

                if (pinEnabled) {
                    OutlinedButton(
                        onClick = { showPinPad = !showPinPad },
                        shape = CircleShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("biometric_toggle_pin_button")
                    ) {
                        Icon(Icons.Rounded.Pin, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (showPinPad) "Hide App PIN Keypad" else "Enter App PIN Instead")
                    }
                }

                if (availability == BiometricAvailability.NONE_ENROLLED && !pinEnabled) {
                    OutlinedButton(
                        onClick = onOpenDeviceSecuritySettings,
                        shape = CircleShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text("Open Phone Security Settings")
                    }
                }

                TextButton(
                    onClick = onSignOut,
                    modifier = Modifier.testTag("biometric_lock_signout_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(16.dp), tint = StatusDanger)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Sign Out", color = StatusDanger)
                }
            }
        }
    }
}
