// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Orange-Cat624

package io.github.orangecat624.lrchud.ui.navigation

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.orangecat624.lrchud.MainActivity
import io.github.orangecat624.lrchud.OverlaySettingsActivity
import io.github.orangecat624.lrchud.R
import io.github.orangecat624.lrchud.WorksActivity
import io.github.orangecat624.lrchud.ui.theme.LocalLrcHudPalette

enum class LrcMainTab {
    SUBTITLES,
    WORKS,
    SETTINGS,
}

/**
 * Switches between the three top-level destinations without leaving an
 * ever-growing pile of duplicate Activities behind the bottom dock.
 *
 * The subtitles screen is the root: opening a sibling from there keeps it in
 * the back stack so Back returns home. From Works or Settings the current
 * activity is finished after launching the destination, leaving Main -> tab.
 */
fun Context.switchLrcTab(from: LrcMainTab, to: LrcMainTab) {
    if (from == to) return
    val target = when (to) {
        LrcMainTab.SUBTITLES -> MainActivity::class.java
        LrcMainTab.WORKS -> WorksActivity::class.java
        LrcMainTab.SETTINGS -> OverlaySettingsActivity::class.java
    }
    val activity = findActivity() ?: return
    activity.startActivity(
        Intent(activity, target).addFlags(
            Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP,
        ),
    )
    if (from != LrcMainTab.SUBTITLES) {
        activity.finish()
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/** Shared bottom dock for the three top-level destinations. */
@Composable
fun LrcBottomBar(
    selected: LrcMainTab,
    onSelect: (LrcMainTab) -> Unit,
) {
    val palette = LocalLrcHudPalette.current
    val dockShape = RoundedCornerShape(27.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 32.dp, end = 32.dp, top = 2.dp, bottom = 4.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .shadow(8.dp, dockShape)
                .clip(dockShape)
                .background(
                    brush = Brush.verticalGradient(
                        listOf(
                            palette.surface.copy(alpha = 0.90f),
                            palette.surface.copy(alpha = 0.74f),
                        ),
                    ),
                    shape = dockShape,
                )
                .border(1.dp, palette.themeBorder, dockShape)
                .padding(3.dp)
                .selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LrcBottomItem(
                label = "字幕",
                iconRes = R.drawable.ic_nav_subtitles,
                selected = selected == LrcMainTab.SUBTITLES,
                onClick = { onSelect(LrcMainTab.SUBTITLES) },
                modifier = Modifier.weight(1f),
            )
            LrcBottomItem(
                label = "作品",
                iconRes = R.drawable.ic_nav_works,
                selected = selected == LrcMainTab.WORKS,
                onClick = { onSelect(LrcMainTab.WORKS) },
                modifier = Modifier.weight(1f),
            )
            LrcBottomItem(
                label = "设置",
                iconRes = R.drawable.ic_nav_settings,
                selected = selected == LrcMainTab.SETTINGS,
                onClick = { onSelect(LrcMainTab.SETTINGS) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun LrcBottomItem(
    label: String,
    iconRes: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLrcHudPalette.current
    val itemShape = RoundedCornerShape(24.dp)
    val background by animateColorAsState(
        targetValue = if (selected) palette.accentStrong else Color.Transparent,
        label = "bottomDockItemBackground",
    )
    val foreground by animateColorAsState(
        targetValue = if (selected) palette.buttonContent else palette.muted,
        label = "bottomDockItemContent",
    )
    Box(
        modifier = modifier
            .height(48.dp)
            .clip(itemShape)
            .background(background, itemShape)
            .selectable(selected = selected, role = Role.Tab, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = foreground,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = label,
                color = foreground,
                fontSize = 9.5.sp,
                letterSpacing = 0.8.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            )
        }
    }
}
