package com.marginalreader.app.ui.post

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PostDeckHolderTest {

    @Test
    fun `bounds large lists around the tapped anchor link`() {
        val holder = PostDeckHolder()
        val all = (0 until 500).map { "https://example.com/post-$it" }
        val anchor = all[250]

        holder.setBounded(all, anchor, maxSize = 50)

        assertEquals(50, holder.links.size)
        assertTrue(anchor in holder.links)
    }

    @Test
    fun `keeps short lists unchanged`() {
        val holder = PostDeckHolder()
        val all = listOf("a", "b", "c")

        holder.setBounded(all, "b", maxSize = 50)

        assertEquals(all, holder.links)
    }
}
