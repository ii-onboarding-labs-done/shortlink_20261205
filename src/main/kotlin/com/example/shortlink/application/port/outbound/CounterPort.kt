package com.example.shortlink.application.port.outbound

/** Business counter port (approximate/analytics metrics). */
interface CounterPort {
    fun increment(name: String, tags: Map<String, String> = emptyMap())
}
