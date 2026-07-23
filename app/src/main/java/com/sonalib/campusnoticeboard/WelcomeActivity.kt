// Student ID: 2024EB01194

package com.sonalib.campusnoticeboard

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.google.firebase.auth.FirebaseAuth

class WelcomeActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_welcome)

        val prefs = getSharedPreferences(AppUtils.PREFS_NAME, MODE_PRIVATE)
        val email = prefs.getString(AppUtils.KEY_EMAIL, null)
        val role = prefs.getString(AppUtils.KEY_ROLE, null)

        if (email == null || role == null) {
            startActivity(Intent(this, RegisterActivity::class.java))
            finish()
            return
        }

        findViewById<TextView>(R.id.tvWelcomeEmail).text = "Welcome, $email"
        findViewById<TextView>(R.id.tvWelcomeRole).text = "Role: $role"

        requestNotificationPermission()
        startService(Intent(this, NoticeNotificationService::class.java))

        findViewById<Button>(R.id.btnOpenNoticeBoard).setOnClickListener {
            startActivity(Intent(this, NoticeBoardActivity::class.java))
        }

        findViewById<Button>(R.id.btnLogout).setOnClickListener {
            prefs.edit().clear().apply()
            FirebaseAuth.getInstance().signOut()
            stopService(Intent(this, NoticeNotificationService::class.java))
            startActivity(Intent(this, RegisterActivity::class.java))
            finish()
        }
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            return
        }

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                101
            )
        }
    }
}
