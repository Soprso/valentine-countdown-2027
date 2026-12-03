package com.shadowstudiolabs.valentinecountdown.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.shadowstudiolabs.valentinecountdown.domain.CardUnlockPolicy
import com.shadowstudiolabs.valentinecountdown.domain.DailyClaimResult
import com.shadowstudiolabs.valentinecountdown.domain.WallpaperPolicy
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import java.time.LocalDate

private val Context.appDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "valentine_countdown_settings"
)

/**
 * Local, offline-only preferences. Stores the selected theme and music preference
 * plus all unlock progress:
 *  - the persisted ten free wallpaper ids,
 *  - permanently unlocked premium wallpaper ids,
 *  - permanently unlocked card ids,
 *  - per-card rewarded-ad progress,
 *  - the last local date on which a Standard card was claimed.
 *
 * Nothing is uploaded and no account/backend/Firebase dependency is used.
 */
class AppDataStore(private val context: Context) {

    private object Keys {
        val THEME = stringPreferencesKey("theme")
        val MUSIC_ENABLED = booleanPreferencesKey("music_enabled")
        val FREE_WALLPAPER_IDS = stringSetPreferencesKey("free_wallpaper_ids")
        val UNLOCKED_WALLPAPER_IDS = stringSetPreferencesKey("unlocked_wallpaper_ids")
        val UNLOCKED_CARD_IDS = stringSetPreferencesKey("unlocked_card_ids")
        val CARD_AD_PROGRESS = stringSetPreferencesKey("card_ad_progress")
        val LAST_STANDARD_CLAIM_DATE = stringPreferencesKey("last_standard_claim_date")
    }

    val settings: Flow<AppSettings> = context.appDataStore.data
        .catch { throwable ->
            if (throwable is IOException) emit(emptyPreferences()) else throw throwable
        }
        .map { preferences ->
            AppSettings(
                themeId = preferences[Keys.THEME] ?: "crimson_romance",
                musicEnabled = preferences[Keys.MUSIC_ENABLED] ?: true,
                freeWallpaperIds = (preferences[Keys.FREE_WALLPAPER_IDS] ?: emptySet())
                    .filter { it.isNotEmpty() }
                    .toSet(),
                unlockedWallpaperIds = (preferences[Keys.UNLOCKED_WALLPAPER_IDS] ?: emptySet())
                    .filter { it.isNotEmpty() }
                    .toSet(),
                unlockedCardIds = (preferences[Keys.UNLOCKED_CARD_IDS] ?: emptySet())
                    .filter { it.isNotEmpty() }
                    .toSet(),
                cardAdProgress = parseProgress(preferences[Keys.CARD_AD_PROGRESS] ?: emptySet()),
                lastStandardClaimDate = preferences[Keys.LAST_STANDARD_CLAIM_DATE]
            )
        }

    suspend fun setThemeId(themeId: String) {
        context.appDataStore.edit { it[Keys.THEME] = themeId }
    }

    suspend fun setMusicEnabled(enabled: Boolean) {
        context.appDataStore.edit { it[Keys.MUSIC_ENABLED] = enabled }
    }

    /**
     * Seeds the ten free wallpaper ids on first launch, or tops the set back up
     * if a previously free asset was removed. Existing free ids are never
     * reshuffled when new wallpapers are added.
     */
    suspend fun ensureFreeWallpaperIds(availableIds: List<String>) {
        if (availableIds.isEmpty()) return
        context.appDataStore.edit { preferences ->
            val persisted = preferences[Keys.FREE_WALLPAPER_IDS] ?: emptySet()
            val resolved = WallpaperPolicy.resolveFreeIds(persisted, availableIds)
            if (resolved != persisted) {
                preferences[Keys.FREE_WALLPAPER_IDS] = resolved
            }
        }
    }

    /**
     * Permanently unlocks a premium wallpaper. This is only called from the
     * rewarded-ad SDK's reward-earned callback.
     */
    suspend fun unlockWallpaper(wallpaperId: String) {
        if (wallpaperId.isEmpty()) return
        context.appDataStore.edit { preferences ->
            val current = preferences[Keys.UNLOCKED_WALLPAPER_IDS] ?: emptySet()
            preferences[Keys.UNLOCKED_WALLPAPER_IDS] = current + wallpaperId
        }
    }

