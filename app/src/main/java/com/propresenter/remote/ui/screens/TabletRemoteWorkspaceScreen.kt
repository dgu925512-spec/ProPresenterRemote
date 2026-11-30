package com.propresenter.remote.ui.screens

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.NavigateBefore
import androidx.compose.material.icons.automirrored.rounded.NavigateNext
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Slideshow
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.ViewQuilt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.propresenter.remote.data.security.SessionManager
import com.propresenter.remote.domain.model.AudienceLook
import com.propresenter.remote.domain.model.PlaylistNode
import com.propresenter.remote.domain.model.SlideItem
import com.propresenter.remote.ui.state.RemoteUiState
import com.propresenter.remote.ui.state.SidebarTab
import com.propresenter.remote.ui.theme.AudienceActiveGreen
import com.propresenter.remote.ui.theme.ClearDangerRed
import com.propresenter.remote.ui.theme.LiveSelectionBlue
import com.propresenter.remote.ui.theme.LiveSelectionBlueBright
import com.propresenter.remote.ui.theme.LiveSelectionGlow
import com.propresenter.remote.ui.theme.StageActiveAmber

@Composable
fun TabletRemoteWorkspaceScreen(
    uiState: RemoteUiState,
    thumbnails: Map<String, ImageBitmap>,
    liveSlideIndexForCurrentPresentation: Int?,
    onSelectSidebarTab: (SidebarTab) -> Unit,
    onToggleLibraryFolder: (String) -> Unit,
    onTogglePlaylistGroup: (String) -> Unit,
    onSelectPlaylist: (String) -> Unit,
    onOpenPresentation: (String) -> Unit,
    onVisibleSlidesChanged: (List<Int>) -> Unit,
    onTriggerSlide: (Int) -> Unit,
    onPreviousSlide: () -> Unit,
    onNextSlide: () -> Unit,
    onTriggerLive: () -> Unit,
    onStopClearAll: () -> Unit,
    onToggleAudienceScreens: (Boolean) -> Unit,
    onToggleStageScreens: (Boolean) -> Unit,
    onSelectAudienceLook: (String) -> Unit,
    onDisconnect: () -> Unit,
    onDismissBanner: () -> Unit,
    modifier: Modifier = Modifier
) {
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.transientBannerMessage) {
        val msg = uiState.transientBannerMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        onDismissBanner()
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            WorkspaceTopBar(
                uiState = uiState,
                onSelectAudienceLook = onSelectAudienceLook,
                onDisconnect = onDisconnect
            )
        }
    ) { innerPadding ->
        if (isLandscape) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                NavigationSidebar(
                    uiState = uiState,
                    onSelectTab = onSelectSidebarTab,
                    onToggleLibraryFolder = onToggleLibraryFolder,
                    onTogglePlaylistGroup = onTogglePlaylistGroup,
                    onSelectPlaylist = onSelectPlaylist,
                    onOpenPresentation = onOpenPresentation,
                    modifier = Modifier
                        .width(280.dp)
                        .fillMaxHeight()
                )

                VerticalDivider(color = MaterialTheme.colorScheme.outline)

                SlideGridWorkspace(
                    uiState = uiState,
                    thumbnails = thumbnails,
                    liveSlideIndex = liveSlideIndexForCurrentPresentation,
                    gridColumns = 3,
                    onVisibleSlidesChanged = onVisibleSlidesChanged,
                    onTriggerSlide = onTriggerSlide,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )

                VerticalDivider(color = MaterialTheme.colorScheme.outline)

                RightControlPanel(
                    uiState = uiState,
                    onPreviousSlide = onPreviousSlide,
                    onNextSlide = onNextSlide,
                    onTriggerLive = onTriggerLive,
                    onStopClearAll = onStopClearAll,
                    onToggleAudienceScreens = onToggleAudienceScreens,
                    onToggleStageScreens = onToggleStageScreens,
                    modifier = Modifier
                        .width(260.dp)
                        .fillMaxHeight()
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                CompactPortraitControlStrip(
                    uiState = uiState,
                    onPreviousSlide = onPreviousSlide,
                    onNextSlide = onNextSlide,
                    onTriggerLive = onTriggerLive,
                    onStopClearAll = onStopClearAll,
                    onToggleAudienceScreens = onToggleAudienceScreens,
                    onToggleStageScreens = onToggleStageScreens
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                Row(modifier = Modifier.weight(1f)) {
                    NavigationSidebar(
                        uiState = uiState,
                        onSelectTab = onSelectSidebarTab,
                        onToggleLibraryFolder = onToggleLibraryFolder,
                        onTogglePlaylistGroup = onTogglePlaylistGroup,
                        onSelectPlaylist = onSelectPlaylist,
                        onOpenPresentation = onOpenPresentation,
                        modifier = Modifier
                            .width(230.dp)
                            .fillMaxHeight()
                    )

                    VerticalDivider(color = MaterialTheme.colorScheme.outline)

                    SlideGridWorkspace(
                        uiState = uiState,
                        thumbnails = thumbnails,
                        liveSlideIndex = liveSlideIndexForCurrentPresentation,
                        gridColumns = 2,
                        onVisibleSlidesChanged = onVisibleSlidesChanged,
                        onTriggerSlide = onTriggerSlide,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
            }
        }
    }
}

@Composable
private fun WorkspaceTopBar(
    uiState: RemoteUiState,
    onSelectAudienceLook: (String) -> Unit,
    onDisconnect: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(AudienceActiveGreen)
                    )
                    Column {
                        Text(
                            text = uiState.serverInfo?.hostDescription?.ifBlank { "ProPresenter 7.15" }
                                ?: "ProPresenter 7.15",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "${uiState.activeConfig?.baseUrl.orEmpty()} • 라이브: ${uiState.liveStatus.activePresentationName ?: "대기 중"}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AudienceLookSelector(
                        looks = uiState.audienceLooks,
                        currentLookUuid = uiState.liveStatus.currentLookUuid,
                        onSelectLook = onSelectAudienceLook
                    )

                    OutlinedButton(
                        onClick = onDisconnect,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LinkOff,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("연결 해제")
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
        }
    }
}

