package com.example.shortlink.application.usecase

import com.example.shortlink.application.dto.GetStatsQuery
import com.example.shortlink.application.dto.LinkStatsView
import com.example.shortlink.application.exception.LinkNotFoundException
import com.example.shortlink.application.port.inbound.GetStatsUseCase
import com.example.shortlink.application.port.outbound.LinkReadPort
import com.example.shortlink.application.port.outbound.StatsQueryPort

class GetStatsService(
    private val linkReadPort: LinkReadPort,
    private val statsQueryPort: StatsQueryPort,
) : GetStatsUseCase {

    override fun execute(query: GetStatsQuery): LinkStatsView {
        val link = linkReadPort.findByCode(query.code)
        if (link == null || !link.isOwnedBy(query.ownerId)) {
            throw LinkNotFoundException("Link not found")
        }
        val linkId = link.code
        return LinkStatsView(
            total = statsQueryPort.countTotal(linkId, query.from, query.to),
            byDay = statsQueryPort.countByDay(linkId, query.from, query.to),
            bySource = statsQueryPort.countBySource(linkId, query.from, query.to),
            byDevice = statsQueryPort.countByDevice(linkId, query.from, query.to),
        )
    }
}
