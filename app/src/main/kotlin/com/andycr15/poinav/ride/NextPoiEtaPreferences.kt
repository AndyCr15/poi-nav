package com.andycr15.poinav.ride

import android.content.Context

object NextPoiEtaPreferences {
    private const val PREFS_NAME = "next_poi_eta"
    private const val KEY_SHOW_ARRIVAL = "show_arrival_clock"

    fun displayMode(context: Context): NextPoiEtaDisplayMode {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return if (prefs.getBoolean(KEY_SHOW_ARRIVAL, false)) {
            NextPoiEtaDisplayMode.ARRIVAL_CLOCK
        } else {
            NextPoiEtaDisplayMode.TIME_REMAINING
        }
    }

    fun toggle(context: Context): NextPoiEtaDisplayMode {
        val appContext = context.applicationContext
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val nextArrival = !prefs.getBoolean(KEY_SHOW_ARRIVAL, false)
        prefs.edit().putBoolean(KEY_SHOW_ARRIVAL, nextArrival).commit()
        PoiNavRide.store.bumpEtaDisplay()
        NextPoiEtaFieldRefresher.requestRefresh()
        return if (nextArrival) {
            NextPoiEtaDisplayMode.ARRIVAL_CLOCK
        } else {
            NextPoiEtaDisplayMode.TIME_REMAINING
        }
    }
}