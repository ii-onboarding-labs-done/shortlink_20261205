package com.example.shortlink.application.port.inbound

import com.example.shortlink.application.dto.RedirectCommand
import com.example.shortlink.application.dto.RedirectResultDto

interface RedirectUseCase {
    fun execute(command: RedirectCommand): RedirectResultDto
}
