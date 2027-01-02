package com.example.ui.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.ai.CoapAiClient
import com.example.ai.CoapAiService
import com.example.ai.FirebaseBootstrap
import com.example.ai.FirebaseInitStatus
import com.example.ai.FirebaseNotInitializedException
import com.example.data.model.AppLanguage
import com.example.data.model.ChatMessage
import com.example.data.model.ChatMessageEntity
import com.example.data.repository.CoapRepository
import com.example.offline.ConnectivityProvider
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.IOException
import java.net.ConnectException
import java.net.UnknownHostException
import java.util.UUID

private const val TAG = "CoapAiViewModel"

enum class AiErrorKind {
    OFFLINE,
    FIREBASE_NOT_INITIALIZED,
    APP_CHECK,
    TIMEOUT,
    QUOTA,
    EMPTY_RESPONSE,
    GENERIC,
}

sealed interface AiChatUiStatus {
    data object Idle : AiChatUiStatus
    data object Loading : AiChatUiStatus
    data object Streaming : AiChatUiStatus
    data class Error(
        val message: String,
        val failedPrompt: String,
        val kind: AiErrorKind = AiErrorKind.GENERIC,
    ) : AiChatUiStatus
}

data class CoapAiState(
    val messages: List<ChatMessage> = emptyList(),
    val status: AiChatUiStatus = AiChatUiStatus.Idle,
    val selectedLanguage: AppLanguage = AppLanguage.ENGLISH,
)

