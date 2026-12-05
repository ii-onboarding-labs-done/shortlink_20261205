package com.example.shortlink.application.exception

/** Raised when a link is absent or not owned by the caller (ownership not disclosed). */
class LinkNotFoundException(message: String) : RuntimeException(message)
