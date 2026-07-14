package com.example.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlin.random.Random

enum class LudoPlayer { RED, GREEN, YELLOW, BLUE }
enum class GameMode { VS_COMPUTER, PASS_AND_PLAY, ONLINE_TOURNAMENT }

data class LudoToken(
    val id: Int,
    val player: LudoPlayer,
    val position: Int = -1 // -1 is Base, 0..55 is path step, 56 is finished (Home)
)

data class LudoGameState(
    val mode: GameMode = GameMode.VS_COMPUTER,
    val activePlayers: List<LudoPlayer> = listOf(LudoPlayer.RED, LudoPlayer.GREEN),
    val tokens: Map<LudoPlayer, List<LudoToken>> = LudoPlayer.values().associateWith { player ->
        List(4) { id -> LudoToken(id, player) }
    },
    val currentTurn: LudoPlayer = LudoPlayer.RED,
    val diceValue: Int? = null,
    val hasRolled: Boolean = false,
    val selectedTokenId: Int? = null,
    val isGameOver: Boolean = false,
    val winners: List<LudoPlayer> = emptyList(),
    val logs: List<String> = listOf("Welcome to Ludo Earn Cash! Roll the dice to start."),
    val isRolling: Boolean = false,
    val entryFee: Double = 0.0,
    val prizePool: Double = 0.0
)

class LudoViewModel(application: Application) : AndroidViewModel(application) {

    private val db = LudoDatabase.getDatabase(application)
    private val repository = LudoRepository(db.ludoDao())

    // Auth States
    private val _currentUser = MutableStateFlow<User?>(null)
    val currentUser: StateFlow<User?> = _currentUser.asStateFlow()

    private val _authState = MutableStateFlow<Result<User>?>(null)
    val authState: StateFlow<Result<User>?> = _authState.asStateFlow()

    // Transaction & Referrals
    val transactions: Flow<List<LudoTransaction>> = _currentUser.flatMapLatest { user ->
        if (user != null) repository.getTransactions(user.id) else flowOf(emptyList())
    }

    val referralCount: Flow<Int> = _currentUser.flatMapLatest { user ->
        if (user != null) repository.getReferralCount(user.referralCode) else flowOf(0)
    }

    // Active Ludo Game State
    private val _gameState = MutableStateFlow(LudoGameState())
    val gameState: StateFlow<LudoGameState> = _gameState.asStateFlow()

    // Base coordinate list for 52 outer cells
    val outerTrack = listOf(
        Pair(6, 0), Pair(6, 1), Pair(6, 2), Pair(6, 3), Pair(6, 4), Pair(6, 5), // 0..5
        Pair(5, 6), Pair(4, 6), Pair(3, 6), Pair(2, 6), Pair(1, 6), Pair(0, 6), // 6..11
        Pair(0, 7), // 12
        Pair(0, 8), Pair(1, 8), Pair(2, 8), Pair(3, 8), Pair(4, 8), Pair(5, 8), // 13..18
        Pair(6, 9), Pair(6, 10), Pair(6, 11), Pair(6, 12), Pair(6, 13), Pair(6, 14), // 19..24
        Pair(7, 14), // 25
        Pair(8, 14), Pair(8, 13), Pair(8, 12), Pair(8, 11), Pair(8, 10), Pair(8, 9), // 26..31
        Pair(9, 8), Pair(10, 8), Pair(11, 8), Pair(12, 8), Pair(13, 8), Pair(14, 8), // 32..37
        Pair(14, 7), // 38
        Pair(14, 6), Pair(13, 6), Pair(12, 6), Pair(11, 6), Pair(10, 6), Pair(9, 6), // 39..44
        Pair(8, 5), Pair(8, 4), Pair(8, 3), Pair(8, 2), Pair(8, 1), Pair(8, 0), // 45..50
        Pair(7, 0) // 51
    )

