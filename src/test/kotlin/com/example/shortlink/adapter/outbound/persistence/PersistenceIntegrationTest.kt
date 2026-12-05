package com.example.shortlink.adapter.outbound.persistence

import com.example.shortlink.application.port.outbound.CodeCollisionException
import com.example.shortlink.application.port.outbound.TransitionRecordDto
import com.example.shortlink.domain.model.DeviceType
import com.example.shortlink.domain.model.Link
import com.example.shortlink.domain.model.TrafficSource
import com.example.shortlink.domain.model.Url
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import org.testcontainers.containers.PostgreSQLContainer
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers
import java.time.Instant

@Testcontainers
@SpringBootTest
class PersistenceIntegrationTest {

    companion object {
        @Container
        @JvmStatic
        val postgres = PostgreSQLContainer("postgres:latest")

        @DynamicPropertySource
        @JvmStatic
        fun props(registry: DynamicPropertyRegistry) {
            registry.add("spring.datasource.url") { postgres.jdbcUrl }
            registry.add("spring.datasource.username") { postgres.username }
            registry.add("spring.datasource.password") { postgres.password }
        }
    }

    @Autowired lateinit var linkAdapter: LinkPersistenceAdapter
    @Autowired lateinit var transitionAdapter: TransitionPersistenceAdapter
    @Autowired lateinit var statsAdapter: StatsQueryAdapter

    private fun link(code: String) = Link(code, Url.tryParse("https://example.com")!!, "owner", null, true)

    @Test
    fun `create then read back`() {
        linkAdapter.create(link("read1"))
        val found = linkAdapter.findByCode("read1")
        assertEquals("owner", found!!.ownerId)
    }

    @Test
    fun `duplicate code maps to collision`() {
        linkAdapter.create(link("dup1"))
        assertThrows(CodeCollisionException::class.java) { linkAdapter.create(link("dup1")) }
    }

    @Test
    fun `record and aggregate`() {
        linkAdapter.create(link("agg1"))
        val base = Instant.parse("2026-03-01T10:00:00Z")
        transitionAdapter.record(TransitionRecordDto("r1", "agg1", base, TrafficSource.RUSSIA, DeviceType.MOBILE))
        transitionAdapter.record(TransitionRecordDto("r2", "agg1", base.plusSeconds(60), TrafficSource.OTHER, DeviceType.DESKTOP))
        assertEquals(2L, statsAdapter.countTotal("agg1", null, null))
        assertEquals(2, statsAdapter.countBySource("agg1", null, null).size)
        assertEquals(2, statsAdapter.countByDevice("agg1", null, null).size)
    }
}
