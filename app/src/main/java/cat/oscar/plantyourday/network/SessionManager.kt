package cat.oscar.plantyourday.network

import android.content.Context
import android.content.SharedPreferences

class SessionManager(private val context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("user_session", Context.MODE_PRIVATE)
    private val legacyPrefs: SharedPreferences = context.getSharedPreferences("PlantYourDayData", Context.MODE_PRIVATE)

    companion object {
        const val KEY_TOKEN = "auth_token"
        const val KEY_USER_ID = "user_id"
        const val KEY_USER_NAME = "user_name"
        const val KEY_CALENDAR_ID = "calendar_id"
        const val KEY_ROLE_ID = "role_id"
        const val KEY_LANGUAGE = "user_language"

        /** Read the cached language without needing a full SessionManager instance. */
        fun getSavedLanguage(context: Context): String? {
            return context.getSharedPreferences("user_session", Context.MODE_PRIVATE)
                .getString(KEY_LANGUAGE, null)
        }
    }

    fun saveSession(token: String, userId: String, name: String, calendarId: String, roleId: Int) {
        val editor = prefs.edit()
        editor.putString(KEY_TOKEN, token)
        editor.putString(KEY_USER_ID, userId)
        editor.putString(KEY_USER_NAME, name)
        editor.putString(KEY_CALENDAR_ID, calendarId)
        editor.putInt(KEY_ROLE_ID, roleId)
        editor.apply()
    }

    fun getToken(): String? = prefs.getString(KEY_TOKEN, null)
    fun getUserId(): String? = prefs.getString(KEY_USER_ID, null)
    fun getUserName(): String? = prefs.getString(KEY_USER_NAME, null)
    fun getCalendarId(): String? = prefs.getString(KEY_CALENDAR_ID, null)
    fun getRoleId(): Int = prefs.getInt(KEY_ROLE_ID, -1)
    fun getLanguage(): String? = prefs.getString(KEY_LANGUAGE, null)

    fun saveLanguage(language: String?) {
        prefs.edit().putString(KEY_LANGUAGE, language).apply()
    }

    fun clearSession() {
        prefs.edit().clear().apply()
        legacyPrefs.edit().remove("session_role").apply()
    }

    // ── Gestión de rol/sesión (migrado de Storage.kt) ──

    fun guardarRolSesion(rol: Int) {
        legacyPrefs.edit().putInt("session_role", rol).apply()
    }

    fun obtenerRolSesion(): Int {
        return legacyPrefs.getInt("session_role", 0)
    }

    fun cerrarRolSesion() {
        legacyPrefs.edit().remove("session_role").apply()
    }

    val isInitialized: Boolean
        get() = true // Helper simple
}