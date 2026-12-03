package com.silva.nexvue.data

import java.text.Normalizer
import java.util.Locale

private val videoLabels = Regex(
    """\s*[\[(](?:official\s+(?:music\s+)?video|official\s+audio|official\s+visualizer|official\s+lyric\s+video|""" +
        """music\s+video|lyric\s+video|lyrics?|visualizer|audio|video|video\s+oficial|audio\s+oficial|""" +
        """videoclip(?:\s+oficial)?|letra|con\s+letra|hd|4k)[\])]""",
    RegexOption.IGNORE_CASE,
)
private val artistSplit = Regex("""\s*(?:,|&|\band\b|\by\b|\bx\b|\bfeat\.?|\bft\.?)\s*""", RegexOption.IGNORE_CASE)
private val dashed = Regex("""^(.+?)\s+[-–—|]\s+(.+)$""")

/** Nombre de artista sin el sufijo « - Topic» de los canales automáticos. */
internal fun cleanArtist(artist: String): String = artist.replace(Regex("""\s*-\s*Topic$""", RegexOption.IGNORE_CASE), "").trim()

/**
 * Título legible: YouTube suele publicar «Artista - Canción (Official Video)». Si la parte antes del
 * guion nombra al artista, se quita porque ya aparece debajo; también las etiquetas de formato.
 */
internal fun displayTitle(title: String, artist: String): String {
    var result = title.replace(videoLabels, "").trim()
    val match = dashed.find(result)
    if (match != null) {
        val (left, right) = match.destructured
        val names = cleanArtist(artist).split(artistSplit).map(::fold).filter { it.length >= 2 }
        val leftKey = fold(left)
        if (names.isNotEmpty() && names.any { it in leftKey }) result = right.trim()
    }
    return result.trim(' ', '-', '–', '—', '|').ifBlank { title }
}

internal fun fold(value: String): String =
    Normalizer.normalize(value, Normalizer.Form.NFD).replace(Regex("\\p{M}"), "").lowercase(Locale.ROOT).trim()

internal val Track.shownTitle: String get() = displayTitle(title, artist)
internal val Track.shownArtist: String get() = cleanArtist(artist)

/** Nombres individuales del artista («ROSÉ & Bruno Mars» → rose, bruno mars), normalizados. */
internal fun artistNames(artist: String): List<String> =
    cleanArtist(artist).split(artistSplit).map(::fold).filter { it.length >= 2 }
