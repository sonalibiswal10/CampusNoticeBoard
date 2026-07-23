// Student ID: 2024EB01194

package com.sonalib.campusnoticeboard

import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class NoticeBoardActivity : AppCompatActivity() {

    private val database = FirebaseDatabase.getInstance().getReference("notices")
    private lateinit var noticesAdapter: ArrayAdapter<String>
    private val noticeItems = mutableListOf<String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_notice_board)

        val prefs = getSharedPreferences(AppUtils.PREFS_NAME, MODE_PRIVATE)
        val email = prefs.getString(AppUtils.KEY_EMAIL, "").orEmpty()
        val role = prefs.getString(AppUtils.KEY_ROLE, "").orEmpty()

        findViewById<TextView>(R.id.tvNoticeUser).text = "Logged in: $email"
        findViewById<TextView>(R.id.tvNoticeRole).text = "Role: $role"

        val formContainer = findViewById<LinearLayout>(R.id.noticeFormContainer)
        val titleInput = findViewById<EditText>(R.id.etNoticeTitle)
        val descriptionInput = findViewById<EditText>(R.id.etNoticeDescription)
        val publishButton = findViewById<Button>(R.id.btnPublishNotice)
        val noticesList = findViewById<ListView>(R.id.lvNotices)

        formContainer.visibility = if (role == AppUtils.ROLE_STAFF) View.VISIBLE else View.GONE
        noticesAdapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, noticeItems)
        noticesList.adapter = noticesAdapter

        publishButton.setOnClickListener {
            val title = titleInput.text.toString().trim()
            val description = descriptionInput.text.toString().trim()

            if (title.isEmpty()) {
                titleInput.error = "Enter notice title"
                titleInput.requestFocus()
                return@setOnClickListener
            }

            if (description.isEmpty()) {
                descriptionInput.error = "Enter notice description"
                descriptionInput.requestFocus()
                return@setOnClickListener
            }

            if (!AppUtils.isNetworkAvailable(this)) {
                Toast.makeText(this, "Please connect to the internet", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            publishButton.isEnabled = false
            val notice = Notice(title, description, email, System.currentTimeMillis())
            database.push().setValue(notice)
                .addOnCompleteListener { task ->
                    publishButton.isEnabled = true
                    if (task.isSuccessful) {
                        titleInput.text.clear()
                        descriptionInput.text.clear()
                        Toast.makeText(
                            this,
                            "Notice Published Successfully",
                            Toast.LENGTH_SHORT
                        ).show()
                    } else {
                        Toast.makeText(
                            this,
                            task.exception?.message ?: "Could not publish notice",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
        }

        loadNotices()
    }

    private fun loadNotices() {
        if (!AppUtils.isNetworkAvailable(this)) {
            Toast.makeText(this, "Please connect to the internet", Toast.LENGTH_SHORT).show()
            return
        }

        database.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                noticeItems.clear()
                for (noticeSnapshot in snapshot.children) {
                    val title = noticeSnapshot.child("title").getValue(String::class.java).orEmpty()
                    val description = noticeSnapshot.child("description").getValue(String::class.java).orEmpty()
                    val createdBy = noticeSnapshot.child("createdBy").getValue(String::class.java).orEmpty()
                    val timestamp = noticeSnapshot.child("timestamp").getValue(Long::class.java) ?: 0L
                    noticeItems.add(formatNotice(title, description, createdBy, timestamp))
                }

                if (noticeItems.isEmpty()) {
                    noticeItems.add("No notices found")
                }
                noticesAdapter.notifyDataSetChanged()
            }

            override fun onCancelled(error: DatabaseError) {
                Toast.makeText(
                    this@NoticeBoardActivity,
                    error.message,
                    Toast.LENGTH_LONG
                ).show()
            }
        })
    }

    private fun formatNotice(
        title: String,
        description: String,
        createdBy: String,
        timestamp: Long
    ): String {
        val formattedTime = if (timestamp > 0L) {
            SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date(timestamp))
        } else {
            "Unknown time"
        }

        return "Title: $title\nDescription: $description\nCreated By: $createdBy\nTimestamp: $formattedTime"
    }
}
