package com.v4x1.tawba.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import com.v4x1.tawba.notifications.inBackground
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/** The home screen widget: the next prayer with a countdown, and the five times of the day. */
@AndroidEntryPoint
class PrayerWidget : AppWidgetProvider() {
    @Inject lateinit var updater: WidgetUpdater

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val handled = intent.action == ACTION_WIDGET_REFRESH ||
            intent.action == AppWidgetManager.ACTION_APPWIDGET_UPDATE ||
            intent.action == AppWidgetManager.ACTION_APPWIDGET_DISABLED
        if (handled) inBackground { updater.update() }
    }
}
