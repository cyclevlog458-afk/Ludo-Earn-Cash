package com.example.ui.screens

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.GameMode
import com.example.ui.LudoPlayer
import com.example.ui.LudoToken
import com.example.ui.LudoViewModel
import com.example.ui.LudoGameState
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LudoGameScreen(
    viewModel: LudoViewModel,
    onQuit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val gameState by viewModel.gameState.collectAsState()
    val logsListState = rememberLazyListState()

    var showQuitDialog by remember { mutableStateOf(false) }

    // Scroll game logs to bottom whenever logs list updates
    LaunchedEffect(gameState.logs.size) {
        if (gameState.logs.isNotEmpty()) {
            logsListState.animateScrollToItem(gameState.logs.size - 1)
        }
    }

    // Vibration on critical events (capture, roll a 6, win)
    LaunchedEffect(gameState.logs.size) {
        if (gameState.logs.isNotEmpty()) {
            val lastLog = gameState.logs.last()
            if (lastLog.contains("Capture") || lastLog.contains("won") || lastLog.contains("finished") || lastLog.contains("bonus")) {
                val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                if (vibrator != null && vibrator.hasVibrator()) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        vibrator.vibrate(VibrationEffect.createOneShot(200, VibrationEffect.DEFAULT_AMPLITUDE))
                    } else {
                        vibrator.vibrate(200)
                    }
                }
            }
        }
    }

    val playerColorTheme = mapOf(
        LudoPlayer.RED to Color(0xFFE53935),
        LudoPlayer.GREEN to Color(0xFF43A047),
        LudoPlayer.YELLOW to Color(0xFFFFB300),
        LudoPlayer.BLUE to Color(0xFF1E88E5)
    )

    val gradientBg = Brush.verticalGradient(
        colors = listOf(
            Color(0xFF0F2027),
            Color(0xFF203A43)
        )
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = if (gameState.mode == GameMode.ONLINE_TOURNAMENT) "🏆 CASH TOURNAMENT" else "🎮 PRACTICE MATCH",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp,
                            color = Color(0xFFFFD700)
                        )
                        if (gameState.prizePool > 0) {
                            Text(
                                text = "Win Pool: ₹${String.format("%.2f", gameState.prizePool)}",
                                fontSize = 11.sp,
                                color = Color.White.copy(alpha = 0.7f)
                            )
                        } else {
                            Text(text = "Practice mode (no entry fee)", fontSize = 11.sp, color = Color.White.copy(alpha = 0.5f))
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { showQuitDialog = true }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Quit", tint = Color.White)
                    }
                },
                actions = {
                    Box(
                        modifier = Modifier
                            .padding(end = 12.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(playerColorTheme[gameState.currentTurn]?.copy(alpha = 0.2f) ?: Color.White.copy(alpha = 0.1f))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "TURN: ${gameState.currentTurn.name}",
                            color = playerColorTheme[gameState.currentTurn] ?: Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF0F2027)),
                modifier = Modifier.testTag("game_top_bar")
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(gradientBg)
                .padding(innerPadding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {

                // Responsive Ludo Board Container
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .shadow(12.dp)
                        .background(Color.White)
                        .border(4.dp, Color(0xFF1A1A1A), RoundedCornerShape(16.dp))
                        .testTag("ludo_board")
                ) {
                    val boardWidth = maxWidth
                    val cellSize = boardWidth / 15

                    // Draw static Ludo board grids and quadrants
                    LudoBoardGrid(cellSize = cellSize, playerColorTheme = playerColorTheme, safeZoneIndices = viewModel.safeZoneIndices)

                    // Overlay and cluster tokens
                    val allTokens = mutableListOf<LudoToken>()
                    gameState.tokens.values.forEach { allTokens.addAll(it) }

                    // Group tokens by grid coordinate
                    val tokensGroupedByCoord = allTokens.groupBy { token ->
                        viewModel.getTokenCoordinate(token)
                    }

                    tokensGroupedByCoord.forEach { (coord, tokensInCell) ->
                        val row = coord.first
                        val col = coord.second

                        Box(
                            modifier = Modifier
                                .offset(
                                    x = cellSize * col,
                                    y = cellSize * row
                                )
                                .size(cellSize),
                            contentAlignment = Alignment.Center
                        ) {
                            // If multiple tokens in same cell, draw them smaller and in flow
                            if (tokensInCell.size == 1) {
                                val token = tokensInCell[0]
                                val isMovable = gameState.currentTurn == token.player &&
                                        gameState.hasRolled &&
                                        viewModel.canMoveToken(token, gameState.diceValue ?: 0) &&
                                        !gameState.isGameOver

                                LudoTokenMarker(
                                    token = token,
                                    color = playerColorTheme[token.player] ?: Color.White,
                                    isMovable = isMovable,
                                    onClick = { if (isMovable) viewModel.moveToken(token.id) }
                                )
                            } else {
                                // Draw a mini-grid cluster for multiple tokens
                                val scaleFactor = if (tokensInCell.size > 2) 0.5f else 0.65f
                                FlowRowInCell(tokens = tokensInCell, playerColorTheme = playerColorTheme, viewModel = viewModel, gameState = gameState)
                            }
                        }
                    }
                }

                // Control Center & Interactive Dice panel
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.05f)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1.3f)) {
                            if (gameState.isGameOver) {
                                Text("🏆 Match Finished!", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFFFFD700))
                                Text("Winners: ${gameState.winners.joinToString(", ")}", fontSize = 12.sp, color = Color.White)
                            } else {
                                val turnText = if (gameState.currentTurn == LudoPlayer.RED) "👉 Your Turn!" else "🤖 Computer's Turn"
                                Text(
                                    text = turnText,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = playerColorTheme[gameState.currentTurn] ?: Color.White
                                )

                                val statusMessage = if (gameState.isRolling) {
                                    "Shaking dice..."
                                } else if (!gameState.hasRolled) {
                                    "Tap dice to roll!"
                                } else {
                                    "Move a highlighted token"
                                }
                                Text(
                                    text = statusMessage,
                                    fontSize = 12.sp,
                                    color = Color.White.copy(alpha = 0.6f)
                                )
                            }
                        }

                        // Interactive Dice station
                        DiceStation(
                            gameState = gameState,
                            playerColor = playerColorTheme[gameState.currentTurn] ?: Color.White,
                            onRoll = { viewModel.rollDice() }
                        )
                    }
                }

                // Live Game Logs Console Panel
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.Black.copy(alpha = 0.3f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(90.dp)
                ) {
                    LazyColumn(
                        state = logsListState,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(gameState.logs.size) { index ->
                            val log = gameState.logs[index]
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Info,
                                    contentDescription = null,
                                    tint = Color(0xFFFFD700).copy(alpha = 0.6f),
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = log,
                                    color = if (index == gameState.logs.size - 1) Color.White else Color.White.copy(alpha = 0.5f),
                                    fontSize = 12.sp,
                                    fontWeight = if (index == gameState.logs.size - 1) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }
                }
            }

            // Confirm Quit Dialog
            if (showQuitDialog) {
                AlertDialog(
                    onDismissRequest = { showQuitDialog = false },
                    title = { Text("Quit Match? 🛑", fontWeight = FontWeight.Bold, color = Color.White) },
                    text = {
                        Text(
                            text = "Are you sure you want to quit this active game? If this is a cash match, your entry fee of ₹${gameState.entryFee.toInt()} will not be refunded.",
                            color = Color.White.copy(alpha = 0.8f)
                        )
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                showQuitDialog = false
                                onQuit()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.Red)
                        ) {
                            Text("QUIT MATCH", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showQuitDialog = false }) {
                            Text("CONTINUE PLAYING", color = Color.White.copy(alpha = 0.6f))
                        }
                    },
                    containerColor = Color(0xFF1E3C40),
                    shape = RoundedCornerShape(16.dp)
                )
            }
        }
    }
}

