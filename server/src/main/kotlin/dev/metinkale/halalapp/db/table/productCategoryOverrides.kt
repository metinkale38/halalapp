package dev.metinkale.halalapp.db.table

import dev.metinkale.halalapp.db.entity.ProductCategoryOverride
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.javatime.timestamp
import org.jetbrains.exposed.v1.jdbc.deleteWhere
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.jetbrains.exposed.v1.jdbc.upsert
import java.time.Instant

object ProductCategoryOverridesTable : Table("product_category_overrides") {
    val productId = text("product_id")
    val categoryId = text("category_id")
    val updatedBy = text("updated_by")
    val updatedAt = timestamp("updated_at")

    override val primaryKey = PrimaryKey(productId)

    private fun map(row: ResultRow) = ProductCategoryOverride(
        productId = row[productId],
        categoryId = row[categoryId],
        updatedBy = row[updatedBy],
        updatedAt = row[updatedAt],
    )

    fun find(id: String): ProductCategoryOverride? = transaction {
        selectAll().where { productId eq id }.singleOrNull()?.let(::map)
    }

    fun allOverrides(): Map<String, String> = transaction {
        selectAll().associate { it[productId] to it[categoryId] }
    }

    fun upsert(id: String, categoryId: String, actor: String) = transaction {
        upsert(productId) {
            it[productId] = id
            it[ProductCategoryOverridesTable.categoryId] = categoryId
            it[updatedBy] = actor
            it[updatedAt] = Instant.now()
        }
    }

    fun deleteOverride(id: String) = transaction {
        deleteWhere { productId eq id }
    }
}
