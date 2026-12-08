package com.eventnote.app.data

import android.content.Context
import com.google.firebase.auth.FirebaseAuth

/** Menyimpan sesi login sehingga pengguna tidak perlu login ulang setiap membuka aplikasi. */
class SessionManager(context: Context) {

    private val prefs = context.getSharedPreferences("eventnote_session", Context.MODE_PRIVATE)

    val userId: Long get() = prefs.getLong(KEY_ID, -1L)
    val firebaseUid: String get() = prefs.getString(KEY_UID, "").orEmpty()
    val userName: String get() = prefs.getString(KEY_NAME, "").orEmpty()
    val userEmail: String get() = prefs.getString(KEY_EMAIL, "").orEmpty()
    val isLoggedIn: Boolean
        get() = FirebaseAuth.getInstance().currentUser != null && userId > 0

    /** null = ikuti pengaturan sistem. */
    var darkMode: Boolean?
        get() = if (prefs.contains(KEY_DARK)) prefs.getBoolean(KEY_DARK, false) else null
        set(value) {
            prefs.edit().apply {
                if (value == null) remove(KEY_DARK) else putBoolean(KEY_DARK, value)
            }.apply()
        }

    fun save(user: User, firebaseUid: String = "") {
        prefs.edit()
            .putLong(KEY_ID, user.id)
            .putString(KEY_UID, firebaseUid)
            .putString(KEY_NAME, user.name)
            .putString(KEY_EMAIL, user.email)
            .apply()
    }

    fun clear() {
        prefs.edit()
            .remove(KEY_ID)
            .remove(KEY_UID)
            .remove(KEY_NAME)
            .remove(KEY_EMAIL)
            .apply()
    }

    private companion object {
        const val KEY_ID = "user_id"
        const val KEY_UID = "firebase_uid"
        const val KEY_NAME = "user_name"
        const val KEY_EMAIL = "user_email"
        const val KEY_DARK = "dark_mode"
    }
}
