package com.example.shortlink.adapter.inbound.web

import com.example.shortlink.application.dto.CreateLinkCommand
import com.example.shortlink.application.port.inbound.CreateLinkUseCase
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestHeader
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.net.URI
import java.time.Duration

data class CreateLinkRequest(val targetUrl: String, val ttlSeconds: Long? = null)
data class CreateLinkResponse(val code: String, val shortUrl: String)

@RestController
@RequestMapping("/links")
class LinkController(
    private val useCase: CreateLinkUseCase,
) {
    @PostMapping
    fun create(@RequestHeader("X-Owner-Id") ownerId: String, @RequestBody request: CreateLinkRequest): ResponseEntity<CreateLinkResponse> {
        val result = useCase.execute(
            CreateLinkCommand(
                ownerId = ownerId,
                targetUrl = request.targetUrl,
                ttl = request.ttlSeconds?.let { Duration.ofSeconds(it) },
            ),
        )
        return ResponseEntity.created(URI.create(result.shortUrl))
            .body(CreateLinkResponse(result.code, result.shortUrl))
    }
}
