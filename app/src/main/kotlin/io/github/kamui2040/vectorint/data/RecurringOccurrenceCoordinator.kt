package io.github.kamui2040.vectorint.data

import io.github.kamui2040.vectorint.core.ActivityEntry
import io.github.kamui2040.vectorint.core.ActivityId
import io.github.kamui2040.vectorint.core.BudgetMonth
import io.github.kamui2040.vectorint.core.CurrencyCode
import io.github.kamui2040.vectorint.core.RecurringOccurrenceGenerator
import java.time.Clock
import java.time.LocalDate
import java.util.UUID

internal fun interface RecurringOccurrenceActivityIdFactory {
    fun create(): ActivityId
}

internal fun interface RecurringOccurrenceUpdater {
    suspend fun refresh(
        month: BudgetMonth,
        currency: CurrencyCode,
    ): List<ActivityEntry>
}

internal class RecurringOccurrenceCoordinator(
    private val repository: RecurringOccurrenceRepository,
    private val idFactory: RecurringOccurrenceActivityIdFactory =
        RecurringOccurrenceActivityIdFactory { ActivityId(UUID.randomUUID().toString()) },
    private val clock: Clock = Clock.systemDefaultZone(),
) : RecurringOccurrenceUpdater {
    override suspend fun refresh(
        month: BudgetMonth,
        currency: CurrencyCode,
    ): List<ActivityEntry> {
        val items = repository.loadRecurringItems()
        val today = LocalDate.now(clock)
        val occurrences =
            items.flatMap { item ->
                require(item.amount.currency == currency) {
                    "Recurring activity currency must match the account currency"
                }
                RecurringOccurrenceGenerator.generate(
                    item = item,
                    month = month,
                    today = today,
                    autoBookedAt = { date -> date.atStartOfDay(clock.zone).toInstant() },
                    activityId = idFactory::create,
                )
            }
        return repository.reconcileRecurringOccurrences(
            activities = occurrences,
            automaticallyConfirmedItems = items.filterNot { it.schedule.requireManualConfirmation }.map { it.id }.toSet(),
            today = today,
            zone = clock.zone,
        )
    }
}
