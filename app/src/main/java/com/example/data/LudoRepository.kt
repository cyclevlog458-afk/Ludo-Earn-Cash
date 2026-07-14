package com.example.data

import kotlinx.coroutines.flow.Flow
import java.util.UUID

class LudoRepository(private val ludoDao: LudoDao) {

    suspend fun registerUser(name: String, mobileNumber: String, password: String, referredByCode: String?): Result<User> {
        val existingUser = ludoDao.getUserByMobile(mobileNumber)
        if (existingUser != null) {
            return Result.failure(Exception("Mobile number already registered!"))
        }

        // Generate a unique 6-character uppercase referral code
        val myReferralCode = UUID.randomUUID().toString().replace("-", "").take(6).uppercase()

        // Setup starting balance. Standard is ₹50 signup bonus!
        var initialBalance = 50.0
        var referredByUserName: String? = null

        // Resolve referred code if provided
        if (!referredByCode.isNullOrBlank()) {
            val referrer = ludoDao.getUserByReferralCode(referredByCode.trim().uppercase())
            if (referrer != null) {
                referredByUserName = referrer.referralCode
                initialBalance += 20.0 // Extra ₹20 bonus for using a referral code!
            } else {
                return Result.failure(Exception("Invalid referral code!"))
            }
        }

        val newUser = User(
            name = name,
            mobileNumber = mobileNumber,
            password = password,
            walletBalance = initialBalance,
            referralCode = myReferralCode,
            referredBy = referredByUserName
        )

        val id = ludoDao.insertUser(newUser)
        val createdUser = newUser.copy(id = id.toInt())

        // Create transaction logs
        ludoDao.insertTransaction(
            LudoTransaction(
                userId = createdUser.id,
                amount = 50.0,
                type = "REFERRAL_BONUS",
                details = "Signup Bonus"
            )
        )

        if (!referredByCode.isNullOrBlank()) {
            ludoDao.insertTransaction(
                LudoTransaction(
                    userId = createdUser.id,
                    amount = 20.0,
                    type = "REFERRAL_BONUS",
                    details = "Referred Sign Up Bonus"
                )
            )

            // Credit the referrer ₹25 instantly!
            val referrer = ludoDao.getUserByReferralCode(referredByCode.trim().uppercase())
            if (referrer != null) {
                val updatedReferrer = referrer.copy(walletBalance = referrer.walletBalance + 25.0)
                ludoDao.updateUser(updatedReferrer)
                ludoDao.insertTransaction(
                    LudoTransaction(
                        userId = referrer.id,
                        amount = 25.0,
                        type = "REFERRAL_BONUS",
                        details = "Referral Bonus for inviting ${createdUser.name}"
                    )
                )
            }
        }

        return Result.success(createdUser)
    }

    suspend fun loginUser(mobileNumber: String, password: String): Result<User> {
        val user = ludoDao.getUserByMobile(mobileNumber) ?: return Result.failure(Exception("User not found!"))
        if (user.password != password) {
            return Result.failure(Exception("Incorrect password!"))
        }
        return Result.success(user)
    }

    fun getUserById(userId: Int): Flow<User?> = ludoDao.getUserById(userId)

    fun getTransactions(userId: Int): Flow<List<LudoTransaction>> = ludoDao.getTransactionsByUserId(userId)

    fun getReferralCount(referralCode: String): Flow<Int> = ludoDao.getReferralCount(referralCode)

    suspend fun addMoney(userId: Int, amount: Double): Boolean {
        val user = ludoDao.getUserByIdSync(userId) ?: return false
        val updatedUser = user.copy(walletBalance = user.walletBalance + amount)
        ludoDao.updateUser(updatedUser)
        ludoDao.insertTransaction(
            LudoTransaction(
                userId = userId,
                amount = amount,
                type = "DEPOSIT",
                details = "Deposited via UPI Gateway"
            )
        )
        return true
    }

    suspend fun withdrawMoney(userId: Int, amount: Double, upiId: String): Result<Boolean> {
        val user = ludoDao.getUserByIdSync(userId) ?: return Result.failure(Exception("User not found!"))
        if (user.walletBalance < amount) {
            return Result.failure(Exception("Insufficient balance! Minimum wallet balance required."))
        }
        val updatedUser = user.copy(walletBalance = user.walletBalance - amount)
        ludoDao.updateUser(updatedUser)
        ludoDao.insertTransaction(
            LudoTransaction(
                userId = userId,
                amount = amount,
                type = "WITHDRAW",
                details = "Withdrawal to UPI ID: $upiId",
                status = "SUCCESS"
            )
        )
        return Result.success(true)
    }

    suspend fun deductEntryFee(userId: Int, amount: Double, matchName: String): Boolean {
        val user = ludoDao.getUserByIdSync(userId) ?: return false
        if (user.walletBalance < amount) return false
        val updatedUser = user.copy(walletBalance = user.walletBalance - amount)
        ludoDao.updateUser(updatedUser)
        ludoDao.insertTransaction(
            LudoTransaction(
                userId = userId,
                amount = amount,
                type = "ENTRY_FEE",
                details = "Entry fee for $matchName"
            )
        )
        return true
    }

    suspend fun creditWinnings(userId: Int, amount: Double, matchName: String) {
        val user = ludoDao.getUserByIdSync(userId) ?: return
        val updatedUser = user.copy(walletBalance = user.walletBalance + amount)
        ludoDao.updateUser(updatedUser)
        ludoDao.insertTransaction(
            LudoTransaction(
                userId = userId,
                amount = amount,
                type = "WINNING",
                details = "Winnings for $matchName"
            )
        )
    }
}
