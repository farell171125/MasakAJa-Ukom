package com.example.masakaja.ui.home

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.masakaja.data.ApiResult
import com.example.masakaja.data.RecipeRepository
import com.example.masakaja.model.Category
import com.example.masakaja.model.Recipe
import com.example.masakaja.ui.common.UiState
import kotlinx.coroutines.launch

data class HomeData(
    val featured: List<Recipe>,
    val popular: List<Recipe>,
    val categories: List<Category>
)

class HomeViewModel : ViewModel() {

    private val _state = MutableLiveData<UiState<HomeData>>(UiState.Loading)
    val state: LiveData<UiState<HomeData>> = _state

    private val _message = MutableLiveData<String?>()
    val message: LiveData<String?> = _message

    fun load() {
        _state.value = UiState.Loading

        viewModelScope.launch {
            val featured = RecipeRepository.featured()
            val popular = RecipeRepository.popular()
            val categories = RecipeRepository.categories()

            val error = when {
                featured is ApiResult.Error -> featured
                popular is ApiResult.Error -> popular
                categories is ApiResult.Error -> categories
                else -> null
            }

            if (error != null) {
                _state.value = UiState.Error(error.message)
                return@launch
            }

            val featuredItems = (featured as ApiResult.Success).data
            val popularItems = (popular as ApiResult.Success).data
            val categoryItems = (categories as ApiResult.Success).data

            _state.value = if (featuredItems.isEmpty() && popularItems.isEmpty()) {
                UiState.Empty
            } else {
                UiState.Success(HomeData(featuredItems, popularItems, categoryItems))
            }
        }
    }

    fun toggleFavorite(recipe: Recipe) {
        viewModelScope.launch {
            when (val result = RecipeRepository.setFavorite(recipe.id, !recipe.isFavorite)) {
                is ApiResult.Success -> load()
                is ApiResult.Error -> _message.value = result.message
            }
        }
    }

    fun consumeMessage() {
        _message.value = null
    }
}
