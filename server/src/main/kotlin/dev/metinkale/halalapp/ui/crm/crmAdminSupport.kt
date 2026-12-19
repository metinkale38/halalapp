package dev.metinkale.halalapp.ui.crm

import dev.metinkale.halalapp.db.entity.Entity
import dev.metinkale.halalapp.db.table.CategoryMappingTable
import dev.metinkale.halalapp.db.table.CategoriesTable
import dev.metinkale.halalapp.db.table.ClassificationsTable
import dev.metinkale.halalapp.db.table.CrmTable
import dev.metinkale.halalapp.db.table.IngredientsTable
import dev.metinkale.halalapp.db.table.ProductInsightsTable
import dev.metinkale.halalapp.db.table.ProductParentTable
import dev.metinkale.halalapp.db.table.ProductsCustomTable
import dev.metinkale.halalapp.db.table.ProductsOffTable
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import java.util.Locale

@Serializable
data class DuplicateChildView(
    val id: String,
    val brand: String = "",
    val name: String = "",
)

private val duplicateChildJson = Json { ignoreUnknownKeys = true }

fun duplicateChildren(values: Map<String, String>): List<DuplicateChildView> {
    val raw = values["child_details"].orEmpty()
    if (raw.isBlank()) return emptyList()
    return runCatching { duplicateChildJson.decodeFromString<List<DuplicateChildView>>(raw) }
        .getOrDefault(emptyList())
}

fun <T : Entity> CrmTable<T>.readValues(row: ResultRow): Map<String, String> =
    getCrmFields().associate { field -> field.name to field.read(row) }

fun <T : Entity> CrmTable<T>.displayValues(values: Map<String, String>): Map<String, String> {
    if (this !== ProductParentTable) return values
    if (values.containsKey("child_ids")) return values
    val child = productInfo(values["child_id"].orEmpty())
    val parent = productInfo(values["parent_id"].orEmpty())
    return values + mapOf(
        "child_brand" to child?.brand.orEmpty(),
        "child_name" to productName(values["child_id"].orEmpty(), child),
        "child_label" to productLabel(child),
        "parent_brand" to parent?.brand.orEmpty(),
        "parent_name" to productName(values["parent_id"].orEmpty(), parent),
        "parent_label" to productLabel(parent),
    )
}

fun <T : Entity> CrmTable<T>.fieldLabel(name: String): String = when (name) {
    "child_id" -> "Dublette (Barcode)"
    "child_name" -> "Dublette"
    "child_ids" -> "Dubletten"
    "child_label" -> "Marke + Name (Dublette)"
    "parent_id" -> "EAN (Hauptprodukt)"
    "parent_name" -> "Marke + Name (Hauptprodukt)"
    "parent_label" -> "Marke + Name (Hauptprodukt)"
    else -> getCrmFields().firstOrNull { it.name == name }?.label ?: name
}

private data class ProductInfo(val brand: String, val name: String)

private fun productInfo(id: String): ProductInfo? {
    if (id.isBlank()) return null
    return transaction {
        ProductsOffTable.selectAll().where { ProductsOffTable.id eq id }.singleOrNull()
            ?.let { ProductInfo(it[ProductsOffTable.brand], it[ProductsOffTable.name]) }
            ?: ProductsCustomTable.selectAll().where { ProductsCustomTable.id eq id }.singleOrNull()
                ?.let { ProductInfo(it[ProductsCustomTable.brand], it[ProductsCustomTable.name]) }
    }
}

private fun productName(id: String, info: ProductInfo?): String = when {
    info != null -> info.name
    id.isBlank() -> "–"
    else -> "Unbekannt"
}

private fun productLabel(info: ProductInfo?): String =
    listOfNotNull(
        info?.brand?.takeIf { it.isNotBlank() },
        info?.name?.takeIf { it.isNotBlank() },
    ).joinToString(" ")

val <T : Entity> CrmTable<T>.listFieldNames: List<String>
    get() = when (this) {
        ClassificationsTable -> listOf("id", "name", "status", "animal", "alcohol")
        IngredientsTable -> listOf("id", "name", "classification")
        ProductInsightsTable -> listOf("product_id", "date", "animal", "alcohol")
        ProductParentTable -> listOf("parent_id", "parent_name", "child_ids")
        CategoriesTable -> listOf("id", "name", "parent_id", "hidden")
        CategoryMappingTable -> listOf("id", "category_id")
    }

val <T : Entity> CrmTable<T>.searchFieldNames: List<String>
    get() = when (this) {
        ClassificationsTable -> listOf("id", "name", "status", "animal", "alcohol")
        IngredientsTable -> listOf("id", "name", "classification")
        ProductInsightsTable -> listOf("id", "product_id", "content", "date", "animal", "alcohol")
        ProductParentTable -> listOf("parent_id", "parent_name", "child_ids")
        CategoriesTable -> listOf("id", "name", "parent_id", "hidden")
        CategoryMappingTable -> listOf("id", "category_id")
    }

fun <T : Entity> CrmTable<T>.entryTitle(values: Map<String, String>): String = when (this) {
    ClassificationsTable -> values["name"].orEmpty()
    IngredientsTable -> values["name"].orEmpty()
    ProductInsightsTable -> values["product_id"].orEmpty()
    ProductParentTable -> "${values["child_id"].orEmpty()} → ${values["parent_id"].orEmpty()}"
    CategoriesTable -> values["name"].orEmpty()
    CategoryMappingTable -> "${values["id"].orEmpty()} → ${values["category_id"].orEmpty()}"
}

fun <T : Entity> CrmTable<T>.searchMatches(values: Map<String, String>, query: String): Boolean {
    val needle = query.trim().lowercase(Locale.GERMAN)
    if (needle.isEmpty()) return true
    return searchFieldNames.any { field ->
        values[field].orEmpty().lowercase(Locale.GERMAN).contains(needle)
    }
}
