package com.example.shortlink.domain

import com.example.shortlink.domain.model.Link
import com.example.shortlink.domain.model.Redirectability
import com.example.shortlink.domain.model.Url
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LinkTest {
    private val url = Url.tryParse("https://example.com")!!
    private val now = Instant.parse("2026-01-01T00:00:00Z")

    @Test
    fun `active non-expired is redirectable`() {
        val link = Link("abc", url, "owner", null, active = true)
        assertEquals(Redirectability.Active, link.eligibility(now))
    }

    @Test
    fun `expired is Expired`() {
        val link = Link("abc", url, "owner", now.minusSeconds(1), active = true)
        assertEquals(Redirectability.Expired, link.eligibility(now))
    }

    @Test
    fun `deactivated is Deactivated`() {
        val link = Link("abc", url, "owner", null, active = false)
        assertEquals(Redirectability.Deactivated, link.eligibility(now))
    }

    @Test
    fun `deactivate is idempotent`() {
        val link = Link("abc", url, "owner", null, active = true)
        link.deactivate()
        link.deactivate()
        assertFalse(link.active)
    }

    @Test
    fun `ownership check`() {
        val link = Link("abc", url, "owner", null, active = true)
        assertTrue(link.isOwnedBy("owner"))
        assertFalse(link.isOwnedBy("other"))
    }
}
