package com.andycr15.poinav.extension

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import com.andycr15.poinav.R
import com.andycr15.poinav.ride.EtaLearnedProfileStore
import com.andycr15.poinav.ride.EtaUserSettingsStore
import com.andycr15.poinav.ride.NextPoiEtaDisplayMode
import com.andycr15.poinav.ride.NextPoiEtaFieldContent
import com.andycr15.poinav.ride.NextPoiEtaFieldRefresher
import com.andycr15.poinav.ride.NextPoiEtaPreferences
import com.andycr15.poinav.ride.PAUSED_ETA_ALTERNATE_MS
import com.andycr15.poinav.ride.effectiveNextPoiEtaDisplayMode
import com.andycr15.poinav.ride.flipNextPoiEtaDisplayMode
import com.andycr15.poinav.ride.NextPoiProximity
import com.andycr15.poinav.ride.PoiNavRide
import com.andycr15.poinav.ride.nextPoiEtaField
import com.andycr15.poinav.ride.resolveEtaSpeeds
import io.hammerhead.karooext.extension.DataTypeImpl
import io.hammerhead.karooext.internal.ViewEmitter
import io.hammerhead.karooext.models.UpdateGraphicConfig
import io.hammerhead.karooext.models.ViewConfig

class NextPoiEtaDataType(extension: String) : DataTypeImpl(extension, TYPE_ID) {
    override fun startView(context: Context, config: ViewConfig, emitter: ViewEmitter) {
        emitter.onNext(UpdateGraphicConfig(showHeader = false))
        val appContext = context.applicationContext
        val handler = Handler(Looper.getMainLooper())
        var displayed: DisplayedEta? = null
        var latestSnapshot = PoiNavRide.store.snapshot()
        var pausedAlternateMode: NextPoiEtaDisplayMode? = null
        var pauseAlternateActive = false

        fun publish(force: Boolean = false) {
            val preferred = NextPoiEtaPreferences.displayMode(appContext)
            if (force && latestSnapshot.ridePaused) {
                pausedAlternateMode = preferred
            }
            val mode = effectiveNextPoiEtaDisplayMode(
                preferred = preferred,
                ridePaused = latestSnapshot.ridePaused,
                pausedAlternateMode = pausedAlternateMode,
            )
            val resolvedSpeeds = resolveEtaSpeeds(
                snapshot = latestSnapshot,
                learned = EtaLearnedProfileStore.load(appContext),
                user = EtaUserSettingsStore.load(appContext),
            )
            val content = latestSnapshot.nextPoiEtaField(
                displayMode = mode,
                resolvedSpeeds = resolvedSpeeds,
                headerRemaining = context.getString(R.string.field_header_in),
                headerArrival = context.getString(R.string.field_header_at),
            )
            val next = DisplayedEta(
                content = content,
                mode = mode,
                revision = latestSnapshot.etaDisplayRevision,
                interceptTaps = latestSnapshot.rideRecordingActive,
            )
            if (!force && next == displayed) return
            displayed = next
            try {
                emitter.updateView(
                    nextPoiEtaRemoteViews(
                        context,
                        config,
                        content,
                        interceptTaps = latestSnapshot.rideRecordingActive,
                    ),
                )
            } catch (_: Exception) {
                // The ride screen drops the view when it is no longer attached.
            }
        }

        val tickRunnable = object : Runnable {
            override fun run() {
                publish(force = true)
                handler.postDelayed(this, CLOCK_REFRESH_MS)
            }
        }

        val pauseAlternateRunnable = object : Runnable {
            override fun run() {
                if (!latestSnapshot.ridePaused) return
                val current = pausedAlternateMode ?: NextPoiEtaPreferences.displayMode(appContext)
                pausedAlternateMode = flipNextPoiEtaDisplayMode(current)
                publish(force = true)
                handler.postDelayed(this, PAUSED_ETA_ALTERNATE_MS)
            }
        }

        fun setPauseAlternate(enabled: Boolean) {
            if (enabled == pauseAlternateActive) return
            pauseAlternateActive = enabled
            handler.removeCallbacks(pauseAlternateRunnable)
            if (enabled) {
                pausedAlternateMode = NextPoiEtaPreferences.displayMode(appContext)
                handler.postDelayed(pauseAlternateRunnable, PAUSED_ETA_ALTERNATE_MS)
            } else {
                pausedAlternateMode = null
            }
        }

        val removeListener = PoiNavRide.store.addListener { snapshot ->
            latestSnapshot = snapshot
            setPauseAlternate(snapshot.ridePaused)
            publish()
        }
        val removeRefresh = NextPoiEtaFieldRefresher.register {
            handler.post { publish(force = true) }
        }
        setPauseAlternate(latestSnapshot.ridePaused)
        handler.postDelayed(tickRunnable, CLOCK_REFRESH_MS)
        emitter.setCancellable {
            removeListener()
            removeRefresh()
            handler.removeCallbacks(tickRunnable)
            handler.removeCallbacks(pauseAlternateRunnable)
        }
    }

