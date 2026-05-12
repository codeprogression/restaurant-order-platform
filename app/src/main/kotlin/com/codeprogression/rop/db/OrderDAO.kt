package com.codeprogression.rop.db

import com.codeprogression.rop.core.Order
import org.jdbi.v3.sqlobject.customizer.Bind
import org.jdbi.v3.sqlobject.kotlin.RegisterKotlinMapper
import org.jdbi.v3.sqlobject.statement.SqlQuery
import org.jdbi.v3.sqlobject.statement.SqlUpdate
import java.time.OffsetDateTime
import java.util.UUID

/** JDBI data access interface for [Order] persistence and order-event deduplication. */
@RegisterKotlinMapper(Order::class)
interface OrderDAO {

    /** Returns an order by its ID, or null if it doesn't exist yet. */
    @SqlQuery("SELECT * FROM orders WHERE id = :id")
    fun findById(@Bind("id") id: UUID): Order?

    /** Returns all orders for a given location. */
    @SqlQuery("SELECT * FROM orders WHERE location_id = :locationId ORDER BY created_at DESC")
    fun findByLocationId(@Bind("locationId") locationId: UUID): List<Order>

    /**
     * Idempotent upsert: inserts a new order or updates an existing one.
     * Uses ON CONFLICT to ensure repeated processing of the same orderId is safe.
     */
    @SqlUpdate("""
        INSERT INTO orders (id, location_id, status, total_cents)
        VALUES (:id, :locationId, :status, :totalCents)
        ON CONFLICT (id) DO UPDATE
            SET status = :status,
                total_cents = :totalCents,
                updated_at = now()
    """)
    fun upsert(
        @Bind("id") id: UUID,
        @Bind("locationId") locationId: UUID,
        @Bind("status") status: String,
        @Bind("totalCents") totalCents: Int
    )

    /**
     * Checks whether an event has already been processed by looking for its eventId.
     * Returns true if a row exists in order_events with the given event_id.
     */
    @SqlQuery("SELECT EXISTS(SELECT 1 FROM order_events WHERE event_id = :eventId)")
    fun eventAlreadyProcessed(@Bind("eventId") eventId: UUID): Boolean

    /** Records a processed event for deduplication tracking. */
    @SqlUpdate("""
        INSERT INTO order_events (event_id, order_id, location_id, event_type, payload, timestamp)
        VALUES (:eventId, :orderId, :locationId, :eventType, CAST(:payload AS jsonb), :timestamp)
    """)
    fun recordEvent(
        @Bind("eventId") eventId: UUID,
        @Bind("orderId") orderId: UUID,
        @Bind("locationId") locationId: UUID,
        @Bind("eventType") eventType: String,
        @Bind("payload") payload: String,
        @Bind("timestamp") timestamp: OffsetDateTime
    )
}
