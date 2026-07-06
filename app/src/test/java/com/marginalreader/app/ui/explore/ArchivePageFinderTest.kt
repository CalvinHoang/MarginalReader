package com.marginalreader.app.ui.explore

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
