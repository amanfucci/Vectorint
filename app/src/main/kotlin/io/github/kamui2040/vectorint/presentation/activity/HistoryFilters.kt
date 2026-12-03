package io.github.kamui2040.vectorint.presentation.activity

import io.github.kamui2040.vectorint.core.CategoryId
import io.github.kamui2040.vectorint.core.Direction
import java.time.LocalDate

internal data class HistoryFilters(
    // null = all categories; empty string = uncategorized (Other).
    val categoryKey: String? = null,
    val direction: Direction? = null,
    val from: LocalDate? = null,
    val to: LocalDate? = null,
    val tags: Set<String> = emptySet(),
    val accountKey: String? = null,
) {
    val validRange: Boolean
        get() = from == null || to == null || !from.isAfter(to)

    fun matches(item: ActivityHistoryItemUi): Boolean {
        if (!validRange) return false
        if (accountKey != null && item.accountId?.value != accountKey) return false
        if (direction != null && item.direction != direction) return false
        if (categoryKey != null) {
            if (categoryKey.isEmpty()) {
                if (item.categoryId != null) return false
            } else {
                val selected = CategoryId(categoryKey)
                if (item.categoryId != selected && item.categoryRootId != selected) return false
            }
        }
        if (!item.tags.containsAll(tags)) return false
        if (from != null && (item.dateEnd == null || item.dateEnd.isBefore(from))) return false
        if (to != null && (item.dateStart == null || item.dateStart.isAfter(to))) return false
        return true
    }
}
