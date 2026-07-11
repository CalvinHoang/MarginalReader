package com.marginalreader.app.data.repository

/** Finds the final valid WordPress page with logarithmic existence checks. */
internal suspend fun findLastArchivePage(
    pageExists: suspend (Int) -> Boolean,
): Int {
    check(pageExists(1)) { "The archive feed is unavailable" }

    var low = 1
    var high = 2
    while (pageExists(high)) {
        low = high
        check(high <= Int.MAX_VALUE / 2) { "Archive page range is too large" }
        high *= 2
    }

    while (low + 1 < high) {
        val midpoint = low + (high - low) / 2
        if (pageExists(midpoint)) low = midpoint else high = midpoint
    }
    return low
}

/**
 * Finds the final valid page starting from a page already known to exist.
 * The archive only grows, so probing upward from the last known count costs
 * a handful of requests instead of a full search from page 1. Falls back to
 * the full search if the floor unexpectedly no longer exists.
 */
internal suspend fun findLastArchivePageFrom(
    knownExistingPage: Int,
    pageExists: suspend (Int) -> Boolean,
): Int {
    if (knownExistingPage <= 1 || !pageExists(knownExistingPage)) {
        return findLastArchivePage(pageExists)
    }

    var low = knownExistingPage
    var step = 16
    var high = low + step
    while (pageExists(high)) {
        low = high
        check(high <= Int.MAX_VALUE / 2) { "Archive page range is too large" }
        step *= 2
        high = low + step
    }

    while (low + 1 < high) {
        val midpoint = low + (high - low) / 2
        if (pageExists(midpoint)) low = midpoint else high = midpoint
    }
    return low
}
