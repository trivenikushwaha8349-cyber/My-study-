package com.example.model

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface AiActionState {
    data object Idle : AiActionState
    data class Loading(val statusText: String) : AiActionState
    data class Success(val message: String) : AiActionState
    data class Error(val message: String) : AiActionState
}
