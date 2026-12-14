package com.example.masakaja.model

/**
 * Data resep yang dipakai lapisan UI (domain model).
 */
data class Recipe(
    val id: Int,
    val name: String,
    val description: String,
    val imageUrl: String?,
    val cookingTime: Int,
    val servings: Int,
    val difficulty: Difficulty,
    val category: Category,
    val ingredients: List<String>,
    val steps: List<String>,
    val isFavorite: Boolean = false,
    val isFeatured: Boolean = false,
    val viewCount: Int = 0
)

enum class Difficulty(val displayName: String) {
    EASY("Mudah"),
    MEDIUM("Sedang"),
    HARD("Sulit");

    companion object {
        fun fromApi(value: String?): Difficulty = when (value?.lowercase()) {
            "medium" -> MEDIUM
            "hard" -> HARD
            else -> EASY
        }
    }
}

data class Category(
    val id: Int,
    val name: String,
    val slug: String
)
