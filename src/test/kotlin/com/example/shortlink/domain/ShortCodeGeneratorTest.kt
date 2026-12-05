package com.example.shortlink.domain

import com.example.shortlink.domain.service.ShortCodeGenerator
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class ShortCodeGeneratorTest {
    private val alphabet = "abc123"

    @Test
    fun `respects length and alphabet`() {
        val generator = ShortCodeGenerator(alphabet, 7)
        val code = generator.generate()
        assertEquals(7, code.length)
        assertTrue(code.all { it in alphabet })
    }

    @Test
    fun `does not produce a trivially sequential set`() {
        val generator = ShortCodeGenerator(alphabet, 8)
        val codes = (1..20).map { generator.generate() }
        assertTrue(codes.toSet().size > 15)
        assertNotEquals(codes.sorted(), codes)
    }
}
