package io.github.kamui2040.vectorint.presentation.overview

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.kamui2040.vectorint.R
import io.github.kamui2040.vectorint.presentation.activity.ExpenseFilterControls
import io.github.kamui2040.vectorint.presentation.activity.HistoryFilters
import io.github.kamui2040.vectorint.presentation.component.MonthBrowser
import kotlinx.coroutines.CancellationException
import kotlin.math.roundToInt

@Composable
internal fun ExpenseTrendScreen(
    loader: OverviewStateLoader,
    filters: HistoryFilters,
    options: ExpenseFilterOptions,
    onFiltersChange: (HistoryFilters) -> Unit,
    onBack: () -> Unit,
) {
    val current = loader.currentMonth().value
    var year by rememberSaveable { mutableIntStateOf(current.year) }
    var retry by remember { mutableIntStateOf(0) }
    val points by produceState<Result<List<ExpenseTrendPoint>>?>(null, year, filters, retry) {
        value = null
        value =
            try {
                Result.success(loader.loadTrend(year, filters))
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Exception) {
                Result.failure(error)
            }
    }
    val title = stringResource(R.string.expense_trend_title)
    BackHandler(onBack = onBack)
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .semantics { paneTitle = title }
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        TextButton(onClick = onBack) { Text(stringResource(R.string.entry_back)) }
        Text(title, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.semantics { heading() })
        MonthBrowser(
            monthLabel = year.toString(),
            selectedMonthIsCurrent = year == current.year,
            onPreviousMonth = { year = (year - 1).coerceAtLeast(1) },
            onNextMonth = { year = (year + 1).coerceAtMost(9999) },
            onCurrentMonth = { year = current.year },
            previousLabel = stringResource(R.string.expense_previous_year),
            nextLabel = stringResource(R.string.expense_next_year),
            currentLabel = stringResource(R.string.expense_current_year),
        )
        ExpenseFilterControls(
            filters = filters,
            accounts = options.accounts,
            tags = options.tags,
            customCategories = options.customCategories,
            onChange = onFiltersChange,
        )
        val result = points
        when {
            result == null -> CircularProgressIndicator()
            result.isFailure -> {
                Text(stringResource(R.string.overview_load_failed))
                Button(onClick = { retry++ }) { Text(stringResource(R.string.overview_try_again)) }
            }
            else -> {
                val values = result.getOrThrow()
                if (values.isEmpty()) {
                    Text(stringResource(R.string.overview_empty_title))
                } else {
                    ExpenseTrendChart(values, if (year == current.year) current.monthValue - 1 else 0)
                }
            }
        }
    }
}

@Composable
private fun ExpenseTrendChart(
    points: List<ExpenseTrendPoint>,
    initialIndex: Int,
) {
    var selected by rememberSaveable(
        points
            .first()
            .month.value.year,
    ) { mutableStateOf(initialIndex) }
    val lineColor = MaterialTheme.colorScheme.primary
    val fillColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val maximum = points.maxOf { it.minorUnits }.coerceAtLeast(1L)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val point = points[selected]
            Column(modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
                Text(point.label, style = MaterialTheme.typography.titleMedium)
                Text(point.amount, style = MaterialTheme.typography.headlineMedium)
            }
            Canvas(
                Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .pointerInput(points) {
                        detectTapGestures { tap ->
                            val inset = 8.dp.toPx()
                            val width = (size.width - inset * 2).coerceAtLeast(1f)
                            selected =
                                (((tap.x - inset) / width) * points.lastIndex)
                                    .roundToInt()
                                    .coerceIn(points.indices)
                        }
                    }.clearAndSetSemantics {},
            ) {
                val inset = 8.dp.toPx()
                val plotWidth = (size.width - inset * 2).coerceAtLeast(1f)
                val plotHeight = size.height - inset * 2
                for (step in 0..4) {
                    val y = inset + plotHeight * step / 4f
                    drawLine(gridColor, Offset(inset, y), Offset(size.width - inset, y), strokeWidth = 1.dp.toPx())
                }
                val coordinates =
                    points.mapIndexed { index, month ->
                        val fraction = (month.minorUnits.toDouble() / maximum).toFloat()
                        Offset(inset + plotWidth * index / points.lastIndex, inset + plotHeight * (1f - fraction))
                    }
                coordinates.zipWithNext().forEach { (start, end) ->
                    drawLine(lineColor, start, end, strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
                }
                coordinates.forEachIndexed { index, position ->
                    val radius = if (index == selected) 6.dp else 3.dp
                    drawCircle(lineColor, radius.toPx(), position)
                    if (index == selected) drawCircle(fillColor, 3.dp.toPx(), position)
                }
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(points.indices.toList()) { index ->
                    FilterChip(
                        selected = selected == index,
                        onClick = { selected = index },
                        label = {
                            Text(stringResource(R.string.expense_trend_point, points[index].label, points[index].amount))
                        },
                    )
                }
            }
        }
    }
}
