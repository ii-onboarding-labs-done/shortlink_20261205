package com.example.shortlink.adapter.outbound.persistence

import com.example.shortlink.application.dto.DayCount
import com.example.shortlink.application.dto.DeviceCount
import com.example.shortlink.application.dto.SourceCount
import com.example.shortlink.application.port.outbound.StatsQueryPort
import com.example.shortlink.domain.model.DeviceType
import com.example.shortlink.domain.model.TrafficSource
import jakarta.persistence.EntityManager
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@Component
class StatsQueryAdapter(
    private val entityManager: EntityManager,
) : StatsQueryPort {

    @Transactional(readOnly = true)
    override fun countTotal(linkId: String, from: Instant?, to: Instant?): Long {
        val range = rangeClause(from, to)
        val query = entityManager.createQuery(
            "select count(t) from TransitionEntity t where t.linkId = :linkId ${range.sql}",
            java.lang.Long::class.java,
        )
        query.setParameter("linkId", linkId)
        range.bind(query)
        return (query.singleResult ?: 0L).toLong()
    }

    @Transactional(readOnly = true)
    override fun countByDay(linkId: String, from: Instant?, to: Instant?): List<DayCount> {
        val range = rangeClause(from, to)
        // Bucket by UTC day in Kotlin to stay database-agnostic.
        val query = entityManager.createQuery(
            "select t.occurredAt from TransitionEntity t where t.linkId = :linkId ${range.sql}",
            Instant::class.java,
        )
        query.setParameter("linkId", linkId)
        range.bind(query)
        return query.resultList
            .groupingBy { it.atZone(ZoneOffset.UTC).toLocalDate() }
            .eachCount()
            .map { (day, count) -> DayCount(day, count.toLong()) }
            .sortedBy { it.day }
    }

    @Transactional(readOnly = true)
    override fun countBySource(linkId: String, from: Instant?, to: Instant?): List<SourceCount> {
        val range = rangeClause(from, to)
        val query = entityManager.createQuery(
            "select t.source, count(t) from TransitionEntity t where t.linkId = :linkId ${range.sql} group by t.source",
            Array<Any>::class.java,
        )
        query.setParameter("linkId", linkId)
        range.bind(query)
        return query.resultList.map { row -> SourceCount(row[0] as TrafficSource, (row[1] as Long)) }
    }

    @Transactional(readOnly = true)
    override fun countByDevice(linkId: String, from: Instant?, to: Instant?): List<DeviceCount> {
        val range = rangeClause(from, to)
        val query = entityManager.createQuery(
            "select t.device, count(t) from TransitionEntity t where t.linkId = :linkId ${range.sql} group by t.device",
            Array<Any>::class.java,
        )
        query.setParameter("linkId", linkId)
        range.bind(query)
        return query.resultList.map { row -> DeviceCount(row[0] as DeviceType, (row[1] as Long)) }
    }

    private data class Range(val sql: String, val from: Instant?, val to: Instant?) {
        fun bind(q: jakarta.persistence.Query) {
            from?.let { q.setParameter("from", it) }
            to?.let { q.setParameter("to", it) }
        }
    }

    private fun rangeClause(from: Instant?, to: Instant?): Range {
        val parts = mutableListOf<String>()
        if (from != null) parts += "and t.occurredAt >= :from"
        if (to != null) parts += "and t.occurredAt < :to"
        return Range(parts.joinToString(" "), from, to)
    }
}
