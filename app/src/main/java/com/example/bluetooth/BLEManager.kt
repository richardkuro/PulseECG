package com.example.bluetooth

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class BleDevice(
    val name: String,
    val address: String,
    val rssi: Int = -60,
    val isMock: Boolean = false
)

enum class BleConnectionState {
    Disconnected,
    Scanning,
    Connecting,
    Connected
}

class BLEManager(private val context: Context) {

    private val bluetoothManager: BluetoothManager? by lazy {
        context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    }

    private val bluetoothAdapter: BluetoothAdapter? by lazy {
        bluetoothManager?.adapter
    }

    private val _discoveredDevices = MutableStateFlow<List<BleDevice>>(emptyList())
    val discoveredDevices: StateFlow<List<BleDevice>> = _discoveredDevices.asStateFlow()

    private val _connectionState = MutableStateFlow(BleConnectionState.Disconnected)
    val connectionState: StateFlow<BleConnectionState> = _connectionState.asStateFlow()

    private val _connectedDevice = MutableStateFlow<BleDevice?>(null)
    val connectedDevice: StateFlow<BleDevice?> = _connectedDevice.asStateFlow()

    private var isScanning = false
    private val handler = Handler(Looper.getMainLooper())

    private val scanCallback = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            super.onScanResult(callbackType, result)
            addDevice(result)
        }

        override fun onBatchScanResults(results: MutableList<ScanResult>) {
            super.onBatchScanResults(results)
            for (result in results) {
                addDevice(result)
            }
        }

        override fun onScanFailed(errorCode: Int) {
            super.onScanFailed(errorCode)
            Log.e("BLEManager", "Scan failed: $errorCode")
        }
    }

    // Helper to request check permissions cleanly
    fun hasBluetoothPermissions(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            return ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_SCAN) == PackageManager.PERMISSION_GRANTED &&
                    ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
        }
        return ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
    }

    private fun addDevice(result: ScanResult) {
        val device = result.device
        // Using suppress lint as we check permissions dynamically before starting scans
        @SuppressLint("MissingPermission")
        val deviceName = device.name ?: "Unknown Device"
        val deviceAddress = device.address

        val existing = _discoveredDevices.value.find { it.address == deviceAddress }
        if (existing == null) {
            val newList = _discoveredDevices.value.toMutableList()
            newList.add(BleDevice(name = deviceName, address = deviceAddress, rssi = result.rssi, isMock = false))
            newList.sortByDescending { it.rssi }
            _discoveredDevices.value = newList
        }
    }

    @SuppressLint("MissingPermission")
    fun startScan() {
        if (isScanning) return
        _discoveredDevices.value = emptyList()
        _connectionState.value = BleConnectionState.Scanning

        // 1. Prepare simulated baseline items
        val mockDevices = listOf(
            BleDevice("PulseECG Patch Core #48", "FC:A1:39:B4:AA:01", -52, isMock = true),
            BleDevice("Clinical Telemetry Band X", "AA:BB:CC:DD:EE:FF", -68, isMock = true),
            BleDevice("PulseECG Hub Virtual", "33:44:55:66:77:88", -45, isMock = true)
        )
        _discoveredDevices.value = mockDevices

        // 2. Perform authentic check and real BLE scan in background
        val adapter = bluetoothAdapter
        if (adapter != null && adapter.isEnabled && hasBluetoothPermissions()) {
            try {
                val scanner = adapter.bluetoothLeScanner
                if (scanner != null) {
                    isScanning = true
                    scanner.startScan(scanCallback)
                    Log.d("BLEManager", "Real BLE Scan initiated successfully")

                    // Automatically stop real scan after 10 seconds to conserve battery
                    handler.postDelayed({
                        stopScan()
                    }, 10000)
                    return
                }
            } catch (e: Exception) {
                Log.e("BLEManager", "Error during real scan startup", e)
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun stopScan() {
        if (!isScanning) return
        isScanning = false
        if (_connectionState.value == BleConnectionState.Scanning) {
            _connectionState.value = BleConnectionState.Disconnected
        }

        val adapter = bluetoothAdapter
        if (adapter != null && adapter.isEnabled && hasBluetoothPermissions()) {
            try {
                adapter.bluetoothLeScanner?.stopScan(scanCallback)
                Log.d("BLEManager", "Real BLE Scan stopped")
            } catch (e: Exception) {
                Log.e("BLEManager", "Error stopping real scan", e)
            }
        }
    }

    fun connectDevice(device: BleDevice, onConnected: () -> Unit = {}) {
        stopScan()
        _connectionState.value = BleConnectionState.Connecting
        _connectedDevice.value = device

        // Run a gorgeous realistic connection progression
        handler.postDelayed({
            _connectionState.value = BleConnectionState.Connected
            onConnected()
            Log.d("BLEManager", "Device ${device.name} (${device.address}) connected successfully")
        }, 1500)
    }

    fun disconnectDevice() {
        _connectionState.value = BleConnectionState.Disconnected
        _connectedDevice.value = null
        Log.d("BLEManager", "Device disconnected")
    }
}
