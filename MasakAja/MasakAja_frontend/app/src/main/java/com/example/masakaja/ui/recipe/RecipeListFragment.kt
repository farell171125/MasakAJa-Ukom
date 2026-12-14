package com.example.masakaja.ui.recipe

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.masakaja.R
import com.example.masakaja.adapter.RecipeAdapter
import com.example.masakaja.databinding.FragmentRecipeListBinding
import com.example.masakaja.model.Recipe
import com.example.masakaja.ui.common.UiState

class RecipeListFragment : Fragment() {

    private var _binding: FragmentRecipeListBinding? = null
    private val binding get() = _binding!!

    private val viewModel: RecipeListViewModel by viewModels()
    private val args: RecipeListFragmentArgs by navArgs()

    private lateinit var recipeAdapter: RecipeAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentRecipeListBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupToolbar()
        setupRecyclerView()
        observeState()

        viewModel.load(
            categoryId = args.categoryId.takeIf { it > 0 },
            search = args.searchQuery.takeIf { it.isNotBlank() }
        )
    }

    private fun setupToolbar() {
        val title = when {
            args.searchQuery.isNotBlank() ->
                getString(R.string.search_results_title, args.searchQuery)
            args.categoryName.isNotBlank() -> args.categoryName
            args.categoryId > 0 -> getString(R.string.home_categories)
            else -> getString(R.string.recipe_list_title)
        }

        binding.toolbar.title = title
        binding.toolbar.setNavigationOnClickListener {
            findNavController().navigateUp()
        }
    }

    private fun setupRecyclerView() {
        recipeAdapter = RecipeAdapter(
            onRecipeClick = { recipe -> navigateToDetail(recipe) },
            onFavoriteClick = { recipe -> viewModel.toggleFavorite(recipe) }
        )

        binding.rvRecipes.apply {
            layoutManager = GridLayoutManager(context, 2)
            adapter = recipeAdapter
            addOnScrollListener(object : RecyclerView.OnScrollListener() {
                override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                    if (dy > 0 && !recyclerView.canScrollVertically(1)) {
                        viewModel.loadMore()
                    }
                }
            })
        }

        binding.btnRetry.setOnClickListener { viewModel.retry() }
    }

    private fun observeState() {
        viewModel.state.observe(viewLifecycleOwner) { state ->
            binding.progressBar.isVisible = state is UiState.Loading
            binding.errorState.isVisible = state is UiState.Error
            binding.emptyState.isVisible = state is UiState.Empty
            binding.rvRecipes.isVisible = state is UiState.Success

            when (state) {
                is UiState.Success -> recipeAdapter.submitList(state.data)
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

    private fun navigateToDetail(recipe: Recipe) {
        val action = RecipeListFragmentDirections.actionRecipeListToDetail(recipe.id)
        findNavController().navigate(action)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
