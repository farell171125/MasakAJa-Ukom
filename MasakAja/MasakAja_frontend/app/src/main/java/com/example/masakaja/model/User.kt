package com.example.masakaja.model

/**
 * User yang sedang login. Password tidak pernah disimpan di aplikasi.
 */
data class User(
    val id: Int,
    val name: String,
    val email: String,
    val avatarUrl: String? = null,
    val isAdmin: Boolean = false
)
