package dev.metinkale.halalapp.service

import dev.metinkale.halalapp.db.table.ProcessedProductsTable
import dev.metinkale.halalapp.db.table.ProductParentTable
import dev.metinkale.halalapp.domain.Confidence
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.inList
import org.jetbrains.exposed.v1.core.notInSubQuery
import org.jetbrains.exposed.v1.jdbc.select
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import java.time.LocalDate
import java.time.ZoneOffset

data class IndexableProduct(
    val id: String,
    val lastUpdated: LocalDate,
)

object SitemapService {
    private val manufacturerConfidences = Confidence.entries.filter { it >= Confidence.MANUFACTURER }

    fun indexableProducts(): List<IndexableProduct> = transaction {
        val duplicates = ProductParentTable.select(ProductParentTable.childId)
        ProcessedProductsTable
            .select(ProcessedProductsTable.id, ProcessedProductsTable.lastUpdated)
            .where {
                (ProcessedProductsTable.confidence inList manufacturerConfidences) and
                        ProcessedProductsTable.filter and
                        ProcessedProductsTable.id.notInSubQuery(duplicates)
            }
            .map {
                IndexableProduct(
                    id = it[ProcessedProductsTable.id].value,
                    lastUpdated = it[ProcessedProductsTable.lastUpdated].atZone(ZoneOffset.UTC).toLocalDate(),
                )
            }
    }
}
