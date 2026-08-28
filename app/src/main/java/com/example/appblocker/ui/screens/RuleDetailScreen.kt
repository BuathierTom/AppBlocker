package com.example.appblocker.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.appblocker.data.BlockRule
import com.example.appblocker.data.durationLabel
import com.example.appblocker.data.endsAt
import com.example.appblocker.data.formatTime
import com.example.appblocker.data.isBlocking
import com.example.appblocker.data.isSnoozed
import com.example.appblocker.data.startsAt
import com.example.appblocker.ui.components.AppIcon
import com.example.appblocker.ui.components.TimePickerDialog
import com.example.appblocker.ui.components.TimeRangeSelector
import kotlinx.coroutines.delay
import java.time.LocalDateTime

private const val UNBLOCK_DELAY_SECONDS = 10

@Composable
fun RuleDetailScreen(
    rule: BlockRule,
    onScheduleChange: (start: Int, end: Int) -> Unit,
    onEnabledChange: (Boolean) -> Unit,
    onUnblock: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    var start by remember(rule.id, rule.startMinuteOfDay) { mutableIntStateOf(rule.startMinuteOfDay) }
    var end by remember(rule.id, rule.endMinuteOfDay) { mutableIntStateOf(rule.endMinuteOfDay) }
    var editing by remember { mutableStateOf<TimeField?>(null) }
    var showUnblockDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    val now = LocalDateTime.now()
    val hasScheduleChanges = start != rule.startMinuteOfDay || end != rule.endMinuteOfDay

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AppIcon(packageName = rule.packageName, contentDescription = rule.appLabel, size = 88.dp)

        Text(
            text = rule.appLabel,
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 16.dp)
        )
        Text(
            text = rule.packageName,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        StatusCard(rule = rule, now = now, modifier = Modifier.padding(top = 24.dp))

        TimeRangeSelector(
            startMinuteOfDay = start,
            endMinuteOfDay = end,
            onStartClick = { editing = TimeField.START },
            onEndClick = { editing = TimeField.END },
            modifier = Modifier.padding(top = 16.dp)
        )

        Text(
            text = "Durée du blocage : ${rule.copy(startMinuteOfDay = start, endMinuteOfDay = end).durationLabel()}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp)
        )

        if (hasScheduleChanges) {
            Button(
                onClick = { onScheduleChange(start, end) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp)
            ) {
                Text("Enregistrer la nouvelle plage")
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 24.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = "Règle active", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "Désactivez pour suspendre la règle sans la supprimer.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(checked = rule.enabled, onCheckedChange = onEnabledChange)
        }

        Button(
            onClick = { showUnblockDialog = true },
            enabled = rule.isBlocking(now),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 24.dp)
        ) {
            Icon(Icons.Filled.LockOpen, contentDescription = null)
            Text(text = "Débloquage", modifier = Modifier.padding(start = 8.dp))
        }

        OutlinedButton(
            onClick = { showDeleteDialog = true },
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp)
        ) {
            Icon(Icons.Filled.Delete, contentDescription = null)
            Text(text = "Supprimer la règle", modifier = Modifier.padding(start = 8.dp))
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

    if (showUnblockDialog) {
        UnblockConfirmationDialog(
            rule = rule,
            onDismiss = { showUnblockDialog = false },
            onConfirm = {
                showUnblockDialog = false
                onUnblock()
            }
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Supprimer la règle ?") },
            text = { Text("La règle de blocage de ${rule.appLabel} sera définitivement supprimée.") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteDialog = false
                    onDelete()
                }) {
                    Text(text = "Supprimer", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Annuler") }
            }
        )
    }
}

@Composable
private fun StatusCard(rule: BlockRule, now: LocalDateTime, modifier: Modifier = Modifier) {
    val blocking = rule.isBlocking(now)
    val snoozed = rule.isSnoozed(now)

    val message = when {
        !rule.enabled -> "Règle désactivée"
        blocking -> "Bloqué jusqu'à ${rule.endsAt(now).formatTime()}"
        snoozed -> "Débloqué jusqu'à ${rule.endsAt(now).formatTime()}"
        else -> "Prochain blocage à ${rule.startsAt(now).formatTime()}"
    }

    val container = when {
        !rule.enabled -> MaterialTheme.colorScheme.surfaceVariant
        blocking -> MaterialTheme.colorScheme.errorContainer
        snoozed -> MaterialTheme.colorScheme.tertiaryContainer
        else -> MaterialTheme.colorScheme.secondaryContainer
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = container)
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        )
    }
}

@Composable
private fun UnblockConfirmationDialog(
    rule: BlockRule,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    var remaining by remember { mutableIntStateOf(UNBLOCK_DELAY_SECONDS) }

    LaunchedEffect(Unit) {
        while (remaining > 0) {
            delay(1_000)
            remaining -= 1
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Confirmer le déblocage") },
        text = {
            Column {
                Text(
                    text = "${rule.appLabel} restera accessible jusqu'à la fin du créneau (${rule.endsAt(LocalDateTime.now()).formatTime()}). La règle se réappliquera au créneau suivant."
                )
                if (remaining > 0) {
                    Text(
                        text = "Patientez encore ${remaining}s…",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(top = 16.dp)
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = remaining == 0) {
                Text(if (remaining == 0) "Débloquer" else "Débloquer (${remaining}s)")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Annuler") }
        }
    )
}
