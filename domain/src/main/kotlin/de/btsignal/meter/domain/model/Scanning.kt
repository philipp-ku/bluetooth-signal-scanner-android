package de.btsignal.meter.domain.model

/** Ergebnis des Versuchs, einen Scan zu starten. */
sealed interface ScanStartResult {
    data class Started(val warnings: Set<ScanWarning>) : ScanStartResult
    data class Failed(val problem: ScanProblem) : ScanStartResult
}

/** Der Scan läuft, liefert aber möglicherweise nicht alle Geräte. */
enum class ScanWarning {
    LOW_ENERGY_UNAVAILABLE,
    LOCATION_SERVICES_OFF,
    LOCATION_PERMISSION_MISSING,
}

/** Gründe, warum nicht (mehr) gescannt werden kann. */
sealed interface ScanProblem {
    data object BluetoothUnavailable : ScanProblem
    data object BluetoothDisabled : ScanProblem
    data object PermissionDenied : ScanProblem
    data object ClassicDiscoveryNotPermitted : ScanProblem
    data class LowEnergyScanFailed(val reason: LowEnergyScanFailure) : ScanProblem
}

enum class LowEnergyScanFailure {
    ALREADY_STARTED,
    TOO_FREQUENT,
    UNSUPPORTED,
    INTERNAL_ERROR,
    UNKNOWN,
}
