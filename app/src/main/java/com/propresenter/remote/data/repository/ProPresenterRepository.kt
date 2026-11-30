package com.propresenter.remote.data.repository

import com.propresenter.remote.data.cache.SlideThumbnailLoader
import com.propresenter.remote.data.remote.DynamicNetworkClientFactory
import com.propresenter.remote.data.remote.ProPresenterApiService
import com.propresenter.remote.data.remote.dto.PlaylistNodeDto
import com.propresenter.remote.data.security.SessionManager
import com.propresenter.remote.data.sync.LiveSlidePollingManager
import com.propresenter.remote.domain.model.AudienceLook
import com.propresenter.remote.domain.model.ConnectionConfig
import com.propresenter.remote.domain.model.LibraryFolder
import com.propresenter.remote.domain.model.LibraryPresentationItem
import com.propresenter.remote.domain.model.PlaylistEntry
import com.propresenter.remote.domain.model.PlaylistNode
import com.propresenter.remote.domain.model.PresentationDetail
import com.propresenter.remote.domain.model.ServerInfo
import com.propresenter.remote.domain.model.SlideItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import java.io.IOException
import java.util.UUID

data class WorkspaceInitialBundle(
    val serverInfo: ServerInfo,
    val libraries: List<LibraryFolder>,
    val playlists: List<PlaylistNode>,
    val audienceLooks: List<AudienceLook>,
    val audienceScreensEnabled: Boolean,
    val stageScreensEnabled: Boolean,
    val currentLookUuid: String?
)

