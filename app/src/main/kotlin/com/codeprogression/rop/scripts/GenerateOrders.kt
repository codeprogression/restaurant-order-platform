package com.codeprogression.rop.scripts

import com.codeprogression.rop.config.PulsarConfig
import com.codeprogression.rop.core.OrderEvent
import com.codeprogression.rop.core.OrderEventType
import com.codeprogression.rop.messaging.OrderEventProducer
import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import java.time.OffsetDateTime
import java.util.UUID

/**
 * Standalone script that publishes sample order events to the local Pulsar topic.
 *
 * Usage: run with the app already started and Docker services up.
 * Watch the app logs for "Processed order event" and "Duplicate event skipped".
 * Verify with: `psql -h localhost -U rop -d restaurant_order_platform -c "SELECT * FROM orders"`
 *
 * Requires a valid locationId from the database. Pass one as the first argument,
 * or the script will generate events with a random locationId (which will still
 * be processed but won't have a foreign key match for queries).
 */
fun main(args: Array<String>) {
    val locationId = if (args.isNotEmpty()) UUID.fromString(args[0]) else UUID.randomUUID()
    val objectMapper = jacksonObjectMapper().findAndRegisterModules()
    val pulsarConfig = PulsarConfig()

    val producer = OrderEventProducer(pulsarConfig, objectMapper)
    producer.start()

    try {
        val orderId1 = UUID.randomUUID()
        val orderId2 = UUID.randomUUID()
        val orderId3 = UUID.randomUUID()

        val events = listOf(
            OrderEvent(UUID.randomUUID(), orderId1, locationId, OrderEventType.CREATE,
                mapOf("totalCents" to 1299, "items" to listOf("Burger", "Fries")),
                OffsetDateTime.now()),

            OrderEvent(UUID.randomUUID(), orderId2, locationId, OrderEventType.CREATE,
                mapOf("totalCents" to 2450, "items" to listOf("Pizza", "Salad", "Soda")),
                OffsetDateTime.now()),

            OrderEvent(UUID.randomUUID(), orderId1, locationId, OrderEventType.UPDATE,
                mapOf("totalCents" to 1599, "items" to listOf("Burger", "Fries", "Shake")),
                OffsetDateTime.now()),

            OrderEvent(UUID.randomUUID(), orderId3, locationId, OrderEventType.CREATE,
                mapOf("totalCents" to 899, "items" to listOf("Taco")),
                OffsetDateTime.now()),

            OrderEvent(UUID.randomUUID(), orderId3, locationId, OrderEventType.CANCEL,
                mapOf("totalCents" to 0, "reason" to "customer changed mind"),
                OffsetDateTime.now()),
        )

        println("Publishing ${events.size} order events to ${pulsarConfig.topic}...")
        println("  locationId: $locationId")
        println()

        events.forEach { event ->
            producer.send(event)
            println("  Sent ${event.type} for orderId=${event.orderId} (eventId=${event.eventId})")
        }

        val duplicateEvent = events[0]
        println()
        println("Resending first event as duplicate (eventId=${duplicateEvent.eventId})...")
        producer.send(duplicateEvent)
        println("  Sent duplicate CREATE for orderId=${duplicateEvent.orderId}")

        println()
        println("Done! Published ${events.size + 1} messages (${events.size} unique + 1 duplicate).")
        println()
        println("Check the app logs for processing output.")
        println("Verify in Postgres:")
        println("  PGPASSWORD=rop psql -h localhost -U rop -d restaurant_order_platform \\")
        println("    -c \"SELECT id, status, total_cents FROM orders ORDER BY created_at\"")
    } finally {
        producer.close()
    }
}
