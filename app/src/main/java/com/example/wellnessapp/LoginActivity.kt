package com.example.wellnessapp

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.example.wellnessapp.data.SessionManager
import com.example.wellnessapp.databinding.ActivityLoginBinding
import com.example.wellnessapp.model.LoginRequest
import com.example.wellnessapp.network.RetrofitClient
import com.example.wellnessapp.network.problem
import kotlinx.coroutines.launch

// Author: ajsnh123
class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)
        if(SessionManager(this).isLoggedIn()){
            startActivity(Intent(this, MainActivity::class.java))
            finish()
            return
        }
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        binding.apply {
            buttonLogin.setOnClickListener { login() }
            buttonCreateAccount.setOnClickListener { register() }
        }
    }

    private fun login() {
        binding.apply {
            layoutLogUsername.error = null
            layoutLogPassword.error = null

            val username = editLogUsername.text.toString().trim()
            val password = editLogPassword.text.toString()
            if (username.isBlank()) {
                layoutLogUsername.error = getString(R.string.error_username_required)
                return
            } else if (password.isBlank()) {
                layoutLogPassword.error = getString(R.string.error_password_required)
                return
            }

            buttonLogin.isEnabled = false
            lifecycleScope.launch {
                try {
                    val response = RetrofitClient.api.login(LoginRequest(username, password))
                    val body = response.body()
                    if (response.isSuccessful && body != null) {
                        showToast(getString(R.string.login_welcome, body.user.displayName ?: body.user.username))
                        SessionManager(this@LoginActivity).save(body)
                        startActivity(Intent(this@LoginActivity, MainActivity::class.java))
                        finish()
                    } else if (response.code() == 401) {
                        layoutLogPassword.error = getString(R.string.error_invalid_login)
                    } else {
                        showToast(response.problem()?.title ?: getString(R.string.error_unknown, response.code()))
                    }
                } catch (e: Exception) {
                    Log.e("Login", "request failed", e)
                    showToast(getString(R.string.error_network))
                } finally {
                    buttonLogin.isEnabled = true
                }
            }
        }
    }

    private fun register() {
        startActivity(Intent(this, RegisterActivity::class.java))
    }

    private fun showToast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
}
