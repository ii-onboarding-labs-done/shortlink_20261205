package com.example.shortlink.application.dto

data class DeactivateCommand(
    val ownerId: String,
    val code: String,
)

data class DeactivateResultDto(
    val code: String,
    val active: Boolean,
)
