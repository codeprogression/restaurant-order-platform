package com.codeprogression.rop.core

import java.time.OffsetDateTime
import java.util.UUID

/** A menu offered at a [Location]. Can be active or inactive. */
data class Menu(
    val id: UUID,
    val locationId: UUID,
    val name: String,
    val active: Boolean,
    val createdAt: OffsetDateTime,
    val updatedAt: OffsetDateTime
)
