package com.example.masakaja.ui.auth

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.example.masakaja.databinding.ActivityRegisterBinding
import com.example.masakaja.ui.common.UiState
import com.example.masakaja.ui.main.MainActivity

class RegisterActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegisterBinding
    private val viewModel: AuthViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupClickListeners()
        observeState()
    }

    private fun setupClickListeners() {
        binding.btnBack.setOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }

        binding.btnRegister.setOnClickListener { performRegister() }

        binding.tvLogin.setOnClickListener { finish() }
    }

    private fun performRegister() {
        val name = binding.etName.text.toString().trim()
        val email = binding.etEmail.text.toString().trim()
        val password = binding.etPassword.text.toString().trim()
        val confirmPassword = binding.etConfirmPassword.text.toString().trim()

        if (!validateInputs(name, email, password, confirmPassword)) return

        viewModel.register(name, email, password, confirmPassword)
    }

    private fun observeState() {
        viewModel.state.observe(this) { state ->
            when (state) {
                is UiState.Loading -> showLoading(true)

                is UiState.Success -> {
                    showLoading(false)
                    Toast.makeText(
                        this,
                        "Pendaftaran berhasil! Selamat datang ${state.data.name}",
                        Toast.LENGTH_SHORT
                    ).show()
                    navigateToMain()
                }

                is UiState.Error -> showLoading(false)

                UiState.Empty -> showLoading(false)
            }
        }

        viewModel.fieldErrors.observe(this) { errors ->
            binding.tilName.error = errors["name"]
            binding.tilEmail.error = errors["email"]

            val passwordError = errors["password"]
            binding.tilPassword.error = passwordError
            binding.tilConfirmPassword.error = if (
                passwordError != null &&
                (passwordError.contains("cocok", true) || passwordError.contains("confirmation", true))
            ) {
                passwordError
            } else {
                null
            }
        }

        viewModel.message.observe(this) { message ->
            if (!message.isNullOrBlank()) {
                Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
                viewModel.consumeMessage()
            }
        }
    }

    private fun validateInputs(
        name: String,
        email: String,
        password: String,
        confirmPassword: String
    ): Boolean {
        var isValid = true

        if (name.isEmpty()) {
            binding.tilName.error = "Nama tidak boleh kosong"
            isValid = false
        } else if (name.length < 3) {
            binding.tilName.error = "Nama minimal 3 karakter"
            isValid = false
        } else {
            binding.tilName.error = null
        }

        if (email.isEmpty()) {
            binding.tilEmail.error = "Email tidak boleh kosong"
            isValid = false
        } else if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.tilEmail.error = "Format email tidak valid"
            isValid = false
        } else {
            binding.tilEmail.error = null
        }

        if (password.isEmpty()) {
            binding.tilPassword.error = "Password tidak boleh kosong"
            isValid = false
        } else if (password.length < 6) {
            binding.tilPassword.error = "Password minimal 6 karakter"
            isValid = false
        } else {
            binding.tilPassword.error = null
        }

        if (confirmPassword.isEmpty()) {
            binding.tilConfirmPassword.error = "Konfirmasi password tidak boleh kosong"
            isValid = false
        } else if (confirmPassword != password) {
            binding.tilConfirmPassword.error = "Password tidak cocok"
            isValid = false
        } else {
            binding.tilConfirmPassword.error = null
        }

        return isValid
    }

    private fun showLoading(show: Boolean) {
        binding.progressBar.visibility = if (show) View.VISIBLE else View.GONE
        binding.btnRegister.isEnabled = !show
    }

    private fun navigateToMain() {
        val intent = Intent(this, MainActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }
}
