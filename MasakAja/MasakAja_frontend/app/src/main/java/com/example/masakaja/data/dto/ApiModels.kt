package com.example.masakaja.data.dto

import com.google.gson.annotations.SerializedName

data class CategoryDto(
    val id: Int,
    val name: String,
    val slug: String,
    @SerializedName("recipes_count") val recipesCount: Int? = null
)

data class RecipeDto(
    val id: Int,
    val name: String,
    val description: String? = null,
    @SerializedName("image_url") val imageUrl: String? = null,
    @SerializedName("cooking_time") val cookingTime: Int = 0,
    val servings: Int = 1,
    val difficulty: String? = null,
    @SerializedName("difficulty_label") val difficultyLabel: String? = null,
    val category: CategoryDto? = null,
    val ingredients: List<String>? = null,
    val steps: List<String>? = null,
    @SerializedName("is_favorite") val isFavorite: Boolean = false,
    @SerializedName("is_featured") val isFeatured: Boolean = false,
    @SerializedName("view_count") val viewCount: Int = 0
)

data class UserDto(
    val id: Int,
    val name: String,
    val email: String,
    @SerializedName("avatar_url") val avatarUrl: String? = null,
    @SerializedName("is_admin") val isAdmin: Boolean = false
)

data class MetaDto(
    @SerializedName("current_page") val currentPage: Int = 1,
    @SerializedName("per_page") val perPage: Int = 20,
    val total: Int = 0,
    @SerializedName("last_page") val lastPage: Int = 1
)

data class AuthData(
    val user: UserDto,
    val token: String
)

data class AuthResponse(val data: AuthData)
data class UserResponse(val data: UserDto)
data class CategoryListResponse(val data: List<CategoryDto>)
data class RecipeListResponse(
    val data: List<RecipeDto>,
    val meta: MetaDto? = null
)
data class RecipeResponse(val data: RecipeDto)

data class FavoriteData(
    @SerializedName("recipe_id") val recipeId: Int,
    @SerializedName("is_favorite") val isFavorite: Boolean
)

data class FavoriteResponse(val data: FavoriteData)
data class MessageResponse(val message: String? = null)

data class LoginBody(
    val email: String,
    val password: String,
    @SerializedName("device_name") val deviceName: String = "android"
)

data class RegisterBody(
    val name: String,
    val email: String,
    val password: String,
    @SerializedName("password_confirmation") val passwordConfirmation: String,
    @SerializedName("device_name") val deviceName: String = "android"
)

data class ErrorResponse(
    val message: String? = null,
    val errors: Map<String, List<String>>? = null
)
