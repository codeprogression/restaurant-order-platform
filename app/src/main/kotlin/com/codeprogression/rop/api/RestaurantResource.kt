package com.codeprogression.rop.api

import com.codeprogression.rop.core.Restaurant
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
 * REST resource for managing restaurants.
 * Provides CRUD operations at `/restaurants`.
 */
@Path("/restaurants")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
class RestaurantResource(private val dao: RestaurantDAO) {

    data class CreateRestaurantRequest(@field:NotEmpty val name: String? = null)
    data class UpdateRestaurantRequest(@field:NotEmpty val name: String? = null)

    /** Returns all restaurants, ordered by creation date descending. */
    @GET
    fun list(): List<Restaurant> = dao.findAll()

    /** Returns a single restaurant by ID. Throws 404 if not found. */
    @GET
    @Path("/{id}")
    fun get(@PathParam("id") id: UUID): Restaurant =
        dao.findById(id) ?: throw NotFoundException("Restaurant not found")

    /** Creates a new restaurant. Returns 201 with the created entity. */
    @POST
    fun create(@Valid request: CreateRestaurantRequest): Response {
        val restaurant = dao.insert(request.name!!)
        return Response.status(Response.Status.CREATED).entity(restaurant).build()
    }

    /** Updates an existing restaurant's name. Throws 404 if not found. */
    @PUT
    @Path("/{id}")
    fun update(@PathParam("id") id: UUID, @Valid request: UpdateRestaurantRequest): Restaurant {
        val updated = dao.update(id, request.name!!)
        if (updated == 0) throw NotFoundException("Restaurant not found")
        return dao.findById(id)!!
    }

    /** Deletes a restaurant by ID. Returns 204 on success, 404 if not found. */
    @DELETE
    @Path("/{id}")
    fun delete(@PathParam("id") id: UUID): Response {
        val deleted = dao.delete(id)
        if (deleted == 0) throw NotFoundException("Restaurant not found")
        return Response.noContent().build()
    }
}
