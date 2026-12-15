package com.chessmaster.ui.game

import android.app.Application
import android.media.AudioManager
import android.media.ToneGenerator
import androidx.lifecycle.AndroidViewModel
import com.chessmaster.core.ChessGame
import com.chessmaster.core.ClaimableDraw
import com.chessmaster.core.Color
import com.chessmaster.core.Move
import com.chessmaster.core.PieceType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class GameDialog { RESTART, RESIGN, DRAW }

data class GameUiState(
    val game: ChessGame = ChessGame.newGame(),
    val selected: Int? = null,
    val selectedMoves: List<Move> = emptyList(),
    /** True when Black is shown at the bottom of the board. */
    val flipped: Boolean = false,
    /** Non-empty while the player must choose a promotion piece; all entries share from/to. */
    val pendingPromotion: List<Move> = emptyList(),
    val dialog: GameDialog? = null,
    val settings: Settings = Settings(),
    /** Square-indexed labels populated only after real engine analysis. */
    val moveQualities: Map<Int, MoveQuality> = emptyMap(),
)

class GameViewModel(application: Application) : AndroidViewModel(application) {
    private val store = SettingsStore(application)
    private val moveTone = ToneGenerator(AudioManager.STREAM_MUSIC, 35)
    private val _state = MutableStateFlow(GameUiState(settings = store.load()))
    val state: StateFlow<GameUiState> = _state.asStateFlow()

    fun onSquareTapped(square: Int) {
        val s = _state.value
        val game = s.game
        if (game.isOver || s.pendingPromotion.isNotEmpty()) return

        val chosen = s.selectedMoves.filter { it.to == square }
        if (s.selected != null && chosen.isNotEmpty()) {
            if (chosen.size > 1) {
                _state.update { it.copy(pendingPromotion = chosen) }
            } else {
                commit(chosen.first())
            }
            return
        }

        val piece = game.position.board[square]
        if (piece != null && piece.color == game.position.turn && square != s.selected) {
            val moves = game.legalMoves().filter { it.from == square }
            _state.update { it.copy(selected = square, selectedMoves = moves) }
        } else {
            clearSelection()
        }
    }

    fun onPromotionChosen(type: PieceType) {
        val move = _state.value.pendingPromotion.firstOrNull { it.promotion == type } ?: return
        commit(move)
    }

    fun onPromotionCancelled() {
        _state.update { it.copy(pendingPromotion = emptyList()) }
    }

    private fun commit(move: Move) {
        if (_state.value.settings.soundEnabled) moveTone.startTone(ToneGenerator.TONE_PROP_BEEP, 75)
        _state.update { s ->
            val next = s.game.play(move)
            s.copy(
                game = next,
                selected = null,
                selectedMoves = emptyList(),
                pendingPromotion = emptyList(),
                moveQualities = emptyMap(),
                flipped = if (s.settings.autoFlip) next.position.turn == Color.BLACK else s.flipped,
            )
        }
    }

    private fun clearSelection() {
        _state.update { it.copy(selected = null, selectedMoves = emptyList()) }
    }

    fun onUndo() {
        _state.update { s ->
            if (!s.game.canUndo) return@update s
            val prev = s.game.undo()
            s.copy(
                game = prev,
                selected = null,
                selectedMoves = emptyList(),
                pendingPromotion = emptyList(),
                flipped = if (s.settings.autoFlip) prev.position.turn == Color.BLACK else s.flipped,
            )
        }
    }

    fun onFlip() {
        _state.update { it.copy(flipped = !it.flipped) }
    }

    fun onRestartRequested() {
        val s = _state.value
        if (s.game.moves.isEmpty() && !s.game.isOver) resetGame() else showDialog(GameDialog.RESTART)
    }

    fun onResignRequested() = showDialog(GameDialog.RESIGN)

    fun onDrawRequested() = showDialog(GameDialog.DRAW)

    private fun showDialog(dialog: GameDialog) {
        if (dialog != GameDialog.RESTART && _state.value.game.isOver) return
        _state.update { it.copy(dialog = dialog) }
    }

    fun dismissDialog() {
        _state.update { it.copy(dialog = null) }
    }

    fun confirmRestart() = resetGame()

    private fun resetGame() {
        _state.update {
            it.copy(
                game = ChessGame.newGame(),
                selected = null,
                selectedMoves = emptyList(),
                pendingPromotion = emptyList(),
                dialog = null,
                moveQualities = emptyMap(),
                flipped = false,
            )
        }
    }

    fun confirmResign() {
        _state.update { s ->
            if (s.game.isOver) return@update s.copy(dialog = null)
            s.copy(
                game = s.game.resign(s.game.position.turn),
                selected = null,
                selectedMoves = emptyList(),
                dialog = null,
            )
        }
    }

    fun confirmDrawByAgreement() {
        _state.update { s ->
            if (s.game.isOver) return@update s.copy(dialog = null)
            s.copy(game = s.game.agreeDraw(), selected = null, selectedMoves = emptyList(), dialog = null)
        }
    }

    fun claimDraw(claim: ClaimableDraw) {
        _state.update { s ->
            if (claim !in s.game.claimableDraws()) return@update s.copy(dialog = null)
            s.copy(game = s.game.claimDraw(claim), selected = null, selectedMoves = emptyList(), dialog = null)
        }
    }

    override fun onCleared() {
        moveTone.release()
        super.onCleared()
    }

    fun setMoveQuality(square: Int, quality: MoveQuality?) {
        _state.update { current ->
            val updated = current.moveQualities.toMutableMap()
            if (quality == null) updated.remove(square) else updated[square] = quality
            current.copy(moveQualities = updated)
        }
    }

    fun clearMoveQualities() { _state.update { it.copy(moveQualities = emptyMap()) } }

    fun updateSettings(transform: (Settings) -> Settings) {
        _state.update { s ->
            val updated = transform(s.settings)
            store.save(updated)
            val flipped = if (updated.autoFlip && !s.settings.autoFlip) {
                s.game.position.turn == Color.BLACK
            } else {
                s.flipped
            }
            s.copy(settings = updated, flipped = flipped)
        }
    }
}
