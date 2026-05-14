package com.example.janaushadhifinder

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.janaushadhifinder.databinding.ActivityLoginBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private lateinit var sessionManager: SessionManager
    private lateinit var db: AppDatabase
    private var isLoginMode = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        sessionManager = SessionManager(this)
        db = AppDatabase.getDatabase(this)
        
        // Auto-login if session exists
        if (sessionManager.getUserId() != null) {
            startMainActivity()
        }

        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.tvToggleAuth.setOnClickListener {
            toggleAuthMode()
        }

        binding.btnLogin.setOnClickListener {
            handleAuth()
        }
    }

    private fun toggleAuthMode() {
        isLoginMode = !isLoginMode
        if (isLoginMode) {
            binding.tvTitle.text = "LOGIN"
            binding.btnLogin.text = "LOGIN"
            binding.tvToggleAuth.text = "Don't have an account? Sign Up"
        } else {
            binding.tvTitle.text = "SIGN UP"
            binding.btnLogin.text = "CREATE ACCOUNT"
            binding.tvToggleAuth.text = "Already have an account? Login"
        }
    }

    private fun handleAuth() {
        val email = binding.etEmail.text.toString().trim()
        val password = binding.etPassword.text.toString().trim()

        if (validateInputs(email, password)) {
            lifecycleScope.launch {
                if (isLoginMode) {
                    performLogin(email, password)
                } else {
                    performSignUp(email, password)
                }
            }
        }
    }

    private suspend fun performLogin(email: String, password: String) {
        val user = withContext(Dispatchers.IO) {
            db.userDao().getUserByEmail(email)
        }

        if (user != null && user.password == password) {
            sessionManager.saveUserSession(email)
            startMainActivity()
        } else {
            withContext(Dispatchers.Main) {
                Toast.makeText(this@LoginActivity, "Invalid email or password", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private suspend fun performSignUp(email: String, password: String) {
        val newUser = User(email, password)
        val result = withContext(Dispatchers.IO) {
            db.userDao().insertUser(newUser)
        }

        if (result != -1L) {
            withContext(Dispatchers.Main) {
                Toast.makeText(this@LoginActivity, "Account created successfully", Toast.LENGTH_SHORT).show()
                toggleAuthMode()
            }
        } else {
            withContext(Dispatchers.Main) {
                Toast.makeText(this@LoginActivity, "Email already exists", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun startMainActivity() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }

    private fun validateInputs(email: String, pass: String): Boolean {
        var isValid = true

        if (email.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.tilEmail.error = "Enter a valid email address"
            isValid = false
        } else {
            binding.tilEmail.error = null
        }

        if (pass.length < 4) {
            binding.tilPassword.error = "Password must be at least 4 characters"
            isValid = false
        } else {
            binding.tilPassword.error = null
        }

        return isValid
    }
}
