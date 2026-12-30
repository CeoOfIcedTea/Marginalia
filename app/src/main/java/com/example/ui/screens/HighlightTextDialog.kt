package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AnnotationPalettes
import com.example.data.model.TextHighlight
import com.example.ui.components.dismissKeyboardOnTapOutside
import com.example.ui.components.glassDialogContainerColor
import com.example.ui.components.glassSurface
import com.example.ui.i18n.LocalAppStrings

@Composable
fun HighlightTextDialog(
    pageText: String,
    existingHighlights: List<TextHighlight>,
    defaultColorArgb: Long,
    defaultOpacity: Float = 0.42f,
    onAddHighlight: (snippet: String, colorArgb: Long, opacity: Float) -> Unit,
    onRemoveHighlight: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val strings = LocalAppStrings.current
    val isAr = strings.language.isRtl
    val initialClip = remember {
        val clip = clipboard.getText()?.text?.trim().orEmpty()
        if (clip.length in 2..220 && pageText.contains(clip, ignoreCase = true)) clip else ""
    }
    var snippetInput by remember { mutableStateOf(initialClip) }
    var selectedColor by remember { mutableLongStateOf(defaultColorArgb) }
    var selectedOpacity by remember { mutableFloatStateOf(defaultOpacity.coerceIn(0.10f, 1f)) }
    var showCustomColorPicker by remember { mutableStateOf(false) }

    val quickSentences = remember(pageText) {
        pageText
            .split(Regex("(?<=[.!?\\n])\\s+"))
            .map { it.trim() }
            .filter { it.length in 10..180 }
            .take(8)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = glassDialogContainerColor(),
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurface,
        title = { Text(strings.highlightDialogTitle) },
        text = {
            Column(
                modifier = Modifier.dismissKeyboardOnTapOutside(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (isAr) "انسخ أي عبارة من الصفحة والصقها هنا، أو اختر مقطعاً من الأسفل لتظليله."
                    else "Long-press page text to select & copy, paste below, or tap a passage to highlight.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = snippetInput,
                    onValueChange = { snippetInput = it },
                    placeholder = {
                        Text(
                            if (isAr) "الصق العبارة أو اكتبها هنا…" else "Paste or enter phrase…",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth().testTag("highlight_input_field")
                )

                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.markupColor,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(end = 4.dp)
                    )
                    CustomColorTriggerButton(
                        selectedArgb = selectedColor,
                        presetColors = AnnotationPalettes.highlighterColors,
                        ringColor = MaterialTheme.colorScheme.primary,
                        contentDescription = if (isAr) "اختيار لون تظليل مخصّص" else "Pick custom highlight color",
                        testTag = "highlight_custom_color_button",
                        size = 26.dp,
                        onClick = { showCustomColorPicker = true }
                    )
                    AnnotationPalettes.highlighterColors.forEach { argb ->
                        val selected = argb == selectedColor
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .clickable { selectedColor = argb }
                                .padding(4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(Color(argb))
                                    .border(
                                        width = if (selected) 2.5.dp else 1.dp,
                                        color = if (selected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                                        shape = CircleShape
                                    )
                            )
                        }
                    }
                }

                OpacitySliderRow(
                    label = strings.colorPickerOpacity,
                    value = selectedOpacity,
                    valueRange = 0.10f..1f,
                    onValueChange = { selectedOpacity = it },
                    tint = MaterialTheme.colorScheme.onSurface,
                    accentColor = MaterialTheme.colorScheme.primary,
                    sliderTag = "highlight_opacity_slider"
                )

                if (quickSentences.isNotEmpty()) {
                    Text(
                        text = if (isAr) "مقاطع بارزة من هذه الصفحة" else "Quick passages on this page",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 150.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(quickSentences) { sentence ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .glassSurface(
                                        shape = RoundedCornerShape(12.dp),
                                        elevation = 2.dp,
                                        topAlpha = 0.76f,
                                        bottomAlpha = 0.58f
                                    )
                                    .clickable { snippetInput = sentence }
                            ) {
                                Text(
                                    text = sentence,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }

                if (existingHighlights.isNotEmpty()) {
                    HorizontalDivider()
                    Text(
                        text = if (isAr) "المقاطع المظلّلة هنا (${existingHighlights.size})"
                        else "Highlights on this page (${existingHighlights.size})",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 120.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(existingHighlights, key = { it.id }) { hl ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(hl.colorArgb).copy(alpha = hl.opacity.coerceIn(0.10f, 1f)))
                                    .padding(start = 10.dp, end = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = hl.textSnippet,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = { onRemoveHighlight(hl.id) }) {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = if (isAr) "إزالة التظليل" else "Remove highlight",
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = snippetInput.trim()
                    if (trimmed.isNotEmpty()) {
                        onAddHighlight(trimmed, selectedColor, selectedOpacity)
                        onDismiss()
                    }
                },
                enabled = snippetInput.isNotBlank(),
                modifier = Modifier.testTag("highlight_save_button")
            ) {
                Text(strings.highlightDialogApply)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.actionClose)
            }
        }
    )

    if (showCustomColorPicker) {
        CustomColorPickerDialog(
            title = if (isAr) "لون تظليل مخصّص" else "Custom Highlight Color",
            initialColorArgb = selectedColor,
            onColorSelected = { selectedColor = it },
            onDismiss = { showCustomColorPicker = false }
        )
    }
}
