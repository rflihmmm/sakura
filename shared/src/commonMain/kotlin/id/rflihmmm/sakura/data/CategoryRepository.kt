package id.rflihmmm.sakura.data

import id.rflihmmm.sakura.db.Categories
import id.rflihmmm.sakura.db.SakuraDatabase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class CategoryType(val dbValue: String) {
    EXPENSE("EXPENSE"),
    INCOME("INCOME");

    companion object {
        fun fromDbValue(value: String?): CategoryType {
            return entries.firstOrNull { it.dbValue.equals(value, ignoreCase = true) } ?: EXPENSE
        }
    }
}

enum class CategoryColorToken(val key: String) {
    PRIMARY("primary"),
    SECONDARY("secondary"),
    TERTIARY("tertiary"),
    ERROR("error"),
    VIOLET("violet"),
    BLUE("blue"),
    AQUA("aqua"),
    MINT("mint"),
    ORANGE("orange"),
    AMBER("amber"),
    ROSE("rose"),
    SLATE("slate");

    companion object {
        fun fromKey(key: String?): CategoryColorToken {
            return entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: PRIMARY
        }
    }
}

data class CategoryItem(
    val id: Long,
    val name: String,
    val type: CategoryType,
    val iconKey: String,
    val colorToken: CategoryColorToken,
    val isDefault: Boolean,
    val isArchived: Boolean,
    val sortOrder: Long,
    val parentId: Long?,
    val createdAt: Long,
)

data class CategoryGroup(
    val parent: CategoryItem,
    val subCategories: List<CategoryItem>,
)

data class ArchivedCategoryEntry(
    val category: CategoryItem,
    val parentName: String?,
)

enum class CategoryValidationError {
    EMPTY_NAME,
    DUPLICATE_NAME,
    LAST_ACTIVE_PARENT,
    PARENT_NOT_FOUND,
    PARENT_ARCHIVED,
    CATEGORY_NOT_FOUND,
    DATABASE_UNAVAILABLE,
}

sealed interface CategoryMutationResult {
    data class Success(val categoryId: Long) : CategoryMutationResult
    data class ValidationError(val reason: CategoryValidationError) : CategoryMutationResult
}

fun buildCategoryGroups(
    items: List<CategoryItem>,
    type: CategoryType,
    includeArchived: Boolean = false,
): List<CategoryGroup> {
    val filtered = items.filter { it.type == type && (includeArchived || !it.isArchived) }
    val parents = filtered
        .filter { it.parentId == null }
        .sortedWith(compareBy<CategoryItem> { it.sortOrder }.thenBy { it.id })
    val subsByParent = filtered
        .filter { it.parentId != null }
        .groupBy { it.parentId }

    return parents.map { parent ->
        val subs = subsByParent[parent.id]
            .orEmpty()
            .sortedWith(compareBy<CategoryItem> { it.sortOrder }.thenBy { it.id })
        CategoryGroup(parent = parent, subCategories = subs)
    }
}

fun buildArchivedEntries(
    items: List<CategoryItem>,
    type: CategoryType,
): List<ArchivedCategoryEntry> {
    val byId = items.associateBy { it.id }
    return items
        .filter { it.type == type && it.isArchived }
        .sortedWith(
            compareBy<CategoryItem> { it.parentId != null }
                .thenBy { it.sortOrder }
                .thenBy { it.id },
        )
        .map { item ->
            ArchivedCategoryEntry(
                category = item,
                parentName = item.parentId?.let { byId[it]?.name },
            )
        }
}

