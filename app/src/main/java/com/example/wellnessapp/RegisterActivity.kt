package com.example.wellnessapp

import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.example.wellnessapp.databinding.ActivityRegisterBinding
import com.example.wellnessapp.model.RegisterRequest
import com.example.wellnessapp.network.RetrofitClient
import com.example.wellnessapp.network.problem
import kotlinx.coroutines.launch

// Author: ajsnh123
class RegisterActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegisterBinding
    private val usernamePattern = Regex("^[A-Za-z0-9_]{3,30}$")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        binding.buttonSubmit.setOnClickListener { submit() }
    }

    private fun submit() {
        binding.apply {
            layoutUsername.error = null
            layoutPassword.error = null
            layoutConfirmPassword.error = null
            layoutDisplayName.error = null

            val username = editUsername.text.toString().trim()
            val password = editPassword.text.toString()
            val confirmPassword = editConfirmPassword.text.toString()
            val displayName = editDisplayName.text.toString().trim()

            if (!usernamePattern.matches(username)) {
                layoutUsername.error = getString(R.string.error_username_format)
                return
            } else if (password.length < 8) {
                layoutPassword.error = getString(R.string.error_password_length)
                return
            } else if (confirmPassword != password) {
                layoutConfirmPassword.error = getString(R.string.error_password_mismatch)
                return
            }

            buttonSubmit.isEnabled = false
            lifecycleScope.launch {
                try {
                    val response = RetrofitClient.api.register(
                        RegisterRequest(username, password, displayName.ifEmpty { null })
                    )
                    val body = response.body()
                    if (response.isSuccessful && body != null) {
                        showToast(getString(R.string.register_success, body.username))
                        finish()
                    } else if (response.code() == 409) {
                        layoutUsername.error = response.problem()?.title
                    } else if (response.code() == 400) {
                        val fields = mapOf(
                            "username" to layoutUsername,
                            "password" to layoutPassword,
                            "displayName" to layoutDisplayName
                        )
                        val problem = response.problem()
                        fields.forEach { (key, layout) -> layout.error = problem?.errors?.get(key)?.firstOrNull() }
                    } else {
                        showToast(response.problem()?.title ?: getString(R.string.error_unknown, response.code()))
                    }
                } catch (e: Exception) {
                    Log.e("Register", "request failed", e)
                    showToast(getString(R.string.error_network))
                } finally {
                    buttonSubmit.isEnabled = true
                }
            }
        }
    }

    private fun showToast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
}
