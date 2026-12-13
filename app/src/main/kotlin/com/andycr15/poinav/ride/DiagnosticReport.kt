package com.andycr15.poinav.ride

import android.content.Context
import android.os.Build
import com.andycr15.poinav.BuildConfig

fun buildDiagnosticReport(
    snapshot: RideSnapshot = PoiNavRide.store.snapshot(),
    context: Context? = null,
): String {
    val route = snapshot.route
    return buildString {
        appendLine("POI Nav diagnostics")
        appendLine("version=${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
        appendLine("android=${Build.VERSION.RELEASE} sdk=${Build.VERSION.SDK_INT}")
        appendLine("device=${Build.MANUFACTURER} ${Build.MODEL}")
        appendLine("clientConnected=${PoiNavRide.client != null}")
        appendLine()
        appendLine("snapshot")
        appendLine("  savedPois=${snapshot.savedPois.size}")
        appendLine(
            "  savedTypes=${snapshot.savedPois.map { it.type }.distinct().sorted().joinToString(",")}",
        )
        if (route == null) {
            appendLine("  route=null")
        } else {
            appendLine("  routeName=${route.name}")
            appendLine("  routeDistanceM=${route.distanceMeters}")
            appendLine("  reversed=${route.reversed}")
            appendLine("  routePois=${route.pois.size}")
            appendLine("  polylineChars=${route.polyline.length}")
            appendLine("  rejoinDistanceM=${route.rejoinDistanceMeters}")
        }
        appendLine("  dtdM=${snapshot.distanceToDestinationMeters}")
        appendLine("  onRoute=${snapshot.onRoute}")
        appendLine(
            "  position=${snapshot.position?.let { "%.5f,%.5f".format(it.latitude, it.longitude) }}",
        )
        appendLine("  units=${snapshot.preferredUnits?.distance}")
        val next = snapshot.nextPoiOnRoute()
        appendLine(
            "  nextPoi=${next?.poi?.name ?: next?.poi?.id} aheadM=${next?.distanceMeters}",
        )
        appendLine()
        if (context != null) {
            appendEtaProfileSection(
                builder = this,
                snapshot = snapshot,
                learned = EtaLearnedProfileStore.load(context),
                user = EtaUserSettingsStore.load(context),
            )
            appendLine()
        }
        appendLine("recent log")
        val logLines = DiagnosticLog.snapshot()
        if (logLines.isEmpty()) {
            appendLine("  (empty)")
        } else {
            logLines.forEach { appendLine("  $it") }
        }
    }
}
