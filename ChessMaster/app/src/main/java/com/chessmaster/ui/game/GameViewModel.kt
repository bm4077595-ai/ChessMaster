package com.chessmaster.ui.game

import android.app.Application
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.lifecycle.AndroidViewModel
import com.chessmaster.core.ChessGame
import com.chessmaster.core.ClaimableDraw
import com.chessmaster.core.Color
import com.chessmaster.core.Move
import com.chessmaster.core.PieceType
import com.chessmaster.core.Rules
import com.chessmaster.core.Fen
import com.chessmaster.engine.SearchLimits
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.UUID

enum class GameDialog { RESTART, RESIGN, DRAW }

data class GameUiState(
    val game: ChessGame = ChessGame.newGame(),
    val selected: Int? = null,
    val selectedMoves: List<Move> = emptyList(),
    val flipped: Boolean = false,
    val reviewPly: Int? = null,
    val pendingPromotion: List<Move> = emptyList(),
    val dialog: GameDialog? = null,
    val settings: Settings = Settings(),
    val moveQualities: Map<Int, MoveQuality> = emptyMap(),
    val moveQualitiesByPly: List<MoveQuality?> = emptyList(),
    val isAnalyzing: Boolean = false,
    val analysisProgress: Int = 0,
    val analysisError: String? = null,
    val playAgainstAi: Boolean = false,
    val aiDifficulty: Int = 900,
    val isAiThinking: Boolean = false,
    val gameId: String = "",
    val stats: GameStats = GameStats(),
    val history: List<ArchivedGame> = emptyList(),
)

class GameViewModel(application: Application) : AndroidViewModel(application) {
    private val settingsStore = SettingsStore(application)
    private val gameStore = GameStore(application)
    private val restored = gameStore.restore()
    private val workScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val moveTone = ToneGenerator(AudioManager.STREAM_MUSIC, 35)
    private val stockfish = StockfishEngine(application)
    private val ambientMusic = AmbientMusicPlayer()
    private val _state = MutableStateFlow(
        GameUiState(
            game = restored.game,
            settings = settingsStore.load(),
            playAgainstAi = restored.againstAi,
            aiDifficulty = restored.difficulty,
            gameId = restored.gameId,
            stats = restored.stats,
            history = gameStore.history(),
            flipped = settingsStore.load().autoFlip && restored.game.position.turn == Color.BLACK,
        )
    )
    val state: StateFlow<GameUiState> = _state.asStateFlow()

    init {\n        ambientMusic.setEnabled(_state.value.settings.backgroundMusicEnabled)\n        maybePlayAi()\n    }

    fun startNewGame(againstAi: Boolean, difficulty: Int = 900) {
        _state.update {
            it.copy(
                game = ChessGame.newGame(),
                reviewPly = null,
                selected = null,
                selectedMoves = emptyList(),
                pendingPromotion = emptyList(),
                dialog = null,
                moveQualities = emptyMap(),
                moveQualitiesByPly = emptyList(),
                isAnalyzing = false,
                analysisProgress = 0,
                analysisError = null,
                playAgainstAi = againstAi,
                aiDifficulty = difficulty.coerceIn(100, 2500),
                isAiThinking = false,
                gameId = UUID.randomUUID().toString(),
                flipped = false,
            )
        }
        persist()
    }

    fun onSquareTapped(square: Int) {
        val s = _state.value
        val game = s.game
        if (game.isOver || s.isAiThinking || s.isAnalyzing || s.pendingPromotion.isNotEmpty() || s.reviewPly != null) return
        if (s.playAgainstAi && game.position.turn == Color.BLACK) return

        val chosen = s.selectedMoves.filter { it.to == square }
        if (s.selected != null && chosen.isNotEmpty()) {
            if (chosen.size > 1) _state.update { it.copy(pendingPromotion = chosen) }
            else commit(chosen.first())
            return
        }
        val piece = game.position.board[square]
        if (piece != null && piece.color == game.position.turn && square != s.selected) {
            val moves = game.legalMoves().filter { it.from == square }
            _state.update { it.copy(selected = square, selectedMoves = moves) }
        } else clearSelection()
    }

    fun onSquareDragged(from: Int, to: Int) {
        val s = _state.value
        if (s.game.isOver || s.isAiThinking || s.isAnalyzing ||
            s.pendingPromotion.isNotEmpty() || s.reviewPly != null ||
            (s.playAgainstAi && s.game.position.turn == Color.BLACK)
        ) return
        val alternatives = s.game.legalMoves().filter { it.from == from && it.to == to }
        if (alternatives.size > 1) {
            _state.update { it.copy(selected = from, selectedMoves = alternatives, pendingPromotion = alternatives) }
        } else {
            alternatives.firstOrNull()?.let(::commit)
        }
    }

