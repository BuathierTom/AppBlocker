package com.example.appblocker.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.appblocker.data.BlockRule
import com.example.appblocker.data.durationLabel
import com.example.appblocker.data.endsAt
import com.example.appblocker.data.formatAsTime
import com.example.appblocker.data.formatTime
import com.example.appblocker.data.isBlocking
import com.example.appblocker.data.isSnoozed
import com.example.appblocker.ui.components.AppIcon
import com.example.appblocker.ui.components.PermissionsCard
import java.time.LocalDateTime

@Composable
fun RulesScreen(
    rules: List<BlockRule>,
    onRuleClick: (BlockRule) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize()) {
        PermissionsCard(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))

        if (rules.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = "Aucune règle pour le moment.\nChoisissez une application dans l'onglet Applications.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(32.dp)
                )
            }
            return@Column
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 16.dp)
        ) {
            items(rules, key = { it.id }) { rule ->
                val now = LocalDateTime.now()
                ListItem(
                    modifier = Modifier.clickable { onRuleClick(rule) },
                    leadingContent = {
                        AppIcon(packageName = rule.packageName, contentDescription = rule.appLabel)
                    },
                    headlineContent = {
                        Text(text = rule.appLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    },
                    supportingContent = {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "${rule.startMinuteOfDay.formatAsTime()} → ${rule.endMinuteOfDay.formatAsTime()} (${rule.durationLabel()})",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            RuleStatusChip(rule = rule, now = now)
                        }
                    }
                )
                HorizontalDivider()
            }
        }
    }
}

@Composable
private fun RuleStatusChip(rule: BlockRule, now: LocalDateTime) {
    val (label, container) = when {
        !rule.enabled -> "Désactivée" to MaterialTheme.colorScheme.surfaceVariant
        rule.isBlocking(now) -> "Bloque jusqu'à ${rule.endsAt(now).formatTime()}" to MaterialTheme.colorScheme.errorContainer
        rule.isSnoozed(now) -> "Débloquée jusqu'à ${rule.endsAt(now).formatTime()}" to MaterialTheme.colorScheme.tertiaryContainer
        else -> "Inactive" to MaterialTheme.colorScheme.secondaryContainer
    }

    AssistChip(
        onClick = {},
        enabled = false,
        label = { Text(text = label, style = MaterialTheme.typography.labelMedium) },
        colors = AssistChipDefaults.assistChipColors(
            disabledContainerColor = container,
            disabledLabelColor = MaterialTheme.colorScheme.onSurface
        )
    )
}
