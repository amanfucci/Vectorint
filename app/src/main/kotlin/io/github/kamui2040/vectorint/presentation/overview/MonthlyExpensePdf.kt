package io.github.kamui2040.vectorint.presentation.overview

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.StaticLayout
import android.text.TextPaint
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.io.OutputStream

internal suspend fun writeMonthlyExpensePdf(
    report: MonthlyExpenseReport,
    output: OutputStream,
) {
    val document = PdfDocument()
    var currentPage: PdfDocument.Page? = null
    try {
        try {
            renderMonthlyExpenseReport(report) { width, height, number ->
                currentPage?.let(document::finishPage)
                currentPage = null
                val page = document.startPage(PdfDocument.PageInfo.Builder(width, height, number).create())
                currentPage = page
                page.canvas
            }
        } finally {
            currentPage?.let(document::finishPage)
        }
        document.writeTo(output)
    } finally {
        document.close()
    }
}

internal suspend fun renderMonthlyExpenseReport(
    report: MonthlyExpenseReport,
    newPage: (width: Int, height: Int, number: Int) -> Canvas,
) {
    val pages = ReportPages(report.month, newPage)
    pages.text(report.title, ReportText.TITLE, gap = 4)
    pages.text(report.month, ReportText.HEADING, gap = 14)
    pages.text(report.filterLabels.joinToString("  ·  "), ReportText.BODY, gap = 14)
    pages.text(report.totalLabel, ReportText.HEADING, gap = 19)
    if (report.emptyMessage != null) {
        pages.text(report.emptyMessage, ReportText.BODY)
    } else {
        pages.text(report.categoryLabel, ReportText.HEADING, gap = 8)
        report.categories.forEach { category ->
            currentCoroutineContext().ensureActive()
            pages.reserve(72)
            pages.text(category.heading, ReportText.CATEGORY, gap = 9)
            category.activities.forEach { activity ->
                currentCoroutineContext().ensureActive()
                pages.reserve(45)
                pages.text(activity.heading, ReportText.ENTRY, indent = 12, gap = 2)
                pages.text(activity.details.joinToString("  ·  "), ReportText.BODY, indent = 12, gap = 12)
            }
        }
    }
}

private enum class ReportText(
    val size: Float,
    val bold: Boolean,
) {
    TITLE(26f, true),
    HEADING(16f, true),
    CATEGORY(13f, true),
    ENTRY(11f, true),
    BODY(10f, false),
}

private class ReportPages(
    private val month: String,
    private val newPage: (Int, Int, Int) -> Canvas,
) {
    private var currentCanvas: Canvas? = null
    private var pageNumber = 0
    private var top = CONTENT_TOP
    private val runningText =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.DKGRAY
            textSize = 10f
            typeface = Typeface.create("sans-serif", Typeface.NORMAL)
        }

    fun reserve(height: Int) {
        if (top + height > CONTENT_BOTTOM) startPage()
    }

    fun text(
        value: String,
        style: ReportText,
        indent: Int = 0,
        gap: Int = 0,
    ) {
        val x = MARGIN + indent
        val width = PAGE_WIDTH - MARGIN - x
        val paint =
            TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.BLACK
                textSize = style.size
                typeface = Typeface.create("sans-serif", if (style.bold) Typeface.BOLD else Typeface.NORMAL)
            }
        val layout =
            StaticLayout.Builder
                .obtain(value, 0, value.length, paint, width)
                .setLineSpacing(1f, 1f)
                .build()
        var first = 0
        while (first < layout.lineCount) {
            if (currentCanvas == null) startPage()
            val lineTop = layout.getLineTop(first)
            var end = first
            while (end < layout.lineCount && top + layout.getLineTop(end + 1) - lineTop <= CONTENT_BOTTOM) {
                end++
            }
            if (end == first) {
                startPage()
                continue
            }
            val height = layout.getLineTop(end) - lineTop
            val canvas = checkNotNull(currentCanvas)
            val saved = canvas.save()
            canvas.clipRect(x, top, x + width, top + height)
            canvas.translate(x.toFloat(), (top - lineTop).toFloat())
            layout.draw(canvas)
            canvas.restoreToCount(saved)
            top += height
            first = end
        }
        top += gap
    }

    private fun startPage() {
        pageNumber++
        val canvas = newPage(PAGE_WIDTH, PAGE_HEIGHT, pageNumber)
        currentCanvas = canvas
        top = CONTENT_TOP
        canvas.drawColor(Color.WHITE)
        canvas.drawText("Vectorint · $month", MARGIN.toFloat(), 35f, runningText)
        val number = pageNumber.toString()
        canvas.drawText(number, PAGE_WIDTH - MARGIN - runningText.measureText(number), 807f, runningText)
    }

    private companion object {
        const val PAGE_WIDTH = 595
        const val PAGE_HEIGHT = 842
        const val MARGIN = 44
        const val CONTENT_TOP = 53
        const val CONTENT_BOTTOM = 783
    }
}
