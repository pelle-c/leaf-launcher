package com.example.carinfo

import android.Manifest
import android.app.Activity
import android.bluetooth.BluetoothManager
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.ParcelUuid
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import java.util.Locale

private val LEAF_TIMER_UUID = ParcelUuid.fromString("0000fff0-0000-1000-8000-00805f9b34fb")

class MainActivity : Activity() {
    private val bluetooth by lazy { getSystemService(BluetoothManager::class.java).adapter }
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var status: TextView
    private lateinit var values: TextView
    private lateinit var scanButton: Button
    private var scanning = false
    private var lastPacketAt = 0L

    private val timeout = object : Runnable {
        override fun run() {
            if (lastPacketAt > 0 && System.currentTimeMillis() - lastPacketAt > 5000) {
                status.text = "LeafTimer signal has been lost"
            }
            handler.postDelayed(this, 1000)
        }
    }

    private val callback = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            val data = result.scanRecord?.getServiceData(LEAF_TIMER_UUID) ?: return
            if (data.size != 13 || (data[0].toInt() and 0xff) != 1) return
            lastPacketAt = System.currentTimeMillis()
            val soc = data[2].toInt() and 0xff
            val soh = data[3].toInt() and 0xff
            val voltage = u16(data, 4)
            val current = s16(data, 6) / 10.0
            val battery = when (data[8].toInt() and 0xff) {
                0 -> "ZE0"
                1 -> "AZE0"
                2 -> "ZE1"
                else -> "Unknown"
            }
            val powerKw = voltage * current / 1000.0
            val target = data[11].toInt() and 0xff
            runOnUiThread {
                status.text = "LeafTimer connected"
                values.text = buildString {
                    appendLine("BATTERY       $soc% SoC     $soh% SoH     $battery")
                    appendLine("BATTERY POWER  ${format(powerKw)} kW")
                    appendLine("TIMER GOAL     ${target}%")
                }
            }
        }

        override fun onScanFailed(errorCode: Int) {
            runOnUiThread { status.text = "BLE scan failed ($errorCode)" }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
        buildScreen()
        handler.post(timeout)
        if (hasScanPermission()) startScan() else requestPermissions(requiredPermissions(), 42)
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(48, 24, 48, 24)
            setBackgroundColor(0xff101310.toInt())
        }
        root.addView(TextView(this).apply {
            text = "CARINFO  /  NISSAN LEAF"
            textSize = 14f
            setTextColor(0xffaee777.toInt())
        })
        root.addView(TextView(this).apply {
            text = "Vehicle status"
            textSize = 32f
            setTextColor(0xffffffff.toInt())
            setPadding(0, 8, 0, 4)
        })
        status = TextView(this).apply {
            text = "Searching for LeafTimer…"
            textSize = 16f
            setTextColor(0xffaee777.toInt())
        }
        root.addView(status)
        values = TextView(this).apply {
            text = "Waiting for BLE data"
            textSize = 21f
            setTextColor(0xffffffff.toInt())
            setLineSpacing(14f, 1f)
            setPadding(0, 22, 0, 12)
        }
        root.addView(values, LinearLayout.LayoutParams(-1, 0, 1f))
        scanButton = Button(this).apply {
            text = "Stop scan"
            setOnClickListener { if (scanning) stopScan() else startScan() }
        }
        root.addView(scanButton)
        setContentView(root)
    }

    private fun requiredPermissions(): Array<String> = if (Build.VERSION.SDK_INT >= 31) {
        arrayOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT)
    } else arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)

    private fun hasScanPermission(): Boolean = requiredPermissions().all {
        checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 42 && hasScanPermission()) startScan()
        else status.text = "Bluetooth permission is required to read the car broadcast"
    }

    private fun startScan() {
        if (!hasScanPermission()) {
            requestPermissions(requiredPermissions(), 42)
            return
        }
        val adapter = bluetooth
        if (adapter == null || !adapter.isEnabled) {
            status.text = "Turn on Bluetooth to scan"
            return
        }
        val scanner = adapter.bluetoothLeScanner
        if (scanner == null) {
            status.text = "BLE scanner is unavailable"
            return
        }
        try {
            scanner.startScan(
                null,
                ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).build(),
                callback
            )
            scanning = true
            scanButton.text = "Stop scan"
            status.text = "Searching for LeafTimer…"
        } catch (_: SecurityException) {
            status.text = "Bluetooth permission is missing"
        }
    }

    private fun stopScan() {
        try { bluetooth?.bluetoothLeScanner?.stopScan(callback) } catch (_: SecurityException) { }
        scanning = false
        scanButton.text = "Start scan"
        status.text = "Scan stopped"
    }

    override fun onDestroy() {
        if (scanning) stopScan()
        handler.removeCallbacks(timeout)
        super.onDestroy()
    }

    private fun u16(data: ByteArray, offset: Int): Int =
        (data[offset].toInt() and 0xff) or ((data[offset + 1].toInt() and 0xff) shl 8)

    private fun s16(data: ByteArray, offset: Int): Int = u16(data, offset).toShort().toInt()

    private fun format(value: Double): String = String.format(Locale.ENGLISH, "%.1f", value)
}
