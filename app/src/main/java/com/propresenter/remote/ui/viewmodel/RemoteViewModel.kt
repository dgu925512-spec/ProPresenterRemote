package com.propresenter.remote.ui.viewmodel

import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.propresenter.remote.data.repository.ProPresenterRepository
import com.propresenter.remote.domain.model.ConnectionConfig
import com.propresenter.remote.domain.model.PlaylistNode
import com.propresenter.remote.domain.util.PresentationIdentifierNormalizer
import com.propresenter.remote.ui.state.RemoteUiState
import com.propresenter.remote.ui.state.SidebarTab
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class RemoteViewModel(
    private val repository: ProPresenterRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(RemoteUiState())
    val uiState: StateFlow<RemoteUiState> = _uiState.asStateFlow()

    val thumbnailsFlow: StateFlow<Map<String, ImageBitmap>> = repository.thumbnailLoader.thumbnails

    init {
        repository.pollingManager.liveStatus
            .onEach { status ->
                _uiState.update { it.copy(liveStatus = status) }
            }
            .launchIn(viewModelScope)
    }

    fun onHostChanged(value: String) {
        _uiState.update { it.copy(hostInput = value, connectionError = null) }
    }

    fun onPortChanged(value: String) {
        val digitsOnly = value.filter { it.isDigit() }.take(5)
        _uiState.update { it.copy(portInput = digitsOnly, connectionError = null) }
    }

    fun onUseTlsChanged(enabled: Boolean) {
        _uiState.update { it.copy(useTls = enabled, connectionError = null) }
    }

    fun onAllowSelfSignedChanged(allowed: Boolean) {
        _uiState.update { it.copy(allowSelfSignedCerts = allowed) }
    }

    fun connect(rawPassword: String) {
        val state = _uiState.value
        val host = state.hostInput.trim()
        if (host.isEmpty()) {
            _uiState.update { it.copy(connectionError = "Mac의 IP 주소 또는 호스트명을 입력하세요.") }
            return
        }

        val port = state.portInput.toIntOrNull()
        if (port == null || port !in 1..65535) {
            _uiState.update { it.copy(connectionError = "유효한 포트 번호(1~65535, 기본값 50001)를 입력하세요.") }
            return
        }

        val config = ConnectionConfig(
            host = host,
            port = port,
            useTls = state.useTls,
            allowSelfSignedCerts = state.allowSelfSignedCerts
        )

        viewModelScope.launch {
            _uiState.update { it.copy(isConnecting = true, connectionError = null) }

            val result = repository.connectAndLoadWorkspace(config, rawPassword)
            result.fold(
                onSuccess = { bundle ->
                    val defaultTab = if (bundle.playlists.isNotEmpty()) SidebarTab.PLAYLISTS else SidebarTab.LIBRARIES
                    val firstGroupUuids = bundle.playlists.filter { it.isGroup }.map { it.uuid }.toSet()

                    _uiState.update {
                        it.copy(
                            isConnecting = false,
                            isConnected = true,
                            activeConfig = config,
                            serverInfo = bundle.serverInfo,
                            selectedSidebarTab = defaultTab,
                            libraries = bundle.libraries,
                            playlists = bundle.playlists,
                            expandedPlaylistGroupUuids = firstGroupUuids,
                            audienceLooks = bundle.audienceLooks,
                            liveStatus = it.liveStatus.copy(
                                audienceScreensEnabled = bundle.audienceScreensEnabled,
                                stageScreensEnabled = bundle.stageScreensEnabled,
                                currentLookUuid = bundle.currentLookUuid
                            )
                        )
                    }

                    repository.startLivePolling { error ->
                        viewModelScope.launch {
                            _uiState.update {
                                it.copy(
                                    transientBannerMessage = "연결 불안정: ${error.localizedMessage ?: "재연결 필요"}"
                                )
                            }
                        }
                    }

                    val firstLeafPlaylist = findFirstLeafPlaylist(bundle.playlists)
                    if (firstLeafPlaylist != null) {
                        selectPlaylist(firstLeafPlaylist.uuid)
                    } else if (bundle.libraries.isNotEmpty()) {
                        toggleLibraryFolder(bundle.libraries.first().uuid)
                    }
                },
                onFailure = { throwable ->
                    _uiState.update {
                        it.copy(
                            isConnecting = false,
                            isConnected = false,
                            connectionError = throwable.message ?: "ProPresenter 연결에 실패했습니다."
                        )
                    }
                }
            )
        }
    }

    fun disconnect() {
        repository.disconnect()
        _uiState.update { prev ->
            RemoteUiState(
                hostInput = prev.hostInput,
                portInput = prev.portInput,
                useTls = prev.useTls,
                allowSelfSignedCerts = prev.allowSelfSignedCerts
            )
        }
    }

    fun selectSidebarTab(tab: SidebarTab) {
        _uiState.update { it.copy(selectedSidebarTab = tab) }
    }

    fun toggleLibraryFolder(libraryUuid: String) {
        val currentExpanded = _uiState.value.expandedLibraryUuid
        if (currentExpanded == libraryUuid) {
            _uiState.update { it.copy(expandedLibraryUuid = null) }
            return
        }

        _uiState.update { it.copy(expandedLibraryUuid = libraryUuid) }
        if (_uiState.value.libraryItemsMap.containsKey(libraryUuid)) return

        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingSidebarContent = true) }
            repository.getLibraryPresentations(libraryUuid).onSuccess { items ->
                _uiState.update {
                    it.copy(
                        libraryItemsMap = it.libraryItemsMap + (libraryUuid to items),
                        isLoadingSidebarContent = false
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isLoadingSidebarContent = false,
                        transientBannerMessage = err.message
                    )
                }
            }
        }
    }

    fun togglePlaylistGroup(groupUuid: String) {
        _uiState.update { state ->
            val updated = if (groupUuid in state.expandedPlaylistGroupUuids) {
                state.expandedPlaylistGroupUuids - groupUuid
            } else {
                state.expandedPlaylistGroupUuids + groupUuid
            }
            state.copy(expandedPlaylistGroupUuids = updated)
        }
    }

    fun selectPlaylist(playlistUuid: String) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    selectedPlaylistUuid = playlistUuid,
                    isLoadingSidebarContent = true
                )
            }
            repository.getPlaylistEntries(playlistUuid).onSuccess { entries ->
                _uiState.update {
                    it.copy(
                        playlistEntries = entries,
                        isLoadingSidebarContent = false
                    )
                }
                val firstPresUuid = entries.firstOrNull { !it.presentationUuid.isNullOrBlank() }?.presentationUuid
                if (firstPresUuid != null) {
                    openPresentation(firstPresUuid)
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isLoadingSidebarContent = false,
                        transientBannerMessage = err.message
                    )
                }
            }
        }
    }

    fun openPresentation(presentationUuid: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingPresentation = true) }
            repository.getPresentationDetail(presentationUuid).onSuccess { detail ->
                _uiState.update {
                    it.copy(
                        selectedPresentation = detail,
                        isLoadingPresentation = false
                    )
                }
                val initialIndices = (0 until detail.slides.size.coerceAtMost(8)).toList()
                repository.requestVisibleThumbnails(
                    presentationUuid = detail.uuid,
                    visibleIndices = initialIndices,
                    totalSlides = detail.slides.size
                )
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isLoadingPresentation = false,
                        transientBannerMessage = err.message
                    )
                }
            }
        }
    }

    fun onVisibleSlidesChanged(visibleIndices: List<Int>) {
        val presentation = _uiState.value.selectedPresentation ?: return
        repository.requestVisibleThumbnails(
            presentationUuid = presentation.uuid,
            visibleIndices = visibleIndices,
            totalSlides = presentation.slides.size
        )
    }

    fun resolveLiveSlideIndexForCurrentPresentation(): Int? {
        val state = _uiState.value
        val currentPres = state.selectedPresentation ?: return null
        val live = state.liveStatus
        val liveSlideIdx = live.activeSlideIndex ?: return null

        val isMatch = PresentationIdentifierNormalizer.isSamePresentation(
            firstUuid = currentPres.uuid,
            firstName = currentPres.name,
            firstPath = currentPres.presentationPath,
            secondUuid = live.activePresentationUuid,
            secondName = live.activePresentationName,
            secondPath = live.activePresentationPath
        )
        return if (isMatch) liveSlideIdx else null
    }

    fun triggerSlide(slideIndex: Int) {
        val pres = _uiState.value.selectedPresentation ?: return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    liveStatus = it.liveStatus.copy(
                        activePresentationUuid = pres.uuid,
                        activePresentationName = pres.name,
                        activePresentationPath = pres.presentationPath,
                        activeSlideIndex = slideIndex
                    )
                )
            }
            repository.triggerSlide(pres.uuid, slideIndex).onFailure { err ->
                _uiState.update { it.copy(transientBannerMessage = err.message) }
            }
        }
    }

    fun triggerPreviousSlide() {
        viewModelScope.launch {
            repository.triggerPreviousSlide().onFailure { err ->
                _uiState.update { it.copy(transientBannerMessage = err.message) }
            }
        }
    }

    fun triggerNextSlide() {
        viewModelScope.launch {
            repository.triggerNextSlide().onFailure { err ->
                _uiState.update { it.copy(transientBannerMessage = err.message) }
            }
        }
    }

    fun triggerLive() {
        val pres = _uiState.value.selectedPresentation
        viewModelScope.launch {
            val result = if (pres != null) {
                val targetIndex = resolveLiveSlideIndexForCurrentPresentation() ?: 0
                repository.triggerSlide(pres.uuid, targetIndex)
            } else {
                repository.triggerLiveActive()
            }
            result.onFailure { err ->
                _uiState.update { it.copy(transientBannerMessage = err.message) }
            }
        }
    }

    fun stopClearAll() {
        viewModelScope.launch {
            repository.stopClearAll().onSuccess {
                _uiState.update {
                    it.copy(
                        liveStatus = it.liveStatus.copy(activeSlideIndex = null)
                    )
                }
            }.onFailure { err ->
                _uiState.update { it.copy(transientBannerMessage = err.message) }
            }
        }
    }

    fun toggleAudienceScreens(enabled: Boolean) {
        viewModelScope.launch {
            repository.setAudienceScreens(enabled).onFailure { err ->
                _uiState.update { it.copy(transientBannerMessage = err.message) }
            }
        }
    }

    fun toggleStageScreens(enabled: Boolean) {
        viewModelScope.launch {
            repository.setStageScreens(enabled).onFailure { err ->
                _uiState.update { it.copy(transientBannerMessage = err.message) }
            }
        }
    }

    fun selectAudienceLook(lookUuid: String) {
        viewModelScope.launch {
            repository.selectAudienceLook(lookUuid).onFailure { err ->
                _uiState.update { it.copy(transientBannerMessage = err.message) }
            }
        }
    }

    fun dismissBanner() {
        _uiState.update { it.copy(transientBannerMessage = null) }
    }

    private fun findFirstLeafPlaylist(nodes: List<PlaylistNode>): PlaylistNode? {
        for (node in nodes) {
            if (!node.isGroup) return node
            val childLeaf = findFirstLeafPlaylist(node.children)
            if (childLeaf != null) return childLeaf
        }
        return null
    }

    override fun onCleared() {
        repository.disconnect()
        super.onCleared()
    }

    class Factory(
        private val repository: ProPresenterRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return RemoteViewModel(repository) as T
        }
    }
}
