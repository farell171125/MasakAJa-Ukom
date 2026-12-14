package com.example.masakaja.data

import com.example.masakaja.data.local.SessionManager
import com.example.masakaja.data.mapper.toDomain
import com.example.masakaja.data.network.ApiClient
import com.example.masakaja.data.dto.LoginBody
import com.example.masakaja.data.dto.RegisterBody
import com.example.masakaja.model.User
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File

/**
 * Repository autentikasi berbasis API + penyimpanan token.
 */
object UserRepository {

    private lateinit var session: SessionManager
    private val api get() = ApiClient.service

    fun attach(sessionManager: SessionManager) {
        session = sessionManager
    }

    fun isLoggedIn(): Boolean = ::session.isInitialized && session.isLoggedIn()

    fun cachedUser(): User? {
        if (!isLoggedIn()) return null
        return User(
            id = 0,
            name = session.userName.orEmpty(),
            email = session.userEmail.orEmpty(),
            avatarUrl = session.avatarUrl
        )
    }

    suspend fun login(email: String, password: String): ApiResult<User> = apiCall {
        val response = api.login(LoginBody(email = email, password = password))
        val user = response.data.user.toDomain()
        session.saveSession(response.data.token, user)
        user
    }

    suspend fun register(
        name: String,
        email: String,
        password: String,
        passwordConfirmation: String
    ): ApiResult<User> = apiCall {
        val response = api.register(
            RegisterBody(
                name = name,
                email = email,
                password = password,
                passwordConfirmation = passwordConfirmation
            )
        )
        val user = response.data.user.toDomain()
        session.saveSession(response.data.token, user)
        user
    }

    suspend fun me(): ApiResult<User> = apiCall {
        val user = api.me().data.toDomain()
        session.updateUser(user)
        user
    }

    suspend fun updateProfile(name: String?, email: String?, avatar: File?): ApiResult<User> = apiCall {
        val textType = "text/plain".toMediaType()
        val method = "PUT".toRequestBody(textType)
        val namePart = name?.toRequestBody(textType)
        val emailPart = email?.toRequestBody(textType)
        val avatarPart = avatar?.let {
            MultipartBody.Part.createFormData(
                "avatar",
                it.name,
                it.asRequestBody("image/*".toMediaType())
            )
        }

        val user = api.updateMe(method, namePart, emailPart, avatarPart).data.toDomain()
        session.updateUser(user)
        user
    }

    suspend fun logout() {
        runCatching { api.logout() }
        session.clear()
    }

    fun clearSession() {
        if (::session.isInitialized) {
            session.clear()
        }
    }
}
