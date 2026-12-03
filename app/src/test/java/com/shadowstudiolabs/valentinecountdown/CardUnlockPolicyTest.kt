package com.shadowstudiolabs.valentinecountdown

import com.shadowstudiolabs.valentinecountdown.domain.CardRarity
import com.shadowstudiolabs.valentinecountdown.domain.CardUnlockPolicy
import com.shadowstudiolabs.valentinecountdown.domain.DailyRewardPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CardUnlockPolicyTest {

    @Test
    fun `rarity ad requirements match the Valentine rules`() {
        assertEquals(0, CardUnlockPolicy.requiredAds(CardRarity.STANDARD))
        assertEquals(1, CardUnlockPolicy.requiredAds(CardRarity.RARE))
        assertEquals(1, CardUnlockPolicy.requiredAds(CardRarity.EPIC))
        assertEquals(2, CardUnlockPolicy.requiredAds(CardRarity.LEGENDARY))
        assertEquals(3, CardUnlockPolicy.requiredAds(CardRarity.MYTHIC))
    }

    @Test
    fun `standard is daily while premium rarities use ads`() {
        assertTrue(CardUnlockPolicy.isDailyReward(CardRarity.STANDARD))
        assertFalse(CardUnlockPolicy.isAdUnlockable(CardRarity.STANDARD))
        assertTrue(CardUnlockPolicy.isAdUnlockable(CardRarity.RARE))
        assertTrue(CardUnlockPolicy.isAdUnlockable(CardRarity.MYTHIC))
    }

    @Test
    fun `legendary progress advances per confirmed reward`() {
        val first = CardUnlockPolicy.applyReward(progress = 0, requiredAds = 2)
        assertEquals(1, first.progress)
        assertFalse(first.unlocked)

        val second = CardUnlockPolicy.applyReward(progress = 1, requiredAds = 2)
        assertEquals(0, second.progress)
        assertTrue(second.unlocked)
    }

    @Test
    fun `mythic requires three confirmed rewards`() {
        val one = CardUnlockPolicy.applyReward(progress = 0, requiredAds = 3)
        val two = CardUnlockPolicy.applyReward(progress = 1, requiredAds = 3)
        val three = CardUnlockPolicy.applyReward(progress = 2, requiredAds = 3)
        assertEquals(1, one.progress)
        assertEquals(2, two.progress)
        assertFalse(one.unlocked)
        assertFalse(two.unlocked)
        assertTrue(three.unlocked)
    }

    @Test
    fun `progress labels stay within the required count`() {
        assertEquals("0/2", CardUnlockPolicy.progressLabel(0, 2))
        assertEquals("1/2", CardUnlockPolicy.progressLabel(1, 2))
        assertEquals("2/2", CardUnlockPolicy.progressLabel(2, 2))
        assertEquals("3/3", CardUnlockPolicy.progressLabel(3, 3))
        assertEquals("", CardUnlockPolicy.progressLabel(0, 0))
    }

    @Test
    fun `daily reward targets the first uncollected standard card`() {
        val standard = listOf("standard_a", "standard_b", "standard_c")
        val state = DailyRewardPolicy.evaluate(
            standardCardIds = standard,
            unlockedCardIds = setOf("standard_a"),
            lastClaimDate = "2026-12-02",
            today = "2026-12-03"
        )
        assertTrue(state.canClaim)
        assertFalse(state.claimedToday)
        assertFalse(state.collectionComplete)
        assertEquals("standard_b", state.nextCardId)
    }

    @Test
    fun `same local day blocks a second standard claim`() {
        val state = DailyRewardPolicy.evaluate(
            standardCardIds = listOf("standard_a", "standard_b"),
            unlockedCardIds = setOf("standard_a"),
            lastClaimDate = "2026-12-03",
            today = "2026-12-03"
        )
        assertFalse(state.canClaim)
        assertTrue(state.claimedToday)
        assertEquals("standard_b", state.nextCardId)
    }

    @Test
    fun `missed days never grant retroactive claims`() {
        val state = DailyRewardPolicy.evaluate(
            standardCardIds = listOf("standard_a", "standard_b", "standard_c"),
            unlockedCardIds = setOf("standard_a"),
            lastClaimDate = "2026-11-28",
            today = "2026-12-03"
        )
        assertTrue(state.canClaim)
        assertEquals("standard_b", state.nextCardId)
    }

    @Test
    fun `completed standard collection cannot claim`() {
        val state = DailyRewardPolicy.evaluate(
            standardCardIds = listOf("standard_a"),
            unlockedCardIds = setOf("standard_a"),
            lastClaimDate = null,
            today = "2026-12-03"
        )
        assertFalse(state.canClaim)
        assertTrue(state.collectionComplete)
        assertNull(state.nextCardId)
    }
}
