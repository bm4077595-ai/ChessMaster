package com.chessmaster

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import com.chessmaster.ui.game.ChessMasterApp
import com.chessmaster.ui.game.GameViewModel
import com.chessmaster.ui.theme.ChessMasterTheme

class MainActivity : ComponentActivity() {
    private val viewModel: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val state by viewModel.state.collectAsStateWithLifecycle()
            ChessMasterTheme(themeMode = state.settings.themeMode) {
                ChessMasterApp(viewModel)
            }
        }
    }
}