package com.andycr15.poinav.extension

import android.app.PendingIntent
import android.view.View
import android.widget.RemoteViews

internal fun RemoteViews.applyFieldTapOverlay(
    overlayViewId: Int,
    interceptTaps: Boolean,
    pendingIntent: PendingIntent,
) {
    if (interceptTaps) {
        setViewVisibility(overlayViewId, View.VISIBLE)
        setOnClickPendingIntent(overlayViewId, pendingIntent)
    } else {
        setViewVisibility(overlayViewId, View.GONE)
    }
}