package com.example.shortlink.adapter.outbound.persistence

import com.example.shortlink.domain.model.DeviceType
import com.example.shortlink.domain.model.TrafficSource
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Index
import jakarta.persistence.Table
import java.time.Instant

@Entity
@Table(
    name = "transitions",
    indexes = [Index(name = "idx_transitions_link_occurred", columnList = "link_id,occurred_at")],
)
class TransitionEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null,

    @Column(name = "request_id", nullable = false)
    var requestId: String = "",

    @Column(name = "link_id", nullable = false)
    var linkId: String = "",

    @Column(name = "occurred_at", nullable = false)
    var occurredAt: Instant = Instant.EPOCH,

    @Enumerated(EnumType.STRING)
    @Column(name = "source", nullable = false)
    var source: TrafficSource = TrafficSource.EMPTY,

    @Enumerated(EnumType.STRING)
    @Column(name = "device", nullable = false)
    var device: DeviceType = DeviceType.EMPTY,
)
