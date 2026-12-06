package com.johnmanko.app.steamboat.ui.inbox

/** Favorited threads are grouped first. The header belongs on the first one. */
fun showFavoritesHeader(index: Int, pinned: Boolean, previousPinned: Boolean?): Boolean =
    pinned && (index == 0 || previousPinned == false)

/**
 * The divider belongs after the last favorited thread.
 * A missing neighbor only counts as the end when the list has finished loading.
 */
fun showFavoritesDivider(pinned: Boolean, nextPinned: Boolean?, atEnd: Boolean): Boolean =
    pinned && (nextPinned == false || (nextPinned == null && atEnd))
