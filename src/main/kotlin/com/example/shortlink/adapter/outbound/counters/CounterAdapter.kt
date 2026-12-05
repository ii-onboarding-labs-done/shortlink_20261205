package com.example.shortlink.adapter.outbound.counters

import com.example.shortlink.application.port.outbound.CounterPort
import io.micrometer.core.instrument.Counter
import io.micrometer.core.instrument.MeterRegistry
import io.micrometer.core.instrument.Tag
import org.springframework.stereotype.Component

@Component
class CounterAdapter(
    private val registry: MeterRegistry,
) : CounterPort {

    override fun increment(name: String, tags: Map<String, String>) {
        Counter.builder(name)
            .tags(tags.map { (k, v) -> Tag.of(k, v) })
            .register(registry)
            .increment()
    }
}
