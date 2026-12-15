package com.chessmaster.ui.game

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.Color as UiColor
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.chessmaster.core.ChessGame
import com.chessmaster.core.ClaimableDraw
import com.chessmaster.core.Color
import com.chessmaster.core.GameResult
import com.chessmaster.core.Material
import com.chessmaster.core.Outcome
import com.chessmaster.core.PieceType
import com.chessmaster.core.PlayedMove
import com.chessmaster.core.ResultReason
import com.chessmaster.ui.theme.BoardPalette
import com.chessmaster.ui.theme.ThemeMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameScreen(viewModel: GameViewModel = viewModel(), onBack: () -> Unit = {}) {
    val ui by viewModel.state.collectAsStateWithLifecycle()
    var showSettings by rememberSaveable { mutableStateOf(false) }
    val game = ui.game

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("CROWNFALL", fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary, letterSpacing = 1.5.sp) },
                navigationIcon = { TextButton(onClick = onBack) { Text("‹ Home") } },
                actions = { TextButton(onClick = { showSettings = true }) { Text("Settings") } },
            )
        },
    ) { padding ->
        BoxWithConstraints(Modifier.padding(padding).fillMaxSize()) {
            val landscape = maxWidth > maxHeight
            val reviewPly = ui.reviewPly
            val shownPosition = reviewPly?.let { game.positions.getOrNull(it) } ?: game.position
            val reviewedMove = reviewPly?.takeIf { it > 0 }?.let { game.moves.getOrNull(it - 1)?.move }
            val reviewedQuality = reviewPly?.takeIf { it > 0 }?.let { ui.moveQualitiesByPly.getOrNull(it - 1) }
            val boardBadges = if (reviewPly == null) ui.moveQualities else if (reviewedMove != null && reviewedQuality != null) mapOf(reviewedMove.to to reviewedQuality) else emptyMap()
            val board: @Composable (Modifier) -> Unit = { modifier ->
                ChessBoard(
                    position = shownPosition,
                    flipped = ui.flipped,
                    selected = if (reviewPly == null) ui.selected else null,
                    targets = if (reviewPly == null) ui.selectedMoves.map { it.to }.toSet() else emptySet(),
                    lastMoveSquares = if (reviewPly == null) game.lastMove?.let { setOf(it.from, it.to) } ?: emptySet() else reviewedMove?.let { setOf(it.from, it.to) } ?: emptySet(),
                    checkSquare = if (reviewPly == null && game.isCheck) shownPosition.kingSquare(shownPosition.turn) else null,
                    qualityBadges = boardBadges,
                    palette = ui.settings.palette,
                    enabled = reviewPly == null && !game.isOver && !ui.isAiThinking && !ui.isAnalyzing && !(ui.playAgainstAi && game.position.turn == Color.BLACK),
                    onSquareClick = viewModel::onSquareTapped,
                    onSquareDrag = viewModel::onSquareDragged,
                    modifier = modifier,
                )
            }
            val topColor = if (ui.flipped) Color.WHITE else Color.BLACK
            val bottomColor = topColor.opposite

            if (landscape) {
                Row(Modifier.fillMaxSize().padding(8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    board(Modifier.fillMaxHeight())
                    Column(
                        Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        PlayerBar(game, topColor)
                        ReviewControls(ui.reviewPly, game.moves.size, viewModel)
                        StatusPanel(game, viewModel::onRestartRequested, ui.isAiThinking, ui.reviewPly)
                        MoveHistory(game.moves, ui.moveQualitiesByPly)
                        AnalysisPanel(ui, viewModel)
                        PlayerBar(game, bottomColor)
                        ActionRow(ui, viewModel)
                    }
                }
            } else {
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    PlayerBar(game, topColor)
                    board(Modifier.fillMaxWidth())
                    ReviewControls(ui.reviewPly, game.moves.size, viewModel)
                    PlayerBar(game, bottomColor)
                    StatusPanel(game, viewModel::onRestartRequested, ui.isAiThinking, ui.reviewPly)
                    MoveHistory(game.moves, ui.moveQualitiesByPly)
                        AnalysisPanel(ui, viewModel)
                    ActionRow(ui, viewModel)
                    Spacer(Modifier.size(8.dp))
                }
            }
        }
    }

    if (ui.pendingPromotion.isNotEmpty()) {
        PromotionDialog(
            color = game.position.turn,
            options = ui.pendingPromotion.mapNotNull { it.promotion },
            onChoose = viewModel::onPromotionChosen,
            onCancel = viewModel::onPromotionCancelled,
        )
    }
    when (ui.dialog) {
        GameDialog.RESTART -> ConfirmDialog(
            title = "Start a new game?",
            text = "The current game will be discarded.",
            confirmLabel = "New game",
            onConfirm = viewModel::confirmRestart,
            onDismiss = viewModel::dismissDialog,
        )
        GameDialog.RESIGN -> ConfirmDialog(
            title = "${colorName(game.position.turn)} resigns?",
            text = "${colorName(game.position.turn.opposite)} will be declared the winner.",
            confirmLabel = "Resign",
            onConfirm = viewModel::confirmResign,
            onDismiss = viewModel::dismissDialog,
        )
        GameDialog.DRAW -> DrawDialog(
            game = game,
            onClaim = viewModel::claimDraw,
            onAgree = viewModel::confirmDrawByAgreement,
            onDismiss = viewModel::dismissDialog,
        )
        null -> Unit
    }
    if (showSettings) {
        SettingsDialog(ui.settings, viewModel::updateSettings) { showSettings = false }
    }
}

