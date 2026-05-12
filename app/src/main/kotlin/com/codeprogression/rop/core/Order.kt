package com.codeprogression.rop.core

import java.time.OffsetDateTime
import java.util.UUID

/** Materialized order state built by applying [OrderEvent]s. */
data class Order(
    val id: UUID,
    val locationId: UUID,
    val status: String,
    val totalCents: Int,
    val createdAt: OffsetDateTime,
    val updatedAt: OffsetDateTime
)
