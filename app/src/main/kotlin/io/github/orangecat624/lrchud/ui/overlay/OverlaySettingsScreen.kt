// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Orange-Cat624

package io.github.orangecat624.lrchud.ui.overlay

import android.annotation.SuppressLint
import android.graphics.Typeface
import android.view.Gravity
import android.widget.TextView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.github.orangecat624.lrchud.lrc.LrcLine
import io.github.orangecat624.lrchud.overlay.LyricOverlayView
import io.github.orangecat624.lrchud.overlay.OverlayFonts
import io.github.orangecat624.lrchud.overlay.OverlayGlassStyles
import io.github.orangecat624.lrchud.overlay.OverlayService
import io.github.orangecat624.lrchud.overlay.OverlaySettings
import io.github.orangecat624.lrchud.overlay.SubtitleColorChoice
import io.github.orangecat624.lrchud.overlay.SubtitleColors
import io.github.orangecat624.lrchud.ui.theme.LocalLrcHudPalette
import io.github.orangecat624.lrchud.ui.theme.ThemeSettings
import java.util.Locale
import kotlin.math.roundToInt

private val PreviewLyrics = listOf(
    LrcLine(0L, "窗外的雨声，慢慢落在这一句。"),
    LrcLine(4_000L, "灯光很轻，夜色也很轻。"),
    LrcLine(8_000L, "这一刻，让声音慢一点经过。"),
    LrcLine(12_000L, "下一句在远处，正缓缓走近。"),
    LrcLine(16_000L, "故事还很长，不必急着说完。"),
)
private const val PreviewCurrentLine = 2
private val PreviewGestures = object : LyricOverlayView.GestureListener {
    override fun onMoveStart() = Unit
    override fun onMoveBy(dx: Int, dy: Int) = Unit
    override fun onMoveEnd() = Unit
    override fun onResizeStart() = Unit
    override fun onResizeBy(dx: Int, dy: Int) = Unit
    override fun onResizeEnd() = Unit
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OverlaySettingsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val palette = LocalLrcHudPalette.current
    val themeSettings = remember(context) { ThemeSettings.get(context) }
    var maxFontSizeSp by remember { mutableStateOf(OverlaySettings.fontSizeSp(context)) }
    var fontFamily by remember { mutableStateOf(OverlaySettings.fontFamily(context)) }
    var textColor by remember { mutableStateOf(OverlaySettings.textColor(context)) }
    var textAlpha by remember { mutableStateOf(OverlaySettings.textAlpha(context)) }
    var backdropId by remember { mutableStateOf(OverlaySettings.backdropStyle(context)) }
    var backgroundAlpha by remember { mutableStateOf(OverlaySettings.backgroundAlpha(context)) }
    var borderWidthDp by remember { mutableStateOf(OverlaySettings.borderWidthDp(context)) }
    var panelWidthFraction by remember { mutableStateOf(OverlaySettings.panelWidthFraction(context)) }
    var panelHeightFraction by remember { mutableStateOf(OverlaySettings.panelHeightFraction(context)) }
    var clickThrough by remember { mutableStateOf(OverlaySettings.isClickThrough(context)) }
    fun reloadFromPreferences() {
        maxFontSizeSp = OverlaySettings.fontSizeSp(context)
        fontFamily = OverlaySettings.fontFamily(context)
        textColor = OverlaySettings.textColor(context)
        textAlpha = OverlaySettings.textAlpha(context)
        backdropId = OverlaySettings.backdropStyle(context)
        backgroundAlpha = OverlaySettings.backgroundAlpha(context)
        borderWidthDp = OverlaySettings.borderWidthDp(context)
        panelWidthFraction = OverlaySettings.panelWidthFraction(context)
        panelHeightFraction = OverlaySettings.panelHeightFraction(context)
        clickThrough = OverlaySettings.isClickThrough(context)
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            // The live overlay may have persisted a drag-resize while this
            // screen was stopped; do not let a stale slider revert it.
            if (event == Lifecycle.Event.ON_RESUME) reloadFromPreferences()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val selectedFont = OverlayFonts.byId(fontFamily)
    val selectedBackdrop = OverlayGlassStyles.byId(backdropId)

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            modifier = modifier.fillMaxSize(),
            containerColor = Color.Transparent,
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
                    "调整会即时应用到悬浮字幕。打开本页时悬浮窗会暂停接收触摸，离开后恢复。",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.muted,
                )

                OverlayLivePreview(
                    maxFontSizeSp = maxFontSizeSp,
                    fontFamily = fontFamily,
                    textColor = textColor,
                    textAlpha = textAlpha,
                    backgroundAlpha = backgroundAlpha,
                    borderWidthDp = borderWidthDp,
                    backdropId = backdropId,
                )

                SettingsDivider()

                SectionTitle("字形")
                Text("字体", style = MaterialTheme.typography.titleSmall)
                FontChoiceRow(
                    selectedId = fontFamily,
                    onSelect = { option ->
                        fontFamily = option.id
                        OverlaySettings.setFontFamily(context, option.id)
                    },
                )
                Text(
                    selectedFont.note,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.muted,
                )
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
                    color = palette.muted,
                )

                SettingsDivider()

                SectionTitle("颜色")
                SubtitleColorGroup(
                    title = "暖色 · 柔和耐看",
                    choices = SubtitleColors.warm,
                    selectedColor = textColor,
                    onSelect = { preset ->
                        textColor = preset.argb
                        OverlaySettings.setTextColor(context, textColor)
                    },
                )
                SubtitleColorGroup(
                    title = "冷色 · 清透安静",
                    choices = SubtitleColors.cool,
                    selectedColor = textColor,
                    onSelect = { preset ->
                        textColor = preset.argb
                        OverlaySettings.setTextColor(context, textColor)
                    },
                )
                Text(
                    "暖白、奶杏和低饱和的浅色更适合长时间观看。文字带一层轻微暗影，在较透的背景上也更清楚。",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.muted,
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

                SettingsDivider()

                SectionTitle("玻璃背景")
                Text("底色", style = MaterialTheme.typography.titleSmall)
                GlassToneChoiceRow(
                    selectedId = backdropId,
                    onSelect = { style ->
                        backdropId = style.id
                        OverlaySettings.setBackdropStyle(context, style.id)
                    },
                )
                Text(
                    selectedBackdrop.note,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.muted,
                )
                SettingSlider(
                    label = "背景浓度",
                    valueText = "${(backgroundAlpha * 100f).roundToInt()}%",
                    value = backgroundAlpha,
                    range = OverlaySettings.MIN_BACKGROUND_ALPHA..OverlaySettings.MAX_BACKGROUND_ALPHA,
                    onValueChange = { backgroundAlpha = (it * 100f).roundToInt() / 100f },
                    onValueChangeFinished = {
                        OverlaySettings.setBackgroundAlpha(context, backgroundAlpha)
                    },
                )
                Text(
                    "背景由多层半透明渐变、柔光和细颗粒叠成雾面，会透出下层内容。越浓越不透明；即使调低，也会保留一层薄雾来挡住下方文字的干扰。",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.muted,
                )
                SettingSlider(
                    label = "边缘描边",
                    valueText = String.format(Locale.US, "%.1f dp", borderWidthDp),
                    value = borderWidthDp,
                    range = OverlaySettings.MIN_BORDER_WIDTH_DP..OverlaySettings.MAX_BORDER_WIDTH_DP,
                    onValueChange = { borderWidthDp = (it * 2f).roundToInt() / 2f },
                    onValueChangeFinished = {
                        OverlaySettings.setBorderWidthDp(context, borderWidthDp)
                    },
                )

                SettingsDivider()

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
                    "可以直接在悬浮窗顶部拖动中央的短柄移动位置，拖动右下角的弧线调整大小。窗口会根据屏幕大小和方向自动保持在屏幕内。",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.muted,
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

                SettingsDivider()

                SectionTitle("应用外观")
                Text(
                    "「自动」按照系统时间在七段 24 小时色带间变化：凌晨深蓝、清晨粉紫、白天暖杏、傍晚霞粉、夜晚星紫。手动选择后以手动为准，主界面的太阳 / 月亮按钮也会切换到这里。",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.muted,
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    io.github.orangecat624.lrchud.ui.theme.ThemeMode.values().forEach { option ->
                        FilterChip(
                            selected = themeSettings.mode == option,
                            onClick = { themeSettings.select(option) },
                            label = { Text(option.label) },
                        )
                    }
                }

                SettingsDivider()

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
                            color = palette.muted,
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
private fun OverlayLivePreview(
    maxFontSizeSp: Float,
    fontFamily: String,
    textColor: Int,
    textAlpha: Float,
    backgroundAlpha: Float,
    borderWidthDp: Float,
    backdropId: String,
) {
    val palette = LocalLrcHudPalette.current
    val stageBrush = palette.timeBackdrop?.let { backdrop ->
        Brush.linearGradient(listOf(backdrop.top, backdrop.middle, backdrop.bottom))
    } ?: Brush.linearGradient(listOf(palette.surface, palette.background))
    val stageShape = RoundedCornerShape(34.dp)

    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                "悬浮效果",
                style = MaterialTheme.typography.titleSmall,
                color = palette.text,
            )
            Text(
                "随设置即时预览",
                style = MaterialTheme.typography.labelSmall,
                color = palette.muted,
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(stageShape)
                .background(stageBrush)
                .border(1.dp, palette.line.copy(alpha = 0.65f), stageShape)
                .padding(8.dp),
        ) {
            AndroidView(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(232.dp)
                    .semantics {
                        contentDescription = "悬浮字幕效果预览，会随当前字体、颜色和玻璃背景设置更新"
                    },
                factory = { viewContext ->
                    LyricOverlayView(viewContext, PreviewGestures).apply {
                        setInteractive(false)
                        setLines(PreviewLyrics)
                        setCurrentLine(PreviewCurrentLine, isPlaying = false)
                    }
                },
                update = { view ->
                    view.applyStyle(
                        maxFontSizeSp = maxFontSizeSp,
                        fontFamily = fontFamily,
                        textColor = textColor,
                        textAlpha = textAlpha,
                        backgroundAlpha = backgroundAlpha,
                        borderWidthDp = borderWidthDp,
                        backdropId = backdropId,
                        showHandles = true,
                    )
                    view.setCurrentLine(PreviewCurrentLine, isPlaying = false)
                },
            )
        }
        Text(
            "半透明雾面背景会透出下层画面；实际效果取决于正在显示的应用。",
            style = MaterialTheme.typography.bodySmall,
            color = palette.muted,
        )
    }
}

