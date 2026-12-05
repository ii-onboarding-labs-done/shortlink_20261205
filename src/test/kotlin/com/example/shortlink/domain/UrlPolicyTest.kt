package com.example.shortlink.domain

import com.example.shortlink.domain.exception.InvalidUrlException
import com.example.shortlink.domain.service.UrlPolicy
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull

class UrlPolicyTest {
    private val policy = UrlPolicy(setOf("http", "https"))

    @Test
    fun `accepts ordinary public url`() {
        val url = policy.validate("https://example.com/path?q=1")
        assertEquals("example.com", url.host)
    }

    @Test
    fun `rejects javascript scheme`() {
        assertFailsWith<InvalidUrlException> { policy.validate("javascript:alert(1)") }
    }

    @Test
    fun `rejects data scheme`() {
        assertFailsWith<InvalidUrlException> { policy.validate("data:text/html,<h1>x</h1>") }
    }

    @Test
    fun `rejects metadata ip`() {
        assertFailsWith<InvalidUrlException> { policy.validate("http://169.254.169.254/latest/meta-data") }
    }

    @Test
    fun `rejects private ip`() {
        assertFailsWith<InvalidUrlException> { policy.validate("http://10.0.0.5/") }
    }

    @Test
    fun `rejects localhost`() {
        assertFailsWith<InvalidUrlException> { policy.validate("http://localhost:8080/") }
    }

    @Test
    fun `rejects unparseable`() {
        assertFailsWith<InvalidUrlException> { policy.validate("not a url") }
    }

    @Test
    fun `safe logging hides path and query`() {
        val url = policy.validate("https://example.com/secret?token=abc")
        assertNotNull(url)
        assertEquals("example.com", url.safe())
    }
}
