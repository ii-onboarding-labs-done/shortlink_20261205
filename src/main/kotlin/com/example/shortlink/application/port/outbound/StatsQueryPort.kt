package com.example.shortlink.application.port.outbound

import com.example.shortlink.application.dto.DayCount
import com.example.shortlink.application.dto.DeviceCount
import com.example.shortlink.application.dto.SourceCount
import java.time.Instant

interface StatsQueryPort {
    fun countTotal(linkId: String, from: Instant?, to: Instant?): Long
    fun countByDay(linkId: String, from: Instant?, to: Instant?): List<DayCount>
    fun countBySource(linkId: String, from: Instant?, to: Instant?): List<SourceCount>
    fun countByDevice(linkId: String, from: Instant?, to: Instant?): List<DeviceCount>
}
