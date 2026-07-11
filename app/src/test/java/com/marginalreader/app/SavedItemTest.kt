package com.marginalreader.app

import com.marginalreader.app.domain.model.Post
import com.marginalreader.app.domain.model.SavedItemType
import com.marginalreader.app.domain.model.conversationIntervieweeName
import com.marginalreader.app.domain.model.conversationSearchQuery
import com.marginalreader.app.domain.model.savedItemType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SavedItemTest {

    @Test
    fun `extracts conversation interviewee from common titles`() {
        assertEquals("Marc Andreessen", post("My Conversation with Marc Andreessen").conversationIntervieweeName())
        assertEquals("Zadie Smith", post("Conversations with Tyler: Zadie Smith").conversationIntervieweeName())
        assertEquals("Patrick Collison", post("Patrick Collison, Conversations with Tyler").conversationIntervieweeName())
    }

    @Test
    fun `builds MR conversation search query`() {
        assertEquals("Marc Andreessen conversation", post("My Conversation with Marc Andreessen").conversationSearchQuery())
    }

    @Test
    fun `non conversation posts stay normal saved posts`() {
        val post = post("Assorted links")

        assertNull(post.conversationSearchQuery())
        assertEquals(SavedItemType.POST, post.savedItemType())
    }

    private fun post(title: String) = Post(
        link = "https://marginalrevolution.com/marginalrevolution/2026/07/test.html",
        title = title,
        author = "Tyler Cowen",
        publishedAt = null,
        categories = emptyList(),
        contentHtml = "",
        excerpt = "",
        commentCount = null,
    )
}
