package com.codeprogression.rop.db

import com.codeprogression.rop.core.MenuItem
import org.jdbi.v3.sqlobject.customizer.Bind
import org.jdbi.v3.sqlobject.kotlin.RegisterKotlinMapper
import org.jdbi.v3.sqlobject.statement.GetGeneratedKeys
import org.jdbi.v3.sqlobject.statement.SqlQuery
import org.jdbi.v3.sqlobject.statement.SqlUpdate
import java.util.UUID

/** JDBI data access interface for [MenuItem] CRUD operations. */
@RegisterKotlinMapper(MenuItem::class)
interface MenuItemDAO {

    /** Returns all menu items for a given menu, ordered by name. */
    @SqlQuery("SELECT * FROM menu_items WHERE menu_id = :menuId ORDER BY name")
    fun findByMenuId(@Bind("menuId") menuId: UUID): List<MenuItem>

    /** Returns a menu item by its ID, or null if not found. */
    @SqlQuery("SELECT * FROM menu_items WHERE id = :id")
    fun findById(@Bind("id") id: UUID): MenuItem?

    /** Inserts a new menu item and returns the generated entity. */
    @SqlUpdate("""
        INSERT INTO menu_items (menu_id, name, description, price_cents)
        VALUES (:menuId, :name, :description, :priceCents)
    """)
    @GetGeneratedKeys
    fun insert(
        @Bind("menuId") menuId: UUID,
        @Bind("name") name: String,
        @Bind("description") description: String?,
        @Bind("priceCents") priceCents: Int
    ): MenuItem

    /** Updates a menu item's fields. Returns the number of rows affected. */
    @SqlUpdate("""
        UPDATE menu_items
        SET name = :name, description = :description, price_cents = :priceCents,
            active = :active, updated_at = now()
        WHERE id = :id
    """)
    fun update(
        @Bind("id") id: UUID,
        @Bind("name") name: String,
        @Bind("description") description: String?,
        @Bind("priceCents") priceCents: Int,
        @Bind("active") active: Boolean
    ): Int

    /** Deletes a menu item by ID. Returns the number of rows affected. */
    @SqlUpdate("DELETE FROM menu_items WHERE id = :id")
    fun delete(@Bind("id") id: UUID): Int
}
