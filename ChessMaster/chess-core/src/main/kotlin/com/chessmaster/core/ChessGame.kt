package com.chessmaster.core

enum class Outcome { WHITE_WINS, BLACK_WINS, DRAW }

enum class ResultReason {
    CHECKMATE,
    STALEMATE,
    INSUFFICIENT_MATERIAL,
    FIVEFOLD_REPETITION,
    SEVENTY_FIVE_MOVE_RULE,
    THREEFOLD_REPETITION,
    FIFTY_MOVE_RULE,
    AGREEMENT,
    RESIGNATION,
}

data class GameResult(val outcome: Outcome, val reason: ResultReason) {
    /** PGN result token. */
    val token: String
        get() = when (outcome) {
            Outcome.WHITE_WINS -> "1-0"
            Outcome.BLACK_WINS -> "0-1"
            Outcome.DRAW -> "1/2-1/2"
        }
}

/** Draws a player may claim (as opposed to draws that are applied automatically). */
enum class ClaimableDraw { THREEFOLD_REPETITION, FIFTY_MOVE_RULE }

data class PlayedMove(val move: Move, val san: String, val piece: Piece, val captured: Piece?)

/**
 * Immutable game state: every operation returns a new [ChessGame], which makes undo trivial.
 * Positions are kept for repetition detection; [moves] has one entry per half-move played.
 */
class ChessGame private constructor(
    val positions: List<Position>,
    val moves: List<PlayedMove>,
    val result: GameResult?,
) {
    val position: Position get() = positions.last()
    val isOver: Boolean get() = result != null
    val lastMove: Move? get() = moves.lastOrNull()?.move
    val isCheck: Boolean get() = Rules.isInCheck(position, position.turn)

    fun legalMoves(): List<Move> = if (isOver) emptyList() else Rules.legalMoves(position)

    fun play(move: Move): ChessGame {
        check(!isOver) { "Game is over" }
        val legal = Rules.legalMoves(position)
        require(move in legal) { "Illegal move ${move.uci}" }
        val san = Notation.san(position, move, legal)
        val piece = position.board[move.from]!!
        val captured = Rules.capturedPiece(position, move)
        val newPositions = positions + Rules.apply(position, move)
        return ChessGame(newPositions, moves + PlayedMove(move, san, piece, captured), evaluate(newPositions))
    }

    /** Whether [undo] would change anything. */
    val canUndo: Boolean get() = moves.isNotEmpty() || result != null

    /**
     * Takes back the last move. If the game was ended by resignation, agreement or a claimed draw,
     * the result is withdrawn instead and the game resumes from the same position.
     */
    fun undo(): ChessGame {
        val r = result
        if (r != null && r.reason in MANUAL_REASONS) {
            return ChessGame(positions, moves, evaluate(positions))
        }
        if (moves.isEmpty()) return this
        val newPositions = positions.dropLast(1)
        return ChessGame(newPositions, moves.dropLast(1), evaluate(newPositions))
    }

    fun claimableDraws(): List<ClaimableDraw> {
        if (isOver) return emptyList()
        val list = ArrayList<ClaimableDraw>(2)
        if (repetitionCount(positions) >= 3) list.add(ClaimableDraw.THREEFOLD_REPETITION)
        if (position.halfmoveClock >= 100) list.add(ClaimableDraw.FIFTY_MOVE_RULE)
        return list
    }

    fun claimDraw(claim: ClaimableDraw): ChessGame {
        require(claim in claimableDraws()) { "Draw cannot be claimed: $claim" }
        val reason = when (claim) {
            ClaimableDraw.THREEFOLD_REPETITION -> ResultReason.THREEFOLD_REPETITION
            ClaimableDraw.FIFTY_MOVE_RULE -> ResultReason.FIFTY_MOVE_RULE
        }
        return ChessGame(positions, moves, GameResult(Outcome.DRAW, reason))
    }

    fun agreeDraw(): ChessGame {
        check(!isOver) { "Game is over" }
        return ChessGame(positions, moves, GameResult(Outcome.DRAW, ResultReason.AGREEMENT))
    }

    fun resign(color: Color): ChessGame {
        check(!isOver) { "Game is over" }
        val outcome = if (color == Color.WHITE) Outcome.BLACK_WINS else Outcome.WHITE_WINS
        return ChessGame(positions, moves, GameResult(outcome, ResultReason.RESIGNATION))
    }

    /** Pieces captured by [color], most valuable first. */
    fun capturedBy(color: Color): List<Piece> =
        moves.mapNotNull { it.captured }
            .filter { it.color != color }
            .sortedByDescending { it.type.value }

    companion object {
        private val MANUAL_REASONS = setOf(
            ResultReason.THREEFOLD_REPETITION,
            ResultReason.FIFTY_MOVE_RULE,
            ResultReason.AGREEMENT,
            ResultReason.RESIGNATION,
        )

        fun newGame(): ChessGame = fromFen(Fen.START)

        fun fromFen(fen: String): ChessGame {
            val pos = Fen.parse(fen)
            for (color in Color.values()) {
                val kings = pos.board.count { it != null && it.type == PieceType.KING && it.color == color }
                require(kings == 1) { "Each side must have exactly one king" }
            }
            require(!Rules.isInCheck(pos, pos.turn.opposite)) { "Side not to move is in check" }
            return ChessGame(listOf(pos), emptyList(), evaluate(listOf(pos)))
        }

        private fun evaluate(positions: List<Position>): GameResult? {
            val pos = positions.last()
            if (Rules.legalMoves(pos).isEmpty()) {
                return if (Rules.isInCheck(pos, pos.turn)) {
                    val winner = if (pos.turn == Color.WHITE) Outcome.BLACK_WINS else Outcome.WHITE_WINS
                    GameResult(winner, ResultReason.CHECKMATE)
                } else {
                    GameResult(Outcome.DRAW, ResultReason.STALEMATE)
                }
            }
            if (Material.isInsufficient(pos)) return GameResult(Outcome.DRAW, ResultReason.INSUFFICIENT_MATERIAL)
            if (repetitionCount(positions) >= 5) return GameResult(Outcome.DRAW, ResultReason.FIVEFOLD_REPETITION)
            if (pos.halfmoveClock >= 150) return GameResult(Outcome.DRAW, ResultReason.SEVENTY_FIVE_MOVE_RULE)
            return null
        }

        private fun repetitionCount(positions: List<Position>): Int {
            val current = positions.last()
            // Irreversible moves reset the clock, so only the last (halfmoveClock + 1) positions can repeat.
            val window = positions.takeLast(current.halfmoveClock + 1)
            val key = repetitionKey(current)
            return window.count { repetitionKey(it) == key }
        }

        /** Position identity for repetition: placement, side to move, castling rights, and a capturable ep square. */
        private fun repetitionKey(pos: Position): String {
            val sb = StringBuilder(80)
            for (p in pos.board) sb.append(p?.fenChar ?: '.')
            sb.append(if (pos.turn == Color.WHITE) 'w' else 'b')
            sb.append(pos.castling.toFen())
            if (pos.enPassant >= 0) {
                val capturable = Rules.legalMoves(pos).any {
                    it.to == pos.enPassant &&
                        pos.board[it.from]?.type == PieceType.PAWN &&
                        Square.file(it.from) != Square.file(it.to)
                }
                if (capturable) sb.append(Square.name(pos.enPassant))
            }
            return sb.toString()
        }
    }
}
