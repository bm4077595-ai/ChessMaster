package com.chessmaster.ui.game

import com.chessmaster.core.PieceType

// U+FE0E (text variation selector) stops some devices from rendering the pawn as a colour emoji.
private const val TEXT_STYLE = "\uFE0E"

/** Solid glyphs (U+265A..265F), used on the board for both sides and tinted by colour. */
fun filledGlyph(type: PieceType): String = when (type) {
    PieceType.KING -> "\u265A"
    PieceType.QUEEN -> "\u265B"
    PieceType.ROOK -> "\u265C"
    PieceType.BISHOP -> "\u265D"
    PieceType.KNIGHT -> "\u265E"
    PieceType.PAWN -> "\u265F"
} + TEXT_STYLE

/** Outlined glyphs (U+2654..2659), used in the captured-pieces rows for White's pieces. */
fun outlineGlyph(type: PieceType): String = when (type) {
    PieceType.KING -> "\u2654"
    PieceType.QUEEN -> "\u2655"
    PieceType.ROOK -> "\u2656"
    PieceType.BISHOP -> "\u2657"
    PieceType.KNIGHT -> "\u2658"
    PieceType.PAWN -> "\u2659"
} + TEXT_STYLE

fun pieceName(type: PieceType): String = type.name.lowercase()
