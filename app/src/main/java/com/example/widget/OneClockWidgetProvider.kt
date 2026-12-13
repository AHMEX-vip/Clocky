package com.example.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import android.provider.AlarmClock
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.ClockPreferencesRepository
import com.example.data.FontManager
import com.example.model.WidgetClickAction
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Calendar

class OneClockWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        renderAndPushAll(context, appWidgetManager, appWidgetIds)
        scheduleNextMinuteRefresh(context)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        renderAndPushAll(context, appWidgetManager, intArrayOf(appWidgetId))
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH_CLOCK) {
            val mgr = AppWidgetManager.getInstance(context)
            val ids = mgr.getAppWidgetIds(ComponentName(context, OneClockWidgetProvider::class.java))
            if (ids.isNotEmpty()) {
                renderAndPushAll(context, mgr, ids)
                scheduleNextMinuteRefresh(context)
            }
        }
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        val alarmMgr = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        alarmMgr.cancel(createRefreshPendingIntent(context))
    }

    private fun renderAndPushAll(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = ClockPreferencesRepository(context.applicationContext)
                val fontManager = FontManager(context.applicationContext)
                val config = repo.activeConfigFlow.first()
                val imported = repo.importedFontsFlow.first()
                val baseFonts = imported + fontManager.getBundledFonts()
                val activeFont = baseFonts.firstOrNull { it.id == config.fontId }
                    ?: fontManager.scanInstalledFontPackages().firstOrNull { it.id == config.fontId }
                    ?: fontManager.scanSystemAndDeviceFonts().firstOrNull { it.id == config.fontId }
                    ?: fontManager.getBundledFonts().firstOrNull()

                val clickPending = createWidgetClickPendingIntent(context, config.widgetClickAction)

                val isPortrait = context.resources.configuration.orientation != Configuration.ORIENTATION_LANDSCAPE

                for (widgetId in appWidgetIds) {
                    val options = appWidgetManager.getAppWidgetOptions(widgetId)
                    val minW = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0)
                    val maxW = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 0)
                    val minH = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0)
                    val maxH = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0)

                    val wDp = if (isPortrait) {
                        (if (minW > 0) minW else maxW).takeIf { it > 0 } ?: 280
                    } else {
                        (if (maxW > 0) maxW else minW).takeIf { it > 0 } ?: 280
                    }.coerceAtLeast(120)
                    val hDp = if (isPortrait) {
                        (if (maxH > 0) maxH else minH).takeIf { it > 0 } ?: 180
                    } else {
                        (if (minH > 0) minH else maxH).takeIf { it > 0 } ?: 180
                    }.coerceAtLeast(80)

                    val bitmap = ClockBitmapRenderer.renderClockBitmap(
                        context = context.applicationContext,
                        config = config,
                        activeFont = activeFont,
                        fontManager = fontManager,
                        widthDp = wDp,
                        heightDp = hDp
                    )

                    val views = RemoteViews(context.packageName, R.layout.widget_oneclock).apply {
                        setImageViewBitmap(R.id.widget_clock_image, bitmap)
                        if (clickPending != null) {
                            setOnClickPendingIntent(R.id.widget_root, clickPending)
                        } else {
                            setOnClickPendingIntent(R.id.widget_root, null)
                        }
                    }
                    appWidgetManager.updateAppWidget(widgetId, views)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun createWidgetClickPendingIntent(
        context: Context,
        action: WidgetClickAction
    ): PendingIntent? {
        val targetIntent: Intent? = when (action) {
            WidgetClickAction.OPEN_APP -> Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            WidgetClickAction.SAMSUNG_CLOCK -> {
                val pm = context.packageManager
                val samsungClock = pm.getLaunchIntentForPackage("com.sec.android.app.clockpackage")
                    ?: pm.getLaunchIntentForPackage("com.google.android.deskclock")
                    ?: pm.getLaunchIntentForPackage("com.android.deskclock")
                (samsungClock ?: Intent(AlarmClock.ACTION_SHOW_ALARMS)).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
            }
            WidgetClickAction.NOTHING -> null
        }

        return targetIntent?.let { intent ->
            PendingIntent.getActivity(
                context,
                action.ordinal + 200,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
    }

    companion object {
        const val ACTION_REFRESH_CLOCK = "com.example.widget.ACTION_REFRESH_CLOCK"

        fun requestUpdate(context: Context) {
            val intent = Intent(context, OneClockWidgetProvider::class.java).apply {
                action = ACTION_REFRESH_CLOCK
            }
            context.sendBroadcast(intent)
        }

        private fun createRefreshPendingIntent(context: Context): PendingIntent {
            val intent = Intent(context, OneClockWidgetProvider::class.java).apply {
                action = ACTION_REFRESH_CLOCK
            }
            return PendingIntent.getBroadcast(
                context,
                1001,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        private fun scheduleNextMinuteRefresh(context: Context) {
            val alarmMgr = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val cal = Calendar.getInstance().apply {
                add(Calendar.MINUTE, 1)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            alarmMgr.setAndAllowWhileIdle(
                AlarmManager.RTC,
                cal.timeInMillis,
                createRefreshPendingIntent(context)
            )
        }
    }
}
