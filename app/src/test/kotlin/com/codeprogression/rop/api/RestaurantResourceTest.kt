package com.codeprogression.rop.api

import com.codeprogression.rop.core.Restaurant
import com.codeprogression.rop.db.RestaurantDAO
import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import io.dropwizard.testing.junit5.DropwizardExtensionsSupport
import io.dropwizard.testing.junit5.ResourceExtension
import jakarta.ws.rs.client.Entity
import jakarta.ws.rs.core.GenericType
import jakarta.ws.rs.core.MediaType
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.kotlin.whenever
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import java.time.OffsetDateTime
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals

/**
 * Unit tests for [RestaurantResource] using DropWizard's [ResourceExtension].
 *
 * Each test stubs the mocked [RestaurantDAO] independently to avoid shared state
 * issues, since [ResourceExtension] reuses the same mock instance across all tests.
 */
@ExtendWith(DropwizardExtensionsSupport::class)
class RestaurantResourceTest {

    companion object {
        private val dao: RestaurantDAO = mock()

        @JvmStatic
        val resources: ResourceExtension = ResourceExtension.builder()
            .setMapper(jacksonObjectMapper().findAndRegisterModules())
            .addResource(RestaurantResource(dao))
            .build()
    }

    private fun restaurant(
        id: UUID = UUID.randomUUID(),
        name: String = "Test Restaurant"
    ) = Restaurant(
        id = id,
        name = name,
        createdAt = OffsetDateTime.now(),
        updatedAt = OffsetDateTime.now()
    )

    @Test
    fun `list returns restaurants`() {
        val restaurants = listOf(restaurant(name = "A"), restaurant(name = "B"))
        whenever(dao.findAll()).thenReturn(restaurants)

        val response = resources.target("/restaurants")
            .request(MediaType.APPLICATION_JSON)
            .get()

        assertEquals(200, response.status)
        val result = response.readEntity(object : GenericType<List<Restaurant>>() {})
        assertEquals(2, result.size)
        assertEquals("A", result[0].name)
        assertEquals("B", result[1].name)
    }

    @Test
    fun `get returns 200 when restaurant found`() {
        val id = UUID.randomUUID()
        val expected = restaurant(id = id, name = "Found")
        whenever(dao.findById(id)).thenReturn(expected)

        val response = resources.target("/restaurants/$id")
            .request(MediaType.APPLICATION_JSON)
            .get()

        assertEquals(200, response.status)
        val result = response.readEntity(Restaurant::class.java)
        assertEquals(id, result.id)
        assertEquals("Found", result.name)
    }

    @Test
    fun `get returns 404 when restaurant not found`() {
        val id = UUID.randomUUID()
        whenever(dao.findById(id)).thenReturn(null)

        val response = resources.target("/restaurants/$id")
            .request(MediaType.APPLICATION_JSON)
            .get()

        assertEquals(404, response.status)
    }

    @Test
    fun `create returns 201 with created restaurant`() {
        val expected = restaurant(name = "New Place")
        whenever(dao.insert("New Place")).thenReturn(expected)

        val response = resources.target("/restaurants")
            .request(MediaType.APPLICATION_JSON)
            .post(Entity.entity(
                RestaurantResource.CreateRestaurantRequest(name = "New Place"),
                MediaType.APPLICATION_JSON
            ))

        assertEquals(201, response.status)
        val result = response.readEntity(Restaurant::class.java)
        assertEquals("New Place", result.name)
    }

    @Test
    fun `update returns 200 when restaurant exists`() {
        val id = UUID.randomUUID()
        val updated = restaurant(id = id, name = "Updated")
        whenever(dao.update(id, "Updated")).thenReturn(1)
        whenever(dao.findById(id)).thenReturn(updated)

        val response = resources.target("/restaurants/$id")
            .request(MediaType.APPLICATION_JSON)
            .put(Entity.entity(
                RestaurantResource.UpdateRestaurantRequest(name = "Updated"),
                MediaType.APPLICATION_JSON
            ))

        assertEquals(200, response.status)
        val result = response.readEntity(Restaurant::class.java)
        assertEquals("Updated", result.name)
    }

    @Test
    fun `update returns 404 when restaurant not found`() {
        val id = UUID.randomUUID()
        whenever(dao.update(id, "Ghost")).thenReturn(0)

        val response = resources.target("/restaurants/$id")
            .request(MediaType.APPLICATION_JSON)
            .put(Entity.entity(
                RestaurantResource.UpdateRestaurantRequest(name = "Ghost"),
                MediaType.APPLICATION_JSON
            ))

        assertEquals(404, response.status)
    }

    @Test
    fun `delete returns 204 when restaurant exists`() {
        val id = UUID.randomUUID()
        whenever(dao.delete(id)).thenReturn(1)

        val response = resources.target("/restaurants/$id")
            .request(MediaType.APPLICATION_JSON)
            .delete()

        assertEquals(204, response.status)
        verify(dao).delete(id)
    }

    @Test
    fun `delete returns 404 when restaurant not found`() {
        val id = UUID.randomUUID()
        whenever(dao.delete(id)).thenReturn(0)

        val response = resources.target("/restaurants/$id")
            .request(MediaType.APPLICATION_JSON)
            .delete()

        assertEquals(404, response.status)
    }
}
