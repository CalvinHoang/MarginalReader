package com.marginalreader.app

import com.marginalreader.app.domain.model.ConversationEpisode
import com.marginalreader.app.domain.model.mrSearchQuery
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ConversationEpisodeTest {

    private fun episode(guest: String, title: String = "t") = ConversationEpisode(
        url = "https://conversationswithtyler.com/episodes/x",
        title = title,
        guest = guest,
        episodeNumber = null,
        dateText = "",
        description = "",
    )

    @Test
    fun `search query uses the guest name with the MR conversation suffix`() {
        assertEquals("Ken Burns conversation", episode(guest = "Ken Burns").mrSearchQuery())
    }

    @Test
    fun `blank guest falls back to the title`() {
        assertEquals("Some Episode conversation", episode(guest = " ", title = "Some Episode").mrSearchQuery())
    }

    @Test
    fun `no guest and no title yields no query so the button disables`() {
        assertNull(episode(guest = "", title = " ").mrSearchQuery())
    }
}
