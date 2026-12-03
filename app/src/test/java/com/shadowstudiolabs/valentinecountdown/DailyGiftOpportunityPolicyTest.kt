package com.shadowstudiolabs.valentinecountdown

import com.shadowstudiolabs.valentinecountdown.domain.DailyGiftOpportunityPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DailyGiftOpportunityPolicyTest {

    private val standard = listOf("standard_a", "standard_b", "standard_c")
    private val today = "2026-12-03"

    @Test
    fun `fresh eligible user gets the first standard card`() {
        val opportunity = DailyGiftOpportunityPolicy.evaluate(
            standardCardIds = standard,
            unlockedCardIds = emptySet(),
            lastClaimDate = null,
            today = today,
            lastShownKey = null
        )
        assertEquals("standard_a", opportunity?.cardId)
        assertEquals("$today:standard_a", opportunity?.key)
    }

    @Test
    fun `already claimed today never offers another card`() {
        val opportunity = DailyGiftOpportunityPolicy.evaluate(
            standardCardIds = standard,
            unlockedCardIds = setOf("standard_a"),
            lastClaimDate = today,
            today = today,
            lastShownKey = null
        )
        assertNull(opportunity)
    }

    @Test
    fun `dismissing keeps eligibility but blocks the same opportunity this session`() {
        val first = DailyGiftOpportunityPolicy.evaluate(
            standardCardIds = standard,
            unlockedCardIds = emptySet(),
            lastClaimDate = null,
            today = today,
            lastShownKey = null
        )
        val afterDismiss = DailyGiftOpportunityPolicy.evaluate(
            standardCardIds = standard,
            unlockedCardIds = emptySet(),
            lastClaimDate = null,
            today = today,
            lastShownKey = first?.key
        )
        assertNull(afterDismiss)
    }

    @Test
    fun `dismissed pending reward is offered again on the next launch`() {
        // A new process starts with no in-memory shown key.
        val nextLaunch = DailyGiftOpportunityPolicy.evaluate(
            standardCardIds = standard,
            unlockedCardIds = emptySet(),
            lastClaimDate = null,
            today = today,
            lastShownKey = null
        )
        assertEquals("standard_a", nextLaunch?.cardId)
    }

    @Test
    fun `the next local day offers the next unclaimed card`() {
        val opportunity = DailyGiftOpportunityPolicy.evaluate(
            standardCardIds = standard,
            unlockedCardIds = setOf("standard_a"),
            lastClaimDate = "2026-12-03",
            today = "2026-12-04",
            lastShownKey = "2026-12-03:standard_a"
        )
        assertEquals("standard_b", opportunity?.cardId)
        assertEquals("2026-12-04:standard_b", opportunity?.key)
    }

    @Test
    fun `missed days produce exactly one opportunity, not retroactive cards`() {
        val opportunity = DailyGiftOpportunityPolicy.evaluate(
            standardCardIds = standard,
            unlockedCardIds = setOf("standard_a"),
            lastClaimDate = "2026-11-28",
            today = today,
            lastShownKey = null
        )
        assertEquals("standard_b", opportunity?.cardId)
    }

    @Test
    fun `completed standard collection never opens the popup`() {
        val opportunity = DailyGiftOpportunityPolicy.evaluate(
            standardCardIds = standard,
            unlockedCardIds = standard.toSet(),
            lastClaimDate = "2026-12-02",
            today = today,
            lastShownKey = null
        )
        assertNull(opportunity)
    }
}
