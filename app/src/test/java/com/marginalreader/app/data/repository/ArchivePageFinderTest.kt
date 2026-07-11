package com.marginalreader.app.data.repository

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ArchivePageFinderTest {

    @Test
    fun `finds a one-page archive`() = runBlocking {
        assertLastPageFound(expectedLastPage = 1)
    }

    @Test
    fun `finds an exact power-of-two boundary`() = runBlocking {
        assertLastPageFound(expectedLastPage = 4_096)
    }

    @Test
    fun `finds a non-power-of-two boundary`() = runBlocking {
        assertLastPageFound(expectedLastPage = 3_000)
    }

    @Test
    fun `probes upward from a known floor in few requests`() = runBlocking {
        val probes = mutableListOf<Int>()

        val actual = findLastArchivePageFrom(2_400) { page ->
            probes += page
            page <= 2_530
        }

        assertEquals(2_530, actual)
        assertTrue(
            "Expected a short upward probe, but probed ${probes.size} pages: $probes",
            probes.size <= 16,
        )
    }

    @Test
    fun `floor equal to the last page still resolves`() = runBlocking {
        val actual = findLastArchivePageFrom(2_500) { page -> page <= 2_500 }
        assertEquals(2_500, actual)
    }

    @Test
    fun `stale floor beyond the archive falls back to the full search`() = runBlocking {
        val actual = findLastArchivePageFrom(3_000) { page -> page <= 2_500 }
        assertEquals(2_500, actual)
    }

    private suspend fun assertLastPageFound(expectedLastPage: Int) {
        val probes = mutableListOf<Int>()

        val actual = findLastArchivePage { page ->
            probes += page
            page <= expectedLastPage
        }

        assertEquals(expectedLastPage, actual)
        assertTrue(
            "Expected a logarithmic search, but probed ${probes.size} pages: $probes",
            probes.size <= MAX_PROBES,
        )
    }

    private companion object {
        const val MAX_PROBES = 32
    }
}
