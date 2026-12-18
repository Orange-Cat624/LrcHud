// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Orange-Cat624

package io.github.orangecat624.lrchud.ui.overlay

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.orangecat624.lrchud.overlay.OverlayService
import io.github.orangecat624.lrchud.overlay.OverlaySettings
import io.github.orangecat624.lrchud.ui.navigation.LrcBottomBar
import io.github.orangecat624.lrchud.ui.navigation.LrcMainTab
import io.github.orangecat624.lrchud.ui.navigation.switchLrcTab
import io.github.orangecat624.lrchud.ui.preview.LrcBackdrop
import io.github.orangecat624.lrchud.ui.theme.LocalLrcHudPalette
import io.github.orangecat624.lrchud.ui.theme.ThemeMode
import io.github.orangecat624.lrchud.ui.theme.ThemeSettings
import java.util.Locale
import kotlin.math.roundToInt

private data class TextColorPreset(val name: String, val color: Color)

private val TextColorPresets = listOf(
    TextColorPreset("白色", Color(0xFFFFFFFF)),
    TextColorPreset("暖白", Color(0xFFFFF3DD)),
    TextColorPreset("浅紫", Color(0xFFD9C2FF)),
    TextColorPreset("淡紫", Color(0xFFBFA0F0)),
    TextColorPreset("橘色", Color(0xFFFFB173)),
    TextColorPreset("琥珀黄", Color(0xFFFFD166)),
    TextColorPreset("粉色", Color(0xFFFF9FB8)),
    TextColorPreset("天蓝", Color(0xFFA9D7FF)),
)

