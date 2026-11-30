package com.propresenter.remote.data.sync

import com.propresenter.remote.data.remote.ProPresenterApiService
import com.propresenter.remote.domain.model.LivePlaybackStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class LiveSlidePollingManager(
    private val pollIntervalMs: Long = 600L
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var pollingJob: Job? = null

    private val _liveStatus = MutableStateFlow(
        LivePlaybackStatus(
            activePresentationUuid = null,
            activePresentationName = null,
            activePresentationPath = null,
            activeSlideIndex = null,
            audienceScreensEnabled = true,
            stageScreensEnabled = true,
            currentLookUuid = null
        )
    )
    val liveStatus: StateFlow<LivePlaybackStatus> = _liveStatus.asStateFlow()

    fun startPolling(
        apiService: ProPresenterApiService,
        onConnectionLost: (Throwable) -> Unit
    ) {
        stopPolling()
        var consecutiveErrors = 0

        pollingJob = scope.launch {
            while (isActive) {
                try {
                    val snapshot = fetchSnapshot(apiService)
                    consecutiveErrors = 0
                    _liveStatus.value = snapshot
                } catch (ce: CancellationException) {
                    throw ce
                } catch (t: Throwable) {
                    consecutiveErrors++
                    if (consecutiveErrors >= 5) {
                        onConnectionLost(t)
                        break
                    }
                }
                delay(pollIntervalMs)
            }
        }
    }

    private suspend fun fetchSnapshot(apiService: ProPresenterApiService): LivePlaybackStatus = coroutineScope {
        val slideIndexDeferred = async { runCatching { apiService.getActiveSlideIndex() }.getOrNull() }
        val activePresDeferred = async { runCatching { apiService.getActivePresentation() }.getOrNull() }
        val audienceDeferred = async { runCatching { apiService.getAudienceScreensStatus() }.getOrNull() }
        val stageDeferred = async { runCatching { apiService.getStageScreensStatus() }.getOrNull() }
        val lookDeferred = async { runCatching { apiService.getCurrentAudienceLook() }.getOrNull() }

        val slideIndexResp = slideIndexDeferred.await()
        val activePresResp = activePresDeferred.await()
        val audienceResp = audienceDeferred.await()
        val stageResp = stageDeferred.await()
        val lookResp = lookDeferred.await()

        val indexBody = slideIndexResp?.body()?.presentationIndex
        val activePresBody = activePresResp?.body()?.presentation

        val resolvedUuid = indexBody?.presentationId?.uuid?.ifBlank { null }
            ?: activePresBody?.id?.uuid?.ifBlank { null }
        val resolvedName = indexBody?.presentationId?.name?.ifBlank { null }
            ?: activePresBody?.id?.name?.ifBlank { null }
        val resolvedPath = activePresBody?.presentationPath?.ifBlank { null }

        val previous = _liveStatus.value
        LivePlaybackStatus(
            activePresentationUuid = resolvedUuid,
            activePresentationName = resolvedName,
            activePresentationPath = resolvedPath,
            activeSlideIndex = indexBody?.index,
            audienceScreensEnabled = audienceResp?.body() ?: previous.audienceScreensEnabled,
            stageScreensEnabled = stageResp?.body() ?: previous.stageScreensEnabled,
            currentLookUuid = lookResp?.body()?.id?.uuid?.ifBlank { null } ?: previous.currentLookUuid
        )
    }

    fun updateOptimisticScreens(audienceEnabled: Boolean? = null, stageEnabled: Boolean? = null) {
        val cur = _liveStatus.value
        _liveStatus.value = cur.copy(
            audienceScreensEnabled = audienceEnabled ?: cur.audienceScreensEnabled,
            stageScreensEnabled = stageEnabled ?: cur.stageScreensEnabled
        )
    }

    fun updateOptimisticLook(lookUuid: String) {
        _liveStatus.value = _liveStatus.value.copy(currentLookUuid = lookUuid)
    }

    fun stopPolling() {
        pollingJob?.cancel()
        pollingJob = null
    }
}
