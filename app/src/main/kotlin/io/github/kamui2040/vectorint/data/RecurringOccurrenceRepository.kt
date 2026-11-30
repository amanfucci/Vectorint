package io.github.kamui2040.vectorint.data

import io.github.kamui2040.vectorint.core.ActivityEntry
import io.github.kamui2040.vectorint.core.RecurringItem
import io.github.kamui2040.vectorint.core.RecurringItemId
import java.time.LocalDate
import java.time.ZoneId

internal interface RecurringOccurrenceRepository {
    suspend fun loadRecurringItems(): List<RecurringItem>

    suspend fun ensureRecurringOccurrences(activities: List<ActivityEntry>): List<ActivityEntry>

    suspend fun reconcileRecurringOccurrences(
        activities: List<ActivityEntry>,
        automaticallyConfirmedItems: Set<RecurringItemId>,
        today: LocalDate,
        zone: ZoneId,
    ): List<ActivityEntry> = if (activities.isEmpty()) emptyList() else ensureRecurringOccurrences(activities)
}
