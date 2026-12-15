package com.chessmaster.ui.game

import android.content.Context
import com.chessmaster.core.ChessGame
import com.chessmaster.core.ClaimableDraw
import com.chessmaster.core.ResultReason
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class GameStats(
    val played: Int = 0,
    val wins: Int = 0,
    val draws: Int = 0,
    val losses: Int = 0,
)

data class ArchivedGame(
    val id: String,
    val date: String,
    val opponent: String,
    val elo: Int,
    val result: String,
    val pgn: String,
    val moves: Int,
)

internal data class RestoredGame(
    val game: ChessGame,
    val againstAi: Boolean,
    val difficulty: Int,
    val gameId: String,
    val stats: GameStats,
)

internal class GameStore(context: Context) {
    private val prefs = context.getSharedPreferences("crownfall_games", Context.MODE_PRIVATE)

    fun restore(): RestoredGame {
        var game = ChessGame.newGame()
        val savedMoves = prefs.getString(KEY_MOVES, "").orEmpty()
        if (savedMoves.isNotBlank()) {
            for (uci in savedMoves.split(',')) {
                val move = game.legalMoves().firstOrNull { it.uci == uci } ?: break
                game = game.play(move)
            }
        }
        if (!game.isOver) {
            when (prefs.getString(KEY_RESULT, "")) {
                ResultReason.RESIGNATION.name -> game = game.resign(game.position.turn)
                ResultReason.AGREEMENT.name -> game = game.agreeDraw()
                ResultReason.THREEFOLD_REPETITION.name -> {
                    if (ClaimableDraw.THREEFOLD_REPETITION in game.claimableDraws()) game = game.claimDraw(ClaimableDraw.THREEFOLD_REPETITION)
                }
                ResultReason.FIFTY_MOVE_RULE.name -> {
                    if (ClaimableDraw.FIFTY_MOVE_RULE in game.claimableDraws()) game = game.claimDraw(ClaimableDraw.FIFTY_MOVE_RULE)
                }
            }
        }
        return RestoredGame(
            game = game,
            againstAi = prefs.getBoolean(KEY_AI, false),
            difficulty = prefs.getInt(KEY_DIFFICULTY, 900).let { if (it in 1..3) listOf(400, 900, 1600)[it - 1] else it.coerceIn(100, 2500) },
            gameId = prefs.getString(KEY_GAME_ID, null) ?: UUID.randomUUID().toString(),
            stats = stats(),
        )
    }

    fun history(): List<ArchivedGame> = runCatching {
        val array = JSONArray(prefs.getString(KEY_ARCHIVE, "[]"))
        (0 until array.length()).mapNotNull { index ->
            val item = array.optJSONObject(index) ?: return@mapNotNull null
            ArchivedGame(
                id = item.optString("id"),
                date = item.optString("date"),
                opponent = item.optString("opponent"),
                elo = item.optInt("elo"),
                result = item.optString("result"),
                pgn = item.optString("pgn"),
                moves = item.optInt("moves"),
            )
        }
    }.getOrDefault(emptyList())

    fun save(game: ChessGame, againstAi: Boolean, difficulty: Int, gameId: String): GameStats {
        val moves = game.moves.joinToString(",") { it.move.uci }
        val edit = prefs.edit()
            .putString(KEY_MOVES, moves)
            .putString(KEY_RESULT, game.result?.reason?.name ?: "")
            .putBoolean(KEY_AI, againstAi)
            .putInt(KEY_DIFFICULTY, difficulty)
            .putString(KEY_GAME_ID, gameId)

        if (game.isOver && prefs.getString(KEY_COUNTED_ID, "") != gameId) {
            val played = prefs.getInt(KEY_PLAYED, 0) + 1
            edit.putInt(KEY_PLAYED, played).putString(KEY_COUNTED_ID, gameId)
            val archived = history().toMutableList()
            if (archived.none { it.id == gameId }) {
                val resultLabel = when (game.result?.outcome) {
                    com.chessmaster.core.Outcome.WHITE_WINS -> "White won"
                    com.chessmaster.core.Outcome.BLACK_WINS -> "Black won"
                    com.chessmaster.core.Outcome.DRAW -> "Draw"
                    null -> "Unknown"
                }
                archived.add(
                    0,
                    ArchivedGame(
                        id = gameId,
                        date = SimpleDateFormat("yyyy.MM.dd HH:mm", Locale.US).format(Date()),
                        opponent = if (againstAi) "Crownfall" else "Local player",
                        elo = difficulty,
                        result = resultLabel,
                        pgn = buildPgn(game, againstAi, difficulty),
                        moves = game.moves.size,
                    )
                )
                val json = JSONArray()
                archived.take(100).forEach { item ->
                    json.put(
                        JSONObject()
                            .put("id", item.id)
                            .put("date", item.date)
                            .put("opponent", item.opponent)
                            .put("elo", item.elo)
                            .put("result", item.result)
                            .put("pgn", item.pgn)
                            .put("moves", item.moves)
                    )
                }
                edit.putString(KEY_ARCHIVE, json.toString())
            }
            if (againstAi) {
                when (game.result?.outcome) {
                    com.chessmaster.core.Outcome.WHITE_WINS -> edit.putInt(KEY_WINS, prefs.getInt(KEY_WINS, 0) + 1)
                    com.chessmaster.core.Outcome.BLACK_WINS -> edit.putInt(KEY_LOSSES, prefs.getInt(KEY_LOSSES, 0) + 1)
                    com.chessmaster.core.Outcome.DRAW -> edit.putInt(KEY_DRAWS, prefs.getInt(KEY_DRAWS, 0) + 1)
                    null -> Unit
                }
            }
        }
        edit.apply()
        return stats()
    }

    private fun buildPgn(game: ChessGame, againstAi: Boolean, elo: Int): String {
        val date = SimpleDateFormat("yyyy.MM.dd", Locale.US).format(Date())
        val result = game.result?.token ?: "*"
        val moves = game.moves.mapIndexed { index, played ->
            if (index % 2 == 0) "${index / 2 + 1}. ${played.san}" else played.san
        }.joinToString(" ")
        return buildString {
            append("[Event \"Crownfall Game\"]\n")
            append("[Site \"Crownfall Android\"]\n")
            append("[Date \"$date\"]\n")
            append("[Round \"-\"]\n")
            append("[White \"Player\"]\n")
            append("[Black \"${if (againstAi) "Crownfall" else "Player 2"}\"]\n")
            append("[Result \"$result\"]\n")
            if (againstAi) append("[BlackElo \"$elo\"]\n")
            append("\n")
            append(moves)
            if (moves.isNotBlank()) append(" ")
            append(result)
        }
    }

    private fun stats() = GameStats(
        played = prefs.getInt(KEY_PLAYED, 0),
        wins = prefs.getInt(KEY_WINS, 0),
        draws = prefs.getInt(KEY_DRAWS, 0),
        losses = prefs.getInt(KEY_LOSSES, 0),
    )

    private companion object {
        const val KEY_MOVES = "active_moves"
        const val KEY_RESULT = "active_result"
        const val KEY_AI = "against_ai"
        const val KEY_DIFFICULTY = "ai_difficulty"
        const val KEY_GAME_ID = "game_id"
        const val KEY_COUNTED_ID = "counted_game_id"
        const val KEY_ARCHIVE = "completed_games"
        const val KEY_PLAYED = "played_games"
        const val KEY_WINS = "ai_wins"
        const val KEY_DRAWS = "ai_draws"
        const val KEY_LOSSES = "ai_losses"
    }
}
