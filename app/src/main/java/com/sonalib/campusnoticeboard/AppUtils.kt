// Student ID: 2024EB01194

package com.sonalib.campusnoticeboard

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities

object AppUtils {
    const val PREFS_NAME = "campus_notice_board"
    const val KEY_EMAIL = "email"
    const val KEY_ROLE = "role"
    const val ROLE_STAFF = "Staff"
    const val ROLE_STUDENT = "Student"

    fun isNetworkAvailable(context: Context): Boolean {
        val manager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = manager.activeNetwork ?: return false
        val capabilities = manager.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }
}