@Composable
private fun SettingsDivider() {
    val palette = LocalLrcHudPalette.current
    HorizontalDivider(color = palette.line.copy(alpha = 0.55f))
}

@Composable
private fun SectionTitle(text: String) {
    val palette = LocalLrcHudPalette.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(palette.accent),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = palette.headline,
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
    val palette = LocalLrcHudPalette.current
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, style = MaterialTheme.typography.titleSmall, color = palette.text)
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelLarge,
                color = palette.accent,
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
@SuppressLint("SetTextI18n")
private fun FontChoiceRow(
    selectedId: String,
    onSelect: (io.github.orangecat624.lrchud.overlay.OverlayFontChoice) -> Unit,
) {
    val palette = LocalLrcHudPalette.current
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OverlayFonts.all.forEach { option ->
            val selected = option.id == selectedId
            Column(
                modifier = Modifier
                    .width(116.dp)
                    .clip(shape)
                    .selectable(
                        selected = selected,
                        role = Role.RadioButton,
                        onClick = { onSelect(option) },
                    )
                    .background(
                        if (selected) palette.accent.copy(alpha = 0.12f)
                        else palette.surface.copy(alpha = 0.38f),
                    )
                    .border(
                        width = if (selected) 1.5.dp else 1.dp,
                        color = if (selected) palette.accentStrong.copy(alpha = 0.82f)
                        else palette.line.copy(alpha = 0.55f),
                        shape = shape,
                    )
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                AndroidView(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp),
                    factory = { viewContext ->
                        TextView(viewContext).apply {
                            gravity = Gravity.CENTER
                            includeFontPadding = false
                            maxLines = 1
                            setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 22f)
                        }
                    },
                    update = { view ->
                        view.typeface = OverlayFonts.typeface(view.context, option.id, Typeface.NORMAL)
                        view.text = "夜色 Aa"
                        view.setTextColor(palette.text.toArgb())
                        view.contentDescription = "${option.label}字形示例"
                    },
                )
                Text(
                    option.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (selected) palette.text else palette.muted,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun SubtitleColorGroup(
    title: String,
    choices: List<SubtitleColorChoice>,
    selectedColor: Int,
    onSelect: (SubtitleColorChoice) -> Unit,
) {
    val palette = LocalLrcHudPalette.current
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            title,
            style = MaterialTheme.typography.labelLarge,
            color = palette.muted,
            modifier = Modifier.padding(start = 4.dp),
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            choices.chunked(4).forEach { rowChoices ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    rowChoices.forEach { preset ->
                        SubtitleColorCell(
                            modifier = Modifier.weight(1f),
                            preset = preset,
                            selected = preset.argb == selectedColor,
                            onClick = { onSelect(preset) },
                        )
                    }
                    repeat(4 - rowChoices.size) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun SubtitleColorCell(
    modifier: Modifier,
    preset: SubtitleColorChoice,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val palette = LocalLrcHudPalette.current
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .selectable(
                selected = selected,
                role = Role.RadioButton,
                onClick = onClick,
            )
            .background(if (selected) palette.accent.copy(alpha = 0.12f) else Color.Transparent)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .border(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) palette.accentStrong else palette.line,
                    shape = CircleShape,
                )
                .padding(if (selected) 4.dp else 5.dp)
                .clip(CircleShape)
                .background(Color(preset.argb))
                .semantics { contentDescription = preset.name },
        )
        Text(
            preset.name,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) palette.text else palette.muted,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
        )
    }
}

@Composable
private fun GlassToneChoiceRow(
    selectedId: String,
    onSelect: (io.github.orangecat624.lrchud.overlay.OverlayGlassStyle) -> Unit,
) {
    val palette = LocalLrcHudPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OverlayGlassStyles.all.forEach { style ->
            val selected = style.id == selectedId
            val shape = RoundedCornerShape(16.dp)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(shape)
                    .selectable(
                        selected = selected,
                        role = Role.RadioButton,
                        onClick = { onSelect(style) },
                    )
                    .border(
                        width = if (selected) 2.dp else 1.dp,
                        color = if (selected) Color(style.glowPrimary).copy(alpha = 0.90f)
                        else palette.line.copy(alpha = 0.55f),
                        shape = shape,
                    )
                    .padding(4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(style.top), Color(style.middle), Color(style.bottom)),
                            ),
                        )
                        .semantics { contentDescription = "${style.label}底色" },
                )
                Text(
                    style.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (selected) palette.text else palette.muted,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 1,
                    modifier = Modifier.padding(bottom = 2.dp),
                )
            }
        }
    }
}
