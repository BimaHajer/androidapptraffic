package com.example.myapplication1

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.myapplication1.api.SessionManager
import com.example.myapplication1.databinding.ActivityLoginBinding
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private lateinit var session: SessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.hide()
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        session = SessionManager(this)

        // ✅ Already logged in → skip
        if (session.isLoggedIn()) {
            goToHome()
            return
        }

        setupClickListeners()
    }

    private fun setupClickListeners() {
        binding.btnLogin.setOnClickListener {
            val username    = binding.username.text.toString().trim()
            val password = binding.etPassword.text.toString()

            if (username.isEmpty() || password.isEmpty()) {
                Snackbar.make(
                    binding.root,
                    "Please fill all fields",
                    Snackbar.LENGTH_SHORT
                ).show()
                return@setOnClickListener
            }

            performLogin(username, password)
        }
        binding.tvRegister.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }
    }

    private fun performLogin(username: String, password: String) {
        binding.progressBar.visibility = View.VISIBLE
        binding.btnLogin.isEnabled     = false

        lifecycleScope.launch {
            try {
                val response = RetrofitClient.instance.login(
                    LoginRequest(
                        username =    username,
                        password = password
                    )
                )

                if (response.isSuccessful) {
                    val body = response.body()!!

                    // ✅ Save all patient data
                    session.saveSession(body)
                    /*
                    NotificationScheduler.scheduleDailyReport(this@LoginActivity)
                    NotificationScheduler.scheduleMedicationReminders(this@LoginActivity)*/
                    Snackbar.make(
                        binding.root,
                        "Welcome ${body.user.username}!",
                        Snackbar.LENGTH_SHORT
                    ).show()
                    goToHome()
                } else {
                    Snackbar.make(
                        binding.root,
                        "❌ Invalid email or password",
                        Snackbar.LENGTH_LONG
                    ).show()
                }

            }
            catch (e: java.net.ConnectException) {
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

            }
            catch (e: Exception) {
                Snackbar.make(
                    binding.root,
                    "⚠️ Cannot connect to server",
                    Snackbar.LENGTH_LONG
                ).show()
            } finally {
                binding.progressBar.visibility = View.GONE
                binding.btnLogin.isEnabled     = true
            }
        }
    }

    private fun goToHome() {
        startActivity(Intent(this, MapActivity::class.java))
        finish()
    }
}