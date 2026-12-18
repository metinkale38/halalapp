package dev.metinkale.halalapp.db.entity

import java.time.Instant

data class ProductCategoryOverride(
    val productId: String,
    val categoryId: String,
    val updatedBy: String,
    val updatedAt: Instant,
)
