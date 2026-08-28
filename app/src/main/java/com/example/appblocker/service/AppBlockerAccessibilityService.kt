package com.example.appblocker.service

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.text.TextUtils
import android.view.accessibility.AccessibilityEvent
import com.example.appblocker.block.BlockActivity
import com.example.appblocker.data.BlockRule
import com.example.appblocker.data.RulesRepository
import com.example.appblocker.data.isBlocking
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.LocalDateTime

class AppBlockerAccessibilityService : AccessibilityService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val handler = Handler(Looper.getMainLooper())

    private var rules: List<BlockRule> = emptyList()
    private var foregroundPackage: String? = null
    private var lastBlockedPackage: String? = null
    private var lastBlockAtMillis = 0L
    private var tickerJob: Job? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        scope.launch {
            RulesRepository.get(applicationContext).rules.collectLatest { updated ->
                rules = updated
                enforce()
            }
        }
        tickerJob = scope.launch {
            while (isActive) {
                delay(TICK_INTERVAL_MILLIS)
                enforce()
            }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null || event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val packageName = event.packageName?.toString() ?: return
        if (packageName in IGNORED_PACKAGES) return
        if (packageName != foregroundPackage) {
            foregroundPackage = packageName
            lastBlockedPackage = null
        }
        enforce()
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        tickerJob?.cancel()
        scope.cancel()
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    private fun enforce() {
        val packageName = foregroundPackage ?: return
        if (packageName == this.packageName) return
        val now = LocalDateTime.now()
        val rule = rules.firstOrNull { it.packageName == packageName && it.isBlocking(now) }
        if (rule == null) {
            if (lastBlockedPackage == packageName) lastBlockedPackage = null
            return
        }

        val elapsed = System.currentTimeMillis() - lastBlockAtMillis
        if (lastBlockedPackage == packageName && elapsed < BLOCK_DEBOUNCE_MILLIS) return

        lastBlockedPackage = packageName
        lastBlockAtMillis = System.currentTimeMillis()
        showBlockScreen(rule)
    }

    private fun showBlockScreen(rule: BlockRule) {
        performGlobalAction(GLOBAL_ACTION_HOME)
        handler.postDelayed({
            runCatching { startActivity(BlockActivity.intentFor(this, rule)) }
        }, LAUNCH_DELAY_MILLIS)
    }

    companion object {
        private const val TICK_INTERVAL_MILLIS = 15_000L
        private const val BLOCK_DEBOUNCE_MILLIS = 1_500L
        private const val LAUNCH_DELAY_MILLIS = 200L

        private val IGNORED_PACKAGES = setOf(
            "com.android.systemui",
            "android"
        )

        fun isEnabled(context: Context): Boolean {
            val expected = "${context.packageName}/${AppBlockerAccessibilityService::class.java.name}"
            val enabledServices = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            ) ?: return false
            val splitter = TextUtils.SimpleStringSplitter(':')
            splitter.setString(enabledServices)
            for (service in splitter) {
                if (service.equals(expected, ignoreCase = true)) return true
            }
            return false
        }

        fun settingsIntent(): Intent =
            Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
}
