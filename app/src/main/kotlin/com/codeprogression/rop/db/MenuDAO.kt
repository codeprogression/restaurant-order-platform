package com.codeprogression.rop.db

import com.codeprogression.rop.core.Menu
import org.jdbi.v3.sqlobject.customizer.Bind
import org.jdbi.v3.sqlobject.kotlin.RegisterKotlinMapper
import org.jdbi.v3.sqlobject.statement.GetGeneratedKeys
import org.jdbi.v3.sqlobject.statement.SqlQuery
import org.jdbi.v3.sqlobject.statement.SqlUpdate
import java.util.UUID

/** JDBI data access interface for [Menu] CRUD operations. */
@RegisterKotlinMapper(Menu::class)
interface MenuDAO {

    /** Returns all menus for a given location, ordered by creation date descending. */
    @SqlQuery("SELECT * FROM menus WHERE location_id = :locationId ORDER BY created_at DESC")
    fun findByLocationId(@Bind("locationId") locationId: UUID): List<Menu>

    /** Returns a menu by its ID, or null if not found. */
    @SqlQuery("SELECT * FROM menus WHERE id = :id")
    fun findById(@Bind("id") id: UUID): Menu?

    /** Inserts a new menu and returns the generated entity. */
    @SqlUpdate("INSERT INTO menus (location_id, name) VALUES (:locationId, :name)")
    @GetGeneratedKeys
    fun insert(@Bind("locationId") locationId: UUID, @Bind("name") name: String): Menu

    /** Updates a menu's name and active status. Returns the number of rows affected. */
    @SqlUpdate("UPDATE menus SET name = :name, active = :active, updated_at = now() WHERE id = :id")
    fun update(@Bind("id") id: UUID, @Bind("name") name: String, @Bind("active") active: Boolean): Int

    /** Deletes a menu by ID. Returns the number of rows affected. */
    @SqlUpdate("DELETE FROM menus WHERE id = :id")
    fun delete(@Bind("id") id: UUID): Int
}