private fun colorName(c: Color) = if (c == Color.WHITE) "White" else "Black"

@Composable
private fun PlayerBar(game: ChessGame, color: Color) {
    val captured = game.capturedBy(color)
    val balance = Material.balance(game.position)
    val advantage = if (color == Color.WHITE) balance else -balance
    val toMove = !game.isOver && game.position.turn == color

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(if (color == Color.WHITE) UiColor(0xFFFFFDF5) else UiColor(0xFF161616)),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                colorName(color),
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (toMove) {
                Spacer(Modifier.width(8.dp))
                Text("to move", color = MaterialTheme.colorScheme.primary, fontSize = 12.sp)
            }
            Spacer(Modifier.weight(1f))
            Text(
                text = captured.joinToString("") {
                    if (it.color == Color.WHITE) outlineGlyph(it.type) else filledGlyph(it.type)
                },
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 13.sp,
                maxLines = 1,
            )
            if (advantage > 0) {
                Spacer(Modifier.width(6.dp))
                Text(
                    "+$advantage",
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                )
            }
        }
    }
}

@Composable
private fun StatusPanel(game: ChessGame, onNewGame: () -> Unit, aiThinking: Boolean, reviewPly: Int? = null) {
    if (reviewPly != null) {
        Text("Reviewing position after $reviewPly / ${game.moves.size} moves", modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
        return
    }
    val result = game.result
    if (result == null) {
        val side = colorName(game.position.turn)
        Text(
            text = when { aiThinking -> "Crownfall is thinking…"; game.isCheck -> "$side is in check"; else -> if (side == "Black") "Crownfall to move" else "$side to move" },
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
            color = if (game.isCheck) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onBackground,
            fontWeight = FontWeight.Medium,
        )
    } else {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                Modifier.padding(12.dp).fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                val checkmate = result.reason == ResultReason.CHECKMATE
                val titleScale by androidx.compose.animation.core.animateFloatAsState(
                    targetValue = if (checkmate) 1.06f else 1f,
                    label = "checkmate-title-pulse"
                )
                Text(
                    if (checkmate) "♜  CHECKMATE  ♜" else resultTitle(result),
                    modifier = Modifier.scale(titleScale),
                    fontWeight = FontWeight.Black,
                    fontSize = if (checkmate) 20.sp else 18.sp,
                    color = if (checkmate) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onPrimaryContainer,
                )
                Text(
                    resultDetail(result),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    fontSize = 14.sp,
                )
                Button(onClick = onNewGame) { Text("New game") }
            }
        }
    }
}

