package com.codeprogression.rop.api

import com.codeprogression.rop.core.Menu
import com.codeprogression.rop.core.MenuItem
import com.codeprogression.rop.db.MenuDAO
import com.codeprogression.rop.db.MenuItemDAO
import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import io.dropwizard.testing.junit5.DropwizardExtensionsSupport
import io.dropwizard.testing.junit5.ResourceExtension
import jakarta.ws.rs.client.Entity
import jakarta.ws.rs.core.GenericType
import jakarta.ws.rs.core.MediaType
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import java.time.OffsetDateTime
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals

/**
 * Unit tests for [MenuItemResource] using DropWizard's [ResourceExtension].
 *
 * Each test stubs the mocked [MenuItemDAO] and [MenuDAO] independently to avoid
 * shared state issues, since [ResourceExtension] reuses the same mock instances
 * across all tests.
 */
@ExtendWith(DropwizardExtensionsSupport::class)
class MenuItemResourceTest {

    companion object {
        private val menuItemDao: MenuItemDAO = mock()
        private val menuDao: MenuDAO = mock()

        @JvmStatic
        val resources: ResourceExtension = ResourceExtension.builder()
            .setMapper(jacksonObjectMapper().findAndRegisterModules())
            .addResource(MenuItemResource(menuItemDao, menuDao))
            .build()
    }

    private val menuId: UUID = UUID.randomUUID()

    private fun menu(id: UUID = menuId) = Menu(
        id = id,
        locationId = UUID.randomUUID(),
        name = "Lunch Menu",
        active = true,
        createdAt = OffsetDateTime.now(),
        updatedAt = OffsetDateTime.now()
    )

    private fun menuItem(
        id: UUID = UUID.randomUUID(),
        menuId: UUID = this.menuId,
        name: String = "Burger",
        description: String? = "A tasty burger",
        priceCents: Int = 999,
        active: Boolean = true
    ) = MenuItem(
        id = id,
        menuId = menuId,
        name = name,
        description = description,
        priceCents = priceCents,
        active = active,
        createdAt = OffsetDateTime.now(),
        updatedAt = OffsetDateTime.now()
    )

    @Test
    fun `list returns items when menu exists`() {
        val items = listOf(menuItem(name = "Burger"), menuItem(name = "Fries"))
        whenever(menuDao.findById(menuId)).thenReturn(menu())
        whenever(menuItemDao.findByMenuId(menuId)).thenReturn(items)

        val response = resources.target("/menus/$menuId/items")
            .request(MediaType.APPLICATION_JSON)
            .get()

        assertEquals(200, response.status)
        val result = response.readEntity(object : GenericType<List<MenuItem>>() {})
        assertEquals(2, result.size)
        assertEquals("Burger", result[0].name)
        assertEquals("Fries", result[1].name)
    }

    @Test
    fun `list returns 404 when menu not found`() {
        whenever(menuDao.findById(menuId)).thenReturn(null)

        val response = resources.target("/menus/$menuId/items")
            .request(MediaType.APPLICATION_JSON)
            .get()

        assertEquals(404, response.status)
    }

    @Test
    fun `get returns 200 when item found`() {
        val itemId = UUID.randomUUID()
        val expected = menuItem(id = itemId, name = "Salad")
        whenever(menuItemDao.findById(itemId)).thenReturn(expected)

        val response = resources.target("/menus/$menuId/items/$itemId")
            .request(MediaType.APPLICATION_JSON)
            .get()

        assertEquals(200, response.status)
        val result = response.readEntity(MenuItem::class.java)
        assertEquals(itemId, result.id)
        assertEquals("Salad", result.name)
    }

    @Test
    fun `get returns 404 when item not found`() {
        val itemId = UUID.randomUUID()
        whenever(menuItemDao.findById(itemId)).thenReturn(null)

        val response = resources.target("/menus/$menuId/items/$itemId")
            .request(MediaType.APPLICATION_JSON)
            .get()

        assertEquals(404, response.status)
    }

    @Test
    fun `create returns 201 when menu exists`() {
        val expected = menuItem(name = "Taco", description = "Spicy", priceCents = 750)
        whenever(menuDao.findById(menuId)).thenReturn(menu())
        whenever(menuItemDao.insert(menuId, "Taco", "Spicy", 750)).thenReturn(expected)

        val response = resources.target("/menus/$menuId/items")
            .request(MediaType.APPLICATION_JSON)
            .post(Entity.entity(
                MenuItemResource.CreateMenuItemRequest(name = "Taco", description = "Spicy", priceCents = 750),
                MediaType.APPLICATION_JSON
            ))

        assertEquals(201, response.status)
        val result = response.readEntity(MenuItem::class.java)
        assertEquals("Taco", result.name)
        assertEquals(750, result.priceCents)
    }

    @Test
    fun `create returns 404 when menu not found`() {
        whenever(menuDao.findById(menuId)).thenReturn(null)

        val response = resources.target("/menus/$menuId/items")
            .request(MediaType.APPLICATION_JSON)
            .post(Entity.entity(
                MenuItemResource.CreateMenuItemRequest(name = "Taco", description = "Spicy", priceCents = 750),
                MediaType.APPLICATION_JSON
            ))

        assertEquals(404, response.status)
    }

    @Test
    fun `update returns 200 when item exists`() {
        val itemId = UUID.randomUUID()
        val updated = menuItem(id = itemId, name = "Updated Burger", priceCents = 1299)
        whenever(menuItemDao.update(itemId, "Updated Burger", null, 1299, true)).thenReturn(1)
        whenever(menuItemDao.findById(itemId)).thenReturn(updated)

        val response = resources.target("/menus/$menuId/items/$itemId")
            .request(MediaType.APPLICATION_JSON)
            .put(Entity.entity(
                MenuItemResource.UpdateMenuItemRequest(name = "Updated Burger", description = null, priceCents = 1299, active = true),
                MediaType.APPLICATION_JSON
            ))

        assertEquals(200, response.status)
        val result = response.readEntity(MenuItem::class.java)
        assertEquals("Updated Burger", result.name)
        assertEquals(1299, result.priceCents)
    }

    @Test
    fun `update returns 404 when item not found`() {
        val itemId = UUID.randomUUID()
        whenever(menuItemDao.update(itemId, "Ghost", null, 500, true)).thenReturn(0)

        val response = resources.target("/menus/$menuId/items/$itemId")
            .request(MediaType.APPLICATION_JSON)
            .put(Entity.entity(
                MenuItemResource.UpdateMenuItemRequest(name = "Ghost", description = null, priceCents = 500, active = true),
                MediaType.APPLICATION_JSON
            ))

        assertEquals(404, response.status)
    }

    @Test
    fun `delete returns 204 when item exists`() {
        val itemId = UUID.randomUUID()
        whenever(menuItemDao.delete(itemId)).thenReturn(1)

        val response = resources.target("/menus/$menuId/items/$itemId")
            .request(MediaType.APPLICATION_JSON)
            .delete()

        assertEquals(204, response.status)
        verify(menuItemDao).delete(itemId)
    }

    @Test
    fun `delete returns 404 when item not found`() {
        val itemId = UUID.randomUUID()
        whenever(menuItemDao.delete(itemId)).thenReturn(0)

        val response = resources.target("/menus/$menuId/items/$itemId")
            .request(MediaType.APPLICATION_JSON)
            .delete()

        assertEquals(404, response.status)
    }
}
