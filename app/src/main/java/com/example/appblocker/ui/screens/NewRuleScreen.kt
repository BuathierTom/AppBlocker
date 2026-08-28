package com.example.appblocker.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.appblocker.ui.components.AppIcon
import com.example.appblocker.ui.components.TimePickerDialog
import com.example.appblocker.ui.components.TimeRangeSelector

@Composable
fun NewRuleScreen(
    packageName: String,
    appLabel: String,
    onValidate: (startMinuteOfDay: Int, endMinuteOfDay: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var start by remember { mutableIntStateOf(DEFAULT_START) }
    var end by remember { mutableIntStateOf(DEFAULT_END) }
    var editing by remember { mutableStateOf<TimeField?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AppIcon(packageName = packageName, contentDescription = appLabel, size = 88.dp)

        Text(
            text = appLabel,
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 16.dp)
        )
        Text(
            text = packageName,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        TimeRangeSelector(
            startMinuteOfDay = start,
            endMinuteOfDay = end,
            onStartClick = { editing = TimeField.START },
            onEndClick = { editing = TimeField.END },
            modifier = Modifier.padding(top = 32.dp)
        )

        Button(
            onClick = { onValidate(start, end) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 32.dp)
        ) {
            Text("Valider")
        }
    }

    when (editing) {
        TimeField.START -> TimePickerDialog(
            title = "Heure de début",
            initialMinuteOfDay = start,
            onDismiss = { editing = null },
            onConfirm = {
                start = it
                editing = null
            }
        )

        TimeField.END -> TimePickerDialog(
            title = "Heure de fin",
            initialMinuteOfDay = end,
            onDismiss = { editing = null },
            onConfirm = {
                end = it
                editing = null
            }
        )

        null -> Unit
    }
}

enum class TimeField { START, END }

private const val DEFAULT_START = 22 * 60
private const val DEFAULT_END = 7 * 60
