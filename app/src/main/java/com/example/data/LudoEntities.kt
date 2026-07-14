package com.example.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "users",
    indices = [Index(value = ["mobileNumber"], unique = true)]
)
data class User(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val mobileNumber: String,
    val password: String,
    val walletBalance: Double = 50.0, // Give free ₹50 sign-up bonus by default!
    val referralCode: String,
    val referredBy: String? = null,
    val joinedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "transactions")
data class LudoTransaction(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val userId: Int,
    val amount: Double,
    val type: String, // "DEPOSIT", "WITHDRAW", "ENTRY_FEE", "WINNING", "REFERRAL_BONUS"
    val details: String,
    val status: String = "SUCCESS", // "SUCCESS", "PENDING"
    val timestamp: Long = System.currentTimeMillis()
)
