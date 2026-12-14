package com.example.masakaja.ui.auth

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.masakaja.data.ApiResult
import com.example.masakaja.data.UserRepository
import com.example.masakaja.model.User
import com.example.masakaja.ui.common.UiState
import kotlinx.coroutines.launch

class AuthViewModel : ViewModel() {

    private val _state = MutableLiveData<UiState<User>>(UiState.Empty)
    val state: LiveData<UiState<User>> = _state

    private val _fieldErrors = MutableLiveData<Map<String, String>>(emptyMap())
    val fieldErrors: LiveData<Map<String, String>> = _fieldErrors

    private val _message = MutableLiveData<String?>()
    val message: LiveData<String?> = _message

    fun login(email: String, password: String) {
        _state.value = UiState.Loading
        _fieldErrors.value = emptyMap()

        viewModelScope.launch {
            when (val result = UserRepository.login(email, password)) {
                is ApiResult.Success -> _state.value = UiState.Success(result.data)
                is ApiResult.Error -> {
                    _fieldErrors.value = result.fieldErrors
                    _message.value = result.message
                    _state.value = UiState.Error(result.message)
                }
            }
        }
    }

    fun register(name: String, email: String, password: String, confirmation: String) {
        _state.value = UiState.Loading
        _fieldErrors.value = emptyMap()

        viewModelScope.launch {
            when (val result = UserRepository.register(name, email, password, confirmation)) {
                is ApiResult.Success -> _state.value = UiState.Success(result.data)
                is ApiResult.Error -> {
                    _fieldErrors.value = result.fieldErrors
                    _message.value = result.message
                    _state.value = UiState.Error(result.message)
                }
            }
        }
    }

    fun reset() {
        _state.value = UiState.Empty
        _fieldErrors.value = emptyMap()
        _message.value = null
    }

    fun consumeMessage() {
        _message.value = null
    }
}
