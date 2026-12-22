// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 Orange-Cat624

package io.github.orangecat624.lrchud.ui.works

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.orangecat624.lrchud.ui.theme.LocalLrcHudPalette
import io.github.orangecat624.lrchud.ui.theme.LrcHudPalette
import io.github.orangecat624.lrchud.works.RECENT_LISTENING_LIMIT
import io.github.orangecat624.lrchud.works.UNCATEGORIZED_COLLECTION_KEY
import io.github.orangecat624.lrchud.works.Work
import io.github.orangecat624.lrchud.works.WorkCollection
import io.github.orangecat624.lrchud.works.WorkLibraryStore
import io.github.orangecat624.lrchud.works.WorkSubtitleMatcher
import io.github.orangecat624.lrchud.works.WorksSortMode
import io.github.orangecat624.lrchud.works.WorksViewMode
import io.github.orangecat624.lrchud.works.filterAndSortWorks
import io.github.orangecat624.lrchud.works.isUncategorized
import io.github.orangecat624.lrchud.works.recentWorks
import io.github.orangecat624.lrchud.works.workCollectionNames
import io.github.orangecat624.lrchud.works.worksInCollection
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * The library is deliberately three small tools instead of one crowded card wall:
 * an automatic recent shelf, one collection chooser, and a searchable/sortable library.
 * Rare actions live in the per-work sheet / display sheet so the resting page stays quiet.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun WorksLibrary(
    works: List<Work>,
    collections: List<WorkCollection>,
    activeWorkId: String?,
    serviceRunning: Boolean,
    currentTitle: String?,
    busy: Boolean,
    notice: WorksNotice?,
    sortMode: WorksSortMode,
    viewMode: WorksViewMode,
    selectedCollectionId: String?,
    onBack: () -> Unit,
    onAdd: () -> Unit,
    onFollow: (Work) -> Unit,
    onStop: (Work) -> Unit,
    onRename: (Work) -> Unit,
    onRescan: (Work) -> Unit,
    onDelete: (Work) -> Unit,
    onManualMatch: (Work) -> Unit,
    onClearManualBinding: (Work) -> Unit,
    onWorkChanged: (Work) -> Unit,
    onSortModeChange: (WorksSortMode) -> Unit,
    onViewModeChange: (WorksViewMode) -> Unit,
    onCollectionSelected: (String?) -> Unit,
    onCreateCollection: (String) -> Unit,
    onCreateCollectionForWork: (String, String) -> Unit,
    onRenameCollection: (String, String) -> Unit,
    onDeleteCollection: (String) -> Unit,
    onSetWorkCollections: (String, Set<String>) -> Unit,
    onTogglePinned: (Work) -> Unit,
    onAddWorksToCollection: (Set<String>, String) -> Unit,
    onRemoveWorksFromCollection: (Set<String>, String) -> Unit,
) {
    val palette = LocalLrcHudPalette.current
    var query by rememberSaveable { mutableStateOf("") }
    var previewWorkId by remember { mutableStateOf<String?>(null) }
    var actionsWorkId by remember { mutableStateOf<String?>(null) }
    var collectionsOpen by remember { mutableStateOf(false) }
    var displayOpen by remember { mutableStateOf(false) }
    var batchCollectionsOpen by remember { mutableStateOf(false) }
    var addingToCollectionId by remember { mutableStateOf<String?>(null) }
    var editingCollectionId by remember { mutableStateOf<String?>(null) }
    var deletingCollectionId by remember { mutableStateOf<String?>(null) }
    var creatingForAll by remember { mutableStateOf(false) }
    var creatingForWorkId by remember { mutableStateOf<String?>(null) }
    var selectionMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var noticeText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    LaunchedEffect(notice?.id) {
        if (notice != null) noticeText = notice.text
    }
    LaunchedEffect(query, selectedCollectionId, sortMode, viewMode) {
        if (!selectionMode) listState.scrollToItem(0)
    }
    LaunchedEffect(works) {
        val existing = works.mapTo(mutableSetOf()) { it.id }
        selectedIds = selectedIds.intersect(existing)
        if (selectionMode && works.isEmpty()) {
            selectionMode = false
            selectedIds = emptySet()
        }
    }
    BackHandler(enabled = selectionMode || previewWorkId != null) {
        when {
            previewWorkId != null -> previewWorkId = null
            selectionMode -> {
                selectionMode = false
                selectedIds = emptySet()
            }
        }
    }

    val recents = remember(works) { recentWorks(works) }
    val recentVisible = !selectionMode && query.isBlank() && recents.isNotEmpty()
    val filtered = remember(works, collections, selectedCollectionId, query, sortMode) {
        filterAndSortWorks(works, collections, selectedCollectionId, query, sortMode)
    }
    val activeWork = works.firstOrNull { it.id == activeWorkId }
    val selectedCollection = collections.firstOrNull { it.id == selectedCollectionId }
    val selectedCount = selectedIds.count { id -> works.any { it.id == id } }

    fun enterSelection(workId: String) {
        selectionMode = true
        selectedIds = setOf(workId)
        previewWorkId = null
        actionsWorkId = null
        scope.launch { listState.scrollToItem(0) }
    }

    fun toggleSelected(workId: String) {
        selectedIds = if (workId in selectedIds) selectedIds - workId else selectedIds + workId
    }

    // This is the first item of the scroll container, not a fixed toolbar. Scrolling the
    // library therefore gives the works the full screen; returning to the top brings the
    // recent shelf, search and two compact pills back into view.
    val libraryHeader: @Composable () -> Unit = {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            if (recentVisible) {
                Spacer(Modifier.height(4.dp))
                RecentShelf(
                    works = recents,
                    activeWorkId = activeWorkId,
                    busy = busy,
                    onOpen = { work -> if (work.id != activeWorkId) onFollow(work) },
                )
                Spacer(Modifier.height(13.dp))
            } else {
                Spacer(Modifier.height(4.dp))
            }
            LibrarySearchField(query = query, onQueryChange = { query = it }, palette = palette)
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val scopedCount = worksInCollection(works, collections, selectedCollectionId).size
                val collectionLabel = when (selectedCollectionId) {
                    null -> "全部作品  $scopedCount"
                    UNCATEGORIZED_COLLECTION_KEY -> "未分类  $scopedCount"
                    else -> "${selectedCollection?.name ?: "收藏夹"}  $scopedCount"
                }
                LibraryPill(
                    text = collectionLabel,
                    palette = palette,
                    modifier = Modifier.weight(1f),
                    onClick = { collectionsOpen = true },
                    contentDescription = "选择收藏夹，当前$collectionLabel",
                )
                LibraryPill(
                    text = sortMode.label,
                    palette = palette,
                    onClick = { displayOpen = true },
                    contentDescription = "排序与显示，当前排序${sortMode.label}，${if (viewMode == WorksViewMode.LIST) "列表" else "封面"}显示",
                )
            }
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    scrolledContainerColor = Color.Transparent,
                    titleContentColor = palette.headline,
                    navigationIconContentColor = palette.text,
                    actionIconContentColor = palette.buttonContent,
                ),
                navigationIcon = {
                    TextButton(
                        onClick = {
                            if (selectionMode) {
                                selectionMode = false
                                selectedIds = emptySet()
                            } else {
                                onBack()
                            }
                        },
                        colors = ButtonDefaults.textButtonColors(contentColor = palette.text),
                    ) { Text(if (selectionMode) "取消" else "返回", fontSize = 14.sp) }
                },
                title = {
                    Text(
                        text = when {
                            selectionMode && selectedCount > 0 -> "已选 $selectedCount 部"
                            selectionMode -> "选择作品"
                            else -> "作品库"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                    )
                },
                actions = {
                    if (selectionMode) {
                        val allVisibleSelected = filtered.isNotEmpty() && filtered.all { it.id in selectedIds }
                        TextButton(
                            onClick = {
                                selectedIds = if (allVisibleSelected) selectedIds - filtered.mapTo(mutableSetOf()) { it.id }
                                else selectedIds + filtered.map { it.id }
                            },
                            enabled = filtered.isNotEmpty(),
                            colors = ButtonDefaults.textButtonColors(contentColor = palette.accentStrong),
                        ) { Text(if (allVisibleSelected) "取消全选" else "全选", fontSize = 13.sp) }
                    } else {
                        Box(
                            modifier = Modifier
                                .padding(end = 8.dp)
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(palette.buttonBackground)
                                .semantics { contentDescription = "添加作品" }
                                .clickable(enabled = !busy, role = Role.Button, onClick = onAdd),
                            contentAlignment = Alignment.Center,
                        ) { Text("＋", color = palette.buttonContent, fontSize = 24.sp, fontWeight = FontWeight.Medium) }
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            if (busy) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(top = 2.dp)
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp)),
                    color = palette.accentStrong,
                    trackColor = palette.line,
                )
            }
            AnimatedVisibility(
                visible = notice != null,
                enter = fadeIn(tween(180)),
                exit = fadeOut(tween(450)),
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(top = 7.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = palette.surface.copy(alpha = 0.9f),
                    border = BorderStroke(1.dp, palette.themeBorder),
                ) {
                    Text(
                        text = noticeText,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.text,
                    )
                }
            }
            if (works.isEmpty() && !busy) {
                EmptyLibrary(onAdd = onAdd, modifier = Modifier.weight(1f))
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    state = listState,
                    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(if (viewMode == WorksViewMode.LIST) 8.dp else 12.dp),
                ) {
                    if (!selectionMode && works.isNotEmpty()) {
                        item(key = "library-header") { libraryHeader() }
                    }
                    if (!selectionMode && works.isNotEmpty() && filtered.isEmpty()) {
                        item(key = "library-empty") {
                            EmptyFilterResult(
                                hasQuery = query.isNotBlank(),
                                onClearQuery = { query = "" },
                                onShowAll = {
                                    query = ""
                                    onCollectionSelected(null)
                                },
                                modifier = Modifier.fillParentMaxHeight(0.68f),
                            )
                        }
                    } else if (viewMode == WorksViewMode.LIST) {
                        items(filtered, key = { it.id }) { work ->
                            WorkListRow(
                                work = work,
                                collectionNames = workCollectionNames(work, collections),
                                isActive = work.id == activeWorkId,
                                busy = busy,
                                selectionMode = selectionMode,
                                selected = work.id in selectedIds,
                                onClick = {
                                    if (selectionMode) toggleSelected(work.id)
                                    else if (work.id != activeWorkId) onFollow(work)
                                },
                                onLongClick = { if (!selectionMode) enterSelection(work.id) },
                                onCoverClick = {
                                    if (selectionMode) toggleSelected(work.id) else previewWorkId = work.id
                                },
                                onMore = { actionsWorkId = work.id },
                            )
                        }
                    } else {
                        items(filtered.chunked(3), key = { row -> row.joinToString("|") { it.id } }) { row ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                row.forEach { work ->
                                    WorkGridCard(
                                        work = work,
                                        collectionNames = workCollectionNames(work, collections),
                                        isActive = work.id == activeWorkId,
                                        busy = busy,
                                        selectionMode = selectionMode,
                                        selected = work.id in selectedIds,
                                        onClick = {
                                            if (selectionMode) toggleSelected(work.id)
                                            else if (work.id != activeWorkId) onFollow(work)
                                        },
                                        onLongClick = { if (!selectionMode) enterSelection(work.id) },
                                        onCoverClick = {
                                            if (selectionMode) toggleSelected(work.id) else previewWorkId = work.id
                                        },
                                        onMore = { actionsWorkId = work.id },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                }
            }
            if (selectionMode) {
                SelectionBar(
                    count = selectedCount,
                    selectedCollection = selectedCollection,
                    busy = busy,
                    onRemoveFromCurrent = {
                        val target = selectedCollection ?: return@SelectionBar
                        onRemoveWorksFromCollection(selectedIds, target.id)
                        selectionMode = false
                        selectedIds = emptySet()
                    },
                    onAddToCollections = { batchCollectionsOpen = true },
                )
            }
        }
    }

    val previewWork = previewWorkId?.let { id -> works.firstOrNull { it.id == id } }
    if (previewWork != null) {
        CoverPreviewOverlay(
            work = previewWork,
            onDismiss = { previewWorkId = null },
            onWorkChanged = onWorkChanged,
        )
    }

    val actionsWork = actionsWorkId?.let { id -> works.firstOrNull { it.id == id } }
    if (actionsWork != null) {
        WorkActionsSheet(
            work = actionsWork,
            collections = collections,
            isActive = actionsWork.id == activeWorkId,
            serviceRunning = serviceRunning,
            currentTitle = currentTitle,
            busy = busy,
            onDismiss = { actionsWorkId = null },
            onStop = { onStop(actionsWork); actionsWorkId = null },
            onPreview = { actionsWorkId = null; previewWorkId = actionsWork.id },
            onRename = { actionsWorkId = null; onRename(actionsWork) },
            onRescan = { actionsWorkId = null; onRescan(actionsWork) },
            onDelete = { actionsWorkId = null; onDelete(actionsWork) },
            onManualMatch = { actionsWorkId = null; onManualMatch(actionsWork) },
            onClearManualBinding = { actionsWorkId = null; onClearManualBinding(actionsWork) },
            onTogglePinned = { onTogglePinned(actionsWork) },
            onSetCollections = { ids -> onSetWorkCollections(actionsWork.id, ids) },
            onNewCollection = {
                actionsWorkId = null
                creatingForWorkId = actionsWork.id
            },
        )
    }

    if (collectionsOpen) {
        CollectionsSheet(
            works = works,
            collections = collections,
            selectedId = selectedCollectionId,
            busy = busy,
            onDismiss = { collectionsOpen = false },
            onSelect = {
                collectionsOpen = false
                onCollectionSelected(it)
            },
            onAddWorks = { id ->
                collectionsOpen = false
                addingToCollectionId = id
            },
            onNew = {
                collectionsOpen = false
                creatingForAll = true
            },
            onEdit = { id ->
                collectionsOpen = false
                editingCollectionId = id
            },
        )
    }

    val addingCollection = addingToCollectionId?.let { id -> collections.firstOrNull { it.id == id } }
    if (addingCollection != null) {
        AddWorksToCollectionSheet(
            collection = addingCollection,
            works = works,
            busy = busy,
            onDismiss = { addingToCollectionId = null },
            onConfirm = { ids ->
                val targetId = addingCollection.id
                addingToCollectionId = null
                onAddWorksToCollection(ids, targetId)
                collectionsOpen = true
            },
        )
    }

    if (displayOpen) {
        DisplayOptionsSheet(
            sortMode = sortMode,
            viewMode = viewMode,
            onDismiss = { displayOpen = false },
            onSort = {
                displayOpen = false
                onSortModeChange(it)
            },
            onView = {
                displayOpen = false
                onViewModeChange(it)
            },
        )
    }

    if (batchCollectionsOpen) {
        BatchAddToCollectionsSheet(
            collections = collections,
            count = selectedCount,
            selectedIds = selectedIds,
            busy = busy,
            onDismiss = { batchCollectionsOpen = false },
            onChoose = { collectionId ->
                batchCollectionsOpen = false
                onAddWorksToCollection(selectedIds, collectionId)
                selectionMode = false
                selectedIds = emptySet()
            },
        )
    }

    val editingCollection = editingCollectionId?.let { id -> collections.firstOrNull { it.id == id } }
    if (editingCollection != null) {
        RenameCollectionDialog(
            collection = editingCollection,
            onDismiss = { editingCollectionId = null },
            onSave = { rawName ->
                editingCollectionId = null
                onRenameCollection(editingCollection.id, rawName)
            },
            onDelete = {
                editingCollectionId = null
                deletingCollectionId = editingCollection.id
            },
        )
    }
    val deletingCollection = deletingCollectionId?.let { id -> collections.firstOrNull { it.id == id } }
    if (deletingCollection != null) {
        AlertDialog(
            onDismissRequest = { deletingCollectionId = null },
            title = { Text("删除收藏夹？") },
            text = { Text("只删除「${deletingCollection.name}」这个归类，作品、字幕和图片都不会被删除。") },
            confirmButton = {
                TextButton(onClick = {
                    val id = deletingCollection.id
                    deletingCollectionId = null
                    onDeleteCollection(id)
                }) { Text("删除", color = dangerColor(palette)) }
            },
            dismissButton = { TextButton(onClick = { deletingCollectionId = null }) { Text("取消") } },
        )
    }
    if (creatingForAll || creatingForWorkId != null) {
        CollectionNameDialog(
            title = "新建收藏夹",
            initialName = "",
            confirmLabel = "创建",
            onDismiss = {
                creatingForAll = false
                creatingForWorkId = null
            },
            onConfirm = { name ->
                val workId = creatingForWorkId
                creatingForAll = false
                creatingForWorkId = null
                if (workId == null) onCreateCollection(name) else onCreateCollectionForWork(workId, name)
            },
        )
    }
}

