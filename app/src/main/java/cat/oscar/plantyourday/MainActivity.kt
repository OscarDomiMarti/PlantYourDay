package cat.oscar.plantyourday

import android.content.Context
import android.content.pm.ActivityInfo
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import cat.oscar.plantyourday.network.AuthSessionManager
import cat.oscar.plantyourday.network.RetrofitClient
import cat.oscar.plantyourday.network.SessionManager
import cat.oscar.plantyourday.ui.screens.AdminScreen
// ...existing imports...
import cat.oscar.plantyourday.ui.screens.LoginScreen
import cat.oscar.plantyourday.ui.screens.MainLayout
import cat.oscar.plantyourday.ui.screens.TutorScreen
import cat.oscar.plantyourday.ui.theme.PlantYourDayTheme
import cat.oscar.plantyourday.utils.createLocalizedContext

private fun sanitizeDestination(screen: Int): Int = if (screen in 0..3) screen else 0

class MainActivity : ComponentActivity() {

    /**
     * Overrides the base context so that ALL resource look-ups (XML-inflated views,
     * stringResource(), system-provided UI) use the user-configured locale from the
     * very first frame — no flash of the wrong language.
     */
    override fun attachBaseContext(newBase: Context) {
        val localizedBase = createLocalizedContext(
            newBase,
            SessionManager.getSavedLanguage(newBase)
        )
        super.attachBaseContext(localizedBase)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        RetrofitClient.init(applicationContext)

        setContent {
            PlantYourDayTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val context = LocalContext.current
                    val sessionManager = remember { SessionManager(context) }

                    var currentScreen by rememberSaveable {
                        mutableStateOf(sanitizeDestination(sessionManager.obtenerRolSesion()))
                    }

                    val activity = context as? android.app.Activity
                    LaunchedEffect(currentScreen) {
                        activity?.requestedOrientation =
                            if (currentScreen == 1) ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
                            else ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                    }

                    // Si hay sesión inválida (pantalla protegida sin token), volver a login.
                    LaunchedEffect(Unit) {
                        val hasToken = !sessionManager.getToken().isNullOrBlank()
                        if (currentScreen != 0 && !hasToken) {
                            sessionManager.cerrarRolSesion()
                            sessionManager.clearSession()
                            currentScreen = 0
                        }
                    }

                    LaunchedEffect(Unit) {
                        AuthSessionManager.logoutEvent.collect {
                            currentScreen = 0
                        }
                    }

                    val onLogout = {
                        sessionManager.cerrarRolSesion()
                        sessionManager.clearSession()
                        currentScreen = 0
                    }

                    when (currentScreen) {
                        0 -> LoginScreen { destinationScreen, token, userId, name, calendarId, roleId ->
                            val safeDestination = sanitizeDestination(destinationScreen)
                            sessionManager.guardarRolSesion(safeDestination)
                            if (token.isNotEmpty()) {
                                sessionManager.saveSession(token, userId, name, calendarId, roleId)
                            }
                            currentScreen = safeDestination
                        }

                        1 -> MainLayout(onLogout = onLogout)
                        2 -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            TutorScreen(onLogout = onLogout)
                        } else {
                            // Tutor requiere API 26+ por LocalDate.
                            currentScreen = 0
                        }

                        3 -> AdminScreen(onLogout = onLogout)
                    }
                }
            }
        }
    }
}