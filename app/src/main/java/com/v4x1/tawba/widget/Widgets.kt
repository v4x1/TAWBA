package com.v4x1.tawba.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import com.v4x1.tawba.notifications.inBackground
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent

@EntryPoint
@InstallIn(SingletonComponent::class)
internal interface WidgetEntryPoint {
    fun updater(): WidgetUpdater
}

/** What the five home screen widgets share: any news for one of them redraws them all. */
abstract class TawbaWidget : AppWidgetProvider() {
    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val handled = intent.action == ACTION_WIDGET_REFRESH ||
            intent.action == ACTION_NEXT_DUA ||
            intent.action == AppWidgetManager.ACTION_APPWIDGET_UPDATE ||
            intent.action == AppWidgetManager.ACTION_APPWIDGET_OPTIONS_CHANGED ||
            intent.action == AppWidgetManager.ACTION_APPWIDGET_DISABLED
        if (!handled) return
        val updater = EntryPointAccessors.fromApplication(context.applicationContext, WidgetEntryPoint::class.java).updater()
        val tapped = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        inBackground {
            if (intent.action == ACTION_NEXT_DUA) updater.nextDua(tapped) else updater.update()
        }
    }
}

/** The current prayer and the countdown to the next one. */
class NowWidget : TawbaWidget()

/** The five prayers of the day. */
class PrayersWidget : TawbaWidget()

/** Where the sun is between the prayers. */
class SunPathWidget : TawbaWidget()

/** A dua from the app's own file; a tap shows another. */
class DuaWidget : TawbaWidget()

/** The Hijri date and the next Islamic date. */
class HijriWidget : TawbaWidget()
