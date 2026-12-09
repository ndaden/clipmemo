package com.danstudios.reelnotes.domain.util

import com.danstudios.reelnotes.domain.model.NoteCategory
import com.danstudios.reelnotes.domain.model.PlaceItem
import com.danstudios.reelnotes.domain.model.StepItem

/**
 * Extracts structured PlaceItem entries (restaurants, cafes, monuments, hotels)
 * from Travel / Spot notes when the remote backend hasn't populated `places[]` directly.
 */
object TravelPlaceDetector {

    private val CITY_IN_TITLE_REGEX = Regex(
        """(?:^|\s)(?:à|in|to|de|sur|around)\s+([A-ZÀ-ÖØ-Ý][A-Za-zÀ-ÖØ-öø-ÿ'-]{2,}(?:\s+[A-ZÀ-ÖØ-Ý][A-Za-zÀ-ÖØ-öø-ÿ'-]{2,})?)"""
    )

    // Matches common patterns in travel steps/takeaways:
    // e.g. "Visiter la Trattoria Da Enzo al 29 dans le quartier du Trastevere pour..."
    // e.g. "S'arrêter au Sant'Eustachio Il Caffè, près du Panthéon, pour..."
    // e.g. "Aller chez Giolitti sur la Via degli Uffici del Vicario pour..."
    // e.g. "1. Café de Flore (Saint-Germain) — ..."
    private val VERB_PREFIX_PLACE_REGEX = Regex(
        """^(?:Visiter(?:\s+la|\s+le|\s+l')?|Aller\s+chez|S'arrêter\s+(?:au|à\s+la|chez)|Découvrir(?:\s+le|\s+la|\s+l')?|Manger\s+(?:chez|au|à\s+la)|Tester(?:\s+le|\s+la)?|Visit|Go\s+to|Stop\s+by|Try)\s+([A-ZÀ-ÖØ-Ý][A-Za-zÀ-ÖØ-öø-ÿ0-9'’&.\-\s]{2,45}?)(?=\s+(?:dans\s+le|près\s+du|près\s+de|sur\s+la|sur\s+le|au\s+cœur|pour\s+|in\s+|near\s+|on\s+|for\s+)|[,(—\-]|$)"""
    )

    private val LEADING_PROPER_PLACE_REGEX = Regex(
        """^(?:\d+[.)]\s*)?([A-ZÀ-ÖØ-Ý][A-Za-zÀ-ÖØ-öø-ÿ0-9'’&.\-]{2,}(?:\s+[A-Za-zÀ-ÖØ-öø-ÿ0-9'’&.\-]{1,20}){0,5})\s*(?:\(([^)]+)\))?\s*(?:[:—\-]|pour\s+|est\s+idéal)"""
    )

    fun enrichPlacesIfMissing(
        category: NoteCategory,
        title: String,
        rawCaption: String,
        steps: List<StepItem>,
        keyTakeaways: List<String>,
        existingPlaces: List<PlaceItem>
    ): List<PlaceItem> {
        if (existingPlaces.isNotEmpty()) return existingPlaces
        val lowerTitle = title.lowercase()
        val isTravelOrSpots = category == NoteCategory.TRAVEL ||
            lowerTitle.contains("adresse") ||
            lowerTitle.contains("resto") ||
            lowerTitle.contains("spot") ||
            lowerTitle.contains("café") ||
            lowerTitle.contains("places")

        if (!isTravelOrSpots) return emptyList()

        val detectedCity = CITY_IN_TITLE_REGEX.find(title)?.groupValues?.get(1)?.trim()
        val found = linkedMapOf<String, PlaceItem>()

        // 1. Scan raw caption numbered items first (often cleanest: "1. Trattoria Da Enzo al 29 (Trastevere) pour...")
        val numberedCaptionRegex = Regex(
            """\b\d+[.)]\s*([A-ZÀ-ÖØ-Ý][^\n(:—\-]{2,55}?)(?=\s*\(|\s+pour\s+|\s*[:—\-]|[.!?]|$)\s*(?:\(([^)]{2,40})\))?\s*(?:pour\s+([^.\n]+)|[:—\-]\s*([^.\n]+))?"""
        )
        for (m in numberedCaptionRegex.findAll(rawCaption)) {
            val rawName = m.groupValues[1].trim()
            if (rawName.length in 3..45) {
                val area = m.groupValues[2].trim().ifEmpty { null }
                val note = m.groupValues[3].ifEmpty { m.groupValues[4] }.trim().ifEmpty { null }
                val cityLabel = listOfNotNull(area, detectedCity).distinct().joinToString(", ").ifEmpty { null }
                val query = listOfNotNull(rawName, area, detectedCity).distinct().joinToString(", ")
                found[rawName.lowercase()] = PlaceItem(
                    name = rawName,
                    cityOrArea = cityLabel,
                    addressOrQuery = query,
                    note = note?.replaceFirstChar { it.uppercase() }
                )
            }
        }

        // 2. Fallback to AI-generated steps / takeaways if rawCaption had no numbered places
        if (found.isEmpty()) {
            val candidates = steps.map { it.instruction } + keyTakeaways
            for (line in candidates) {
                val name = VERB_PREFIX_PLACE_REGEX.find(line)?.groupValues?.get(1)?.trim()
                    ?: LEADING_PROPER_PLACE_REGEX.find(line)?.groupValues?.get(1)?.trim()
                if (!name.isNullOrBlank() && name.length in 3..45) {
                    val key = name.lowercase()
                    if (key !in found) {
                        val query = listOfNotNull(name, detectedCity).joinToString(", ")
                        found[key] = PlaceItem(
                            name = name,
                            cityOrArea = detectedCity,
                            addressOrQuery = query,
                            note = line
                        )
                    }
                }
            }
        }

        return found.values.toList()
    }
}
