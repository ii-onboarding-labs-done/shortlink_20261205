package com.example.shortlink.adapter.outbound.persistence

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant

@Entity
@Table(name = "links")
class LinkEntity(
    @Id
    @Column(name = "code", nullable = false, unique = true)
    var code: String = "",

    @Column(name = "target_url", nullable = false, length = 2048)
    var targetUrl: String = "",

    @Column(name = "owner_id", nullable = false)
    var ownerId: String = "",

    @Column(name = "expires_at")
    var expiresAt: Instant? = null,

    @Column(name = "active", nullable = false)
    var active: Boolean = true,
)
