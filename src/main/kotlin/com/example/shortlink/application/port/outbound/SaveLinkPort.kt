package com.example.shortlink.application.port.outbound

import com.example.shortlink.domain.model.Link

interface SaveLinkPort {
    /** Insert a new link. Throws [CodeCollisionException] on unique-code violation. */
    fun create(link: Link): Link

    /** Update an existing link (by code). */
    fun save(link: Link): Link
}
