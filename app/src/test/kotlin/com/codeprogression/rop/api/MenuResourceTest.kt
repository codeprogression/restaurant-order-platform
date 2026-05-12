package com.codeprogression.rop.api

import com.codeprogression.rop.core.Location
import com.codeprogression.rop.core.Menu
import com.codeprogression.rop.db.LocationDAO
import com.codeprogression.rop.db.MenuDAO
import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import io.dropwizard.testing.junit5.ResourceExtension
import jakarta.ws.rs.client.Entity
import jakarta.ws.rs.core.GenericType
import jakarta.ws.rs.core.MediaType
import jakarta.ws.rs.core.Response
import org.junit.jupiter.api.Assertions.assertEquals
import io.dropwizard.testing.junit5.DropwizardExtensionsSupport
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever
import java.time.OffsetDateTime
import java.util.UUID

/**
 * Unit tests for [MenuResource] using DropWizard 4.x [ResourceExtension].
 *
 * Each test stubs only the DAO interactions it needs, avoiding shared mutable state
 * and the brittleness of `reset()` between tests.
 */
@ExtendWith(DropwizardExtensionsSupport::class)
class MenuResourceTest {

    companion object {
        private val menuDao: MenuDAO = mock()
        private val locationDao: LocationDAO = mock()

        @JvmStatic
        val resources: ResourceExtension = ResourceExtension.builder()
            .setMapper(jacksonObjectMapper().findAndRegisterModules())
            .addResource(MenuResource(menuDao, locationDao))
            .build()
    }

    private val locationId: UUID = UUID.randomUUID()
    private val menuId: UUID = UUID.randomUUID()
    private val now: OffsetDateTime = OffsetDateTime.now()

    private fun sampleMenu(
        id: UUID = menuId,
        name: String = "Lunch",
        active: Boolean = true
    ) = Menu(id, locationId, name, active, now, now)

    private fun sampleLocation() = Location(
        id = locationId,
        restaurantId = UUID.randomUUID(),
        name = "Downtown",
        address = "123 Main St",
        createdAt = now,
        updatedAt = now
    )

    @Test
    fun `list returns menus for a valid location`() {
        val menus = listOf(sampleMenu(), sampleMenu(id = UUID.randomUUID(), name = "Dinner"))
        whenever(locationDao.findById(locationId)).thenReturn(sampleLocation())
        whenever(menuDao.findByLocationId(locationId)).thenReturn(menus)

        val response = resources.target("/locations/$locationId/menus").request().get()

        assertEquals(200, response.status)
        val body = response.readEntity(object : GenericType<List<Map<String, Any>>>() {})
        assertEquals(2, body.size)
    }

    @Test
    fun `list returns 404 when location not found`() {
        whenever(locationDao.findById(locationId)).thenReturn(null)

        val response = resources.target("/locations/$locationId/menus").request().get()

        assertEquals(404, response.status)
    }

    @Test
    fun `get returns menu by id`() {
        val menu = sampleMenu()
        whenever(menuDao.findById(menuId)).thenReturn(menu)

        val response = resources.target("/locations/$locationId/menus/$menuId").request().get()

        assertEquals(200, response.status)
    }

    @Test
    fun `get returns 404 when menu not found`() {
        whenever(menuDao.findById(menuId)).thenReturn(null)

        val response = resources.target("/locations/$locationId/menus/$menuId").request().get()

        assertEquals(404, response.status)
    }

    @Test
    fun `create returns 201 with new menu`() {
        val menu = sampleMenu()
        whenever(locationDao.findById(locationId)).thenReturn(sampleLocation())
        whenever(menuDao.insert(locationId, "Lunch")).thenReturn(menu)

        val response = resources.target("/locations/$locationId/menus")
            .request()
            .post(Entity.entity(mapOf("name" to "Lunch"), MediaType.APPLICATION_JSON_TYPE))

        assertEquals(201, response.status)
    }

    @Test
    fun `create returns 404 when location not found`() {
        whenever(locationDao.findById(locationId)).thenReturn(null)

        val response = resources.target("/locations/$locationId/menus")
            .request()
            .post(Entity.entity(mapOf("name" to "Lunch"), MediaType.APPLICATION_JSON_TYPE))

        assertEquals(404, response.status)
    }

    @Test
    fun `update returns 200 with updated menu`() {
        val menu = sampleMenu(name = "Brunch")
        whenever(menuDao.update(menuId, "Brunch", true)).thenReturn(1)
        whenever(menuDao.findById(menuId)).thenReturn(menu)

        val response = resources.target("/locations/$locationId/menus/$menuId")
            .request()
            .put(Entity.entity(mapOf("name" to "Brunch", "active" to true), MediaType.APPLICATION_JSON_TYPE))

        assertEquals(200, response.status)
    }

    @Test
    fun `update returns 404 when menu not found`() {
        whenever(menuDao.update(menuId, "Brunch", true)).thenReturn(0)

        val response = resources.target("/locations/$locationId/menus/$menuId")
            .request()
            .put(Entity.entity(mapOf("name" to "Brunch", "active" to true), MediaType.APPLICATION_JSON_TYPE))

        assertEquals(404, response.status)
    }

    @Test
    fun `delete returns 204 on success`() {
        whenever(menuDao.delete(menuId)).thenReturn(1)

        val response = resources.target("/locations/$locationId/menus/$menuId")
            .request()
            .delete()

        assertEquals(204, response.status)
    }

    @Test
    fun `delete returns 404 when menu not found`() {
        whenever(menuDao.delete(menuId)).thenReturn(0)

        val response = resources.target("/locations/$locationId/menus/$menuId")
            .request()
            .delete()

        assertEquals(404, response.status)
    }
}
