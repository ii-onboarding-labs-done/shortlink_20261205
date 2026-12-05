package com.example.shortlink.config

import org.slf4j.LoggerFactory
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.scheduling.annotation.EnableAsync
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor
import java.util.concurrent.ThreadPoolExecutor

@Configuration
@EnableAsync
class AsyncConfig {

    private val log = LoggerFactory.getLogger(javaClass)

    @Bean(name = ["transitionExecutor"])
    fun transitionExecutor(): ThreadPoolTaskExecutor {
        val executor = ThreadPoolTaskExecutor()
        executor.corePoolSize = 2
        executor.maxPoolSize = 8
        executor.queueCapacity = 1000
        executor.setThreadNamePrefix("transition-")
        // Discard + log on saturation; NEVER CallerRunsPolicy (would block the redirect thread).
        executor.setRejectedExecutionHandler { task, _ ->
            log.warn("Transition recording queue saturated; discarding a transition fact: {}", task)
        }
        executor.initialize()
        return executor
    }
}
