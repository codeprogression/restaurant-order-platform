package com.codeprogression.rop.api

import com.codeprogression.rop.core.Location
import com.codeprogression.rop.core.Restaurant
import com.codeprogression.rop.db.LocationDAO
import com.codeprogression.rop.db.RestaurantDAO
import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import io.dropwizard.testing.junit5.DropwizardExtensionsSupport
import io.dropwizard.testing.junit5.ResourceExtension
import jakarta.ws.rs.client.Entity
import jakarta.ws.rs.core.GenericType
import jakarta.ws.rs.core.MediaType
import jakarta.ws.rs.core.Response
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.kotlin.any
import org.mockito.kotlin.eq
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever
import java.time.OffsetDateTime
import java.util.UUID

/**
 * Unit tests for [LocationResource] using DropWizard's [ResourceExtension].
 *
 * Each test independently stubs the mocked DAOs so tests remain isolated
 * without relying on [org.mockito.Mockito.reset].
 */
@ExtendWith(DropwizardExtensionsSupport::class)
class LocationResourceTest {

    companion object {
        private val locationDao: LocationDAO = mock()
        private val restaurantDao: RestaurantDAO = mock()

        @JvmStatic
        val resources: ResourceExtension = ResourceExtension.builder()
            .setMapper(jacksonObjectMapper().findAndRegisterModules())
            .addResource(LocationResource(locationDao, restaurantDao))
            .build()
    }

    private val restaurantId: UUID = UUID.randomUUID()
    private val locationId: UUID = UUID.randomUUID()
    private val now: OffsetDateTime = OffsetDateTime.now()

    private val restaurant = Restaurant(restaurantId, "Test Restaurant", now, now)
    private val location = Location(locationId, restaurantId, "Main", "123 Main St", now, now)

    @Test
    fun `list returns locations for a valid restaurant`() {
        whenever(restaurantDao.findById(restaurantId)).thenReturn(restaurant)
        whenever(locationDao.findByRestaurantId(restaurantId)).thenReturn(listOf(location))

        val response = resources.target("/restaurants/$restaurantId/locations")
            .request(MediaType.APPLICATION_JSON)
            .get()

        assertEquals(200, response.status)
        val locations = response.readEntity(object : GenericType<List<Map<String, Any>>>() {})
        assertEquals(1, locations.size)
        assertEquals("Main", locations[0]["name"])
    }

    @Test
    fun `list returns 404 when restaurant not found`() {
        whenever(restaurantDao.findById(restaurantId)).thenReturn(null)

        val response = resources.target("/restaurants/$restaurantId/locations")
            .request(MediaType.APPLICATION_JSON)
            .get()

        assertEquals(404, response.status)
    }

    @Test
    fun `get returns location by id`() {
        whenever(locationDao.findById(locationId)).thenReturn(location)

        val response = resources.target("/restaurants/$restaurantId/locations/$locationId")
            .request(MediaType.APPLICATION_JSON)
            .get()

        assertEquals(200, response.status)
        val body = response.readEntity(object : GenericType<Map<String, Any>>() {})
        assertEquals("Main", body["name"])
        assertEquals("123 Main St", body["address"])
    }

    @Test
    fun `get returns 404 when location not found`() {
        whenever(locationDao.findById(locationId)).thenReturn(null)

        val response = resources.target("/restaurants/$restaurantId/locations/$locationId")
            .request(MediaType.APPLICATION_JSON)
            .get()

        assertEquals(404, response.status)
    }

    @Test
    fun `create returns 201 with the new location`() {
        whenever(restaurantDao.findById(restaurantId)).thenReturn(restaurant)
        whenever(locationDao.insert(eq(restaurantId), eq("Downtown"), eq("456 Oak Ave")))
            .thenReturn(Location(UUID.randomUUID(), restaurantId, "Downtown", "456 Oak Ave", now, now))

        val response = resources.target("/restaurants/$restaurantId/locations")
            .request(MediaType.APPLICATION_JSON)
            .post(Entity.entity(mapOf("name" to "Downtown", "address" to "456 Oak Ave"), MediaType.APPLICATION_JSON_TYPE))

        assertEquals(201, response.status)
        val body = response.readEntity(object : GenericType<Map<String, Any>>() {})
        assertEquals("Downtown", body["name"])
    }

    @Test
    fun `create returns 404 when restaurant not found`() {
        whenever(restaurantDao.findById(restaurantId)).thenReturn(null)

        val response = resources.target("/restaurants/$restaurantId/locations")
            .request(MediaType.APPLICATION_JSON)
            .post(Entity.entity(mapOf("name" to "Downtown"), MediaType.APPLICATION_JSON_TYPE))

        assertEquals(404, response.status)
    }

    @Test
    fun `create returns 422 when name is missing`() {
        whenever(restaurantDao.findById(restaurantId)).thenReturn(restaurant)

        val response = resources.target("/restaurants/$restaurantId/locations")
            .request(MediaType.APPLICATION_JSON)
            .post(Entity.entity(mapOf("address" to "789 Elm St"), MediaType.APPLICATION_JSON_TYPE))

        assertEquals(422, response.status)
    }

    @Test
    fun `update returns the updated location`() {
        whenever(locationDao.update(eq(locationId), eq("Uptown"), eq("789 Elm St"))).thenReturn(1)
        whenever(locationDao.findById(locationId))
            .thenReturn(Location(locationId, restaurantId, "Uptown", "789 Elm St", now, now))

        val response = resources.target("/restaurants/$restaurantId/locations/$locationId")
            .request(MediaType.APPLICATION_JSON)
            .put(Entity.entity(mapOf("name" to "Uptown", "address" to "789 Elm St"), MediaType.APPLICATION_JSON_TYPE))

        assertEquals(200, response.status)
        val body = response.readEntity(object : GenericType<Map<String, Any>>() {})
        assertEquals("Uptown", body["name"])
        assertEquals("789 Elm St", body["address"])
    }

    @Test
    fun `update returns 404 when location not found`() {
        whenever(locationDao.update(eq(locationId), any(), any())).thenReturn(0)

        val response = resources.target("/restaurants/$restaurantId/locations/$locationId")
            .request(MediaType.APPLICATION_JSON)
            .put(Entity.entity(mapOf("name" to "Uptown"), MediaType.APPLICATION_JSON_TYPE))

        assertEquals(404, response.status)
    }

    @Test
    fun `delete returns 204 on success`() {
        whenever(locationDao.delete(locationId)).thenReturn(1)

        val response = resources.target("/restaurants/$restaurantId/locations/$locationId")
            .request(MediaType.APPLICATION_JSON)
            .delete()

        assertEquals(204, response.status)
    }

    @Test
    fun `delete returns 404 when location not found`() {
        whenever(locationDao.delete(locationId)).thenReturn(0)

        val response = resources.target("/restaurants/$restaurantId/locations/$locationId")
            .request(MediaType.APPLICATION_JSON)
            .delete()

        assertEquals(404, response.status)
    }
}
