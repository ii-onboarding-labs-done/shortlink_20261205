package com.example.shortlink.application.usecase

import com.example.shortlink.application.dto.RedirectCommand
import com.example.shortlink.application.dto.RedirectResultDto
import com.example.shortlink.application.dto.RefusalReason
import com.example.shortlink.application.event.TransitionRecordedEvent
import com.example.shortlink.application.port.inbound.RedirectUseCase
import com.example.shortlink.application.port.outbound.CounterPort
import com.example.shortlink.application.port.outbound.LinkReadPort
import com.example.shortlink.domain.model.Redirectability
import com.example.shortlink.domain.service.TransitionClassifier
import org.springframework.context.ApplicationEventPublisher
import java.time.Clock
import java.time.Instant

class RedirectService(
    private val linkReadPort: LinkReadPort,
    private val classifier: TransitionClassifier,
    private val publisher: ApplicationEventPublisher,
    private val counter: CounterPort,
    private val clock: Clock,
) : RedirectUseCase {

    override fun execute(command: RedirectCommand): RedirectResultDto {
        val link = linkReadPort.findByCode(command.code)
            ?: return refuse(RefusalReason.NOT_FOUND)

        val now: Instant = Instant.now(clock)
        return when (link.eligibility(now)) {
            Redirectability.Active -> {
                val device = classifier.classifyDevice(command.userAgent)
                val source = classifier.classifySource(command.referer)
                publisher.publishEvent(
                    TransitionRecordedEvent(
                        requestId = command.requestId,
                        linkId = link.code,
                        occurredAt = now,
                        source = source,
                        device = device,
                    ),
                )
                RedirectResultDto.Redirect(link.targetUrl.raw)
            }
            Redirectability.Expired -> refuse(RefusalReason.EXPIRED)
            Redirectability.Deactivated -> refuse(RefusalReason.DEACTIVATED)
        }
    }

    private fun refuse(reason: RefusalReason): RedirectResultDto.Refused {
        counter.increment("transitions.refused", mapOf("reason" to reason.name.lowercase()))
        return RedirectResultDto.Refused(reason)
    }
}
