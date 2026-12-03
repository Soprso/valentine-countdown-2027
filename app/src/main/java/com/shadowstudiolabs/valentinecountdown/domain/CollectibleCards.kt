package com.shadowstudiolabs.valentinecountdown.domain

import android.content.res.AssetManager

enum class CardRarity(
    val folder: String,
    val displayName: String,
    val frameAssetPath: String
) {
    STANDARD("standard", "Standard", "frames/Standard.png"),
    RARE("rare", "Rare", "frames/Rare.png"),
    EPIC("epic", "Epic", "frames/Epic.png"),
    LEGENDARY("legendary", "Legendary", "frames/Legendary.png"),
    MYTHIC("mythic", "Mythic", "frames/Mythic.png")
}

data class CollectibleCard(
    val id: String,
    val fileName: String,
    val rarity: CardRarity,
    val assetPath: String,
    val assetSignature: Long = 0L,
    val displayName: String = titleFromFileName(id)
)

private fun titleFromFileName(fileName: String): String =
    fileName
        .replace('-', ' ')
        .replace('_', ' ')
        .replace(Regex("\\s+"), " ")
        .trim()
        .split(' ')
        .filter(String::isNotBlank)
        .joinToString(" ") { word ->
            word.replaceFirstChar { character ->
                if (character.isLowerCase()) character.titlecase() else character.toString()
            }
        }

/**
 * Discovers artwork from the packaged assets rather than a manually maintained
 * Kotlin list. Empty or malformed folders simply contribute no cards.
 */
object CollectibleCardRepository {
    private val supportedExtensions = setOf("png", "jpg", "jpeg", "webp")

    fun discover(assetManager: AssetManager): List<CollectibleCard> =
        CardRarity.entries.flatMap { rarity ->
            runCatching {
                assetManager.list("cards/${rarity.folder}")
                    .orEmpty()
                    .asSequence()
                    .filter { file ->
                        supportedExtensions.contains(file.substringAfterLast('.', "").lowercase())
                    }
                    .sorted()
                    .map { file ->
                        val id = file.substringBeforeLast('.')
                        CollectibleCard(
                            id = id,
                            fileName = file,
                            rarity = rarity,
                            assetPath = "cards/${rarity.folder}/$file",
                            assetSignature = runCatching {
                                assetManager.open("cards/${rarity.folder}/$file").use { it.available().toLong() }
                            }.getOrDefault(0L)
                        )
                    }
                    .toList()
            }.getOrDefault(emptyList())
        }
}
