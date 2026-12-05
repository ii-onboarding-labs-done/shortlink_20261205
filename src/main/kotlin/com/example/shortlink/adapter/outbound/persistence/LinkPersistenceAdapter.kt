package com.example.shortlink.adapter.outbound.persistence

import com.example.shortlink.application.port.outbound.CodeCollisionException
import com.example.shortlink.application.port.outbound.LinkReadPort
import com.example.shortlink.application.port.outbound.SaveLinkPort
import com.example.shortlink.domain.model.Link
import jakarta.persistence.EntityManager
import jakarta.persistence.PersistenceException
import org.hibernate.exception.ConstraintViolationException
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional

@Component
class LinkPersistenceAdapter(
    private val repository: LinkJpaRepository,
    private val mapper: LinkEntityMapper,
    private val entityManager: EntityManager,
) : SaveLinkPort, LinkReadPort {

    private fun isConstraintViolation(e: Throwable): Boolean {
        var cause: Throwable? = e
        while (cause != null) {
            if (cause is ConstraintViolationException) return true
            cause = cause.cause
        }
        return false
    }

    @Transactional
    override fun create(link: Link): Link {
        try {
            entityManager.persist(mapper.toEntity(link))
            entityManager.flush()
        } catch (e: PersistenceException) {
            if (isConstraintViolation(e)) throw CodeCollisionException("Code collision for '${link.code}'", e)
            throw e
        }
        return link
    }

    @Transactional
    override fun save(link: Link): Link {
        repository.save(mapper.toEntity(link))
        return link
    }

    @Transactional(readOnly = true)
    override fun findByCode(code: String): Link? =
        repository.findById(code).map(mapper::toDomain).orElse(null)
}
