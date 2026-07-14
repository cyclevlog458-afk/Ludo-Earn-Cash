package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.LudoTransaction
import com.example.ui.LudoViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WalletScreen(
    viewModel: LudoViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val user by viewModel.currentUser.collectAsState()
    val transactions by viewModel.transactions.collectAsState(initial = emptyList())

    var activeTab by remember { mutableStateOf(0) } // 0: Deposit, 1: Withdraw

    // Deposit fields
    var depositAmountStr by remember { mutableStateOf("100") }
    var isDepositing by remember { mutableStateOf(false) }

    // Withdrawal fields
    var withdrawAmountStr by remember { mutableStateOf("") }
    var withdrawUpiId by remember { mutableStateOf("") }
    var isWithdrawing by remember { mutableStateOf(false) }

    val gradientBg = Brush.verticalGradient(
        colors = listOf(
            Color(0xFF0F2027),
            Color(0xFF203A43)
        )
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("WALLET & PASSBOOK", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = Color.White) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF0F2027)),
                modifier = Modifier.testTag("wallet_top_bar")
            )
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
                // Balance Overview Display
                item {
                    user?.let { u ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF1E3C40)),
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, Color(0xFFFFD700).copy(alpha = 0.2f), RoundedCornerShape(20.dp))
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "AVAILABLE WITHDRAWABLE BALANCE",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White.copy(alpha = 0.6f),
                                    letterSpacing = 1.sp
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "₹${String.format("%.2f", u.walletBalance)}",
                                    fontSize = 36.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFFFFD700)
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "RNG Verified Secure Wallet • 100% Tax Free Payouts",
                                    fontSize = 10.sp,
                                    color = Color.White.copy(alpha = 0.4f)
                                )
                            }
                        }
                    }
                }

                // Action Tab Selector
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.08f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (activeTab == 0) Color(0xFF4CAF50) else Color.Transparent)
                                    .clickable { activeTab = 0 }
                                    .padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.AddCircle, contentDescription = null, tint = if (activeTab == 0) Color.White else Color(0xFF4CAF50), modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("ADD MONEY", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (activeTab == 1) Color(0xFFFF9800) else Color.Transparent)
                                    .clickable { activeTab = 1 }
                                    .padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Output, contentDescription = null, tint = if (activeTab == 1) Color.White else Color(0xFFFF9800), modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("WITHDRAW", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                }
                            }
                        }
                    }
                }

                // Input Console depending on active tab
                item {
                    AnimatedContent(
                        targetState = activeTab,
                        transitionSpec = {
                            fadeIn() togetherWith fadeOut()
                        },
                        label = "WalletActions"
                    ) { tab ->
                        if (tab == 0) {
                            // DEPOSIT PANEL
                            Card(
                                colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.05f)),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text("Deposit Money to Cash Wallet", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                    Spacer(modifier = Modifier.height(12.dp))

                                    // Quick amount selection chips
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        listOf("100", "500", "1000", "2000").forEach { valAmount ->
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(if (depositAmountStr == valAmount) Color(0xFF4CAF50) else Color.White.copy(alpha = 0.1f))
                                                    .clickable { depositAmountStr = valAmount }
                                                    .padding(vertical = 8.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text("₹$valAmount", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(12.dp))

                                    OutlinedTextField(
                                        value = depositAmountStr,
                                        onValueChange = { depositAmountStr = it },
                                        label = { Text("Custom Amount (₹)") },
                                        leadingIcon = { Icon(Icons.Default.CurrencyRupee, contentDescription = null, tint = Color(0xFF4CAF50)) },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = Color(0xFF4CAF50),
                                            unfocusedBorderColor = Color.White.copy(alpha = 0.3f),
                                            focusedLabelColor = Color(0xFF4CAF50),
                                            unfocusedLabelColor = Color.White.copy(alpha = 0.5f),
                                            focusedTextColor = Color.White,
                                            unfocusedTextColor = Color.White
                                        ),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    Spacer(modifier = Modifier.height(16.dp))

                                    Button(
                                        onClick = {
                                            val amt = depositAmountStr.toDoubleOrNull()
                                            if (amt == null || amt <= 0) {
                                                Toast.makeText(context, "Please enter a valid amount!", Toast.LENGTH_SHORT).show()
                                                return@Button
                                            }
                                            isDepositing = true
                                            coroutineScope.launch {
                                                // Simulate direct UPI Gateway processing
                                                delay(2500)
                                                viewModel.addDeposit(amt)
                                                isDepositing = false
                                                Toast.makeText(context, "₹$amt Deposited successfully via UPI!", Toast.LENGTH_LONG).show()
                                            }
                                        },
                                        enabled = !isDepositing,
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50)),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("submit_deposit_btn")
                                    ) {
                                        if (isDepositing) {
                                            CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp))
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("Simulating Secure Payment UPI...", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                        } else {
                                            Text("DEPOSIT VIA UPI / PAYTM", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        } else {
                            // WITHDRAWAL PANEL
                            Card(
                                colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.05f)),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text("Withdraw Funds instantly", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                    Spacer(modifier = Modifier.height(12.dp))

                                    OutlinedTextField(
                                        value = withdrawAmountStr,
                                        onValueChange = { withdrawAmountStr = it },
                                        label = { Text("Amount to Withdraw (₹)") },
                                        leadingIcon = { Icon(Icons.Default.CurrencyRupee, contentDescription = null, tint = Color(0xFFFF9800)) },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = Color(0xFFFF9800),
                                            unfocusedBorderColor = Color.White.copy(alpha = 0.3f),
                                            focusedLabelColor = Color(0xFFFF9800),
                                            unfocusedLabelColor = Color.White.copy(alpha = 0.5f),
                                            focusedTextColor = Color.White,
                                            unfocusedTextColor = Color.White
                                        ),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    Spacer(modifier = Modifier.height(12.dp))

                                    OutlinedTextField(
                                        value = withdrawUpiId,
                                        onValueChange = { withdrawUpiId = it },
                                        label = { Text("Recipient UPI ID / GPay / PhonePe") },
                                        placeholder = { Text("agent@paytm") },
                                        leadingIcon = { Icon(Icons.Default.SendToMobile, contentDescription = null, tint = Color(0xFFFF9800)) },
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = Color(0xFFFF9800),
                                            unfocusedBorderColor = Color.White.copy(alpha = 0.3f),
                                            focusedLabelColor = Color(0xFFFF9800),
                                            unfocusedLabelColor = Color.White.copy(alpha = 0.5f),
                                            focusedTextColor = Color.White,
                                            unfocusedTextColor = Color.White
                                        ),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    Spacer(modifier = Modifier.height(16.dp))

                                    Button(
                                        onClick = {
                                            val amt = withdrawAmountStr.toDoubleOrNull()
                                            if (amt == null || amt <= 0) {
                                                Toast.makeText(context, "Please enter a valid amount!", Toast.LENGTH_SHORT).show()
                                                return@Button
                                            }
                                            if (withdrawUpiId.isBlank() || !withdrawUpiId.contains("@")) {
                                                Toast.makeText(context, "Please enter a valid UPI address (e.g. name@upi)!", Toast.LENGTH_SHORT).show()
                                                return@Button
                                            }
                                            isWithdrawing = true
                                            coroutineScope.launch {
                                                // Simulate processing delay
                                                delay(2500)
                                                viewModel.withdraw(amt, withdrawUpiId) { result ->
                                                    isWithdrawing = false
                                                    if (result.isSuccess) {
                                                        Toast.makeText(context, "Withdrawn ₹$amt successfully to $withdrawUpiId! 🎉", Toast.LENGTH_LONG).show()
                                                        withdrawAmountStr = ""
                                                        withdrawUpiId = ""
                                                    } else {
                                                        Toast.makeText(context, "Withdrawal failed: ${result.exceptionOrNull()?.message}", Toast.LENGTH_LONG).show()
                                                    }
                                                }
                                            }
                                        },
                                        enabled = !isWithdrawing,
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF9800)),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("submit_withdraw_btn")
                                    ) {
                                        if (isWithdrawing) {
                                            CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp))
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("Processing Instant Withdrawal...", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                        } else {
                                            Text("WITHDRAW TO UPI INSTANTLY", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Recent Transactions Title
                item {
                    Text(
                        text = "Recent Transactions Ledger",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }

                // Empty state for Ledger
                if (transactions.isEmpty()) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.03f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(Icons.Default.History, contentDescription = null, tint = Color.White.copy(alpha = 0.3f), modifier = Modifier.size(40.dp))
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("No transactions recorded yet.", color = Color.White.copy(alpha = 0.5f), fontSize = 13.sp)
                            }
                        }
                    }
                }

                // Ledger lists
                items(transactions) { tx ->
                    TransactionItem(tx)
                }
            }
        }
    }
}

