package com.v4x1.tawba.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.os.Bundle
import com.v4x1.tawba.notifications.inBackground
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/** The 2×2 "now" widget: current prayer, countdown, and the next prayer. */
@AndroidEntryPoint
class NowWidget : AppWidgetProvider() {
    @Inject lateinit var updater: WidgetUpdater

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val handled = intent.action == ACTION_WIDGET_REFRESH ||
            intent.action == AppWidgetManager.ACTION_APPWIDGET_UPDATE ||
            intent.action == AppWidgetManager.ACTION_APPWIDGET_DISABLED
        if (handled) inBackground { updater.update() }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle?,
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        // Rebuild the size-specific background and progress bitmaps after a resize.
        inBackground { updater.update() }
    }
}