    fun onPromotionChosen(type: PieceType) {
        val move = _state.value.pendingPromotion.firstOrNull { it.promotion == type } ?: return
        commit(move)
    }

    fun onPromotionCancelled() { _state.update { it.copy(pendingPromotion = emptyList()) } }

    private fun commit(move: Move) {
        val settings = _state.value.settings
        if (settings.soundEnabled) moveTone.startTone(ToneGenerator.TONE_PROP_BEEP, 75)
        if (settings.vibrationEnabled) {
            val vibrator = getApplication<Application>().getSystemService(android.content.Context.VIBRATOR_SERVICE) as? Vibrator
            if (vibrator?.hasVibrator() == true) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) vibrator.vibrate(VibrationEffect.createOneShot(24, 45))
                else vibrator.vibrate(24)
            }
        }
        _state.update { s ->
            val next = s.game.play(move)
            s.copy(
                game = next,
                reviewPly = null,
                selected = null,
                selectedMoves = emptyList(),
                pendingPromotion = emptyList(),
                moveQualities = emptyMap(),
                moveQualitiesByPly = s.moveQualitiesByPly.take(s.game.moves.size) + listOf(null),
                isAnalyzing = false,
                analysisProgress = 0,
                analysisError = null,
                isAiThinking = false,
                flipped = if (s.settings.autoFlip) next.position.turn == Color.BLACK else s.flipped,
            )
        }
        persist()
        maybePlayAi()
        autoAnalyzeLatestMove()
    }

    private fun maybePlayAi() {
        val snapshot = _state.value
        if (!snapshot.playAgainstAi || snapshot.game.isOver ||
            snapshot.game.position.turn != Color.BLACK || snapshot.isAiThinking
        ) return

        val expectedFen = Fen.toFen(snapshot.game.position)
        val expectedMoveCount = snapshot.game.moves.size
        _state.update { it.copy(isAiThinking = true, selected = null, selectedMoves = emptyList()) }
        workScope.launch {
            delay(220)
            val move = try {
                stockfish.start()
                val thinkTime = (350L + snapshot.aiDifficulty * 0.55f).toLong().coerceIn(350L, 1800L)
                val result = stockfish.searchAtStrength(expectedFen, SearchLimits(moveTimeMillis = thinkTime), snapshot.aiDifficulty)
                snapshot.game.legalMoves().firstOrNull { it.uci == result.bestMoveUci }
                    ?: withContext(Dispatchers.Default) { LocalChessAi.chooseMove(snapshot.game, snapshot.aiDifficulty) }
            } catch (_: Throwable) {
                withContext(Dispatchers.Default) { LocalChessAi.chooseMove(snapshot.game, snapshot.aiDifficulty) }
            }
            val current = _state.value
            if (current.playAgainstAi && current.isAiThinking &&
                current.game.moves.size == expectedMoveCount &&
                Fen.toFen(current.game.position) == expectedFen && move != null
            ) {
                _state.update { it.copy(isAiThinking = false) }
                commit(move)
            } else {
                _state.update { it.copy(isAiThinking = false) }
            }
        }
    }

    private fun autoAnalyzeLatestMove() {
        val snapshot = _state.value
        if (snapshot.game.moves.isEmpty()) return
        val index = snapshot.game.moves.lastIndex
        val signature = snapshot.game.moves.joinToString("|") { it.move.uci }
        val beforeFen = Fen.toFen(snapshot.game.positions[index])
        val afterFen = Fen.toFen(snapshot.game.positions[index + 1])
        val played = snapshot.game.moves[index].move
        workScope.launch {
            try {
                stockfish.start()
                val best = stockfish.searchAtStrength(beforeFen, SearchLimits(depth = 9), 2500)
                val after = stockfish.searchAtStrength(afterFen, SearchLimits(depth = 9), 2500)
                val bestScore = scoreToCentipawns(best.evaluation)
                val playedScore = -scoreToCentipawns(after.evaluation)
                val loss = (bestScore - playedScore).coerceAtLeast(0)
                val movingPiece = snapshot.game.positions[index].board[played.from]
                val capturedPiece = snapshot.game.positions[index].board[played.to]
                val afterPosition = snapshot.game.positions[index + 1]
                val attackedAfterMove = Rules.isSquareAttacked(afterPosition, played.to, afterPosition.turn)
                val defendedAfterMove = Rules.isSquareAttacked(afterPosition, played.to, afterPosition.turn.opposite)
                val brilliantSacrifice = best.bestMoveUci != played.uci &&
                    capturedPiece == null && attackedAfterMove && !defendedAfterMove &&
                    (movingPiece?.type?.value ?: 0) >= 3 && loss <= 20 && bestScore >= 150
                val quality = when {
                    brilliantSacrifice -> MoveQuality.BRILLIANT
                    best.bestMoveUci == played.uci -> MoveQuality.BEST
                    loss <= 10 -> MoveQuality.GREAT
                    loss <= 25 -> MoveQuality.EXCELLENT
                    loss <= 50 -> MoveQuality.GOOD
                    loss <= 100 -> MoveQuality.INACCURACY
                    loss <= 200 -> MoveQuality.MISTAKE
                    else -> MoveQuality.BLUNDER
                }
                _state.update { current ->
                    if (current.gameId != snapshot.gameId ||
                        current.game.moves.take(snapshot.game.moves.size).joinToString("|") { it.move.uci } != signature
                    ) current else {
                        val labels = current.moveQualitiesByPly.toMutableList()
                        while (labels.size < current.game.moves.size) labels.add(null)
                        labels[index] = quality
                        current.copy(
                            moveQualitiesByPly = labels,
                            moveQualities = if (index == current.game.moves.lastIndex) mapOf(played.to to quality) else current.moveQualities
                        )
                    }
                }
            } catch (_: Throwable) {
                // Automatic labels are best-effort; full review can report engine errors.
            }
        }
    }

    private fun persist() {
        val s = _state.value
        val stats = gameStore.save(s.game, s.playAgainstAi, s.aiDifficulty, s.gameId)
        _state.update { it.copy(stats = stats, history = gameStore.history()) }
    }

    private fun clearSelection() {
        _state.update { it.copy(selected = null, selectedMoves = emptyList()) }
    }

    fun onUndo() {
        _state.update { s ->
            if (!s.game.canUndo || s.isAnalyzing) return@update s
            var previous = s.game.undo()
            if (s.playAgainstAi && previous.position.turn == Color.BLACK &&
                previous.moves.isNotEmpty()
            ) previous = previous.undo()
            s.copy(
                game = previous,
                reviewPly = null,
                selected = null,
                selectedMoves = emptyList(),
                pendingPromotion = emptyList(),
                moveQualities = emptyMap(),
                moveQualitiesByPly = emptyList(),
                isAnalyzing = false,
                analysisProgress = 0,
                analysisError = null,
                isAiThinking = false,
                flipped = if (s.settings.autoFlip) previous.position.turn == Color.BLACK else s.flipped,
            )
        }
        persist()
        maybePlayAi()
    }

    fun reviewPreviousMove() {
        _state.update { s ->
            if (s.game.moves.isEmpty()) s
            else {
                val current = s.reviewPly ?: s.game.moves.size
                s.copy(reviewPly = (current - 1).coerceAtLeast(0), selected = null, selectedMoves = emptyList())
            }
        }
    }

    fun reviewNextMove() {
        _state.update { s ->
            val current = s.reviewPly ?: return@update s
            val next = (current + 1).coerceAtMost(s.game.moves.size)
            s.copy(reviewPly = if (next == s.game.moves.size) null else next)
        }
    }

    fun exitReview() { _state.update { it.copy(reviewPly = null) } }

    fun onFlip() { _state.update { it.copy(flipped = !it.flipped) } }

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

    fun dismissDialog() { _state.update { it.copy(dialog = null) } }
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
                moveQualitiesByPly = emptyList(),
                isAnalyzing = false,
                analysisProgress = 0,
                analysisError = null,
                isAiThinking = false,
                gameId = UUID.randomUUID().toString(),
                flipped = false,
            )
        }
        persist()
        maybePlayAi()
    }

    fun confirmResign() {
        _state.update { s ->
            if (s.game.isOver) return@update s.copy(dialog = null)
            s.copy(
                game = s.game.resign(s.game.position.turn),
                selected = null,
                selectedMoves = emptyList(),
                dialog = null,
                isAiThinking = false,
            )
        }
        persist()
    }

    fun confirmDrawByAgreement() {
        _state.update { s ->
            if (s.game.isOver) return@update s.copy(dialog = null)
            s.copy(game = s.game.agreeDraw(), selected = null, selectedMoves = emptyList(), dialog = null, isAiThinking = false)
        }
        persist()
    }

    fun claimDraw(claim: ClaimableDraw) {
        _state.update { s ->
            if (claim !in s.game.claimableDraws()) return@update s.copy(dialog = null)
            s.copy(game = s.game.claimDraw(claim), selected = null, selectedMoves = emptyList(), dialog = null, isAiThinking = false)
        }
        persist()
    }

    fun analyzeGame() {
        val snapshot = _state.value
        if (snapshot.game.moves.isEmpty() || snapshot.isAnalyzing || snapshot.isAiThinking) return
        val game = snapshot.game
        val lineSignature = game.moves.joinToString("|") { it.move.uci }
        _state.update { it.copy(isAnalyzing = true, analysisProgress = 0, analysisError = null, moveQualities = emptyMap(), moveQualitiesByPly = emptyList()) }
        workScope.launch {
            try {
                stockfish.start()
                val qualities = ArrayList<MoveQuality>(game.moves.size)
                for (index in game.moves.indices) {
                    val beforeFen = Fen.toFen(game.positions[index])
                    val afterFen = Fen.toFen(game.positions[index + 1])
                    val best = stockfish.searchAtStrength(beforeFen, SearchLimits(depth = 10), 2500)
                    val after = stockfish.searchAtStrength(afterFen, SearchLimits(depth = 10), 2500)
                    val bestScore = scoreToCentipawns(best.evaluation)
                    val playedScore = -scoreToCentipawns(after.evaluation)
                    val loss = (bestScore - playedScore).coerceAtLeast(0)
                    val played = game.moves[index].move
                    val movingPiece = game.positions[index].board[played.from]
                    val capturedPiece = game.positions[index].board[played.to]
                    val afterPosition = game.positions[index + 1]
                    val attackedAfterMove = Rules.isSquareAttacked(afterPosition, played.to, afterPosition.turn)
                    val defendedAfterMove = Rules.isSquareAttacked(afterPosition, played.to, afterPosition.turn.opposite)
                    val isBrilliantSacrifice = best.bestMoveUci != played.uci &&
                        capturedPiece == null && attackedAfterMove && !defendedAfterMove &&
                        (movingPiece?.type?.value ?: 0) >= 3 && loss <= 20 && bestScore >= 150
                    val quality = when {
                        isBrilliantSacrifice -> MoveQuality.BRILLIANT
                        best.bestMoveUci == played.uci -> MoveQuality.BEST
                        loss <= 10 -> MoveQuality.GREAT
                        loss <= 25 -> MoveQuality.EXCELLENT
                        loss <= 50 -> MoveQuality.GOOD
                        loss <= 100 -> MoveQuality.INACCURACY
                        loss <= 200 -> MoveQuality.MISTAKE
                        else -> MoveQuality.BLUNDER
                    }
                    qualities.add(quality)
                    _state.update { current ->
                        if (current.gameId == snapshot.gameId && current.game.moves.joinToString("|") { it.move.uci } == lineSignature) {
                            current.copy(analysisProgress = ((index + 1) * 100) / game.moves.size)
                        } else current
                    }
                }
                val lastMove = game.lastMove
                _state.update { current ->
                    if (current.gameId == snapshot.gameId && current.game.moves.joinToString("|") { it.move.uci } == lineSignature) {
                        current.copy(
                            moveQualitiesByPly = qualities,
                            moveQualities = if (lastMove != null) mapOf(lastMove.to to qualities.last()) else emptyMap(),
                            isAnalyzing = false,
                            analysisProgress = 100,
                            analysisError = null,
                        )
                    } else current
                }
            } catch (error: Throwable) {
                _state.update { current ->
                    if (current.gameId == snapshot.gameId && current.game.moves.joinToString("|") { it.move.uci } == lineSignature) {
                        current.copy(isAnalyzing = false, analysisError = error.message ?: "Stockfish analysis failed on this device.")
                    } else current
                }
            }
        }
    }

    private fun scoreToCentipawns(evaluation: com.chessmaster.engine.Evaluation?): Int = when (evaluation) {
        is com.chessmaster.engine.Evaluation.Centipawns -> evaluation.value
        is com.chessmaster.engine.Evaluation.MateIn -> if (evaluation.moves >= 0) {
            100_000 - evaluation.moves * 100
        } else {
            -100_000 + (-evaluation.moves) * 100
        }
        null -> 0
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
            settingsStore.save(updated)\n            ambientMusic.setEnabled(updated.backgroundMusicEnabled)
            val flipped = if (updated.autoFlip && !s.settings.autoFlip) {
                s.game.position.turn == Color.BLACK
            } else s.flipped
            s.copy(settings = updated, flipped = flipped)
        }
    }

    override fun onCleared() {
        workScope.cancel()
        moveTone.release()\n        ambientMusic.release()
        stockfish.close()
        super.onCleared()
    }
}
