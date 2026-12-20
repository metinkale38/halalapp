package dev.metinkale.halalapp.worker.productprocessor

import dev.metinkale.halalapp.db.entity.Ingredient
import dev.metinkale.halalapp.db.entity.MEAT_CATEGORY_ID
import dev.metinkale.halalapp.db.entity.Product
import dev.metinkale.halalapp.db.entity.ProductInsights
import dev.metinkale.halalapp.db.table.ClassificationsTable
import dev.metinkale.halalapp.db.table.CategoriesTable
import dev.metinkale.halalapp.db.table.ProductInsightsTable
import dev.metinkale.halalapp.domain.Confidence
import dev.metinkale.halalapp.domain.Status
import org.jetbrains.exposed.v1.jdbc.transactions.transaction

private val unknownIngredient = ClassificationsTable.findById("unknown_ingredient")!!

fun process(sources: List<SourceProduct>): List<Product> = transaction {
    val products = sources.map { mapToProduct(it) }
    val insights = ProductInsightsTable.findAllByBarcode(products.map { it.id }).groupBy { it.product_id }
    products.mapIndexed { index, product ->
        product.checkEmpty()
            .processTags()
            .processInsights(insights[product.id] ?: emptyList())
            .withCategory(sources[index])
    }
}

private fun Product.withCategory(source: SourceProduct): Product {
    val resolved = if (source.source == ProductSource.OFF) {
        CategoryResolver.resolveForProduct(
            source.categoriesHierarchy,
            source.tags,
            source.ingredients.size,
        )
    } else null
    val categoryId = when {
        resolved == MEAT_CATEGORY_ID -> MEAT_CATEGORY_ID
        source.categoryOverrideId != null -> source.categoryOverrideId
        source.source == ProductSource.CUSTOM -> source.customCategoryId ?: CategoryResolver.OTHER
        status.contains(Status.INCOMPLETE) -> null
        else -> resolved
    }
    if (categoryId == MEAT_CATEGORY_ID) {
        return copy(categoryId = null)
    }
    if (categoryId != null && CategoriesTable.findById(categoryId)?.parentId == null) {
        return copy(categoryId = null)
    }
    return copy(categoryId = categoryId)
}

private fun Product.checkEmpty(): Product {
    return if (ingredients.isEmpty()) copy(
        unknownIngredients = unknownIngredients + Ingredient(
            "empty",
            "Keine Zutatenliste",
            unknownIngredient
        )
    )
    else this
}


private fun Product.processTags(): Product {
    val classifications = tags.mapNotNull { ClassificationsTable.findById(it) }
    val animalIngredients = if (classifications.any { it.animal }) classifications.filter { it.animal }
        .map { Ingredient("", "", it) } else animalIngredients
    val alcoholIngredients = if (classifications.any { it.alcohol }) classifications.filter { it.alcohol }
        .map { Ingredient("", "", it) } else alcoholIngredients
    val unknownIngredients = if (classifications.any { it.animal } && classifications.any { it.alcohol })
        emptyList() else unknownIngredients

    return copy(
        animalIngredients = animalIngredients,
        alcoholIngredients = alcoholIngredients,
        unknownIngredients = unknownIngredients,
        status = buildStatus(animalIngredients, alcoholIngredients, unknownIngredients),
    )
}

private fun Product.processInsights(insights: List<ProductInsights>): Product {
    val insight = insights.maxByOrNull { it.date } ?: return this
    val alcohol = insight.alcohol.filter { it.alcohol }.map { Ingredient("", "", it) }
    val animal = insight.animal.filter { it.animal }.map { Ingredient("", "", it) }
    return copy(
        unknownIngredients = emptyList(),
        alcoholIngredients = alcohol,
        animalIngredients = animal,
        status = buildStatus(animal, alcohol, emptyList()),
        confidence = Confidence.MANUFACTURER
    )
}
