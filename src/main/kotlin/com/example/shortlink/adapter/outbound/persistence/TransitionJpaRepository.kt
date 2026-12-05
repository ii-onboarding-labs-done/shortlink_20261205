package com.example.shortlink.adapter.outbound.persistence

import org.springframework.data.jpa.repository.JpaRepository

interface TransitionJpaRepository : JpaRepository<TransitionEntity, Long>
