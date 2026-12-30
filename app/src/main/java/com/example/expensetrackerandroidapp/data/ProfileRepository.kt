
package com.example.expensetrackerandroidapp.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

data class UserProfile(
    val name: String,
    val email: String,
    val phone: String,
    val upiId: String = ""
)

object ProfileRepository {

    private const val PREFS = "expense_tracker_profile"
    private const val KEY_USER_ID = "user_id"

    private lateinit var appContext: Context

    private val _profile = MutableStateFlow(
        UserProfile(
            "ExpensTrack User",
            "user@example.com",
            "",
            ""
        )
    )

    val profile: StateFlow<UserProfile> = _profile

    private val _userId = MutableStateFlow<Long?>(null)
    val userId: StateFlow<Long?> = _userId

    fun initialize(context: Context) {
        if (::appContext.isInitialized) return

        appContext = context.applicationContext

        val prefs = appContext.getSharedPreferences(
            PREFS,
            Context.MODE_PRIVATE
        )

        _profile.value = UserProfile(
            prefs.getString("name", "ExpensTrack User")
                ?: "ExpensTrack User",
            prefs.getString("email", "user@example.com")
                ?: "user@example.com",
            prefs.getString("phone", "")
                ?: "",
            prefs.getString("upiId", "")
                ?: ""
        )

        val savedId = prefs.getLong(KEY_USER_ID, -1L)
        _userId.value = savedId.takeIf { it > 0L }
    }

    @Synchronized
    fun saveUserId(id: Long) {
        require(id > 0L) { "Invalid user ID" }

        _userId.value = id

        if (::appContext.isInitialized) {
            appContext.getSharedPreferences(
                PREFS,
                Context.MODE_PRIVATE
            ).edit()
                .putLong(KEY_USER_ID, id)
                .apply()
        }
    }

    @Synchronized
    fun clearUserId() {
        _userId.value = null

        if (::appContext.isInitialized) {
            appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit()
                .remove(KEY_USER_ID)
                .apply()
        }
    }

    @Synchronized
    fun update(
        name: String,
        email: String,
        phone: String,
        upiId: String = _profile.value.upiId
    ) {
        val updated = UserProfile(
            name.trim(),
            email.trim(),
            phone.trim(),
            upiId.trim()
        )

        _profile.value = updated

        if (::appContext.isInitialized) {
            appContext.getSharedPreferences(
                PREFS,
                Context.MODE_PRIVATE
            ).edit()
                .putString("name", updated.name)
                .putString("email", updated.email)
                .putString("phone", updated.phone)
                .putString("upiId", updated.upiId)
                .apply()
        }
    }
}