class ProPresenterRepository(
    private val clientFactory: DynamicNetworkClientFactory,
    private val sessionManager: SessionManager,
    val thumbnailLoader: SlideThumbnailLoader,
    val pollingManager: LiveSlidePollingManager
) {
    @Volatile
    private var currentApiService: ProPresenterApiService? = null

    suspend fun connectAndLoadWorkspace(
        config: ConnectionConfig,
        rawPassword: String
    ): Result<WorkspaceInitialBundle> = withContext(Dispatchers.IO) {
        val sessionId = UUID.randomUUID().toString()
        sessionManager.startSession(config, rawPassword, sessionId)
        thumbnailLoader.resetSessionCache()

        try {
            val api = clientFactory.createApiService(config)

            val versionResponse = api.getVersion()
            if (!versionResponse.isSuccessful) {
                sessionManager.clearSession()
                return@withContext Result.failure(
                    mapHttpError(versionResponse.code(), "ProPresenter 핸드셰이크 실패")
                )
            }

            val versionBody = versionResponse.body()
            val serverInfo = ServerInfo(
                name = versionBody?.name ?: "ProPresenter",
                platform = versionBody?.platform ?: "macOS",
                osVersion = versionBody?.osVersion ?: "",
                hostDescription = versionBody?.hostDescription ?: config.host,
                apiVersion = versionBody?.apiVersion ?: "v1"
            )

            val bundle = coroutineScope {
                val librariesDeferred = async { api.getLibraries() }
                val playlistsDeferred = async { api.getPlaylists() }
                val looksDeferred = async { runCatching { api.getAudienceLooks() }.getOrDefault(emptyList()) }
                val currentLookDeferred = async { runCatching { api.getCurrentAudienceLook().body() }.getOrNull() }
                val audienceStatusDeferred = async { runCatching { api.getAudienceScreensStatus().body() }.getOrNull() }
                val stageStatusDeferred = async { runCatching { api.getStageScreensStatus().body() }.getOrNull() }

                val librariesDto = librariesDeferred.await()
                val playlistsDto = playlistsDeferred.await()
                val looksDto = looksDeferred.await()
                val currentLook = currentLookDeferred.await()
                val audienceOn = audienceStatusDeferred.await() ?: true
                val stageOn = stageStatusDeferred.await() ?: true

                WorkspaceInitialBundle(
                    serverInfo = serverInfo,
                    libraries = librariesDto.map { LibraryFolder(it.uuid, it.name, it.index) },
                    playlists = playlistsDto.map { mapPlaylistNode(it) },
                    audienceLooks = looksDto.map { AudienceLook(it.uuid, it.name, it.index) },
                    audienceScreensEnabled = audienceOn,
                    stageScreensEnabled = stageOn,
                    currentLookUuid = currentLook?.id?.uuid?.ifBlank { null }
                )
            }

            currentApiService = api
            Result.success(bundle)
        } catch (e: retrofit2.HttpException) {
            sessionManager.clearSession()
            Result.failure(mapHttpError(e.code(), e.message()))
        } catch (e: Exception) {
            sessionManager.clearSession()
            Result.failure(
                IOException("Mac(${config.host}:${config.port})에 연결할 수 없습니다. 동일 Wi-Fi/LAN 및 ProPresenter 네트워크 설정을 확인하세요. (${e.localizedMessage ?: "연결 시간 초과"})", e)
            )
        }
    }

    fun startLivePolling(onConnectionLost: (Throwable) -> Unit) {
        val api = currentApiService ?: return
        pollingManager.startPolling(api, onConnectionLost)
    }

    fun disconnect() {
        pollingManager.stopPolling()
        thumbnailLoader.resetSessionCache()
        currentApiService = null
        sessionManager.clearSession()
    }

    suspend fun getLibraryPresentations(libraryUuid: String): Result<List<LibraryPresentationItem>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val api = requireApi()
                api.getLibraryItems(libraryUuid).items.map { item ->
                    LibraryPresentationItem(
                        uuid = item.uuid,
                        name = item.name,
                        index = item.index,
                        libraryUuid = libraryUuid
                    )
                }
            }
        }

    suspend fun getPlaylistEntries(playlistUuid: String): Result<List<PlaylistEntry>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val api = requireApi()
                api.getPlaylistDetail(playlistUuid).items.map { item ->
                    PlaylistEntry(
                        uuid = item.id.uuid,
                        name = item.id.name,
                        index = item.id.index,
                        itemType = item.type,
                        presentationUuid = item.presentationInfo?.presentationUuid?.ifBlank { null }
                            ?: item.id.uuid.takeIf { item.type.equals("presentation", ignoreCase = true) },
                        presentationName = item.id.name
                    )
                }
            }
        }

    suspend fun getPresentationDetail(presentationUuid: String): Result<PresentationDetail> =
        withContext(Dispatchers.IO) {
            runCatching {
                val api = requireApi()
                val response = api.getPresentation(presentationUuid)
                val body = response.presentation

                var flatSlideIndex = 0
                val slides = mutableListOf<SlideItem>()
                body.groups.forEach { group ->
                    val hexColor = group.color?.let { c ->
                        val r = (c.red.coerceIn(0f, 1f) * 255).toInt()
                        val g = (c.green.coerceIn(0f, 1f) * 255).toInt()
                        val b = (c.blue.coerceIn(0f, 1f) * 255).toInt()
                        String.format("#%02X%02X%02X", r, g, b)
                    }
                    group.slides.forEach { slide ->
                        slides.add(
                            SlideItem(
                                index = flatSlideIndex++,
                                label = slide.label.ifBlank { group.name },
                                text = slide.text,
                                notes = slide.notes,
                                groupName = group.name,
                                groupColorHex = hexColor,
                                enabled = slide.enabled
                            )
                        )
                    }
                }

                PresentationDetail(
                    uuid = body.id.uuid.ifBlank { presentationUuid },
                    name = body.id.name,
                    presentationPath = body.presentationPath,
                    slides = slides
                )
            }
        }

    fun requestVisibleThumbnails(
        presentationUuid: String,
        visibleIndices: List<Int>,
        totalSlides: Int
    ) {
        val api = currentApiService ?: return
        thumbnailLoader.prioritizeViewportSlides(
            apiService = api,
            presentationUuid = presentationUuid,
            visibleSlideIndices = visibleIndices,
            totalSlideCount = totalSlides
        )
    }

    suspend fun triggerSlide(presentationUuid: String, slideIndex: Int): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val resp = requireApi().triggerSlide(presentationUuid, slideIndex)
                if (!resp.isSuccessful) throw mapHttpError(resp.code(), "슬라이드 트리거 실패")
            }
        }

    suspend fun triggerNextSlide(): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val resp = requireApi().triggerNextSlide()
            if (!resp.isSuccessful) throw mapHttpError(resp.code(), "다음 슬라이드 이동 실패")
        }
    }

    suspend fun triggerPreviousSlide(): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val resp = requireApi().triggerPreviousSlide()
            if (!resp.isSuccessful) throw mapHttpError(resp.code(), "이전 슬라이드 이동 실패")
        }
    }

    suspend fun triggerLiveActive(): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val resp = requireApi().triggerActivePresentation()
            if (!resp.isSuccessful) throw mapHttpError(resp.code(), "라이브 트리거 실패")
        }
    }

    suspend fun stopClearAll(): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val resp = requireApi().clearAll()
            if (!resp.isSuccessful) throw mapHttpError(resp.code(), "전체 클리어 실패")
        }
    }

    suspend fun setAudienceScreens(enabled: Boolean): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            pollingManager.updateOptimisticScreens(audienceEnabled = enabled)
            val resp = requireApi().setAudienceScreensStatus(enabled)
            if (!resp.isSuccessful) throw mapHttpError(resp.code(), "Audience 출력 제어 실패")
        }
    }

    suspend fun setStageScreens(enabled: Boolean): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            pollingManager.updateOptimisticScreens(stageEnabled = enabled)
            val resp = requireApi().setStageScreensStatus(enabled)
            if (!resp.isSuccessful) throw mapHttpError(resp.code(), "Stage 출력 제어 실패")
        }
    }

    suspend fun selectAudienceLook(lookUuid: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            pollingManager.updateOptimisticLook(lookUuid)
            val resp = requireApi().triggerAudienceLook(lookUuid)
            if (!resp.isSuccessful) throw mapHttpError(resp.code(), "Audience Look 전환 실패")
        }
    }

    private fun mapPlaylistNode(dto: PlaylistNodeDto): PlaylistNode {
        return PlaylistNode(
            uuid = dto.id.uuid,
            name = dto.id.name,
            index = dto.id.index,
            isGroup = dto.fieldType.equals("group", ignoreCase = true) || dto.children.isNotEmpty(),
            children = dto.children.map { mapPlaylistNode(it) }
        )
    }

    private fun requireApi(): ProPresenterApiService {
        return currentApiService ?: throw IllegalStateException("활성 ProPresenter 연결 세션이 없습니다.")
    }

    private fun mapHttpError(code: Int, detail: String?): IOException {
        val message = when (code) {
            401, 403 -> "API 비밀번호 인증에 실패했습니다. ProPresenter 네트워크 설정의 비밀번호를 확인하세요. (HTTP $code)"
            404 -> "ProPresenter 7.15 Public REST API(/v1) 엔드포인트를 찾을 수 없습니다. 버전을 확인하세요. (HTTP 404)"
            else -> "ProPresenter 서버 응답 오류 (HTTP $code): ${detail.orEmpty()}"
        }
        return IOException(message)
    }
}
