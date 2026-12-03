package io.github.kamui2040.vectorint.presentation.overview

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.kamui2040.vectorint.R
import io.github.kamui2040.vectorint.core.ActivityEntry
import io.github.kamui2040.vectorint.core.ActivityId
import io.github.kamui2040.vectorint.presentation.activity.ActivityHistoryCard
import io.github.kamui2040.vectorint.presentation.category.categoryInfo
import io.github.kamui2040.vectorint.presentation.category.imageVector
import io.github.kamui2040.vectorint.presentation.component.MonthBrowser
import io.github.kamui2040.vectorint.presentation.theme.flowColors

@Composable
internal fun OverviewScreen(
    state: OverviewUiState,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    onSetCurrentFunds: () -> Unit = {},
    selectedMonthIsCurrent: Boolean = true,
    onPreviousMonth: () -> Unit = {},
    onNextMonth: () -> Unit = {},
    onCurrentMonth: () -> Unit = {},
    onActivitySelected: (ActivityId) -> Unit = {},
    onPreviewSelected: (ActivityEntry) -> Unit = {},
    expensesOnly: Boolean = false,
    summaryOnly: Boolean = false,
    filtersApplied: Boolean = false,
    topActions: @Composable () -> Unit = {},
) {
    val screenTitle = stringResource(if (summaryOnly) R.string.navigation_home else R.string.navigation_overview)
    Surface(
        modifier =
            modifier
                .fillMaxSize()
                .semantics { paneTitle = screenTitle },
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            MonthBrowser(
                monthLabel = state.monthLabel,
                selectedMonthIsCurrent = selectedMonthIsCurrent,
                onPreviousMonth = onPreviousMonth,
                onNextMonth = onNextMonth,
                onCurrentMonth = onCurrentMonth,
            )
            if (!summaryOnly) topActions()
            when (state) {
                is OverviewUiState.Loading -> OverviewLoading()
                is OverviewUiState.NeedsCurrentFunds ->
                    OverviewMessageCard(
                        title =
                            stringResource(
                                if (expensesOnly) R.string.expense_account_required else R.string.overview_needs_funds_title,
                            ),
                        body = stringResource(if (expensesOnly) R.string.expense_account_help else R.string.overview_needs_funds_body),
                        actionLabel = stringResource(if (expensesOnly) R.string.account_add else R.string.overview_set_current_funds),
                        onAction = onSetCurrentFunds,
                    )

                is OverviewUiState.Empty ->
                    when {
                        summaryOnly && state.total != null -> ExpenseTotalCard(state.total)
                        filtersApplied ->
                            Text(
                                stringResource(R.string.history_no_matches),
                                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                            )
                        else ->
                            OverviewMessageCard(
                                title = stringResource(R.string.overview_empty_title),
                                body = stringResource(R.string.overview_empty_body),
                            )
                    }

                is OverviewUiState.Ready -> OverviewReady(state, onActivitySelected, onPreviewSelected, summaryOnly, expensesOnly)
                is OverviewUiState.Unsafe ->
                    OverviewMessageCard(
                        title = stringResource(R.string.overview_unavailable),
                        body = stringResource(R.string.overview_unsafe_body),
                        actionLabel = stringResource(R.string.overview_try_again),
                        onAction = onRetry,
                    )

                is OverviewUiState.LoadFailed ->
                    OverviewMessageCard(
                        title = stringResource(R.string.overview_load_failed),
                        body = stringResource(R.string.overview_load_failed_body),
                        actionLabel = stringResource(R.string.overview_try_again),
                        onAction = onRetry,
                    )
            }
            if (summaryOnly) topActions()
        }
    }
}

@Composable
private fun OverviewLoading() {
    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(vertical = 72.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            CircularProgressIndicator(modifier = Modifier.size(36.dp))
            Text(
                text = stringResource(R.string.overview_loading),
                style = MaterialTheme.typography.bodyLarge,
            )
        }
    }
}

@Composable
private fun OverviewMessageCard(
    title: String,
    body: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = title,
                modifier =
                    Modifier.semantics {
                        heading()
                        liveRegion = LiveRegionMode.Polite
                    },
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (actionLabel != null && onAction != null) {
                Button(onClick = onAction) {
                    Text(actionLabel)
                }
            }
        }
    }
}

