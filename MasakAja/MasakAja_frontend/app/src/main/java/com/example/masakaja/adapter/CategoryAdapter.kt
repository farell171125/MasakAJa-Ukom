package com.example.masakaja.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.masakaja.R
import com.example.masakaja.databinding.ItemCategoryBinding
import com.example.masakaja.model.Category

/**
 * Adapter kategori horizontal. Ikon dipetakan dari slug yang dikirim backend.
 */
class CategoryAdapter(
    private val onCategoryClick: (Category) -> Unit
) : ListAdapter<Category, CategoryAdapter.CategoryViewHolder>(CategoryDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CategoryViewHolder {
        val binding = ItemCategoryBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return CategoryViewHolder(binding)
    }

    override fun onBindViewHolder(holder: CategoryViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class CategoryViewHolder(
        private val binding: ItemCategoryBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        init {
            binding.root.setOnClickListener {
                val position = bindingAdapterPosition
                if (position != RecyclerView.NO_POSITION) {
                    onCategoryClick(getItem(position))
                }
            }
        }

        fun bind(category: Category) {
            binding.apply {
                tvCategoryName.text = category.name

                val (background, icon) = when (category.slug) {
                    "traditional" -> R.drawable.bg_category_traditional to R.drawable.ic_category_traditional
                    "fast-food" -> R.drawable.bg_category_fastfood to R.drawable.ic_category_fastfood
                    "drinks" -> R.drawable.bg_category_drinks to R.drawable.ic_category_drinks
                    "dessert" -> R.drawable.bg_category_dessert to R.drawable.ic_category_dessert
                    else -> R.drawable.bg_category_traditional to R.drawable.ic_category_traditional
                }

                categoryBackground.setBackgroundResource(background)
                ivCategoryIcon.setImageResource(icon)
            }
        }
    }

    class CategoryDiffCallback : DiffUtil.ItemCallback<Category>() {
        override fun areItemsTheSame(oldItem: Category, newItem: Category): Boolean =
            oldItem.id == newItem.id

        override fun areContentsTheSame(oldItem: Category, newItem: Category): Boolean =
            oldItem == newItem
    }
}
