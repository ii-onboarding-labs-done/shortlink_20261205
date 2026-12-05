package com.example.shortlink.application.dto

import java.time.Duration

data class CreateLinkCommand(
    val ownerId: String,
    val targetUrl: String,
    val ttl: Duration? = null,
)

data class CreateLinkResultDto(
    val code: String,
    val shortUrl: String,
)
