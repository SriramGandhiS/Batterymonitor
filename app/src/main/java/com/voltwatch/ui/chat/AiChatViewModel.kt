package com.voltwatch.ui.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.voltwatch.data.remote.GroqMessage
import com.voltwatch.data.repository.GroqRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ChatMessage(
    val text: String,
    val isUser: Boolean,
    val timestamp: Long = System.currentTimeMillis()
)

class AiChatViewModel : ViewModel() {
    private val repository = GroqRepository()

    private val _messages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val messages = _messages.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading = _isLoading.asStateFlow()

    // Internal history for API
    private val apiHistory = mutableListOf<GroqMessage>()

    fun setInitialGreeting(greeting: String) {
        if (_messages.value.isEmpty()) {
            _messages.value = listOf(ChatMessage(greeting, false))
            apiHistory.add(GroqMessage("assistant", greeting))
        }
    }

    suspend fun transcribeAudio(file: java.io.File): String {
        return repository.transcribeAudio(file)
    }

    fun sendMessage(text: String, batteryContext: String) {
        if (text.isBlank()) return
        
        val userMsg = ChatMessage(text, true)
        _messages.value = _messages.value + userMsg
        apiHistory.add(GroqMessage("user", text))
        
        _isLoading.value = true
        viewModelScope.launch {
            // Re-inject battery context in the system prompt for every turn to keep it fresh
            val systemPrompt = "You are VoltWatch Pro AI, a concise and professional battery assistant for iQOO 15R. " +
                    "Current Battery State: $batteryContext. " +
                    "Always refer to these real-time stats if asked. Respond in 1-2 sentences max."
            
            val fullHistory = listOf(GroqMessage("system", systemPrompt)) + apiHistory
            
            val response = repository.getChatResponse(fullHistory)
            
            _messages.value = _messages.value + ChatMessage(response, false)
            apiHistory.add(GroqMessage("assistant", response))
            _isLoading.value = false
        }
    }
}
