package com.example.shortlink.application.port.inbound

import com.example.shortlink.application.dto.GetStatsQuery
import com.example.shortlink.application.dto.LinkStatsView

interface GetStatsUseCase {
    fun execute(query: GetStatsQuery): LinkStatsView
}
