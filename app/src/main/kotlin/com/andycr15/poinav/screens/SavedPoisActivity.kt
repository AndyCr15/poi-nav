package com.andycr15.poinav.screens

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.andycr15.poinav.ride.PoiNavRide
import com.andycr15.poinav.ride.RideSnapshot
import com.andycr15.poinav.ride.savedPoiRows

class SavedPoisActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val snapshot = rememberRideSnapshot()
            SavedPoisList(
                rows = snapshot.savedPoiRows(),
                onBack = ::leaveRideOverlay,
                onPoiSelected = { poi ->
                    val launched = PoiNavRide.client?.launchPin(poi) == true
                    if (launched) leaveRideOverlay()
                },
            )
        }
    }

    /** Dismiss the ride overlay and return to Karoo (data fields / map). */
    private fun leaveRideOverlay() {
        finish()
        moveTaskToBack(true)
    }
}

@Composable
private fun rememberRideSnapshot(): RideSnapshot {
    var snapshot by remember { mutableStateOf(PoiNavRide.store.snapshot()) }
    DisposableEffect(Unit) {
        val handler = Handler(Looper.getMainLooper())
        val removeListener = PoiNavRide.store.addListener { updated ->
            handler.post { snapshot = updated }
        }
        onDispose(removeListener)
    }
    return snapshot
}
