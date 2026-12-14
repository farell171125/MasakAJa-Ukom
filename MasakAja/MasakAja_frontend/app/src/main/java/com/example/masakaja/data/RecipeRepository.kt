package com.example.masakaja.data

import com.example.masakaja.data.mapper.toDomain
import com.example.masakaja.data.network.ApiClient
import com.example.masakaja.model.Category
import com.example.masakaja.model.Recipe

data class PagedRecipes(
    val items: List<Recipe>,
    val total: Int,
    val lastPage: Int
)

/**
 * Repository resep berbasis API. Semua fungsi jaringan bersifat suspend.
 */
object RecipeRepository {

    private val api get() = ApiClient.service

    suspend fun featured(): ApiResult<List<Recipe>> = apiCall {
        api.featured().data.map { it.toDomain() }
    }

    suspend fun popular(): ApiResult<List<Recipe>> = apiCall {
        api.popular().data.map { it.toDomain() }
    }

    suspend fun categories(): ApiResult<List<Category>> = apiCall {
        api.categories().data.map { it.toDomain() }
    }

    suspend fun recipes(
        categoryId: Int?,
        search: String?,
        page: Int = 1
    ): ApiResult<PagedRecipes> = apiCall {
        val category = categoryId?.takeIf { it > 0 }?.toString()
        val query = search?.takeIf { it.isNotBlank() }
        val response = api.recipes(category = category, search = query, page = page)

        PagedRecipes(
            items = response.data.map { it.toDomain() },
            total = response.meta?.total ?: response.data.size,
            lastPage = response.meta?.lastPage ?: 1
        )
    }

    suspend fun recipe(id: Int): ApiResult<Recipe> = apiCall {
        api.recipe(id).data.toDomain()
    }

    suspend fun favorites(): ApiResult<List<Recipe>> = apiCall {
        api.favorites().data.map { it.toDomain() }
    }

    suspend fun setFavorite(recipeId: Int, favorite: Boolean): ApiResult<Boolean> = apiCall {
        val response = if (favorite) {
            api.addFavorite(recipeId)
        } else {
            api.removeFavorite(recipeId)
        }
        response.data.isFavorite
    }
}