    /**
     * Records one confirmed rewarded-ad view for [cardId]. Returns true once the
     * required number of ads has been reached and the card is permanently
     * unlocked. Progress is always per card id.
     */
    suspend fun recordCardAdView(cardId: String, requiredAds: Int): Boolean {
        if (cardId.isEmpty()) return false
        var unlocked = false
        context.appDataStore.edit { preferences ->
            val current = preferences[Keys.UNLOCKED_CARD_IDS] ?: emptySet()
            if (cardId in current) {
                unlocked = true
                return@edit
            }
            val progress = parseProgress(preferences[Keys.CARD_AD_PROGRESS] ?: emptySet())
            val result = CardUnlockPolicy.applyReward(progress[cardId] ?: 0, requiredAds)
            if (result.unlocked) {
                preferences[Keys.UNLOCKED_CARD_IDS] = current + cardId
                preferences[Keys.CARD_AD_PROGRESS] = encodeProgress(progress - cardId)
                unlocked = true
            } else {
                preferences[Keys.CARD_AD_PROGRESS] =
                    encodeProgress(progress + (cardId to result.progress))
            }
        }
        return unlocked
    }

    /**
     * Claims exactly one Standard card for today's local calendar date. Missing
     * days never create retroactive claims; the date check only compares today
     * with the last successful claim date.
     */
    suspend fun claimDailyStandard(
        standardCardIds: List<String>,
        today: String = LocalDate.now().toString()
    ): DailyClaimResult {
        if (standardCardIds.isEmpty()) return DailyClaimResult.NoStandardCards
        var result: DailyClaimResult = DailyClaimResult.NoStandardCards
        context.appDataStore.edit { preferences ->
            val unlocked = preferences[Keys.UNLOCKED_CARD_IDS] ?: emptySet()
            val lastClaimDate = preferences[Keys.LAST_STANDARD_CLAIM_DATE]
            if (lastClaimDate == today) {
                result = DailyClaimResult.AlreadyClaimed
                return@edit
            }
            val next = standardCardIds.firstOrNull { it !in unlocked }
            if (next == null) {
                result = DailyClaimResult.CollectionComplete
                return@edit
            }
            preferences[Keys.UNLOCKED_CARD_IDS] = unlocked + next
            preferences[Keys.LAST_STANDARD_CLAIM_DATE] = today
            result = DailyClaimResult.Claimed(next)
        }
        return result
    }

    private fun parseProgress(raw: Set<String>): Map<String, Int> =
        raw.mapNotNull { entry ->
            val parts = entry.split("=")
            if (parts.size == 2) {
                val count = parts[1].toIntOrNull() ?: return@mapNotNull null
                if (parts[0].isBlank() || count < 0) null else parts[0] to count
            } else {
                null
            }
        }.toMap()

    private fun encodeProgress(map: Map<String, Int>): Set<String> =
        map.filterValues { it > 0 }
            .map { (key, value) -> "$key=$value" }
            .toSet()
}

data class AppSettings(
    val themeId: String = "crimson_romance",
    val musicEnabled: Boolean = true,
    val freeWallpaperIds: Set<String> = emptySet(),
    val unlockedWallpaperIds: Set<String> = emptySet(),
    val unlockedCardIds: Set<String> = emptySet(),
    val cardAdProgress: Map<String, Int> = emptyMap(),
    val lastStandardClaimDate: String? = null
) {
    fun isWallpaperFree(wallpaperId: String): Boolean = wallpaperId in freeWallpaperIds

    fun isWallpaperUnlocked(wallpaperId: String): Boolean =
        isWallpaperFree(wallpaperId) || wallpaperId in unlockedWallpaperIds

    fun isWallpaperLocked(wallpaperId: String): Boolean =
        !isWallpaperUnlocked(wallpaperId)

    fun isCardUnlocked(cardId: String): Boolean = cardId in unlockedCardIds

    fun cardAdProgress(cardId: String): Int = cardAdProgress[cardId] ?: 0
}
