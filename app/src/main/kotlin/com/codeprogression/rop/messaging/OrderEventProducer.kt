package com.codeprogression.rop.messaging

import com.codeprogression.rop.config.PulsarConfig
import com.codeprogression.rop.core.OrderEvent
import com.fasterxml.jackson.databind.ObjectMapper
import org.apache.pulsar.client.api.Producer
import org.apache.pulsar.client.api.PulsarClient
import org.apache.pulsar.client.api.Schema
import org.slf4j.LoggerFactory
import java.io.Closeable

/**
 * Publishes [OrderEvent]s to the Pulsar order-events topic.
 *
 * Intended for test scripts and simulation rather than production traffic.
 * Uses the orderId as the Pulsar message key so events for the same order
 * are routed to the same consumer under `Key_Shared` subscriptions.
 */
class OrderEventProducer(
    private val pulsarConfig: PulsarConfig,
    private val objectMapper: ObjectMapper
) : Closeable {

    private val log = LoggerFactory.getLogger(OrderEventProducer::class.java)

    private var client: PulsarClient? = null
    private var producer: Producer<String>? = null

    /** Connects to Pulsar and creates the producer. Must be called before [send]. */
    fun start() {
        client = PulsarClient.builder()
            .serviceUrl(pulsarConfig.serviceUrl)
            .build()

        producer = client!!.newProducer(Schema.STRING)
            .topic(pulsarConfig.topic)
            .create()

        log.info("OrderEventProducer connected to {}", pulsarConfig.topic)
    }

    /** Serializes and publishes a single order event. */
    fun send(event: OrderEvent) {
        val json = objectMapper.writeValueAsString(event)

        producer!!.newMessage()
            .key(event.orderId.toString())
            .value(json)
            .send()

        log.debug("Published order event: eventId={} orderId={}", event.eventId, event.orderId)
    }

    /** Closes the producer and client connection. */
    override fun close() {
        producer?.close()
        client?.close()
        log.info("OrderEventProducer closed")
    }
}
