package io.github.kamui2040.vectorint.presentation.overview

import io.github.kamui2040.vectorint.core.Account
import io.github.kamui2040.vectorint.core.ActivityEntry
import io.github.kamui2040.vectorint.core.ActivityId
import io.github.kamui2040.vectorint.core.ActivitySource
import io.github.kamui2040.vectorint.core.BudgetMonth
import io.github.kamui2040.vectorint.core.CategoryCatalog
import io.github.kamui2040.vectorint.core.CategoryId
import io.github.kamui2040.vectorint.core.CustomCategory
import io.github.kamui2040.vectorint.core.Direction
import io.github.kamui2040.vectorint.core.ExpenseBreakdownCalculator
import io.github.kamui2040.vectorint.core.ExpenseBreakdownResult
import io.github.kamui2040.vectorint.core.Money
import io.github.kamui2040.vectorint.core.RecurringItem
import io.github.kamui2040.vectorint.core.RecurringItemId
import io.github.kamui2040.vectorint.core.RecurringOccurrenceGenerator
import io.github.kamui2040.vectorint.core.UnsafeReason
import io.github.kamui2040.vectorint.core.isOverviewExpense
import io.github.kamui2040.vectorint.data.BudgetRepository
import io.github.kamui2040.vectorint.data.RecurringOccurrenceUpdater
import io.github.kamui2040.vectorint.presentation.activity.ActivityDisplayFormatter
import io.github.kamui2040.vectorint.presentation.activity.ActivityHistoryItemUi
import io.github.kamui2040.vectorint.presentation.activity.HistoryFilters
import io.github.kamui2040.vectorint.presentation.activity.historyDate
import io.github.kamui2040.vectorint.presentation.activity.toHistoryUi
import io.github.kamui2040.vectorint.presentation.format.RegionalFormatter
import kotlinx.coroutines.CancellationException
import java.time.Clock
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID

internal data class OverviewSliceUi(
    val categoryId: CategoryId?,
    val amount: String,
    val share: String,
    val fraction: Float,
    val activities: List<OverviewActivityUi> = emptyList(),
)

internal data class OverviewActivityUi(
    val historyItem: ActivityHistoryItemUi,
    val previewEntry: ActivityEntry? = null,
)

internal sealed interface OverviewUiState {
    val monthLabel: String

    data class Loading(
        override val monthLabel: String,
    ) : OverviewUiState

    data class NeedsCurrentFunds(
        override val monthLabel: String,
    ) : OverviewUiState

    data class Empty(
        override val monthLabel: String,
        val total: String? = null,
        val filteredAccountName: String? = null,
    ) : OverviewUiState

    data class Ready(
        override val monthLabel: String,
        val totalExpenses: String,
        val slices: List<OverviewSliceUi>,
        val customCategories: List<CustomCategory>,
        val filteredAccountName: String? = null,
    ) : OverviewUiState

    data class Unsafe(
        override val monthLabel: String,
        val reasons: Set<UnsafeReason>,
    ) : OverviewUiState

    data class LoadFailed(
        override val monthLabel: String,
    ) : OverviewUiState
}

internal interface OverviewValueFormatter : ActivityDisplayFormatter {
    fun formatShare(
        part: Money,
        total: Money,
    ): String
}

internal class RegionalOverviewValueFormatter(
    private val regionalFormatter: RegionalFormatter = RegionalFormatter(),
) : OverviewValueFormatter {
    override fun formatMoney(money: Money): String = regionalFormatter.formatMoney(money)

    override fun formatMonth(month: BudgetMonth): String = regionalFormatter.formatMonth(month)

    override fun formatDate(date: LocalDate): String = regionalFormatter.formatDate(date)

    override fun formatShare(
        part: Money,
        total: Money,
    ): String {
        require(part.currency == total.currency) { "Currencies must match" }
        return regionalFormatter.formatPercentage(part.minorUnits, total.minorUnits)
    }
}

