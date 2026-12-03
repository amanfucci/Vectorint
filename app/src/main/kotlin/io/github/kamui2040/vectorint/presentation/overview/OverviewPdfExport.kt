package io.github.kamui2040.vectorint.presentation.overview

import android.content.ContentResolver
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import io.github.kamui2040.vectorint.R
import io.github.kamui2040.vectorint.core.BudgetMonth
import io.github.kamui2040.vectorint.presentation.activity.HistoryFilters
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.util.UUID

@Composable
internal fun OverviewPdfExport(
    state: OverviewUiState,
    month: BudgetMonth,
    filters: HistoryFilters,
    expensesOnly: Boolean,
) {
    val context = LocalContext.current.applicationContext
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    val documents = remember(context) { OverviewPdfDocuments(context.cacheDir, context.contentResolver) }
    var pendingFileName by rememberSaveable { mutableStateOf<String?>(null) }
    var working by remember { mutableStateOf(false) }
    var result by rememberSaveable { mutableStateOf<PdfExportResult?>(null) }
    val launcher =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
            val fileName = pendingFileName
            pendingFileName = null
            if (fileName != null) {
                working = true
                scope.launch {
                    try {
                        if (uri == null) {
                            documents.discard(fileName)
                        } else {
                            documents.save(fileName, uri)
                            result = PdfExportResult.SAVED
                        }
                    } catch (cancellation: CancellationException) {
                        throw cancellation
                    } catch (_: Exception) {
                        result = PdfExportResult.FAILED
                    } finally {
                        working = false
                    }
                }
            } else if (uri != null) {
                result = PdfExportResult.FAILED
            }
        }
    OutlinedButton(
        onClick = {
            working = true
            result = null
            scope.launch {
                try {
                    pendingFileName =
                        documents.prepare {
                            checkNotNull(state.toMonthlyExpenseReport(resources, filters, expensesOnly))
                        }
                    launcher.launch("Vectorint-${month.value}-expenses.pdf")
                } catch (cancellation: CancellationException) {
                    throw cancellation
                } catch (_: Exception) {
                    pendingFileName?.let { documents.discard(it) }
                    pendingFileName = null
                    result = PdfExportResult.FAILED
                } finally {
                    working = false
                }
            }
        },
        enabled =
            !working &&
                pendingFileName == null &&
                (state is OverviewUiState.Ready || state is OverviewUiState.Empty && state.total != null),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(stringResource(if (working) R.string.overview_pdf_working else R.string.overview_export_pdf))
    }
    result?.let { status ->
        Text(
            text = stringResource(if (status == PdfExportResult.SAVED) R.string.overview_pdf_saved else R.string.overview_pdf_failed),
            color = if (status == PdfExportResult.FAILED) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
}

private enum class PdfExportResult {
    SAVED,
    FAILED,
}

private class OverviewPdfDocuments(
    private val cacheDirectory: File,
    private val contentResolver: ContentResolver,
) {
    suspend fun prepare(report: () -> MonthlyExpenseReport): String {
        val file = File(cacheDirectory, "overview-${UUID.randomUUID()}.pdf")
        return try {
            withContext(Dispatchers.IO) {
                file.outputStream().use { writeMonthlyExpensePdf(report(), it) }
                file.name
            }
        } catch (failure: Exception) {
            discard(file.name)
            throw failure
        }
    }

    suspend fun save(
        fileName: String,
        uri: Uri,
    ) {
        withContext(NonCancellable + Dispatchers.IO) {
            val file = cachedReport(fileName)
            try {
                file.inputStream().use { input ->
                    val output =
                        contentResolver.openOutputStream(uri, "wt")
                            ?: throw IOException("The selected PDF document cannot be opened")
                    output.use { input.copyTo(it) }
                }
            } finally {
                file.delete()
            }
        }
    }

    suspend fun discard(fileName: String) {
        withContext(NonCancellable + Dispatchers.IO) { cachedReport(fileName).delete() }
    }

    private fun cachedReport(fileName: String): File {
        require(FILE_NAME.matches(fileName))
        return File(cacheDirectory, fileName)
    }

    private companion object {
        val FILE_NAME = Regex("overview-[0-9a-f-]{36}\\.pdf")
    }
}
