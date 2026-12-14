package com.example.masakaja.ui.profile

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.masakaja.data.ApiResult
import com.example.masakaja.data.UserRepository
import com.example.masakaja.model.User
import com.example.masakaja.ui.common.UiState
import kotlinx.coroutines.launch
import java.io.File

class ProfileViewModel : ViewModel() {

    private val _state = MutableLiveData<UiState<User>>(UiState.Loading)
    val state: LiveData<UiState<User>> = _state

    private val _message = MutableLiveData<String?>()
    val message: LiveData<String?> = _message

    private val _loggedOut = MutableLiveData(false)
    val loggedOut: LiveData<Boolean> = _loggedOut

    fun load() {
        _state.value = UiState.Loading

        viewModelScope.launch {
            when (val result = UserRepository.me()) {
                is ApiResult.Success -> _state.value = UiState.Success(result.data)
                is ApiResult.Error -> {
                    if (result.code != 401) {
                        _state.value = UiState.Error(result.message)
                    }
                }
            }
        }
    }

    fun updateProfile(name: String, email: String, avatar: File? = null) {
        viewModelScope.launch {
            when (val result = UserRepository.updateProfile(name, email, avatar)) {
                is ApiResult.Success -> {
                    _state.value = UiState.Success(result.data)
                    _message.value = "Profil berhasil diperbarui."
                }
                is ApiResult.Error -> {
                    if (result.code != 401) {
                        _message.value = result.message
                    }
                }
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            UserRepository.logout()
            _loggedOut.value = true
        }
    }

    fun consumeMessage() {
        _message.value = null
    }
}
