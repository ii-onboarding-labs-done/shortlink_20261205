package com.example.shortlink.adapter.outbound.persistence

import com.example.shortlink.domain.model.Link
import com.example.shortlink.domain.model.Url
import org.springframework.stereotype.Component

@Component
class LinkEntityMapper {
    fun toEntity(link: Link): LinkEntity = LinkEntity(
        code = link.code,
        targetUrl = link.targetUrl.raw,
        ownerId = link.ownerId,
        expiresAt = link.expiresAt,
        active = link.active,
    )

    fun toDomain(entity: LinkEntity): Link = Link(
        code = entity.code,
        targetUrl = Url.tryParse(entity.targetUrl) ?: Url.ofValidated(entity.targetUrl, null),
        ownerId = entity.ownerId,
        expiresAt = entity.expiresAt,
        active = entity.active,
    )
}
