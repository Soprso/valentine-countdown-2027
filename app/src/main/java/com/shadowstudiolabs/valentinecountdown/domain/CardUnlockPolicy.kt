package com.shadowstudiolabs.valentinecountdown.domain

/**
 * Valentine card unlock rules:
 *  - Standard cards are earned from the once-per-local-day check-in.
 *  - Rare / Epic: 1 rewarded ad.
 *  - Legendary: 2 rewarded ads.
 *  - Mythic: 3 rewarded ads.
 *
 * Progress is stored per card id, never per rarity.
 */
object CardUnlockPolicy {

    fun requiredAds(rarity: CardRarity): Int = when (rarity) {
        CardRarity.STANDARD -> 0
        CardRarity.RARE -> 1
        CardRarity.EPIC -> 1
        CardRarity.LEGENDARY -> 2
        CardRarity.MYTHIC -> 3
    }

    fun isDailyReward(rarity: CardRarity): Boolean = rarity == CardRarity.STANDARD

    fun isAdUnlockable(rarity: CardRarity): Boolean = requiredAds(rarity) > 0

    fun isUnlocked(cardId: String, unlockedIds: Set<String>): Boolean =
        cardId in unlockedIds

    /**
     * Applies exactly one confirmed rewarded-ad view to a card. Returns the new
     * persisted progress together with whether the card has just unlocked.
     */
    fun applyReward(progress: Int, requiredAds: Int): RewardProgress {
        if (requiredAds <= 0) return RewardProgress(progress = 0, unlocked = false)
        val next = (progress.coerceAtLeast(0) + 1).coerceAtMost(requiredAds)
        return if (next >= requiredAds) {
            RewardProgress(progress = 0, unlocked = true)
        } else {
            RewardProgress(progress = next, unlocked = false)
        }
    }

    fun progressLabel(progress: Int, requiredAds: Int): String =
        if (requiredAds <= 0) "" else "${progress.coerceIn(0, requiredAds)}/$requiredAds"
}

data class RewardProgress(
    val progress: Int,
    val unlocked: Boolean
)

/**
 * Pure daily check-in decision. The caller supplies today's local calendar date
 * so the rule can be unit-tested without touching the clock or Android.
 */
data class DailyRewardState(
    val canClaim: Boolean,
    val claimedToday: Boolean,
    val nextCardId: String?,
    val collectionComplete: Boolean
)

object DailyRewardPolicy {

    fun evaluate(
        standardCardIds: List<String>,
        unlockedCardIds: Set<String>,
        lastClaimDate: String?,
        today: String
    ): DailyRewardState {
        val remaining = standardCardIds.filterNot { it in unlockedCardIds }
        val claimedToday = lastClaimDate == today
        val complete = remaining.isEmpty()
        return DailyRewardState(
            canClaim = !claimedToday && !complete,
            claimedToday = claimedToday,
            nextCardId = remaining.firstOrNull(),
            collectionComplete = complete
        )
    }
}

/** Result of attempting to claim today's Standard card. */
sealed interface DailyClaimResult {
    data class Claimed(val cardId: String) : DailyClaimResult
    data object AlreadyClaimed : DailyClaimResult
    data object CollectionComplete : DailyClaimResult
    data object NoStandardCards : DailyClaimResult
}
