package com.codeprogression.rop.core

import com.fasterxml.jackson.annotation.JsonProperty
import java.time.OffsetDateTime
import java.util.UUID

/** The types of mutations that can occur on an order. */
enum class OrderEventType {
    CREATE, UPDATE, CANCEL
}

/**
 * Message envelope published to and consumed from the Pulsar order-events topic.
 *
 * Each event is uniquely identified by [eventId] for deduplication.
 * The [timestamp] field is used to detect and discard stale out-of-order updates.
 */
data class OrderEvent(
    @JsonProperty("eventId") val eventId: UUID,
    @JsonProperty("orderId") val orderId: UUID,
    @JsonProperty("locationId") val locationId: UUID,
    @JsonProperty("type") val type: OrderEventType,
    @JsonProperty("payload") val payload: Map<String, Any?> = emptyMap(),
    @JsonProperty("timestamp") val timestamp: OffsetDateTime
)
