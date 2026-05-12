package com.codeprogression.rop.db

import com.codeprogression.rop.core.Restaurant
import org.jdbi.v3.sqlobject.customizer.Bind
import org.jdbi.v3.sqlobject.kotlin.RegisterKotlinMapper
import org.jdbi.v3.sqlobject.statement.GetGeneratedKeys
import org.jdbi.v3.sqlobject.statement.SqlQuery
import org.jdbi.v3.sqlobject.statement.SqlUpdate
import java.util.UUID

/** JDBI data access interface for [Restaurant] CRUD operations. */
@RegisterKotlinMapper(Restaurant::class)
interface RestaurantDAO {

    /** Returns all restaurants ordered by creation date descending. */
    @SqlQuery("SELECT * FROM restaurants ORDER BY created_at DESC")
    fun findAll(): List<Restaurant>

    /** Returns a restaurant by its ID, or null if not found. */
    @SqlQuery("SELECT * FROM restaurants WHERE id = :id")
    fun findById(@Bind("id") id: UUID): Restaurant?

    /** Inserts a new restaurant and returns the generated entity. */
    @SqlUpdate("INSERT INTO restaurants (name) VALUES (:name)")
    @GetGeneratedKeys
    fun insert(@Bind("name") name: String): Restaurant

    /** Updates a restaurant's name. Returns the number of rows affected. */
    @SqlUpdate("UPDATE restaurants SET name = :name, updated_at = now() WHERE id = :id")
    fun update(@Bind("id") id: UUID, @Bind("name") name: String): Int

    /** Deletes a restaurant by ID. Returns the number of rows affected. */
    @SqlUpdate("DELETE FROM restaurants WHERE id = :id")
    fun delete(@Bind("id") id: UUID): Int
}
