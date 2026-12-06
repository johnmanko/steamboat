package com.johnmanko.app.steamboat.ui.inbox

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FavoriteSectionsTest {
    @Test
    fun theHeaderSitsAboveTheFirstFavorite() {
        assertTrue(showFavoritesHeader(index = 0, pinned = true, previousPinned = null))
        assertFalse(showFavoritesHeader(index = 1, pinned = true, previousPinned = true))
        assertFalse(showFavoritesHeader(index = 0, pinned = false, previousPinned = null))
    }

    @Test
    fun theDividerSitsBelowTheLastFavorite() {
        assertTrue(showFavoritesDivider(pinned = true, nextPinned = false, atEnd = false))
        assertTrue(showFavoritesDivider(pinned = true, nextPinned = null, atEnd = true))
        assertFalse(showFavoritesDivider(pinned = true, nextPinned = true, atEnd = false))
        assertFalse(showFavoritesDivider(pinned = true, nextPinned = null, atEnd = false))
        assertFalse(showFavoritesDivider(pinned = false, nextPinned = false, atEnd = true))
    }
}
