package com.codeprogression.rop.messaging

import com.codeprogression.rop.core.OrderEvent

/**
 * Processes [OrderEvent]s received from the Pulsar consumer.
 *
 * Responsibilities: deduplication by eventId, stale-event detection,
 * idempotent upsert of order state, and metrics tracking.
 * Full implementation in the next step.
 */
class OrderSyncProcessor {

    /** Process a single order event. Skips duplicates and stale updates. */
    fun process(event: OrderEvent) {
        // TODO: implement dedup, upsert, and metrics
    }
}
