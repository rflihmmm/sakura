package id.rflihmmm.sakura.data

enum class TimeFilterPreset(
    val startMinutes: Int?,
    val endMinutes: Int?,
) {
    MORNING(startMinutes = 5 * 60, endMinutes = 10 * 60 + 59),     // 05:00 - 10:59
    AFTERNOON(startMinutes = 11 * 60, endMinutes = 15 * 60 + 59), // 11:00 - 15:59
    NIGHT(startMinutes = 16 * 60, endMinutes = 23 * 60 + 59),     // 16:00 - 23:59
    CUSTOM(startMinutes = null, endMinutes = null),
}

const val DEFAULT_TIME_FROM_MINUTES: Int = 1           // 00:01
const val DEFAULT_TIME_TO_MINUTES: Int = 23 * 60 + 59 // 23:59

data class ActivityFilter(
    val type: TransactionType? = null,
    val categoryIds: Set<Long> = emptySet(),
    val dateFrom: SimpleDate? = null,
    val dateTo: SimpleDate? = null,
    val timePreset: TimeFilterPreset? = null,
    val timeFromMinutes: Int? = null,
    val timeToMinutes: Int? = null,
    val pocketIds: Set<Long> = emptySet(),
) {
    val isActive: Boolean
        get() = type != null ||
            categoryIds.isNotEmpty() ||
            dateFrom != null ||
            dateTo != null ||
            timePreset != null ||
            timeFromMinutes != null ||
            timeToMinutes != null ||
            pocketIds.isNotEmpty()

    val hasDateRange: Boolean
        get() = dateFrom != null || dateTo != null

    fun withTimePreset(preset: TimeFilterPreset?): ActivityFilter {
        return when (preset) {
            null -> copy(timePreset = null, timeFromMinutes = null, timeToMinutes = null)
            TimeFilterPreset.CUSTOM -> copy(
                timePreset = TimeFilterPreset.CUSTOM,
                timeFromMinutes = timeFromMinutes ?: DEFAULT_TIME_FROM_MINUTES,
                timeToMinutes = timeToMinutes ?: DEFAULT_TIME_TO_MINUTES,
            )
            else -> copy(
                timePreset = preset,
                timeFromMinutes = preset.startMinutes,
                timeToMinutes = preset.endMinutes,
            )
        }
    }

    fun withTimeFrom(minutes: Int): ActivityFilter {
        return copy(
            timePreset = TimeFilterPreset.CUSTOM,
            timeFromMinutes = minutes,
            timeToMinutes = timeToMinutes ?: DEFAULT_TIME_TO_MINUTES,
        )
    }

    fun withTimeTo(minutes: Int): ActivityFilter {
        return copy(
            timePreset = TimeFilterPreset.CUSTOM,
            timeFromMinutes = timeFromMinutes ?: DEFAULT_TIME_FROM_MINUTES,
            timeToMinutes = minutes,
        )
    }
}

fun formatMinutesHHmm(totalMinutes: Int): String {
    val clamped = totalMinutes.coerceIn(0, 23 * 60 + 59)
    val h = clamped / 60
    val m = clamped % 60
    return "${h.toString().padStart(2, '0')}:${m.toString().padStart(2, '0')}"
}

fun applyActivityFilter(
    transactions: List<TransactionItem>,
    filter: ActivityFilter,
    categories: List<CategoryItem>,
    searchQuery: String = "",
): List<TransactionItem> {
    val expandedCategoryIds = if (filter.categoryIds.isEmpty()) {
        emptySet()
    } else {
        val childrenByParent = categories
            .filter { it.parentId != null }
            .groupBy { it.parentId!! }
        buildSet {
            filter.categoryIds.forEach { id ->
                add(id)
                childrenByParent[id]?.forEach { child -> add(child.id) }
            }
        }
    }

    val effectiveTimeFrom = when {
        filter.timeFromMinutes != null -> filter.timeFromMinutes
        filter.timeToMinutes != null -> DEFAULT_TIME_FROM_MINUTES
        else -> null
    }
    val effectiveTimeTo = when {
        filter.timeToMinutes != null -> filter.timeToMinutes
        filter.timeFromMinutes != null -> DEFAULT_TIME_TO_MINUTES
        else -> null
    }

    val trimmedQuery = searchQuery.trim()

    return transactions.filter { tx ->
        if (filter.type != null && tx.type != filter.type) return@filter false

        if (expandedCategoryIds.isNotEmpty()) {
            val catId = tx.categoryId
            if (catId == null || catId !in expandedCategoryIds) return@filter false
        }

        if (filter.pocketIds.isNotEmpty()) {
            val matchesSource = tx.pocketId in filter.pocketIds
            val matchesDest = tx.toPocketId != null && tx.toPocketId in filter.pocketIds
            if (!matchesSource && !matchesDest) return@filter false
        }

        if (filter.dateFrom != null || filter.dateTo != null) {
            val txDate = SakuraDateTime.epochMillisToLocalDate(tx.occurredAt)
            if (filter.dateFrom != null && txDate < filter.dateFrom) return@filter false
            if (filter.dateTo != null && txDate > filter.dateTo) return@filter false
        }

        if (effectiveTimeFrom != null && effectiveTimeTo != null) {
            val (h, m) = SakuraDateTime.epochMillisToHourMinute(tx.occurredAt)
            val txMinutes = h * 60 + m
            val matchesTime = if (effectiveTimeFrom <= effectiveTimeTo) {
                txMinutes in effectiveTimeFrom..effectiveTimeTo
            } else {
                txMinutes >= effectiveTimeFrom || txMinutes <= effectiveTimeTo
            }
            if (!matchesTime) return@filter false
        }

        if (trimmedQuery.isNotEmpty()) {
            val matchesSearch = tx.note.contains(trimmedQuery, ignoreCase = true) ||
                (tx.categoryName?.contains(trimmedQuery, ignoreCase = true) == true) ||
                tx.pocketName.contains(trimmedQuery, ignoreCase = true) ||
                (tx.toPocketName?.contains(trimmedQuery, ignoreCase = true) == true)
            if (!matchesSearch) return@filter false
        }

        true
    }
}
