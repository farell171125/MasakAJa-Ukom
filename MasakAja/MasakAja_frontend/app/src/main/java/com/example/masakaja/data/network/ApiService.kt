package com.example.masakaja.data.network

import com.example.masakaja.data.dto.AuthResponse
import com.example.masakaja.data.dto.CategoryListResponse
import com.example.masakaja.data.dto.FavoriteResponse
import com.example.masakaja.data.dto.LoginBody
import com.example.masakaja.data.dto.MessageResponse
import com.example.masakaja.data.dto.RecipeListResponse
import com.example.masakaja.data.dto.RecipeResponse
import com.example.masakaja.data.dto.RegisterBody
import com.example.masakaja.data.dto.UserResponse
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query

interface ApiService {

    @POST("login")
    suspend fun login(@Body body: LoginBody): AuthResponse

    @POST("register")
    suspend fun register(@Body body: RegisterBody): AuthResponse

    @POST("logout")
    suspend fun logout(): MessageResponse

    @GET("me")
    suspend fun me(): UserResponse

    @Multipart
    @POST("me")
    suspend fun updateMe(
        @Part("_method") method: RequestBody,
        @Part("name") name: RequestBody?,
        @Part("email") email: RequestBody?,
        @Part avatar: MultipartBody.Part?
    ): UserResponse

    @GET("categories")
    suspend fun categories(): CategoryListResponse

    @GET("recipes")
    suspend fun recipes(
        @Query("category") category: String? = null,
        @Query("search") search: String? = null,
        @Query("sort") sort: String? = null,
        @Query("per_page") perPage: Int = 20,
        @Query("page") page: Int = 1
    ): RecipeListResponse

    @GET("recipes/featured")
    suspend fun featured(): RecipeListResponse

    @GET("recipes/popular")
    suspend fun popular(): RecipeListResponse

    @GET("recipes/{id}")
    suspend fun recipe(@Path("id") id: Int): RecipeResponse

    @GET("favorites")
    suspend fun favorites(): RecipeListResponse

    @POST("favorites/{id}")
    suspend fun addFavorite(@Path("id") id: Int): FavoriteResponse

    @DELETE("favorites/{id}")
    suspend fun removeFavorite(@Path("id") id: Int): FavoriteResponse
}
