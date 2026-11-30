package com.propresenter.remote.ui.state

import com.propresenter.remote.domain.model.AudienceLook
import com.propresenter.remote.domain.model.ConnectionConfig
import com.propresenter.remote.domain.model.LibraryFolder
import com.propresenter.remote.domain.model.LibraryPresentationItem
import com.propresenter.remote.domain.model.LivePlaybackStatus
import com.propresenter.remote.domain.model.PlaylistEntry
import com.propresenter.remote.domain.model.PlaylistNode
import com.propresenter.remote.domain.model.PresentationDetail
import com.propresenter.remote.domain.model.ServerInfo

enum class SidebarTab {
    LIBRARIES,
    PLAYLISTS
}

data class RemoteUiState(
    val hostInput: String = "",
    val portInput: String = "50001",
    val useTls: Boolean = false,
    val allowSelfSignedCerts: Boolean = true,
    val isConnecting: Boolean = false,
    val connectionError: String? = null,

    val isConnected: Boolean = false,
    val activeConfig: ConnectionConfig? = null,
    val serverInfo: ServerInfo? = null,

    val selectedSidebarTab: SidebarTab = SidebarTab.PLAYLISTS,
    val libraries: List<LibraryFolder> = emptyList(),
    val expandedLibraryUuid: String? = null,
    val libraryItemsMap: Map<String, List<LibraryPresentationItem>> = emptyMap(),
    val playlists: List<PlaylistNode> = emptyList(),
    val expandedPlaylistGroupUuids: Set<String> = emptySet(),
    val selectedPlaylistUuid: String? = null,
    val playlistEntries: List<PlaylistEntry> = emptyList(),
    val isLoadingSidebarContent: Boolean = false,

    val selectedPresentation: PresentationDetail? = null,
    val isLoadingPresentation: Boolean = false,

    val liveStatus: LivePlaybackStatus = LivePlaybackStatus(
        activePresentationUuid = null,
        activePresentationName = null,
        activePresentationPath = null,
        activeSlideIndex = null,
        audienceScreensEnabled = true,
        stageScreensEnabled = true,
        currentLookUuid = null
    ),
    val audienceLooks: List<AudienceLook> = emptyList(),
    val transientBannerMessage: String? = null
)
