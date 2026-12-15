package com.chessmaster.ui.game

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chessmaster.ui.theme.BoardPalette
import com.chessmaster.ui.theme.ThemeMode
import kotlinx.coroutines.delay

private val Night = Color(0xFF10182B)
private val Panel = Color(0xFF1B2943)
private val Cyan = Color(0xFF39D6C5)
private val Coral = Color(0xFFFF786B)
private val Violet = Color(0xFF9A83FF)
private val Sun = Color(0xFFFFC857)
private val Soft = Color(0xFFB7C4D9)

@Composable
fun ChessMasterApp(viewModel: GameViewModel) {
    var intro by rememberSaveable { mutableStateOf(true) }
    var page by rememberSaveable { mutableStateOf("home") }
    LaunchedEffect(Unit) { delay(2450); intro = false }
    if (intro) {
        CrownfallIntro()
    } else {
        when (page) {
            "game" -> GameScreen(viewModel = viewModel, onBack = { page = "home" })
            "settings" -> SettingsPage(viewModel) { page = "home" }
            "mode" -> GameModePage(onBack = { page = "home" }) { againstAi, difficulty -> viewModel.startNewGame(againstAi, difficulty); page = "game" }
            "daily" -> PuzzlePage(viewModel, training = false) { page = "home" }
            "training" -> PuzzlePage(viewModel, training = true) { page = "home" }
            "stats" -> FeaturePage(page, viewModel) { page = "home" }
            else -> HomePage(
                viewModel = viewModel,
                onPlay = { page = "mode" },
                onSettings = { page = "settings" },
                onDaily = { page = "daily" },
                onTraining = { page = "training" },
                onStats = { page = "stats" },
            )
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
    LaunchedEffect(Unit) {
        delay(120)
        landed = true
        delay(460)
        crownY.animateTo(104f, spring(dampingRatio = 0.42f, stiffness = 150f))
        crownRotation.animateTo(18f, spring(dampingRatio = 0.45f))
        delay(1500)
    }
    Box(
        Modifier.fillMaxSize().background(
            Brush.linearGradient(listOf(Color(0xFF172C52), Color(0xFF4C3D91), Color(0xFF087F83), Color(0xFFFF826D)))
        ),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.height(190.dp).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text("♛", modifier = Modifier.offset(y = queenY).scale(queenScale), color = Color(0xFFFFE7A6), fontSize = 112.sp)
                Text("👑", modifier = Modifier.offset(x = 47.dp, y = crownY.value.dp).graphicsLayer(rotationZ = crownRotation.value).scale(0.9f), fontSize = 35.sp)
                Text("✦", modifier = Modifier.offset(x = (-86).dp, y = (-28).dp), color = Cyan, fontSize = 26.sp)
                Text("✧", modifier = Modifier.offset(x = 92.dp, y = 22.dp), color = Sun, fontSize = 30.sp)
            }
            Spacer(Modifier.height(10.dp))
            Text("CROWNFALL", color = Color.White, fontSize = 31.sp, fontWeight = FontWeight.Black, letterSpacing = 5.sp)
            Text("THINK BEYOND THE BOARD", color = Color(0xFFE4F4F5), fontSize = 10.sp, letterSpacing = 3.sp)
        }
        Text("♟   ♞   ♝   ♜", modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 38.dp), color = Color.White.copy(alpha = 0.55f), fontSize = 24.sp, letterSpacing = 8.sp)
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
) {
    val ui by viewModel.state.collectAsStateWithLifecycle()
    Scaffold(
        containerColor = Night,
        bottomBar = {
            Surface(color = Color(0xFF18243B), shadowElevation = 10.dp) {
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
                Box(Modifier.size(48.dp).clip(CircleShape).background(Brush.linearGradient(listOf(Cyan, Violet, Coral))), contentAlignment = Alignment.Center) {
                    Text("♛", color = Night, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                }
                Column(Modifier.padding(start = 12.dp)) {
                    Text("CROWNFALL", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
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
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF173C48)), shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("✦", color = Sun, fontSize = 25.sp)
                    Column(Modifier.padding(start = 12.dp)) {
                        Text("YOUR GAMES STAY YOURS", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Text("No account. No ads. No internet needed to play locally.", color = Color(0xFFB8D8D8), fontSize = 10.sp)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun MiniStat(label: String, value: String, accent: Color, modifier: Modifier) {
    Column(modifier.clip(RoundedCornerShape(12.dp)).background(Color(0xFF253653)).padding(10.dp)) {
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

private data class CrownPuzzle(val fen: String, val solution: String, val title: String, val hint: String)

private val crownPuzzles = listOf(
    CrownPuzzle("7k/8/5KQ1/8/8/8/8/8 w - - 0 1", "g6g7", "Queen's final touch", "Use the queen with the king protecting its landing square."),
    CrownPuzzle("k7/8/1QK5/8/8/8/8/8 w - - 0 1", "b6b7", "Mirror mate", "The enemy king is trapped in the corner. Cover its last escape squares."),
    CrownPuzzle("8/8/8/8/8/5KQ1/8/7k w - - 0 1", "g3g2", "A quiet corner", "Your king supports the queen's checking square."),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PuzzlePage(viewModel: GameViewModel, training: Boolean, onBack: () -> Unit) {
    val ui by viewModel.state.collectAsStateWithLifecycle()
    val dayIndex = if (training) 1 else java.time.LocalDate.now().dayOfYear % crownPuzzles.size
    var puzzleIndex by rememberSaveable(training) { mutableStateOf(dayIndex) }
    val puzzle = crownPuzzles[puzzleIndex % crownPuzzles.size]
    var game by remember(puzzleIndex) { mutableStateOf(com.chessmaster.core.ChessGame.fromFen(puzzle.fen)) }
    var selected by remember(puzzleIndex) { mutableStateOf<Int?>(null) }
    var targets by remember(puzzleIndex) { mutableStateOf(emptyList<com.chessmaster.core.Move>()) }
    var solved by remember(puzzleIndex) { mutableStateOf(false) }
    var showHint by remember(puzzleIndex) { mutableStateOf(false) }
    var feedback by remember(puzzleIndex) { mutableStateOf("Find the checkmate in one move.") }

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
                Text("MATE IN 1", color = Coral, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
            Text(puzzle.title, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
            Text("White to move · Find checkmate.", color = Soft, fontSize = 12.sp)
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
                                feedback = "Correct! Checkmate. Puzzle solved."
                            } else {
                                selected = null
                                targets = emptyList()
                                feedback = "Not this move. Look for the king's escape squares."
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
                    puzzleIndex = (puzzleIndex + 1) % crownPuzzles.size
                }, modifier = Modifier.weight(1f)) { Text(if (solved) "Next puzzle" else "Skip") }
            }
        }
    }
}

@Composable
private fun GameModePage(onBack: () -> Unit, onStart: (Boolean, Int) -> Unit) {
    var difficulty by rememberSaveable { mutableStateOf(2) }
    Scaffold(containerColor = Night) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(22.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            Text("♛", color = Sun, fontSize = 62.sp)
            Text("Choose your match", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold)
            Text("Pick how you want to play.", color = Soft, fontSize = 12.sp)
            Spacer(Modifier.height(24.dp))
            Card(modifier = Modifier.fillMaxWidth().clickable { onStart(false, difficulty) }, colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.padding(18.dp)) {
                    Text("♟  LOCAL TWO PLAYERS", color = Cyan, fontWeight = FontWeight.Bold)
                    Text("Play together on the same device.", color = Soft, fontSize = 12.sp)
                }
            }
            Spacer(Modifier.height(12.dp))
            Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("⚔  PLAY AGAINST CROWNFALL", color = Coral, fontWeight = FontWeight.Bold)
                    Text("Offline computer opponent. Choose its strength:", color = Soft, fontSize = 12.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        listOf(1 to "Easy", 2 to "Medium", 3 to "Hard").forEach { (level, label) ->
                            FilterChip(selected = difficulty == level, onClick = { difficulty = level }, label = { Text(label) })
                        }
                    }
                    Button(onClick = { onStart(true, difficulty) }, modifier = Modifier.fillMaxWidth()) { Text("Start vs computer") }
                }
            }
            Spacer(Modifier.height(18.dp))
            TextButton(onClick = onBack) { Text("Back", color = Cyan) }
        }
    }
}

@Composable
private fun FeaturePage(page: String, viewModel: GameViewModel, onBack: () -> Unit) {
    val title = when (page) { "daily" -> "Daily puzzle"; "training" -> "Training"; else -> "Statistics" }
    val stats = viewModel.state.collectAsStateWithLifecycle().value.stats
    val description = when (page) {
        "daily" -> "Daily puzzles are still being built. Puzzle positions and answer checking are not included in this release."
        "training" -> "Training lessons and tactical drills are still being built."
        else -> "Your completed match record on this device."
    }
    Scaffold(containerColor = Night) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(24.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            Text("♛", color = Sun, fontSize = 64.sp)
            Text(title, color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
            Text(description, color = Soft, textAlign = TextAlign.Center)
            if (page == "stats") {
                Spacer(Modifier.height(20.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MiniStat("PLAYED", stats.played.toString(), Cyan, Modifier.weight(1f))
                    MiniStat("WINS", stats.wins.toString(), Sun, Modifier.weight(1f))
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MiniStat("DRAWS", stats.draws.toString(), Violet, Modifier.weight(1f))
                    MiniStat("LOSSES", stats.losses.toString(), Coral, Modifier.weight(1f))
                }
                Text("Wins, draws and losses count games against the offline opponent.", color = Soft, fontSize = 10.sp, textAlign = TextAlign.Center)
            }
            Spacer(Modifier.height(24.dp))
            OutlinedButton(onClick = onBack) { Text("Back to home") }
        }
    }
}
