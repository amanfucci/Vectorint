package io.github.kamui2040.vectorint.presentation.activity

import io.github.kamui2040.vectorint.core.ActivityId
import io.github.kamui2040.vectorint.core.Direction
import io.github.kamui2040.vectorint.core.PredefinedCategory
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class HistoryFiltersTest {
    private val first = LocalDate.of(2026, 9, 1)
    private val last = first.withDayOfMonth(30)
    private val item =
        ActivityHistoryItemUi(
            id = ActivityId("train"),
            name = "Train ticket",
            direction = Direction.EXPENSE,
            amount = "€20",
            timing = ActivityTimingUi.PlannedMonth("September 2026"),
            categoryId = PredefinedCategory.PUBLIC_TRANSPORT.id,
            tags = listOf("work", "card"),
            dateStart = first,
            dateEnd = last,
        )

    @Test
    fun parentMatchesDescendantAndFiltersCombine() {
        val filters =
            HistoryFilters(
                categoryKey = PredefinedCategory.TRANSPORT.id.value,
                direction = Direction.EXPENSE,
                from = first.plusDays(10),
                to = first.plusDays(12),
                tags = setOf("work", "card"),
            )
        assertTrue(filters.matches(item))
        assertFalse(filters.copy(direction = Direction.INCOME).matches(item))
        assertFalse(filters.copy(tags = setOf("work", "cash")).matches(item))
        assertFalse(filters.copy(categoryKey = PredefinedCategory.FUEL.id.value).matches(item))
        assertTrue(filters.copy(categoryKey = PredefinedCategory.PUBLIC_TRANSPORT.id.value).matches(item))
    }

    @Test
    fun inclusiveDateBoundsAndInvalidRanges() {
        assertTrue(HistoryFilters(from = last).matches(item))
        assertTrue(HistoryFilters(to = first).matches(item))
        assertFalse(HistoryFilters(from = last.plusDays(1)).matches(item))
        assertFalse(HistoryFilters(to = first.minusDays(1)).matches(item))
        assertFalse(HistoryFilters(from = last, to = first).validRange)
        assertFalse(HistoryFilters(from = last, to = first).matches(item))
        val dated = item.copy(dateStart = first, dateEnd = first)
        assertFalse(HistoryFilters(from = first.plusDays(1)).matches(dated))
        assertTrue(HistoryFilters(from = first, to = first).matches(dated))
    }

    @Test
    fun otherIsDistinctFromAllCategories() {
        assertTrue(HistoryFilters().matches(item))
        assertFalse(HistoryFilters(categoryKey = "").matches(item))
        assertTrue(HistoryFilters(categoryKey = "").matches(item.copy(categoryId = null)))
    }
}
