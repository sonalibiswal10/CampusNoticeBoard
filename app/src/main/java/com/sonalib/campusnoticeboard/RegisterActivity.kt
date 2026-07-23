// Student ID: 2024EB01194

package com.sonalib.campusnoticeboard

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase

class RegisterActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)
        auth = FirebaseAuth.getInstance()

        val roleSpinner = findViewById<Spinner>(R.id.spRole)
        val roleAdapter = ArrayAdapter.createFromResource(
            this,
            R.array.user_roles,
            android.R.layout.simple_spinner_item
        )
        roleAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        roleSpinner.adapter = roleAdapter

        val emailInput = findViewById<EditText>(R.id.etEmail)
        val passwordInput = findViewById<EditText>(R.id.etPassword)
        val registerButton = findViewById<Button>(R.id.btnRegister)
        val loginLink = findViewById<TextView>(R.id.txtLogin)

        loginLink.setOnClickListener {
            startActivity(Intent(this, LoginActivity::class.java))
        }

        registerButton.setOnClickListener {
            val email = emailInput.text.toString().trim()
            val password = passwordInput.text.toString()
            val selectedRole = roleSpinner.selectedItem?.toString().orEmpty()

            if (email.isEmpty()) {
                emailInput.error = "Enter email"
                emailInput.requestFocus()
                return@setOnClickListener
            }

            if (password.isEmpty()) {
                passwordInput.error = "Enter password"
                passwordInput.requestFocus()
                return@setOnClickListener
            }

            if (selectedRole == getString(R.string.select_role_prompt)) {
                Toast.makeText(this, "Please select a role", Toast.LENGTH_SHORT).show()
                roleSpinner.requestFocus()
                return@setOnClickListener
            }

            if (!AppUtils.isNetworkAvailable(this)) {
                Toast.makeText(this, "Please connect to the internet", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            registerButton.isEnabled = false
            registerButton.text = "Registering..."
            auth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener { task ->
                    if (!task.isSuccessful) {
                        registerButton.isEnabled = true
                        registerButton.text = "Register"
                        Toast.makeText(
                            this,
                            task.exception?.message ?: "Registration failed",
                            Toast.LENGTH_LONG
                        ).show()
                        return@addOnCompleteListener
                    }

                    val uid = auth.currentUser?.uid
                    if (uid == null) {
                        registerButton.isEnabled = true
                        registerButton.text = "Register"
                        Toast.makeText(this, "Registration failed", Toast.LENGTH_SHORT).show()
                        return@addOnCompleteListener
                    }

                    Toast.makeText(this, "Account Created Successfully", Toast.LENGTH_SHORT).show()
                    registerButton.text = "Saving role..."

                    val handler = Handler(Looper.getMainLooper())
                    var profileSaveCompleted = false
                    val timeoutRunnable = Runnable {
                        if (!profileSaveCompleted) {
                            profileSaveCompleted = true
                            registerButton.isEnabled = true
                            registerButton.text = "Register"
                            Toast.makeText(
                                this,
                                "Account created, but role save is taking too long. Check Realtime Database setup.",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }

                    handler.postDelayed(timeoutRunnable, 15_000L)

                    try {
                        FirebaseDatabase.getInstance()
                            .getReference("users")
                            .child(uid)
                            .setValue(UserProfile(email, selectedRole))
                            .addOnCompleteListener { profileTask ->
                                if (profileSaveCompleted) {
                                    return@addOnCompleteListener
                                }

                                profileSaveCompleted = true
                                handler.removeCallbacks(timeoutRunnable)
                                registerButton.isEnabled = true
                                registerButton.text = "Register"

                                if (profileTask.isSuccessful) {
                                    startActivity(Intent(this, LoginActivity::class.java))
                                    finish()
                                } else {
                                    Toast.makeText(
                                        this,
                                        profileTask.exception?.message ?: "Could not save role",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                            }
                    } catch (exception: Exception) {
                        profileSaveCompleted = true
                        handler.removeCallbacks(timeoutRunnable)
                        registerButton.isEnabled = true
                        registerButton.text = "Register"
                        Toast.makeText(
                            this,
                            "Account created, but Realtime Database is not configured correctly.",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
        }
    }
}
