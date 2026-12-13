package com.andycr15.poinav.ride

class RideSnapshotStore {
    private val lock = Any()
    private var snapshot = RideSnapshot()
    private val listeners = mutableSetOf<(RideSnapshot) -> Unit>()

    fun snapshot(): RideSnapshot = synchronized(lock) { snapshot }

    fun update(block: (RideSnapshot) -> RideSnapshot) {
        val (updated, currentListeners) = synchronized(lock) {
            snapshot = block(snapshot)
            snapshot to listeners.toList()
        }
        currentListeners.forEach { it(updated) }
    }

    fun addListener(listener: (RideSnapshot) -> Unit): () -> Unit {
        val current = synchronized(lock) {
            listeners += listener
            snapshot
        }
        listener(current)
        return {
            synchronized(lock) {
                listeners -= listener
            }
        }
    }

    fun bumpEtaDisplay() {
        update { snapshot -> snapshot.copy(etaDisplayRevision = snapshot.etaDisplayRevision + 1) }
    }
}

object PoiNavRide {
    val store = RideSnapshotStore()

    @Volatile
    var client: KarooRideClient? = null
}
