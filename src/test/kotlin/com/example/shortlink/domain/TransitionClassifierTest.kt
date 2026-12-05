package com.example.shortlink.domain

import com.example.shortlink.domain.model.DeviceType
import com.example.shortlink.domain.model.TrafficSource
import com.example.shortlink.domain.service.TransitionClassifier
import kotlin.test.Test
import kotlin.test.assertEquals

class TransitionClassifierTest {
    private val classifier = TransitionClassifier(setOf("vk.com"))

    @Test
    fun `absent signals are EMPTY`() {
        assertEquals(DeviceType.EMPTY, classifier.classifyDevice(null))
        assertEquals(TrafficSource.EMPTY, classifier.classifySource(null))
    }

    @Test
    fun `unparseable referer is UNKNOWN`() {
        assertEquals(TrafficSource.UNKNOWN, classifier.classifySource("not a url"))
    }

    @Test
    fun `ru tld is RUSSIA`() {
        assertEquals(TrafficSource.RUSSIA, classifier.classifySource("https://yandex.ru/search"))
    }

    @Test
    fun `configured ru host is RUSSIA`() {
        assertEquals(TrafficSource.RUSSIA, classifier.classifySource("https://vk.com/feed"))
    }

    @Test
    fun `other host is OTHER`() {
        assertEquals(TrafficSource.OTHER, classifier.classifySource("https://google.com/"))
    }

    @Test
    fun `mobile user agent`() {
        assertEquals(DeviceType.MOBILE, classifier.classifyDevice("Mozilla/5.0 (iPhone) Mobile Safari"))
    }

    @Test
    fun `tablet user agent`() {
        assertEquals(DeviceType.TABLET, classifier.classifyDevice("Mozilla/5.0 (iPad) Tablet"))
    }

    @Test
    fun `desktop user agent`() {
        assertEquals(DeviceType.DESKTOP, classifier.classifyDevice("Mozilla/5.0 (Windows NT 10.0)"))
    }
}
