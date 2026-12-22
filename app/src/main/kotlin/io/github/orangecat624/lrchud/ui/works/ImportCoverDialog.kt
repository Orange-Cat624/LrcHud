// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Orange-Cat624

package io.github.orangecat624.lrchud.ui.works

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.orangecat624.lrchud.works.Work

/**
 * Shown only when a newly imported folder contained images. The work and all
 * its pictures are already saved, so choosing "稍后再选" loses nothing and the
 * same grid remains available from the bookshelf's gallery overlay later.
 */
@Composable
internal fun ImportCoverDialog(
    work: Work,
    busy: Boolean,
    onPick: (String) -> Unit,
    onSkip: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = { if (!busy) onSkip() },
        title = { Text("选择一张作为封面") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "「${work.name.take(28)}」里的 ${work.galleryFiles.size} 张图片已收进图库。选一张作为封面，之后也可以轻点封面左右滑动欣赏、更换或管理。",
                    style = MaterialTheme.typography.bodyMedium,
                )
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 370.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 2.dp),
                ) {
                    itemsIndexed(work.galleryFiles, key = { _, name -> name }) { index, imageName ->
                        val shape = RoundedCornerShape(12.dp)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(0.78f)
                                .clip(shape)
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)
                                .clickable(
                                    enabled = !busy,
                                    onClickLabel = "将第 ${index + 1} 张图片设为封面",
                                    role = Role.Button,
                                    onClick = { onPick(imageName) },
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            GalleryThumbnailImage(
                                imageName = imageName,
                                modifier = Modifier.fillMaxSize(),
                            )
                            if (imageName == work.coverFile) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(6.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(Color(0xFF2A1924).copy(alpha = 0.84f))
                                        .padding(horizontal = 6.dp, vertical = 3.dp),
                                ) {
                                    Text("封面", color = Color(0xFFFFD2A2), style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onSkip, enabled = !busy) { Text("稍后再选") }
        },
    )
}
