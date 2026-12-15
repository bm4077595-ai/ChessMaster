package com.chessmaster.ui.game

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chessmaster.ui.theme.BoardPalette
import com.chessmaster.ui.theme.ThemeMode
import kotlinx.coroutines.delay

private val Night = Color(0xFF050907)
private val Panel = Color(0xFF101A14)
private val Cyan = Color(0xFF39D98A)
private val Coral = Color(0xFF9DD9B2)
private val Violet = Color(0xFF5C9C78)
private val Sun = Color(0xFFB8E6C5)
private val Soft = Color(0xFFA8B9AD)

@Composable
fun ChessMasterApp(viewModel: GameViewModel) {
    var intro by rememberSaveable { mutableStateOf(true) }
    var page by rememberSaveable { mutableStateOf("home") }
    LaunchedEffect(Unit) { delay(2450); intro = false }
    if (intro) {
        CrownfallIntro()
    } else {
        Crossfade(targetState = page, label = "crownfall-page-transition") { currentPage ->
        when (currentPage) {
            "game" -> GameScreen(viewModel = viewModel, onBack = { page = "home" })
            "settings" -> SettingsPage(viewModel) { page = "home" }
            "mode" -> GameModePage(onBack = { page = "home" }) { againstAi, difficulty -> viewModel.startNewGame(againstAi, difficulty); page = "game" }
            "daily" -> PuzzlePage(viewModel, training = false) { page = "home" }
            "training" -> PuzzlePage(viewModel, training = true) { page = "home" }
            "stats" -> FeaturePage(page, viewModel) { page = "home" }
            "academy" -> AcademyPage { page = "home" }
            else -> HomePage(
                viewModel = viewModel,
                onPlay = { page = "mode" },
                onSettings = { page = "settings" },
                onDaily = { page = "daily" },
                onTraining = { page = "training" },
                onStats = { page = "stats" },
                onAcademy = { page = "academy" },
            )
        }
        }
    }
}

@Composable
private fun CrownfallIntro() {
    var landed by remember { mutableStateOf(false) }
    val queenY by androidx.compose.animation.core.animateDpAsState(
        targetValue = if (landed) (-4).dp else 145.dp,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 115f), label = "queen-entry"
    )
    val queenScale by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (landed) 1f else 0.28f,
        animationSpec = spring(dampingRatio = 0.58f, stiffness = 105f), label = "queen-scale"
    )
    val crownY = remember { Animatable((-125).dp.value) }
    val crownRotation = remember { Animatable(-24f) }
    val titleRookY = remember { Animatable((-70).dp.value) }
    LaunchedEffect(Unit) {
        delay(120)
        landed = true
        delay(460)
        crownY.animateTo(104f, spring(dampingRatio = 0.42f, stiffness = 150f))
        crownRotation.animateTo(18f, spring(dampingRatio = 0.45f))
        delay(180)
        titleRookY.animateTo(0f, spring(dampingRatio = 0.48f, stiffness = 180f))
        delay(1500)
    }
    Box(
        Modifier.fillMaxSize().background(
            Brush.radialGradient(listOf(Color(0xFF164A2D), Color(0xFF07150D), Night))
        ),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.height(190.dp).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text("♛", modifier = Modifier.offset(y = queenY).scale(queenScale), color = Color(0xFF4BE08F), fontSize = 112.sp)
                Text("♜", modifier = Modifier.offset(x = 47.dp, y = crownY.value.dp).graphicsLayer(rotationZ = crownRotation.value).scale(0.9f), color = Color(0xFFB8E6C5), fontSize = 35.sp)
                Text("✦", modifier = Modifier.offset(x = (-86).dp, y = (-28).dp), color = Cyan, fontSize = 26.sp)
                Text("♜", modifier = Modifier.offset(x = 92.dp, y = 22.dp), color = Sun, fontSize = 30.sp)
            }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) { Text("CROWNFA", color = Color.White, fontSize = 31.sp, fontWeight = FontWeight.Black, letterSpacing = 3.sp); Text("♜♜", modifier = Modifier.offset(y = titleRookY.value.dp), color = Color(0xFF39D98A), fontSize = 29.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp) }
            Text("THINK BEYOND THE BOARD", color = Color(0xFFA8B9AD), fontSize = 10.sp, letterSpacing = 3.sp)
        }
        Text("♟   ♞   ♝   ♜", modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 38.dp), color = Color(0xFF39D98A).copy(alpha = 0.55f), fontSize = 24.sp, letterSpacing = 8.sp)
    }
}

