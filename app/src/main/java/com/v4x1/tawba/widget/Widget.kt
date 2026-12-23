package com.v4x1.tawba.widget

import android.widget.RemoteViews
import java.time.Instant

/** The rendered widget and the next instant at which it must be drawn again. */
class Widget(val views: RemoteViews, val changesAt: Instant?)
