package com.example.shortlink.application.port.outbound

class CodeCollisionException(message: String, cause: Throwable? = null) : RuntimeException(message, cause)
