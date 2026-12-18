// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Orange-Cat624

package io.github.orangecat624.lrchud.overlay

import android.content.Context
import android.graphics.Typeface
import androidx.core.content.res.ResourcesCompat
import io.github.orangecat624.lrchud.R

/** A named, light-on-dark subtitle colour that stays legible over the glass tones. */
data class SubtitleColorChoice(
    val name: String,
    val argb: Int,
)

/**
 * Sixteen subtitle colours, grouped by temperature. The eight original
 * presets keep their exact ARGB values so existing saved choices still match
 * a selected swatch after upgrading.
 */
object SubtitleColors {
    val warm = listOf(
        SubtitleColorChoice("暖白", 0xFFFFF3DD.toInt()),
        SubtitleColorChoice("奶杏", 0xFFFFE0BA.toInt()),
        SubtitleColorChoice("香槟", 0xFFF1D6A8.toInt()),
        SubtitleColorChoice("琥珀黄", 0xFFFFD166.toInt()),
        SubtitleColorChoice("蜜橘", 0xFFFFB173.toInt()),
        SubtitleColorChoice("珊瑚", 0xFFFFB8A6.toInt()),
        SubtitleColorChoice("樱粉", 0xFFFF9FB8.toInt()),
        SubtitleColorChoice("豆沙", 0xFFE7B9C5.toInt()),
    )

    val cool = listOf(
        SubtitleColorChoice("纯白", 0xFFFFFFFF.toInt()),
        SubtitleColorChoice("浅紫", 0xFFD9C2FF.toInt()),
        SubtitleColorChoice("淡紫", 0xFFBFA0F0.toInt()),
        SubtitleColorChoice("矢车菊", 0xFFC8D5FF.toInt()),
        SubtitleColorChoice("天蓝", 0xFFA9D7FF.toInt()),
        SubtitleColorChoice("雾蓝", 0xFFB9D9EA.toInt()),
        SubtitleColorChoice("青瓷", 0xFFA9E0DC.toInt()),
        SubtitleColorChoice("薄荷", 0xFFC2EDDC.toInt()),
    )

    val all: List<SubtitleColorChoice> = warm + cool
    val default: SubtitleColorChoice = warm.first()
}

/**
 * The overlay's own glass tint. These are all dark, low-saturation tones so
 * the light subtitle palette stays readable and the translucent window does
 * not compete with the app underneath.
 */
data class OverlayGlassStyle(
    val id: String,
    val label: String,
    val note: String,
    val top: Int,
    val middle: Int,
    val bottom: Int,
    val glowPrimary: Int,
    val glowSecondary: Int,
)

object OverlayGlassStyles {
    const val DEFAULT_ID = "twilight"

    val all = listOf(
        OverlayGlassStyle(
            id = DEFAULT_ID,
            label = "暮紫",
            note = "低饱和紫灰，带一缕夕照暖光",
            top = 0xFF2B2143.toInt(),
            middle = 0xFF1F1832.toInt(),
            bottom = 0xFF15111F.toInt(),
            glowPrimary = 0xFFB7A4F1.toInt(),
            glowSecondary = 0xFFEBB68F.toInt(),
        ),
        OverlayGlassStyle(
            id = "tea",
            label = "暖茶",
            note = "茶褐底色，像灯下摊开的纸页",
            top = 0xFF3B2A22.toInt(),
            middle = 0xFF2C1F19.toInt(),
            bottom = 0xFF1C1512.toInt(),
            glowPrimary = 0xFFEAB68C.toInt(),
            glowSecondary = 0xFFD8A1A4.toInt(),
        ),
        OverlayGlassStyle(
            id = "pine",
            label = "松墨",
            note = "深松绿，安静而清醒",
            top = 0xFF203632.toInt(),
            middle = 0xFF182925.toInt(),
            bottom = 0xFF101C1B.toInt(),
            glowPrimary = 0xFF9ACDBB.toInt(),
            glowSecondary = 0xFFDABD8D.toInt(),
        ),
        OverlayGlassStyle(
            id = "night-blue",
            label = "夜蓝",
            note = "靛蓝夜色，带一点雾紫",
            top = 0xFF273957.toInt(),
            middle = 0xFF1B2941.toInt(),
            bottom = 0xFF11192B.toInt(),
            glowPrimary = 0xFF93B5EF.toInt(),
            glowSecondary = 0xFFC7B0DE.toInt(),
        ),
    )

    fun byId(id: String?): OverlayGlassStyle =
        all.firstOrNull { it.id == id } ?: all.first()

    fun isValid(id: String?): Boolean = all.any { it.id == id }

}

/** One selectable subtitle typeface, including a bundled warm Kai-style face. */
data class OverlayFontChoice(
    val id: String,
    val label: String,
    val note: String,
)

object OverlayFonts {
    const val WENKAI_ID = "wenkai"

    val all = listOf(
        OverlayFontChoice(
            id = OverlaySettings.DEFAULT_FONT_FAMILY,
            label = "清晰黑体",
            note = "笔画干净，清晰耐看，适合大多数场景",
        ),
        OverlayFontChoice(
            id = "sans-serif-light",
            label = "轻盈细黑",
            note = "线条更细，安静通透，适合明亮环境",
        ),
        OverlayFontChoice(
            id = "sans-serif-medium",
            label = "稳重中黑",
            note = "字重略厚，在偏暗或偏亮的背景上都更清楚",
        ),
        OverlayFontChoice(
            id = "serif",
            label = "书卷宋体",
            note = "横细竖粗的衬线字形，像纸上的文字",
        ),
        OverlayFontChoice(
            id = "sans-serif-condensed",
            label = "紧凑窄黑",
            note = "更紧凑的宽度，长句能保留更多字号",
        ),
        OverlayFontChoice(
            id = "monospace",
            label = "等宽字体",
            note = "每个字符占相同宽度，节奏规整",
        ),
        OverlayFontChoice(
            id = WENKAI_ID,
            label = "霞鹜文楷",
            note = "温和的楷体笔意，舒展耐读，适合沉浸观看",
        ),
    )

    fun byId(id: String?): OverlayFontChoice =
        all.firstOrNull { it.id == id } ?: all.first()

    /** The regular face, with a graceful fallback if a platform family is unavailable. */
    fun typeface(context: Context, id: String?, style: Int = Typeface.NORMAL): Typeface {
        val safeId = byId(id).id
        val base = if (safeId == WENKAI_ID) {
            runCatching {
                ResourcesCompat.getFont(context, R.font.lxgw_wenkai_lite_regular)
            }.getOrNull() ?: Typeface.create("serif", Typeface.NORMAL)
        } else {
            runCatching { Typeface.create(safeId, Typeface.NORMAL) }
                .getOrNull() ?: Typeface.DEFAULT
        }
        return if (style == Typeface.NORMAL) base else Typeface.create(base, style)
    }
}
