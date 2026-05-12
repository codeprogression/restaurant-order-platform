package com.codeprogression.rop.messaging

import com.codeprogression.rop.config.PulsarConfig
import com.codeprogression.rop.core.OrderEvent
import com.fasterxml.jackson.databind.ObjectMapper
import io.dropwizard.lifecycle.Managed
import org.apache.pulsar.client.api.Consumer
import org.apache.pulsar.client.api.DeadLetterPolicy
import org.apache.pulsar.client.api.PulsarClient
import org.apache.pulsar.client.api.Schema
import org.apache.pulsar.client.api.SubscriptionType
import org.slf4j.LoggerFactory

/**
 * DropWizard [Managed] lifecycle object that connects a Pulsar consumer on startup
 * and cleanly disconnects on shutdown.
 *
 * Messages are deserialized from JSON into [OrderEvent] and delegated to
 * [OrderSyncProcessor] for idempotent processing. Failed messages are
 * negative-acknowledged so Pulsar can redeliver or route to the dead letter topic.
 */
class OrderEventConsumer(
    private val pulsarConfig: PulsarConfig,
    private val objectMapper: ObjectMapper,
    private val processor: OrderSyncProcessor
) : Managed {

    private val log = LoggerFactory.getLogger(OrderEventConsumer::class.java)

    private var client: PulsarClient? = null
    private var consumer: Consumer<String>? = null

    @Volatile
    private var running = false

    private var consumeThread: Thread? = null

    override fun start() {
        log.info("Connecting to Pulsar at {}", pulsarConfig.serviceUrl)

        client = PulsarClient.builder()
            .serviceUrl(pulsarConfig.serviceUrl)
            .build()

        consumer = client!!.newConsumer(Schema.STRING)
            .topic(pulsarConfig.topic)
            .subscriptionName(pulsarConfig.subscription)
            .subscriptionType(SubscriptionType.Shared)
            .deadLetterPolicy(
                DeadLetterPolicy.builder()
                    .maxRedeliverCount(pulsarConfig.maxRedeliverCount)
                    .deadLetterTopic(pulsarConfig.deadLetterTopic)
                    .build()
            )
            .subscribe()

        running = true

        consumeThread = Thread({
            log.info("Order event consumer loop started on topic {}", pulsarConfig.topic)
            while (running) {
                try {
                    val msg = consumer!!.receive()
                    try {
                        val event = objectMapper.readValue(msg.value, OrderEvent::class.java)
                        processor.process(event)
                        consumer!!.acknowledge(msg)
                    } catch (e: Exception) {
                        log.error("Failed to process order event messageId={}", msg.messageId, e)
                        consumer!!.negativeAcknowledge(msg)
                    }
                } catch (e: InterruptedException) {
                    Thread.currentThread().interrupt()
                    break
                } catch (e: Exception) {
                    if (running) {
                        log.error("Error receiving message from Pulsar", e)
                    }
                }
            }
            log.info("Order event consumer loop stopped")
        }, "order-event-consumer")
        consumeThread!!.isDaemon = true
        consumeThread!!.start()
    }

    override fun stop() {
        log.info("Shutting down order event consumer")
        running = false
        consumeThread?.interrupt()
        consumer?.close()
        client?.close()
    }
}
