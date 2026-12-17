package com.chessmaster.ui.game

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color as UiColor
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.geometry.Offset
import com.chessmaster.core.Color
import com.chessmaster.core.Piece
import com.chessmaster.core.Position
import com.chessmaster.core.Square
import com.chessmaster.ui.theme.BoardPalette
import kotlin.math.floor

private val LastMoveTint = UiColor(0xFF39D98A).copy(alpha = 0.34f)
private val SelectedTint = UiColor(0xFFB8E6C5).copy(alpha = 0.42f)
private val CheckTint = UiColor(0xFFE53935).copy(alpha = 0.70f)
private val LightSquareMarker = UiColor(0xFF0B1D12).copy(alpha = 0.72f)
private val DarkSquareMarker = UiColor(0xFFF1FFE8).copy(alpha = 0.88f)

/**
 * Renders the 8x8 board. Rank/file orientation follows [flipped]; all interaction is reported
 * as a tapped square index through [onSquareClick].
 */
@Composable
fun ChessBoard(
    position: Position,
    flipped: Boolean,
    selected: Int?,
    targets: Set<Int>,
    lastMoveSquares: Set<Int>,
    checkSquare: Int?,
    qualityBadges: Map<Int, MoveQuality> = emptyMap(),
    palette: BoardPalette,
    enabled: Boolean,
    onSquareClick: (Int) -> Unit,
    onSquareDrag: (Int, Int) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(
        modifier = modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(6.dp)),
    ) {
        val cell: Dp = maxWidth / 8
        val density = LocalDensity.current
        val glyphSize: TextUnit = with(density) { (cell * 0.82f).toSp() }
        val labelSize: TextUnit = with(density) { (cell * 0.2f).toSp() }

        Column {
            for (row in 0..7) {
                Row {
                    for (col in 0..7) {
                        val file = if (flipped) 7 - col else col
                        val rank = if (flipped) row else 7 - row
                        val sq = Square.of(file, rank)
                        val piece = position.board[sq]
                        val light = Square.isLight(sq)
                        BoardSquare(
                            size = cell,
                            glyphSize = glyphSize,
                            labelSize = labelSize,
                            squareColor = if (light) palette.light else palette.dark,
                            labelColor = if (light) palette.dark else palette.light,
                            piece = piece,
                            isSelected = sq == selected,
                            isLastMove = sq in lastMoveSquares,
                            isCheck = sq == checkSquare,
                            quality = qualityBadges[sq],
                            isTarget = sq in targets,
                            markerColor = if (light) LightSquareMarker else DarkSquareMarker,
                            fileLabel = if (row == 7) ('a' + file).toString() else null,
                            rankLabel = if (col == 0) (rank + 1).toString() else null,
                            description = describe(sq, piece),
                            enabled = enabled,
                            visualRow = row,
                            visualCol = col,
                            flipped = flipped,
                            onClick = { onSquareClick(sq) },
                            onDragTo = { targetRow, targetCol ->
                                if (targetRow in 0..7 && targetCol in 0..7) {
                                    val targetFile = if (flipped) 7 - targetCol else targetCol
                                    val targetRank = if (flipped) targetRow else 7 - targetRow
                                    onSquareDrag(sq, Square.of(targetFile, targetRank))
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}

private fun describe(sq: Int, piece: Piece?): String =
    if (piece == null) {
        Square.name(sq)
    } else {
        "${Square.name(sq)}, ${piece.color.name.lowercase()} ${pieceName(piece.type)}"
    }

@Composable
private fun BoardSquare(
    size: Dp,
    glyphSize: TextUnit,
    labelSize: TextUnit,
    squareColor: UiColor,
    labelColor: UiColor,
    piece: Piece?,
    isSelected: Boolean,
    isLastMove: Boolean,
    isCheck: Boolean,
    quality: MoveQuality?,
    isTarget: Boolean,
    markerColor: UiColor,
    fileLabel: String?,
    rankLabel: String?,
    description: String,
    enabled: Boolean,
    visualRow: Int,
    visualCol: Int,
    flipped: Boolean,
    onClick: () -> Unit,
    onDragTo: (Int, Int) -> Unit,
) {
    var dragPosition by remember { mutableStateOf(Offset.Zero) }
    var didDrag by remember { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .size(size)
            .background(squareColor)
            .semantics { contentDescription = description }
            .clickable(enabled = enabled, onClick = onClick)
            .pointerInput(enabled, visualRow, visualCol) {
                if (enabled) detectDragGestures(
                    onDragStart = { dragPosition = it; didDrag = true },
                    onDrag = { change, _ -> dragPosition = change.position; change.consume() },
                    onDragEnd = {
                        if (didDrag) {
                            val targetCol = visualCol + floor(dragPosition.x / this.size.width).toInt()
                            val targetRow = visualRow + floor(dragPosition.y / this.size.height).toInt()
                            if (targetRow in 0..7 && targetCol in 0..7) onDragTo(targetRow, targetCol)
                        }
                        didDrag = false
                    },
                    onDragCancel = { didDrag = false }
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        if (isLastMove) Box(Modifier.fillMaxSize().background(LastMoveTint))
        if (isSelected) Box(Modifier.fillMaxSize().background(SelectedTint))
        if (isCheck) Box(Modifier.fillMaxSize().background(CheckTint))

        if (rankLabel != null) {
            Text(
                text = rankLabel,
                color = labelColor,
                fontSize = labelSize,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.TopStart).padding(start = 2.dp, top = 1.dp),
            )
        }
        if (fileLabel != null) {
            Text(
                text = fileLabel,
                color = labelColor,
                fontSize = labelSize,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.BottomEnd).padding(end = 3.dp, bottom = 1.dp),
            )
        }

        if (piece != null) {
            val white = piece.color == Color.WHITE
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = filledGlyph(piece.type),
                    modifier = Modifier.padding(top = 3.dp),
                    style = TextStyle(
                        color = UiColor(0xFF001A0B),
                        fontSize = glyphSize,
                        shadow = Shadow(color = UiColor(0xFF001A0B), offset = Offset(0f, 4f), blurRadius = 5f),
                    ),
                )
                Text(
                    text = filledGlyph(piece.type),
                    style = TextStyle(
                        color = if (white) UiColor(0xFFD8F5E1) else UiColor(0xFF2D7949),
                        fontSize = glyphSize,
                        shadow = Shadow(
                            color = if (white) UiColor(0xCC001A0B) else UiColor(0xFF07150D),
                            offset = Offset(0f, 2f),
                            blurRadius = 5f,
                        ),
                    ),
                )
            }
        }

        if (quality != null) {
            Surface(
                modifier = Modifier.align(Alignment.TopEnd).padding(1.dp),
                color = quality.tint,
                shape = RoundedCornerShape(4.dp),
            ) {
                Text(
                    text = "${quality.symbol} ${quality.shortLabel}",
                    color = UiColor.White,
                    fontSize = 5.sp,
                    lineHeight = 6.sp,
                    fontWeight = FontWeight.Black,
                    modifier = Modifier.padding(horizontal = 2.dp, vertical = 1.dp),
                )
            }
        }

        if (isTarget) {
            if (piece == null) {
                Box(Modifier.size(size * 0.3f).clip(CircleShape).background(markerColor))
            } else {
                Box(Modifier.size(size * 0.92f).border(size * 0.08f, markerColor, CircleShape))
            }
        }
    }
}
