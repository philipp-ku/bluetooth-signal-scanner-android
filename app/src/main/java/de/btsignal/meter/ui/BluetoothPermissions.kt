package de.btsignal.meter.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build

/** Runtime permissions needed for scanning, depending on the Android version. */
object BluetoothPermissions {

    /** @return everything that is requested, including location for complete results. */
    fun requested(): List<String> =
        if (Build.VERSION.SDK_INT >= 31) {
            listOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT, Manifest.permission.ACCESS_FINE_LOCATION)
        } else {
            listOf(Manifest.permission.ACCESS_FINE_LOCATION)
        }

    /** Without these permissions scanning is impossible. */
    private fun required(): List<String> =
        if (Build.VERSION.SDK_INT >= 31) {
            listOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT)
        } else {
            listOf(Manifest.permission.ACCESS_FINE_LOCATION)
        }

    /** @return the requested permissions that have not been granted yet. */
    fun missingRequested(context: Context): List<String> = requested().filterNot { context.isGranted(it) }

    /** @return `true` if all permissions required for scanning are granted. */
    fun hasRequired(context: Context): Boolean = required().all { context.isGranted(it) }

    private fun Context.isGranted(permission: String) =
        checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED
}
