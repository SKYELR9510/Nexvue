package com.silva.nexvue.data

private val ytVideo = Regex("""^https?://i\d?\.ytimg\.com/(?:vi|vi_webp)/([A-Za-z0-9_-]{6,})/""")
private val googleSize = Regex("""=(?:[wshp]\d+[^/?#]*)$""")

/**
 * Carátulas nítidas: YouTube entrega miniaturas pequeñas (a veces 168×94) que se ven pixeladas al
 * ampliarlas. Devuelve las variantes en alta resolución en orden de preferencia; la última es siempre
 * la URL original, por si las otras no existen para ese video.
 */
internal fun artworkCandidates(url: String?): List<String> {
    if (url.isNullOrBlank()) return emptyList()
    ytVideo.find(url)?.let { match ->
        val id = match.groupValues[1]
        return listOf(
            "https://i.ytimg.com/vi/$id/maxresdefault.jpg",
            "https://i.ytimg.com/vi/$id/hq720.jpg",
            url,
        ).distinct()
    }
    if (("googleusercontent.com" in url || "ggpht.com" in url) && googleSize.containsMatchIn(url)) {
        return listOf(url.replace(googleSize, "=w720-h720-l90-rj"), url).distinct()
    }
    return listOf(url)
}

/** Mejor URL para usar sin respaldo (notificación, Android Auto): solo reescrituras seguras. */
internal fun sharpArtwork(url: String?): String? =
    if (url != null && ytVideo.containsMatchIn(url)) url else artworkCandidates(url).firstOrNull() ?: url
