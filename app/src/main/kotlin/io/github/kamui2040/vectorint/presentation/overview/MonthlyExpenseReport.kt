package io.github.kamui2040.vectorint.presentation.overview

import android.content.res.Resources
import io.github.kamui2040.vectorint.R
import io.github.kamui2040.vectorint.presentation.activity.HistoryFilters
import io.github.kamui2040.vectorint.presentation.activity.displayText
import io.github.kamui2040.vectorint.presentation.category.categoryInfo

internal data class MonthlyExpenseReport(
    val title: String,
    val month: String,
    val filterLabels: List<String>,
    val totalLabel: String,
    val categoryLabel: String,
    val categories: List<ReportCategory>,
    val emptyMessage: String?,
)

internal data class ReportCategory(
    val heading: String,
    val activities: List<ReportActivity>,
)

internal data class ReportActivity(
    val heading: String,
    val details: List<String>,
)

internal fun OverviewUiState.toMonthlyExpenseReport(
    resources: Resources,
    filters: HistoryFilters,
    expensesOnly: Boolean,
): MonthlyExpenseReport? {
    val (total, accountName) =
        when (this) {
            is OverviewUiState.Ready -> totalExpenses to filteredAccountName
            is OverviewUiState.Empty -> (total ?: return null) to filteredAccountName
            else -> return null
        }
    val accountLabel =
        if (filters.accountKey == null) {
            resources.getString(R.string.history_all_accounts)
        } else {
            accountName?.let { resources.getString(R.string.account_assignment_label, it) }
                ?: resources.getString(R.string.account_missing)
        }
    val tagLabel =
        if (filters.tags.isEmpty()) {
            resources.getString(R.string.history_all_tags)
        } else {
            resources.getString(R.string.tags_summary, filters.tags.sorted().joinToString(", "))
        }
    val categories =
        (this as? OverviewUiState.Ready)
            ?.let { overview ->
                overview.slices.map { slice ->
                    val category = categoryInfo(resources, slice.categoryId, overview.customCategories)
                    ReportCategory(
                        heading = resources.getString(R.string.overview_slice_selection, category.name, slice.amount, slice.share),
                        activities =
                            slice.activities.map { activity ->
                                val item = activity.historyItem
                                val name = item.name.ifBlank { resources.getString(R.string.activity_unnamed) }
                                ReportActivity(
                                    heading = "$name · ${item.amount}",
                                    details =
                                        buildList {
                                            if (!expensesOnly) add(resources.getString(R.string.activity_expense))
                                            add(item.timing.displayText(resources))
                                            add(resources.getString(R.string.account_assignment_label, item.accountName))
                                            add(categoryInfo(resources, item.categoryId, overview.customCategories).name)
                                            if (item.tags.isNotEmpty()) {
                                                add(resources.getString(R.string.tags_summary, item.tags.joinToString(", ")))
                                            }
                                        },
                                )
                            },
                    )
                }
            }.orEmpty()
    val emptyMessage =
        if (this is OverviewUiState.Empty) {
            resources.getString(if (filters == HistoryFilters()) R.string.overview_empty_title else R.string.history_no_matches)
        } else {
            null
        }
    return MonthlyExpenseReport(
        title = resources.getString(R.string.overview_report_title),
        month = monthLabel,
        filterLabels = listOf(accountLabel, tagLabel),
        totalLabel = "${resources.getString(R.string.overview_total_expenses)} · $total",
        categoryLabel = resources.getString(R.string.overview_by_category),
        categories = categories,
        emptyMessage = emptyMessage,
    )
}
