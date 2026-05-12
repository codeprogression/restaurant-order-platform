package com.codeprogression.rop.core

import java.time.OffsetDateTime
import java.util.UUID

/** Top-level tenant entity representing a restaurant brand. */
data class Restaurant(
    val id: UUID,
    val name: String,
    val createdAt: OffsetDateTime,
    val updatedAt: OffsetDateTime
)
