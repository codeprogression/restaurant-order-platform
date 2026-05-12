package com.codeprogression.rop.messaging

import com.codeprogression.rop.core.OrderEvent
import com.codeprogression.rop.core.OrderEventType
import com.codeprogression.rop.db.OrderDAO
import com.fasterxml.jackson.databind.ObjectMapper
import com.codahale.metrics.MetricRegistry
import org.slf4j.LoggerFactory

/**
 * Processes [OrderEvent]s received from the Pulsar consumer.
 *
 * Responsibilities:
 * - **Deduplication**: skips events whose [OrderEvent.eventId] is already in the `order_events` table.
 * - **Idempotent upsert**: applies event to the `orders` table via ON CONFLICT.
 * - **Metrics**: increments DropWizard counters for processed, duplicate, and error events
 *   (visible at the admin `/metrics` endpoint on port 8081).
 */
class OrderSyncProcessor(
    private val orderDao: OrderDAO,
    private val objectMapper: ObjectMapper,
    private val metrics: MetricRegistry
) {

    private val log = LoggerFactory.getLogger(OrderSyncProcessor::class.java)

    private val processedCounter = metrics.counter("order-events.processed")
    private val duplicateCounter = metrics.counter("order-events.duplicates")
    private val errorCounter = metrics.counter("order-events.errors")

    /** Process a single order event. Skips duplicates, upserts order state, and records the event. */
    fun process(event: OrderEvent) {
        try {
            if (orderDao.eventAlreadyProcessed(event.eventId)) {
                log.debug("Duplicate event skipped: eventId={}", event.eventId)
                duplicateCounter.inc()
                return
            }

            val status = when (event.type) {
                OrderEventType.CREATE -> "CREATED"
                OrderEventType.UPDATE -> "UPDATED"
                OrderEventType.CANCEL -> "CANCELLED"
            }

            val totalCents = (event.payload["totalCents"] as? Number)?.toInt() ?: 0

            orderDao.upsert(event.orderId, event.locationId, status, totalCents)

            val payloadJson = objectMapper.writeValueAsString(event.payload)
            orderDao.recordEvent(
                event.eventId,
                event.orderId,
                event.locationId,
                event.type.name,
                payloadJson,
                event.timestamp
            )

            log.info(
                "Processed order event: eventId={} orderId={} type={}",
                event.eventId, event.orderId, event.type
            )
            processedCounter.inc()
        } catch (e: Exception) {
            log.error("Error processing order event: eventId={}", event.eventId, e)
            errorCounter.inc()
            throw e
        }
    }
}
