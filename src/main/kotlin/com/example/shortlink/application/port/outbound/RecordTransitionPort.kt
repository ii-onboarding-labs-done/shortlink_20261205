package com.example.shortlink.application.port.outbound

import com.example.shortlink.application.port.outbound.TransitionRecordDto

interface RecordTransitionPort {
    fun record(record: TransitionRecordDto)
}
