package com.example.shortlink.application.dto

import com.example.shortlink.domain.model.DeviceType
import com.example.shortlink.domain.model.TrafficSource
import java.time.Instant
import java.time.LocalDate

data class DayCount(val day: LocalDate, val count: Long)
data class SourceCount(val source: TrafficSource, val count: Long)
data class DeviceCount(val device: DeviceType, val count: Long)

data class GetStatsQuery(
    val ownerId: String,
    val code: String,
    val from: Instant? = null,
    val to: Instant? = null,
)

data class LinkStatsView(
    val total: Long,
    val byDay: List<DayCount>,
    val bySource: List<SourceCount>,
    val byDevice: List<DeviceCount>,
)
