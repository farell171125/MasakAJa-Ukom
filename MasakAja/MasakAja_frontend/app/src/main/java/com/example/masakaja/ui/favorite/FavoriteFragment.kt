package com.example.masakaja.ui.favorite

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.GridLayoutManager
import com.example.masakaja.adapter.RecipeAdapter
import com.example.masakaja.databinding.FragmentFavoriteBinding
import com.example.masakaja.model.Recipe
import com.example.masakaja.ui.common.UiState

class FavoriteFragment : Fragment() {

    private var _binding: FragmentFavoriteBinding? = null
    private val binding get() = _binding!!

    private val viewModel: FavoriteViewModel by viewModels()
    private lateinit var recipeAdapter: RecipeAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentFavoriteBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupRecyclerView()
        observeState()
        binding.btnRetry.setOnClickListener { viewModel.load() }
    }

    override fun onResume() {
        super.onResume()
        viewModel.load()
    }

    private fun setupRecyclerView() {
        recipeAdapter = RecipeAdapter(
            onRecipeClick = { recipe -> navigateToDetail(recipe) },
            onFavoriteClick = { recipe -> viewModel.remove(recipe) }
        )

        binding.rvFavorites.apply {
            layoutManager = GridLayoutManager(context, 2)
            adapter = recipeAdapter
        }
    }

    private fun observeState() {
        viewModel.state.observe(viewLifecycleOwner) { state ->
            binding.progressBar.isVisible = state is UiState.Loading
            binding.errorState.isVisible = state is UiState.Error
            binding.emptyState.isVisible = state is UiState.Empty
            binding.rvFavorites.isVisible = state is UiState.Success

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
        val action = FavoriteFragmentDirections.actionFavoriteToDetail(recipe.id)
        findNavController().navigate(action)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
