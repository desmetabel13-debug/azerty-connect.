
package be.azertyconnect

import android.app.Activity
import android.os.Bundle
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothProfile
import android.content.pm.PackageManager
import android.Manifest
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {

    private lateinit var status: TextView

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
            text = "Klaar om Bluetooth te controleren."
            textSize = 18f
            setPadding(0, 32, 0, 32)
        }

        val button = Button(this).apply {
            text = "Controleer Bluetooth"
            setOnClickListener { checkBluetooth() }
        }

        layout.addView(title)
        layout.addView(status)
        layout.addView(button)
        setContentView(layout)
    }

    private fun checkBluetooth() {
        if (android.os.Build.VERSION.SDK_INT >= 31 &&
            checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT)
            != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(
                arrayOf(Manifest.permission.BLUETOOTH_CONNECT), 10
            )
            status.text = "Geef Bluetooth-toestemming."
            return
        }

        val adapter = BluetoothAdapter.getDefaultAdapter()

        if (adapter == null) {
            status.text = "Geen Bluetooth-adapter gevonden."
            return
        }

        status.text = "Bluetooth gevonden. HID-service controleren..."

        val requested = adapter.getProfileProxy(
            this,
            object : BluetoothProfile.ServiceListener {
                override fun onServiceConnected(
                    profile: Int,
                    proxy: BluetoothProfile
                ) {
                    runOnUiThread {
                        status.text =
                            "HID-service beschikbaar! Volgende stap: registreren."
                    }
                }

                override fun onServiceDisconnected(profile: Int) {
                    runOnUiThread {
                        status.text = "HID-service verbroken."
                    }
                }
            },
            BluetoothProfile.HID_DEVICE
        )

        if (!requested) {
            status.text =
                "HID-service kon niet worden geopend op dit toestel."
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
            checkBluetooth()
        } else {
            status.text = "Bluetooth-toestemming geweigerd."
        }
    }
}
