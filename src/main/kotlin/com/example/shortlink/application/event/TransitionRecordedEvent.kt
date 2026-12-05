package com.example.shortlink.application.event

import com.example.shortlink.domain.model.DeviceType
import com.example.shortlink.domain.model.TrafficSource
import java.time.Instant

/** Application event: a successful transition was decided and should be recorded. */
data class TransitionRecordedEvent(
    val requestId: String,
    val linkId: String,
    val occurredAt: Instant,
    val source: TrafficSource,
    val device: DeviceType,
)
