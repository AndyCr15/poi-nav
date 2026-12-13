package com.andycr15.poinav.extension

import android.app.ActivityOptions
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import com.andycr15.poinav.R
import com.andycr15.poinav.ride.NextPoiFieldContent
import com.andycr15.poinav.ride.NextPoiProximity
import com.andycr15.poinav.ride.PoiNavRide
import com.andycr15.poinav.ride.nextPoiField
import com.andycr15.poinav.screens.SavedPoisActivity
import io.hammerhead.karooext.extension.DataTypeImpl
import io.hammerhead.karooext.internal.ViewEmitter
import io.hammerhead.karooext.models.UpdateGraphicConfig
import io.hammerhead.karooext.models.ViewConfig

class NextPoiDataType(extension: String) : DataTypeImpl(extension, TYPE_ID) {
    override fun startView(context: Context, config: ViewConfig, emitter: ViewEmitter) {
        emitter.onNext(UpdateGraphicConfig(showHeader = false))
        var displayed: DisplayedNextPoi? = null
        val removeListener = PoiNavRide.store.addListener { snapshot ->
            val content = snapshot.nextPoiField(
                fallbackHeaderIn = context.getString(R.string.field_header_in),
            )
            val next = DisplayedNextPoi(content, snapshot.rideRecordingActive)
            if (next == displayed) return@addListener
            displayed = next
            try {
                emitter.updateView(
                    nextPoiRemoteViews(context, config, content, interceptTaps = snapshot.rideRecordingActive),
                )
            } catch (_: Exception) {
                // The ride screen drops the view when it is no longer attached.
            }
        }
        emitter.setCancellable { removeListener() }
    }

    companion object {
        const val TYPE_ID = "next-poi"
    }
}

private data class DisplayedNextPoi(
    val content: NextPoiFieldContent,
    val interceptTaps: Boolean,
)

internal fun nextPoiRemoteViews(
    context: Context,
    config: ViewConfig,
    content: NextPoiFieldContent,
    interceptTaps: Boolean,
): RemoteViews {
    val views = RemoteViews(context.packageName, R.layout.next_poi_field)
    val horizontalGravity = when (config.alignment) {
        ViewConfig.Alignment.LEFT -> Gravity.START
        ViewConfig.Alignment.CENTER -> Gravity.CENTER_HORIZONTAL
        ViewConfig.Alignment.RIGHT -> Gravity.END
    }
    views.setInt(R.id.next_poi_content, "setGravity", horizontalGravity or Gravity.CENTER_VERTICAL)
    listOf(R.id.next_poi_label, R.id.next_poi_distance).forEach { viewId ->
        views.setInt(viewId, "setGravity", horizontalGravity)
    }

    val baseSize = config.textSize.toFloat().coerceAtLeast(12f)
    val distanceSize = fittedPrimarySizeSp(baseSize, content.distanceText)
    views.setTextViewTextSize(R.id.next_poi_label, TypedValue.COMPLEX_UNIT_SP, (baseSize * 0.34f).coerceAtLeast(10f))
    views.setTextViewTextSize(R.id.next_poi_distance, TypedValue.COMPLEX_UNIT_SP, distanceSize)

    val backgroundColor = ContextCompat.getColor(context, content.proximity.backgroundColorRes())
    val textColor = ContextCompat.getColor(context, content.proximity.textColorRes())
    views.setInt(R.id.next_poi_field, "setBackgroundColor", backgroundColor)
    views.setTextColor(R.id.next_poi_label, textColor)
    views.setTextColor(R.id.next_poi_distance, textColor)

    views.setTextViewText(R.id.next_poi_label, content.headerText)
    views.setTextViewText(R.id.next_poi_distance, content.distanceText)
    views.setViewVisibility(R.id.next_poi_name, View.GONE)

    views.applyFieldTapOverlay(R.id.next_poi_tap, interceptTaps, savedPoisPendingIntent(context))
    return views
}

internal fun fittedPrimarySizeSp(baseSizeSp: Float, primaryText: String): Float {
    val scale = when {
        primaryText.length >= 6 -> 0.55f
        primaryText.length >= 5 -> 0.65f
        primaryText.length >= 4 -> 0.78f
        else -> 0.90f
    }
    return (baseSizeSp * scale).coerceAtLeast(14f)
}

/** @deprecated Use [fittedPrimarySizeSp]. */
internal fun fittedDistanceSizeSp(baseSizeSp: Float, distanceText: String): Float {
    return fittedPrimarySizeSp(baseSizeSp, distanceText)
}

private fun NextPoiProximity.backgroundColorRes(): Int {
    return when (this) {
        NextPoiProximity.NORMAL -> R.color.next_poi_background
        NextPoiProximity.WITHIN_5_KM -> R.color.climb_light_green
        NextPoiProximity.WITHIN_2_KM -> R.color.climb_dark_green
    }
}

private fun NextPoiProximity.textColorRes(): Int {
    return when (this) {
        NextPoiProximity.NORMAL -> R.color.next_poi_text
        NextPoiProximity.WITHIN_5_KM,
        NextPoiProximity.WITHIN_2_KM -> R.color.next_poi_text_on_green
    }
}

private fun savedPoisPendingIntent(context: Context): PendingIntent {
    val intent = Intent(context, SavedPoisActivity::class.java).apply {
        // Open the list as the only screen in our task so Back returns to Karoo ride
        // fields, not MainActivity (About) left over from opening the app in settings.
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
    }
    val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        val options = ActivityOptions.makeBasic()
        options.setPendingIntentBackgroundActivityStartMode(
            ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED,
        )
        PendingIntent.getActivity(context, 0, intent, flags, options.toBundle())
    } else {
        PendingIntent.getActivity(context, 0, intent, flags)
    }
}