@Composable
private fun dangerColor(palette: LrcHudPalette): Color =
    if (palette.isDark) Color(0xFFFF9D95) else Color(0xFFB3261E)

/** Opaque two-stop stationery colour built only from the active app palette. */
private fun mixWorksColor(from: Color, toward: Color, fraction: Float): Color = Color(
    red = from.red + (toward.red - from.red) * fraction,
    green = from.green + (toward.green - from.green) * fraction,
    blue = from.blue + (toward.blue - from.blue) * fraction,
    alpha = 1f,
)

@Composable
private fun LibrarySearchField(query: String, onQueryChange: (String) -> Unit, palette: LrcHudPalette) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(43.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(palette.surface.copy(alpha = 0.58f))
            .border(1.dp, palette.themeBorder.copy(alpha = 0.72f), RoundedCornerShape(22.dp))
            .padding(start = 17.dp, end = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (query.isEmpty()) {
                Text("搜索作品", color = palette.muted, fontSize = 13.5.sp)
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = TextStyle(color = palette.headline, fontSize = 14.sp),
                cursorBrush = SolidColor(palette.accentStrong),
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { contentDescription = "搜索作品" },
            )
        }
        if (query.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button) { onQueryChange("") }
                    .semantics { contentDescription = "清空搜索" },
                contentAlignment = Alignment.Center,
            ) { Text("×", color = palette.muted, fontSize = 20.sp) }
        }
    }
}

