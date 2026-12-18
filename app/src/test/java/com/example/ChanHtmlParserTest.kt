package com.example

import com.example.data.remote.PostDto
import com.example.domain.model.toThreadPosts
import com.example.util.ChanHtmlParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChanHtmlParserTest {

  @Test
  fun `parses quotelinks greentext and entities accurately`() {
    val html =
      """<a href="#p1001" class="quotelink">&gt;&gt;1001</a><br><span class="quote">&gt;be me</span><br>coding &amp; reading &quot;Kotlin&quot;"""
    val parsed = ChanHtmlParser.parseComment(html, opPostNo = 1001L)

    assertEquals(listOf(1001L), parsed.referencedPostIds)
    assertTrue(parsed.plainText.contains(">>1001 (OP)"))
    assertTrue(parsed.plainText.contains(">be me"))
    assertTrue(parsed.plainText.contains("coding & reading \"Kotlin\""))
  }

  @Test
  fun `computes reverse reply backlinks across thread posts`() {
    val op = PostDto(no = 500L, resto = 0L, sub = "Linux setup", com = "Post your desktop")
    val reply1 =
      PostDto(
        no = 501L,
        resto = 500L,
        com = """<a href="#p500" class="quotelink">&gt;&gt;500</a><br><span class="quote">&gt;nice</span>""",
      )
    val reply2 =
      PostDto(
        no = 502L,
        resto = 500L,
        com = """<a href="#p501" class="quotelink">&gt;&gt;501</a> agreed""",
      )

    val posts = listOf(op, reply1, reply2).toThreadPosts("g")
    assertEquals(listOf(501L), posts[0].repliedByPostIds)
    assertEquals(listOf(502L), posts[1].repliedByPostIds)
    assertTrue(posts[2].repliedByPostIds.isEmpty())
  }
}
