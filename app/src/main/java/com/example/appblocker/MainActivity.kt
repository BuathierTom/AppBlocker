package com.example.appblocker

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.appblocker.ui.AppBlockerApp
import com.example.appblocker.ui.theme.AppBlockerTheme

class MainActivity : ComponentActivity() {

    private var pendingRuleId by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        pendingRuleId = intent.getStringExtra(EXTRA_RULE_ID)

        setContent {
            AppBlockerTheme {
                AppBlockerApp(
                    pendingRuleId = pendingRuleId,
                    onPendingRuleHandled = { pendingRuleId = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingRuleId = intent.getStringExtra(EXTRA_RULE_ID)
    }

    companion object {
        private const val EXTRA_RULE_ID = "extra_rule_id"

        fun intentForRule(context: Context, ruleId: String): Intent =
            Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                .putExtra(EXTRA_RULE_ID, ruleId)
    }
}
