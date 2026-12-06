
package be.azertyconnect

import android.app.Activity
import android.os.Bundle
import android.Manifest
import android.content.pm.PackageManager
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothHidDevice
import android.bluetooth.BluetoothHidDeviceAppSdpSettings
import android.bluetooth.BluetoothProfile
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {

    private lateinit var status: TextView
    private var hidDevice: BluetoothHidDevice? = null

    private val descriptor = byteArrayOf(
        0x05, 0x01, 0x09, 0x06, 0xA1.toByte(), 0x01,
        0x05, 0x07, 0x19, 0xE0.toByte(), 0x29, 0xE7.toByte(),
        0x15, 0x00, 0x25, 0x01, 0x75, 0x01, 0x95.toByte(),
        0x08, 0x81.toByte(), 0x02, 0x95.toByte(), 0x01,
        0x75, 0x08, 0x81.toByte(), 0x01, 0x95.toByte(),
        0x05, 0x75, 0x01, 0x05, 0x08, 0x19, 0x01,
        0x29, 0x05, 0x91.toByte(), 0x02, 0x95.toByte(),
        0x01, 0x75, 0x03, 0x91.toByte(), 0x01, 0x95.toByte(),
        0x06, 0x75, 0x08, 0x15, 0x00, 0x25, 0x65,
        0x05, 0x07, 0x19, 0x00, 0x29, 0x65, 0x81.toByte(),
        0x00, 0xC0.toByte()
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 48, 32, 32)
        }

        val title = TextView(this).apply {
            text = "AZERTY Connect"
            textSize = 28f
        }

        status = TextView(this).apply {
            text = "Druk op de knop om het toetsenbord te registreren."
            textSize = 18f
            setPadding(0, 32, 0, 32)
        }

        val button = Button(this).apply {
            text = "Registreer Bluetooth-toetsenbord"
            setOnClickListener { startRegistration() }
        }

        layout.addView(title)
        layout.addView(status)
        layout.addView(button)
        setContentView(layout)
    }

    private fun startRegistration() {
        if (android.os.Build.VERSION.SDK_INT >= 31 &&
            checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT)
            != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(
                arrayOf(Manifest.permission.BLUETOOTH_CONNECT), 10
            )
            return
        }

        val adapter = BluetoothAdapter.getDefaultAdapter()

        if (adapter == null) {
            status.text = "Bluetooth is niet beschikbaar."
            return
        }

        status.text = "Bluetooth HID-service openen..."

        val requested = adapter.getProfileProxy(
            this,
            object : BluetoothProfile.ServiceListener {
                override fun onServiceConnected(
                    profile: Int,
                    proxy: BluetoothProfile
                ) {
                    hidDevice = proxy as? BluetoothHidDevice

                    if (hidDevice == null) {
                        status.text = "HID-service niet beschikbaar."
                        return
                    }

                    registerKeyboard()
                }

                override fun onServiceDisconnected(profile: Int) {
                    hidDevice = null
                    status.text = "HID-service verbroken."
                }
            },
            BluetoothProfile.HID_DEVICE
        )

        if (!requested) {
            status.text = "HID-service kon niet worden geopend."
        }
    }

    private fun registerKeyboard() {
        val settings = BluetoothHidDeviceAppSdpSettings(
            "AZERTY Connect",
            "Belgian AZERTY Keyboard",
            "AZERTY Connect",
            0x40.toByte(),
            descriptor
        )

        val callback = object : BluetoothHidDevice.Callback() {
            override fun onAppStatusChanged(
                pluggedDevice: BluetoothDevice?,
                registered: Boolean
            ) {
                runOnUiThread {
                    status.text = if (registered) {
                        "Toetsenbord succesvol geregistreerd! Zoek AZERTY Connect via Bluetooth op je Chromebook."
                    } else {
                        "Registratie mislukt of gestopt."
                    }
                }
            }
        }

        val accepted = hidDevice?.registerApp(
            settings,
            null,
            null,
            mainExecutor,
            callback
        ) ?: false

        if (!accepted) {
            status.text = "Android heeft de registratieaanvraag geweigerd."
        } else {
            status.text = "Registratie aangevraagd. Even wachten..."
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(
            requestCode, permissions, grantResults
        )

        if (requestCode == 10 &&
            grantResults.isNotEmpty() &&
            grantResults[0] == PackageManager.PERMISSION_GRANTED
        ) {
            startRegistration()
        } else {
            status.text = "Bluetooth-toestemming geweigerd."
        }
    }
}