    companion object {
        const val TYPE_ID = "next-poi-eta"
        private const val CLOCK_REFRESH_MS = 30_000L
    }
}

private data class DisplayedEta(
    val content: NextPoiEtaFieldContent,
    val mode: NextPoiEtaDisplayMode,
    val revision: Int,
    val interceptTaps: Boolean,
)

internal fun nextPoiEtaRemoteViews(
    context: Context,
    config: ViewConfig,
    content: NextPoiEtaFieldContent,
    interceptTaps: Boolean,
): RemoteViews {
    val views = RemoteViews(context.packageName, R.layout.next_poi_eta_field)
    val horizontalGravity = when (config.alignment) {
        ViewConfig.Alignment.LEFT -> Gravity.START
        ViewConfig.Alignment.CENTER -> Gravity.CENTER_HORIZONTAL
        ViewConfig.Alignment.RIGHT -> Gravity.END
    }
    views.setInt(R.id.next_poi_eta_content, "setGravity", horizontalGravity or Gravity.CENTER_VERTICAL)
    listOf(
        R.id.next_poi_eta_label,
        R.id.next_poi_eta_primary,
    ).forEach { viewId ->
        views.setInt(viewId, "setGravity", horizontalGravity)
    }

    val baseSize = config.textSize.toFloat().coerceAtLeast(12f)
    val primarySize = fittedPrimarySizeSp(baseSize, content.primaryText)
    val headerSize = (baseSize * 0.34f).coerceAtLeast(10f)
    views.setTextViewTextSize(R.id.next_poi_eta_label, TypedValue.COMPLEX_UNIT_SP, headerSize)
    views.setTextViewTextSize(R.id.next_poi_eta_primary, TypedValue.COMPLEX_UNIT_SP, primarySize)

    val backgroundColor = ContextCompat.getColor(context, content.proximity.backgroundColorRes())
    val textColor = ContextCompat.getColor(context, content.proximity.textColorRes())
    views.setInt(R.id.next_poi_eta_field, "setBackgroundColor", backgroundColor)
    views.setTextColor(R.id.next_poi_eta_label, textColor)
    views.setTextColor(R.id.next_poi_eta_primary, textColor)

    views.setTextViewText(R.id.next_poi_eta_label, content.headerText)
    views.setTextViewText(R.id.next_poi_eta_primary, content.primaryText)
    views.setViewVisibility(R.id.next_poi_eta_mode, View.GONE)
    views.setViewVisibility(R.id.next_poi_eta_name, View.GONE)

    views.applyFieldTapOverlay(R.id.next_poi_eta_tap, interceptTaps, etaTogglePendingIntent(context))
    return views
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

private fun etaTogglePendingIntent(context: Context): PendingIntent {
    val intent = Intent(context, NextPoiEtaToggleReceiver::class.java)
    val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    return PendingIntent.getBroadcast(context, 1, intent, flags)
}