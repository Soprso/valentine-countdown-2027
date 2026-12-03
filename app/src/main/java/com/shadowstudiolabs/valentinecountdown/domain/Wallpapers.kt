package com.shadowstudiolabs.valentinecountdown.domain

import android.content.res.AssetManager
import java.security.MessageDigest

/** A standalone wallpaper discovered from the packaged wallpaper assets. */
data class Wallpaper(
    val id: String,
    val fileName: String,
    val assetPath: String,
    val mimeType: String,
    val displayName: String = wallpaperTitle(id)
)

/**
 * Discovers every supported wallpaper directly from the packaged assets so the
 * gallery never needs a hand-maintained list. JPG, JPEG, PNG and WebP are
 * accepted; files are ordered naturally by name (rose, rose2 … rose10).
 *
 * AVIF is intentionally not listed as a supported gallery format: Android only
 * decodes AVIF from API 31, while this app supports API 24+. Keeping it out of
 * the manifest avoids broken thumbnails and duplicate ids such as `pengu2`.
 */
object WallpaperRepository {
    private val mimeTypes = mapOf(
        "jpg" to "image/jpeg",
        "jpeg" to "image/jpeg",
        "png" to "image/png",
        "webp" to "image/webp"
    )

    fun discover(assetManager: AssetManager): List<Wallpaper> =
        runCatching {
            assetManager.list("wallpapers")
                .orEmpty()
                .asSequence()
                .filter { file -> file.substringAfterLast('.', "").lowercase() in mimeTypes }
                .map { file ->
                    val id = file.substringBeforeLast('.')
                    val extension = file.substringAfterLast('.').lowercase()
                    Wallpaper(
                        id = id,
                        fileName = file,
                        assetPath = "wallpapers/$file",
                        mimeType = mimeTypes.getValue(extension)
                    )
                }
                .sortedWith(wallpaperOrder)
                .toList()
        }.getOrDefault(emptyList())
}

/**
 * Free/premium rules for the wallpaper gallery.
 *
 * Exactly [FREE_COUNT] wallpapers are free. The initial selection is stable and
 * deterministic: it spreads the free picks across asset families and uses a
 * salted SHA-256 ordering inside each family. Once persisted by [AppDataStore],
 * the same ids remain free even when other assets are added or removed.
 */
object WallpaperPolicy {

    const val FREE_COUNT = 10

    private const val SELECTION_SALT = "valentine-free-v1:"

    fun familyOf(id: String): String =
        id.takeWhile { !it.isDigit() }.lowercase().ifBlank { id.lowercase() }

    fun selectFreeIds(
        availableIds: List<String>,
        count: Int = FREE_COUNT
    ): List<String> {
        if (availableIds.isEmpty() || count <= 0) return emptyList()
        val distinct = availableIds.distinct()
        val grouped = distinct.groupBy(::familyOf)
        val families = grouped.keys.sortedWith(
            compareBy({ selectionKey("family:$it") }, { it })
        )

        val picked = ArrayList<String>(count)
        for (family in families) {
            if (picked.size >= count) break
            val candidate = grouped.getValue(family)
                .sortedWith(compareBy({ selectionKey(it) }, { it }))
                .first()
            picked += candidate
        }
        if (picked.size < count) {
            val remaining = distinct
                .filterNot { it in picked }
                .sortedWith(compareBy({ selectionKey(it) }, { it }))
            picked += remaining.take(count - picked.size)
        }
        return picked.take(count)
    }

    /**
     * Keeps the already-persisted free ids and only tops up when a previously
     * free asset disappears. Adding new wallpapers never reshuffles the set.
     */
    fun resolveFreeIds(
        persistedIds: Set<String>,
        availableIds: List<String>,
        count: Int = FREE_COUNT
    ): Set<String> {
        val available = availableIds.distinct()
        if (available.isEmpty()) return persistedIds
        val valid = persistedIds.filter { it in available }.toSet()
        if (valid.size >= count) {
            return valid
                .sortedWith(compareBy({ selectionKey(it) }, { it }))
                .take(count)
                .toSet()
        }
        val additions = selectFreeIds(
            availableIds = available.filterNot { it in valid },
            count = count - valid.size
        )
        return valid + additions
    }

    fun isPremium(id: String, freeIds: Set<String>): Boolean = id !in freeIds

    fun isLocked(
        id: String,
        freeIds: Set<String>,
        unlockedIds: Set<String>
    ): Boolean = id !in freeIds && id !in unlockedIds

    private fun selectionKey(value: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest((SELECTION_SALT + value).toByteArray(Charsets.UTF_8))
            .toHex()

    private fun ByteArray.toHex(): String = joinToString("") { byte ->
        (byte.toInt() and 0xFF).toString(16).padStart(2, '0')
    }
}

private val wallpaperOrder = compareBy<Wallpaper>(
    { it.id.takeWhile { character -> !character.isDigit() }.lowercase() },
    {
        it.id.dropWhile { character -> !character.isDigit() }
            .takeWhile { character -> character.isDigit() }
            .toIntOrNull() ?: 0
    },
    { it.id.lowercase() }
)

private fun wallpaperTitle(fileName: String): String =
    fileName
        .replace('-', ' ')
        .replace('_', ' ')
        .replace(Regex("([A-Za-z])(\\d)"), "$1 $2")
        .replace(Regex("\\s+"), " ")
        .trim()
        .split(' ')
        .filter(String::isNotBlank)
        .joinToString(" ") { word ->
            word.replaceFirstChar { character ->
                if (character.isLowerCase()) character.titlecase() else character.toString()
            }
        }
