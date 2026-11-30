package com.propresenter.remote

import android.app.Application
import com.propresenter.remote.data.cache.SessionImageCache
import com.propresenter.remote.data.cache.SlideThumbnailLoader
import com.propresenter.remote.data.remote.DynamicNetworkClientFactory
import com.propresenter.remote.data.repository.ProPresenterRepository
import com.propresenter.remote.data.security.SessionManager
import com.propresenter.remote.data.sync.LiveSlidePollingManager

class ProPresenterApplication : Application() {

    lateinit var repository: ProPresenterRepository
        private set

    override fun onCreate() {
        super.onCreate()
        val imageCache = SessionImageCache()
        val thumbnailLoader = SlideThumbnailLoader(imageCache = imageCache, sessionManager = SessionManager)
        val pollingManager = LiveSlidePollingManager(pollIntervalMs = 600L)
        val clientFactory = DynamicNetworkClientFactory(sessionManager = SessionManager)

        repository = ProPresenterRepository(
            clientFactory = clientFactory,
            sessionManager = SessionManager,
            thumbnailLoader = thumbnailLoader,
            pollingManager = pollingManager
        )
    }

    override fun onTerminate() {
        repository.disconnect()
        super.onTerminate()
    }
}
