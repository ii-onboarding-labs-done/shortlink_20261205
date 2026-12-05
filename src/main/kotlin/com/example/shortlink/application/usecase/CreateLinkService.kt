package com.example.shortlink.application.usecase

import com.example.shortlink.application.dto.CreateLinkCommand
import com.example.shortlink.application.dto.CreateLinkResultDto
import com.example.shortlink.application.port.inbound.CreateLinkUseCase
import com.example.shortlink.application.port.outbound.CodeCollisionException
import com.example.shortlink.application.port.outbound.SaveLinkPort
import com.example.shortlink.domain.exception.CodeGenerationExhaustedException
import com.example.shortlink.domain.model.Link
import com.example.shortlink.domain.service.ShortCodeGenerator
import com.example.shortlink.domain.service.UrlPolicy
import java.time.Clock
import java.time.Duration
import java.time.Instant

class CreateLinkService(
    private val urlPolicy: UrlPolicy,
    private val codeGenerator: ShortCodeGenerator,
    private val saveLinkPort: SaveLinkPort,
    private val defaultTtl: Duration,
    private val shortBaseUrl: String,
    private val clock: Clock,
    private val maxAttempts: Int = 5,
) : CreateLinkUseCase {

    override fun execute(command: CreateLinkCommand): CreateLinkResultDto {
        val url = urlPolicy.validate(command.targetUrl)
        val ttl = command.ttl ?: defaultTtl
        val expiresAt = if (ttl.isZero || ttl.isNegative) null else Instant.now(clock).plus(ttl)

        repeat(maxAttempts) {
            val code = codeGenerator.generate()
            val link = Link(code, url, command.ownerId, expiresAt, active = true)
            try {
                saveLinkPort.create(link)
                return CreateLinkResultDto(code = code, shortUrl = "$shortBaseUrl$code")
            } catch (_: CodeCollisionException) {
                // retry with a new code
            }
        }
        throw CodeGenerationExhaustedException("Failed to allocate a unique code after $maxAttempts attempts")
    }
}
