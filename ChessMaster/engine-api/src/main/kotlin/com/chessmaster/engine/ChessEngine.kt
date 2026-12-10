package com.chessmaster.engine

/**
 * Contract for a future offline UCI engine (e.g. a bundled Stockfish build).
 * Phase 1 ships no implementation; the app does not depend on this module yet.
 * Positions are exchanged as FEN and moves as UCI strings so the contract stays independent of the rules module.
 */
interface ChessEngine {
    suspend fun start()
    suspend fun search(fen: String, limits: SearchLimits): EngineResult
    suspend fun stop()
    fun close()
}

data class SearchLimits(val depth: Int? = null, val moveTimeMillis: Long? = null)

data class EngineResult(val bestMoveUci: String, val evaluation: Evaluation?)

sealed interface Evaluation {
    /** Score in centipawns from the side to move's point of view. */
    data class Centipawns(val value: Int) : Evaluation

    /** Forced mate in [moves] full moves; negative when the side to move is being mated. */
    data class MateIn(val moves: Int) : Evaluation
}
