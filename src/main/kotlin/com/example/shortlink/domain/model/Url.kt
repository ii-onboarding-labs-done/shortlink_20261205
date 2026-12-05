package com.example.shortlink.domain.model

import java.net.URI

/**
 * Validated URL value object. Construction is restricted so that any [Url]
 * instance is guaranteed to have parsed successfully (syntactically).
 * Scheme/host security policy is applied separately by [UrlPolicy].
 */
class Url private constructor(
    val raw: String,
    val host: String?,
) {
    /** Safe representation for logging: host only, no path/query. */
    fun safe(): String = host ?: "[unparseable]"

    override fun equals(other: Any?): Boolean = other is Url && other.raw == raw
    override fun hashCode(): Int = raw.hashCode()
    override fun toString(): String = safe()

    companion object {
        /** Syntactic parse only: returns null if [raw] is not an absolute URI. */
        fun tryParse(raw: String): Url? {
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) return null
            return try {
                val uri = URI(trimmed)
                if (uri.scheme == null) return null
                val host = uri.host?.lowercase()
                Url(trimmed, host)
            } catch (_: Exception) {
                null
            }
        }

        /** Internal factory used by [UrlPolicy] after full validation. */
        internal fun ofValidated(raw: String, host: String?): Url = Url(raw.trim(), host)
    }
}
