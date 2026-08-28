package com.example.appblocker.block

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.appblocker.MainActivity
import com.example.appblocker.R
import com.example.appblocker.data.BlockRule
import com.example.appblocker.data.InstalledApps
import com.example.appblocker.data.RulesRepository
import com.example.appblocker.data.endsAt
import com.example.appblocker.data.formatTime
import com.example.appblocker.data.isBlocking
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.map
import java.time.LocalDateTime

class BlockActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                goHome()
            }
        })

        val ruleId = intent.getStringExtra(EXTRA_RULE_ID).orEmpty()
        val fallbackLabel = intent.getStringExtra(EXTRA_APP_LABEL).orEmpty()
        val fallbackPackage = intent.getStringExtra(EXTRA_PACKAGE_NAME).orEmpty()

        setContent {
            com.example.appblocker.ui.theme.AppBlockerTheme {
                val rulesFlow = remember {
                    RulesRepository.get(applicationContext).rules
                        .map<List<BlockRule>, List<BlockRule>?> { it }
                }
                val loadedRules by rulesFlow.collectAsStateWithLifecycle(initialValue = null)
                val rule = loadedRules?.firstOrNull { it.id == ruleId }

                var elapsed by remember { mutableIntStateOf(0) }
                LaunchedEffect(Unit) {
                    while (true) {
                        delay(1_000)
                        elapsed += 1
                    }
                }

                LaunchedEffect(loadedRules, rule, elapsed) {
                    val current = rule
                    if (loadedRules != null && (current == null || !current.isBlocking(LocalDateTime.now()))) {
                        finish()
                    }
                }

                BlockScreen(
                    rule = rule,
                    fallbackLabel = fallbackLabel,
                    fallbackPackage = fallbackPackage,
                    onOpenAppBlocker = {
                        startActivity(MainActivity.intentForRule(this, ruleId))
                        finish()
                    }
                )
            }
        }
    }

    private fun goHome() {
        val home = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_HOME)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivity(home)
        finish()
    }

    companion object {
        private const val EXTRA_RULE_ID = "extra_rule_id"
        private const val EXTRA_APP_LABEL = "extra_app_label"
        private const val EXTRA_PACKAGE_NAME = "extra_package_name"

        fun intentFor(context: Context, rule: BlockRule): Intent =
            Intent(context, BlockActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                .putExtra(EXTRA_RULE_ID, rule.id)
                .putExtra(EXTRA_APP_LABEL, rule.appLabel)
                .putExtra(EXTRA_PACKAGE_NAME, rule.packageName)
    }
}

@Composable
private fun BlockScreen(
    rule: BlockRule?,
    fallbackLabel: String,
    fallbackPackage: String,
    onOpenAppBlocker: () -> Unit
) {
    val context = LocalContext.current
    val label = rule?.appLabel ?: fallbackLabel
    val packageName = rule?.packageName ?: fallbackPackage
    val endLabel = rule?.endsAt(LocalDateTime.now())?.formatTime() ?: "--:--"

    val icon by produceState<ImageBitmap?>(initialValue = null, packageName) {
        value = if (packageName.isNotEmpty()) InstalledApps.icon(context, packageName) else null
    }

    Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            val iconBitmap = icon
            if (iconBitmap != null) {
                Image(
                    bitmap = iconBitmap,
                    contentDescription = label,
                    modifier = Modifier.size(96.dp)
                )
            } else {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = null,
                    modifier = Modifier.size(96.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            }

            Text(
                text = stringResource(R.string.block_message, label, endLabel),
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 32.dp)
            )

            Button(
                onClick = onOpenAppBlocker,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 40.dp)
            ) {
                Text(text = "Ouvrir AppBlocker")
            }
        }
    }
}
