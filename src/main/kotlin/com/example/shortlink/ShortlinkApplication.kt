package com.example.shortlink

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.context.properties.ConfigurationPropertiesScan
import org.springframework.boot.runApplication

@SpringBootApplication
@ConfigurationPropertiesScan
class ShortlinkApplication

fun main(args: Array<String>) {
    runApplication<ShortlinkApplication>(*args)
}
