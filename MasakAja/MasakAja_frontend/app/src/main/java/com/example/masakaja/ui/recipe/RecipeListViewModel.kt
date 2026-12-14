package com.example.masakaja.ui.recipe

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.masakaja.data.ApiResult
import com.example.masakaja.data.RecipeRepository
import com.example.masakaja.model.Recipe
import com.example.masakaja.ui.common.UiState
import kotlinx.coroutines.launch

class RecipeListViewModel : ViewModel() {

    private val _state = MutableLiveData<UiState<List<Recipe>>>(UiState.Loading)
    val state: LiveData<UiState<List<Recipe>>> = _state

    private val _message = MutableLiveData<String?>()
    val message: LiveData<String?> = _message

    private val _isLoadingMore = MutableLiveData(false)
    val isLoadingMore: LiveData<Boolean> = _isLoadingMore

    private val _hasMore = MutableLiveData(false)
    val hasMore: LiveData<Boolean> = _hasMore

    private var categoryId: Int? = null
    private var search: String? = null
    private var currentPage = 1
    private var lastPage = 1
    private val items = mutableListOf<Recipe>()

    fun load(categoryId: Int?, search: String?) {
        this.categoryId = categoryId
        this.search = search
        fetchFirstPage()
    }

    fun retry() {
        fetchFirstPage()
    }

    /**
     * Memuat halaman berikutnya saat pengguna menggulir sampai bawah.
     */
    fun loadMore() {
        if (_isLoadingMore.value == true) return
        if (currentPage >= lastPage) return
        if (_state.value !is UiState.Success) return

        _isLoadingMore.value = true
        val nextPage = currentPage + 1

        viewModelScope.launch {
            when (val result = RecipeRepository.recipes(categoryId, search, nextPage)) {
                is ApiResult.Success -> {
                    val existingIds = items.map { it.id }.toSet()
                    items.addAll(result.data.items.filterNot { it.id in existingIds })
                    currentPage = nextPage
                    lastPage = result.data.lastPage
                    _hasMore.value = currentPage < lastPage
                    _state.value = UiState.Success(items.toList())
                }

                is ApiResult.Error -> _message.value = result.message
            }

            _isLoadingMore.value = false
        }
    }

    private fun fetchFirstPage() {
        _state.value = UiState.Loading
        currentPage = 1
        lastPage = 1
        _hasMore.value = false

        viewModelScope.launch {
            when (val result = RecipeRepository.recipes(categoryId, search, 1)) {
                is ApiResult.Success -> {
                    items.clear()
                    items.addAll(result.data.items)
                    lastPage = result.data.lastPage
                    _hasMore.value = lastPage > 1
                    _state.value = if (items.isEmpty()) {
                        UiState.Empty
                    } else {
                        UiState.Success(items.toList())
                    }
                }

                is ApiResult.Error -> _state.value = UiState.Error(result.message)
            }
        }
    }

    fun toggleFavorite(recipe: Recipe) {
        viewModelScope.launch {
            when (val result = RecipeRepository.setFavorite(recipe.id, !recipe.isFavorite)) {
                is ApiResult.Success -> {
                    val index = items.indexOfFirst { it.id == recipe.id }
                    if (index >= 0) {
                        items[index] = items[index].copy(isFavorite = result.data)
                        _state.value = UiState.Success(items.toList())
                    }
                }

                is ApiResult.Error -> _message.value = result.message
            }
        }
    }

    fun consumeMessage() {
        _message.value = null
    }
}
