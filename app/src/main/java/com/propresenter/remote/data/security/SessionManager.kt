package com.propresenter.remote.data.security

import com.propresenter.remote.domain.model.ConnectionConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Arrays

object SessionManager {

    data class ActiveSession(
        val config: ConnectionConfig,
        val sessionTokenId: String
    )

    private val lock = Any()

    @Volatile
    private var passwordChars: CharArray? = null

    private val _activeSession = MutableStateFlow<ActiveSession?>(null)
    val activeSession: StateFlow<ActiveSession?> = _activeSession.asStateFlow()

    fun startSession(
        config: ConnectionConfig,
        rawPassword: String,
        sessionTokenId: String
    ) {
        synchronized(lock) {
            wipePasswordLocked()
            if (rawPassword.isNotEmpty()) {
                passwordChars = rawPassword.toCharArray()
            }
            _activeSession.value = ActiveSession(
                config = config,
                sessionTokenId = sessionTokenId
            )
        }
    }

    fun getCurrentConfig(): ConnectionConfig? = _activeSession.value?.config

    fun peekPassword(): String? {
        synchronized(lock) {
            val chars = passwordChars ?: return null
            return if (chars.isEmpty()) null else String(chars)
        }
    }

    fun clearSession() {
        synchronized(lock) {
            wipePasswordLocked()
            _activeSession.value = null
        }
    }

    private fun wipePasswordLocked() {
        passwordChars?.let { buffer ->
            Arrays.fill(buffer, '\u0000')
        }
        passwordChars = null
    }
}
