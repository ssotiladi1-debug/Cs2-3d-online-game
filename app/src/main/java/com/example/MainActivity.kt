package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.game.audio.SoundEngine
import com.example.game.data.AppScreen
import com.example.game.data.SettingsStore
import com.example.game.engine.GameEngine
import com.example.ui.screens.GameHudScreen
import com.example.ui.screens.LobbyScreen
import com.example.ui.theme.DustStrikeTheme

class MainActivity : ComponentActivity() {
    private lateinit var soundEngine: SoundEngine
    private lateinit var settingsStore: SettingsStore
    private lateinit var gameEngine: GameEngine

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Immersive fullscreen tactical gaming bars
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())

        settingsStore = SettingsStore(applicationContext)
        soundEngine = SoundEngine()
        gameEngine = GameEngine(soundEngine, settingsStore)

        setContent {
            DustStrikeTheme {
                var screen by remember { mutableStateOf(AppScreen.LOBBY) }
                var settings by remember { mutableStateOf(gameEngine.settings) }
                var career by remember { mutableStateOf(settingsStore.loadCareerStats()) }

                when (screen) {
                    AppScreen.LOBBY -> {
                        LobbyScreen(
                            settings = settings,
                            career = career,
                            onUpdateSettings = { updated ->
                                settings = updated
                                gameEngine.applySettings(updated)
                            },
                            onPlay = { mapId, mode, team ->
                                gameEngine.startMatch(mapId, mode, team)
                                screen = AppScreen.PLAYING
                            }
                        )
                    }
                    AppScreen.PLAYING -> {
                        GameHudScreen(
                            engine = gameEngine,
                            onExitLobby = {
                                gameEngine.paused = true
                                career = settingsStore.loadCareerStats()
                                screen = AppScreen.LOBBY
                            }
                        )
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        soundEngine.release()
    }
}
