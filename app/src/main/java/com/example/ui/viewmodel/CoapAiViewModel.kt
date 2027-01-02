package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.ai.CoapAiService
import com.example.data.model.AppLanguage
import com.example.data.model.ChatMessage
import com.example.data.model.ChatMessageEntity
import com.example.data.repository.CoapRepository
import com.example.offline.ConnectivityProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

private const val TAG = "CoapAiViewModel"

sealed interface AiChatUiStatus {
    data object Idle : AiChatUiStatus
    data object Loading : AiChatUiStatus
    data object Streaming : AiChatUiStatus
    data class Error(val message: String, val failedPrompt: String) : AiChatUiStatus
}

data class CoapAiState(
    val messages: List<ChatMessage> = emptyList(),
    val status: AiChatUiStatus = AiChatUiStatus.Idle,
    val selectedLanguage: AppLanguage = AppLanguage.ENGLISH,
)

class CoapAiViewModel(
    private val aiService: CoapAiService = CoapAiService(),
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
                        message = "You are offline. COAP AI requires an internet connection. Your saved messages remain readable, and offline study guides remain available in ATAW-HID and Download Centre.",
                        failedPrompt = prompt,
                    )
                )
            }
            return
        }

        val language = _state.value.selectedLanguage
        val priorHistory = _state.value.messages
        val userMessage = ChatMessage(
            id = UUID.randomUUID().toString(),
            isUser = true,
            text = prompt,
            language = language,
        )
        val assistantPlaceholderId = UUID.randomUUID().toString()

        _state.update {
            it.copy(
                messages = it.messages + userMessage,
                status = AiChatUiStatus.Loading,
            )
        }
        persistMessage(userMessage, isOfflineFallback = false)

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
                            status = AiChatUiStatus.Error(
                                message = "The assistant returned an empty response. Please try again.",
                                failedPrompt = prompt,
                            ),
                        )
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "COAP AI request timed out after fallback attempt", e)
                _state.update { current ->
                    current.copy(
                        messages = current.messages.filterNot { it.id == assistantPlaceholderId },
                        status = AiChatUiStatus.Error(
                            message = "The response timed out. Please check your connection and try again.",
                            failedPrompt = prompt,
                        ),
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "COAP AI generation failed", e)
                _state.update { current ->
                    current.copy(
                        messages = current.messages.filterNot { it.id == assistantPlaceholderId },
                        status = AiChatUiStatus.Error(
                            message = e.localizedMessage
                                ?: "Unable to reach COAP AI right now. Please check connectivity and retry.",
                            failedPrompt = prompt,
                        ),
                    )
                }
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
        private val repository: CoapRepository,
        private val connectivityProvider: ConnectivityProvider,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return CoapAiViewModel(
                aiService = CoapAiService(),
                repository = repository,
                connectivityProvider = connectivityProvider,
            ) as T
        }
    }
}
