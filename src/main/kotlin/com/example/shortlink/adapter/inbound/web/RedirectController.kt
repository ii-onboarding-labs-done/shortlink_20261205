package com.example.shortlink.adapter.inbound.web

import com.example.shortlink.application.dto.RedirectCommand
import com.example.shortlink.application.dto.RedirectResultDto
import com.example.shortlink.application.dto.RefusalReason
import com.example.shortlink.application.port.inbound.RedirectUseCase
import jakarta.servlet.http.HttpServletRequest
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RestController
import java.net.URI
import java.util.UUID

@RestController
class RedirectController(
    private val useCase: RedirectUseCase,
) {
    @GetMapping("/{code}")
    fun redirect(@PathVariable code: String, request: HttpServletRequest): ResponseEntity<Unit> {
        val requestId = request.getHeader("X-Request-Id") ?: UUID.randomUUID().toString()
        val result = useCase.execute(
            RedirectCommand(
                code = code,
                requestId = requestId,
                userAgent = request.getHeader("User-Agent"),
                referer = request.getHeader("Referer"),
            ),
        )
        return when (result) {
            is RedirectResultDto.Redirect ->
                ResponseEntity.status(HttpStatus.FOUND).location(URI.create(result.targetUrl)).build()
            is RedirectResultDto.Refused ->
                ResponseEntity.status(statusFor(result.reason)).build()
        }
    }

    private fun statusFor(reason: RefusalReason): HttpStatus = when (reason) {
        RefusalReason.NOT_FOUND -> HttpStatus.NOT_FOUND
        RefusalReason.EXPIRED, RefusalReason.DEACTIVATED -> HttpStatus.GONE
    }
}
