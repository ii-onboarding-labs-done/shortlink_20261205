package com.example.shortlink.adapter.inbound.web

import com.example.shortlink.application.dto.DeactivateCommand
import com.example.shortlink.application.port.inbound.DeactivateLinkUseCase
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestHeader
import org.springframework.web.bind.annotation.RestController

data class DeactivateResponse(val code: String, val active: Boolean)

@RestController
class DeactivateController(
    private val useCase: DeactivateLinkUseCase,
) {
    @PostMapping("/links/{code}/deactivate")
    fun deactivate(@RequestHeader("X-Owner-Id") ownerId: String, @PathVariable code: String): DeactivateResponse {
        val result = useCase.execute(DeactivateCommand(ownerId, code))
        return DeactivateResponse(result.code, result.active)
    }
}
