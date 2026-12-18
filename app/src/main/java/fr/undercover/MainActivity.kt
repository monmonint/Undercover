package fr.undercover

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import fr.undercover.data.Store
import fr.undercover.ui.AboutScreen
import fr.undercover.ui.AppState
import fr.undercover.ui.GameScreen
import fr.undercover.ui.HomeScreen
import fr.undercover.ui.RulesScreen
import fr.undercover.ui.Screen
import fr.undercover.ui.SetupScreen
import fr.undercover.ui.UpdateBanner
import fr.undercover.ui.UpdateDialogs
import fr.undercover.ui.UpdateManager
import fr.undercover.ui.WordsScreen

/** Activité de lancement déclarée dans AndroidManifest.xml. */
class MainActivity : ComponentActivity() {
    private lateinit var app: AppState
    private lateinit var updates: UpdateManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        app = AppState(Store(applicationContext))
        updates = UpdateManager(applicationContext)
        updates.check(manual = false)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Color(0xFF7C4DFF),
                    secondary = Color(0xFFFFB74D),
                    background = Color(0xFF121417),
                    surface = Color(0xFF1C1F24),
                ),
            ) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    UndercoverApp(app, updates)
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (::updates.isInitialized) updates.onResume()
    }
}

@Composable
fun UndercoverApp(app: AppState, um: UpdateManager) {
    UpdateDialogs(um)
    // Bouton retour : revenir à l'accueil depuis les menus (en partie, le bouton « Quitter » gère l'abandon).
    BackHandler(enabled = app.screen != Screen.HOME && app.screen != Screen.GAME) {
        app.screen = Screen.HOME
    }
    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
        if (app.screen == Screen.HOME) UpdateBanner(um)
        when (app.screen) {
            Screen.HOME -> HomeScreen(app, um)
            Screen.SETUP -> SetupScreen(app)
            Screen.GAME -> GameScreen(app, onQuit = { app.game = null; app.screen = Screen.HOME })
            Screen.WORDS -> WordsScreen(app)
            Screen.ABOUT -> Column(Modifier.fillMaxSize()) {
                BackRow { app.screen = Screen.HOME }
                AboutScreen(um)
            }
            Screen.RULES -> Column(Modifier.fillMaxSize()) {
                BackRow { app.screen = Screen.HOME }
                RulesScreen()
            }
        }
    }
}

@Composable
private fun BackRow(onBack: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        TextButton(onClick = onBack) { Text("‹ Retour") }
    }
}
