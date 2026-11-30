package com.propresenter.remote.data.cache

import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.propresenter.remote.data.remote.ProPresenterApiService
import com.propresenter.remote.data.security.SessionManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

class SlideThumbnailLoader(
    private val imageCache: SessionImageCache,
    private val sessionManager: SessionManager = SessionManager
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val networkSemaphore = Semaphore(permits = 4)
    private val inFlightJobs = ConcurrentHashMap<String, Job>()

    private val _thumbnails = MutableStateFlow<Map<String, ImageBitmap>>(emptyMap())
    val thumbnails: StateFlow<Map<String, ImageBitmap>> = _thumbnails.asStateFlow()

    fun getCachedOrNull(presentationUuid: String, slideIndex: Int): ImageBitmap? {
        val sessionId = sessionManager.activeSession.value?.sessionTokenId ?: return null
        val key = imageCache.buildKey(sessionId, presentationUuid, slideIndex)
        return imageCache.get(key)
    }

    fun prioritizeViewportSlides(
        apiService: ProPresenterApiService,
        presentationUuid: String,
        visibleSlideIndices: List<Int>,
        totalSlideCount: Int
    ) {
        val session = sessionManager.activeSession.value ?: return
        if (totalSlideCount <= 0 || visibleSlideIndices.isEmpty()) return

        val visibleSet = visibleSlideIndices.filter { it in 0 until totalSlideCount }.toSet()
        val maxVisible = visibleSet.maxOrNull() ?: 0
        val prefetchIndices = ((maxVisible + 1)..(maxVisible + 4))
            .filter { it in 0 until totalSlideCount }

        val prioritizedOrder = visibleSet.toList().sorted() + prefetchIndices
        val allowedKeys = prioritizedOrder
            .map { imageCache.buildKey(session.sessionTokenId, presentationUuid, it) }
            .toSet()

        inFlightJobs.entries.removeIf { (key, job) ->
            if (key !in allowedKeys && job.isActive) {
                job.cancel()
                true
            } else {
                !job.isActive
            }
        }

        prioritizedOrder.forEach { slideIndex ->
            val key = imageCache.buildKey(session.sessionTokenId, presentationUuid, slideIndex)

            val cached = imageCache.get(key)
            if (cached != null) {
                if (_thumbnails.value[key] == null) {
                    _thumbnails.update { it + (key to cached) }
                }
                return@forEach
            }

            if (inFlightJobs[key]?.isActive == true) return@forEach

            val job = scope.launch {
                try {
                    networkSemaphore.withPermit {
                        imageCache.get(key)?.let { alreadyCached ->
                            _thumbnails.update { it + (key to alreadyCached) }
                            return@withPermit
                        }

                        val response = apiService.getSlideThumbnail(
                            presentationId = presentationUuid,
                            slideIndex = slideIndex,
                            quality = 720
                        )

                        if (response.isSuccessful) {
                            val bytes = response.body()?.bytes()
                            if (bytes != null && bytes.isNotEmpty()) {
                                val decoded = withContext(Dispatchers.Default) {
                                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
                                }
                                if (decoded != null && sessionManager.activeSession.value?.sessionTokenId == session.sessionTokenId) {
                                    imageCache.put(key, decoded)
                                    _thumbnails.update { it + (key to decoded) }
                                }
                            }
                        }
                    }
                } catch (_: CancellationException) {
                } catch (_: Exception) {
                } finally {
                    inFlightJobs.remove(key)
                }
            }
            inFlightJobs[key] = job
        }
    }

    fun resetSessionCache() {
        inFlightJobs.values.forEach { it.cancel() }
        inFlightJobs.clear()
        imageCache.clear()
        _thumbnails.value = emptyMap()
    }
}
