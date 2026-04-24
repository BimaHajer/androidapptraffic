package com.example.myapplication1

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.myapplication1.databinding.ActivityRegisterBinding
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

class RegisterActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegisterBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.hide()
        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupClickListeners()
    }

    private fun setupClickListeners() {

        binding.btnRegister.setOnClickListener {
            val username        = binding.etUsername.text.toString().trim()
            val email           = binding.etEmail.text.toString().trim()
            val password        = binding.etPassword.text.toString()
            val confirmPassword = binding.etConfirmPassword.text.toString()

            if (!validateInputs(username, email, password, confirmPassword)) return@setOnClickListener

            performRegister(username, email, password)
        }

        // Already have an account? → go back to Login
        binding.tvLogin.setOnClickListener {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }
    }

    // ─── Validation ────────────────────────────────────────────────────────────

    private fun validateInputs(
        username: String,
        email: String,
        password: String,
        confirmPassword: String
    ): Boolean {

        if (username.isEmpty()) {
            showError("Username is required")
            binding.etUsername.requestFocus()
            return false
        }

        if (username.length < 3) {
            showError("Username must be at least 3 characters")
            binding.etUsername.requestFocus()
            return false
        }

        if (email.isEmpty()) {
            showError("Email is required")
            binding.etEmail.requestFocus()
            return false
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            showError("Please enter a valid email address")
            binding.etEmail.requestFocus()
            return false
        }

        if (password.isEmpty()) {
            showError("Password is required")
            binding.etPassword.requestFocus()
            return false
        }

        if (password.length < 8) {
            showError("Password must be at least 8 characters")
            binding.etPassword.requestFocus()
            return false
        }

        if (confirmPassword.isEmpty()) {
            showError("Please confirm your password")
            binding.etConfirmPassword.requestFocus()
            return false
        }

        if (password != confirmPassword) {
            showError("Passwords do not match")
            binding.etConfirmPassword.requestFocus()
            return false
        }

        hideError()
        return true
    }

    // ─── API Call ──────────────────────────────────────────────────────────────

    private fun performRegister(username: String, email: String, password: String) {
        binding.progressBar.visibility = View.VISIBLE
        binding.btnRegister.isEnabled  = false
        hideError()

        lifecycleScope.launch {
            try {
                val response = RetrofitClient.instance.register(
                    RegisterRequest(
                        username = username,
                        email    = email,
                        password = password
                    )
                )

                if (response.isSuccessful) {
                    Snackbar.make(
                        binding.root,
                        "✅ Account created! Please sign in.",
                        Snackbar.LENGTH_LONG
                    ).show()

                    // Small delay so user sees the success message, then go to Login
                    binding.root.postDelayed({
                        startActivity(Intent(this@RegisterActivity, LoginActivity::class.java))
                        finish()
                    }, 1500)

                } else {
                    // Parse error body from Django (e.g. {"username":["already exists"]})
                    val errorBody = response.errorBody()?.string()
                    val message   = parseErrorMessage(errorBody)
                    showError(message)
                    Snackbar.make(
                        binding.root,
                        "❌ $message",
                        Snackbar.LENGTH_LONG
                    ).show()
                }

            } catch (e: java.net.ConnectException) {
                Snackbar.make(
                    binding.root,
                    "❌ Cannot reach server - check IP",
                    Snackbar.LENGTH_LONG
                ).show()

            } catch (e: java.net.SocketTimeoutException) {
                Snackbar.make(
                    binding.root,
                    "⏱️ Server timeout - check firewall",
                    Snackbar.LENGTH_LONG
                ).show()

            } catch (e: Exception) {
                Snackbar.make(
                    binding.root,
                    "⚠️ Unexpected error: ${e.localizedMessage}",
                    Snackbar.LENGTH_LONG
                ).show()

            } finally {
                binding.progressBar.visibility = View.GONE
                binding.btnRegister.isEnabled  = true
            }
        }
    }

    // ─── Helpers ───────────────────────────────────────────────────────────────

    private fun showError(message: String) {
        binding.tvError.text       = message
        binding.tvError.visibility = View.VISIBLE
    }

    private fun hideError() {
        binding.tvError.visibility = View.GONE
    }

    /**
     * Django returns errors like:
     *   {"username":["A user with that username already exists."]}
     *   {"email":["Enter a valid email address."]}
     *   {"password":["This password is too common."]}
     * This extracts the first readable message.
     */
    private fun parseErrorMessage(errorBody: String?): String {
        if (errorBody.isNullOrBlank()) return "Registration failed"
        return try {
            val json = org.json.JSONObject(errorBody)
            val firstKey = json.keys().next()
            val arr = json.getJSONArray(firstKey)
            "$firstKey: ${arr.getString(0)}"
        } catch (e: Exception) {
            "Registration failed"
        }
    }
}