@Composable
private fun AudienceLookSelector(
    looks: List<AudienceLook>,
    currentLookUuid: String?,
    onSelectLook: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val activeLookName = looks.firstOrNull { it.uuid == currentLookUuid }?.name
        ?: looks.firstOrNull()?.name
        ?: "Audience Look"

    Box {
        FilledTonalButton(
            onClick = { if (looks.isNotEmpty()) expanded = true },
            shape = RoundedCornerShape(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.ViewQuilt,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Look: $activeLookName",
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Icon(
                imageVector = Icons.Rounded.ArrowDropDown,
                contentDescription = null
            )
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            looks.forEach { look ->
                val isSelected = look.uuid == currentLookUuid
                DropdownMenuItem(
                    text = {
                        Text(
                            text = look.name,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSelected) LiveSelectionBlueBright else MaterialTheme.colorScheme.onSurface
                        )
                    },
                    onClick = {
                        expanded = false
                        onSelectLook(look.uuid)
                    }
                )
            }
        }
    }
}

@Composable
private fun NavigationSidebar(
    uiState: RemoteUiState,
    onSelectTab: (SidebarTab) -> Unit,
    onToggleLibraryFolder: (String) -> Unit,
    onTogglePlaylistGroup: (String) -> Unit,
    onSelectPlaylist: (String) -> Unit,
    onOpenPresentation: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            TabRow(
                selectedTabIndex = uiState.selectedSidebarTab.ordinal,
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                Tab(
                    selected = uiState.selectedSidebarTab == SidebarTab.PLAYLISTS,
                    onClick = { onSelectTab(SidebarTab.PLAYLISTS) },
                    text = { Text("Playlists (${uiState.playlists.size})") },
                    icon = { Icon(Icons.Rounded.QueueMusic, contentDescription = null, modifier = Modifier.size(18.dp)) }
                )
                Tab(
                    selected = uiState.selectedSidebarTab == SidebarTab.LIBRARIES,
                    onClick = { onSelectTab(SidebarTab.LIBRARIES) },
                    text = { Text("Library (${uiState.libraries.size})") },
                    icon = { Icon(Icons.Rounded.Folder, contentDescription = null, modifier = Modifier.size(18.dp)) }
                )
            }

            if (uiState.selectedSidebarTab == SidebarTab.PLAYLISTS) {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(uiState.playlists, key = { it.uuid }) { node ->
                        PlaylistTreeNodeItem(
                            node = node,
                            depth = 0,
                            expandedGroups = uiState.expandedPlaylistGroupUuids,
                            selectedPlaylistUuid = uiState.selectedPlaylistUuid,
                            onToggleGroup = onTogglePlaylistGroup,
                            onSelectPlaylist = onSelectPlaylist
                        )
                    }

                    if (uiState.playlistEntries.isNotEmpty()) {
                        item {
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 8.dp),
                                color = MaterialTheme.colorScheme.outline
                            )
                            Text(
                                text = "플레이리스트 항목",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        items(uiState.playlistEntries, key = { "${it.uuid}_${it.index}" }) { entry ->
                            val targetPresUuid = entry.presentationUuid
                            val isSelected = targetPresUuid != null && targetPresUuid == uiState.selectedPresentation?.uuid
                            SidebarSelectableRow(
                                title = entry.name,
                                subtitle = entry.itemType,
                                isSelected = isSelected,
                                enabled = targetPresUuid != null,
                                onClick = { if (targetPresUuid != null) onOpenPresentation(targetPresUuid) }
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(uiState.libraries, key = { it.uuid }) { folder ->
                        val isExpanded = uiState.expandedLibraryUuid == folder.uuid
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isExpanded) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onToggleLibraryFolder(folder.uuid) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Folder,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = folder.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = null
                                )
                            }
                        }

                        if (isExpanded) {
                            val children = uiState.libraryItemsMap[folder.uuid].orEmpty()
                            Column(
                                modifier = Modifier.padding(start = 14.dp, top = 2.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                children.forEach { presItem ->
                                    SidebarSelectableRow(
                                        title = presItem.name,
                                        subtitle = null,
                                        isSelected = presItem.uuid == uiState.selectedPresentation?.uuid,
                                        enabled = true,
                                        onClick = { onOpenPresentation(presItem.uuid) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaylistTreeNodeItem(
    node: PlaylistNode,
    depth: Int,
    expandedGroups: Set<String>,
    selectedPlaylistUuid: String?,
    onToggleGroup: (String) -> Unit,
    onSelectPlaylist: (String) -> Unit
) {
    val indent = (depth * 14).dp
    if (node.isGroup) {
        val isExpanded = node.uuid in expandedGroups
        Column(modifier = Modifier.padding(start = indent)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onToggleGroup(node.uuid) }
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = node.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }
            if (isExpanded) {
                node.children.forEach { child ->
                    PlaylistTreeNodeItem(
                        node = child,
                        depth = depth + 1,
                        expandedGroups = expandedGroups,
                        selectedPlaylistUuid = selectedPlaylistUuid,
                        onToggleGroup = onToggleGroup,
                        onSelectPlaylist = onSelectPlaylist
                    )
                }
            }
        }
    } else {
        val isSelected = node.uuid == selectedPlaylistUuid
        Box(modifier = Modifier.padding(start = indent)) {
            SidebarSelectableRow(
                title = node.name,
                subtitle = null,
                isSelected = isSelected,
                enabled = true,
                onClick = { onSelectPlaylist(node.uuid) }
            )
        }
    }
}

@Composable
private fun SidebarSelectableRow(
    title: String,
    subtitle: String?,
    isSelected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val bgColor = if (isSelected) LiveSelectionBlue.copy(alpha = 0.25f) else Color.Transparent
    val borderStroke = if (isSelected) BorderStroke(1.dp, LiveSelectionBlueBright) else null

    Surface(
        shape = RoundedCornerShape(8.dp),
        color = bgColor,
        border = borderStroke,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Slideshow,
                contentDescription = null,
                tint = if (isSelected) LiveSelectionBlueBright else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun SlideGridWorkspace(
    uiState: RemoteUiState,
    thumbnails: Map<String, ImageBitmap>,
    liveSlideIndex: Int?,
    gridColumns: Int,
    onVisibleSlidesChanged: (List<Int>) -> Unit,
    onTriggerSlide: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val presentation = uiState.selectedPresentation
    val gridState = rememberLazyGridState()
    val sessionTokenId = SessionManager.activeSession.value?.sessionTokenId.orEmpty()

    val visibleSlideIndices by remember(presentation?.uuid) {
        derivedStateOf {
            gridState.layoutInfo.visibleItemsInfo.map { it.index }
        }
    }

    LaunchedEffect(presentation?.uuid, visibleSlideIndices) {
        if (presentation != null && visibleSlideIndices.isNotEmpty()) {
            onVisibleSlidesChanged(visibleSlideIndices)
        }
    }

    Box(
        modifier = modifier
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp)
    ) {
        when {
            uiState.isLoadingPresentation -> {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            }

            presentation == null -> {
                Text(
                    text = "좌측 Playlists 또는 Library에서 프레젠테이션을 선택하세요.",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            else -> {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = presentation.name,
                            style = MaterialTheme.typography.headlineSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "총 ${presentation.slides.size}개 슬라이드 (720px)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    LazyVerticalGrid(
                        state = gridState,
                        columns = GridCells.Fixed(gridColumns),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(
                            items = presentation.slides,
                            key = { "${presentation.uuid}_${it.index}" }
                        ) { slide ->
                            val cacheKey = "$sessionTokenId|${presentation.uuid}|${slide.index}|720"
                            val bitmap = thumbnails[cacheKey]
                            val isLiveSelected = liveSlideIndex != null && liveSlideIndex == slide.index

                            SlideThumbnailCard(
                                slide = slide,
                                thumbnail = bitmap,
                                isLiveSelected = isLiveSelected,
                                onClick = { onTriggerSlide(slide.index) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SlideThumbnailCard(
    slide: SlideItem,
    thumbnail: ImageBitmap?,
    isLiveSelected: Boolean,
    onClick: () -> Unit
) {
    val borderWidth = if (isLiveSelected) 3.5.dp else 1.dp
    val borderColor = if (isLiveSelected) LiveSelectionBlueBright else MaterialTheme.colorScheme.outline
    val containerColor = if (isLiveSelected) LiveSelectionGlow else MaterialTheme.colorScheme.surface

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        modifier = Modifier
            .fillMaxWidth()
            .border(borderWidth, borderColor, RoundedCornerShape(12.dp))
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(Color.Black),
                contentAlignment = Alignment.Center
            ) {
                if (thumbnail != null) {
                    Image(
                        bitmap = thumbnail,
                        contentDescription = "슬라이드 ${slide.index + 1}",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text(
                        text = slide.text.ifBlank { "Slide ${slide.index + 1}" },
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.85f),
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(12.dp)
                    )
                }

                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (isLiveSelected) LiveSelectionBlue else Color.Black.copy(alpha = 0.72f)
                    ) {
                        Text(
                            text = "${slide.index + 1}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }

                    if (isLiveSelected) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = LiveSelectionBlueBright
                        ) {
                            Text(
                                text = "LIVE",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = slide.label.ifBlank { "슬라이드 ${slide.index + 1}" },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (isLiveSelected) FontWeight.Bold else FontWeight.Medium,
                    color = if (isLiveSelected) LiveSelectionBlueBright else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun RightControlPanel(
    uiState: RemoteUiState,
    onPreviousSlide: () -> Unit,
    onNextSlide: () -> Unit,
    onTriggerLive: () -> Unit,
    onStopClearAll: () -> Unit,
    onToggleAudienceScreens: (Boolean) -> Unit,
    onToggleStageScreens: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "슬라이드 전송 제어",
                style = MaterialTheme.typography.titleMedium
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilledTonalButton(
                    onClick = onPreviousSlide,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.NavigateBefore, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("이전")
                }

                FilledTonalButton(
                    onClick = onNextSlide,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                ) {
                    Text("다음")
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(Icons.AutoMirrored.Rounded.NavigateNext, contentDescription = null)
                }
            }

            Button(
                onClick = onTriggerLive,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = LiveSelectionBlue,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("라이브 / 트리거 (Live)", fontWeight = FontWeight.Bold)
            }

            Button(
                onClick = onStopClearAll,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ClearDangerRed,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Icon(Icons.Rounded.StopCircle, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("중지 / 전체 클리어", fontWeight = FontWeight.Bold)
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline)

            Text(
                text = "출력 스크린 제어",
                style = MaterialTheme.typography.titleMedium
            )

            OutputToggleCard(
                title = "Audience 출력",
                subtitle = if (uiState.liveStatus.audienceScreensEnabled) "송출 ON" else "블랙아웃 OFF",
                checked = uiState.liveStatus.audienceScreensEnabled,
                accentColor = AudienceActiveGreen,
                icon = Icons.Rounded.Tv,
                onCheckedChange = onToggleAudienceScreens
            )

            OutputToggleCard(
                title = "Stage 출력",
                subtitle = if (uiState.liveStatus.stageScreensEnabled) "송출 ON" else "비활성 OFF",
                checked = uiState.liveStatus.stageScreensEnabled,
                accentColor = StageActiveAmber,
                icon = Icons.Rounded.DesktopWindows,
                onCheckedChange = onToggleStageScreens
            )
        }
    }
}

@Composable
private fun OutputToggleCard(
    title: String,
    subtitle: String,
    checked: Boolean,
    accentColor: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onCheckedChange: (Boolean) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, if (checked) accentColor else MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (checked) accentColor else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Column {
                    Text(text = title, style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (checked) accentColor else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange
            )
        }
    }
}

@Composable
private fun CompactPortraitControlStrip(
    uiState: RemoteUiState,
    onPreviousSlide: () -> Unit,
    onNextSlide: () -> Unit,
    onTriggerLive: () -> Unit,
    onStopClearAll: () -> Unit,
    onToggleAudienceScreens: (Boolean) -> Unit,
    onToggleStageScreens: (Boolean) -> Unit
) {
    Surface(color = MaterialTheme.colorScheme.surface) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(onClick = onPreviousSlide) {
                Icon(Icons.AutoMirrored.Rounded.NavigateBefore, contentDescription = "이전")
            }
            IconButton(onClick = onNextSlide) {
                Icon(Icons.AutoMirrored.Rounded.NavigateNext, contentDescription = "다음")
            }
            Button(
                onClick = onTriggerLive,
                colors = ButtonDefaults.buttonColors(containerColor = LiveSelectionBlue)
            ) {
                Text("Live")
            }
            Button(
                onClick = onStopClearAll,
                colors = ButtonDefaults.buttonColors(containerColor = ClearDangerRed)
            ) {
                Text("Clear")
            }
            Spacer(modifier = Modifier.weight(1f))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Audience", style = MaterialTheme.typography.labelMedium)
                Spacer(modifier = Modifier.width(4.dp))
                Switch(
                    checked = uiState.liveStatus.audienceScreensEnabled,
                    onCheckedChange = onToggleAudienceScreens
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Stage", style = MaterialTheme.typography.labelMedium)
                Spacer(modifier = Modifier.width(4.dp))
                Switch(
                    checked = uiState.liveStatus.stageScreensEnabled,
                    onCheckedChange = onToggleStageScreens
                )
            }
        }
    }
}
