package io.github.kamui2040.vectorint.presentation.component

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.kamui2040.vectorint.R
import io.github.kamui2040.vectorint.presentation.format.RegionalFormatter
import io.github.kamui2040.vectorint.presentation.recurring.RecurringDatePickerDialog
import java.time.LocalDate

@Composable
internal fun ActivityDateButton(
    date: LocalDate,
    enabled: Boolean,
    onDateChange: (LocalDate) -> Unit,
    label: Int = R.string.activity_transaction_date,
) {
    var open by rememberSaveable { mutableStateOf(false) }
    OutlinedButton(
        onClick = { open = true },
        enabled = enabled,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(stringResource(label, RegionalFormatter().formatDate(date)))
    }
    if (open) {
        RecurringDatePickerDialog(
            initialDate = date,
            onDismiss = { open = false },
            onDateSelected = {
                onDateChange(it)
                open = false
            },
        )
    }
}
