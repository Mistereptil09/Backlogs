package com.esgi_4al1_grp_9.backlogs.data.remote

private const val MEDIA = "/media/"

/**
 * RAWG serves resized copies of its images:
 * `https://media.rawg.io/media/games/618/x.jpg` -> `https://media.rawg.io/media/crop/600/400/games/618/x.jpg`
 * Works for `/media/games/...` and `/media/screenshots/...`. Other URLs are returned unchanged.
 */
fun rawgCroppedImageUrl(url: String): String {
    val start = url.indexOf(MEDIA)
    if (!url.startsWith("https://media.rawg.io") || start < 0) return url

    val path = url.substring(start + MEDIA.length)
    if (path.startsWith("crop/") || path.startsWith("resize/")) return url   // already resized

    return url.substring(0, start + MEDIA.length) + "crop/600/400/" + path
}
