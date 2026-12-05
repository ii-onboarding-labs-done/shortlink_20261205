package com.example.shortlink.application.usecase

import com.example.shortlink.application.event.TransitionRecordedEvent
import com.example.shortlink.application.port.outbound.CounterPort
import com.example.shortlink.application.port.outbound.RecordTransitionPort
import com.example.shortlink.application.port.outbound.TransitionRecordDto
import org.slf4j.LoggerFactory
import org.springframework.context.event.EventListener
import org.springframework.scheduling.annotation.Async
import org.springframework.stereotype.Component

@Component
class TransitionRecordedEventHandler(
    private val recordTransitionPort: RecordTransitionPort,
    private val counter: CounterPort,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    @Async("transitionExecutor")
    @EventListener
    fun on(event: TransitionRecordedEvent) {
        try {
            recordTransitionPort.record(
                TransitionRecordDto(
                    requestId = event.requestId,
                    linkId = event.linkId,
                    occurredAt = event.occurredAt,
                    source = event.source,
                    device = event.device,
                ),
            )
            counter.increment("transitions.success")
        } catch (e: Exception) {
            log.warn("Failed to record transition requestId={} linkId={}: {}", event.requestId, event.linkId, e.message)
        }
    }
}
