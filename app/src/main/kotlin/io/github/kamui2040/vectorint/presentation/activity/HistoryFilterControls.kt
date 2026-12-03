package io.github.kamui2040.vectorint.presentation.activity

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.kamui2040.vectorint.R
import io.github.kamui2040.vectorint.core.BudgetMonth
import io.github.kamui2040.vectorint.core.CustomCategory
import io.github.kamui2040.vectorint.core.Direction
import io.github.kamui2040.vectorint.presentation.category.categoryOptions
import io.github.kamui2040.vectorint.presentation.format.OsFormatLocaleProvider
import io.github.kamui2040.vectorint.presentation.format.RegionalFormatter
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.WeekFields

@Composable
internal fun HistoryFilterControls(
    filters: HistoryFilters,
    items: List<ActivityHistoryItemUi>,
    customCategories: List<CustomCategory>,
    onChange: (HistoryFilters) -> Unit,
    expensesOnly: Boolean = false,
    accounts: Map<String, String> = emptyMap(),
) {
    ExpenseFilterControls(
        filters = filters,
        accounts = accounts,
        tags = items.flatMap { it.tags }.toSet(),
        customCategories = customCategories,
        onChange = onChange,
    ) {
        val today = LocalDate.now()
        val firstDayOfWeek = WeekFields.of(OsFormatLocaleProvider.currentFormatLocale()).firstDayOfWeek

        fun weekStart(date: LocalDate): LocalDate = date.minusDays(((date.dayOfWeek.value - firstDayOfWeek.value + 7) % 7).toLong())

        val dates = items.flatMap { listOfNotNull(it.dateStart, it.dateEnd) }
        val weeks = (dates.map(::weekStart) + (-1L..10L).map { weekStart(today).minusWeeks(it) }).distinct().sortedDescending()
        val recentMonths = (-1L..11L).map { YearMonth.from(today).minusMonths(it) }
        val months = (dates.map(YearMonth::from) + recentMonths).distinct().sortedDescending()
        val formatter = RegionalFormatter()
        FilterMenu(
            title = stringResource(R.string.history_date_filter),
            options =
                listOf(stringResource(R.string.history_any_date) to (null to null)) +
                    weeks.map { start ->
                        val end = start.plusDays(6)
                        stringResource(R.string.history_week_option, formatter.formatDate(start), formatter.formatDate(end)) to
                            (start to end)
                    } +
                    months.map { month -> formatter.formatMonth(BudgetMonth(month)) to (month.atDay(1) to month.atEndOfMonth()) },
            selected = filters.from to filters.to,
            onSelect = { (from, to) -> onChange(filters.copy(from = from, to = to)) },
        )
        if (!expensesOnly) {
            FilterMenu(
                title = stringResource(R.string.activity_direction),
                options =
                    listOf(
                        stringResource(R.string.history_all_directions) to null,
                        stringResource(R.string.activity_expense) to Direction.EXPENSE,
                        stringResource(R.string.activity_income) to Direction.INCOME,
                    ),
                selected = filters.direction,
                onSelect = { onChange(filters.copy(direction = it)) },
            )
        }
    }
}

@Composable
internal fun ExpenseFilterControls(
    filters: HistoryFilters,
    accounts: Map<String, String>,
    tags: Set<String>,
    customCategories: List<CustomCategory>,
    onChange: (HistoryFilters) -> Unit,
    showCategories: Boolean = true,
    extraFilters: @Composable () -> Unit = {},
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { expanded = !expanded }, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.history_filters))
                Icon(if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, contentDescription = null)
            }
            if (filters != HistoryFilters()) {
                TextButton(onClick = { onChange(HistoryFilters()) }) {
                    Text(stringResource(R.string.history_reset))
                }
            }
        }
        if (expanded) {
            extraFilters()
            if (showCategories) {
                FilterMenu(
                    title = stringResource(R.string.category_section),
                    options =
                        listOf(
                            stringResource(R.string.history_all_categories) to null,
                            stringResource(R.string.category_other) to "",
                        ) + categoryOptions(customCategories).map { it.name to checkNotNull(it.id).value },
                    selected = filters.categoryKey,
                    onSelect = { onChange(filters.copy(categoryKey = it)) },
                )
            }
            FilterMenu(
                title = stringResource(R.string.accounts_title),
                options =
                    listOf(stringResource(R.string.history_all_accounts) to null) +
                        accounts.entries.sortedBy { it.value }.map { it.value to it.key },
                selected = filters.accountKey,
                onSelect = { onChange(filters.copy(accountKey = it)) },
            )
            Text(stringResource(R.string.history_tag_filter), style = MaterialTheme.typography.titleSmall)
            val tagOptions = listOf<String?>(null) + (tags + filters.tags).sorted()
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(tagOptions.chunked(2)) { column ->
                    Column {
                        column.forEach { tag ->
                            FilterChip(
                                selected = if (tag == null) filters.tags.isEmpty() else tag in filters.tags,
                                onClick = {
                                    val selection =
                                        when (tag) {
                                            null -> emptySet()
                                            in filters.tags -> filters.tags - tag
                                            else -> filters.tags + tag
                                        }
                                    onChange(filters.copy(tags = selection))
                                },
                                label = {
                                    Text(
                                        tag ?: stringResource(R.string.history_all_tags),
                                        modifier = Modifier.widthIn(max = 200.dp),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun <T> FilterMenu(
    title: String,
    options: List<Pair<String, T>>,
    selected: T,
    onSelect: (T) -> Unit,
) {
    var open by rememberSaveable { mutableStateOf(false) }
    OutlinedButton(onClick = { open = true }) {
        Text(options.firstOrNull { it.second == selected }?.first ?: options.first().first)
        Icon(Icons.Rounded.ExpandMore, contentDescription = null)
    }
    if (open) {
        AlertDialog(
            onDismissRequest = { open = false },
            title = { Text(title) },
            text = {
                LazyColumn(Modifier.fillMaxWidth().heightIn(max = 360.dp)) {
                    items(options) { (label, value) ->
                        Row(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .selectable(
                                        selected = selected == value,
                                        role = Role.RadioButton,
                                        onClick = {
                                            onSelect(value)
                                            open = false
                                        },
                                    ).padding(vertical = 14.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = selected == value, onClick = null)
                            Text(label, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { open = false }) { Text(stringResource(R.string.settings_close)) } },
        )
    }
}
