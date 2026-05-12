package com.codeprogression.rop.db

import com.codeprogression.rop.core.Location
import org.jdbi.v3.sqlobject.customizer.Bind
import org.jdbi.v3.sqlobject.kotlin.RegisterKotlinMapper
import org.jdbi.v3.sqlobject.statement.GetGeneratedKeys
import org.jdbi.v3.sqlobject.statement.SqlQuery
import org.jdbi.v3.sqlobject.statement.SqlUpdate
import java.util.UUID

/** JDBI data access interface for [Location] CRUD operations. */
@RegisterKotlinMapper(Location::class)
interface LocationDAO {

    /** Returns all locations for a given restaurant, ordered by creation date descending. */
    @SqlQuery("SELECT * FROM locations WHERE restaurant_id = :restaurantId ORDER BY created_at DESC")
    fun findByRestaurantId(@Bind("restaurantId") restaurantId: UUID): List<Location>

    /** Returns a location by its ID, or null if not found. */
    @SqlQuery("SELECT * FROM locations WHERE id = :id")
    fun findById(@Bind("id") id: UUID): Location?

    /** Inserts a new location and returns the generated entity. */
    @SqlUpdate("INSERT INTO locations (restaurant_id, name, address) VALUES (:restaurantId, :name, :address)")
    @GetGeneratedKeys
    fun insert(
        @Bind("restaurantId") restaurantId: UUID,
        @Bind("name") name: String,
        @Bind("address") address: String?
    ): Location

    /** Updates a location's name and address. Returns the number of rows affected. */
    @SqlUpdate("UPDATE locations SET name = :name, address = :address, updated_at = now() WHERE id = :id")
    fun update(@Bind("id") id: UUID, @Bind("name") name: String, @Bind("address") address: String?): Int

    /** Deletes a location by ID. Returns the number of rows affected. */
    @SqlUpdate("DELETE FROM locations WHERE id = :id")
    fun delete(@Bind("id") id: UUID): Int
}
