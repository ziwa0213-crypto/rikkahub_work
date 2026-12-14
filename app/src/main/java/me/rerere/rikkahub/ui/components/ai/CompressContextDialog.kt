package me.rerere.rikkahub.ui.components.ai

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import me.rerere.hugeicons.HugeIcons
import me.rerere.hugeicons.stroke.Add01
import me.rerere.hugeicons.stroke.Remove01
import me.rerere.rikkahub.R
import java.text.NumberFormat
import kotlin.math.roundToInt

@Composable
fun CompressContextDialog(
    onDismiss: () -> Unit,
    onConfirm: (additionalPrompt: String, targetTokens: Int, keepRecentMessages: Int) -> Unit,
    autoCompressThreshold: Float? = null,
    onAutoCompressThresholdChange: ((Float) -> Unit)? = null,
    estimatedMaxTokens: Int? = null,
    initialTargetTokens: Int = 2000,
    initialKeepRecentMessages: Int = 32,
) {
    var additionalPrompt by remember { mutableStateOf("") }
    val selectedTokens = initialTargetTokens
    var keepRecentText by remember {
        mutableStateOf(initialKeepRecentMessages.coerceAtLeast(0).toString())
    }
    val keepRecentMessages = keepRecentText.toIntOrNull() ?: 0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.chat_page_compress_context_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(stringResource(R.string.chat_page_compress_context_desc))

                if (autoCompressThreshold != null && onAutoCompressThresholdChange != null) {
                    var threshold by remember(autoCompressThreshold) {
                        mutableFloatStateOf(autoCompressThreshold)
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                stringResource(R.string.group_compress_threshold_label),
                                style = MaterialTheme.typography.labelMedium,
                            )
                            Text("${(threshold * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium)
                        }
                        Slider(
                            value = threshold,
                            onValueChange = { threshold = it },
                            valueRange = 0.30f..0.95f,
                            steps = 12,
                            onValueChangeFinished = { onAutoCompressThresholdChange(threshold) },
                        )
                        if (estimatedMaxTokens != null) {
                            Text(
                                stringResource(
                                    R.string.group_compress_threshold_hint,
                                    NumberFormat.getIntegerInstance().format((estimatedMaxTokens * threshold).toLong()),
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    HorizontalDivider()
                }

                OutlinedTextField(
                    value = additionalPrompt,
                    onValueChange = { additionalPrompt = it },
                    label = { Text(stringResource(R.string.chat_page_compress_additional_prompt)) },
                    placeholder = { Text(stringResource(R.string.chat_page_compress_additional_prompt_hint)) },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 4,
                )

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(R.string.chat_page_compress_keep_recent),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FilledTonalIconButton(
                            onClick = { keepRecentText = (keepRecentMessages - 1).toString() },
                            enabled = keepRecentMessages > 0,
                        ) {
                            Icon(HugeIcons.Remove01, contentDescription = stringResource(R.string.compress_context_decrease))
                        }
                        BasicTextField(
                            value = keepRecentText,
                            onValueChange = { input ->
                                val digits = input.filter { it.isDigit() }.take(4)
                                keepRecentText = digits.trimStart('0').ifEmpty { digits.take(1) }
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            textStyle = MaterialTheme.typography.titleMediumEmphasized.copy(
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .padding(horizontal = 4.dp)
                                .width(56.dp)
                                .background(
                                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                    shape = RoundedCornerShape(12.dp),
                                )
                                .padding(vertical = 8.dp),
                        )
                        FilledTonalIconButton(
                            onClick = { keepRecentText = (keepRecentMessages + 1).toString() },
                        ) {
                            Icon(HugeIcons.Add01, contentDescription = stringResource(R.string.compress_context_increase))
                        }
                    }
                    Text(
                        text = stringResource(R.string.chat_page_compress_keep_recent_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onConfirm(additionalPrompt, selectedTokens, keepRecentMessages)
                onDismiss()
            }) {
                Text(stringResource(R.string.confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}
