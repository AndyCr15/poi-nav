package com.andycr15.poinav.ride

/** Active Next ETA field views register here so tap-toggle can redraw immediately. */
object NextPoiEtaFieldRefresher {
    private val lock = Any()
    private val callbacks = mutableSetOf<() -> Unit>()

    fun register(onRefresh: () -> Unit): () -> Unit {
        synchronized(lock) { callbacks += onRefresh }
        return { synchronized(lock) { callbacks -= onRefresh } }
    }

    fun requestRefresh() {
        val snapshot = synchronized(lock) { callbacks.toList() }
        snapshot.forEach { it.invoke() }
    }
}