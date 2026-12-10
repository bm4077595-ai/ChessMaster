package com.chessmaster.puzzles

/** Contract for future puzzles and challenges. Phase 1 ships no implementation. */
data class Puzzle(
    val id: String,
    val startFen: String,
    val solutionUci: List<String>,
    val themes: Set<String>,
    val rating: Int?,
)

interface PuzzleRepository {
    suspend fun next(themes: Set<String> = emptySet()): Puzzle?
    suspend fun markSolved(puzzleId: String, attempts: Int)
}
