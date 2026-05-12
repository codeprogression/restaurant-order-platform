package com.codeprogression.rop

import com.codeprogression.rop.config.PulsarConfig
import com.fasterxml.jackson.annotation.JsonProperty
import io.dropwizard.core.Configuration
import io.dropwizard.db.DataSourceFactory
import jakarta.validation.Valid
import jakarta.validation.constraints.NotNull

/**
 * Application configuration mapping for `config.yml`.
 * Extends DropWizard's base Configuration with database and Pulsar settings.
 */
class RestaurantOrderPlatformConfig : Configuration() {
    /** PostgreSQL connection pool configuration. */
    @Valid
    @NotNull
    @JsonProperty
    var database: DataSourceFactory = DataSourceFactory()

    /** Apache Pulsar messaging configuration. */
    @Valid
    @NotNull
    @JsonProperty
    var pulsar: PulsarConfig = PulsarConfig()
}
