package com.example.shortlink.application.port.inbound

import com.example.shortlink.application.dto.DeactivateCommand
import com.example.shortlink.application.dto.DeactivateResultDto

interface DeactivateLinkUseCase {
    fun execute(command: DeactivateCommand): DeactivateResultDto
}
