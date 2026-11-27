package com.snapvault.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsDialog(
    initialGeminiKey: String,
    initialTmdbKey: String,
    initialAutoScanEnabled: Boolean,
    initialAutoScanIntervalMinutes: Long,
    onDismiss: () -> Unit,
    onSave: (String, String, Boolean, Long) -> Unit
) {
    var geminiKey by remember { mutableStateOf(initialGeminiKey) }
    var tmdbKey by remember { mutableStateOf(initialTmdbKey) }
    var autoScanEnabled by remember { mutableStateOf(initialAutoScanEnabled) }
    var intervalMinutes by remember { mutableLongStateOf(initialAutoScanIntervalMinutes) }

    val intervalOptions = listOf(15L to "15m", 60L to "1h", 360L to "6h")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Settings") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Keys are stored locally on your device. You can also set them in local.properties before building.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = geminiKey,
                    onValueChange = { geminiKey = it },
                    label = { Text("Google Gemini API Key") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation()
                )
                OutlinedTextField(
                    value = tmdbKey,
                    onValueChange = { tmdbKey = it },
                    label = { Text("TMDb v3 API Key") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation()
                )

                HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Background Auto-Scan",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Silently sort new screenshots via WorkManager when online & battery isn't low.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = autoScanEnabled,
                        onCheckedChange = { autoScanEnabled = it }
                    )
                }

                if (autoScanEnabled) {
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        intervalOptions.forEachIndexed { index, (mins, label) ->
                            SegmentedButton(
                                selected = intervalMinutes == mins,
                                onClick = { intervalMinutes = mins },
                                shape = SegmentedButtonDefaults.itemShape(index, intervalOptions.size)
                            ) {
                                Text(label)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(geminiKey, tmdbKey, autoScanEnabled, intervalMinutes)
                onDismiss()
            }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
