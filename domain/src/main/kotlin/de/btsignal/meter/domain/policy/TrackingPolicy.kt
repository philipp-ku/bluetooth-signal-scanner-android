package de.btsignal.meter.domain.policy

/** Regeln, wie lange Messungen und Geräte aufbewahrt und wie Werte geglättet werden. */
data class TrackingPolicy(
    /** Wie weit die RSSI-Historie zurückreicht. */
    val historyWindowMs: Long = 60_000,
    /** Ab wann ein Gerät als "nicht mehr gesehen" gilt. */
    val staleAfterMs: Long = 10_000,
    /** Nach dieser Zeit ohne Signal wird ein Gerät vergessen. */
    val forgetAfterMs: Long = 60_000,
    /** Anzahl der letzten Messungen im gleitenden Mittelwert (RSSI rauscht stark). */
    val smoothingWindow: Int = 5,
    /** Obergrenze für gespeicherte Messungen je Gerät. */
    val maxSamplesPerDevice: Int = 2_000,
)
