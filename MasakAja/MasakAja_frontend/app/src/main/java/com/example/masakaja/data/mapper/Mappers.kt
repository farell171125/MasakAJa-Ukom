package com.example.masakaja.data.mapper

import com.example.masakaja.data.dto.CategoryDto
import com.example.masakaja.data.dto.RecipeDto
import com.example.masakaja.data.dto.UserDto
import com.example.masakaja.model.Category
import com.example.masakaja.model.Difficulty
import com.example.masakaja.model.Recipe
import com.example.masakaja.model.User

fun CategoryDto.toDomain(): Category = Category(
    id = id,
    name = name,
    slug = slug
)

fun RecipeDto.toDomain(): Recipe = Recipe(
    id = id,
    name = name,
    description = description.orEmpty(),
    imageUrl = imageUrl,
    cookingTime = cookingTime,
    servings = servings,
    difficulty = Difficulty.fromApi(difficulty),
    category = category?.toDomain() ?: Category(0, "Umum", "umum"),
    ingredients = ingredients.orEmpty(),
    steps = steps.orEmpty(),
    isFavorite = isFavorite,
    isFeatured = isFeatured,
    viewCount = viewCount
)

fun UserDto.toDomain(): User = User(
    id = id,
    name = name,
    email = email,
    avatarUrl = avatarUrl,
    isAdmin = isAdmin
)
