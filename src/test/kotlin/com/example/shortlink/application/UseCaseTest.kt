package com.example.shortlink.application

import com.example.shortlink.application.dto.CreateLinkCommand
import com.example.shortlink.application.dto.RedirectCommand
import com.example.shortlink.application.dto.RedirectResultDto
import com.example.shortlink.application.dto.RefusalReason
import com.example.shortlink.application.dto.DeactivateCommand
import com.example.shortlink.application.dto.GetStatsQuery
import com.example.shortlink.application.exception.LinkNotFoundException
import com.example.shortlink.application.event.TransitionRecordedEvent
import com.example.shortlink.application.port.outbound.CodeCollisionException
import com.example.shortlink.application.port.outbound.CounterPort
import com.example.shortlink.application.port.outbound.LinkReadPort
import com.example.shortlink.application.port.outbound.RecordTransitionPort
import com.example.shortlink.application.port.outbound.SaveLinkPort
import com.example.shortlink.application.port.outbound.StatsQueryPort
import com.example.shortlink.application.dto.DayCount
import com.example.shortlink.application.dto.SourceCount
import com.example.shortlink.application.dto.DeviceCount
import com.example.shortlink.application.port.outbound.TransitionRecordDto
import com.example.shortlink.application.usecase.CreateLinkService
import com.example.shortlink.application.usecase.DeactivateLinkService
import com.example.shortlink.application.usecase.GetStatsService
import com.example.shortlink.application.usecase.RedirectService
import com.example.shortlink.application.usecase.TransitionRecordedEventHandler
import com.example.shortlink.domain.exception.InvalidUrlException
import com.example.shortlink.domain.model.DeviceType
import com.example.shortlink.domain.model.Link
import com.example.shortlink.domain.model.TrafficSource
import com.example.shortlink.domain.model.Url
import com.example.shortlink.domain.service.ShortCodeGenerator
import com.example.shortlink.domain.service.TransitionClassifier
import com.example.shortlink.domain.service.UrlPolicy
import org.springframework.context.ApplicationEventPublisher
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

private val FIXED = Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC)

private class InMemorySavePort : SaveLinkPort {
    val store = mutableMapOf<String, Link>()
    var failCollisions = 0
    override fun create(link: Link): Link {
        if (failCollisions > 0) { failCollisions--; throw CodeCollisionException("collision") }
        if (store.containsKey(link.code)) throw CodeCollisionException("collision")
        store[link.code] = link
        return link
    }
    override fun save(link: Link): Link { store[link.code] = link; return link }
}

private class ReadPort(private val save: InMemorySavePort) : LinkReadPort {
    override fun findByCode(code: String): Link? = save.store[code]
}

private class CapturingPublisher : ApplicationEventPublisher {
    val events = mutableListOf<Any>()
    override fun publishEvent(event: Any) { events += event }
}

private class RecordingCounter : CounterPort {
    val counters = mutableListOf<Pair<String, Map<String, String>>>()
    override fun increment(name: String, tags: Map<String, String>) { counters += name to tags }
}

private class FakeStats : StatsQueryPort {
    override fun countTotal(linkId: String, from: Instant?, to: Instant?): Long = 3
    override fun countByDay(linkId: String, from: Instant?, to: Instant?): List<DayCount> = emptyList()
    override fun countBySource(linkId: String, from: Instant?, to: Instant?): List<SourceCount> = emptyList()
    override fun countByDevice(linkId: String, from: Instant?, to: Instant?): List<DeviceCount> = emptyList()
}

class UseCaseTest {
    private val policy = UrlPolicy(setOf("http", "https"))
    private val generator = ShortCodeGenerator("abc123", 6)
    private val save = InMemorySavePort()
    private val read = ReadPort(save)
    private val counter = RecordingCounter()

    private fun createService() = CreateLinkService(
        policy, generator, save, Duration.ofDays(7), "http://s/", FIXED,
    )

    @Test
    fun `create success`() {
        val result = createService().execute(CreateLinkCommand("owner", "https://example.com"))
        assertTrue(save.store.containsKey(result.code))
    }

    @Test
    fun `create retries on collision`() {
        save.failCollisions = 2
        val result = createService().execute(CreateLinkCommand("owner", "https://example.com"))
        assertTrue(save.store.containsKey(result.code))
    }

    @Test
    fun `create rejects invalid url`() {
        assertFailsWith<InvalidUrlException> {
            createService().execute(CreateLinkCommand("owner", "javascript:alert(1)"))
        }
    }

    @Test
    fun `redirect active publishes event`() {
        val pub = CapturingPublisher()
        val svc = RedirectService(read, TransitionClassifier(emptySet()), pub, counter, FIXED)
        val link = Link("abc123", Url.tryParse("https://example.com")!!, "owner", null, true)
        save.store["abc123"] = link
        val result = svc.execute(RedirectCommand("abc123", "req-1"))
        assertTrue(result is RedirectResultDto.Redirect)
        assertEquals(1, pub.events.filterIsInstance<TransitionRecordedEvent>().size)
    }

    @Test
    fun `redirect not found`() {
        val svc = RedirectService(read, TransitionClassifier(emptySet()), CapturingPublisher(), counter, FIXED)
        val result = svc.execute(RedirectCommand("missing", "req-1"))
        assertEquals(RefusalReason.NOT_FOUND, (result as RedirectResultDto.Refused).reason)
        assertTrue(counter.counters.any { it.first == "transitions.refused" })
    }

    @Test
    fun `redirect expired`() {
        val svc = RedirectService(read, TransitionClassifier(emptySet()), CapturingPublisher(), counter, FIXED)
        save.store["abc123"] = Link("abc123", Url.tryParse("https://example.com")!!, "o", FIXED.instant().minusSeconds(1), true)
        val result = svc.execute(RedirectCommand("abc123", "req-1"))
        assertEquals(RefusalReason.EXPIRED, (result as RedirectResultDto.Refused).reason)
    }

    @Test
    fun `deactivate non-owner is not found`() {
        save.store["abc123"] = Link("abc123", Url.tryParse("https://example.com")!!, "owner", null, true)
        val svc = DeactivateLinkService(read, save)
        assertFailsWith<LinkNotFoundException> {
            svc.execute(DeactivateCommand("other", "abc123"))
        }
    }

    @Test
    fun `deactivate owner idempotent`() {
        save.store["abc123"] = Link("abc123", Url.tryParse("https://example.com")!!, "owner", null, true)
        val svc = DeactivateLinkService(read, save)
        svc.execute(DeactivateCommand("owner", "abc123"))
        svc.execute(DeactivateCommand("owner", "abc123"))
        assertEquals(false, save.store["abc123"]!!.active)
    }

    @Test
    fun `stats non-owner is not found`() {
        save.store["abc123"] = Link("abc123", Url.tryParse("https://example.com")!!, "owner", null, true)
        val svc = GetStatsService(read, FakeStats())
        assertFailsWith<LinkNotFoundException> { svc.execute(GetStatsQuery("other", "abc123")) }
    }

    @Test
    fun `event handler records and increments`() {
        val recorded = mutableListOf<TransitionRecordDto>()
        val recordPort = object : RecordTransitionPort {
            override fun record(record: TransitionRecordDto) { recorded += record }
        }
        val handler = TransitionRecordedEventHandler(recordPort, counter)
        handler.on(TransitionRecordedEvent("req", "abc", FIXED.instant(), TrafficSource.EMPTY, DeviceType.EMPTY))
        assertEquals(1, recorded.size)
        assertTrue(counter.counters.any { it.first == "transitions.success" })
    }
}
