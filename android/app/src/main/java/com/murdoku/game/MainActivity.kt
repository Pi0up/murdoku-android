package com.murdoku.game

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.murdoku.game.state.GameViewModel
import com.murdoku.game.ui.screens.GameScreen
import com.murdoku.game.ui.screens.HomeScreen
import com.murdoku.game.ui.theme.MurdokuTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MurdokuTheme {
                val vm: GameViewModel = viewModel()
                val state by vm.uiState.collectAsState()

                if (!state.isOnGameScreen) {
                    HomeScreen(
                        state = state,
                        onSelectDailyDifficulty = vm::selectHomeDifficulty,
                        onStartDaily = vm::startDailyCase,
                        onStartNew = { d -> vm.startNewGame(d) },
                        onStartCustomSeed = { d, seed -> vm.startNewGame(d, seed = seed) },
                    )
                } else {
                    GameScreen(
                        state = state,
                        onBack = vm::returnHome,
                        onUndo = vm::undo,
                        onReset = vm::resetBoard,
                        onHint = vm::requestHint,
                        onDismissHint = vm::dismissHint,
                        onToggleAutoCross = vm::toggleAutoCross,
                        onSelectPerson = vm::selectPerson,
                        onSelectMode = vm::setToolMode,
                        onCellTap = vm::onCellTap,
                        onCellLongPress = vm::onCellLongPress,
                        onToggleClue = vm::toggleClueChecked,
                        onAccuse = vm::accuseSuspect,
                        onNextCase = {
                            val d = state.puzzle?.difficulty ?: state.selectedHomeDifficulty
                            vm.startNewGame(d)
                        },
                        onDismissVictory = vm::dismissVictoryDialog,
                    )
                }

                state.errorMessage?.let { msg ->
                    AlertDialog(
                        onDismissRequest = vm::clearError,
                        title = { Text("Erreur") },
                        text = { Text(msg) },
                        confirmButton = {
                            TextButton(onClick = vm::clearError) { Text("OK") }
                        },
                    )
                }
            }
        }
    }
}
