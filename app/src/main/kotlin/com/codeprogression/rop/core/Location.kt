package com.codeprogression.rop.core

import java.time.OffsetDateTime
import java.util.UUID

/** A physical restaurant location belonging to a [Restaurant]. */
data class Location(
    val id: UUID,
    val restaurantId: UUID,
    val name: String,
    val address: String?,
    val createdAt: OffsetDateTime,
    val updatedAt: OffsetDateTime
)
