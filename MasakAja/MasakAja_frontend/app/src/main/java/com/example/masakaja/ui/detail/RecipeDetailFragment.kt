package com.example.masakaja.ui.detail

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import com.bumptech.glide.Glide
import com.bumptech.glide.load.resource.bitmap.CenterCrop
import com.bumptech.glide.load.resource.bitmap.RoundedCorners
import com.example.masakaja.R
import com.example.masakaja.databinding.FragmentRecipeDetailBinding
import com.example.masakaja.model.Recipe
import com.example.masakaja.ui.common.UiState

class RecipeDetailFragment : Fragment() {

    private var _binding: FragmentRecipeDetailBinding? = null
    private val binding get() = _binding!!

    private val viewModel: RecipeDetailViewModel by viewModels()
    private val args: RecipeDetailFragmentArgs by navArgs()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentRecipeDetailBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupToolbar()
        setupFavoriteButton()
        observeState()

        binding.btnRetry.setOnClickListener { viewModel.retry() }
        viewModel.load(args.recipeId)
    }

    private fun setupToolbar() {
        binding.toolbar.setNavigationOnClickListener {
            findNavController().navigateUp()
        }
    }

    private fun setupFavoriteButton() {
        binding.fabFavorite.setOnClickListener { viewModel.toggleFavorite() }
    }

    private fun observeState() {
        viewModel.state.observe(viewLifecycleOwner) { state ->
            binding.progressBar.isVisible = state is UiState.Loading
            binding.errorState.isVisible = state is UiState.Error

            when (state) {
                is UiState.Success -> {
                    binding.errorState.isVisible = false
                    displayRecipe(state.data)
                }

                is UiState.Error -> binding.tvErrorMessage.text = state.message

                else -> Unit
            }
        }

        viewModel.message.observe(viewLifecycleOwner) { message ->
            if (!message.isNullOrBlank()) {
                Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
                viewModel.consumeMessage()
            }
        }
    }

    private fun updateFavoriteIcon(recipe: Recipe) {
        val icon = if (recipe.isFavorite) R.drawable.ic_favorite else R.drawable.ic_favorite_border
        binding.fabFavorite.setImageResource(icon)
    }

    private fun displayRecipe(recipe: Recipe) {
        binding.apply {
            collapsingToolbar.title = recipe.name

            val imageCornerRadius = resources.getDimensionPixelSize(R.dimen.radius_md)
            Glide.with(ivRecipeImage)
                .load(recipe.imageUrl ?: R.drawable.placeholder_recipe)
                .placeholder(R.drawable.placeholder_recipe)
                .error(R.drawable.placeholder_recipe)
                .transform(CenterCrop(), RoundedCorners(imageCornerRadius))
                .into(ivRecipeImage)

            tvRecipeName.text = recipe.name
            tvDescription.text = recipe.description
            tvCookingTime.text = getString(R.string.recipe_time_format, recipe.cookingTime)
            tvServings.text = getString(R.string.recipe_serving_format, recipe.servings)
            tvDifficulty.text = recipe.difficulty.displayName

            displayIngredients(recipe.ingredients)
            displaySteps(recipe.steps)
            updateFavoriteIcon(recipe)
        }
    }

    private fun displayIngredients(ingredients: List<String>) {
        binding.llIngredients.removeAllViews()

        ingredients.forEach { ingredient ->
            binding.llIngredients.addView(createIngredientView(ingredient))
        }
    }

    private fun createIngredientView(ingredient: String): View {
        val layout = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = resources.getDimensionPixelSize(R.dimen.spacing_sm)
            }
        }

        val bullet = TextView(requireContext()).apply {
            text = "•"
            textSize = 16f
            setTextColor(resources.getColor(R.color.primary, null))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                marginEnd = resources.getDimensionPixelSize(R.dimen.spacing_sm)
            }
        }

        val text = TextView(requireContext()).apply {
            this.text = ingredient
            textSize = 14f
            setTextColor(resources.getColor(R.color.text_primary, null))
            layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
            )
        }

        layout.addView(bullet)
        layout.addView(text)

        return layout
    }

    private fun displaySteps(steps: List<String>) {
        binding.llSteps.removeAllViews()

        steps.forEachIndexed { index, step ->
            binding.llSteps.addView(createStepView(index + 1, step))
        }
    }

    private fun createStepView(stepNumber: Int, step: String): View {
        val layout = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = resources.getDimensionPixelSize(R.dimen.spacing_md)
            }
        }

        val numberView = TextView(requireContext()).apply {
            text = stepNumber.toString()
            textSize = 14f
            setTextColor(resources.getColor(R.color.text_on_primary, null))
            setBackgroundResource(R.drawable.bg_step_number)
            gravity = android.view.Gravity.CENTER
            val size = resources.getDimensionPixelSize(R.dimen.icon_lg)
            layoutParams = LinearLayout.LayoutParams(size, size).apply {
                marginEnd = resources.getDimensionPixelSize(R.dimen.spacing_md)
            }
        }

        val text = TextView(requireContext()).apply {
            this.text = step
            textSize = 14f
            setTextColor(resources.getColor(R.color.text_primary, null))
            layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
            )
        }

        layout.addView(numberView)
        layout.addView(text)

        return layout
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
