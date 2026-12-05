package com.example.shortlink.config

import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties(prefix = "shortlink")
data class ShortlinkProperties(
    val code: Code = Code(),
    val defaultTtlSeconds: Long = 31_536_000,
    val maxUrlLength: Int = 2048,
    val allowedSchemes: List<String> = listOf("http", "https"),
    val ruHosts: List<String> = emptyList(),
    val shortBaseUrl: String = "http://localhost:8080/",
) {
    data class Code(
        val alphabet: String = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789",
        val length: Int = 7,
    )
}
