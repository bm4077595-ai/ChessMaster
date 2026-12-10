package com.chessmaster.history

/** Contract for future local game history and statistics. Phase 1 ships no implementation. */
data class GameRecord(
    val id: String,
    val startFen: String,
    val movesUci: List<String>,
    val resultToken: String,
    val playedAtEpochMillis: Long,
)

data class PlayerStatistics(val games: Int, val whiteWins: Int, val blackWins: Int, val draws: Int)

interface GameHistoryRepository {
    suspend fun save(record: GameRecord)
    suspend fun all(): List<GameRecord>
    suspend fun statistics(): PlayerStatistics
}
