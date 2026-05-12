package com.codeprogression.rop

import com.codeprogression.rop.api.LocationResource
import com.codeprogression.rop.api.MenuItemResource
import com.codeprogression.rop.api.MenuResource
import com.codeprogression.rop.api.RestaurantResource
import com.codeprogression.rop.db.LocationDAO
import com.codeprogression.rop.db.MenuDAO
import com.codeprogression.rop.db.MenuItemDAO
import com.codeprogression.rop.db.OrderDAO
import com.codeprogression.rop.db.RestaurantDAO
import com.codeprogression.rop.health.PulsarHealthCheck
import com.codeprogression.rop.messaging.OrderEventConsumer
import com.codeprogression.rop.messaging.OrderSyncProcessor
import io.dropwizard.core.Application
import io.dropwizard.core.setup.Bootstrap
import io.dropwizard.core.setup.Environment
import io.dropwizard.jdbi3.JdbiFactory
import org.flywaydb.core.Flyway
import org.jdbi.v3.sqlobject.kotlin.KotlinSqlObjectPlugin

/**
 * Main DropWizard application entry point. Configures database migrations,
 * JDBI data access, and registers REST resources.
 */
class RestaurantOrderPlatformApp : Application<RestaurantOrderPlatformConfig>() {

    override fun getName(): String = "restaurant-order-platform"

    override fun initialize(bootstrap: Bootstrap<RestaurantOrderPlatformConfig>) {
    }

    override fun run(config: RestaurantOrderPlatformConfig, environment: Environment) {
        // Run database migrations
        Flyway.configure()
            .dataSource(config.database.url, config.database.user, config.database.password)
            .locations("classpath:migrations")
            .load()
            .migrate()

        // Create JDBI instance from the DropWizard-managed connection pool
        val jdbi = JdbiFactory().build(environment, config.database, "postgresql")
        jdbi.installPlugin(KotlinSqlObjectPlugin())

        // Create DAOs
        val restaurantDao = jdbi.onDemand(RestaurantDAO::class.java)
        val locationDao = jdbi.onDemand(LocationDAO::class.java)
        val menuDao = jdbi.onDemand(MenuDAO::class.java)
        val menuItemDao = jdbi.onDemand(MenuItemDAO::class.java)

        // Register REST resources
        environment.jersey().register(RestaurantResource(restaurantDao))
        environment.jersey().register(LocationResource(locationDao, restaurantDao))
        environment.jersey().register(MenuResource(menuDao, locationDao))
        environment.jersey().register(MenuItemResource(menuItemDao, menuDao))

        // Wire up Pulsar order event consumer as a managed lifecycle object
        val orderDao = jdbi.onDemand(OrderDAO::class.java)
        val processor = OrderSyncProcessor(orderDao, environment.objectMapper, environment.metrics())
        val orderConsumer = OrderEventConsumer(
            config.pulsar,
            environment.objectMapper,
            processor
        )
        environment.lifecycle().manage(orderConsumer)

        // Register health checks
        environment.healthChecks().register("pulsar", PulsarHealthCheck(config.pulsar))
    }
}

fun main(args: Array<String>) {
    RestaurantOrderPlatformApp().run(*args)
}
