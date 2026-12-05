package com.example.shortlink.domain.service

import java.security.SecureRandom

/**
 * Unpredictable short-code policy. The alphabet and length are configuration;
 * randomness is supplied (defaults to [SecureRandom]).
 */
class ShortCodeGenerator(
    private val alphabet: String,
    private val length: Int,
    private val random: SecureRandom = SecureRandom(),
) {
    init {
        require(alphabet.isNotEmpty()) { "alphabet must not be empty" }
        require(length > 0) { "length must be positive" }
    }

    fun generate(): String {
        val sb = StringBuilder(length)
        repeat(length) {
            sb.append(alphabet[random.nextInt(alphabet.length)])
        }
        return sb.toString()
    }
}
