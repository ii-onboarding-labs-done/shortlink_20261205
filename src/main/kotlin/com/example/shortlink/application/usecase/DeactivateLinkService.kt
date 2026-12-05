package com.example.shortlink.application.usecase

import com.example.shortlink.application.dto.DeactivateCommand
import com.example.shortlink.application.dto.DeactivateResultDto
import com.example.shortlink.application.exception.LinkNotFoundException
import com.example.shortlink.application.port.inbound.DeactivateLinkUseCase
import com.example.shortlink.application.port.outbound.LinkReadPort
import com.example.shortlink.application.port.outbound.SaveLinkPort

class DeactivateLinkService(
    private val linkReadPort: LinkReadPort,
    private val saveLinkPort: SaveLinkPort,
) : DeactivateLinkUseCase {

    override fun execute(command: DeactivateCommand): DeactivateResultDto {
        val link = linkReadPort.findByCode(command.code)
        if (link == null || !link.isOwnedBy(command.ownerId)) {
            throw LinkNotFoundException("Link not found")
        }
        link.deactivate()
        saveLinkPort.save(link)
        return DeactivateResultDto(code = link.code, active = link.active)
    }
}
