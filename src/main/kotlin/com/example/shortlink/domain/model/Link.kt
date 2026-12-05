package com.example.shortlink.domain.model

import java.time.Instant

/**
 * Link aggregate. [targetUrl] and [expiresAt] are immutable after creation;
 * the only mutable state is [active] (deactivation is the sole allowed change).
 */
class Link(
    val code: String,
    val targetUrl: Url,
    val ownerId: String,
    val expiresAt: Instant?,
    active: Boolean,
) {
    var active: Boolean = active
        private set

    fun eligibility(now: Instant): Redirectability = when {
        !active -> Redirectability.Deactivated
        expiresAt != null && !now.isBefore(expiresAt) -> Redirectability.Expired
        else -> Redirectability.Active
    }

    /** Idempotent: deactivating an already-inactive link is a no-op. */
    fun deactivate() {
        active = false
    }

    fun isOwnedBy(candidateOwnerId: String): Boolean = ownerId == candidateOwnerId
}