    // Star Safe zones (indices on outerTrack)
    val safeZoneIndices = setOf(1, 8, 14, 22, 27, 34, 40, 47)

    // Precalculate paths for each player
    private val paths = LudoPlayer.values().associateWith { getPlayerPath(it) }

    init {
        // Auto-check if there's any existing user. If not, we can let them register.
        viewModelScope.launch {
            // For convenience, listen to active user balance updates
            _currentUser.filterNotNull().collect { user ->
                db.ludoDao().getUserById(user.id).collect { updated ->
                    if (updated != null) {
                        _currentUser.value = updated
                    }
                }
            }
        }
    }

    // AUTH ACTIONS
    fun login(mobile: String, pass: String, onComplete: (Boolean) -> Unit) {
        viewModelScope.launch {
            val res = repository.loginUser(mobile, pass)
            _authState.value = res
            if (res.isSuccess) {
                _currentUser.value = res.getOrNull()
                onComplete(true)
            } else {
                onComplete(false)
            }
        }
    }

    fun register(name: String, mobile: String, pass: String, refCode: String?, onComplete: (Boolean) -> Unit) {
        viewModelScope.launch {
            val res = repository.registerUser(name, mobile, pass, refCode)
            _authState.value = res
            if (res.isSuccess) {
                _currentUser.value = res.getOrNull()
                onComplete(true)
            } else {
                onComplete(false)
            }
        }
    }

    fun logout() {
        _currentUser.value = null
        _authState.value = null
    }

