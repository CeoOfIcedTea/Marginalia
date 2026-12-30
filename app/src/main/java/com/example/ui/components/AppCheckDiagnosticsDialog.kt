package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ai.AppCheckProbeResult
import com.example.ai.applyCustomDebugToken
import com.example.ai.getAppSigningFingerprints
import com.example.ai.getCurrentAppCheckMode
import com.example.ai.getOrCreateSideloadDebugToken
import com.example.ai.getSavedCustomDebugToken
import com.example.ai.probeAppCheckToken
import com.example.ai.resetToDefaultAppCheck
import com.example.ui.i18n.LocalAppStrings
import kotlinx.coroutines.launch

@Composable
fun AppCheckDiagnosticsDialog(
    onDismiss: () -> Unit,
    onTokenUpdated: () -> Unit = {}
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val fingerprints = remember(context) { getAppSigningFingerprints(context) }
    val suggestedToken = remember(context) { getOrCreateSideloadDebugToken(context) }
    var activeMode by remember { mutableStateOf(getCurrentAppCheckMode()) }
    var tokenInput by remember { mutableStateOf(getSavedCustomDebugToken(context) ?: suggestedToken) }
    var statusNotice by remember { mutableStateOf<String?>(null) }
    var probeResult by remember { mutableStateOf<AppCheckProbeResult?>(null) }
    var isTestingToken by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        isTestingToken = true
        probeResult = probeAppCheckToken(forceRefresh = false)
        isTestingToken = false
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = MaterialTheme.colorScheme.onSurface,
        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
        focusedLabelColor = MaterialTheme.colorScheme.primary,
        unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
        cursorColor = MaterialTheme.colorScheme.primary,
        focusedBorderColor = MaterialTheme.colorScheme.primary,
        unfocusedBorderColor = MaterialTheme.colorScheme.outline
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = glassDialogContainerColor(),
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurface,
        icon = {
            Icon(
                imageVector = Icons.Rounded.VerifiedUser,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = strings.diagTitle,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "${strings.diagModeLabel}: ${activeMode.label}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Package: ${context.packageName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "SHA-256: ${fingerprints.sha256}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(fingerprints.sha256))
                                    statusNotice = "Copied APK SHA-256 fingerprint."
                                }
                            ) {
                                Icon(
                                    Icons.Rounded.ContentCopy,
                                    contentDescription = "Copy SHA-256",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        Text(
                            text = "SHA-1: ${fingerprints.sha1}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                val currentProbe = probeResult
                if (currentProbe != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (currentProbe.success) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        } else {
                            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (isTestingToken) "Testing App Check token…" else currentProbe.detail,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (currentProbe.success) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onErrorContainer
                            },
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                Text(
                    text = "Standalone APKs installed outside Google Play often fail device attestation. You can test the active token or enter a registered Firebase App Check debug token for this device below:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = tokenInput,
                    onValueChange = { tokenInput = it },
                    label = { Text(strings.diagTokenPreviewLabel) },
                    singleLine = true,
                    colors = fieldColors,
                    trailingIcon = {
                        IconButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(tokenInput))
                                statusNotice = strings.readerCopiedText
                            }
                        ) {
                            Icon(
                                Icons.Rounded.ContentCopy,
                                contentDescription = strings.actionCopy,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            applyCustomDebugToken(context, tokenInput)
                            activeMode = getCurrentAppCheckMode()
                            statusNotice = strings.diagRefreshing
                            scope.launch {
                                isTestingToken = true
                                probeResult = probeAppCheckToken(forceRefresh = true)
                                isTestingToken = false
                                onTokenUpdated()
                            }
                        },
                        enabled = tokenInput.isNotBlank() && !isTestingToken,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(strings.actionApply, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            resetToDefaultAppCheck(context)
                            activeMode = getCurrentAppCheckMode()
                            statusNotice = "${strings.actionReset}: ${activeMode.label}"
                            scope.launch {
                                isTestingToken = true
                                probeResult = probeAppCheckToken(forceRefresh = true)
                                isTestingToken = false
                                onTokenUpdated()
                            }
                        },
                        enabled = !isTestingToken,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("reCAPTCHA", maxLines = 1)
                    }
                }

                OutlinedButton(
                    onClick = {
                        scope.launch {
                            isTestingToken = true
                            probeResult = probeAppCheckToken(forceRefresh = true)
                            isTestingToken = false
                        }
                    },
                    enabled = !isTestingToken,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (isTestingToken) strings.diagRefreshing else strings.diagRefreshToken)
                }

                if (statusNotice != null) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = statusNotice.orEmpty(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.diagClose)
            }
        }
    )
}
