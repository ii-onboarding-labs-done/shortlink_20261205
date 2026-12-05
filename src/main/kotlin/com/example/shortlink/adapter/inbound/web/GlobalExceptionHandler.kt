package com.example.shortlink.adapter.inbound.web

import com.example.shortlink.application.exception.LinkNotFoundException
import com.example.shortlink.domain.exception.CodeGenerationExhaustedException
import com.example.shortlink.domain.exception.InvalidUrlException
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice

data class ErrorResponse(val error: String, val message: String)

@RestControllerAdvice
class GlobalExceptionHandler {

    @ExceptionHandler(InvalidUrlException::class)
    fun invalidUrl(e: InvalidUrlException): ResponseEntity<ErrorResponse> =
        ResponseEntity.badRequest().body(ErrorResponse("invalid_url", e.message ?: "invalid url"))

    @ExceptionHandler(LinkNotFoundException::class)
    fun notFound(e: LinkNotFoundException): ResponseEntity<ErrorResponse> =
        ResponseEntity.status(HttpStatus.NOT_FOUND).body(ErrorResponse("not_found", e.message ?: "not found"))

    @ExceptionHandler(CodeGenerationExhaustedException::class)
    fun exhausted(e: CodeGenerationExhaustedException): ResponseEntity<ErrorResponse> =
        ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
            .body(ErrorResponse("code_exhausted", e.message ?: "could not allocate code"))
}
