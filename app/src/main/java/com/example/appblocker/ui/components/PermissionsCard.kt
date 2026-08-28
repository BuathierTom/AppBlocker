package com.example.appblocker.ui.components

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.example.appblocker.service.AppBlockerAccessibilityService

@Composable
fun PermissionsCard(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var accessibilityEnabled by remember { mutableStateOf(true) }
    var overlayGranted by remember { mutableStateOf(true) }

    LifecycleResumeEffect(Unit) {
        accessibilityEnabled = AppBlockerAccessibilityService.isEnabled(context)
        overlayGranted = Settings.canDrawOverlays(context)
        onPauseOrDispose { }
    }

    if (accessibilityEnabled && overlayGranted) return

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Autorisations requises",
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = "Sans ces autorisations, AppBlocker ne peut pas afficher l'écran de blocage.",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 4.dp)
            )
            if (!accessibilityEnabled) {
                Button(
                    onClick = { context.startActivity(AppBlockerAccessibilityService.settingsIntent()) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                ) {
                    Text("Activer le service d'accessibilité")
                }
            }
            if (!overlayGranted) {
                Button(
                    onClick = {
                        context.startActivity(
                            Intent(
                                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                "package:${context.packageName}".toUri()
                            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                ) {
                    Text("Autoriser l'affichage par-dessus les apps")
                }
            }
        }
    }
}
