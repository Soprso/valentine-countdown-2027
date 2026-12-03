package com.shadowstudiolabs.valentinecountdown

import com.shadowstudiolabs.valentinecountdown.domain.WallpaperPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WallpaperPolicyTest {

    private val sampleIds = listOf(
        "birds2", "birds3",
        "choco", "choco2", "choco3", "choco8", "choco10",
        "coffee", "coffee2", "coffee3",
        "cute", "cute2", "cute4", "cute5", "cute10",
        "panda", "panda2", "panda3", "panda4",
        "pengu", "pengu2", "pengu3",
        "rabbit", "rabbit2", "rabbit3",
        "rose", "rose2", "rose3", "rose4", "rose5", "rose6",
        "teddy", "teddy2", "teddy4", "teddy9",
        "valentine", "valentine2", "valentine9"
    )

    @Test
    fun `selects exactly ten free wallpapers`() {
        assertEquals(10, WallpaperPolicy.selectFreeIds(sampleIds).size)
    }

    @Test
    fun `selection is deterministic and order independent`() {
        val first = WallpaperPolicy.selectFreeIds(sampleIds)
        val second = WallpaperPolicy.selectFreeIds(sampleIds.reversed())
        val third = WallpaperPolicy.selectFreeIds(sampleIds.shuffled())
        assertEquals(first, second)
        assertEquals(first, third)
    }

    @Test
    fun `selection spreads free picks across asset families`() {
        val free = WallpaperPolicy.selectFreeIds(sampleIds)
        val families = free.map(WallpaperPolicy::familyOf).toSet()
        assertEquals(10, families.size)
    }

    @Test
    fun `adding new wallpapers never reshuffles persisted free ids`() {
        val persisted = WallpaperPolicy.selectFreeIds(sampleIds).toSet()
        val grownManifest = sampleIds + listOf("rose11", "orchid2", "newfamily")
        val resolved = WallpaperPolicy.resolveFreeIds(persisted, grownManifest)
        assertEquals(persisted, resolved)
    }

    @Test
    fun `deleting one free wallpaper tops the set back up to ten`() {
        val persisted = WallpaperPolicy.selectFreeIds(sampleIds).toSet()
        val removed = persisted.first()
        val resolved = WallpaperPolicy.resolveFreeIds(persisted, sampleIds - removed)
        assertEquals(10, resolved.size)
        assertFalse(removed in resolved)
        assertTrue((persisted - removed).all { it in resolved })
    }

    @Test
    fun `manifest smaller than ten keeps every available wallpaper free`() {
        val resolved = WallpaperPolicy.resolveFreeIds(emptySet(), listOf("rose", "teddy"))
        assertEquals(setOf("rose", "teddy"), resolved)
    }

    @Test
    fun `only non-free and non-unlocked wallpapers are locked`() {
        val free = setOf("rose6")
        val unlocked = setOf("teddy2")
        assertFalse(WallpaperPolicy.isLocked("rose6", free, unlocked))
        assertFalse(WallpaperPolicy.isLocked("teddy2", free, unlocked))
        assertTrue(WallpaperPolicy.isLocked("choco8", free, unlocked))
        assertTrue(WallpaperPolicy.isPremium("choco8", free))
        assertFalse(WallpaperPolicy.isPremium("rose6", free))
    }
}