@Composable
fun LudoBoardGrid(
    cellSize: androidx.compose.ui.unit.Dp,
    playerColorTheme: Map<LudoPlayer, Color>,
    safeZoneIndices: Set<Int>
) {
    Box(modifier = Modifier.fillMaxSize()) {
        // Red Yard (Top Left 6x6)
        YardBox(
            modifier = Modifier
                .offset(0.dp, 0.dp)
                .size(cellSize * 6),
            color = playerColorTheme[LudoPlayer.RED] ?: Color.Red,
            label = "RED HOUSE"
        )

        // Green Yard (Top Right 6x6)
        YardBox(
            modifier = Modifier
                .offset(cellSize * 9, 0.dp)
                .size(cellSize * 6),
            color = playerColorTheme[LudoPlayer.GREEN] ?: Color.Green,
            label = "GREEN HOUSE"
        )

        // Blue Yard (Bottom Left 6x6)
        YardBox(
            modifier = Modifier
                .offset(0.dp, cellSize * 9)
                .size(cellSize * 6),
            color = playerColorTheme[LudoPlayer.BLUE] ?: Color.Blue,
            label = "BLUE HOUSE"
        )

        // Yellow Yard (Bottom Right 6x6)
        YardBox(
            modifier = Modifier
                .offset(cellSize * 9, cellSize * 9)
                .size(cellSize * 6),
            color = playerColorTheme[LudoPlayer.YELLOW] ?: Color.Yellow,
            label = "YELLOW HOUSE"
        )

        // Draw individual cells of paths
        for (r in 0..14) {
            for (c in 0..14) {
                // Skip Yard boxes
                if ((r in 0..5 && c in 0..5) ||
                    (r in 0..5 && c in 9..14) ||
                    (r in 9..14 && c in 0..5) ||
                    (r in 9..14 && c in 9..14)
                ) continue

                // Center Home Quadrant (6..8, 6..8)
                if (r in 6..8 && c in 6..8) {
                    Box(
                        modifier = Modifier
                            .offset(cellSize * c, cellSize * r)
                            .size(cellSize)
                            .background(Color(0xFFE0E0E0))
                            .border(0.5.dp, Color(0xFF333333))
                    ) {
                        // Color coordinates of Home triangle
                        val homeColor = if (r == 7 && c == 6) {
                            playerColorTheme[LudoPlayer.RED]
                        } else if (r == 6 && c == 7) {
                            playerColorTheme[LudoPlayer.GREEN]
                        } else if (r == 7 && c == 8) {
                            playerColorTheme[LudoPlayer.YELLOW]
                        } else if (r == 8 && c == 7) {
                            playerColorTheme[LudoPlayer.BLUE]
                        } else {
                            Color(0xFFFFD700) // Golden Center Star
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(2.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(homeColor ?: Color.Gray)
                        )
                    }
                    continue
                }

                // Grid Cells pathing color logic
                var cellBg = Color.White
                var isSafe = false

                // Safe Zones and Special Tracks
                val outerTrackList = listOf(
                    Pair(6, 0), Pair(6, 1), Pair(6, 2), Pair(6, 3), Pair(6, 4), Pair(6, 5),
                    Pair(5, 6), Pair(4, 6), Pair(3, 6), Pair(2, 6), Pair(1, 6), Pair(0, 6),
                    Pair(0, 7),
                    Pair(0, 8), Pair(1, 8), Pair(2, 8), Pair(3, 8), Pair(4, 8), Pair(5, 8),
                    Pair(6, 9), Pair(6, 10), Pair(6, 11), Pair(6, 12), Pair(6, 13), Pair(6, 14),
                    Pair(7, 14),
                    Pair(8, 14), Pair(8, 13), Pair(8, 12), Pair(8, 11), Pair(8, 10), Pair(8, 9),
                    Pair(9, 8), Pair(10, 8), Pair(11, 8), Pair(12, 8), Pair(13, 8), Pair(14, 8),
                    Pair(14, 7),
                    Pair(14, 6), Pair(13, 6), Pair(12, 6), Pair(11, 6), Pair(10, 6), Pair(9, 6),
                    Pair(8, 5), Pair(8, 4), Pair(8, 3), Pair(8, 2), Pair(8, 1), Pair(8, 0),
                    Pair(7, 0)
                )

                val idx = outerTrackList.indexOf(Pair(r, c))
                if (idx != -1) {
                    if (safeZoneIndices.contains(idx)) {
                        isSafe = true
                    }
                    // Color the exact launching cells of players
                    cellBg = when (idx) {
                        1 -> playerColorTheme[LudoPlayer.RED]?.copy(alpha = 0.3f) ?: Color.White // RED Start (6,1)
                        14 -> playerColorTheme[LudoPlayer.GREEN]?.copy(alpha = 0.3f) ?: Color.White // GREEN Start (1,8)
                        27 -> playerColorTheme[LudoPlayer.YELLOW]?.copy(alpha = 0.3f) ?: Color.White // YELLOW Start (8,13)
                        40 -> playerColorTheme[LudoPlayer.BLUE]?.copy(alpha = 0.3f) ?: Color.White // BLUE Start (13,6)
                        else -> Color.White
                    }
                }

                // Home stretches
                if (r == 7 && c in 1..5) cellBg = playerColorTheme[LudoPlayer.RED] ?: Color.Red
                if (c == 7 && r in 1..5) cellBg = playerColorTheme[LudoPlayer.GREEN] ?: Color.Green
                if (r == 7 && c in 9..13) cellBg = playerColorTheme[LudoPlayer.YELLOW] ?: Color.Yellow
                if (c == 7 && r in 9..13) cellBg = playerColorTheme[LudoPlayer.BLUE] ?: Color.Blue

                Box(
                    modifier = Modifier
                        .offset(cellSize * c, cellSize * r)
                        .size(cellSize)
                        .background(cellBg)
                        .border(0.5.dp, Color(0xFFCCCCCC)),
                    contentAlignment = Alignment.Center
                ) {
                    if (isSafe) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = "Safe Zone Star",
                            tint = Color(0xFFFFD700),
                            modifier = Modifier.size(cellSize * 0.7f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun YardBox(
    modifier: Modifier = Modifier,
    color: Color,
    label: String
) {
    Box(
        modifier = modifier
            .background(color.copy(alpha = 0.15f))
            .border(2.dp, color),
        contentAlignment = Alignment.Center
    ) {
        // Inner white card to hold tokens
        Box(
            modifier = Modifier
                .fillMaxSize(0.7f)
                .clip(RoundedCornerShape(8.dp))
                .background(Color.White)
                .border(1.dp, color.copy(alpha = 0.5f)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                fontSize = 10.sp,
                color = color,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun LudoTokenMarker(
    token: LudoToken,
    color: Color,
    isMovable: Boolean,
    onClick: () -> Unit
) {
    // Pulsate animation if movable
    val infiniteTransition = rememberInfiniteTransition(label = "pulsar")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    Box(
        modifier = Modifier
            .size(24.dp)
            .scale(if (isMovable) pulseScale else 1f)
            .shadow(if (isMovable) 6.dp else 2.dp, CircleShape)
            .clip(CircleShape)
            .background(if (isMovable) Color(0xFFFFD700) else Color.White)
            .clickable(enabled = isMovable, onClick = onClick)
            .padding(2.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(color)
                .border(1.5.dp, Color.White, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            // Little inside dot
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(Color.White)
            )
        }
    }
}

@Composable
fun FlowRowInCell(
    tokens: List<LudoToken>,
    playerColorTheme: Map<LudoPlayer, Color>,
    viewModel: LudoViewModel,
    gameState: LudoGameState
) {
    // If multiple tokens are inside the same cell, group them nicely in a row/column flow
    Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        tokens.forEach { token ->
            val color = playerColorTheme[token.player] ?: Color.White
            val isMovable = gameState.currentTurn == token.player &&
                    gameState.hasRolled &&
                    viewModel.canMoveToken(token, gameState.diceValue ?: 0) &&
                    !gameState.isGameOver

            Box(
                modifier = Modifier
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .border(0.5.dp, Color.Gray, CircleShape)
                    .clickable(enabled = isMovable) { if (isMovable) viewModel.moveToken(token.id) }
                    .padding(1.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(color)
                )
            }
        }
    }
}

@Composable
fun DiceStation(
    gameState: LudoGameState,
    playerColor: Color,
    onRoll: () -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    val infiniteTransition = rememberInfiniteTransition(label = "shake")

    // Shake rotation animation during active roll state
    val shakeRotation by infiniteTransition.animateFloat(
        initialValue = -15f,
        targetValue = 15f,
        animationSpec = infiniteRepeatable(
            animation = tween(100, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "rotation"
    )

    val canRoll = !gameState.hasRolled && !gameState.isRolling && !gameState.isGameOver && gameState.currentTurn == LudoPlayer.RED

    Box(
        modifier = Modifier
            .clickable(enabled = canRoll, onClick = onRoll)
            .scale(if (canRoll) 1.05f else 1f)
            .shadow(4.dp, RoundedCornerShape(12.dp))
            .clip(RoundedCornerShape(12.dp))
            .background(playerColor)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Animated Die Image/Icon
            Box(
                modifier = Modifier
                    .scale(if (gameState.isRolling) 1.2f else 1f)
                    .background(Color.Transparent)
            ) {
                Icon(
                    imageVector = Icons.Default.Casino,
                    contentDescription = "Ludo Dice",
                    tint = Color.White,
                    modifier = Modifier
                        .size(32.dp)
                        .testTag("dice_roll_trigger")
                )
            }

            // Dice value output text
            Text(
                text = if (gameState.isRolling) {
                    "..."
                } else if (gameState.diceValue == null) {
                    "ROLL"
                } else {
                    "${gameState.diceValue}"
                },
                color = Color.White,
                fontWeight = FontWeight.Black,
                fontSize = 18.sp,
                letterSpacing = 1.sp
            )
        }
    }
}
