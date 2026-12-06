package de.btsignal.meter.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build

/** Welche Laufzeitberechtigungen der Scan je nach Android-Version braucht. */
object BluetoothPermissions {

    /** Alles, was angefragt wird (inkl. Standort für vollständige Ergebnisse). */
    fun requested(): List<String> =
        if (Build.VERSION.SDK_INT >= 31) {
            listOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT, Manifest.permission.ACCESS_FINE_LOCATION)
        } else {
            listOf(Manifest.permission.ACCESS_FINE_LOCATION)
        }

    /** Ohne diese Berechtigungen kann gar nicht gescannt werden. */
    private fun required(): List<String> =
        if (Build.VERSION.SDK_INT >= 31) {
            listOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT)
        } else {
            listOf(Manifest.permission.ACCESS_FINE_LOCATION)
        }

    fun missingRequested(context: Context): List<String> = requested().filterNot { context.isGranted(it) }

    fun hasRequired(context: Context): Boolean = required().all { context.isGranted(it) }

    private fun Context.isGranted(permission: String) =
        checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED
}
