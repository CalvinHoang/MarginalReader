package com.marginalreader.app.ui.post

import com.marginalreader.app.domain.model.Comment
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CommentTreeHelperTest {

    private val tree = listOf(
        comment(
            id = 1,
            author = "Alice",
            html = "<p>Top comment about housing.</p>",
            children = listOf(
                comment(
                    id = 2,
                    author = "Bob",
                    html = "<p>Reply about zoning.</p>",
                    children = listOf(
                        comment(id = 3, author = "Carol", html = "<p>Deep reply mentioning Tokyo.</p>"),
                    ),
                ),
            ),
        ),
        comment(id = 4, author = "Dave", html = "<p>Second top-level comment.</p>"),
    )

    @Test
    fun `flattens full tree depth-first when nothing is collapsed`() {
        val rows = CommentTreeHelper.flattenVisible(tree, collapsedIds = emptySet())
        assertEquals(listOf(1L, 2L, 3L, 4L), rows.map { it.comment.id })
        assertEquals(listOf(0, 1, 2, 0), rows.map { it.depth })
        assertTrue(rows.none { it.isCollapsed })
    }

    @Test
    fun `collapsing a parent hides descendants and counts them`() {
        val rows = CommentTreeHelper.flattenVisible(tree, collapsedIds = setOf(1L))
        assertEquals(listOf(1L, 4L), rows.map { it.comment.id })
        assertTrue(rows[0].isCollapsed)
        assertEquals(2, rows[0].hiddenDescendantCount)
        assertFalse(rows[1].isCollapsed)
    }

    @Test
    fun `search preserves ancestor chain for matching nested reply`() {
        val rows = CommentTreeHelper.flattenVisible(tree, collapsedIds = setOf(1L), searchQuery = "Tokyo")
        assertEquals(listOf(1L, 2L, 3L), rows.map { it.comment.id })
        assertEquals(listOf(0, 1, 2), rows.map { it.depth })
    }

    @Test
    fun `nextTopLevelIndex jumps over nested replies`() {
        val rows = CommentTreeHelper.flattenVisible(tree, collapsedIds = emptySet())
        assertEquals(3, CommentTreeHelper.nextTopLevelIndex(rows, afterIndex = 0))
        assertEquals(3, CommentTreeHelper.nextTopLevelIndex(rows, afterIndex = 1))
        assertNull(CommentTreeHelper.nextTopLevelIndex(rows, afterIndex = 3))
    }

    private fun comment(
        id: Long,
        author: String,
        html: String,
        children: List<Comment> = emptyList(),
    ) = Comment(
        id = id,
        author = author,
        date = null,
        contentHtml = html,
        upvotes = 0,
        downvotes = 0,
        voteTotal = 0,
        children = children,
    )
}
