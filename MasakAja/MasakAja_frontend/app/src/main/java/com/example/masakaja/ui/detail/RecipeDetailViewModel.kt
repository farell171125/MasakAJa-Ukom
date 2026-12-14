package com.example.masakaja.ui.detail

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.masakaja.data.ApiResult
import com.example.masakaja.data.RecipeRepository
import com.example.masakaja.model.Recipe
import com.example.masakaja.ui.common.UiState
import kotlinx.coroutines.launch

class RecipeDetailViewModel : ViewModel() {

    private val _state = MutableLiveData<UiState<Recipe>>(UiState.Loading)
    val state: LiveData<UiState<Recipe>> = _state

    private val _message = MutableLiveData<String?>()
    val message: LiveData<String?> = _message

    private var recipeId: Int? = null

    fun load(id: Int) {
        recipeId = id
        fetch(id)
    }

    fun retry() {
        recipeId?.let { fetch(it) }
    }

    private fun fetch(id: Int) {
        _state.value = UiState.Loading

        viewModelScope.launch {
            when (val result = RecipeRepository.recipe(id)) {
                is ApiResult.Success -> _state.value = UiState.Success(result.data)
                is ApiResult.Error -> _state.value = UiState.Error(result.message)
            }
        }
    }

    fun toggleFavorite() {
        val current = (_state.value as? UiState.Success)?.data ?: return

        viewModelScope.launch {
            when (val result = RecipeRepository.setFavorite(current.id, !current.isFavorite)) {
                is ApiResult.Success -> _state.value =
                    UiState.Success(current.copy(isFavorite = result.data))
                is ApiResult.Error -> _message.value = result.message
            }
        }
    }

    fun consumeMessage() {
        _message.value = null
    }
}
