package com.marginalreader.app

import com.marginalreader.app.data.remote.CommentsParser
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class CommentsParserTest {

    private val parser = CommentsParser(Json { ignoreUnknownKeys = true; isLenient = true })

    @Test
    fun `parses nested comment tree from data-json attribute`() {
        // Shape mirrors marginalrevolution.com's endless_thread markup: the whole
        // thread is JSON in a single data-json attribute, HTML-entity escaped.
        val page = """
            <html><body>
            <div class="comment_thread" data-json='[
              {"id":1,"author":"M","content":"&lt;p&gt;First!&lt;/p&gt;","date":"2026-07-04 17:57:49",
               "depth":0,"updoots":3,"downboops":1,"vote_total":2,"user_vote":null,
               "children":[
                 {"id":2,"author":"Reply Guy","content":"&lt;p&gt;Disagree.&lt;/p&gt;","date":"2026-07-04 18:00:00",
                  "depth":1,"updoots":0,"downboops":0,"vote_total":0,"user_vote":null}
               ]},
              {"id":3,"author":"Tyler Fan","content":"&lt;p&gt;Great post&lt;/p&gt;","date":"2026-07-04 19:00:00",
               "depth":0,"updoots":5,"downboops":0,"vote_total":5,"user_vote":null}
            ]'></div>
            </body></html>
        """.trimIndent()

        val comments = parser.parse(page)

        assertEquals(2, comments.size)
        assertEquals("M", comments[0].author)
        assertEquals(2, comments[0].voteTotal)
        assertEquals(1, comments[0].children.size)
        assertEquals("Reply Guy", comments[0].children[0].author)
        assertEquals("<p>Disagree.</p>", comments[0].children[0].contentHtml)
        assertEquals(17, comments[0].date?.hour)
    }

    @Test
    fun `returns empty list when page has no comment thread`() {
        assertEquals(emptyList<Any>(), parser.parse("<html><body><p>hi</p></body></html>"))
    }
}
