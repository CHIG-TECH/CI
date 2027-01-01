package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.CoapAiService
import com.example.data.model.AppLanguage
import com.example.data.model.ChatMessage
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
) : ViewModel() {

    private val _state = MutableStateFlow(CoapAiState())
    val state: StateFlow<CoapAiState> = _state.asStateFlow()

    fun setLanguage(language: AppLanguage) {
        _state.update { it.copy(selectedLanguage = language) }
    }

    fun clearChat() {
        _state.update { it.copy(messages = emptyList(), status = AiChatUiStatus.Idle) }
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
                    _state.update { current ->
                        val finalized = if (assistantMessageAdded) {
                            current.messages.map { msg ->
                                if (msg.id == assistantPlaceholderId) {
                                    msg.copy(text = fullText, isStreaming = false)
                                } else {
                                    msg
                                }
                            }
                        } else {
                            current.messages + ChatMessage(
                                id = assistantPlaceholderId,
                                isUser = false,
                                text = fullText,
                                language = language,
                                isStreaming = false,
                            )
                        }
                        current.copy(messages = finalized, status = AiChatUiStatus.Idle)
                    }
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
                                ?: "Unable to reach COAP AI right now. Please try again.",
                            failedPrompt = prompt,
                        ),
                    )
                }
            }
        }
    }
}
