package com.chessmaster.analysis

/** Contract for future post-game move analysis. Phase 1 ships no implementation. */
enum class MoveClassification {
    BRILLIANT, GREAT, BEST, EXCELLENT, GOOD, BOOK, INACCURACY, MISTAKE, MISS, BLUNDER,
}

data class MoveAnalysis(
    val ply: Int,
    val moveUci: String,
    val classification: MoveClassification,
    val bestMoveUci: String?,
)

interface GameAnalyzer {
    suspend fun analyze(startFen: String, movesUci: List<String>): List<MoveAnalysis>
}
