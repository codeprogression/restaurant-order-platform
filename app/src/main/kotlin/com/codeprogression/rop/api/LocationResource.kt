package com.codeprogression.rop.api

import com.codeprogression.rop.core.Location
import com.codeprogression.rop.db.LocationDAO
import com.codeprogression.rop.db.RestaurantDAO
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
 * REST resource for managing locations within a restaurant.
 * Provides CRUD operations at `/restaurants/{restaurantId}/locations`.
 */
@Path("/restaurants/{restaurantId}/locations")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
class LocationResource(
    private val locationDao: LocationDAO,
    private val restaurantDao: RestaurantDAO
) {

    data class CreateLocationRequest(
        @field:NotEmpty val name: String? = null,
        val address: String? = null
    )

    data class UpdateLocationRequest(
        @field:NotEmpty val name: String? = null,
        val address: String? = null
    )

    /** Returns all locations for a given restaurant. Throws 404 if restaurant not found. */
    @GET
    fun list(@PathParam("restaurantId") restaurantId: UUID): List<Location> {
        restaurantDao.findById(restaurantId) ?: throw NotFoundException("Restaurant not found")
        return locationDao.findByRestaurantId(restaurantId)
    }

    /** Returns a single location by ID. Throws 404 if not found. */
    @GET
    @Path("/{id}")
    fun get(@PathParam("restaurantId") restaurantId: UUID, @PathParam("id") id: UUID): Location =
        locationDao.findById(id) ?: throw NotFoundException("Location not found")

    /** Creates a new location under the specified restaurant. Returns 201 with the created entity. */
    @POST
    fun create(
        @PathParam("restaurantId") restaurantId: UUID,
        @Valid request: CreateLocationRequest
    ): Response {
        restaurantDao.findById(restaurantId) ?: throw NotFoundException("Restaurant not found")
        val location = locationDao.insert(restaurantId, request.name!!, request.address)
        return Response.status(Response.Status.CREATED).entity(location).build()
    }

    /** Updates an existing location's name and address. Throws 404 if not found. */
    @PUT
    @Path("/{id}")
    fun update(
        @PathParam("restaurantId") restaurantId: UUID,
        @PathParam("id") id: UUID,
        @Valid request: UpdateLocationRequest
    ): Location {
        val updated = locationDao.update(id, request.name!!, request.address)
        if (updated == 0) throw NotFoundException("Location not found")
        return locationDao.findById(id)!!
    }

    /** Deletes a location by ID. Returns 204 on success, 404 if not found. */
    @DELETE
    @Path("/{id}")
    fun delete(@PathParam("restaurantId") restaurantId: UUID, @PathParam("id") id: UUID): Response {
        val deleted = locationDao.delete(id)
        if (deleted == 0) throw NotFoundException("Location not found")
        return Response.noContent().build()
    }
}