class CoapAiViewModel(
    private val aiService: CoapAiClient = CoapAiService(),
    private val repository: CoapRepository? = null,
    private val connectivityProvider: ConnectivityProvider? = null,
) : ViewModel() {

    private val _state = MutableStateFlow(CoapAiState())
    val state: StateFlow<CoapAiState> = _state.asStateFlow()

    init {
        if (repository != null) {
            viewModelScope.launch {
                val saved = repository.getChatMessagesOnce()
                if (saved.isNotEmpty() && _state.value.messages.isEmpty()) {
                    _state.update { current ->
                        current.copy(
                            messages = saved.map { entity ->
                                ChatMessage(
                                    id = entity.id,
                                    isUser = entity.isUser,
                                    text = entity.text,
                                    language = AppLanguage.entries.firstOrNull { it.code == entity.languageCode }
                                        ?: AppLanguage.ENGLISH,
                                    timestamp = entity.timestamp,
                                    isStreaming = false,
                                    isAiGenerated = entity.isAiGenerated,
                                )
                            }
                        )
                    }
                }
            }
        }
    }

    fun setLanguage(language: AppLanguage) {
        _state.update { it.copy(selectedLanguage = language) }
    }

    fun clearChat() {
        _state.update { it.copy(messages = emptyList(), status = AiChatUiStatus.Idle) }
        repository?.let { repo ->
            viewModelScope.launch { repo.clearChatHistory() }
        }
    }

    fun dismissError() {
        _state.update {
            if (it.status is AiChatUiStatus.Error) it.copy(status = AiChatUiStatus.Idle) else it
        }
    }

    fun sendPrompt(rawPrompt: String) {
        executePrompt(rawPrompt = rawPrompt, isRetry = false)
    }

    fun retryLastFailedPrompt() {
        val errorStatus = _state.value.status as? AiChatUiStatus.Error ?: return
        executePrompt(rawPrompt = errorStatus.failedPrompt, isRetry = true)
    }

    private fun executePrompt(rawPrompt: String, isRetry: Boolean) {
        val prompt = rawPrompt.trim()
        if (prompt.isEmpty()) return
        val currentStatus = _state.value.status
        if (currentStatus is AiChatUiStatus.Loading || currentStatus is AiChatUiStatus.Streaming) return

        // Strictly never pretend to generate an AI response while offline
        val isOnline = connectivityProvider?.refreshNow()?.isOnline ?: true
        if (!isOnline) {
            _state.update {
                it.copy(
                    status = AiChatUiStatus.Error(
                        message = "You are offline. COAP AI requires an internet connection. Your saved messages remain readable, and offline study guides remain available in ATAW-HID, Qur’an & Du’a, and Download Centre.",
                        failedPrompt = prompt,
                        kind = AiErrorKind.OFFLINE,
                    )
                )
            }
            return
        }

        val language = _state.value.selectedLanguage
        val currentMessages = _state.value.messages
        val trailingMessageMatchesRetry = isRetry &&
            currentMessages.lastOrNull()?.let { it.isUser && it.text == prompt } == true

        val priorHistory = if (trailingMessageMatchesRetry) {
            currentMessages.dropLast(1)
        } else {
            currentMessages
        }

        val assistantPlaceholderId = UUID.randomUUID().toString()

        if (trailingMessageMatchesRetry) {
            // Reuse existing trailing user message so retrying never duplicates chat history.
            _state.update {
                it.copy(status = AiChatUiStatus.Loading)
            }
        } else {
            val userMessage = ChatMessage(
                id = UUID.randomUUID().toString(),
                isUser = true,
                text = prompt,
                language = language,
            )
            _state.update {
                it.copy(
                    messages = it.messages + userMessage,
                    status = AiChatUiStatus.Loading,
                )
            }
            persistMessage(userMessage, isOfflineFallback = false)
        }

        viewModelScope.launch {
            var assistantMessageAdded = false
            try {
                val fullText = aiService.sendMessageStream(
                    historyMessages = priorHistory,
                    userPrompt = prompt,
                    language = language,
                    onChunk = { accumulated ->
                        _state.update { current ->
                            val updatedList = if (!assistantMessageAdded) {
                                assistantMessageAdded = true
                                current.messages + ChatMessage(
                                    id = assistantPlaceholderId,
                                    isUser = false,
                                    text = accumulated,
                                    language = language,
                                    isStreaming = true,
                                )
                            } else {
                                current.messages.map { msg ->
                                    if (msg.id == assistantPlaceholderId) {
                                        msg.copy(text = accumulated, isStreaming = true)
                                    } else {
                                        msg
                                    }
                                }
                            }
                            current.copy(
                                messages = updatedList,
                                status = AiChatUiStatus.Streaming,
                            )
                        }
                    },
                )

                if (fullText.isNotBlank()) {
                    val finalMessage = ChatMessage(
                        id = assistantPlaceholderId,
                        isUser = false,
                        text = fullText,
                        language = language,
                        isStreaming = false,
                        isAiGenerated = true,
                    )
                    _state.update { current ->
                        val finalized = if (assistantMessageAdded) {
                            current.messages.map { msg ->
                                if (msg.id == assistantPlaceholderId) finalMessage else msg
                            }
                        } else {
                            current.messages + finalMessage
                        }
                        current.copy(messages = finalized, status = AiChatUiStatus.Idle)
                    }
                    persistMessage(finalMessage, isOfflineFallback = false)
                } else {
                    _state.update { current ->
                        current.copy(
                            messages = current.messages.filterNot { it.id == assistantPlaceholderId },
                            status = AiChatUiStatus.Error(
                                message = "The assistant returned an empty response. Please tap Retry.",
                                failedPrompt = prompt,
                                kind = AiErrorKind.EMPTY_RESPONSE,
                            ),
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "COAP AI generation failed", e)
                val (kind, friendlyMessage) = classifyError(e)
                _state.update { current ->
                    current.copy(
                        messages = current.messages.filterNot { it.id == assistantPlaceholderId },
                        status = AiChatUiStatus.Error(
                            message = friendlyMessage,
                            failedPrompt = prompt,
                            kind = kind,
                        ),
                    )
                }
            }
        }
    }

    private fun classifyError(e: Exception): Pair<AiErrorKind, String> {
        if (e is FirebaseNotInitializedException) {
            return AiErrorKind.FIREBASE_NOT_INITIALIZED to e.message.orEmpty().ifBlank {
                FirebaseBootstrap.userFriendlyMessage(e.status)
            }
        }
        if (e is TimeoutCancellationException || e is RequestTimeoutException) {
            return AiErrorKind.TIMEOUT to
                "The response timed out. Please check your internet connection and tap Retry."
        }
        if (e is QuotaExceededException) {
            return AiErrorKind.QUOTA to
                "COAP AI is temporarily busy due to high demand. Please wait a moment and tap Retry."
        }
        if (e is UnknownHostException || e is ConnectException || e is IOException) {
            return AiErrorKind.OFFLINE to
                "Could not connect to COAP AI. Please check your internet connection and tap Retry. Offline study features remain available."
        }

        val lower = e.message.orEmpty().lowercase()
        return when {
            "firebaseapp" in lower || "not initialized" in lower -> {
                val status = FirebaseBootstrap.currentStatus()
                    ?: FirebaseInitStatus.MissingConfig(
                        missingKeys = listOf("google_app_id", "google_api_key", "project_id"),
                        message = "Default FirebaseApp is not initialized.",
                    )
                AiErrorKind.FIREBASE_NOT_INITIALIZED to FirebaseBootstrap.userFriendlyMessage(status)
            }
            "app check" in lower || "403" in lower || "attestation" in lower || "permission_denied" in lower -> {
                AiErrorKind.APP_CHECK to
                    "Cloud verification (App Check) rejected this request. Make sure you are using an official COAP build with Firebase AI Logic enabled, then tap Retry."
            }
            "429" in lower || "quota" in lower || "rate limit" in lower || "resource_exhausted" in lower -> {
                AiErrorKind.QUOTA to
                    "COAP AI is temporarily busy due to high demand. Please wait a moment and tap Retry."
            }
            "unable to resolve host" in lower || "network" in lower || "timeout" in lower || "deadline" in lower -> {
                AiErrorKind.OFFLINE to
                    "Unable to reach COAP AI over the network. Please check your internet connection and tap Retry."
            }
            else -> {
                AiErrorKind.GENERIC to
                    "Unable to reach COAP AI right now. Please tap Retry, or continue using offline Qur’an, Hadith, Du’a, and ATAW-HID study guides."
            }
        }
    }

    private fun persistMessage(msg: ChatMessage, isOfflineFallback: Boolean) {
        repository?.let { repo ->
            viewModelScope.launch {
                repo.saveChatMessage(
                    ChatMessageEntity(
                        id = msg.id,
                        isUser = msg.isUser,
                        text = msg.text,
                        languageCode = msg.language.code,
                        isAiGenerated = msg.isAiGenerated,
                        isOfflineFallback = isOfflineFallback,
                        timestamp = msg.timestamp,
                    )
                )
            }
        }
    }

    class Factory(
        private val appContext: Context,
        private val repository: CoapRepository,
        private val connectivityProvider: ConnectivityProvider,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return CoapAiViewModel(
                aiService = CoapAiService(appContext = appContext.applicationContext ?: appContext),
                repository = repository,
                connectivityProvider = connectivityProvider,
            ) as T
        }
    }
}
