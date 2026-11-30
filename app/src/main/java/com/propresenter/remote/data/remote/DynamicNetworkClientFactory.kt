package com.propresenter.remote.data.remote

import android.annotation.SuppressLint
import com.propresenter.remote.data.security.SessionManager
import com.propresenter.remote.domain.model.ConnectionConfig
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.security.SecureRandom
import java.security.cert.X509Certificate
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager

class DynamicNetworkClientFactory(
    private val sessionManager: SessionManager = SessionManager
) {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
        encodeDefaults = true
    }

    fun createApiService(config: ConnectionConfig): ProPresenterApiService {
        val okHttpClient = buildOkHttpClient(config)
        val contentType = "application/json".toMediaType()

        return Retrofit.Builder()
            .baseUrl(config.baseUrl)
            .client(okHttpClient)
            .addConverterFactory(json.asConverterFactory(contentType))
            .build()
            .create(ProPresenterApiService::class.java)
    }

    private fun buildOkHttpClient(config: ConnectionConfig): OkHttpClient {
        val volatileAuthInterceptor = Interceptor { chain ->
            val original = chain.request()
            val password = sessionManager.peekPassword()

            val requestBuilder = original.newBuilder()
                .header("Accept", original.header("Accept") ?: "application/json")

            if (!password.isNullOrEmpty()) {
                requestBuilder.header("Authorization", "Bearer $password")
                val urlWithAuth = original.url.newBuilder()
                    .addQueryParameter("password", password)
                    .build()
                requestBuilder.url(urlWithAuth)
            }

            chain.proceed(requestBuilder.build())
        }

        val builder = OkHttpClient.Builder()
            .connectTimeout(6, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .writeTimeout(12, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .addInterceptor(volatileAuthInterceptor)

        if (config.useTls && config.allowSelfSignedCerts) {
            configureLanSelfSignedTls(builder)
        }

        return builder.build()
    }

    @SuppressLint("CustomX509TrustManager", "TrustAllX509TrustManager")
    private fun configureLanSelfSignedTls(builder: OkHttpClient.Builder) {
        val trustAllCerts = arrayOf<TrustManager>(
            object : X509TrustManager {
                override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) = Unit
                override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) = Unit
                override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
            }
        )
        val sslContext = SSLContext.getInstance("TLS").apply {
            init(null, trustAllCerts, SecureRandom())
        }
        builder.sslSocketFactory(sslContext.socketFactory, trustAllCerts[0] as X509TrustManager)
        builder.hostnameVerifier { _, _ -> true }
    }
}
