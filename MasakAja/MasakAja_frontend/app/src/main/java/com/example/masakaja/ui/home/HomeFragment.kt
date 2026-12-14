package com.example.masakaja.ui.home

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
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.masakaja.R
import com.example.masakaja.adapter.CategoryAdapter
import com.example.masakaja.adapter.FeaturedRecipeAdapter
import com.example.masakaja.adapter.RecipeAdapter
import com.example.masakaja.data.UserRepository
import com.example.masakaja.databinding.FragmentHomeBinding
import com.example.masakaja.model.Category
import com.example.masakaja.model.Recipe
import com.example.masakaja.ui.common.UiState

class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!

    private val viewModel: HomeViewModel by viewModels()

    private lateinit var featuredAdapter: FeaturedRecipeAdapter
    private lateinit var categoryAdapter: CategoryAdapter
    private lateinit var popularAdapter: RecipeAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupUserInfo()
        setupRecyclerViews()
        setupClickListeners()
        observeState()
    }

    override fun onResume() {
        super.onResume()
        viewModel.load()
    }

    private fun setupUserInfo() {
        val user = UserRepository.cachedUser()
        if (user != null) {
            binding.tvUserName.text = user.name
            binding.tvGreeting.text = getGreeting()
        } else {
            binding.tvUserName.text = getString(R.string.app_name)
            binding.tvGreeting.text = getString(R.string.login_subtitle)
        }
    }

    private fun getGreeting(): String {
        val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
        return when {
            hour < 12 -> "Selamat Pagi!"
            hour < 15 -> "Selamat Siang!"
            hour < 18 -> "Selamat Sore!"
            else -> "Selamat Malam!"
        }
    }

    private fun setupRecyclerViews() {
        featuredAdapter = FeaturedRecipeAdapter(
            onRecipeClick = { recipe -> navigateToDetail(recipe) },
            onFavoriteClick = { recipe -> viewModel.toggleFavorite(recipe) }
        )
        binding.rvFeatured.apply {
            layoutManager = LinearLayoutManager(context, LinearLayoutManager.HORIZONTAL, false)
            adapter = featuredAdapter
        }

        categoryAdapter = CategoryAdapter { category ->
            navigateToRecipeList(category)
        }
        binding.rvCategories.apply {
            layoutManager = LinearLayoutManager(context, LinearLayoutManager.HORIZONTAL, false)
            adapter = categoryAdapter
        }

        popularAdapter = RecipeAdapter(
            onRecipeClick = { recipe -> navigateToDetail(recipe) },
            onFavoriteClick = { recipe -> viewModel.toggleFavorite(recipe) }
        )
        binding.rvPopular.apply {
            layoutManager = GridLayoutManager(context, 2)
            adapter = popularAdapter
            isNestedScrollingEnabled = false
        }
    }

    private fun setupClickListeners() {
        binding.searchCard.setOnClickListener { performSearch() }

        binding.etSearch.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH) {
                performSearch()
                true
            } else {
                false
            }
        }

        binding.tvSeeAllFeatured.setOnClickListener { navigateToRecipeList(null) }
        binding.tvSeeAllPopular.setOnClickListener { navigateToRecipeList(null) }

        binding.ivProfile.setOnClickListener {
            findNavController().navigate(R.id.profileFragment)
        }

        binding.btnRetry.setOnClickListener { viewModel.load() }
    }

    private fun observeState() {
        viewModel.state.observe(viewLifecycleOwner) { state ->
            binding.progressBar.isVisible = state is UiState.Loading
            binding.errorState.isVisible = state is UiState.Error || state is UiState.Empty

            when (state) {
                is UiState.Loading -> Unit

                is UiState.Success -> {
                    binding.tvErrorMessage.text = ""
                    featuredAdapter.submitList(state.data.featured)
                    popularAdapter.submitList(state.data.popular)
                    categoryAdapter.submitList(state.data.categories)
                }

                is UiState.Error -> {
                    binding.tvErrorMessage.text = state.message
                }

                UiState.Empty -> {
                    featuredAdapter.submitList(emptyList())
                    popularAdapter.submitList(emptyList())
                    categoryAdapter.submitList(emptyList())
                    binding.tvErrorMessage.text = "Belum ada resep yang tersedia."
                }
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
        val action = HomeFragmentDirections.actionHomeToDetail(recipe.id)
        findNavController().navigate(action)
    }

    private fun navigateToRecipeList(category: Category?) {
        val categoryId = category?.id ?: -1
        val action = HomeFragmentDirections.actionHomeToRecipeList(
            categoryId,
            "",
            category?.name.orEmpty()
        )
        findNavController().navigate(action)
    }

    private fun performSearch() {
        val query = binding.etSearch.text.toString().trim()
        if (query.isNotEmpty()) {
            val action = HomeFragmentDirections.actionHomeToRecipeList(-1, query)
            findNavController().navigate(action)
            binding.etSearch.setText("")
        } else {
            Toast.makeText(context, "Masukkan kata kunci pencarian", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
