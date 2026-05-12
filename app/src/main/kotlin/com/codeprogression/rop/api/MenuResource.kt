package com.codeprogression.rop.api

import com.codeprogression.rop.core.Menu
import com.codeprogression.rop.db.LocationDAO
import com.codeprogression.rop.db.MenuDAO
import jakarta.validation.Valid
import jakarta.validation.constraints.NotEmpty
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
 * REST resource for managing menus at a location.
 * Provides CRUD operations at `/locations/{locationId}/menus`.
 */
@Path("/locations/{locationId}/menus")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
class MenuResource(
    private val menuDao: MenuDAO,
    private val locationDao: LocationDAO
) {

    data class CreateMenuRequest(@field:NotEmpty val name: String? = null)
    data class UpdateMenuRequest(@field:NotEmpty val name: String? = null, val active: Boolean = true)

    /** Returns all menus for a given location. Throws 404 if location not found. */
    @GET
    fun list(@PathParam("locationId") locationId: UUID): List<Menu> {
        locationDao.findById(locationId) ?: throw NotFoundException("Location not found")
        return menuDao.findByLocationId(locationId)
    }

    /** Returns a single menu by ID. Throws 404 if not found. */
    @GET
    @Path("/{id}")
    fun get(@PathParam("locationId") locationId: UUID, @PathParam("id") id: UUID): Menu =
        menuDao.findById(id) ?: throw NotFoundException("Menu not found")

    /** Creates a new menu under the specified location. Returns 201 with the created entity. */
    @POST
    fun create(
        @PathParam("locationId") locationId: UUID,
        @Valid request: CreateMenuRequest
    ): Response {
        locationDao.findById(locationId) ?: throw NotFoundException("Location not found")
        val menu = menuDao.insert(locationId, request.name!!)
        return Response.status(Response.Status.CREATED).entity(menu).build()
    }

    /** Updates an existing menu's name and active status. Throws 404 if not found. */
    @PUT
    @Path("/{id}")
    fun update(
        @PathParam("locationId") locationId: UUID,
        @PathParam("id") id: UUID,
        @Valid request: UpdateMenuRequest
    ): Menu {
        val updated = menuDao.update(id, request.name!!, request.active)
        if (updated == 0) throw NotFoundException("Menu not found")
        return menuDao.findById(id)!!
    }

    /** Deletes a menu by ID. Returns 204 on success, 404 if not found. */
    @DELETE
    @Path("/{id}")
    fun delete(@PathParam("locationId") locationId: UUID, @PathParam("id") id: UUID): Response {
        val deleted = menuDao.delete(id)
        if (deleted == 0) throw NotFoundException("Menu not found")
        return Response.noContent().build()
    }
}
