package com.example.shortlink.application.port.inbound

import com.example.shortlink.application.dto.CreateLinkCommand
import com.example.shortlink.application.dto.CreateLinkResultDto

interface CreateLinkUseCase {
    fun execute(command: CreateLinkCommand): CreateLinkResultDto
}
