package com.example.masakaja.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import com.bumptech.glide.Glide
import com.bumptech.glide.load.resource.bitmap.CenterCrop
import com.bumptech.glide.load.resource.bitmap.RoundedCorners
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.masakaja.R
import com.example.masakaja.databinding.ItemFeaturedRecipeBinding
import com.example.masakaja.model.Recipe

/**
 * Adapter for featured recipes horizontal RecyclerView
 */
class FeaturedRecipeAdapter(
    private val onRecipeClick: (Recipe) -> Unit,
    private val onFavoriteClick: (Recipe) -> Unit
) : ListAdapter<Recipe, FeaturedRecipeAdapter.FeaturedRecipeViewHolder>(RecipeDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): FeaturedRecipeViewHolder {
        val binding = ItemFeaturedRecipeBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return FeaturedRecipeViewHolder(binding)
    }

    override fun onBindViewHolder(holder: FeaturedRecipeViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class FeaturedRecipeViewHolder(
        private val binding: ItemFeaturedRecipeBinding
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
                
                val imageCornerRadius = itemView.resources.getDimensionPixelSize(R.dimen.radius_lg)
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