@Composable
private fun ExpenseTotalCard(amount: String) {
    val flowColors = MaterialTheme.flowColors
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = flowColors.expenseContainer,
        contentColor = flowColors.onExpenseContainer,
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(R.string.overview_total_expenses),
                modifier = Modifier.semantics { heading() },
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                text = amount,
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun OverviewReady(
    state: OverviewUiState.Ready,
    onActivitySelected: (ActivityId) -> Unit,
    onPreviewSelected: (ActivityEntry) -> Unit,
    summaryOnly: Boolean,
    expensesOnly: Boolean,
) {
    var expandedCategory by rememberSaveable(state.monthLabel) { mutableStateOf<String?>(null) }

    fun toggleSlice(index: Int) {
        val key =
            state.slices[index]
                .categoryId
                ?.value
                .orEmpty()
        expandedCategory = key.takeUnless { expandedCategory == it }
    }
    Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
        ExpenseTotalCard(state.totalExpenses)
        if (summaryOnly) return@Column
        val darkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
        val sliceColors = overviewSliceColors(state.slices.size, darkTheme)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                Text(
                    text = stringResource(R.string.overview_by_category),
                    modifier = Modifier.semantics { heading() },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                ExpensePieChart(
                    slices = state.slices,
                    colors = sliceColors,
                    onSliceTap = ::toggleSlice,
                    selectedIndex =
                        expandedCategory
                            ?.let { key ->
                                state.slices.indexOfFirst { it.categoryId?.value.orEmpty() == key }
                            }?.takeIf { it >= 0 },
                    contentDescription = stringResource(R.string.overview_chart_description),
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )
                state.slices.firstOrNull { expandedCategory == it.categoryId?.value.orEmpty() }?.let { selected ->
                    val name = categoryInfo(selected.categoryId, state.customCategories).name
                    Text(
                        stringResource(R.string.overview_slice_selection, name, selected.amount, selected.share),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    )
                }
                Column {
                    state.slices.forEachIndexed { index, slice ->
                        val info = categoryInfo(slice.categoryId, state.customCategories)
                        key(state.monthLabel, slice.categoryId?.value) {
                            val expanded = expandedCategory == slice.categoryId?.value.orEmpty()
                            OverviewLegendRow(
                                name = info.name,
                                icon = info.icon.imageVector(),
                                amount = slice.amount,
                                share = slice.share,
                                color = sliceColors[index % sliceColors.size],
                                expanded = expanded,
                                onToggle = { toggleSlice(index) },
                            )
                            if (expanded) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    slice.activities.forEach { activity ->
                                        ActivityHistoryCard(
                                            item = activity.historyItem,
                                            customCategories = state.customCategories,
                                            onClick = {
                                                val preview = activity.previewEntry
                                                if (preview ==
                                                    null
                                                ) {
                                                    onActivitySelected(activity.historyItem.id)
                                                } else {
                                                    onPreviewSelected(preview)
                                                }
                                            },
                                            showDirection = !expensesOnly,
                                        )
                                    }
                                }
                            }
                        }
                        if (index != state.slices.lastIndex) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpensePieChart(
    slices: List<OverviewSliceUi>,
    colors: List<Color>,
    contentDescription: String,
    onSliceTap: (Int) -> Unit,
    selectedIndex: Int?,
    modifier: Modifier = Modifier,
) {
    Canvas(
        modifier =
            modifier
                .fillMaxWidth(0.78f)
                .sizeIn(maxWidth = 280.dp)
                .aspectRatio(1f)
                .pointerInput(slices, onSliceTap) {
                    detectTapGestures { position ->
                        val delta = position - Offset(size.width / 2f, size.height / 2f)
                        if (delta.getDistance() <= minOf(size.width, size.height) / 2f) {
                            val angle = (Math.toDegrees(kotlin.math.atan2(delta.y.toDouble(), delta.x.toDouble())) + 450.0) % 360.0
                            var endAngle = 0.0
                            val index =
                                slices.indexOfFirst { slice ->
                                    endAngle += slice.fraction * 360.0
                                    angle < endAngle
                                }
                            onSliceTap(if (index >= 0) index else slices.lastIndex)
                        }
                    }
                }.semantics { this.contentDescription = contentDescription },
    ) {
        var startAngle = -90f
        slices.forEachIndexed { index, slice ->
            val sweepAngle =
                if (index == slices.lastIndex) {
                    270f - startAngle
                } else {
                    slice.fraction * 360f
                }
            drawArc(
                color = colors[index].let { if (selectedIndex == null || selectedIndex == index) it else it.copy(alpha = 0.55f) },
                startAngle = startAngle,
                sweepAngle = sweepAngle,
                useCenter = true,
            )
            startAngle += sweepAngle
        }
    }
}

@Composable
private fun OverviewLegendRow(
    name: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    amount: String,
    share: String,
    color: Color,
    expanded: Boolean,
    onToggle: () -> Unit,
) {
    val toggleLabel = stringResource(if (expanded) R.string.overview_collapse else R.string.overview_expand)
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(onClickLabel = toggleLabel, onClick = onToggle)
                .semantics(mergeDescendants = true) {}
                .padding(vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier =
                Modifier
                    .size(12.dp)
                    .background(color, CircleShape)
                    .clearAndSetSemantics {},
        )
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(22.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = name,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyLarge,
        )
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = amount,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.End,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = share,
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.End,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Icon(
            if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
            contentDescription = null,
        )
    }
}

internal fun overviewSliceColors(
    count: Int,
    darkTheme: Boolean,
): List<Color> {
    require(count > 0) { "At least one category is required" }
    val lightness = if (darkTheme) 0.68f else 0.42f
    return List(count) { index ->
        Color.hsl(
            hue = (205f + index * 137.508f) % 360f,
            saturation = 0.72f,
            lightness = lightness,
        )
    }
}
