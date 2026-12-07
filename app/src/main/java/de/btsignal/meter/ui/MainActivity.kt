package de.btsignal.meter.ui

import android.bluetooth.BluetoothAdapter
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import de.btsignal.meter.BtSignalApplication
import de.btsignal.meter.presentation.DisplayMode
import de.btsignal.meter.presentation.ScanEvent
import de.btsignal.meter.presentation.ScanUiState
import de.btsignal.meter.presentation.ScanViewModel
import de.btsignal.meter.ui.theme.Palette

/**
 * Entry point of the app. Handles platform concerns (permissions, switching Bluetooth on, lifecycle)
 * and forwards user actions from the [ScanScreen] to the [ScanViewModel].
 */
class MainActivity :
    ComponentActivity(),
    ScanScreen.Listener {

    /** Internal instead of private so that UI tests can inspect it. */
    internal val viewModel: ScanViewModel by viewModels {
        (application as BtSignalApplication).container.scanViewModelFactory
    }

    private lateinit var screen: ScanScreen
    private var statusOpensAppSettings = false

    private val permissionRequest =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { onPermissionsAnswered() }

    private val enableBluetoothRequest =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == RESULT_OK) requestScanStart() else viewModel.onBluetoothEnableDeclined()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        @Suppress("DEPRECATION")
        window.statusBarColor = Palette.BACKGROUND
        @Suppress("DEPRECATION")
        window.navigationBarColor = Palette.BACKGROUND

        screen = ScanScreen(this, this)
        setContentView(screen.root)
        viewModel.uiState.observe(this, ::render)
        viewModel.events.observe(this) { event -> event.consume()?.let(::handle) }
        if (savedInstanceState == null) requestScanStart()
    }

    override fun onStart() {
        super.onStart()
        viewModel.onScreenVisible()
        screen.onVisibilityChanged(visible = true)
    }

    override fun onStop() {
        screen.onVisibilityChanged(visible = false)
        viewModel.onScreenHidden()
        super.onStop()
    }

    /** Keeps the screen on while scanning, so that the measurement is not interrupted. */
    private fun render(state: ScanUiState) {
        screen.render(state)
        statusOpensAppSettings = state.status.opensAppSettings
        if (state.isScanning) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    private fun handle(event: ScanEvent) = when (event) {
        ScanEvent.REQUEST_ENABLE_BLUETOOTH -> requestBluetoothEnable()
    }

    // --- Starting scans ------------------------------------------------------------------------------

    /** Requests missing permissions first; scanning starts once they are answered. */
    private fun requestScanStart() {
        val missing = BluetoothPermissions.missingRequested(this)
        if (missing.isEmpty()) viewModel.startScan() else permissionRequest.launch(missing.toTypedArray())
    }

    /** Optional permissions (location) may be denied; only the required ones block scanning. */
    private fun onPermissionsAnswered() {
        if (BluetoothPermissions.hasRequired(this)) viewModel.startScan() else viewModel.onPermissionsDenied()
    }

    private fun requestBluetoothEnable() {
        try {
            enableBluetoothRequest.launch(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE))
        } catch (_: SecurityException) {
            viewModel.onBluetoothEnableDeclined()
        }
    }

    private fun openAppSettings() {
        startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null)))
    }

    // --- ScanScreen.Listener ---------------------------------------------------------------------------

    override fun onStartStopClicked() = if (viewModel.isScanning) viewModel.stopScan() else requestScanStart()

    override fun onStatusClicked() {
        if (statusOpensAppSettings) openAppSettings()
    }

    override fun onDisplayModeSelected(mode: DisplayMode) = viewModel.onDisplayModeSelected(mode)

    override fun onClassicDiscoveryToggled(enabled: Boolean) = viewModel.onClassicDiscoveryToggled(enabled)

    override fun onNamedOnlyToggled(enabled: Boolean) = viewModel.onNamedOnlyToggled(enabled)

    override fun onMinimumRssiClicked() = viewModel.onMinimumRssiClicked()

    override fun onClearClicked() = viewModel.onClearClicked()

    override fun onDeviceTapped(address: String?) = viewModel.onDeviceTapped(address)

    override fun onLicensesClicked() {
        LicensesDialog.show(this)
    }
}
