package com.marginalreader.app

import android.os.Process
import com.marginalreader.app.data.remote.ApprovedUrls
import com.marginalreader.app.data.remote.MrClient
import com.marginalreader.app.feed.FeedCallerAuth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.IOException

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SecurityHardeningTest {

    @Test
    fun approvedUrlsAllowOnlyExpectedHttpsDomains() {
        assertTrue(ApprovedUrls.isApproved("https://marginalrevolution.com/feed"))
        assertTrue(ApprovedUrls.isApproved("https://www.marginalrevolution.com/marginalrevolution/2026/01/post.html"))
        assertTrue(ApprovedUrls.isApproved("https://conversationswithtyler.com/episodes/"))

        assertFalse(ApprovedUrls.isApproved("http://marginalrevolution.com/feed"))
        assertFalse(ApprovedUrls.isApproved("https://evil.example.com/feed"))
        assertFalse(ApprovedUrls.isApproved("https://marginalrevolution.com.evil.example.com/feed"))
        assertFalse(ApprovedUrls.isApproved("https://user:pass@marginalrevolution.com/feed"))
        assertFalse(ApprovedUrls.isApproved("file:///etc/hosts"))
        assertFalse(ApprovedUrls.isApproved(""))
    }

    @Test(expected = IOException::class)
    fun readBoundedStringRejectsOversizedResponses() {
        val data = ByteArray(1024) { 'a'.code.toByte() }
        MrClient.readBoundedString(ByteArrayInputStream(data), maxBytes = 512)
    }

    @Test
    fun readBoundedStringAcceptsWithinLimit() {
        val text = "hello marginal revolution"
        assertEquals(text, MrClient.readBoundedString(ByteArrayInputStream(text.toByteArray()), maxBytes = 512))
    }

    @Test
    fun feedCallerAuthAllowsSelfAndRejectsUnknownUid() {
        val context = RuntimeEnvironment.getApplication()
        assertTrue(FeedCallerAuth.isAuthorizedCaller(context, Process.myUid()))
        assertFalse(FeedCallerAuth.isAuthorizedCaller(context, Process.myUid() + 9999))
    }

    @Test(expected = SecurityException::class)
    fun feedCallerAuthThrowsForUnauthorizedUid() {
        val context = RuntimeEnvironment.getApplication()
        FeedCallerAuth.requireAuthorizedCaller(context, Process.myUid() + 9999)
    }
}
