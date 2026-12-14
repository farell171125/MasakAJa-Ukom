package com.example.masakaja.data.mapper

import com.example.masakaja.data.dto.CategoryDto
import com.example.masakaja.data.dto.RecipeDto
import com.example.masakaja.model.Difficulty
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MappersTest {

    @Test
    fun `recipe dto maps fields and difficulty`() {
        val dto = RecipeDto(
            id = 7,
            name = "Soto Ayam",
            description = "Kuah kuning",
            imageUrl = null,
            cookingTime = 60,
            servings = 4,
            difficulty = "medium",
            category = CategoryDto(id = 1, name = "Makanan Tradisional", slug = "traditional"),
            ingredients = listOf("Ayam", "Kunyit"),
            steps = listOf("Rebus", "Sajikan"),
            isFavorite = true,
            isFeatured = false,
            viewCount = 12
        )

        val recipe = dto.toDomain()

        assertEquals(7, recipe.id)
        assertEquals("Soto Ayam", recipe.name)
        assertEquals(Difficulty.MEDIUM, recipe.difficulty)
        assertEquals("traditional", recipe.category.slug)
        assertEquals(listOf("Ayam", "Kunyit"), recipe.ingredients)
        assertTrue(recipe.isFavorite)
        assertNull(recipe.imageUrl)
    }

    @Test
    fun `unknown difficulty falls back to easy`() {
        assertEquals(Difficulty.EASY, Difficulty.fromApi("unknown"))
        assertEquals(Difficulty.EASY, Difficulty.fromApi(null))
        assertEquals(Difficulty.HARD, Difficulty.fromApi("HARD"))
    }

    @Test
    fun `recipe dto without category uses fallback category`() {
        val recipe = RecipeDto(id = 1, name = "Tanpa Kategori", category = null).toDomain()

        assertEquals("umum", recipe.category.slug)
        assertEquals(emptyList<String>(), recipe.ingredients)
        assertEquals(emptyList<String>(), recipe.steps)
    }
}
