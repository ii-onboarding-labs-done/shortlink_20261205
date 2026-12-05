package com.example.shortlink.application.dto

data class RedirectCommand(
    val code: String,
    val requestId: String,
    val userAgent: String? = null,
    val referer: String? = null,
)

sealed interface RedirectResultDto {
    data class Redirect(val targetUrl: String) : RedirectResultDto
    data class Refused(val reason: RefusalReason) : RedirectResultDto
}

enum class RefusalReason {
    NOT_FOUND,
    EXPIRED,
    DEACTIVATED,
}
