package com.example.shortlink.application.port.outbound

import com.example.shortlink.domain.model.DeviceType
import com.example.shortlink.domain.model.TrafficSource
import java.time.Instant

/** Port input carrier for persisting a transition fact. */
data class TransitionRecordDto(
    val requestId: String,
    val linkId: String,
    val occurredAt: Instant,
    val source: TrafficSource,
    val device: DeviceType,
)
