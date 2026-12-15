package com.chessmaster.ui.game

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chessmaster.ui.theme.BoardPalette
import com.chessmaster.ui.theme.ThemeMode

private val Ink = Color(0xFF101722)
private val Gold = Color(0xFFE5B94F)
private val Muted = Color(0xFF9DA9B8)

@Composable
fun ChessMasterApp(viewModel: GameViewModel) {
    var page by rememberSaveable { mutableStateOf("home") }
    when (page) {
        "game" -> GameScreen(viewModel = viewModel, onBack = { page = "home" })
        "settings" -> SettingsPage(viewModel) { page = "home" }
        "daily", "training", "stats" -> FeaturePage(page) { page = "home" }
        else -> HomePage(
            onPlay = { page = "game" },
            onSettings = { page = "settings" },
            onDaily = { page = "daily" },
            onTraining = { page = "training" },
            onStats = { page = "stats" },
        )
    }
}

@Composable
private fun HomePage(
    onPlay: () -> Unit,
    onSettings: () -> Unit,
    onDaily: () -> Unit,
    onTraining: () -> Unit,
    onStats: () -> Unit,
) {
    Scaffold(containerColor = Ink, bottomBar = {
        Surface(color = Color(0xFF172130), shadowElevation = 12.dp) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                NavItem("⌂", "Home", true) {}
                NavItem("♟", "Play", false, onPlay)
                NavItem("⚙", "Settings", false, onSettings)
            }
        }
    }) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(Gold), contentAlignment = Alignment.Center) {
                    Text("♛", fontSize = 28.sp, color = Ink)
                }
                Column(Modifier.padding(start = 11.dp)) {
                    Text("CHESSMASTER", color = Color.White, fontWeight = FontWeight.Black, letterSpacing = 2.sp, fontSize = 17.sp)
                    Text("THINK. PLAY. MASTER.", color = Gold, fontSize = 10.sp, letterSpacing = 2.sp)
                }
                Spacer(Modifier.weight(1f))
                Surface(color = Color(0xFF243244), shape = CircleShape, modifier = Modifier.clickable(onClick = onSettings)) {
                    Text("⚙", modifier = Modifier.padding(11.dp), color = Color.White, fontSize = 18.sp)
                }
            }

            Card(
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(Modifier.background(Brush.linearGradient(listOf(Color(0xFF263B50), Color(0xFF172331), Color(0xFF59451F)))).padding(22.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("YOUR NEXT MOVE\\nSTARTS HERE.", color = Color.White, fontSize = 27.sp, lineHeight = 32.sp, fontWeight = FontWeight.ExtraBold)
                        Text("Sharpen your mind, one move at a time.", color = Color(0xFFD5DCE5), fontSize = 13.sp)
                        Text("♜   ♞   ♝   ♛   ♚", color = Gold, fontSize = 27.sp, letterSpacing = 4.sp)
                        Button(
                            onClick = onPlay,
                            modifier = Modifier.fillMaxWidth().height(54.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Ink),
                        ) {
                            Text("▶   PLAY", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 2.sp)
                        }
                    }
                }
            }

            Text("YOUR CHESS SPACE", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                HomeTile("◈", "Daily challenge", "A new puzzle every day", Gold, Modifier.weight(1f), onDaily)
                HomeTile("♟", "Training", "Build your skills", Color(0xFF72C6A0), Modifier.weight(1f), onTraining)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                HomeTile("▤", "Statistics", "Track your progress", Color(0xFF8DADEB), Modifier.weight(1f), onStats)
                HomeTile("⚙", "Settings", "Make it yours", Color(0xFFD49CE8), Modifier.weight(1f), onSettings)
            }
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1B2938)), shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("✦", color = Gold, fontSize = 25.sp)
                    Column(Modifier.padding(start = 12.dp)) {
                        Text("OFFLINE BY DESIGN", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text("Play locally. No account. No internet required.", color = Muted, fontSize = 11.sp)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun HomeTile(icon: String, title: String, subtitle: String, accent: Color, modifier: Modifier, onClick: () -> Unit) {
    Card(
        modifier = modifier.height(126.dp).clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1B2938)),
    ) {
        Column(Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Text(icon, color = accent, fontSize = 25.sp)
            Column {
                Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text(subtitle, color = Muted, fontSize = 10.sp)
            }
        }
    }
}

@Composable
private fun NavItem(icon: String, label: String, selected: Boolean, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable(onClick = onClick).padding(horizontal = 12.dp)) {
        Text(icon, color = if (selected) Gold else Muted, fontSize = 20.sp)
        Text(label, color = if (selected) Gold else Muted, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsPage(viewModel: GameViewModel, onBack: () -> Unit) {
    val ui by viewModel.state.collectAsStateWithLifecycle()
    val settings = ui.settings
    Scaffold(containerColor = Ink, topBar = {
        TopAppBar(title = { Text("Settings", color = Color.White, fontWeight = FontWeight.Bold) }, navigationIcon = {
            androidx.compose.material3.TextButton(onClick = onBack) { Text("‹ Back", color = Gold) }
        })
    }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
            SettingsGroup("PREFERENCES") {
                SettingSwitch("Sound effects", "Play a subtle sound after each move", settings.soundEnabled) { enabled ->
                    viewModel.updateSettings { current -> current.copy(soundEnabled = enabled) }
                }
                SettingSwitch("Auto-rotate board", "Turn the board toward the player to move", settings.autoFlip) { enabled ->
                    viewModel.updateSettings { current -> current.copy(autoFlip = enabled) }
                }
            }
            SettingsGroup("APP APPEARANCE") {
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
                Text("ChessMaster • Offline chess", color = Color.White, fontWeight = FontWeight.SemiBold)
                Text("Version 0.2 • Built for focused play.", color = Muted, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun SettingsGroup(title: String, content: @Composable () -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1B2938)), shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(title, color = Gold, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
            content()
        }
    }
}

@Composable
private fun SettingSwitch(title: String, description: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, color = Color.White, fontWeight = FontWeight.SemiBold)
            Text(description, color = Muted, fontSize = 11.sp)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun FeaturePage(page: String, onBack: () -> Unit) {
    val title = when (page) { "daily" -> "Daily challenge"; "training" -> "Training"; else -> "Statistics" }
    val description = when (page) {
        "daily" -> "Daily puzzles are planned for the next update. They are not available in this build yet."
        "training" -> "Guided lessons and skill drills are planned for the next update."
        else -> "Game history and progress tracking are planned for the next update."
    }
    Scaffold(containerColor = Ink) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(24.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            Text("♛", color = Gold, fontSize = 64.sp)
            Text(title, color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
            Text(description, color = Muted, textAlign = TextAlign.Center)
            Spacer(Modifier.height(24.dp))
            OutlinedButton(onClick = onBack) { Text("Back to home") }
        }
    }
}
