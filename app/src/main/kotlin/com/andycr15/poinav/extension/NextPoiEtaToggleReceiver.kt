package com.andycr15.poinav.extension

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.andycr15.poinav.ride.NextPoiEtaPreferences

class NextPoiEtaToggleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        NextPoiEtaPreferences.toggle(context)
    }
}