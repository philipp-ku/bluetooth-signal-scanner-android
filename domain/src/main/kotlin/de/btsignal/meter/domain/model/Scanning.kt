package de.btsignal.meter.domain.model

/** Outcome of an attempt to start scanning. */
sealed interface ScanStartResult {

    /**
     * Scanning is running.
     *
     * @property warnings limitations that may cause devices to be missed.
     */
    data class Started(val warnings: Set<ScanWarning>) : ScanStartResult

    /**
     * Scanning could not be started.
     *
     * @property problem the reason.
     */
    data class Failed(val problem: ScanProblem) : ScanStartResult
}

/** Scanning is running but may not find every device. */
enum class ScanWarning {
    /** The device offers no Bluetooth LE scanner; only Bluetooth Classic is scanned. */
    LOW_ENERGY_UNAVAILABLE,

    /** Location services are off; Android 11 and older then deliver no Bluetooth LE results. */
    LOCATION_SERVICES_OFF,

    /** Precise location permission is missing; some results (e.g. beacons) may be filtered. */
    LOCATION_PERMISSION_MISSING,
}

/**
 * Reasons why scanning is not (or no longer) possible or limited. All problems are terminal except
 * [ClassicDiscoveryNotPermitted], where Bluetooth LE scanning keeps running.
 */
sealed interface ScanProblem {

    /**
     * `true` if the problem ends scanning (the scanner stops itself and reports it via `ScanListener.onStopped`),
     * `false` if scanning continues in a degraded way (`ScanListener.onProblem`).
     */
    val isTerminal: Boolean get() = true

    /** The device has no Bluetooth hardware. */
    data object BluetoothUnavailable : ScanProblem

    /** Bluetooth is switched off. */
    data object BluetoothDisabled : ScanProblem

    /** A required runtime permission was not granted. */
    data object PermissionDenied : ScanProblem

    /** The permission for Bluetooth Classic discovery was revoked while scanning. */
    data object ClassicDiscoveryNotPermitted : ScanProblem {
        override val isTerminal: Boolean get() = false
    }

    /**
     * The platform aborted the Bluetooth LE scan.
     *
     * @property reason the failure reported by the platform.
     */
    data class LowEnergyScanFailed(val reason: LowEnergyScanFailure) : ScanProblem
}

/** Failure reasons of a Bluetooth LE scan as reported by the platform. */
enum class LowEnergyScanFailure {
    /** A scan with the same callback is already running. */
    ALREADY_STARTED,

    /** Scans were started too often in a short time (Android allows about five starts per 30 seconds). */
    TOO_FREQUENT,

    /** The requested scan settings are not supported by the hardware. */
    UNSUPPORTED,

    /** Internal error of the Bluetooth stack. */
    INTERNAL_ERROR,

    /** Any other, undocumented error code. */
    UNKNOWN,
}
