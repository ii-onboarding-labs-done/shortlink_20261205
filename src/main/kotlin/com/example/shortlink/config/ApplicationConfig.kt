package com.example.shortlink.config

import com.example.shortlink.application.port.inbound.CreateLinkUseCase
import com.example.shortlink.application.port.inbound.DeactivateLinkUseCase
import com.example.shortlink.application.port.inbound.GetStatsUseCase
import com.example.shortlink.application.port.inbound.RedirectUseCase
import com.example.shortlink.application.port.outbound.CounterPort
import com.example.shortlink.application.port.outbound.LinkReadPort
import com.example.shortlink.application.port.outbound.SaveLinkPort
import com.example.shortlink.application.port.outbound.StatsQueryPort
import com.example.shortlink.application.usecase.CreateLinkService
import com.example.shortlink.application.usecase.DeactivateLinkService
import com.example.shortlink.application.usecase.GetStatsService
import com.example.shortlink.application.usecase.RedirectService
import com.example.shortlink.domain.service.ShortCodeGenerator
import com.example.shortlink.domain.service.TransitionClassifier
import com.example.shortlink.domain.service.UrlPolicy
import org.springframework.context.ApplicationEventPublisher
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import java.time.Clock
import java.time.Duration

@Configuration
class ApplicationConfig {

    @Bean
    fun clock(): Clock = Clock.systemUTC()

    @Bean
    fun urlPolicy(properties: ShortlinkProperties): UrlPolicy =
        UrlPolicy(properties.allowedSchemes.map { it.lowercase() }.toSet())

    @Bean
    fun shortCodeGenerator(properties: ShortlinkProperties): ShortCodeGenerator =
        ShortCodeGenerator(properties.code.alphabet, properties.code.length)

    @Bean
    fun transitionClassifier(properties: ShortlinkProperties): TransitionClassifier =
        TransitionClassifier(properties.ruHosts.map { it.lowercase() }.toSet())

    @Bean
    fun createLinkService(
        urlPolicy: UrlPolicy,
        generator: ShortCodeGenerator,
        saveLinkPort: SaveLinkPort,
        properties: ShortlinkProperties,
        clock: Clock,
    ): CreateLinkUseCase = CreateLinkService(
        urlPolicy = urlPolicy,
        codeGenerator = generator,
        saveLinkPort = saveLinkPort,
        defaultTtl = Duration.ofSeconds(properties.defaultTtlSeconds),
        shortBaseUrl = properties.shortBaseUrl,
        clock = clock,
    )

    @Bean
    fun redirectService(
        linkReadPort: LinkReadPort,
        classifier: TransitionClassifier,
        publisher: ApplicationEventPublisher,
        counter: CounterPort,
        clock: Clock,
    ): RedirectUseCase = RedirectService(linkReadPort, classifier, publisher, counter, clock)

    @Bean
    fun getStatsService(linkReadPort: LinkReadPort, statsQueryPort: StatsQueryPort): GetStatsUseCase =
        GetStatsService(linkReadPort, statsQueryPort)

    @Bean
    fun deactivateLinkService(linkReadPort: LinkReadPort, saveLinkPort: SaveLinkPort): DeactivateLinkUseCase =
        DeactivateLinkService(linkReadPort, saveLinkPort)
}
