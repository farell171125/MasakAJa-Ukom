package com.example.masakaja.ui.profile

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.text.InputType
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.bumptech.glide.Glide
import com.example.masakaja.R
import com.example.masakaja.databinding.FragmentProfileBinding
import com.example.masakaja.model.User
import com.example.masakaja.ui.auth.LoginActivity
import com.example.masakaja.ui.common.UiState
import com.google.android.material.snackbar.Snackbar
import java.io.File

class ProfileFragment : Fragment() {

    private var _binding: FragmentProfileBinding? = null
    private val binding get() = _binding!!

    private val viewModel: ProfileViewModel by viewModels()

    private val pickAvatar = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri ?: return@registerForActivityResult
        val current = (viewModel.state.value as? UiState.Success)?.data ?: return@registerForActivityResult
        val file = copyToCache(uri)
        if (file == null) {
            Toast.makeText(requireContext(), "Gagal membaca gambar.", Toast.LENGTH_SHORT).show()
            return@registerForActivityResult
        }
        viewModel.updateProfile(current.name, current.email, file)
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupClickListeners()
        observeState()
        viewModel.load()
    }

    private fun setupClickListeners() {
        binding.tvEditProfile.setOnClickListener {
            val current = (viewModel.state.value as? UiState.Success)?.data
            if (current != null) {
                showEditDialog(current)
            } else {
                Toast.makeText(requireContext(), "Data profil belum tersedia.", Toast.LENGTH_SHORT).show()
            }
        }

        binding.ivProfileImage.setOnClickListener { pickAvatar.launch("image/*") }

        binding.tvSettings.setOnClickListener {
            Toast.makeText(requireContext(), "Pengaturan belum tersedia.", Toast.LENGTH_SHORT).show()
        }

        binding.tvLogout.setOnClickListener { viewModel.logout() }
    }

    private fun observeState() {
        viewModel.state.observe(viewLifecycleOwner) { state ->
            binding.progressBar.isVisible = state is UiState.Loading

            when (state) {
                is UiState.Success -> displayUser(state.data)
                is UiState.Error -> showRetry(state.message)
                else -> Unit
            }
        }

        viewModel.message.observe(viewLifecycleOwner) { message ->
            if (!message.isNullOrBlank()) {
                Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
                viewModel.consumeMessage()
            }
        }

        viewModel.loggedOut.observe(viewLifecycleOwner) { loggedOut ->
            if (loggedOut) {
                val intent = Intent(requireContext(), LoginActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                }
                startActivity(intent)
                requireActivity().finish()
            }
        }
    }

    private fun showRetry(message: String) {
        Snackbar.make(binding.root, message, Snackbar.LENGTH_INDEFINITE)
            .setAction(getString(R.string.retry)) { viewModel.load() }
            .show()
    }

    private fun displayUser(user: User) {
        binding.tvUserName.text = user.name
        binding.tvUserEmail.text = user.email

        Glide.with(binding.ivProfileImage)
            .load(user.avatarUrl ?: R.drawable.placeholder_profile)
            .placeholder(R.drawable.placeholder_profile)
            .error(R.drawable.placeholder_profile)
            .into(binding.ivProfileImage)
    }

    private fun showEditDialog(user: User) {
        val container = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 24, 48, 0)
        }

        val nameInput = EditText(requireContext()).apply {
            setText(user.name)
            hint = "Nama"
        }

        val emailInput = EditText(requireContext()).apply {
            setText(user.email)
            hint = "Email"
            inputType = InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
        }

        container.addView(nameInput)
        container.addView(emailInput)

        AlertDialog.Builder(requireContext())
            .setTitle("Edit Profil")
            .setView(container)
            .setPositiveButton("Simpan") { _, _ ->
                viewModel.updateProfile(
                    name = nameInput.text.toString().trim(),
                    email = emailInput.text.toString().trim()
                )
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun copyToCache(uri: Uri): File? = try {
        val file = File(requireContext().cacheDir, "avatar_${System.currentTimeMillis()}.jpg")
        requireContext().contentResolver.openInputStream(uri)?.use { input ->
            file.outputStream().use { output -> input.copyTo(output) }
        }
        file
    } catch (e: Exception) {
        null
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
