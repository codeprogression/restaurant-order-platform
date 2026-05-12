package com.codeprogression.rop.health

import com.codeprogression.rop.config.PulsarConfig
import com.codahale.metrics.health.HealthCheck
import org.apache.pulsar.client.api.PulsarClient
import org.slf4j.LoggerFactory

/**
 * DropWizard health check that verifies connectivity to the Apache Pulsar broker.
 *
 * Registered at the admin endpoint (`/healthcheck` on port 8081).
 * Attempts to create a short-lived connection to the Pulsar service URL.
 */
class PulsarHealthCheck(private val pulsarConfig: PulsarConfig) : HealthCheck() {

    private val log = LoggerFactory.getLogger(PulsarHealthCheck::class.java)

    override fun check(): Result {
        return try {
            PulsarClient.builder()
                .serviceUrl(pulsarConfig.serviceUrl)
                .connectionTimeout(5, java.util.concurrent.TimeUnit.SECONDS)
                .build()
                .use { client ->
                    client.newProducer()
                        .topic("persistent://public/default/health-check-ping")
                        .create()
                        .use { }
                }
            Result.healthy("Connected to Pulsar at %s", pulsarConfig.serviceUrl)
        } catch (e: Exception) {
            log.warn("Pulsar health check failed", e)
            Result.unhealthy("Cannot connect to Pulsar at %s: %s", pulsarConfig.serviceUrl, e.message)
        }
    }
}
