package com.example.masakaja.ui.favorite

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.masakaja.data.ApiResult
import com.example.masakaja.data.RecipeRepository
import com.example.masakaja.model.Recipe
import com.example.masakaja.ui.common.UiState
import kotlinx.coroutines.launch

class FavoriteViewModel : ViewModel() {

    private val _state = MutableLiveData<UiState<List<Recipe>>>(UiState.Loading)
    val state: LiveData<UiState<List<Recipe>>> = _state

    private val _message = MutableLiveData<String?>()
    val message: LiveData<String?> = _message

    fun load() {
        _state.value = UiState.Loading

        viewModelScope.launch {
            when (val result = RecipeRepository.favorites()) {
                is ApiResult.Success -> {
                    _state.value = if (result.data.isEmpty()) {
                        UiState.Empty
                    } else {
                        UiState.Success(result.data)
                    }
                }
                is ApiResult.Error -> _state.value = UiState.Error(result.message)
            }
        }
    }

    fun remove(recipe: Recipe) {
        viewModelScope.launch {
            when (val result = RecipeRepository.setFavorite(recipe.id, false)) {
                is ApiResult.Success -> load()
                is ApiResult.Error -> _message.value = result.message
            }
        }
    }

    fun consumeMessage() {
        _message.value = null
    }
}
