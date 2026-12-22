package io.github.lucasbeluccibellini.nexora.launcher

import java.text.Normalizer
import java.util.Locale

/** Quantos apps cabem na tela inicial. */
const val MAX_FAVORITES = 5

private val DIACRITICS = Regex("\\p{Mn}+")

/** Texto sem acentos e em minúsculas, para "calendario" achar "Calendário". */
fun normalizeForSearch(text: String): String =
    Normalizer.normalize(text, Normalizer.Form.NFD)
        .replace(DIACRITICS, "")
        .lowercase(Locale.ROOT)
        .trim()

/**
 * Filtra [items] pelo nome. Quem começa com a busca vem primeiro, depois quem tem uma
 * palavra que começa com ela, depois o resto. A ordem original é mantida em cada grupo.
 */
fun <T> searchByLabel(items: List<T>, query: String, label: (T) -> String): List<T> {
    val needle = normalizeForSearch(query)
    if (needle.isEmpty()) return items
    return items
        .mapNotNull { item ->
            val name = normalizeForSearch(label(item))
            val rank = when {
                name.startsWith(needle) -> 0
                name.contains(" $needle") -> 1
                name.contains(needle) -> 2
                else -> return@mapNotNull null
            }
            rank to item
        }
        .sortedBy { it.first }
        .map { it.second }
}

/** Fixa ou remove [id]. Devolve null quando a tela inicial já está cheia. */
fun toggleFavorite(current: List<String>, id: String, max: Int = MAX_FAVORITES): List<String>? =
    when {
        id in current -> current - id
        current.size >= max -> null
        else -> current + id
    }
