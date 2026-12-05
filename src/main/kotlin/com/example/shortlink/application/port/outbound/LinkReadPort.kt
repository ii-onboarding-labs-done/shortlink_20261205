package com.example.shortlink.application.port.outbound

import com.example.shortlink.domain.model.Link

interface LinkReadPort {
    fun findByCode(code: String): Link?
}
