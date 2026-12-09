package com.example.domain.model

import java.text.NumberFormat
import java.util.Locale

data class RewardCodeConfig(
    val codeId: String,
    val normalizedCode: String,
    val coinsReward: Int,
    val bannerMessage: String,
    val active: Boolean = true,
    val isBuiltIn: Boolean = false
)

sealed class RedeemAttemptResult {
    data class Success(
        val codeConfig: RewardCodeConfig,
        val coinsAdded: Int,
        val newCoinBalance: Int,
        val statusMessage: String,
        val celebrationMessage: String
    ) : RedeemAttemptResult()

    data class InvalidCode(
        val statusMessage: String = RedeemCodeRegistry.MSG_INVALID_CODE
    ) : RedeemAttemptResult()

    data class AlreadyRedeemed(
        val statusMessage: String = RedeemCodeRegistry.MSG_ALREADY_REDEEMED
    ) : RedeemAttemptResult()
}

object RedeemCodeRegistry {
    const val MSG_INVALID_CODE = "Invalid reward code."
    const val MSG_ALREADY_REDEEMED = "This code has already been redeemed!"

    val builtInCodes: List<RewardCodeConfig> = listOf(
        RewardCodeConfig(
            codeId = "anushka56",
            normalizedCode = "ANUSHKA56",
            coinsReward = 20_000,
            bannerMessage = "Secret Reward Unlocked! +20,000 Coins ❤️",
            active = true,
            isBuiltIn = true
        )
    )

    fun normalizeInput(rawInput: String): String =
        rawInput.trim().uppercase(Locale.US)

    fun formatCoins(coins: Int): String =
        NumberFormat.getNumberInstance(Locale.US).format(coins)

    fun successToastMessage(coins: Int): String =
        "${formatCoins(coins)} coins added successfully!"

    fun resolveActiveCode(
        rawInput: String,
        developerCodes: List<RewardCodeConfig> = emptyList()
    ): RewardCodeConfig? {
        val cleaned = normalizeInput(rawInput)
        if (cleaned.isEmpty()) return null
        val customMatch = developerCodes.firstOrNull {
            it.active && it.normalizedCode.trim().uppercase(Locale.US) == cleaned
        }
        if (customMatch != null) return customMatch
        return builtInCodes.firstOrNull {
            it.active && it.normalizedCode == cleaned
        }
    }
}

/**
 * Thread-safe, atomic in-memory / persistent-backing redemption helper so both Room DAO
 * transactions and unit tests share exact validation & atomic balance/history guarantees.
 */
object RedeemCodeEvaluator {
    fun evaluateAndApply(
        rawInput: String,
        profile: PlayerProfile,
        persistedRedeemedCodeIds: Set<String>,
        developerCodes: List<RewardCodeConfig> = emptyList()
    ): Pair<RedeemAttemptResult, PlayerProfile> {
        val code = RedeemCodeRegistry.resolveActiveCode(rawInput, developerCodes)
            ?: return RedeemAttemptResult.InvalidCode() to profile

        val alreadyRedeemed = code.codeId in profile.redeemedCodeIds ||
            code.codeId in persistedRedeemedCodeIds
        if (alreadyRedeemed) {
            return RedeemAttemptResult.AlreadyRedeemed() to profile
        }

        val updatedCoins = (profile.totalCoins.toLong() + code.coinsReward.toLong())
            .coerceAtMost(Int.MAX_VALUE.toLong())
            .toInt()
        val updatedProfile = profile.copy(
            totalCoins = updatedCoins,
            redeemedCodeIds = profile.redeemedCodeIds + code.codeId
        )
        val result = RedeemAttemptResult.Success(
            codeConfig = code,
            coinsAdded = code.coinsReward,
            newCoinBalance = updatedCoins,
            statusMessage = RedeemCodeRegistry.successToastMessage(code.coinsReward),
            celebrationMessage = code.bannerMessage
        )
        return result to updatedProfile
    }
}