private fun resultTitle(r: GameResult) = when (r.outcome) {
    Outcome.WHITE_WINS -> "White wins"
    Outcome.BLACK_WINS -> "Black wins"
    Outcome.DRAW -> "Draw"
}

private fun resultDetail(r: GameResult) = when (r.reason) {
    ResultReason.CHECKMATE -> "Checkmate"
    ResultReason.STALEMATE -> "Stalemate"
    ResultReason.INSUFFICIENT_MATERIAL -> "Insufficient material"
    ResultReason.FIVEFOLD_REPETITION -> "Fivefold repetition"
    ResultReason.SEVENTY_FIVE_MOVE_RULE -> "75-move rule"
    ResultReason.THREEFOLD_REPETITION -> "Threefold repetition (claimed)"
    ResultReason.FIFTY_MOVE_RULE -> "50-move rule (claimed)"
    ResultReason.AGREEMENT -> "Draw by agreement"
    ResultReason.RESIGNATION -> "Resignation"
}

@Composable
private fun MoveHistory(moves: List<PlayedMove>, qualities: List<MoveQuality?>) {
    val rows = (moves.size + 1) / 2
    val listState = rememberLazyListState()
    LaunchedEffect(moves.size) {
        if (rows > 0) listState.animateScrollToItem(rows - 1)
    }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth(),
    ) {
        if (moves.isEmpty()) {
            Text(
                "Moves will appear here",
                modifier = Modifier.padding(12.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 14.sp,
            )
        } else {
            LazyRow(
                state = listState,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                itemsIndexed((0 until rows).toList()) { _, row ->
                    val white = moves[row * 2].san
                    val black = moves.getOrNull(row * 2 + 1)?.san
                    val isLastRow = row == rows - 1
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "${row + 1}.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp,
                        )
                        Text(white, fontWeight = if (isLastRow) FontWeight.Bold else FontWeight.Normal, color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp)
                        qualities.getOrNull(row * 2)?.let { QualityTag(it) }
                        if (black != null) {
                            Text(black, fontWeight = if (isLastRow) FontWeight.Bold else FontWeight.Normal, color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp)
                            qualities.getOrNull(row * 2 + 1)?.let { QualityTag(it) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QualityTag(quality: MoveQuality) {
    Surface(color = quality.tint.copy(alpha = 0.18f), shape = RoundedCornerShape(5.dp)) {
        Text(
            "${quality.symbol} ${quality.shortLabel}",
            color = quality.tint,
            fontSize = 8.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
        )
    }
}

@Composable
private fun AnalysisPanel(ui: GameUiState, vm: GameViewModel) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = vm::analyzeGame,
                enabled = ui.game.moves.isNotEmpty() && !ui.isAnalyzing && !ui.isAiThinking && ui.reviewPly == null,
            ) { Text(if (ui.moveQualitiesByPly.isEmpty()) "Full game review" else "Review all moves") }
            if (ui.isAnalyzing) Text("Stockfish: ${ui.analysisProgress}%", color = MaterialTheme.colorScheme.primary, fontSize = 12.sp)
            else {
                val reviewed = ui.moveQualitiesByPly.count { it != null }
                if (reviewed > 0) Text("$reviewed / ${ui.game.moves.size} moves graded automatically", color = MaterialTheme.colorScheme.primary, fontSize = 11.sp)
            }
        }
        if (ui.isAnalyzing) {
            LinearProgressIndicator(progress = ui.analysisProgress / 100f, modifier = Modifier.fillMaxWidth())
        }
        if (ui.analysisError != null) {
            Text(ui.analysisError, color = MaterialTheme.colorScheme.error, fontSize = 11.sp)
        }
    }
}

@Composable
private fun ReviewControls(reviewPly: Int?, moveCount: Int, vm: GameViewModel) {
    if (moveCount == 0) return
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OutlinedButton(onClick = vm::reviewPreviousMove, enabled = reviewPly == null || reviewPly > 0, modifier = Modifier.weight(1f)) {
            Text("‹ Previous", fontSize = 11.sp)
        }
        OutlinedButton(onClick = vm::reviewNextMove, enabled = reviewPly != null, modifier = Modifier.weight(1f)) {
            Text("Next ›", fontSize = 11.sp)
        }
        if (reviewPly != null) {
            Button(onClick = vm::exitReview, modifier = Modifier.weight(1f)) { Text("Live", fontSize = 11.sp) }
        } else {
            Text("LIVE", color = MaterialTheme.colorScheme.primary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun ActionRow(ui: GameUiState, vm: GameViewModel) {
    val game = ui.game
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        ActionButton("Undo", game.canUndo && !ui.isAiThinking && !ui.isAnalyzing && ui.reviewPly == null, vm::onUndo)
        ActionButton("Flip", true, vm::onFlip)
        ActionButton("Restart", !ui.isAnalyzing && ui.reviewPly == null, vm::onRestartRequested)
        ActionButton("Draw", !game.isOver && !ui.isAnalyzing && ui.reviewPly == null, vm::onDrawRequested)
        ActionButton("Resign", !game.isOver && !ui.isAnalyzing && ui.reviewPly == null, vm::onResignRequested)
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.ActionButton(label: String, enabled: Boolean, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        contentPadding = PaddingValues(horizontal = 2.dp, vertical = 8.dp),
        modifier = Modifier.weight(1f),
    ) {
        Text(label, fontSize = 13.sp, maxLines = 1)
    }
}

@Composable
private fun PromotionDialog(
    color: Color,
    options: List<PieceType>,
    onChoose: (PieceType) -> Unit,
    onCancel: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text("Promote pawn to") },
        text = {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                for (type in options) {
                    TextButton(onClick = { onChoose(type) }) {
                        Text(
                            text = if (color == Color.WHITE) outlineGlyph(type) else filledGlyph(type),
                            fontSize = 40.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onCancel) { Text("Cancel") } },
    )
}

@Composable
private fun ConfirmDialog(
    title: String,
    text: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(text) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(confirmLabel) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun DrawDialog(
    game: ChessGame,
    onClaim: (ClaimableDraw) -> Unit,
    onAgree: () -> Unit,
    onDismiss: () -> Unit,
) {
    val claims = game.claimableDraws()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Draw") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("If both players agree, the game ends in a draw.")
                for (claim in claims) {
                    TextButton(onClick = { onClaim(claim) }) {
                        Text(
                            when (claim) {
                                ClaimableDraw.THREEFOLD_REPETITION -> "Claim draw: threefold repetition"
                                ClaimableDraw.FIFTY_MOVE_RULE -> "Claim draw: 50-move rule"
                            },
                        )
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onAgree) { Text("Agree to draw") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun SettingsDialog(settings: Settings, onChange: ((Settings) -> Settings) -> Unit, onClose: () -> Unit) {
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Settings") },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("App theme", fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (mode in ThemeMode.values()) {
                        FilterChip(
                            selected = settings.themeMode == mode,
                            onClick = { onChange { it.copy(themeMode = mode) } },
                            label = { Text(mode.label) },
                        )
                    }
                }
                Text("Board theme", fontWeight = FontWeight.SemiBold)
                for (palette in BoardPalette.values()) {
                    PaletteRow(palette, settings.palette == palette) { onChange { it.copy(palette = palette) } }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Auto-rotate board", fontWeight = FontWeight.SemiBold)
                        Text(
                            "Turn the board toward the player to move",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = settings.autoFlip,
                        onCheckedChange = { checked -> onChange { it.copy(autoFlip = checked) } },
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text("Done") } },
    )
}

@Composable
private fun PaletteRow(palette: BoardPalette, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(palette.label + if (palette.isDark) " (dark)" else " (light)") },
        leadingIcon = {
            Row(Modifier.clip(RoundedCornerShape(3.dp))) {
                Box(Modifier.size(14.dp).background(palette.light))
                Box(Modifier.size(14.dp).background(palette.dark))
            }
        },
    )
}