@Composable
fun TransactionItem(tx: LudoTransaction) {
    val df = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
    val formattedDate = df.format(Date(tx.timestamp))

    val (badgeColor, sign, label) = when (tx.type) {
        "DEPOSIT" -> Triple(Color(0xFF4CAF50), "+", "Deposit Added")
        "WITHDRAW" -> Triple(Color(0xFFFF9800), "-", "Withdrawal")
        "ENTRY_FEE" -> Triple(Color(0xFFE57373), "-", "Ludo Match Entry")
        "WINNING" -> Triple(Color(0xFFFFD700), "+", "Tournament Victory")
        "REFERRAL_BONUS" -> Triple(Color(0xFF81C784), "+", "Referral Cash Reward")
        else -> Triple(Color.LightGray, "", tx.type)
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.05f)),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(badgeColor.copy(alpha = 0.2f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = label.uppercase(),
                            color = badgeColor,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 9.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "ID: #${tx.id}",
                        color = Color.White.copy(alpha = 0.3f),
                        fontSize = 11.sp
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = tx.details,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = formattedDate,
                    fontSize = 11.sp,
                    color = Color.White.copy(alpha = 0.5f)
                )
            }

            Text(
                text = "$sign₹${String.format("%.2f", tx.amount)}",
                color = badgeColor,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 16.sp
            )
        }
    }
}
