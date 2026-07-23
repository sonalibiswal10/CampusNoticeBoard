// Student ID: 2024EB01194

package com.sonalib.campusnoticeboard

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase

class LoginActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)
        auth = FirebaseAuth.getInstance()

        val emailInput = findViewById<EditText>(R.id.etLoginEmail)
        val passwordInput = findViewById<EditText>(R.id.etLoginPassword)
        val loginButton = findViewById<Button>(R.id.btnLogin)

        loginButton.setOnClickListener {
            val email = emailInput.text.toString().trim()
            val password = passwordInput.text.toString()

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

            if (!AppUtils.isNetworkAvailable(this)) {
                Toast.makeText(this, "Please connect to the internet", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            loginButton.isEnabled = false
            loginButton.text = "Logging in..."
            auth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener { task ->
                    if (!task.isSuccessful) {
                        loginButton.isEnabled = true
                        loginButton.text = "Login"
                        Toast.makeText(
                            this,
                            task.exception?.message ?: "Login failed",
                            Toast.LENGTH_LONG
                        ).show()
                        return@addOnCompleteListener
                    }

                    val uid = auth.currentUser?.uid
                    if (uid == null) {
                        loginButton.isEnabled = true
                        loginButton.text = "Login"
                        Toast.makeText(this, "Login failed", Toast.LENGTH_SHORT).show()
                        return@addOnCompleteListener
                    }

                    loginButton.text = "Loading role..."
                    val handler = Handler(Looper.getMainLooper())
                    var roleLoadCompleted = false
                    val timeoutRunnable = Runnable {
                        if (!roleLoadCompleted) {
                            roleLoadCompleted = true
                            loginButton.isEnabled = true
                            loginButton.text = "Login"
                            Toast.makeText(
                                this,
                                "Login successful, but role loading timed out. Check Realtime Database setup.",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }

                    handler.postDelayed(timeoutRunnable, 15_000L)

                    try {
                        FirebaseDatabase.getInstance()
                            .getReference("users")
                            .child(uid)
                            .get()
                            .addOnSuccessListener { snapshot ->
                                if (roleLoadCompleted) {
                                    return@addOnSuccessListener
                                }

                                roleLoadCompleted = true
                                handler.removeCallbacks(timeoutRunnable)
                                loginButton.isEnabled = true
                                loginButton.text = "Login"

                                val role = snapshot.child("role").getValue(String::class.java).orEmpty()
                                if (role.isEmpty()) {
                                    Toast.makeText(
                                        this,
                                        "User role not found. Register again after Realtime Database is set up.",
                                        Toast.LENGTH_LONG
                                    ).show()
                                    return@addOnSuccessListener
                                }

                                getSharedPreferences(AppUtils.PREFS_NAME, MODE_PRIVATE)
                                    .edit()
                                    .putString(AppUtils.KEY_EMAIL, email)
                                    .putString(AppUtils.KEY_ROLE, role)
                                    .apply()

                                startActivity(Intent(this, WelcomeActivity::class.java))
                                finish()
                            }
                            .addOnFailureListener { exception ->
                                if (roleLoadCompleted) {
                                    return@addOnFailureListener
                                }

                                roleLoadCompleted = true
                                handler.removeCallbacks(timeoutRunnable)
                                loginButton.isEnabled = true
                                loginButton.text = "Login"
                                Toast.makeText(
                                    this,
                                    exception.message ?: "Could not load user role",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                    } catch (exception: Exception) {
                        roleLoadCompleted = true
                        handler.removeCallbacks(timeoutRunnable)
                        loginButton.isEnabled = true
                        loginButton.text = "Login"
                        Toast.makeText(
                            this,
                            "Login successful, but Realtime Database is not configured correctly.",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
        }
    }
}
