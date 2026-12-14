package com.example.masakaja.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import com.bumptech.glide.Glide
import com.bumptech.glide.load.resource.bitmap.CenterCrop
import com.bumptech.glide.load.resource.bitmap.RoundedCorners
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.masakaja.R
import com.example.masakaja.databinding.ItemRecipeBinding
import com.example.masakaja.model.Difficulty
import com.example.masakaja.model.Recipe

/**
 * Adapter for recipe grid/list RecyclerView
 */
class RecipeAdapter(
    private val onRecipeClick: (Recipe) -> Unit,
    private val onFavoriteClick: (Recipe) -> Unit
) : ListAdapter<Recipe, RecipeAdapter.RecipeViewHolder>(RecipeDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecipeViewHolder {
        val binding = ItemRecipeBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return RecipeViewHolder(binding)
    }

    override fun onBindViewHolder(holder: RecipeViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class RecipeViewHolder(
        private val binding: ItemRecipeBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        init {
            binding.root.setOnClickListener {
                val position = bindingAdapterPosition
                if (position != RecyclerView.NO_POSITION) {
                    onRecipeClick(getItem(position))
                }
            }

            binding.btnFavorite.setOnClickListener {
                val position = bindingAdapterPosition
                if (position != RecyclerView.NO_POSITION) {
                    onFavoriteClick(getItem(position))
                }
            }
        }

        fun bind(recipe: Recipe) {
            binding.apply {
                tvRecipeName.text = recipe.name
                tvCookingTime.text = itemView.context.getString(
                    R.string.recipe_time_format,
                    recipe.cookingTime
                )
                tvDifficulty.text = recipe.difficulty.displayName
                
                val imageCornerRadius = itemView.resources.getDimensionPixelSize(R.dimen.radius_md)
                Glide.with(ivRecipeImage)
                    .load(recipe.imageUrl ?: R.drawable.placeholder_recipe)
                    .placeholder(R.drawable.placeholder_recipe)
                    .error(R.drawable.placeholder_recipe)
                    .transform(CenterCrop(), RoundedCorners(imageCornerRadius))
                    .into(ivRecipeImage)
                
                // Set favorite icon
                val favoriteIcon = if (recipe.isFavorite) {
                    R.drawable.ic_favorite
                } else {
                    R.drawable.ic_favorite_border
                }
                btnFavorite.setImageResource(favoriteIcon)
                
                // Set difficulty badge color
                val difficultyColor = when (recipe.difficulty) {
                    Difficulty.EASY -> R.color.difficulty_easy
                    Difficulty.MEDIUM -> R.color.difficulty_medium
                    Difficulty.HARD -> R.color.difficulty_hard
                }
                tvDifficulty.setBackgroundColor(
                    ContextCompat.getColor(itemView.context, difficultyColor)
                )
            }
        }
    }

    class RecipeDiffCallback : DiffUtil.ItemCallback<Recipe>() {
        override fun areItemsTheSame(oldItem: Recipe, newItem: Recipe): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: Recipe, newItem: Recipe): Boolean {
            return oldItem == newItem
        }
    }
}