@Composable
private fun HomePage(
    viewModel: GameViewModel,
    onPlay: () -> Unit,
    onSettings: () -> Unit,
    onDaily: () -> Unit,
    onTraining: () -> Unit,
    onStats: () -> Unit,
    onAcademy: () -> Unit,
) {
    val ui by viewModel.state.collectAsStateWithLifecycle()
    Scaffold(
        containerColor = Night,
        bottomBar = {
            Surface(color = Color(0xFF0C1510), shadowElevation = 10.dp) {
                Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 22.dp, vertical = 11.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    NavItem("⌂", "Home", true) {}
                    NavItem("♟", "Play", false, onPlay)
                    NavItem("▥", "Stats", false, onStats)
                    NavItem("⚙", "Settings", false, onSettings)
                }
            }
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 18.dp),
            verticalArrangement = Arrangement.spacedBy(17.dp)
        ) {
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(48.dp).clip(RoundedCornerShape(15.dp)).background(Brush.linearGradient(listOf(Color(0xFF39D98A), Color(0xFF0D6B3A)))), contentAlignment = Alignment.Center) {
                    Text("♛", color = Night, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                }
                Column(Modifier.padding(start = 12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("CROWN", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                        Text("FALL", color = Cyan, fontSize = 17.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                    }
                    Text("Your chess journey", color = Soft, fontSize = 11.sp)
                }
                Spacer(Modifier.weight(1f))
                Surface(color = Panel, shape = CircleShape, modifier = Modifier.clickable(onClick = onSettings)) {
                    Text("⚙", modifier = Modifier.padding(12.dp), color = Color.White, fontSize = 18.sp)
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("WELCOME BACK", color = Cyan, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                Text("Ready for your next move?", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                Text("Play, learn, and turn good moves into great ones.", color = Soft, fontSize = 12.sp)
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(23.dp),
                colors = CardDefaults.cardColors(containerColor = Panel)
            ) {
                Column(Modifier.padding(17.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("YOUR BOARD", color = Sun, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                        Spacer(Modifier.weight(1f))
                        Text("OFFLINE", color = Cyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(if (ui.game.moves.isEmpty()) "A fresh game awaits" else "Game in progress", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            Text(if (ui.game.moves.isEmpty()) "No moves played yet" else "${ui.game.moves.size} half-moves played", color = Soft, fontSize = 11.sp)
                        }
                        Text("♜", color = Coral, fontSize = 48.sp)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        MiniStat("MOVES", ui.game.moves.size.toString(), Cyan, Modifier.weight(1f))
                        MiniStat("TO MOVE", if (ui.game.position.turn == com.chessmaster.core.Color.WHITE) "White" else "Black", Sun, Modifier.weight(1f))
                        MiniStat("STATUS", if (ui.game.isOver) "Ended" else "Ready", Violet, Modifier.weight(1f))
                    }
                    Button(
                        onClick = onPlay,
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Cyan, contentColor = Night)
                    ) {
                        Text(if (ui.game.moves.isEmpty()) "▶   PLAY A GAME" else "▶   CONTINUE GAME", fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp)
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("EXPLORE", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                Text("Your chess hub", color = Soft, fontSize = 10.sp)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                HomeTile("◈", "Daily puzzle", "Solve a new challenge", Coral, Modifier.weight(1f), onDaily)
                HomeTile("♞", "Training", "Practice your tactics", Violet, Modifier.weight(1f), onTraining)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                HomeTile("▥", "Statistics", "Review your progress", Cyan, Modifier.weight(1f), onStats)
                HomeTile("⚙", "Settings", "Customize your board", Sun, Modifier.weight(1f), onSettings)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                HomeTile("♜", "Academy", "Learn chess step by step", Sun, Modifier.weight(1f), onAcademy)
                HomeTile("✦", "Move review", "Study your game archive", Coral, Modifier.weight(1f), onStats)
            }
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF15281D)), shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("✦", color = Sun, fontSize = 25.sp)
                    Column(Modifier.padding(start = 12.dp)) {
                        Text("YOUR GAMES STAY YOURS", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Text("No account. No ads. No internet needed to play locally.", color = Color(0xFFA8B9AD), fontSize = 10.sp)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun MiniStat(label: String, value: String, accent: Color, modifier: Modifier) {
    Column(modifier.clip(RoundedCornerShape(12.dp)).background(Color(0xFF1A2A20)).padding(10.dp)) {
        Text(label, color = Soft, fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        Text(value, color = accent, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
private fun HomeTile(icon: String, title: String, subtitle: String, accent: Color, modifier: Modifier, onClick: () -> Unit) {
    Card(modifier = modifier.height(112.dp).clickable(onClick = onClick), shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Panel)) {
        Column(Modifier.fillMaxSize().padding(13.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Text(icon, color = accent, fontSize = 25.sp)
            Column {
                Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text(subtitle, color = Soft, fontSize = 9.sp)
            }
        }
    }
}

@Composable
private fun NavItem(icon: String, label: String, selected: Boolean, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable(onClick = onClick).padding(horizontal = 7.dp)) {
        Text(icon, color = if (selected) Cyan else Soft, fontSize = 20.sp)
        Text(label, color = if (selected) Cyan else Soft, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsPage(viewModel: GameViewModel, onBack: () -> Unit) {
    val ui by viewModel.state.collectAsStateWithLifecycle()
    val settings = ui.settings
    Scaffold(containerColor = Night, topBar = {
        TopAppBar(title = { Text("Settings", color = Color.White, fontWeight = FontWeight.Bold) }, navigationIcon = {
            TextButton(onClick = onBack) { Text("‹ Back", color = Cyan) }
        })
    }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
            SettingsGroup("SOUND & GAMEPLAY") {
                SettingSwitch("Sound effects", "Play a subtle sound after each move", settings.soundEnabled) { enabled ->
                    viewModel.updateSettings { current -> current.copy(soundEnabled = enabled) }
                }
                SettingSwitch("Vibration", "A short haptic tick after each move", settings.vibrationEnabled) { enabled ->
                    viewModel.updateSettings { current -> current.copy(vibrationEnabled = enabled) }
                }
                SettingSwitch("Auto-rotate board", "Turn the board toward the player to move", settings.autoFlip) { enabled ->
                    viewModel.updateSettings { current -> current.copy(autoFlip = enabled) }
                }
            }
            SettingsGroup("APPEARANCE") {
                Text("Theme", color = Color.White, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeMode.values().forEach { mode ->
                        FilterChip(selected = settings.themeMode == mode, onClick = { viewModel.updateSettings { it.copy(themeMode = mode) } }, label = { Text(mode.label) })
                    }
                }
                Text("Board style", color = Color.White, fontWeight = FontWeight.SemiBold)
                BoardPalette.values().forEach { palette ->
                    FilterChip(selected = settings.palette == palette, onClick = { viewModel.updateSettings { it.copy(palette = palette) } }, label = { Text(palette.label) })
                }
            }
            SettingsGroup("ABOUT") {
                Text("Crownfall • Offline chess", color = Color.White, fontWeight = FontWeight.SemiBold)
                Text("A colorful chess space built for focused play.", color = Soft, fontSize = 12.sp)
                Text("Analysis engine: Stockfish 19 • GPL-3.0-or-later • provided without warranty. Full license is included in the app; source: official-stockfish/Stockfish.", color = Soft, fontSize = 10.sp)
            }
        }
    }
}

@Composable
private fun SettingsGroup(title: String, content: @Composable () -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(title, color = Cyan, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
            content()
        }
    }
}

@Composable
private fun SettingSwitch(title: String, description: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, color = Color.White, fontWeight = FontWeight.SemiBold)
            Text(description, color = Soft, fontSize = 11.sp)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

private data class CrownPuzzle(val fen: String, val solution: String, val title: String, val hint: String, val task: String = "MATE IN 1")

private val crownPuzzles = listOf(
    CrownPuzzle("7k/8/5KQ1/8/8/8/8/8 w - - 0 1", "g6g7", "Queen's final touch", "Use the queen with the king protecting its landing square."),
    CrownPuzzle("k7/8/1QK5/8/8/8/8/8 w - - 0 1", "b6b7", "Mirror mate", "The enemy king is trapped in the corner. Cover its last escape squares."),
    CrownPuzzle("8/8/8/8/8/5KQ1/8/7k w - - 0 1", "g3g2", "A quiet corner", "Your king supports the queen's checking square."),
    CrownPuzzle("n6k/8/8/8/8/8/8/R6K w - - 0 1", "a1a8", "Loose knight", "The knight is undefended. Find the clean rook capture.", "WIN A PIECE"),
    CrownPuzzle("q6k/8/8/8/8/8/8/R6K w - - 0 1", "a1a8", "Queen under fire", "Your king is in check. Find the move that removes the attacker.", "WIN THE QUEEN"),
    CrownPuzzle("k6n/8/8/8/8/8/8/K6R w - - 0 1", "h1h8", "Knight on the edge", "Use the open file to take the undefended knight.", "WIN A PIECE"),
    CrownPuzzle("k6q/8/8/8/8/8/8/K6R w - - 0 1", "h1h8", "Queen on the edge", "Your king is checked along the diagonal. Remove the queen.", "WIN THE QUEEN"),
)

private fun mirrorPuzzleFiles(puzzle: CrownPuzzle): CrownPuzzle {
    val fields = puzzle.fen.split(" ")
    val mirroredBoard = fields[0].split("/").joinToString("/") { rank ->
        val cells = buildList<Char> {
            rank.forEach { char ->
                if (char.isDigit()) repeat(char.digitToInt()) { add('.') } else add(char)
            }
        }.reversed()
        buildString {
            var empty = 0
            cells.forEach { cell ->
                if (cell == '.') empty++ else {
                    if (empty > 0) { append(empty); empty = 0 }
                    append(cell)
                }
            }
            if (empty > 0) append(empty)
        }
    }
    val mirroredMove = puzzle.solution.mapIndexed { index, char ->
        if (index == 0 || index == 2) ('h'.code - (char.code - 'a'.code)).toChar() else char
    }.joinToString("")
    return puzzle.copy(
        fen = listOf(mirroredBoard) + fields.drop(1).joinToString(" ").let { listOf(it) }.filter { it.isNotEmpty() }.let { it },
        solution = mirroredMove,
        title = puzzle.title + " · mirrored",
    )
}

private val allCrownPuzzles = crownPuzzles + crownPuzzles.map(::mirrorPuzzleFiles)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PuzzlePage(viewModel: GameViewModel, training: Boolean, onBack: () -> Unit) {
    val ui by viewModel.state.collectAsStateWithLifecycle()
    val dayIndex = if (training) kotlin.random.Random.nextInt(allCrownPuzzles.size) else (java.time.LocalDate.now().toEpochDay() % allCrownPuzzles.size).toInt()
    var puzzleIndex by rememberSaveable(training) { mutableStateOf(dayIndex) }
    val puzzle = allCrownPuzzles[puzzleIndex % allCrownPuzzles.size]
    var game by remember(puzzleIndex) { mutableStateOf(com.chessmaster.core.ChessGame.fromFen(puzzle.fen)) }
    var selected by remember(puzzleIndex) { mutableStateOf<Int?>(null) }
    var targets by remember(puzzleIndex) { mutableStateOf(emptyList<com.chessmaster.core.Move>()) }
    var solved by remember(puzzleIndex) { mutableStateOf(false) }
    var showHint by remember(puzzleIndex) { mutableStateOf(false) }
    var feedback by remember(puzzleIndex) { mutableStateOf(if (puzzle.task.startsWith("MATE")) "Find the checkmate in one move." else "Find the strongest capture.") }

    Scaffold(containerColor = Night, topBar = {
        TopAppBar(
            title = { Text(if (training) "Tactics training" else "Daily challenge", color = Color.White, fontWeight = FontWeight.Bold) },
            navigationIcon = { TextButton(onClick = onBack) { Text("‹ Back", color = Cyan) } }
        )
    }) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(13.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(if (training) "PRACTICE" else "TODAY'S PUZZLE", color = Sun, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                Spacer(Modifier.weight(1f))
                Text(puzzle.task, color = Coral, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
            Text(puzzle.title, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
            Text(if (puzzle.task.startsWith("MATE")) "White to move · Find checkmate." else "White to move · Win material.", color = Soft, fontSize = 12.sp)
            ChessBoard(
                position = game.position,
                flipped = false,
                selected = selected,
                targets = targets.map { it.to }.toSet(),
                lastMoveSquares = game.lastMove?.let { setOf(it.from, it.to) } ?: emptySet(),
                checkSquare = if (game.isCheck) game.position.kingSquare(game.position.turn) else null,
                palette = ui.settings.palette,
                enabled = !solved,
                onSquareClick = { square ->
                    if (!solved) {
                        val chosen = targets.firstOrNull { it.to == square }
                        if (selected != null && chosen != null) {
                            if (chosen.uci == puzzle.solution) {
                                game = game.play(chosen)
                                solved = true
                                feedback = if (puzzle.task.startsWith("MATE")) "Correct! Checkmate. Puzzle solved." else "Correct! You won material. Puzzle solved."
                            } else {
                                selected = null
                                targets = emptyList()
                                feedback = if (puzzle.task.startsWith("MATE")) "Not this move. Look for the king's escape squares." else "Not this move. Look for the loose piece and its defenders."
                            }
                        } else {
                            val piece = game.position.board[square]
                            if (piece != null && piece.color == game.position.turn) {
                                selected = square
                                targets = game.legalMoves().filter { it.from == square }
                                feedback = "Choose the checking destination."
                            } else {
                                selected = null
                                targets = emptyList()
                            }
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
            Card(colors = CardDefaults.cardColors(containerColor = if (solved) Color(0xFF174B43) else Panel), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text(if (solved) "✦ SOLVED" else "YOUR TASK", color = if (solved) Cyan else Sun, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    Text(feedback, color = Color.White, fontSize = 13.sp)
                    if (showHint && !solved) Text(puzzle.hint, color = Soft, fontSize = 12.sp)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                OutlinedButton(onClick = { showHint = true }, enabled = !solved, modifier = Modifier.weight(1f)) { Text("Hint") }
                Button(onClick = {
                    puzzleIndex = if (training) (0 until allCrownPuzzles.size).filter { it != puzzleIndex }.random() else (puzzleIndex + 1) % allCrownPuzzles.size
                }, modifier = Modifier.weight(1f)) { Text(if (solved) "Next puzzle" else "Skip") }
            }
        }
    }
}

@Composable
private fun GameModePage(onBack: () -> Unit, onStart: (Boolean, Int) -> Unit) {
    var elo by rememberSaveable { mutableStateOf(900f) }
    Scaffold(containerColor = Night) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 22.dp, vertical = 18.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            Text("♛", color = Cyan, fontSize = 62.sp)
            Text("Choose your match", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold)
            Text("Set the opponent strength with a rating slider.", color = Soft, fontSize = 12.sp, textAlign = TextAlign.Center)
            Spacer(Modifier.height(24.dp))
            Card(modifier = Modifier.fillMaxWidth().clickable { onStart(false, 900) }, colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.padding(18.dp)) { Text("♟  LOCAL TWO PLAYERS", color = Cyan, fontWeight = FontWeight.Bold); Text("Play together on the same device.", color = Soft, fontSize = 12.sp) }
            }
            Spacer(Modifier.height(12.dp))
            Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("⚔  PLAY AGAINST CROWNFALL", color = Cyan, fontWeight = FontWeight.Bold)
                    Text("Choose the opponent approximate playing strength.", color = Soft, fontSize = 12.sp)
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(elo.toInt().toString(), color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Black)
                        Text(" ELO", color = Cyan, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 5.dp))
                        Spacer(Modifier.weight(1f))
                        Text(when { elo < 500 -> "Beginner"; elo < 1000 -> "Casual"; elo < 1600 -> "Club"; elo < 2200 -> "Expert"; else -> "Master" }, color = Soft, fontSize = 12.sp)
                    }
                    Slider(value = elo, onValueChange = { elo = it }, valueRange = 100f..2500f, steps = 23, colors = SliderDefaults.colors(thumbColor = Cyan, activeTrackColor = Cyan, inactiveTrackColor = Color(0xFF294334)))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text("100", color = Soft, fontSize = 10.sp); Text("2500", color = Soft, fontSize = 10.sp) }
                    Text("Higher rating means stronger play and fewer deliberate mistakes. Actual strength depends on the device and engine.", color = Soft, fontSize = 11.sp)
                    Button(onClick = { onStart(true, elo.toInt()) }, modifier = Modifier.fillMaxWidth()) { Text("Start vs " + elo.toInt() + " ELO") }
                }
            }
            Spacer(Modifier.height(18.dp))
            TextButton(onClick = onBack) { Text("Back", color = Cyan) }
        }
    }
}

@Composable
private fun FeaturePage(page: String, viewModel: GameViewModel, onBack: () -> Unit) {
    val ui by viewModel.state.collectAsStateWithLifecycle()
    val stats = ui.stats
    val clipboard = LocalClipboardManager.current
    Scaffold(containerColor = Night) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(20.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("YOUR CHESS RECORD", color = Cyan, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
            Text("Statistics & history", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MiniStat("PLAYED", stats.played.toString(), Cyan, Modifier.weight(1f))
                MiniStat("WINS", stats.wins.toString(), Sun, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MiniStat("DRAWS", stats.draws.toString(), Violet, Modifier.weight(1f))
                MiniStat("LOSSES", stats.losses.toString(), Coral, Modifier.weight(1f))
            }
            Text("Wins, draws and losses count games against the offline opponent.", color = Soft, fontSize = 10.sp)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("COMPLETED GAMES", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                Text("${ui.history.size} saved", color = Soft, fontSize = 10.sp)
            }
            if (ui.history.isEmpty()) {
                Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp)) {
                    Text("Your completed games will appear here. Open any game to copy its PGN and replay it in a chess program.", color = Soft, modifier = Modifier.padding(16.dp), fontSize = 12.sp)
                }
            } else {
                ui.history.forEach { item ->
                    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(item.result, color = if (item.result == "White won") Cyan else Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Spacer(Modifier.weight(1f))
                                Text(item.date, color = Soft, fontSize = 10.sp)
                            }
                            Text("vs ${item.opponent}" + if (item.opponent == "Crownfall") " · ${item.elo} Elo" else "", color = Soft, fontSize = 11.sp)
                            Text("${item.moves} half-moves", color = Coral, fontSize = 10.sp)
                            OutlinedButton(
                                onClick = { clipboard.setText(AnnotatedString(item.pgn)) },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("COPY PGN") }
                        }
                    }
                }
            }
            OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("Back to home") }
        }
    }
}

private data class AcademyLesson(val title: String, val level: String, val summary: String, val steps: List<String>)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AcademyPage(onBack: () -> Unit) {
    val lessons = listOf(
        AcademyLesson("How every piece moves", "BEGINNER", "Learn the movement rules before playing.", listOf(
            "The pawn moves forward one square, or two from its starting square. It captures diagonally.",
            "The rook moves any number of empty squares horizontally or vertically.",
            "The bishop moves diagonally. The queen combines rook and bishop movement.",
            "The knight moves in an L shape and can jump over pieces. The king moves one square in any direction."
        )),
        AcademyLesson("Check, checkmate and stalemate", "BEGINNER", "Understand the goal and the difference between a win and a draw.", listOf(
            "Check means your king is under attack. You must answer the check immediately.",
            "Checkmate means the king is checked and has no legal escape. The game ends.",
            "Stalemate means the player to move has no legal move but is not in check. It is a draw.",
            "Never leave your own king in check; such a move is illegal."
        )),
        AcademyLesson("Castling and promotion", "BEGINNER", "Use special moves correctly.", listOf(
            "Castling moves the king two squares toward a rook and moves that rook beside the king.",
            "You cannot castle while in check, through an attacked square, or after the king or relevant rook has moved.",
            "When a pawn reaches the last rank it must promote, usually to a queen, but a rook, bishop or knight is also allowed."
        )),
        AcademyLesson("Develop with purpose", "INTERMEDIATE", "Build a useful opening instead of moving the same piece repeatedly.", listOf(
            "Fight for the centre with pawns and pieces.",
            "Develop knights and bishops toward active squares.",
            "Castle early when it is safe and connect your rooks.",
            "Avoid early queen adventures and unnecessary pawn moves."
        )),
        AcademyLesson("Forks, pins and skewers", "INTERMEDIATE", "Find tactics that win material.", listOf(
            "A fork attacks two or more targets at once. Knights are especially good at forking.",
            "A pin attacks a piece that cannot move without exposing a more valuable piece behind it.",
            "A skewer attacks a valuable piece first; when it moves, a piece behind it can be captured.",
            "Before every move, look for checks, captures and threats for both sides."
        )),
        AcademyLesson("Calculate before you capture", "ADVANCED", "Stop hanging pieces and calculate forcing replies.", listOf(
            "List the opponent's checks, captures and direct threats after your candidate move.",
            "Calculate forcing moves first: checks, captures and threats.",
            "Do not count a piece as won until you have checked whether it is defended or tactically protected.",
            "Compare the final positions, not just the first capture."
        ))
    )
    Scaffold(containerColor = Night, topBar = {
        TopAppBar(
            title = { Text("Crownfall Academy", color = Color.White, fontWeight = FontWeight.Bold) },
            navigationIcon = { TextButton(onClick = onBack) { Text("‹ Back", color = Cyan) } }
        )
    }) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("LEARN. PRACTICE. IMPROVE.", color = Cyan, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
            Text("A practical chess course", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
            Text("Six lessons from the rules to tactical calculation. The teaching is original and is not affiliated with any named chess creator.", color = Soft, fontSize = 12.sp)
            lessons.forEachIndexed { index, lesson ->
                var expanded by rememberSaveable(index) { mutableStateOf(false) }
                Card(
                    colors = CardDefaults.cardColors(containerColor = Panel),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().clickable { expanded = !expanded }
                ) {
                    Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("${index + 1}", color = Night, fontWeight = FontWeight.Black, modifier = Modifier.clip(CircleShape).background(Cyan).padding(horizontal = 10.dp, vertical = 5.dp))
                            Column(Modifier.weight(1f).padding(start = 10.dp)) {
                                Text(lesson.title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text(lesson.level, color = Sun, fontWeight = FontWeight.Bold, fontSize = 9.sp)
                            }
                            Text(if (expanded) "−" else "+", color = Cyan, fontSize = 22.sp)
                        }
                        Text(lesson.summary, color = Soft, fontSize = 11.sp)
                        if (expanded) lesson.steps.forEachIndexed { step, text ->
                            Row(verticalAlignment = Alignment.Top) {
                                Text("${step + 1}.", color = Cyan, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                Text(text, color = Color.White, fontSize = 12.sp, modifier = Modifier.padding(start = 8.dp))
                            }
                        }
                    }
                }
            }
            OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("Back to home") }
        }
    }
}
