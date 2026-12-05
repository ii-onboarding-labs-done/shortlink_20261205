package com.example.shortlink.adapter.outbound.persistence

import com.example.shortlink.application.port.outbound.RecordTransitionPort
import com.example.shortlink.application.port.outbound.TransitionRecordDto
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional

@Component
class TransitionPersistenceAdapter(
    private val repository: TransitionJpaRepository,
) : RecordTransitionPort {

    @Transactional
    override fun record(record: TransitionRecordDto) {
        repository.save(
            TransitionEntity(
                requestId = record.requestId,
                linkId = record.linkId,
                occurredAt = record.occurredAt,
                source = record.source,
                device = record.device,
            ),
        )
    }
}
