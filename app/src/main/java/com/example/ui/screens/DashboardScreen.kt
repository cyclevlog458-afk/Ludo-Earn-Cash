package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.GameMode
import com.example.ui.LudoViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    viewModel: LudoViewModel,
    onNavigateToGame: () -> Unit,
    onNavigateToWallet: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val user by viewModel.currentUser.collectAsState()
    val friendReferrals by viewModel.referralCount.collectAsState(initial = 0)

    var showTournamentDialog by remember { mutableStateOf(false) }

    val gradientBg = Brush.verticalGradient(
        colors = listOf(
            Color(0xFF0F2027),
            Color(0xFF203A43)
        )
    )

    Scaffold(
        modifier = modifier.fillMaxSize(),
        bottomBar = {
            // Quick footer
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0F2027))
                    .padding(12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Ludo Earn Cash • Certified RNG Secure Engine v1.0",
                    color = Color.White.copy(alpha = 0.3f),
                    fontSize = 11.sp
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(gradientBg)
                .padding(innerPadding)
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(top = 16.dp, bottom = 24.dp)
            ) {
                // Header Profiler Card
                item {
                    user?.let { u ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "Hello, ${u.name}",
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(
                                        imageVector = Icons.Default.Stars,
                                        contentDescription = "Verified Agent",
                                        tint = Color(0xFFFFD700),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Text(
                                    text = "Mobile: +91 ${u.mobileNumber.take(10)}",
                                    fontSize = 12.sp,
                                    color = Color.White.copy(alpha = 0.5f)
                                )
                            }

                            // Sign Out Button
                            IconButton(
                                onClick = {
                                    viewModel.logout()
                                    Toast.makeText(context, "Logged out successfully.", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color.White.copy(alpha = 0.1f))
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Logout,
                                    contentDescription = "Log Out",
                                    tint = Color.Red,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                // Balance Dashboard Card
                item {
                    user?.let { u ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF1E3C40)),
                            shape = RoundedCornerShape(24.dp),
                            elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, Color(0xFFFFD700).copy(alpha = 0.2f), RoundedCornerShape(24.dp))
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AccountBalanceWallet,
                                        contentDescription = null,
                                        tint = Color(0xFFFFD700),
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "YOUR CASH WALLET BALANCE",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White.copy(alpha = 0.7f),
                                        letterSpacing = 1.sp
                                    )
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                Text(
                                    text = "₹${String.format("%.2f", u.walletBalance)}",
                                    fontSize = 40.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFFFFD700)
                                )

                                Spacer(modifier = Modifier.height(16.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Button(
                                        onClick = onNavigateToWallet,
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50)),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(44.dp)
                                            .testTag("dashboard_add_cash_btn")
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("ADD CASH", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    }

                                    Button(
                                        onClick = onNavigateToWallet,
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF9800)),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(44.dp)
                                            .testTag("dashboard_withdraw_cash_btn")
                                    ) {
                                        Icon(Icons.Default.CurrencyExchange, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("WITHDRAW", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }

                // Invite Friends Card (1-Click Share Download & Code Copy)
                item {
                    user?.let { u ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.05f)),
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(20.dp))
                        ) {
                            Column(modifier = Modifier.padding(18.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Share,
                                        contentDescription = null,
                                        tint = Color(0xFF4CAF50),
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Invite Friends & Earn ₹25 Cash!",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }

                                Text(
                                    text = "Your friends get ₹20 extra signup cash and you get ₹25 instantly when they complete account registration using your code!",
                                    fontSize = 12.sp,
                                    color = Color.White.copy(alpha = 0.6f),
                                    modifier = Modifier.padding(top = 6.dp)
                                )

                                Spacer(modifier = Modifier.height(14.dp))

                                // Dashed code container & Share action buttons
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1.3f)
                                            .border(1.5.dp, Color(0xFFFFD700), RoundedCornerShape(10.dp))
                                            .background(Color.Black.copy(alpha = 0.3f))
                                            .clickable {
                                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                val clip = ClipData.newPlainText("Ludo Referral Code", u.referralCode)
                                                clipboard.setPrimaryClip(clip)
                                                Toast.makeText(context, "Referral Code Copied: ${u.referralCode}", Toast.LENGTH_SHORT).show()
                                            }
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = u.referralCode,
                                                fontSize = 16.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = Color(0xFFFFD700),
                                                letterSpacing = 1.sp
                                            )
                                            Icon(
                                                imageVector = Icons.Default.ContentCopy,
                                                contentDescription = "Copy",
                                                tint = Color.White.copy(alpha = 0.6f),
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }

                                    // 1-Click Native Share Button
                                    Button(
                                        onClick = {
                                            val shareIntent = Intent().apply {
                                                action = Intent.ACTION_SEND
                                                putExtra(
                                                    Intent.EXTRA_TEXT,
                                                    "Hey! Play Ludo and Earn Cash! 🎲💰 Download 'Ludo Earn Cash' now & enter my referral code: *${u.referralCode}* to get ₹20 instant bonus cash! Start playing and earning here: https://ais-dev-e72tf7mfwym2dgujsuw26k-633645558894.asia-southeast1.run.app"
                                                )
                                                type = "text/plain"
                                            }
                                            context.startActivity(Intent.createChooser(shareIntent, "Invite friends with 1-click share"))
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFD700)),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(44.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.IosShare,
                                            contentDescription = null,
                                            tint = Color(0xFF0F2027),
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("SHARE", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F2027))
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                // Refer Statistics Indicator
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Friends invited through your code:",
                                        fontSize = 12.sp,
                                        color = Color.White.copy(alpha = 0.5f)
                                    )
                                    Badge(
                                        containerColor = Color(0xFF4CAF50),
                                        modifier = Modifier.padding(end = 4.dp)
                                    ) {
                                        Text("$friendReferrals Active", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                // Gameplay Modes Header
                item {
                    Text(
                        text = "Select Ludo Game Mode",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                    )
                }

                // 1. Vs Computer (Practice)
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF2C3E50)),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                viewModel.setupNewGame(GameMode.VS_COMPUTER, 2)
                                onNavigateToGame()
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(50.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFF3498DB)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Computer, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
                            }
                            Spacer(modifier = Modifier.width(16.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Vs Computer (Practice)", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                Text("No fee • Play with AI to polish your skills", fontSize = 12.sp, color = Color.White.copy(alpha = 0.6f))
                            }
                            Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.White)
                        }
                    }
                }

                // 2. Local Pass & Play (Friendly matches)
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF2C3E50)),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                viewModel.setupNewGame(GameMode.PASS_AND_PLAY, 4)
                                onNavigateToGame()
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(50.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFF9B59B6)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Group, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
                            }
                            Spacer(modifier = Modifier.width(16.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Local Pass & Play", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                Text("2 to 4 Players • Perfect for family & friends", fontSize = 12.sp, color = Color.White.copy(alpha = 0.6f))
                            }
                            Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.White)
                        }
                    }
                }

                // 3. Online Tournaments (Real Cash Tables!)
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF5B300B)),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.5.dp, Color(0xFFFFD700), RoundedCornerShape(16.dp))
                            .clickable { showTournamentDialog = true }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(50.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFFFFD700)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.MilitaryTech, contentDescription = null, tint = Color(0xFF0F2027), modifier = Modifier.size(32.dp))
                            }
                            Spacer(modifier = Modifier.width(16.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("Cash Tournaments", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Badge(containerColor = Color.Red) {
                                        Text("LIVE", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 9.sp, modifier = Modifier.padding(horizontal = 4.dp))
                                    }
                                }
                                Text("Entry ₹10 to ₹100 • Win up to ₹180 instantly!", fontSize = 12.sp, color = Color(0xFFFFD700).copy(alpha = 0.8f))
                            }
                            Icon(Icons.Default.ArrowForwardIos, contentDescription = null, tint = Color(0xFFFFD700), modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            // Tournament Select Dialog / Sheet
            if (showTournamentDialog) {
                AlertDialog(
                    onDismissRequest = { showTournamentDialog = false },
                    title = {
                        Text(
                            text = "Select Cash Table 🏆",
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            color = Color.White,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    },
                    text = {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Select an entry fee tier. Pay-in fee will be deducted from your wallet balance instantly. Standard 4-Player Ludo Tournament rules apply.",
                                fontSize = 12.sp,
                                color = Color.White.copy(alpha = 0.6f),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )

                            // Tier 1: ₹10 -> ₹18
                            TournamentTierItem(
                                title = "Silver Table",
                                entryFee = 10.0,
                                winnings = 18.0,
                                userBalance = user?.walletBalance ?: 0.0,
                                onClick = {
                                    showTournamentDialog = false
                                    viewModel.setupNewGame(GameMode.ONLINE_TOURNAMENT, 4, 10.0)
                                    onNavigateToGame()
                                }
                            )

                            // Tier 2: ₹50 -> ₹90
                            TournamentTierItem(
                                title = "Gold Table",
                                entryFee = 50.0,
                                winnings = 90.0,
                                userBalance = user?.walletBalance ?: 0.0,
                                onClick = {
                                    showTournamentDialog = false
                                    viewModel.setupNewGame(GameMode.ONLINE_TOURNAMENT, 4, 50.0)
                                    onNavigateToGame()
                                }
                            )

                            // Tier 3: ₹100 -> ₹180
                            TournamentTierItem(
                                title = "Diamond Elite",
                                entryFee = 100.0,
                                winnings = 180.0,
                                userBalance = user?.walletBalance ?: 0.0,
                                onClick = {
                                    showTournamentDialog = false
                                    viewModel.setupNewGame(GameMode.ONLINE_TOURNAMENT, 4, 100.0)
                                    onNavigateToGame()
                                }
                            )
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = { showTournamentDialog = false }) {
                            Text("CLOSE", color = Color(0xFFFFD700), fontWeight = FontWeight.Bold)
                        }
                    },
                    containerColor = Color(0xFF1E3C40),
                    shape = RoundedCornerShape(20.dp)
                )
            }
        }
    }
}

@Composable
fun TournamentTierItem(
    title: String,
    entryFee: Double,
    winnings: Double,
    userBalance: Double,
    onClick: () -> Unit
) {
    val isAffordable = userBalance >= entryFee

    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (isAffordable) Color.White.copy(alpha = 0.07f) else Color.Red.copy(alpha = 0.05f)
        ),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                if (isAffordable) Color(0xFFFFD700).copy(alpha = 0.3f) else Color.Red.copy(alpha = 0.2f),
                RoundedCornerShape(12.dp)
            )
            .clickable(enabled = isAffordable, onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = if (isAffordable) Color.White else Color.White.copy(alpha = 0.5f)
                )
                Text(
                    text = "Prize Pool: ₹${winnings.toInt()}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFFFD700)
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isAffordable) Color(0xFF4CAF50) else Color.Red)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = if (isAffordable) "PLAY ₹${entryFee.toInt()}" else "INSUFFICIENT",
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.sp
                    )
                }
                if (!isAffordable) {
                    Text(
                        text = "Need ₹${(entryFee - userBalance).toInt()} more",
                        fontSize = 10.sp,
                        color = Color.Red,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
        }
    }
}