@Composable
private fun LibraryPill(
    text: String,
    palette: LrcHudPalette,
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .height(36.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(palette.surface.copy(alpha = 0.46f))
            .border(1.dp, palette.themeBorder.copy(alpha = 0.56f), RoundedCornerShape(18.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { this.contentDescription = contentDescription }
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = text,
            modifier = Modifier.weight(1f, fill = false),
            color = palette.text,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.width(6.dp))
        Text("▾", color = palette.muted, fontSize = 10.sp)
    }
}

@Composable
private fun RecentShelf(
    works: List<Work>,
    activeWorkId: String?,
    busy: Boolean,
    onOpen: (Work) -> Unit,
) {
    val palette = LocalLrcHudPalette.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "最近在听",
            color = palette.headline,
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.SemiBold,
            fontSize = 15.sp,
            letterSpacing = 0.5.sp,
        )
        Spacer(Modifier.height(8.dp))
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val gap = 8.dp
            val cardWidth = ((maxWidth - gap * (RECENT_LISTENING_LIMIT - 1)) / RECENT_LISTENING_LIMIT).coerceAtLeast(48.dp)
            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                works.forEach { work ->
                    RecentCard(
                        work = work,
                        isActive = work.id == activeWorkId,
                        busy = busy,
                        onClick = { onOpen(work) },
                        modifier = Modifier.width(cardWidth),
                    )
                }
            }
        }
    }
}