    // WALLET ACTIONS
    fun addDeposit(amount: Double) {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            repository.addMoney(user.id, amount)
        }
    }

    fun withdraw(amount: Double, upiId: String, onResult: (Result<Boolean>) -> Unit) {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            val res = repository.withdrawMoney(user.id, amount, upiId)
            onResult(res)
        }
    }

    // LUDO GAME ACTIONS

    fun setupNewGame(mode: GameMode, playersCount: Int, entryFee: Double = 0.0) {
        viewModelScope.launch {
            val active = when (playersCount) {
                2 -> listOf(LudoPlayer.RED, LudoPlayer.GREEN)
                3 -> listOf(LudoPlayer.RED, LudoPlayer.GREEN, LudoPlayer.YELLOW)
                else -> listOf(LudoPlayer.RED, LudoPlayer.GREEN, LudoPlayer.YELLOW, LudoPlayer.BLUE)
            }

            // Deduct entry fee if Online Cash Tournament
            if (mode == GameMode.ONLINE_TOURNAMENT && entryFee > 0) {
                val user = _currentUser.value
                if (user == null || user.walletBalance < entryFee) {
                    addLog("Insufficient Balance to join this ₹$entryFee Cash Tournament!")
                    return@launch
                }
                val deducted = repository.deductEntryFee(user.id, entryFee, "₹$entryFee Cash Match")
                if (!deducted) {
                    addLog("Wallet deduction failed.")
                    return@launch
                }
            }

            val prize = if (entryFee > 0) {
                // Cash Prize Formula: entry fee * players count * 0.9 (platform takes 10% fee)
                entryFee * playersCount * 0.9
            } else {
                0.0
            }

            _gameState.value = LudoGameState(
                mode = mode,
                activePlayers = active,
                tokens = LudoPlayer.values().associateWith { p ->
                    List(4) { id -> LudoToken(id, p) }
                },
                currentTurn = LudoPlayer.RED,
                diceValue = null,
                hasRolled = false,
                isGameOver = false,
                winners = emptyList(),
                entryFee = entryFee,
                prizePool = prize,
                logs = listOf("New Ludo Match started! ${mode.name} mode. ${if (entryFee > 0) "Prize Pool: ₹$prize" else "Practice Match"}")
            )

            // If computer turn starts, trigger AI
            checkAndTriggerComputerTurn()
        }
    }

    fun rollDice() {
        val state = _gameState.value
        if (state.hasRolled || state.isRolling || state.isGameOver) return

        viewModelScope.launch {
            _gameState.update { it.copy(isRolling = true) }
            // Simulated Dice Shake
            delay(600)
            val rolledValue = Random.nextInt(1, 7)
            _gameState.update {
                it.copy(
                    diceValue = rolledValue,
                    hasRolled = true,
                    isRolling = false,
                    logs = it.logs + "${it.currentTurn} rolled a $rolledValue!"
                )
            }

            val movable = getMovableTokens(state.currentTurn, rolledValue)
            if (movable.isEmpty()) {
                addLog("No possible moves for ${state.currentTurn}. Skipping turn.")
                delay(1200)
                passTurn()
            } else {
                // If Computer Turn, make AI move automatically after delay
                if (isComputer(state.currentTurn)) {
                    delay(1000)
                    makeComputerMove(movable, rolledValue)
                }
            }
        }
    }

    fun moveToken(tokenId: Int) {
        val state = _gameState.value
        val rolled = state.diceValue ?: return
        if (!state.hasRolled || state.isGameOver) return

        val tokensList = state.tokens[state.currentTurn] ?: return
        val token = tokensList.find { it.id == tokenId } ?: return

        if (!canMoveToken(token, rolled)) return

        viewModelScope.launch {
            // Animate movement step-by-step
            var currentPos = token.position
            val stepsToTake = if (currentPos == -1) 1 else rolled
            val targetPos = if (currentPos == -1) 0 else currentPos + rolled

            val updatedTokens = state.tokens.toMutableMap()

            if (currentPos == -1) {
                // Move out of Base to path index 0
                val newList = tokensList.map { if (it.id == tokenId) it.copy(position = 0) else it }
                updatedTokens[state.currentTurn] = newList
                _gameState.update { it.copy(tokens = updatedTokens) }
                addLog("${state.currentTurn} released Token ${tokenId + 1} from Yard!")
                delay(200)
            } else {
                // Move step-by-step
                for (step in 1..stepsToTake) {
                    currentPos++
                    val newList = tokensList.map { if (it.id == tokenId) it.copy(position = currentPos) else it }
                    updatedTokens[state.currentTurn] = newList
                    _gameState.update { it.copy(tokens = updatedTokens) }
                    delay(150) // Beautiful step animation delay!
                }
                addLog("${state.currentTurn} moved Token ${tokenId + 1} to space $targetPos.")
            }

            // Handle captures and home entries
            val finalPos = targetPos
            val capturedOpponent = checkCaptures(state.currentTurn, finalPos)
            val reachedHome = finalPos == 56

            // Check if player has won
            val hasAllFinished = updatedTokens[state.currentTurn]?.all { it.position == 56 } ?: false

            if (hasAllFinished && !state.winners.contains(state.currentTurn)) {
                val newWinners = state.winners + state.currentTurn
                val isEnded = newWinners.size >= state.activePlayers.size - 1 || state.mode == GameMode.VS_COMPUTER || state.mode == GameMode.ONLINE_TOURNAMENT

                _gameState.update {
                    it.copy(
                        winners = newWinners,
                        isGameOver = isEnded,
                        logs = it.logs + "${state.currentTurn} has finished all tokens! 🎉"
                    )
                }

                if (state.currentTurn == LudoPlayer.RED && state.mode == GameMode.ONLINE_TOURNAMENT && state.prizePool > 0) {
                    // Credit earnings!
                    _currentUser.value?.let { user ->
                        repository.creditWinnings(user.id, state.prizePool, "Ludo ₹${state.entryFee} Match Victory")
                        addLog("Congratulations! ₹${state.prizePool} credited to your cash wallet!")
                    }
                }
            }

            if (_gameState.value.isGameOver) {
                addLog("Game Over! Winners: ${_gameState.value.winners.joinToString(", ")}")
                return@launch
            }

            // Standard Ludo rules: If rolled a 6, captured an opponent, or reached home, player gets another turn!
            val gotBonus = rolled == 6 || capturedOpponent || reachedHome
            if (gotBonus) {
                addLog("${state.currentTurn} earns a bonus turn!")
                resetRoll()
                if (isComputer(state.currentTurn)) {
                    delay(1000)
                    rollDice()
                }
            } else {
                passTurn()
            }
        }
    }

    private fun checkCaptures(player: LudoPlayer, finalPos: Int): Boolean {
        if (finalPos == -1 || finalPos >= 51) return false // Cannot capture in Base or Home Stretch

        val myPath = paths[player] ?: return false
        val finalCoord = myPath.getOrNull(finalPos) ?: return false

        // Check if finalCoord is a safe zone
        val globalTrackIndex = outerTrack.indexOf(finalCoord)
        if (globalTrackIndex != -1 && safeZoneIndices.contains(globalTrackIndex)) {
            return false // Safe Zone!
        }

        var captured = false
        val currentTokens = _gameState.value.tokens.toMutableMap()

        _gameState.value.activePlayers.forEach { opponent ->
            if (opponent != player) {
                val opponentPath = paths[opponent] ?: return@forEach
                val opponentTokens = currentTokens[opponent] ?: return@forEach

                val updatedOpponentList = opponentTokens.map { token ->
                    if (token.position in 0..50) {
                        val oppCoord = opponentPath.getOrNull(token.position)
                        if (oppCoord == finalCoord) {
                            captured = true
                            addLog("⚔️ Capture! ${player.name} cut ${opponent.name}'s token!")
                            token.copy(position = -1) // Send back to base!
                        } else {
                            token
                        }
                    } else {
                        token
                    }
                }
                currentTokens[opponent] = updatedOpponentList
            }
        }

        if (captured) {
            _gameState.update { it.copy(tokens = currentTokens) }
        }
        return captured
    }

    private suspend fun passTurn() {
        val state = _gameState.value
        if (state.isGameOver) return

        val active = state.activePlayers
        val nextIdx = (active.indexOf(state.currentTurn) + 1) % active.size
        val nextTurn = active[nextIdx]

        _gameState.update {
            it.copy(
                currentTurn = nextTurn,
                diceValue = null,
                hasRolled = false,
                selectedTokenId = null
            )
        }

        checkAndTriggerComputerTurn()
    }

    private suspend fun checkAndTriggerComputerTurn() {
        val state = _gameState.value
        if (state.isGameOver) return

        if (isComputer(state.currentTurn)) {
            delay(1000)
            rollDice()
        }
    }

    private fun isComputer(player: LudoPlayer): Boolean {
        if (player == LudoPlayer.RED) return false // User is RED
        val mode = _gameState.value.mode
        return mode == GameMode.VS_COMPUTER || mode == GameMode.ONLINE_TOURNAMENT
    }

    private suspend fun makeComputerMove(movable: List<LudoToken>, rolled: Int) {
        if (movable.isEmpty()) return

        // Simple computer intelligence:
        // 1. Prefer token that can perform capture
        // 2. Prefer token that can reach Home
        // 3. Prefer token that is locked in base (to unlock it)
        // 4. Prefer token that is furthest on path
        val selected = movable.find { token ->
            val nextPos = if (token.position == -1) 0 else token.position + rolled
            val path = paths[token.player] ?: return@find false
            val coord = path.getOrNull(nextPos) ?: return@find false
            // Check capture
            var canCap = false
            _gameState.value.activePlayers.forEach { opponent ->
                if (opponent != token.player) {
                    val oppPath = paths[opponent] ?: return@forEach
                    val oppTokens = _gameState.value.tokens[opponent] ?: return@forEach
                    oppTokens.forEach { oppToken ->
                        if (oppToken.position in 0..50) {
                            val oppCoord = oppPath.getOrNull(oppToken.position)
                            if (oppCoord == coord && !safeZoneIndices.contains(outerTrack.indexOf(coord))) {
                                canCap = true
                            }
                        }
                    }
                }
            }
            canCap
        } ?: movable.find { it.position + rolled == 56 } // Can enter home
          ?: movable.find { it.position == -1 && rolled == 6 } // Can unlock
          ?: movable.maxByOrNull { it.position } // Furthest along

        if (selected != null) {
            delay(1000)
            moveToken(selected.id)
        }
    }

    private fun resetRoll() {
        _gameState.update {
            it.copy(
                diceValue = null,
                hasRolled = false,
                selectedTokenId = null
            )
        }
    }

    private fun addLog(log: String) {
        _gameState.update { it.copy(logs = it.logs + log) }
    }

    // Helper rules
    fun canMoveToken(token: LudoToken, rolled: Int): Boolean {
        if (token.position == -1) {
            return rolled == 6 // Requires 6 to enter track
        }
        if (token.position == 56) return false // Already home
        return token.position + rolled <= 56 // Cannot overshoot Home
    }

    fun getMovableTokens(player: LudoPlayer, rolled: Int): List<LudoToken> {
        val tokensList = _gameState.value.tokens[player] ?: return emptyList()
        return tokensList.filter { canMoveToken(it, rolled) }
    }

    // Helpers to get path coordinates
    private fun getPlayerPath(color: LudoPlayer): List<Pair<Int, Int>> {
        val startIndex = when (color) {
            LudoPlayer.RED -> 1
            LudoPlayer.GREEN -> 14
            LudoPlayer.YELLOW -> 27
            LudoPlayer.BLUE -> 40
        }
        val path = mutableListOf<Pair<Int, Int>>()
        for (i in 0 until 51) {
            val idx = (startIndex + i) % 52
            path.add(outerTrack[idx])
        }
        val homeStretch = when (color) {
            LudoPlayer.RED -> listOf(Pair(7, 1), Pair(7, 2), Pair(7, 3), Pair(7, 4), Pair(7, 5), Pair(7, 6))
            LudoPlayer.GREEN -> listOf(Pair(1, 7), Pair(2, 7), Pair(3, 7), Pair(4, 7), Pair(5, 7), Pair(6, 7))
            LudoPlayer.YELLOW -> listOf(Pair(7, 13), Pair(7, 12), Pair(7, 11), Pair(7, 10), Pair(7, 9), Pair(7, 8))
            LudoPlayer.BLUE -> listOf(Pair(13, 7), Pair(12, 7), Pair(11, 7), Pair(10, 7), Pair(9, 7), Pair(8, 7))
        }
        path.addAll(homeStretch)
        return path
    }

    // Helper: Map token state to board coordinate for rendering
    fun getTokenCoordinate(token: LudoToken): Pair<Int, Int> {
        if (token.position == -1) {
            // Base coords
            return when (token.player) {
                LudoPlayer.RED -> when (token.id) {
                    0 -> Pair(2, 2)
                    1 -> Pair(2, 3)
                    2 -> Pair(3, 2)
                    else -> Pair(3, 3)
                }
                LudoPlayer.GREEN -> when (token.id) {
                    0 -> Pair(2, 11)
                    1 -> Pair(2, 12)
                    2 -> Pair(3, 11)
                    else -> Pair(3, 12)
                }
                LudoPlayer.YELLOW -> when (token.id) {
                    0 -> Pair(11, 11)
                    1 -> Pair(11, 12)
                    2 -> Pair(12, 11)
                    else -> Pair(12, 12)
                }
                LudoPlayer.BLUE -> when (token.id) {
                    0 -> Pair(11, 2)
                    1 -> Pair(11, 3)
                    2 -> Pair(12, 2)
                    else -> Pair(12, 3)
                }
            }
        }

        val myPath = paths[token.player] ?: return Pair(0, 0)
        return myPath.getOrElse(token.position) { Pair(7, 7) }
    }
}
