package com.example.shortlink.domain.model

/** Verdict for whether an existing link may be redirected right now. */
sealed interface Redirectability {
    data object Active : Redirectability
    data object Deactivated : Redirectability
    data object Expired : Redirectability
}
