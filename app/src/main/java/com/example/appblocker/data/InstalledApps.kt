package com.example.appblocker.data

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import androidx.core.graphics.createBitmap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class InstalledApp(
    val packageName: String,
    val label: String
)

object InstalledApps {

    private val iconCache = mutableMapOf<String, ImageBitmap?>()

    suspend fun load(context: Context): List<InstalledApp> = withContext(Dispatchers.IO) {
        val packageManager = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        packageManager.queryIntentActivities(intent, 0)
            .asSequence()
            .map { it.activityInfo.applicationInfo }
            .filter { it.packageName != context.packageName }
            .distinctBy { it.packageName }
            .map { InstalledApp(it.packageName, packageManager.getApplicationLabel(it).toString()) }
            .sortedBy { it.label.lowercase() }
            .toList()
    }

    suspend fun labelFor(context: Context, packageName: String): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                val packageManager = context.packageManager
                packageManager.getApplicationLabel(
                    packageManager.getApplicationInfo(packageName, 0)
                ).toString()
            }.getOrNull()
        }

    suspend fun icon(context: Context, packageName: String): ImageBitmap? =
        withContext(Dispatchers.IO) {
            synchronized(iconCache) { iconCache[packageName] }?.let { return@withContext it }
            if (synchronized(iconCache) { iconCache.containsKey(packageName) }) return@withContext null

            val bitmap = runCatching {
                val drawable = context.packageManager.getApplicationIcon(packageName)
                val width = drawable.intrinsicWidth.takeIf { it > 0 } ?: 128
                val height = drawable.intrinsicHeight.takeIf { it > 0 } ?: 128
                createBitmap(width, height).also { output ->
                    val canvas = Canvas(output)
                    drawable.setBounds(0, 0, canvas.width, canvas.height)
                    drawable.draw(canvas)
                }.asImageBitmap()
            }.getOrNull()

            synchronized(iconCache) { iconCache[packageName] = bitmap }
            bitmap
        }

    fun isInstalled(context: Context, packageName: String): Boolean = runCatching {
        context.packageManager.getApplicationInfo(packageName, 0)
        true
    }.getOrDefault(false)

    fun launchIntent(context: Context, packageName: String): Intent? =
        context.packageManager.getLaunchIntentForPackage(packageName)
}
