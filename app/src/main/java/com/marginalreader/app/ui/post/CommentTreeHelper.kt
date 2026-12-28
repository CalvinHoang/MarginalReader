package com.marginalreader.app.ui.post

import com.marginalreader.app.domain.model.Comment
import com.marginalreader.app.domain.model.countRecursive
import org.jsoup.Jsoup

/** A single flattened row in a threaded comment list after applying collapse and search filters. */
data class VisibleCommentRow(
    val comment: Comment,
    val depth: Int,
    val isCollapsed: Boolean,
    val hiddenDescendantCount: Int,
)

/**
 * Pure tree-flattening and search helpers for threaded comments.
 * When [searchQuery] is non-blank, matching comments and all of their ancestors
 * are retained so replies keep their conversational context.
 */
object CommentTreeHelper {

    fun flattenVisible(
        comments: List<Comment>,
        collapsedIds: Set<Long>,
        searchQuery: String = "",
    ): List<VisibleCommentRow> {
        val needle = searchQuery.trim().lowercase()
        val filtered = if (needle.isEmpty()) comments else filterWithAncestors(comments, needle)
        val rows = mutableListOf<VisibleCommentRow>()
        fun walk(list: List<Comment>, depth: Int) {
            for (comment in list) {
                val collapsed = needle.isEmpty() && comment.id in collapsedIds
                val hiddenCount = if (collapsed) comment.children.countRecursive() else 0
                rows += VisibleCommentRow(
                    comment = comment,
                    depth = depth,
                    isCollapsed = collapsed,
                    hiddenDescendantCount = hiddenCount,
                )
                if (!collapsed) {
                    walk(comment.children, depth + 1)
                }
            }
        }
        walk(filtered, depth = 0)
        return rows
    }

    /** Returns the next index in [rows] strictly after [afterIndex] that is a top-level comment. */
    fun nextTopLevelIndex(rows: List<VisibleCommentRow>, afterIndex: Int): Int? {
        val start = (afterIndex + 1).coerceAtLeast(0)
        for (i in start until rows.size) {
            if (rows[i].depth == 0) return i
        }
        return null
    }

    private fun filterWithAncestors(comments: List<Comment>, needle: String): List<Comment> =
        comments.mapNotNull { comment ->
            val matchingChildren = filterWithAncestors(comment.children, needle)
            if (matches(comment, needle) || matchingChildren.isNotEmpty()) {
                comment.copy(children = matchingChildren)
            } else {
                null
            }
        }

    private fun matches(comment: Comment, needle: String): Boolean {
        if (comment.author.lowercase().contains(needle)) return true
        return Jsoup.parse(comment.contentHtml).text().lowercase().contains(needle)
    }
}
