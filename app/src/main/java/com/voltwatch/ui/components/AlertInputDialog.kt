package com.voltwatch.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.voltwatch.ui.theme.VoltSurface

/**
 * Dialog for setting the custom battery alert threshold.
 * Validates input to ensure it's between 1 and 100.
 */
@Composable
fun AlertInputDialog(
    currentTarget: Int,
    onDismiss: () -> Unit,
    onSetAlert: (Int) -> Unit,
    onClearAlert: () -> Unit
) {
    var inputText by remember {
        mutableStateOf(if (currentTarget > 0) currentTarget.toString() else "")
    }
    var isError by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = VoltSurface,
            tonalElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .background(VoltSurface)
                    .padding(24.dp)
            ) {
                Text(
                    text = "⚡ Set Battery Alert",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "You'll be notified when battery reaches this exact percentage.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(20.dp))

                OutlinedTextField(
                    value = inputText,
                    onValueChange = { value ->
                        // Only allow digits, max 3 characters
                        if (value.length <= 3 && value.all { it.isDigit() }) {
                            inputText = value
                            isError = false
                        }
                    },
                    label = { Text("Target Percentage") },
                    placeholder = { Text("e.g. 80") },
                    suffix = { Text("%") },
                    isError = isError,
                    supportingText = if (isError) {
                        { Text(errorMessage) }
                    } else null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        cursorColor = MaterialTheme.colorScheme.primary,
                        focusedLabelColor = MaterialTheme.colorScheme.primary
                    )
                )

                Spacer(modifier = Modifier.height(24.dp))

                Row(modifier = Modifier.fillMaxWidth()) {
                    if (currentTarget > 0) {
                        OutlinedButton(
                            onClick = {
                                onClearAlert()
                                onDismiss()
                            },
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Clear")
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                    }

                    Button(
                        onClick = {
                            val value = inputText.toIntOrNull()
                            when {
                                value == null || inputText.isBlank() -> {
                                    isError = true
                                    errorMessage = "Please enter a number"
                                }
                                value < 1 || value > 100 -> {
                                    isError = true
                                    errorMessage = "Must be between 1 and 100"
                                }
                                else -> {
                                    onSetAlert(value)
                                    onDismiss()
                                }
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Set Alert")
                    }
                }
            }
        }
    }
}
