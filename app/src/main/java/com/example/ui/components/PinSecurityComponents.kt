package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Pin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.security.BiometricAvailability
import com.example.ui.theme.LocalBrandTokens
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusDangerContainer

@Composable
fun PinKeypadAndDots(
    pinValue: String,
    expectedLength: Int,
    errorMessage: String? = null,
    onPinChange: (String) -> Unit,
    onPinComplete: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalBrandTokens.current

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.testTag("pin_dots_indicator")
        ) {
            repeat(expectedLength.coerceIn(4, 6)) { idx ->
                val filled = idx < pinValue.length
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(if (filled) tokens.primaryBrand else Color.Transparent)
                        .border(
                            width = 2.dp,
                            color = if (filled) tokens.primaryBrand else tokens.cardBorder,
                            shape = CircleShape
                        )
                )
            }
        }

        if (!errorMessage.isNullOrBlank()) {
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
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }

        val rows = listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9"),
            listOf("CLR", "0", "DEL")
        )

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            rows.forEach { row ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    row.forEach { key ->
                        when (key) {
                            "CLR" -> {
                                Surface(
                                    color = tokens.subtleSurface,
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(CircleShape)
                                        .clickable { onPinChange("") }
                                        .testTag("pin_key_clear")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "Clear",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = tokens.mutedText,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                            "DEL" -> {
                                Surface(
                                    color = tokens.subtleSurface,
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(CircleShape)
                                        .clickable {
                                            if (pinValue.isNotEmpty()) {
                                                onPinChange(pinValue.dropLast(1))
                                            }
                                        }
                                        .testTag("pin_key_backspace")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                            contentDescription = "Delete digit",
                                            tint = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                            else -> {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    shape = CircleShape,
                                    tonalElevation = 1.dp,
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(CircleShape)
                                        .clickable {
                                            if (pinValue.length < expectedLength) {
                                                val next = pinValue + key
                                                onPinChange(next)
                                                if (next.length == expectedLength) {
                                                    onPinComplete(next)
                                                }
                                            }
                                        }
                                        .testTag("pin_key_$key")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = key,
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SetupAppPinDialog(
    initialRequireOnLogin: Boolean = false,
    onDismiss: () -> Unit,
    onSavePin: (pin: String, enableAppLock: Boolean, enableLoginSecurity: Boolean) -> Unit
) {
    val tokens = LocalBrandTokens.current
    var selectedLength by remember { mutableIntStateOf(4) }
    var firstPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var isConfirmStep by remember { mutableStateOf(false) }
    var enableAppLock by remember { mutableStateOf(true) }
    var enableLoginSecurity by remember { mutableStateOf(initialRequireOnLogin) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Pin, contentDescription = null, tint = tokens.primaryBrand)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isConfirmStep) "Confirm Your PIN" else "Set Optional App PIN",
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .testTag("pin_setup_dialog"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (isConfirmStep) {
                        "Re-enter your $selectedLength-digit PIN to confirm."
                    } else {
                        "Optional: create a 4 or 6-digit PIN to log in or unlock ReplyPilot alongside biometrics."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.mutedText,
                    textAlign = TextAlign.Center
                )

                if (!isConfirmStep) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(4, 6).forEach { len ->
                            FilterChip(
                                selected = selectedLength == len,
                                onClick = {
                                    selectedLength = len
                                    firstPin = ""
                                    confirmPin = ""
                                    errorMsg = null
                                },
                                label = { Text("$len-Digit PIN") },
                                modifier = Modifier.testTag("pin_setup_length_$len")
                            )
                        }
                    }
                }

                PinKeypadAndDots(
                    pinValue = if (isConfirmStep) confirmPin else firstPin,
                    expectedLength = selectedLength,
                    errorMessage = errorMsg,
                    onPinChange = { next ->
                        errorMsg = null
                        if (isConfirmStep) confirmPin = next else firstPin = next
                    },
                    onPinComplete = { entered ->
                        if (!isConfirmStep) {
                            firstPin = entered
                            confirmPin = ""
                            isConfirmStep = true
                        } else {
                            if (entered == firstPin) {
                                onSavePin(entered, enableAppLock, enableLoginSecurity)
                            } else {
                                errorMsg = "PINs did not match. Please try again."
                                confirmPin = ""
                            }
                        }
                    }
                )

                Surface(
                    color = tokens.subtleSurface,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Enable App Lock on Launch", style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                            Switch(checked = enableAppLock, onCheckedChange = { enableAppLock = it })
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Require PIN / Biometrics at Login", style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                            Switch(checked = enableLoginSecurity, onCheckedChange = { enableLoginSecurity = it })
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (isConfirmStep) {
                Button(
                    onClick = {
                        if (confirmPin.length == selectedLength && confirmPin == firstPin) {
                            onSavePin(confirmPin, enableAppLock, enableLoginSecurity)
                        } else {
                            errorMsg = "Enter and confirm the same $selectedLength-digit PIN."
                        }
                    },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("pin_setup_submit_button")
                ) {
                    Text("Save PIN")
                }
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (isConfirmStep) {
                    TextButton(
                        onClick = {
                            isConfirmStep = false
                            confirmPin = ""
                            firstPin = ""
                            errorMsg = null
                        },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text("Back")
                    }
                }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text("Cancel")
                }
            }
        }
    )
}

@Composable
fun PinOrBiometricPromptDialog(
    title: String,
    subtitle: String,
    pinEnabled: Boolean,
    expectedPinLength: Int,
    biometricAvailability: BiometricAvailability,
    errorMessage: String?,
    onVerifyPin: (String) -> Unit,
    onUseBiometrics: () -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalBrandTokens.current
    var enteredPin by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .testTag("pin_prompt_dialog"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.mutedText,
                    textAlign = TextAlign.Center
                )
                if (pinEnabled) {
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
                    Text(errorMessage, color = StatusDanger, style = MaterialTheme.typography.bodySmall)
                }

                if (biometricAvailability == BiometricAvailability.READY) {
                    OutlinedButton(
                        onClick = onUseBiometrics,
                        shape = CircleShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("pin_dialog_use_biometrics_button")
                    ) {
                        Icon(Icons.Rounded.Fingerprint, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Use Fingerprint / Face ID")
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) {
                Text("Cancel")
            }
        }
    )
}
