package com.shadowstudiolabs.valentinecountdown.domain

/**
 * Pure decision for the automatic daily gift popup.
 *
 * [lastShownKey] is intentionally in-memory (session scoped): it prevents the
 * same opportunity from re-opening on every recomposition/foreground event,
 * while passing `null` on the next app launch allows an unclaimed reward to be
 * offered again. Dismissing never feeds back into the reward rules.
 */
data class DailyGiftOpportunity(
    val cardId: String,
    val key: String
)

object DailyGiftOpportunityPolicy {

    fun evaluate(
        standardCardIds: List<String>,
        unlockedCardIds: Set<String>,
        lastClaimDate: String?,
        today: String,
        lastShownKey: String?
    ): DailyGiftOpportunity? {
        val state = DailyRewardPolicy.evaluate(
            standardCardIds = standardCardIds,
            unlockedCardIds = unlockedCardIds,
            lastClaimDate = lastClaimDate,
            today = today
        )
        if (!state.canClaim) return null
        val nextCardId = state.nextCardId ?: return null
        val key = "$today:$nextCardId"
        if (key == lastShownKey) return null
        return DailyGiftOpportunity(cardId = nextCardId, key = key)
    }
}
