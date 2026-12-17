// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Orange-Cat624

package io.github.orangecat624.lrchud.ui.tutorial

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.github.orangecat624.lrchud.ui.components.CatMotif

private const val TUTORIAL_PAGE_COUNT = 4

@Composable
fun TutorialDialog(onDismiss: () -> Unit) {
    var page by rememberSaveable { mutableStateOf(0) }
    val lastPage = TUTORIAL_PAGE_COUNT - 1

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnClickOutside = false,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp),
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 0.dp,
                shadowElevation = 6.dp,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "使用教程",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Medium,
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        TextButton(onClick = onDismiss) {
                            Text("关闭")
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 300.dp),
                    ) {
                        when (page) {
                            0 -> WelcomePage()
                            1 -> GettingStartedPage()
                            2 -> OverlayPage()
                            else -> NotesPage()
                        }
                    }

                    TutorialPageDots(currentPage = page)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (page > 0) {
                            TextButton(
                                onClick = { page-- },
                                modifier = Modifier.weight(1f),
                            ) {
                                Text("上一步")
                            }
                        } else {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                        Button(
                            onClick = {
                                if (page < lastPage) {
                                    page++
                                } else {
                                    onDismiss()
                                }
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(if (page < lastPage) "下一步" else "开始使用")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WelcomePage() {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        CatMotif(modifier = Modifier.size(112.dp))
        Text(
            text = "欢迎使用幕读",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
        )
        Text(
            text = "幕读会把本地 LRC 字幕同步到 DLsite Sound 的播放进度上，并以歌词式悬浮窗显示在其他应用上面。",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Text(
            text = "你的字幕文件只在本机读取，不需要联网。",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun GettingStartedPage() {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        TutorialPageTitle("三步开始使用")
        TutorialNumberedTip(
            number = "1",
            title = "选择字幕文件",
            body = "在首页点“选择字幕文件”，选一个你自己的 .lrc、.vtt，或内容为 WebVTT 的 .txt 文件。",
        )
        TutorialNumberedTip(
            number = "2",
            title = "打开权限",
            body = "在“权限与后台”页允许悬浮窗和通知使用权；建议同时关闭幕读的电池优化。",
        )
        TutorialNumberedTip(
            number = "3",
            title = "播放并显示",
            body = "在 DLsite Sound 里播放音频，回到幕读点“显示悬浮字幕”。",
        )
        Text(
            text = "悬浮字幕运行时，可以从通知栏的“设置”或“停止”操作。",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

@Composable
private fun OverlayPage() {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        TutorialPageTitle("悬浮字幕怎么用")
        TutorialBullet("当前句会自动高亮并居中。上下滑动列表查看前后句，松手约 3 秒后会自动回到当前句。")
        TutorialBullet("拖动顶部橘色短条移动窗口，拖动右下角斜纹调整窗口大小。")
        TutorialBullet("在首页“悬浮设置”里调整字体、字号上限、文字颜色和透明度、背景、边框和窗口大小。")
        TutorialBullet("开启“点击穿透”后，字幕只显示、不拦截触摸，适合边看内容边操作其他应用。")
    }
}

@Composable
private fun NotesPage() {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        TutorialPageTitle("注意事项")
        TutorialBullet("字幕来自你选择的本地 LRC / WebVTT 文件；幕读不提供或下载字幕，也不申请网络权限。")
        TutorialBullet("通知使用权用于读取 DLsite Sound 的播放进度。")
        TutorialBullet("锁屏时，幕读会用通知卡片显示当前歌词，不会替换系统锁屏；如果看不到，请到“权限与后台运行”页检查“锁屏显示”，并在系统通知设置中打开“锁屏通知”和“显示锁屏通知详情”。")
        TutorialBullet("完全息屏 25 分钟后，悬浮字幕会自动停止，需要时重新点“显示悬浮字幕”。")
        TutorialBullet("幕读会根据窗口大小自动缩小当前句字号。窗口太小时，可以在“悬浮设置”里调大窗口。")
    }
}

@Composable
private fun TutorialPageTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.SemiBold,
    )
}

@Composable
private fun TutorialNumberedTip(
    number: String,
    title: String,
    body: String,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.secondaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = number,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                fontWeight = FontWeight.SemiBold,
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun TutorialBullet(text: String) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier
                .padding(top = 7.dp)
                .size(5.dp)
                .background(MaterialTheme.colorScheme.secondary, CircleShape),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun TutorialPageDots(currentPage: Int) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(TUTORIAL_PAGE_COUNT) { index ->
            val selected = index == currentPage
            Box(
                modifier = Modifier
                    .padding(horizontal = 3.dp)
                    .height(6.dp)
                    .width(if (selected) 20.dp else 6.dp)
                    .clip(RoundedCornerShape(50))
                    .background(
                        if (selected) {
                            MaterialTheme.colorScheme.secondary
                        } else {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                        },
                    ),
            )
        }
    }
}
