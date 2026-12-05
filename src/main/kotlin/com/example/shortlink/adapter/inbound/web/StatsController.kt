package com.example.shortlink.adapter.inbound.web

import com.example.shortlink.application.dto.GetStatsQuery
import com.example.shortlink.application.port.inbound.GetStatsUseCase
import com.example.shortlink.application.dto.DayCount
import com.example.shortlink.application.dto.DeviceCount
import com.example.shortlink.application.dto.SourceCount
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestHeader
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.time.Instant

data class DayCountResponse(val day: String, val count: Long)
data class CountResponse(val key: String, val count: Long)
data class LinkStatsResponse(
    val total: Long,
    val byDay: List<DayCountResponse>,
    val bySource: List<CountResponse>,
    val byDevice: List<CountResponse>,
)

@RestController
class StatsController(
    private val useCase: GetStatsUseCase,
) {
    @GetMapping("/links/{code}/stats")
    fun stats(
        @RequestHeader("X-Owner-Id") ownerId: String,
        @PathVariable code: String,
        @RequestParam(required = false) from: Instant?,
        @RequestParam(required = false) to: Instant?,
    ): LinkStatsResponse {
        val view = useCase.execute(GetStatsQuery(ownerId, code, from, to))
        return LinkStatsResponse(
            total = view.total,
            byDay = view.byDay.map { it.toResponse() },
            bySource = view.bySource.map { it.toResponse() },
            byDevice = view.byDevice.map { it.toResponse() },
        )
    }

    private fun DayCount.toResponse() = DayCountResponse(day.toString(), count)
    private fun SourceCount.toResponse() = CountResponse(source.name, count)
    private fun DeviceCount.toResponse() = CountResponse(device.name, count)
}
