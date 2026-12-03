package io.github.kamui2040.vectorint.presentation.overview

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import io.github.kamui2040.vectorint.R
import io.github.kamui2040.vectorint.core.ActivityId
import io.github.kamui2040.vectorint.core.CategoryIcon
import io.github.kamui2040.vectorint.core.CategoryId
import io.github.kamui2040.vectorint.core.CustomCategory
import io.github.kamui2040.vectorint.core.Direction
import io.github.kamui2040.vectorint.core.PredefinedCategory
import io.github.kamui2040.vectorint.presentation.activity.ActivityHistoryItemUi
import io.github.kamui2040.vectorint.presentation.activity.ActivityTimingUi
import io.github.kamui2040.vectorint.presentation.activity.HistoryFilters
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "en-rUS")
class MonthlyExpenseReportTest {
    private val resources get() = RuntimeEnvironment.getApplication().resources
    private val month = "November 2026"

    @Test
    fun `report preserves displayed totals filters categories and every activity`() {
        val child = CustomCategory(CategoryId("custom_coffee"), "Coffee shops", CategoryIcon.COFFEE, PredefinedCategory.DINING.id)
        val coffee = activity("Café", "€10.00", ActivityTimingUi.ConfirmedDate("11/21/26"), categoryId = child.id)
        val planned = activity("Lunch", "€20.00", ActivityTimingUi.PlannedDate("11/30/26"), categoryId = PredefinedCategory.DINING.id)
        val other = activity("", "€5.00", ActivityTimingUi.PlannedMonth(month))
        val state =
            OverviewUiState.Ready(
                monthLabel = month,
                totalExpenses = "€35.00",
                slices =
                    listOf(
                        OverviewSliceUi(PredefinedCategory.DINING.id, "€30.00", "85.7%", 0.857f, listOf(coffee, planned)),
                        OverviewSliceUi(null, "€5.00", "14.3%", 0.143f, listOf(other)),
                    ),
                customCategories = listOf(child),
                filteredAccountName = "Cash",
            )
        val filters = HistoryFilters(accountKey = "cash", tags = setOf("trip"))

        val report = checkNotNull(state.toMonthlyExpenseReport(resources, filters, expensesOnly = true))

        assertEquals(month, report.month)
        assertEquals("Total expenses · €35.00", report.totalLabel)
        assertEquals(listOf("Account: Cash", "Tags: trip"), report.filterLabels)
        assertEquals(listOf("Dining · €30.00 (85.7%)", "Other · €5.00 (14.3%)"), report.categories.map { it.heading })
        assertEquals(
            listOf("Café · €10.00", "Lunch · €20.00", "Unnamed entry · €5.00"),
            report.categories.flatMap { category ->
                category.activities.map { it.heading }
            },
        )
        assertEquals(
            listOf(
                "Confirmed on 11/21/26",
                "Account: Cash",
                resources.getString(R.string.category_path, "Dining", "Coffee shops"),
                "Tags: trip",
            ),
            report.categories
                .first()
                .activities
                .first()
                .details,
        )
        assertTrue(
            "Planned for 11/30/26" in
                report.categories
                    .first()
                    .activities
                    .last()
                    .details,
        )
        assertTrue(
            "Planned for $month" in
                report.categories
                    .last()
                    .activities
                    .single()
                    .details,
        )
        assertNull(report.emptyMessage)
    }

    @Test
    fun `an empty filtered month exports zero and its empty state`() {
        val filters = HistoryFilters(tags = setOf("trip"))
        val report =
            checkNotNull(OverviewUiState.Empty(month, "€0.00").toMonthlyExpenseReport(resources, filters, expensesOnly = false))

        assertEquals("Total expenses · €0.00", report.totalLabel)
        assertEquals(resources.getString(R.string.history_no_matches), report.emptyMessage)
        assertTrue(report.categories.isEmpty())
        assertNull(OverviewUiState.Loading(month).toMonthlyExpenseReport(resources, filters, expensesOnly = false))
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun `renderer paginates long reports onto numbered A4 canvases`() =
        runBlocking {
            val report =
                MonthlyExpenseReport(
                    title = "Monthly expense report",
                    month = month,
                    filterLabels = listOf("All accounts", "All tags"),
                    totalLabel = "Total expenses · €150.00",
                    categoryLabel = "Expenses by category",
                    categories =
                        listOf(
                            ReportCategory(
                                "Dining · €150.00 (100%)",
                                List(150) { index -> ReportActivity("Entry ${index + 1} · €1.00", listOf("Confirmed on 11/21/26")) },
                            ),
                        ),
                    emptyMessage = null,
                )
            var pageCount = 0
            val bitmap = Bitmap.createBitmap(595, 842, Bitmap.Config.ARGB_8888)
            renderMonthlyExpenseReport(report) { width, height, number ->
                assertEquals(595, width)
                assertEquals(842, height)
                assertEquals(++pageCount, number)
                Canvas(bitmap)
            }

            assertTrue("Expected multiple pages. Found $pageCount", pageCount > 1)
            val lastPageBody = IntArray(507 * 730)
            bitmap.getPixels(lastPageBody, 0, 507, 44, 53, 507, 730)
            assertTrue(lastPageBody.any { it != Color.WHITE })
        }

    private fun activity(
        name: String,
        amount: String,
        timing: ActivityTimingUi,
        categoryId: CategoryId? = null,
    ): OverviewActivityUi =
        OverviewActivityUi(
            ActivityHistoryItemUi(
                id = ActivityId("test-$amount"),
                name = name,
                direction = Direction.EXPENSE,
                amount = amount,
                timing = timing,
                accountName = "Cash",
                categoryId = categoryId,
                tags = listOf("trip"),
            ),
        )
}
