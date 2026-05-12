package com.codeprogression.rop.config

import com.fasterxml.jackson.annotation.JsonProperty
import jakarta.validation.constraints.NotEmpty

/**
 * Configuration properties for connecting to the Apache Pulsar cluster.
 */
class PulsarConfig {
    /** Pulsar broker service URL (e.g. `pulsar://localhost:6650`). */
    @NotEmpty
    @JsonProperty
    var serviceUrl: String = "pulsar://localhost:6650"

    /** Fully-qualified topic name for order events. */
    @NotEmpty
    @JsonProperty
    var topic: String = "persistent://public/default/order-events"

    /** Subscription name used by the order sync consumer. */
    @NotEmpty
    @JsonProperty
    var subscription: String = "order-sync"

    /** Topic where failed messages are routed after max redelivery attempts. */
    @NotEmpty
    @JsonProperty
    var deadLetterTopic: String = "persistent://public/default/order-events-dlq"

    /** Number of redelivery attempts before routing to the dead letter topic. */
    @JsonProperty
    var maxRedeliverCount: Int = 3
}