internal class OverviewStateLoader(
    private val budgetRepository: BudgetRepository,
    private val formatter: OverviewValueFormatter,
    private val clock: Clock = Clock.systemDefaultZone(),
    private val occurrenceUpdater: RecurringOccurrenceUpdater = RecurringOccurrenceUpdater { _, _ -> emptyList() },
    private val previewActivityId: () -> ActivityId = { ActivityId("overview-preview-${UUID.randomUUID()}") },
) {
    fun currentMonth(): BudgetMonth = BudgetMonth(YearMonth.now(clock))

    fun formatMonth(month: BudgetMonth): String = formatter.formatMonth(month)

    suspend fun load(
        month: BudgetMonth = currentMonth(),
        filters: HistoryFilters = HistoryFilters(),
        showZero: Boolean = false,
    ): OverviewUiState =
        try {
            loadOrThrow(month, filters, showZero)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: Exception) {
            OverviewUiState.LoadFailed(formatter.formatMonth(month))
        }

    private suspend fun loadOrThrow(
        month: BudgetMonth,
        filters: HistoryFilters,
        showZero: Boolean,
    ): OverviewUiState {
        val monthLabel = formatter.formatMonth(month)
        val initialSnapshot =
            budgetRepository.loadBudgetSnapshot()
                ?: return OverviewUiState.NeedsCurrentFunds(monthLabel)
        if (initialSnapshot.accounts.isEmpty()) return OverviewUiState.LoadFailed(monthLabel)
        val accountCurrencies = initialSnapshot.accounts.map { it.currentFunds.amount.currency }.distinct()
        if (accountCurrencies.size != 1) {
            return OverviewUiState.Unsafe(monthLabel, setOf(UnsafeReason.CURRENCY_MISMATCH))
        }
        val currency = accountCurrencies.single()
        val customCategories = budgetRepository.loadCustomCategories()
        val activities =
            if (month == currentMonth()) {
                val refreshed = occurrenceUpdater.refresh(month, currency)
                (refreshed + initialSnapshot.activities).distinctBy(ActivityEntry::id)
            } else {
                initialSnapshot.activities + previewMissingOccurrences(month, initialSnapshot.activities)
            }
        val catalog = CategoryCatalog(customCategories)
        val storedIds = initialSnapshot.activities.mapTo(hashSetOf(), ActivityEntry::id)
        val accounts = initialSnapshot.accounts.associateBy(Account::id)
        val filteredAccountName = initialSnapshot.accounts.firstOrNull { it.id.value == filters.accountKey }?.name
        val matchingActivities = activities.filter { filters.matchesExpense(it, catalog) }

        return when (
            val result =
                ExpenseBreakdownCalculator.calculate(
                    currency = currency,
                    month = month,
                    activity = matchingActivities,
                    knownCategoryIds = catalog.ids,
                    categoryRoot = catalog::rootId,
                )
        ) {
            is ExpenseBreakdownResult.Summary -> {
                if (result.total.minorUnits == 0L) {
                    OverviewUiState.Empty(
                        monthLabel,
                        result.total.takeIf { showZero }?.let(formatter::formatMoney),
                        filteredAccountName,
                    )
                } else {
                    val detailsByCategory =
                        matchingActivities
                            .filter { it.isOverviewExpense(month) }
                            .sortedWith(
                                compareByDescending<ActivityEntry> { it.historyDate(clock.zone) }
                                    .thenByDescending { it.bookedAt }
                                    .thenBy { it.id.value },
                            ).groupBy { catalog.rootId(it.categoryId) }
                    OverviewUiState.Ready(
                        monthLabel = monthLabel,
                        totalExpenses = formatter.formatMoney(result.total),
                        slices =
                            result.categories.map { category ->
                                OverviewSliceUi(
                                    categoryId = category.categoryId,
                                    amount = formatter.formatMoney(category.amount),
                                    share = formatter.formatShare(category.amount, result.total),
                                    fraction =
                                        category.amount.minorUnits
                                            .toDouble()
                                            .div(result.total.minorUnits)
                                            .toFloat(),
                                    activities =
                                        detailsByCategory[category.categoryId].orEmpty().map { entry ->
                                            OverviewActivityUi(
                                                historyItem =
                                                    entry.toHistoryUi(
                                                        formatter = formatter,
                                                        zoneId = clock.zone,
                                                        accountName = checkNotNull(accounts[entry.accountId]).name,
                                                        categoryRootId = category.categoryId,
                                                    ),
                                                previewEntry = entry.takeUnless { month == currentMonth() || it.id in storedIds },
                                            )
                                        },
                                )
                            },
                        customCategories = customCategories,
                        filteredAccountName = filteredAccountName,
                    )
                }
            }

            is ExpenseBreakdownResult.Unsafe ->
                OverviewUiState.Unsafe(
                    monthLabel = monthLabel,
                    reasons = result.reasons,
                )
        }
    }

    suspend fun loadFilterOptions(): ExpenseFilterOptions {
        val accounts = budgetRepository.loadAccounts()
        val activities = budgetRepository.loadActivities().filter { it.direction == Direction.EXPENSE }
        val recurring = budgetRepository.loadRecurringItems().filter { it.direction == Direction.EXPENSE }
        return ExpenseFilterOptions(
            accounts = accounts.associate { it.id.value to it.name },
            tags = (activities.map { it.tags } + recurring.map { it.tags }).flatten().map { it.value }.toSet(),
            customCategories = budgetRepository.loadCustomCategories(),
        )
    }

    suspend fun loadTrend(
        year: Int,
        filters: HistoryFilters,
    ): List<ExpenseTrendPoint> {
        val snapshot = budgetRepository.loadBudgetSnapshot() ?: return emptyList()
        val currency =
            snapshot.accounts
                .map { it.currentFunds.amount.currency }
                .distinct()
                .single()
        val current = currentMonth()
        val refreshed = occurrenceUpdater.refresh(current, currency)
        val entries = (refreshed + snapshot.activities).distinctBy(ActivityEntry::id)
        val byMonth = entries.groupBy(ActivityEntry::budgetMonth)
        val recordedKeys = entries.mapNotNull(ActivityEntry::recurringKey).toSet()
        val recurring = budgetRepository.loadRecurringItems()
        val catalog = CategoryCatalog(budgetRepository.loadCustomCategories())
        return (1..12).map { monthNumber ->
            val month = BudgetMonth(YearMonth.of(year, monthNumber))
            val expenses =
                (
                    byMonth[month].orEmpty() +
                        if (month == current) emptyList() else previewMissingOccurrences(month, recordedKeys, recurring)
                ).filter { filters.matchesExpense(it, catalog) }
            val result =
                ExpenseBreakdownCalculator.calculate(
                    currency = currency,
                    month = month,
                    activity = expenses,
                    knownCategoryIds = catalog.ids,
                    categoryRoot = catalog::rootId,
                )
            val total =
                (result as? ExpenseBreakdownResult.Summary)?.total
                    ?: error("Monthly expense total is unavailable")
            ExpenseTrendPoint(month, total.minorUnits, formatter.formatMoney(total), formatMonth(month))
        }
    }

    private suspend fun previewMissingOccurrences(
        month: BudgetMonth,
        storedActivity: List<ActivityEntry>,
    ): List<ActivityEntry> {
        val storedRecurringKeys = storedActivity.mapNotNull(ActivityEntry::recurringKey).toSet()
        return previewMissingOccurrences(month, storedRecurringKeys, budgetRepository.loadRecurringItems())
    }

    private fun previewMissingOccurrences(
        month: BudgetMonth,
        storedRecurringKeys: Set<Pair<RecurringItemId, String>>,
        items: List<RecurringItem>,
    ): List<ActivityEntry> =
        items
            .flatMap { item ->
                RecurringOccurrenceGenerator.generate(
                    item = item,
                    month = month,
                    today = LocalDate.MIN,
                    autoBookedAt = { error("Overview previews must remain planned") },
                    activityId = previewActivityId,
                )
            }.filter { it.recurringKey() !in storedRecurringKeys }
}

private fun ActivityEntry.recurringKey(): Pair<RecurringItemId, String>? =
    (source as? ActivitySource.Recurring)?.let { it.itemId to it.occurrenceKey }

internal data class ExpenseFilterOptions(
    val accounts: Map<String, String> = emptyMap(),
    val tags: Set<String> = emptySet(),
    val customCategories: List<CustomCategory> = emptyList(),
)

internal data class ExpenseTrendPoint(
    val month: BudgetMonth,
    val minorUnits: Long,
    val amount: String,
    val label: String,
)

private fun HistoryFilters.matchesExpense(
    entry: ActivityEntry,
    catalog: CategoryCatalog,
): Boolean =
    (accountKey == null || entry.accountId.value == accountKey) &&
        (categoryKey == null || catalog.rootId(entry.categoryId)?.value.orEmpty() == categoryKey) &&
        tags.all { label -> entry.tags.any { it.value == label } }