private val FontFamilyOptions = listOf(
    "sans-serif" to "默认",
    "serif" to "衬线",
    "monospace" to "等宽",
    "sans-serif-light" to "细体",
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OverlaySettingsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val palette = LocalLrcHudPalette.current
    val themeSettings = remember(context) { ThemeSettings.get(context) }
    var maxFontSizeSp by remember { mutableStateOf(OverlaySettings.fontSizeSp(context)) }
    var fontFamily by remember { mutableStateOf(OverlaySettings.fontFamily(context)) }
    var textColor by remember { mutableStateOf(OverlaySettings.textColor(context)) }
    var textAlpha by remember { mutableStateOf(OverlaySettings.textAlpha(context)) }
    var backgroundAlpha by remember { mutableStateOf(OverlaySettings.backgroundAlpha(context)) }
    var borderWidthDp by remember { mutableStateOf(OverlaySettings.borderWidthDp(context)) }
    var panelWidthFraction by remember { mutableStateOf(OverlaySettings.panelWidthFraction(context)) }
    var panelHeightFraction by remember { mutableStateOf(OverlaySettings.panelHeightFraction(context)) }
    var clickThrough by remember { mutableStateOf(OverlaySettings.isClickThrough(context)) }

    Box(modifier = Modifier.fillMaxSize()) {
        LrcBackdrop(palette, Modifier.matchParentSize())
        Scaffold(
            modifier = modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            bottomBar = {
                LrcBottomBar(
                    selected = LrcMainTab.SETTINGS,
                    onSelect = { tab -> context.switchLrcTab(LrcMainTab.SETTINGS, tab) },
                )
            },
            topBar = {
                TopAppBar(
                    title = { Text("悬浮字幕设置") },
                    navigationIcon = {
                        TextButton(
                            onClick = onBack,
                            colors = ButtonDefaults.textButtonColors(contentColor = palette.text),
                        ) {
                            Text("返回")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent,
                        scrolledContainerColor = Color.Transparent,
                        titleContentColor = palette.headline,
                        navigationIconContentColor = palette.text,
                    ),
                )
            },
        ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                "调整会应用到悬浮字幕。悬浮字幕正在运行时，打开本页会暂时让它不接收触摸，关闭本页后恢复。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                "悬浮窗里上下滑动歌词可以查看前后句；停下约 3 秒会自动回到当前字幕。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            SectionTitle("应用外观")
            Text(
                "「自动」按照系统时间在七段 24 小时色带间变化：凌晨深蓝、清晨粉紫、白天暖杏、傍晚霞粉、夜晚星紫。手动选择后以手动为准，主界面的太阳 / 月亮按钮也会切换到这里。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ThemeMode.values().forEach { option ->
                    FilterChip(
                        selected = themeSettings.mode == option,
                        onClick = { themeSettings.select(option) },
                        label = { Text(option.label) },
                    )
                }
            }

            SectionTitle("文字")
            SettingSlider(
                label = "最大字号",
                valueText = "${maxFontSizeSp.roundToInt()} sp",
                value = maxFontSizeSp,
                range = OverlaySettings.MIN_FONT_SIZE_SP..OverlaySettings.MAX_FONT_SIZE_SP,
                onValueChange = { maxFontSizeSp = it.roundToInt().toFloat() },
                onValueChangeFinished = {
                    OverlaySettings.setFontSizeSp(context, maxFontSizeSp)
                },
            )
            Text(
                "最大字号是上限；当前字幕放不下时会自动缩小，保证整句完整显示。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Text("字体", style = MaterialTheme.typography.titleSmall)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FontFamilyOptions.forEach { (family, label) ->
                    FilterChip(
                        selected = fontFamily == family,
                        onClick = {
                            fontFamily = family
                            OverlaySettings.setFontFamily(context, family)
                        },
                        label = { Text(label) },
                    )
                }
            }

            Text("颜色", style = MaterialTheme.typography.titleSmall)
            ColorPresetGrid(
                selectedColor = textColor,
                onSelect = { preset ->
                    textColor = preset.color.toArgb()
                    OverlaySettings.setTextColor(context, textColor)
                },
            )
            SettingSlider(
                label = "文字透明度",
                valueText = "${(textAlpha * 100f).roundToInt()}%",
                value = textAlpha,
                range = OverlaySettings.MIN_TEXT_ALPHA..OverlaySettings.MAX_TEXT_ALPHA,
                onValueChange = { textAlpha = (it * 100f).roundToInt() / 100f },
                onValueChangeFinished = {
                    OverlaySettings.setTextAlpha(context, textAlpha)
                },
            )

            HorizontalDivider()

            SectionTitle("背景")
            SettingSlider(
                label = "背景透明度",
                valueText = "${(backgroundAlpha * 100f).roundToInt()}%",
                value = backgroundAlpha,
                range = OverlaySettings.MIN_BACKGROUND_ALPHA..OverlaySettings.MAX_BACKGROUND_ALPHA,
                onValueChange = { backgroundAlpha = (it * 100f).roundToInt() / 100f },
                onValueChangeFinished = {
                    OverlaySettings.setBackgroundAlpha(context, backgroundAlpha)
                },
            )
            Text(
                "背景为半透明紫色渐变，会透出下层内容；边框粗细可以单独调整。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            SettingSlider(
                label = "边框粗细",
                valueText = String.format(Locale.US, "%.1f dp", borderWidthDp),
                value = borderWidthDp,
                range = OverlaySettings.MIN_BORDER_WIDTH_DP..OverlaySettings.MAX_BORDER_WIDTH_DP,
                onValueChange = { borderWidthDp = (it * 2f).roundToInt() / 2f },
                onValueChangeFinished = {
                    OverlaySettings.setBorderWidthDp(context, borderWidthDp)
                },
            )

            HorizontalDivider()

            SectionTitle("窗口")
            SettingSlider(
                label = "窗口宽度",
                valueText = "${(panelWidthFraction * 100f).roundToInt()}%",
                value = panelWidthFraction,
                range = OverlaySettings.MIN_PANEL_WIDTH_FRACTION..OverlaySettings.MAX_PANEL_WIDTH_FRACTION,
                onValueChange = { panelWidthFraction = (it * 100f).roundToInt() / 100f },
                onValueChangeFinished = {
                    OverlaySettings.setPanelWidthFraction(context, panelWidthFraction)
                },
            )
            SettingSlider(
                label = "窗口高度",
                valueText = "${(panelHeightFraction * 100f).roundToInt()}%",
                value = panelHeightFraction,
                range = OverlaySettings.MIN_PANEL_HEIGHT_FRACTION..OverlaySettings.MAX_PANEL_HEIGHT_FRACTION,
                onValueChange = { panelHeightFraction = (it * 100f).roundToInt() / 100f },
                onValueChangeFinished = {
                    OverlaySettings.setPanelHeightFraction(context, panelHeightFraction)
                },
            )
            Text(
                "也可以直接在悬浮窗顶部拖动橘色短条移动位置，拖动右下角斜纹调整大小。窗口会根据屏幕大小和方向自动保持在屏幕内。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(
                onClick = {
                    panelWidthFraction = OverlaySettings.DEFAULT_PANEL_WIDTH_FRACTION
                    panelHeightFraction = OverlaySettings.DEFAULT_PANEL_HEIGHT_FRACTION
                    OverlayService.resetPanelLayout(context)
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("重置位置和大小")
            }

            HorizontalDivider()

            SectionTitle("操作")
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("点击穿透", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "开启后悬浮字幕只显示、不接收触摸，适合边看边操作其他应用；这时无法拖动或调整窗口。需要调整时先关闭它。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = clickThrough,
                    onCheckedChange = { checked ->
                        clickThrough = checked
                        OverlaySettings.setClickThrough(context, checked)
                    },
                )
            }
            Spacer(Modifier.height(24.dp))
        }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.secondary),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun SettingSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, style = MaterialTheme.typography.titleSmall)
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            onValueChangeFinished = onValueChangeFinished,
            valueRange = range,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun ColorPresetGrid(
    selectedColor: Int,
    onSelect: (TextColorPreset) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        TextColorPresets.chunked(4).forEach { rowPresets ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                rowPresets.forEach { preset ->
                    val isSelected = selectedColor == preset.color.toArgb()
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .clickable { onSelect(preset) }
                            .border(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.secondary
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                },
                                shape = CircleShape,
                            )
                            .padding(5.dp)
                            .clip(CircleShape)
                            .background(preset.color)
                            .semantics {
                                contentDescription = preset.name
                                selected = isSelected
                            },
                    )
                }
            }
        }
    }
}
