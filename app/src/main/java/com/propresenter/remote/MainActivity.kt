package com.propresenter.remote

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.propresenter.remote.ui.screens.ConnectionScreen
import com.propresenter.remote.ui.screens.TabletRemoteWorkspaceScreen
import com.propresenter.remote.ui.theme.ProPresenterRemoteTheme
import com.propresenter.remote.ui.viewmodel.RemoteViewModel

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        val app = application as ProPresenterApplication

        setContent {
            ProPresenterRemoteTheme {
                val viewModel: RemoteViewModel = viewModel(
                    factory = RemoteViewModel.Factory(app.repository)
                )
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                val thumbnails by viewModel.thumbnailsFlow.collectAsStateWithLifecycle()

                if (!uiState.isConnected) {
                    ConnectionScreen(
                        uiState = uiState,
                        onHostChanged = viewModel::onHostChanged,
                        onPortChanged = viewModel::onPortChanged,
                        onUseTlsChanged = viewModel::onUseTlsChanged,
                        onAllowSelfSignedChanged = viewModel::onAllowSelfSignedChanged,
                        onConnectClick = viewModel::connect
                    )
                } else {
                    val liveSlideIndex = viewModel.resolveLiveSlideIndexForCurrentPresentation()
                    TabletRemoteWorkspaceScreen(
                        uiState = uiState,
                        thumbnails = thumbnails,
                        liveSlideIndexForCurrentPresentation = liveSlideIndex,
                        onSelectSidebarTab = viewModel::selectSidebarTab,
                        onToggleLibraryFolder = viewModel::toggleLibraryFolder,
                        onTogglePlaylistGroup = viewModel::togglePlaylistGroup,
                        onSelectPlaylist = viewModel::selectPlaylist,
                        onOpenPresentation = viewModel::openPresentation,
                        onVisibleSlidesChanged = viewModel::onVisibleSlidesChanged,
                        onTriggerSlide = viewModel::triggerSlide,
                        onPreviousSlide = viewModel::triggerPreviousSlide,
                        onNextSlide = viewModel::triggerNextSlide,
                        onTriggerLive = viewModel::triggerLive,
                        onStopClearAll = viewModel::stopClearAll,
                        onToggleAudienceScreens = viewModel::toggleAudienceScreens,
                        onToggleStageScreens = viewModel::toggleStageScreens,
                        onSelectAudienceLook = viewModel::selectAudienceLook,
                        onDisconnect = viewModel::disconnect,
                        onDismissBanner = viewModel::dismissBanner
                    )
                }
            }
        }
    }

    override fun onDestroy() {
        if (isFinishing) {
            (application as ProPresenterApplication).repository.disconnect()
        }
        super.onDestroy()
    }
}
