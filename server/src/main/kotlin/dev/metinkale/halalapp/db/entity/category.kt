package dev.metinkale.halalapp.db.entity

const val OTHER_CATEGORY_ID = "sonstiges"
const val MEAT_CATEGORY_ID = "fleisch"

data class Category(
    override val id: String,
    val name: String,
    val parentId: String?,
    val hidden: Boolean = false,
    val description: String = "",
) : Entity

data class CategoryMapping(
    override val id: String,
    val categoryId: String,
) : Entity
