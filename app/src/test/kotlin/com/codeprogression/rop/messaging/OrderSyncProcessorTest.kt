package com.codeprogression.rop.messaging

import com.codahale.metrics.MetricRegistry
import com.codeprogression.rop.core.OrderEvent
import com.codeprogression.rop.core.OrderEventType
import com.codeprogression.rop.db.OrderDAO
import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.eq
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import java.time.OffsetDateTime
import java.util.UUID

class OrderSyncProcessorTest {

    private lateinit var orderDao: OrderDAO
    private lateinit var objectMapper: ObjectMapper
    private lateinit var metrics: MetricRegistry
    private lateinit var processor: OrderSyncProcessor

    @BeforeEach
    fun setUp() {
        orderDao = mock()
        objectMapper = jacksonObjectMapper()
        metrics = MetricRegistry()
        processor = OrderSyncProcessor(orderDao, objectMapper, metrics)
    }

    private fun createEvent(
        type: OrderEventType = OrderEventType.CREATE,
        payload: Map<String, Any?> = mapOf("totalCents" to 1299)
    ) = OrderEvent(
        eventId = UUID.randomUUID(),
        orderId = UUID.randomUUID(),
        locationId = UUID.randomUUID(),
        type = type,
        payload = payload,
        timestamp = OffsetDateTime.now()
    )

    @Test
    fun `processes new CREATE event and upserts order with CREATED status`() {
        val event = createEvent(OrderEventType.CREATE)
        whenever(orderDao.eventAlreadyProcessed(event.eventId)).thenReturn(false)

        processor.process(event)

        verify(orderDao).upsert(event.orderId, event.locationId, "CREATED", 1299)
        verify(orderDao).recordEvent(
            eq(event.eventId), eq(event.orderId), eq(event.locationId),
            eq("CREATE"), any(), eq(event.timestamp)
        )
        assertEquals(1, metrics.counter("order-events.processed").count)
        assertEquals(0, metrics.counter("order-events.duplicates").count)
    }

    @Test
    fun `processes UPDATE event with UPDATED status`() {
        val event = createEvent(OrderEventType.UPDATE, mapOf("totalCents" to 2500))
        whenever(orderDao.eventAlreadyProcessed(event.eventId)).thenReturn(false)

        processor.process(event)

        verify(orderDao).upsert(event.orderId, event.locationId, "UPDATED", 2500)
    }

    @Test
    fun `processes CANCEL event with CANCELLED status`() {
        val event = createEvent(OrderEventType.CANCEL, mapOf("totalCents" to 0))
        whenever(orderDao.eventAlreadyProcessed(event.eventId)).thenReturn(false)

        processor.process(event)

        verify(orderDao).upsert(event.orderId, event.locationId, "CANCELLED", 0)
    }

    @Test
    fun `skips duplicate event and increments duplicate counter`() {
        val event = createEvent()
        whenever(orderDao.eventAlreadyProcessed(event.eventId)).thenReturn(true)

        processor.process(event)

        verify(orderDao, never()).upsert(any(), any(), any(), any())
        verify(orderDao, never()).recordEvent(any(), any(), any(), any(), any(), any())
        assertEquals(0, metrics.counter("order-events.processed").count)
        assertEquals(1, metrics.counter("order-events.duplicates").count)
    }

    @Test
    fun `defaults totalCents to zero when payload is missing it`() {
        val event = createEvent(payload = emptyMap())
        whenever(orderDao.eventAlreadyProcessed(event.eventId)).thenReturn(false)

        processor.process(event)

        verify(orderDao).upsert(event.orderId, event.locationId, "CREATED", 0)
    }

    @Test
    fun `increments error counter and rethrows when DAO fails`() {
        val event = createEvent()
        whenever(orderDao.eventAlreadyProcessed(event.eventId)).thenReturn(false)
        whenever(orderDao.upsert(any(), any(), any(), any())).thenThrow(RuntimeException("DB down"))

        assertThrows(RuntimeException::class.java) {
            processor.process(event)
        }

        assertEquals(0, metrics.counter("order-events.processed").count)
        assertEquals(1, metrics.counter("order-events.errors").count)
    }

    @Test
    fun `processes multiple events and tracks cumulative metrics`() {
        val events = (1..3).map { createEvent() }
        events.forEach { whenever(orderDao.eventAlreadyProcessed(it.eventId)).thenReturn(false) }

        val duplicate = createEvent()
        whenever(orderDao.eventAlreadyProcessed(duplicate.eventId)).thenReturn(true)

        events.forEach { processor.process(it) }
        processor.process(duplicate)

        assertEquals(3, metrics.counter("order-events.processed").count)
        assertEquals(1, metrics.counter("order-events.duplicates").count)
    }
}
