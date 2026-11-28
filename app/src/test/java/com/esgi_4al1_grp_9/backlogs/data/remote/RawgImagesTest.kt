package com.esgi_4al1_grp_9.backlogs.data.remote

import org.junit.Assert.assertEquals
import org.junit.Test

class RawgImagesTest {

    @Test
    fun gameImageIsCropped() {
        assertEquals(
            "https://media.rawg.io/media/crop/600/400/games/618/618c2031a07bbff6b4f611f10b6bcdbc.jpg",
            rawgCroppedImageUrl("https://media.rawg.io/media/games/618/618c2031a07bbff6b4f611f10b6bcdbc.jpg")
        )
    }

    @Test
    fun screenshotImageIsCropped() {
        assertEquals(
            "https://media.rawg.io/media/crop/600/400/screenshots/a7c/a.jpg",
            rawgCroppedImageUrl("https://media.rawg.io/media/screenshots/a7c/a.jpg")
        )
    }

    @Test
    fun alreadyResizedOrForeignUrlsAreUnchanged() {
        val cropped = "https://media.rawg.io/media/crop/600/400/games/618/x.jpg"
        val resized = "https://media.rawg.io/media/resize/640/-/games/618/x.jpg"
        val other = "https://example.com/media/games/x.jpg"
        assertEquals(cropped, rawgCroppedImageUrl(cropped))
        assertEquals(resized, rawgCroppedImageUrl(resized))
        assertEquals(other, rawgCroppedImageUrl(other))
    }
}