@Composable
private fun RecentCard(
    work: Work,
    isActive: Boolean,
    busy: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLrcHudPalette.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(enabled = !busy && !isActive, role = Role.Button, onClickLabel = if (isActive) "正在跟随" else "开始跟随", onClick = onClick)
            .semantics { contentDescription = if (isActive) "${work.name}，正在跟随" else "${work.name}，继续跟随" },
    ) {
        WorkThumbnail(
            work = work,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.72f)
                .then(
                    if (isActive) Modifier.border(1.5.dp, palette.accentStrong, RoundedCornerShape(13.dp))
                    else Modifier.border(1.dp, palette.themeBorder.copy(alpha = 0.55f), RoundedCornerShape(13.dp)),
                ),
            corner = 13.dp,
            targetPx = 240,
        )
        Spacer(Modifier.height(5.dp))
        Text(
            text = work.name,
            modifier = Modifier.fillMaxWidth(),
            color = if (isActive) palette.accentStrong else palette.headline,
            fontFamily = FontFamily.Serif,
            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
            fontSize = 11.sp,
            lineHeight = 14.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun WorkThumbnail(
    work: Work,
    modifier: Modifier = Modifier,
    corner: Dp = 13.dp,
    targetPx: Int = 320,
) {
    val context = LocalContext.current
    val palette = LocalLrcHudPalette.current
    var bitmap by remember(work.coverFile) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(work.coverFile) {
        bitmap = withContext(Dispatchers.IO) {
            val file = work.coverFile?.let { WorkLibraryStore.coverFile(context, it) } ?: return@withContext null
            loadCoverBitmap(file, targetPx)
        }
    }
    val shape = RoundedCornerShape(corner)
    Box(
        modifier = modifier
            .clip(shape)
            .background(Brush.linearGradient(listOf(palette.accentStrong, palette.accent))),
        contentAlignment = Alignment.Center,
    ) {
        val cover = bitmap
        if (cover != null) {
            Image(
                bitmap = cover,
                contentDescription = "${work.name} 封面",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().clip(shape),
            )
        } else {
            Box(modifier = Modifier.fillMaxSize().padding(8.dp).border(1.dp, palette.buttonContent.copy(alpha = 0.42f), RoundedCornerShape(8.dp)))
            Text(
                text = work.name.firstOrNull { !it.isWhitespace() }?.toString() ?: "幕",
                color = palette.buttonContent.copy(alpha = 0.94f),
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                fontSize = 28.sp,
            )
        }
    }
}

/**
 * A drawn, rounded play mark on a warm enamel disc rather than the system
 * triangle glyph. Keeping the ink path optically centred and giving the disc
 * a quiet seat and highlight turns the action into a deliberate button.
 */
@Composable
private fun FollowPlayButton(
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    diameter: Dp = 38.dp,
) {
    val palette = LocalLrcHudPalette.current
    Canvas(
        modifier
            .size(diameter)
            .clip(CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
    ) {
        val radius = size.minDimension / 2f
        val ink = palette.buttonContent
        // A quiet outer seat, then a warm enamel highlight that reads as a button
        // in both the dark evening palette and the paper-light daytime palette.
        drawCircle(palette.accentStrong.copy(alpha = if (enabled) 0.16f else 0.08f), radius)
        drawCircle(
            brush = Brush.linearGradient(
                colors = listOf(palette.accentStrong, palette.accent),
                start = Offset(size.width * 0.18f, size.height * 0.08f),
                end = Offset(size.width * 0.82f, size.height * 0.94f),
            ),
            radius = radius * 0.82f,
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(ink.copy(alpha = 0.16f), Color.Transparent),
                center = Offset(size.width * 0.36f, size.height * 0.22f),
                radius = radius * 0.75f,
            ),
            radius = radius * 0.79f,
        )
        drawCircle(
            color = ink.copy(alpha = 0.20f),
            radius = radius * 0.82f - 0.7.dp.toPx(),
            style = Stroke(width = 0.8.dp.toPx()),
        )
        val inkColor = if (enabled) ink else ink.copy(alpha = 0.52f)
        val mark = Path().apply {
            // Slightly right-shifted optical center.
            moveTo(size.width * 0.385f, size.height * 0.315f)
            lineTo(size.width * 0.695f, size.height * 0.500f)
            lineTo(size.width * 0.385f, size.height * 0.685f)
            close()
        }
        drawPath(mark, inkColor)
        drawPath(mark, inkColor, style = Stroke(width = 2.0.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun WorkListRow(
    work: Work,
    collectionNames: List<String>,
    isActive: Boolean,
    busy: Boolean,
    selectionMode: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onCoverClick: () -> Unit,
    onMore: () -> Unit,
) {
    val palette = LocalLrcHudPalette.current
    val shape = RoundedCornerShape(18.dp)
    val cardStart = mixWorksColor(palette.surface, palette.muted, if (palette.isDark) 0.07f else 0.06f)
    val cardEnd = mixWorksColor(cardStart, palette.accentStrong, if (palette.isDark) 0.12f else 0.10f)
    val borderColor = when {
        selected -> palette.accentStrong
        isActive -> palette.accentStrong.copy(alpha = 0.65f)
        else -> palette.accentStrong.copy(alpha = if (palette.isDark) 0.19f else 0.18f)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .drawBehind {
                // Opaque, warm-to-lilac stationery colour: quiet enough for long titles,
                // but no longer a hollow outline showing the page behind every row.
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(cardStart, cardEnd),
                        start = Offset.Zero,
                        end = Offset(size.width, size.height),
                    ),
                )
                val glow = Offset(size.width * 0.87f, size.height * 0.48f)
                drawCircle(palette.accentStrong.copy(alpha = if (palette.isDark) 0.095f else 0.075f), radius = size.height * 0.86f, center = glow)
                drawCircle(palette.accentStrong.copy(alpha = if (palette.isDark) 0.15f else 0.13f), radius = size.height * 1.02f, center = glow, style = Stroke(1.dp.toPx()))
            }
            .border(if (selected || isActive) 1.3.dp else 1.dp, borderColor, shape)
            .combinedClickable(
                enabled = !busy,
                role = Role.Button,
                onClickLabel = if (selectionMode) (if (selected) "取消选择" else "选择") else if (isActive) "正在跟随" else "开始跟随",
                onLongClickLabel = "管理作品",
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .padding(start = 7.dp, top = 7.dp, bottom = 7.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        WorkThumbnail(
            work = work,
            modifier = Modifier
                .size(width = 55.dp, height = 72.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable(enabled = !busy, role = Role.Button, onClickLabel = "打开封面与图库", onClick = onCoverClick)
                .semantics { contentDescription = "${work.name} 封面与图库" },
            corner = 12.dp,
            targetPx = 200,
        )
        Spacer(Modifier.width(11.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = work.name,
                color = if (isActive) palette.headline else palette.text,
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.5.sp,
                lineHeight = 19.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(3.dp))
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = buildString {
                        append("${work.subtitles.size} 字幕")
                        if (work.galleryFiles.isNotEmpty()) append(" · ${work.galleryFiles.size} 图")
                    },
                    color = palette.muted,
                    fontSize = 10.5.sp,
                    lineHeight = 14.sp,
                    letterSpacing = 0.15.sp,
                    maxLines = 1,
                )
                val annotation = buildString {
                    if (work.pinnedAtMs > 0L) append("置顶")
                    if (work.pinnedAtMs > 0L && collectionNames.isNotEmpty()) append(" · ")
                    if (collectionNames.isNotEmpty()) append(collectionNames.joinToString(" · "))
                }
                if (annotation.isNotEmpty()) {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = annotation,
                        modifier = Modifier.weight(1f),
                        color = palette.muted.copy(alpha = 0.90f),
                        fontSize = 9.5.sp,
                        lineHeight = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        if (selectionMode) {
            Box(
                modifier = Modifier.size(36.dp).clip(CircleShape)
                    .background(if (selected) palette.accentStrong else Color.Transparent)
                    .border(1.3.dp, if (selected) palette.accentStrong else palette.muted.copy(alpha = 0.7f), CircleShape),
                contentAlignment = Alignment.Center,
            ) { if (selected) Text("✓", color = palette.buttonContent, fontSize = 16.sp, fontWeight = FontWeight.Bold) }
        } else if (isActive) {
            Surface(
                shape = RoundedCornerShape(50),
                color = palette.accentStrong.copy(alpha = 0.18f),
                contentColor = palette.accentStrong,
            ) {
                Text(
                    "跟随中",
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
            }
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .clickable(enabled = !busy, role = Role.Button, onClick = onMore)
                    .semantics { contentDescription = "管理${work.name}" },
                contentAlignment = Alignment.Center,
            ) { Text("⋯", color = palette.muted, fontSize = 21.sp, fontWeight = FontWeight.Bold) }
        } else {
            FollowPlayButton(
                contentDescription = "开始跟随${work.name}",
                enabled = !busy,
                onClick = onClick,
            )
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .clickable(enabled = !busy, role = Role.Button, onClick = onMore)
                    .semantics { contentDescription = "管理${work.name}" },
                contentAlignment = Alignment.Center,
            ) { Text("⋯", color = palette.muted, fontSize = 21.sp, fontWeight = FontWeight.Bold) }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun WorkGridCard(
    work: Work,
    collectionNames: List<String>,
    isActive: Boolean,
    busy: Boolean,
    selectionMode: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onCoverClick: () -> Unit,
    onMore: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLrcHudPalette.current
    val shape = RoundedCornerShape(20.dp)
    val cardStart = mixWorksColor(palette.surface, palette.muted, if (palette.isDark) 0.07f else 0.06f)
    val cardEnd = mixWorksColor(cardStart, palette.accentStrong, if (palette.isDark) 0.12f else 0.10f)
    val borderColor = when {
        selected -> palette.accentStrong
        isActive -> palette.accentStrong.copy(alpha = 0.70f)
        else -> palette.accentStrong.copy(alpha = if (palette.isDark) 0.21f else 0.20f)
    }
    Box(
        modifier = modifier
            .clip(shape)
            .drawBehind {
                // Each work is one complete little sleeve: colour, art and action share
                // the same surface instead of floating in a transparent column.
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(cardStart, cardEnd),
                        start = Offset.Zero,
                        end = Offset(size.width, size.height),
                    ),
                )
                val glow = Offset(size.width * 0.82f, size.height * 0.28f)
                drawCircle(palette.accentStrong.copy(alpha = if (palette.isDark) 0.11f else 0.085f), radius = size.width * 0.82f, center = glow)
                drawCircle(palette.accentStrong.copy(alpha = if (palette.isDark) 0.16f else 0.13f), radius = size.width * 0.93f, center = glow, style = Stroke(1.dp.toPx()))
            }
            .border(if (selected || isActive) 1.3.dp else 1.dp, borderColor, shape)
            .combinedClickable(
                enabled = !busy,
                role = Role.Button,
                onClickLabel = if (selectionMode) (if (selected) "取消选择" else "选择") else if (isActive) "正在跟随" else "开始跟随",
                onLongClickLabel = "管理作品",
                onClick = onClick,
                onLongClick = onLongClick,
            ),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(5.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(modifier = Modifier.fillMaxWidth()) {
                WorkThumbnail(
                    work = work,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(0.72f)
                        .clickable(enabled = !busy, role = Role.Button, onClickLabel = "打开封面与图库", onClick = onCoverClick)
                        .semantics { contentDescription = "${work.name} 封面与图库" },
                    corner = 15.dp,
                )
                if (isActive && !selectionMode) {
                    Surface(
                        modifier = Modifier.align(Alignment.TopStart).padding(7.dp),
                        shape = RoundedCornerShape(50),
                        color = palette.accentStrong,
                        contentColor = palette.buttonContent,
                    ) { Text("跟随中", modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp), fontSize = 8.5.sp, fontWeight = FontWeight.Bold) }
                }
                if (work.pinnedAtMs > 0L && !selectionMode) {
                    Surface(
                        modifier = Modifier.align(Alignment.TopEnd).padding(7.dp),
                        shape = RoundedCornerShape(50),
                        color = palette.navBackground.copy(alpha = 0.90f),
                        contentColor = palette.accentStrong,
                        border = BorderStroke(1.dp, palette.accentStrong.copy(alpha = 0.30f)),
                    ) { Text("置顶", modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp), fontSize = 8.5.sp, fontWeight = FontWeight.Bold) }
                }
                if (collectionNames.isNotEmpty() && !selectionMode) {
                    val badgeText = if (collectionNames.size > 1) "${collectionNames.first()}  +${collectionNames.size - 1}" else collectionNames.first()
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(7.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(palette.navBackground.copy(alpha = 0.90f))
                            .border(1.dp, palette.accentStrong.copy(alpha = 0.32f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 7.dp, vertical = 4.dp)
                            .semantics { contentDescription = "已加入收藏夹${collectionNames.joinToString("、")}" },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(5.dp).clip(CircleShape).background(palette.accentStrong))
                        Spacer(Modifier.width(5.dp))
                        Text(badgeText, color = palette.accentStrong, fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                if (selectionMode) {
                    Box(
                        modifier = Modifier.align(Alignment.TopEnd).padding(7.dp).size(28.dp).clip(CircleShape)
                            .background(if (selected) palette.accentStrong else Color(0x66000000))
                            .border(1.2.dp, if (selected) palette.accentStrong else Color.White.copy(alpha = 0.8f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) { if (selected) Text("✓", color = palette.buttonContent, fontSize = 13.sp, fontWeight = FontWeight.Bold) }
                }
            }
            Spacer(Modifier.height(7.dp))
            Text(
                text = work.name,
                modifier = Modifier.fillMaxWidth().heightIn(min = 35.dp).padding(horizontal = 3.dp),
                color = palette.headline,
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                lineHeight = 17.sp,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = buildString {
                    append("${work.subtitles.size} 字幕")
                    if (work.galleryFiles.isNotEmpty()) append(" · ${work.galleryFiles.size} 图")
                },
                color = palette.muted,
                fontSize = 9.5.sp,
                maxLines = 1,
            )
            Spacer(Modifier.height(7.dp))
            if (!selectionMode) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(38.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(if (isActive) palette.accentStrong.copy(alpha = 0.16f) else palette.navBackground.copy(alpha = if (palette.isDark) 0.54f else 0.72f))
                        .border(1.dp, palette.accentStrong.copy(alpha = if (isActive) 0.46f else 0.20f), RoundedCornerShape(13.dp))
                        .padding(start = 6.dp, end = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (isActive) {
                        Box(modifier = Modifier.size(24.dp).clip(CircleShape).background(palette.accentStrong), contentAlignment = Alignment.Center) {
                            Text("✓", color = palette.buttonContent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.width(6.dp))
                        Text("跟随中", modifier = Modifier.weight(1f), color = palette.accentStrong, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    } else {
                        FollowPlayButton(
                            contentDescription = "开始跟随${work.name}",
                            enabled = !busy,
                            onClick = onClick,
                            diameter = 25.dp,
                        )
                        Spacer(Modifier.width(5.dp))
                        Text("跟随", modifier = Modifier.weight(1f), color = palette.accentStrong, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Box(
                        modifier = Modifier.size(32.dp).clip(CircleShape).clickable(enabled = !busy, role = Role.Button, onClick = onMore)
                            .semantics { contentDescription = "管理${work.name}" },
                        contentAlignment = Alignment.Center,
                    ) { Text("⋯", color = palette.accentStrong.copy(alpha = 0.82f), fontSize = 18.sp, fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}

@Composable
private fun SelectionBar(
    count: Int,
    selectedCollection: WorkCollection?,
    busy: Boolean,
    onRemoveFromCurrent: () -> Unit,
    onAddToCollections: () -> Unit,
) {
    val palette = LocalLrcHudPalette.current
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
        shape = RoundedCornerShape(22.dp),
        color = palette.surface.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, palette.themeBorder),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (selectedCollection != null) {
                TextButton(
                    onClick = onRemoveFromCurrent,
                    enabled = count > 0 && !busy,
                    colors = ButtonDefaults.textButtonColors(contentColor = dangerColor(palette)),
                ) { Text("移出此收藏夹", fontSize = 12.5.sp) }
                Spacer(Modifier.weight(1f))
            }
            Button(
                onClick = onAddToCollections,
                enabled = count > 0 && !busy,
                shape = RoundedCornerShape(18.dp),
                contentPadding = PaddingValues(horizontal = 17.dp, vertical = 8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = palette.buttonBackground, contentColor = palette.buttonContent),
            ) { Text("收藏到…", fontSize = 13.sp, fontWeight = FontWeight.SemiBold) }
        }
    }
}

@Composable
private fun EmptyFilterResult(
    hasQuery: Boolean,
    onClearQuery: () -> Unit,
    onShowAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLrcHudPalette.current
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 28.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = if (hasQuery) "没有找到这部作品" else "这里还没有作品",
            color = palette.muted,
            fontFamily = FontFamily.Serif,
            fontSize = 16.sp,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        TextButton(onClick = if (hasQuery) onClearQuery else onShowAll) {
            Text(if (hasQuery) "清除搜索" else "查看全部作品", color = palette.accentStrong, fontSize = 13.sp)
        }
    }
}

@Composable
private fun EmptyLibrary(onAdd: () -> Unit, modifier: Modifier = Modifier) {
    val palette = LocalLrcHudPalette.current
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Canvas(modifier = Modifier.width(88.dp).aspectRatio(0.76f)) {
            val outline = palette.accentStrong.copy(alpha = 0.46f)
            drawRoundRect(color = outline, cornerRadius = CornerRadius(13.dp.toPx()), style = Stroke(width = 1.4.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 6.dp.toPx()))))
            val cx = size.width / 2f
            val cy = size.height / 2f
            val arm = 11.dp.toPx()
            drawLine(outline, Offset(cx - arm, cy), Offset(cx + arm, cy), 1.6.dp.toPx(), StrokeCap.Round)
            drawLine(outline, Offset(cx, cy - arm), Offset(cx, cy + arm), 1.6.dp.toPx(), StrokeCap.Round)
        }
        Spacer(Modifier.height(22.dp))
        Text("还没有作品。", style = MaterialTheme.typography.headlineSmall, fontFamily = FontFamily.Serif, fontWeight = FontWeight.SemiBold, color = palette.headline)
        Spacer(Modifier.height(8.dp))
        Text("添加第一部作品，字幕会按章节自动匹配。", color = palette.muted, fontSize = 13.sp, lineHeight = 20.sp, textAlign = TextAlign.Center)
        Spacer(Modifier.height(17.dp))
        Button(onClick = onAdd, shape = RoundedCornerShape(26.dp), colors = ButtonDefaults.buttonColors(containerColor = palette.buttonBackground, contentColor = palette.buttonContent)) {
            Text("添加作品", fontWeight = FontWeight.SemiBold)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun WorkActionsSheet(
    work: Work,
    collections: List<WorkCollection>,
    isActive: Boolean,
    serviceRunning: Boolean,
    currentTitle: String?,
    busy: Boolean,
    onDismiss: () -> Unit,
    onStop: () -> Unit,
    onPreview: () -> Unit,
    onRename: () -> Unit,
    onRescan: () -> Unit,
    onDelete: () -> Unit,
    onManualMatch: () -> Unit,
    onClearManualBinding: () -> Unit,
    onTogglePinned: () -> Unit,
    onSetCollections: (Set<String>) -> Unit,
    onNewCollection: () -> Unit,
) {
    val palette = LocalLrcHudPalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val selectedIds = collections.filter { work.id in it.workIds }.mapTo(mutableSetOf()) { it.id }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.surface,
        contentColor = palette.text,
        dragHandle = { Box(Modifier.padding(top = 10.dp, bottom = 5.dp).width(36.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(palette.muted.copy(alpha = 0.45f))) },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 23.dp)
                .padding(bottom = 28.dp),
        ) {
            Text(work.name, color = palette.headline, fontFamily = FontFamily.Serif, fontWeight = FontWeight.SemiBold, fontSize = 21.sp, lineHeight = 28.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(4.dp))
            Text(
                buildString {
                    append("${work.subtitles.size} 字幕")
                    if (work.galleryFiles.isNotEmpty()) append(" · ${work.galleryFiles.size} 张图片")
                },
                color = palette.muted,
                fontSize = 11.5.sp,
            )
            if (isActive) {
                Spacer(Modifier.height(12.dp))
                Surface(shape = RoundedCornerShape(15.dp), color = palette.accentStrong.copy(alpha = 0.11f), border = BorderStroke(1.dp, palette.accentStrong.copy(alpha = 0.24f))) {
                    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 13.dp, vertical = 10.dp)) {
                        val matched = WorkSubtitleMatcher.match(currentTitle, work)
                        val bindingKey = currentTitle?.takeIf { it.isNotBlank() }?.let(WorkSubtitleMatcher::bindingKey)
                        val hasManual = bindingKey != null && work.manualBindings.containsKey(bindingKey)
                        Text(
                            text = when {
                                currentTitle == null -> "等待 DLsite Sound 播放…"
                                matched == null -> "未匹配字幕"
                                hasManual -> "已手动匹配：${matched.fileName}"
                                else -> "已匹配：${matched.fileName}"
                            },
                            color = palette.accentStrong,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (currentTitle != null && serviceRunning) {
                            Spacer(Modifier.height(5.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TextButton(
                                    onClick = onManualMatch,
                                    enabled = !busy,
                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                                    colors = ButtonDefaults.textButtonColors(contentColor = palette.text),
                                ) { Text(if (matched == null) "手动匹配" else "更换匹配", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold) }
                                if (hasManual) {
                                    TextButton(
                                        onClick = onClearManualBinding,
                                        enabled = !busy,
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                        colors = ButtonDefaults.textButtonColors(contentColor = palette.muted),
                                    ) { Text("恢复自动", fontSize = 11.5.sp) }
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                collections.forEach { collection ->
                    val checked = collection.id in selectedIds
                    CollectionTogglePill(
                        text = (if (checked) "✓ " else "") + collection.name,
                        checked = checked,
                        enabled = !busy,
                        palette = palette,
                        onClick = { onSetCollections(if (checked) selectedIds - collection.id else selectedIds + collection.id) },
                    )
                }
                CollectionTogglePill(text = "＋ 新建", checked = false, enabled = !busy, palette = palette, outlinedOnly = true, onClick = onNewCollection)
            }
            Spacer(Modifier.height(12.dp))
            Box(Modifier.fillMaxWidth().height(1.dp).background(palette.line.copy(alpha = 0.55f)))
            SheetActionRow(if (work.galleryFiles.isEmpty()) "添加作品图片" else "查看封面与图库", enabled = !busy, palette = palette, onClick = onPreview)
            SheetActionRow(if (work.pinnedAtMs > 0L) "取消置顶" else "置顶", enabled = !busy, palette = palette, onClick = onTogglePinned)
            if (isActive) SheetActionRow("停止跟随", enabled = !busy, palette = palette, onClick = onStop)
            SheetActionRow("重命名", enabled = !busy, palette = palette, onClick = onRename)
            SheetActionRow("重新扫描文件夹", enabled = !busy, palette = palette, onClick = onRescan)
            SheetActionRow("删除作品", enabled = !busy, palette = palette, destructive = true, onClick = onDelete)
        }
    }
}

@Composable
private fun CollectionTogglePill(
    text: String,
    checked: Boolean,
    enabled: Boolean,
    palette: LrcHudPalette,
    onClick: () -> Unit,
    outlinedOnly: Boolean = false,
) {
    val shape = RoundedCornerShape(50)
    Box(
        modifier = Modifier
            .clip(shape)
            .background(if (checked) palette.accentStrong else Color.Transparent)
            .border(1.dp, if (outlinedOnly || checked) palette.accentStrong.copy(alpha = 0.72f) else palette.themeBorder, shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Text(text, color = if (checked) palette.buttonContent else if (outlinedOnly) palette.accentStrong else palette.text, fontSize = 12.5.sp, fontWeight = if (checked || outlinedOnly) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun SheetActionRow(
    label: String,
    enabled: Boolean,
    palette: LrcHudPalette,
    onClick: () -> Unit,
    destructive: Boolean = false,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, modifier = Modifier.weight(1f), color = if (destructive) dangerColor(palette) else palette.text, fontSize = 14.5.sp, fontWeight = if (destructive) FontWeight.Medium else FontWeight.Normal)
        Text("›", color = palette.muted.copy(alpha = 0.65f), fontSize = 20.sp)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CollectionsSheet(
    works: List<Work>,
    collections: List<WorkCollection>,
    selectedId: String?,
    busy: Boolean,
    onDismiss: () -> Unit,
    onSelect: (String?) -> Unit,
    onAddWorks: (String) -> Unit,
    onNew: () -> Unit,
    onEdit: (String) -> Unit,
) {
    val palette = LocalLrcHudPalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val uncategorized = works.count { isUncategorized(it, collections) }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = palette.surface, contentColor = palette.text, dragHandle = { Box(Modifier.padding(top = 10.dp, bottom = 5.dp).width(36.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(palette.muted.copy(alpha = 0.45f))) }) {
        Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp).padding(bottom = 24.dp)) {
            Text("收藏夹", color = palette.headline, fontFamily = FontFamily.Serif, fontWeight = FontWeight.SemiBold, fontSize = 21.sp)
            Spacer(Modifier.height(9.dp))
            CollectionChoiceRow(label = "全部作品", count = works.size, selected = selectedId == null, palette = palette, enabled = !busy, onClick = { onSelect(null) })
            if (uncategorized > 0) {
                CollectionChoiceRow(label = "未分类", count = uncategorized, selected = selectedId == UNCATEGORIZED_COLLECTION_KEY, palette = palette, enabled = !busy, onClick = { onSelect(UNCATEGORIZED_COLLECTION_KEY) })
            }
            collections.forEach { collection ->
                CollectionChoiceRow(
                    label = collection.name,
                    count = works.count { it.id in collection.workIds },
                    selected = selectedId == collection.id,
                    palette = palette,
                    enabled = !busy,
                    onClick = { onSelect(collection.id) },
                    onAdd = { onAddWorks(collection.id) },
                    onEdit = { onEdit(collection.id) },
                )
            }
            Spacer(Modifier.height(9.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.accentStrong.copy(alpha = 0.10f))
                    .border(1.dp, palette.accentStrong.copy(alpha = 0.24f), RoundedCornerShape(14.dp))
                    .clickable(enabled = !busy, role = Role.Button, onClick = onNew)
                    .padding(horizontal = 17.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Text("＋", color = palette.accentStrong, fontSize = 19.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.width(7.dp))
                Text("新建收藏夹", color = palette.accentStrong, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun CollectionChoiceRow(
    label: String,
    count: Int,
    selected: Boolean,
    palette: LrcHudPalette,
    enabled: Boolean,
    onClick: () -> Unit,
    onAdd: (() -> Unit)? = null,
    onEdit: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(enabled = enabled, role = Role.Button, onClick = onClick).padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.size(28.dp), contentAlignment = Alignment.Center) {
            if (selected) Text("✓", color = palette.accentStrong, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
        Text(label, modifier = Modifier.weight(1f).padding(start = 4.dp, top = 10.dp, bottom = 10.dp), color = if (selected) palette.headline else palette.text, fontFamily = if (selected) FontFamily.Serif else FontFamily.Default, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(count.toString(), modifier = Modifier.padding(end = 4.dp), color = palette.muted, fontSize = 12.sp)
        if (onAdd != null) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.accentStrong.copy(alpha = 0.11f))
                    .border(1.dp, palette.accentStrong.copy(alpha = 0.28f), RoundedCornerShape(12.dp))
                    .clickable(enabled = enabled, role = Role.Button, onClick = onAdd)
                    .semantics { contentDescription = "向收藏夹${label}添加作品" },
                contentAlignment = Alignment.Center,
            ) { Text("＋", color = palette.accentStrong, fontSize = 21.sp, fontWeight = FontWeight.Medium) }
        }
        if (onEdit != null) {
            Box(
                modifier = Modifier.size(44.dp).clip(CircleShape).clickable(enabled = enabled, role = Role.Button, onClick = onEdit).semantics { contentDescription = "编辑收藏夹$label" },
                contentAlignment = Alignment.Center,
            ) { Text("⋯", color = palette.muted, fontSize = 19.sp) }
        } else {
            Spacer(Modifier.width(12.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddWorksToCollectionSheet(
    collection: WorkCollection,
    works: List<Work>,
    busy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (Set<String>) -> Unit,
) {
    val palette = LocalLrcHudPalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val candidates = remember(works, collection.id, collection.workIds) {
        works
            .filterNot { it.id in collection.workIds }
            .sortedWith(compareByDescending<Work> { it.pinnedAtMs > 0L }.thenBy { it.name.lowercase() })
    }
    var selected by remember(collection.id) { mutableStateOf<Set<String>>(emptySet()) }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.surface,
        contentColor = palette.text,
        dragHandle = { Box(Modifier.padding(top = 10.dp, bottom = 5.dp).width(36.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(palette.muted.copy(alpha = 0.45f))) },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp)
                .padding(bottom = 26.dp),
        ) {
            Text("添加到「${collection.name}」", color = palette.headline, fontFamily = FontFamily.Serif, fontWeight = FontWeight.SemiBold, fontSize = 21.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(4.dp))
            Text(
                if (candidates.isEmpty()) "所有作品都已在这里" else "${candidates.size} 部作品可选 · 可多选",
                color = palette.muted,
                fontSize = 11.5.sp,
            )
            Spacer(Modifier.height(8.dp))
            candidates.forEach { work ->
                val checked = work.id in selected
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(13.dp))
                        .clickable(enabled = !busy, role = Role.Checkbox) {
                            selected = if (checked) selected - work.id else selected + work.id
                        }
                        .padding(horizontal = 4.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(25.dp)
                            .clip(CircleShape)
                            .background(if (checked) palette.accentStrong else Color.Transparent)
                            .border(1.3.dp, if (checked) palette.accentStrong else palette.muted.copy(alpha = 0.7f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) { if (checked) Text("✓", color = palette.buttonContent, fontSize = 14.sp, fontWeight = FontWeight.Bold) }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(work.name, color = palette.text, fontFamily = FontFamily.Serif, fontWeight = FontWeight.SemiBold, fontSize = 14.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            buildString {
                                append("${work.subtitles.size} 字幕")
                                if (work.galleryFiles.isNotEmpty()) append(" · ${work.galleryFiles.size} 图")
                            },
                            color = palette.muted,
                            fontSize = 10.5.sp,
                        )
                    }
                }
            }
            if (candidates.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = { onConfirm(selected) },
                    enabled = selected.isNotEmpty() && !busy,
                    modifier = Modifier.fillMaxWidth().height(46.dp),
                    shape = RoundedCornerShape(15.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.buttonBackground, contentColor = palette.buttonContent),
                ) { Text(if (selected.isEmpty()) "选择要添加的作品" else "添加到「${collection.name}」 · ${selected.size}", fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DisplayOptionsSheet(
    sortMode: WorksSortMode,
    viewMode: WorksViewMode,
    onDismiss: () -> Unit,
    onSort: (WorksSortMode) -> Unit,
    onView: (WorksViewMode) -> Unit,
) {
    val palette = LocalLrcHudPalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = palette.surface, contentColor = palette.text, dragHandle = { Box(Modifier.padding(top = 10.dp, bottom = 5.dp).width(36.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(palette.muted.copy(alpha = 0.45f))) }) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp).padding(bottom = 26.dp)) {
            Text("显示与排序", color = palette.headline, fontFamily = FontFamily.Serif, fontWeight = FontWeight.SemiBold, fontSize = 21.sp)
            Spacer(Modifier.height(9.dp))
            WorksSortMode.entries.forEach { option ->
                Row(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(11.dp)).clickable(role = Role.Button) { onSort(option) }.padding(vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(modifier = Modifier.size(28.dp), contentAlignment = Alignment.Center) {
                        if (option == sortMode) Text("✓", color = palette.accentStrong, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }
                    Text(option.label, modifier = Modifier.weight(1f).padding(start = 4.dp, top = 9.dp, bottom = 9.dp), color = if (option == sortMode) palette.headline else palette.text, fontSize = 14.5.sp, fontWeight = if (option == sortMode) FontWeight.SemiBold else FontWeight.Normal)
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                ViewModeChoice("列表", viewMode == WorksViewMode.LIST, palette, Modifier.weight(1f)) { onView(WorksViewMode.LIST) }
                ViewModeChoice("封面", viewMode == WorksViewMode.GRID, palette, Modifier.weight(1f)) { onView(WorksViewMode.GRID) }
            }
            Spacer(Modifier.height(13.dp))
            Text("长按任意作品可批量整理", color = palette.muted, fontSize = 11.sp)
        }
    }
}

@Composable
private fun ViewModeChoice(label: String, selected: Boolean, palette: LrcHudPalette, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(15.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(if (selected) palette.accentStrong.copy(alpha = 0.18f) else Color.Transparent)
            .border(1.dp, if (selected) palette.accentStrong else palette.themeBorder, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 11.dp),
        contentAlignment = Alignment.Center,
    ) { Text((if (selected) "✓ " else "") + label, color = if (selected) palette.accentStrong else palette.text, fontSize = 13.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BatchAddToCollectionsSheet(
    collections: List<WorkCollection>,
    count: Int,
    selectedIds: Set<String>,
    busy: Boolean,
    onDismiss: () -> Unit,
    onChoose: (String) -> Unit,
) {
    val palette = LocalLrcHudPalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = palette.surface, contentColor = palette.text, dragHandle = { Box(Modifier.padding(top = 10.dp, bottom = 5.dp).width(36.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(palette.muted.copy(alpha = 0.45f))) }) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp).padding(bottom = 26.dp)) {
            Text("收藏到…", color = palette.headline, fontFamily = FontFamily.Serif, fontWeight = FontWeight.SemiBold, fontSize = 21.sp)
            Spacer(Modifier.height(3.dp))
            Text("$count 部作品", color = palette.muted, fontSize = 11.5.sp)
            Spacer(Modifier.height(10.dp))
            if (collections.isEmpty()) {
                Text("还没有收藏夹，请回到作品库点收藏夹按钮新建。", color = palette.muted, fontSize = 13.sp, lineHeight = 20.sp)
            } else {
                collections.forEach { collection ->
                    val alreadyIn = selectedIds.count { it in collection.workIds }
                    val allAlreadyIn = count > 0 && alreadyIn == count
                    val remaining = (count - alreadyIn).coerceAtLeast(0)
                    Row(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(enabled = !busy && !allAlreadyIn, role = Role.Button) { onChoose(collection.id) }.padding(vertical = 13.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(collection.name, modifier = Modifier.weight(1f), color = if (allAlreadyIn) palette.muted else palette.text, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            when {
                                allAlreadyIn -> "✓ 已在"
                                alreadyIn > 0 -> "加入其余 $remaining 部"
                                else -> "加入"
                            },
                            color = if (allAlreadyIn) palette.muted else palette.accentStrong,
                            fontSize = 12.sp,
                            fontWeight = if (allAlreadyIn) FontWeight.Normal else FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CollectionNameDialog(
    title: String,
    initialName: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var name by rememberSaveable(initialName) { mutableStateOf(initialName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(value = name, onValueChange = { name = it.take(32) }, singleLine = true, label = { Text("名称") }, placeholder = { Text("例如：睡前循环") }, modifier = Modifier.fillMaxWidth())
        },
        confirmButton = { TextButton(onClick = { onConfirm(name.trim()) }, enabled = name.isNotBlank()) { Text(confirmLabel) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}

@Composable
private fun RenameCollectionDialog(
    collection: WorkCollection,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
    onDelete: () -> Unit,
) {
    var name by rememberSaveable(collection.id) { mutableStateOf(collection.name) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("编辑收藏夹") },
        text = { OutlinedTextField(value = name, onValueChange = { name = it.take(32) }, singleLine = true, label = { Text("名称") }, modifier = Modifier.fillMaxWidth()) },
        confirmButton = { TextButton(onClick = { onSave(name.trim()) }, enabled = name.isNotBlank()) { Text("保存") } },
        dismissButton = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onDelete) { Text("删除", color = dangerColor(LocalLrcHudPalette.current)) }
                TextButton(onClick = onDismiss) { Text("取消") }
            }
        },
    )
}
