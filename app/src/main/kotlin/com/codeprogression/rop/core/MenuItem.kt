package com.codeprogression.rop.core

import java.time.OffsetDateTime
import java.util.UUID

/** An individual item on a [Menu] with a price in cents. */
data class MenuItem(
    val id: UUID,
    val menuId: UUID,
    val name: String,
    val description: String?,
    val priceCents: Int,
    val active: Boolean,
    val createdAt: OffsetDateTime,
    val updatedAt: OffsetDateTime
)