class CategoryRepository(
    private val database: SakuraDatabase?,
    private val nowProvider: () -> Long = { 0L },
) {
    private val _categories = MutableStateFlow(loadAll())
    val categories: StateFlow<List<CategoryItem>> = _categories.asStateFlow()

    fun reload() {
        _categories.value = loadAll()
    }

    private fun loadAll(): List<CategoryItem> {
        val queries = database?.sakuraDatabaseQueries ?: return emptyList()
        return queries.selectAllCategories().executeAsList().map { it.toDomain() }
    }

    fun createCategory(
        name: String,
        type: CategoryType,
        iconKey: String,
        colorToken: CategoryColorToken,
        parentId: Long? = null,
    ): CategoryMutationResult {
        val db = database ?: return CategoryMutationResult.ValidationError(CategoryValidationError.DATABASE_UNAVAILABLE)
        val trimmedName = name.trim()
        if (trimmedName.isEmpty()) {
            return CategoryMutationResult.ValidationError(CategoryValidationError.EMPTY_NAME)
        }

        val queries = db.sakuraDatabaseQueries
        var result: CategoryMutationResult? = null

        db.transaction {
            val all = queries.selectAllCategories().executeAsList().map { it.toDomain() }
            if (parentId != null) {
                val parent = all.firstOrNull { it.id == parentId && it.parentId == null && it.type == type }
                if (parent == null) {
                    result = CategoryMutationResult.ValidationError(CategoryValidationError.PARENT_NOT_FOUND)
                    return@transaction
                }
                if (parent.isArchived) {
                    result = CategoryMutationResult.ValidationError(CategoryValidationError.PARENT_ARCHIVED)
                    return@transaction
                }
            }

            val hasDuplicate = all.any { existing ->
                !existing.isArchived &&
                    existing.type == type &&
                    existing.parentId == parentId &&
                    existing.name.trim().equals(trimmedName, ignoreCase = true)
            }
            if (hasDuplicate) {
                result = CategoryMutationResult.ValidationError(CategoryValidationError.DUPLICATE_NAME)
                return@transaction
            }

            val nextSortOrder = (all
                .filter { it.type == type && it.parentId == parentId }
                .maxOfOrNull { it.sortOrder } ?: -1L) + 1L

            queries.insertCategory(
                name = trimmedName,
                type = type.dbValue,
                icon_key = iconKey.ifBlank { "category" },
                color_token = colorToken.key,
                is_default = 0L,
                sort_order = nextSortOrder,
                created_at = nowProvider(),
                parent_id = parentId,
            )
            val insertedId = queries.lastInsertCategoryId().executeAsOne()
            result = CategoryMutationResult.Success(insertedId)
        }

        reload()
        return result ?: CategoryMutationResult.ValidationError(CategoryValidationError.DATABASE_UNAVAILABLE)
    }

    fun updateCategory(
        id: Long,
        name: String,
        iconKey: String,
        colorToken: CategoryColorToken,
    ): CategoryMutationResult {
        val db = database ?: return CategoryMutationResult.ValidationError(CategoryValidationError.DATABASE_UNAVAILABLE)
        val trimmedName = name.trim()
        if (trimmedName.isEmpty()) {
            return CategoryMutationResult.ValidationError(CategoryValidationError.EMPTY_NAME)
        }

        val queries = db.sakuraDatabaseQueries
        var result: CategoryMutationResult? = null

        db.transaction {
            val all = queries.selectAllCategories().executeAsList().map { it.toDomain() }
            val existing = all.firstOrNull { it.id == id }
            if (existing == null) {
                result = CategoryMutationResult.ValidationError(CategoryValidationError.CATEGORY_NOT_FOUND)
                return@transaction
            }

            val hasDuplicate = all.any { other ->
                other.id != id &&
                    !other.isArchived &&
                    other.type == existing.type &&
                    other.parentId == existing.parentId &&
                    other.name.trim().equals(trimmedName, ignoreCase = true)
            }
            if (hasDuplicate) {
                result = CategoryMutationResult.ValidationError(CategoryValidationError.DUPLICATE_NAME)
                return@transaction
            }

            queries.updateCategory(
                name = trimmedName,
                icon_key = iconKey.ifBlank { existing.iconKey },
                color_token = colorToken.key,
                id = id,
            )
            result = CategoryMutationResult.Success(id)
        }

        reload()
        return result ?: CategoryMutationResult.ValidationError(CategoryValidationError.DATABASE_UNAVAILABLE)
    }

    fun archiveCategory(id: Long): CategoryMutationResult {
        val db = database ?: return CategoryMutationResult.ValidationError(CategoryValidationError.DATABASE_UNAVAILABLE)
        val queries = db.sakuraDatabaseQueries
        var result: CategoryMutationResult? = null

        db.transaction {
            val existing = queries.selectCategoryById(id).executeAsOneOrNull()?.toDomain()
            if (existing == null) {
                result = CategoryMutationResult.ValidationError(CategoryValidationError.CATEGORY_NOT_FOUND)
                return@transaction
            }
            if (existing.isArchived) {
                result = CategoryMutationResult.Success(id)
                return@transaction
            }

            if (existing.parentId == null) {
                val activeParentCount = queries
                    .countActiveParentCategoriesByType(existing.type.dbValue)
                    .executeAsOne()
                if (activeParentCount <= 1L) {
                    result = CategoryMutationResult.ValidationError(CategoryValidationError.LAST_ACTIVE_PARENT)
                    return@transaction
                }
                queries.archiveSubCategoriesByParent(id)
            }

            queries.setCategoryArchived(is_archived = 1L, id = id)
            result = CategoryMutationResult.Success(id)
        }

        reload()
        return result ?: CategoryMutationResult.ValidationError(CategoryValidationError.DATABASE_UNAVAILABLE)
    }

    fun restoreCategory(id: Long): CategoryMutationResult {
        val db = database ?: return CategoryMutationResult.ValidationError(CategoryValidationError.DATABASE_UNAVAILABLE)
        val queries = db.sakuraDatabaseQueries
        var result: CategoryMutationResult? = null

        db.transaction {
            val all = queries.selectAllCategories().executeAsList().map { it.toDomain() }
            val existing = all.firstOrNull { it.id == id }
            if (existing == null) {
                result = CategoryMutationResult.ValidationError(CategoryValidationError.CATEGORY_NOT_FOUND)
                return@transaction
            }
            if (!existing.isArchived) {
                result = CategoryMutationResult.Success(id)
                return@transaction
            }

            val hasDuplicate = all.any { other ->
                other.id != id &&
                    !other.isArchived &&
                    other.type == existing.type &&
                    other.parentId == existing.parentId &&
                    other.name.trim().equals(existing.name.trim(), ignoreCase = true)
            }
            if (hasDuplicate) {
                result = CategoryMutationResult.ValidationError(CategoryValidationError.DUPLICATE_NAME)
                return@transaction
            }

            // If restoring a sub-category whose parent is archived, restore the parent too
            val parentId = existing.parentId
            if (parentId != null) {
                val parent = all.firstOrNull { it.id == parentId }
                if (parent != null && parent.isArchived) {
                    val parentDuplicate = all.any { other ->
                        other.id != parent.id &&
                            !other.isArchived &&
                            other.type == parent.type &&
                            other.parentId == null &&
                            other.name.trim().equals(parent.name.trim(), ignoreCase = true)
                    }
                    if (parentDuplicate) {
                        result = CategoryMutationResult.ValidationError(CategoryValidationError.DUPLICATE_NAME)
                        return@transaction
                    }
                    queries.setCategoryArchived(is_archived = 0L, id = parent.id)
                }
            }

            queries.setCategoryArchived(is_archived = 0L, id = id)
            result = CategoryMutationResult.Success(id)
        }

        reload()
        return result ?: CategoryMutationResult.ValidationError(CategoryValidationError.DATABASE_UNAVAILABLE)
    }
}

private fun Categories.toDomain(): CategoryItem {
    return CategoryItem(
        id = id,
        name = name,
        type = CategoryType.fromDbValue(type),
        iconKey = icon_key,
        colorToken = CategoryColorToken.fromKey(color_token),
        isDefault = is_default != 0L,
        isArchived = is_archived != 0L,
        sortOrder = sort_order,
        parentId = parent_id,
        createdAt = created_at,
    )
}
