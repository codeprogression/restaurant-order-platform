package com.codeprogression.rop.api

import com.codeprogression.rop.core.MenuItem
import com.codeprogression.rop.db.MenuDAO
import com.codeprogression.rop.db.MenuItemDAO
import jakarta.validation.Valid
import jakarta.validation.constraints.Min
import jakarta.validation.constraints.NotEmpty
import jakarta.validation.constraints.NotNull
import jakarta.ws.rs.DELETE
import jakarta.ws.rs.GET
import jakarta.ws.rs.NotFoundException
import jakarta.ws.rs.POST
import jakarta.ws.rs.PUT
import jakarta.ws.rs.Path
import jakarta.ws.rs.PathParam
import jakarta.ws.rs.Produces
import jakarta.ws.rs.Consumes
import jakarta.ws.rs.core.MediaType
import jakarta.ws.rs.core.Response
import java.util.UUID

/**
 * REST resource for managing items within a menu.
 * Provides CRUD operations at `/menus/{menuId}/items`.
 */
@Path("/menus/{menuId}/items")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
class MenuItemResource(
    private val menuItemDao: MenuItemDAO,
    private val menuDao: MenuDAO
) {

    data class CreateMenuItemRequest(
        @field:NotEmpty val name: String? = null,
        val description: String? = null,
        @field:NotNull @field:Min(0) val priceCents: Int? = null
    )

    data class UpdateMenuItemRequest(
        @field:NotEmpty val name: String? = null,
        val description: String? = null,
        @field:NotNull @field:Min(0) val priceCents: Int? = null,
        val active: Boolean = true
    )

    /** Returns all items for a given menu. Throws 404 if menu not found. */
    @GET
    fun list(@PathParam("menuId") menuId: UUID): List<MenuItem> {
        menuDao.findById(menuId) ?: throw NotFoundException("Menu not found")
        return menuItemDao.findByMenuId(menuId)
    }

    /** Returns a single menu item by ID. Throws 404 if not found. */
    @GET
    @Path("/{id}")
    fun get(@PathParam("menuId") menuId: UUID, @PathParam("id") id: UUID): MenuItem =
        menuItemDao.findById(id) ?: throw NotFoundException("Menu item not found")

    /** Creates a new menu item under the specified menu. Returns 201 with the created entity. */
    @POST
    fun create(
        @PathParam("menuId") menuId: UUID,
        @Valid request: CreateMenuItemRequest
    ): Response {
        menuDao.findById(menuId) ?: throw NotFoundException("Menu not found")
        val item = menuItemDao.insert(menuId, request.name!!, request.description, request.priceCents!!)
        return Response.status(Response.Status.CREATED).entity(item).build()
    }

    /** Updates an existing menu item. Throws 404 if not found. */
    @PUT
    @Path("/{id}")
    fun update(
        @PathParam("menuId") menuId: UUID,
        @PathParam("id") id: UUID,
        @Valid request: UpdateMenuItemRequest
    ): MenuItem {
        val updated = menuItemDao.update(id, request.name!!, request.description, request.priceCents!!, request.active)
        if (updated == 0) throw NotFoundException("Menu item not found")
        return menuItemDao.findById(id)!!
    }

    /** Deletes a menu item by ID. Returns 204 on success, 404 if not found. */
    @DELETE
    @Path("/{id}")
    fun delete(@PathParam("menuId") menuId: UUID, @PathParam("id") id: UUID): Response {
        val deleted = menuItemDao.delete(id)
        if (deleted == 0) throw NotFoundException("Menu item not found")
        return Response.noContent().build()
    }
}
