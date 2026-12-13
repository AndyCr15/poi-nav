package com.andycr15.poinav.ride

import java.util.Locale

fun appendEtaProfileSection(
    builder: StringBuilder,
    snapshot: RideSnapshot,
    learned: LearnedEtaProfile,
    user: EtaUserSettings,
) {
    val resolved = resolveEtaSpeeds(snapshot, learned, user)
    builder.appendLine("eta profile")
    builder.appendLine("  userFlatMps=${user.flatSpeedMetersPerSecond}")
    builder.appendLine("  userClimbVamMph=${user.climbVamMetersPerHour}")
    builder.appendLine(
        "  userClimbAt5pct=${climbGroundSpeedDisplayFromVam(user.climbVamMetersPerHour, metric = true)} km/h equiv",
    )
    builder.appendLine(
        "  learnedFlatMps=${learned.flatSpeedMetersPerSecond} flatSamples=${learned.flatSampleCount}",
    )
    builder.appendLine(
        "  learnedModClimbVamMph=${learned.moderateClimbVamMetersPerHour} " +
            "modSamples=${learned.moderateClimbSampleCount}",
    )
    builder.appendLine(
        "  learnedSteepClimbVamMph=${learned.steepClimbVamMetersPerHour} " +
            "steepSamples=${learned.steepClimbSampleCount}",
    )
    builder.appendLine(
        "  learnedClimbAt5pct=${learnedClimbSummary(learned.moderateClimbVamMetersPerHour, metric = true)}",
    )
    builder.appendLine("  learnedRides=${learned.ridesContributed} updatedAt=${learned.lastUpdatedAtMillis}")
    builder.appendLine("  liveSpeed10sMps=${snapshot.smoothedSpeedMetersPerSecond}")
    builder.appendLine("  flat2minMps=${snapshot.flatSpeed2MinMetersPerSecond}")
    builder.appendLine("  flat10minMps=${snapshot.flatSpeed10MinMetersPerSecond}")
    builder.appendLine("  liveVamMph=${snapshot.verticalSpeedMetersPerHour}")
    builder.appendLine(
        "  resolvedFlatMps=${formatDiagnosticDouble(resolved.flatSpeedMetersPerSecond)} source=${resolved.flatSource}",
    )
    builder.appendLine(
        "  resolvedModClimbVamMph=${formatDiagnosticDouble(resolved.moderateClimbVamMetersPerHour)} " +
            "source=${resolved.moderateClimbSource}",
    )
    builder.appendLine(
        "  resolvedSteepClimbVamMph=${formatDiagnosticDouble(resolved.steepClimbVamMetersPerHour)} " +
            "source=${resolved.steepClimbSource}",
    )
}

private fun formatDiagnosticDouble(value: Double): String {
    return String.format(Locale.US, "%.4f", value)
}