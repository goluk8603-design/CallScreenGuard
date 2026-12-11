package com.shubham.callscreenguard

import android.Manifest
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.widget.Button
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.android.material.materialswitch.MaterialSwitch

class MainActivity : AppCompatActivity() {

    private lateinit var switchEnable: MaterialSwitch
    private lateinit var radioGroupMode: RadioGroup
    private lateinit var radioProximity: RadioButton
    private lateinit var radioAdminLock: RadioButton
    private lateinit var btnGrantAdmin: Button
    private lateinit var btnBatterySettings: Button
    private lateinit var tvStatus: TextView

    private lateinit var dpm: DevicePolicyManager
    private lateinit var adminComponent: ComponentName

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val phoneGranted = permissions[Manifest.permission.READ_PHONE_STATE] ?: false
        if (!phoneGranted) {
            Toast.makeText(this, "Phone State permission zaroori hai!", Toast.LENGTH_LONG).show()
            switchEnable.isChecked = false
        }
        updateStatusUI()
    }

    private val adminLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        updateStatusUI()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        switchEnable = findViewById(R.id.switchEnable)
        radioGroupMode = findViewById(R.id.radioGroupMode)
        radioProximity = findViewById(R.id.radioProximity)
        radioAdminLock = findViewById(R.id.radioAdminLock)
        btnGrantAdmin = findViewById(R.id.btnGrantAdmin)
        btnBatterySettings = findViewById(R.id.btnBatterySettings)
        tvStatus = findViewById(R.id.tvStatus)

        dpm = getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        adminComponent = ComponentName(this, MyDeviceAdminReceiver::class.java)

        val prefs = getSharedPreferences("CallGuardPrefs", Context.MODE_PRIVATE)

        switchEnable.isChecked = prefs.getBoolean("is_enabled", false)
        val savedMode = prefs.getString("guard_mode", "PROXIMITY")
        if (savedMode == "ADMIN_LOCK") {
            radioAdminLock.isChecked = true
        } else {
            radioProximity.isChecked = true
        }

        switchEnable.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) {
                checkAndRequestPermissions()
            }
            prefs.edit().putBoolean("is_enabled", isChecked).apply()
            updateStatusUI()
        }

        radioGroupMode.setOnCheckedChangeListener { _, checkedId ->
            val selectedMode = if (checkedId == R.id.radioAdminLock) "ADMIN_LOCK" else "PROXIMITY"
            prefs.edit().putString("guard_mode", selectedMode).apply()

            if (selectedMode == "ADMIN_LOCK" && !dpm.isAdminActive(adminComponent)) {
                Toast.makeText(this, "Button 1 se Device Admin active karein", Toast.LENGTH_SHORT).show()
            }
            updateStatusUI()
        }

        btnGrantAdmin.setOnClickListener {
            if (!dpm.isAdminActive(adminComponent)) {
                val intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
                    putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, adminComponent)
                    putExtra(
                        DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                        "Call ring hote hi screen lock karne ke liye yeh permission zaroori hai."
                    )
                }
                adminLauncher.launch(intent)
            } else {
                Toast.makeText(this, "Device Admin pehle se active hai!", Toast.LENGTH_SHORT).show()
            }
        }

        btnBatterySettings.setOnClickListener {
            try {
                val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
                if (!pm.isIgnoringBatteryOptimizations(packageName)) {
                    val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                        data = Uri.parse("package:$packageName")
                    }
                    startActivity(intent)
                } else {
                    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                        data = Uri.parse("package:$packageName")
                    }
                    startActivity(intent)
                }
            } catch (e: Exception) {
                startActivity(Intent(Settings.ACTION_SETTINGS))
            }
        }

        updateStatusUI()
    }

    override fun onResume() {
        super.onResume()
        updateStatusUI()
    }

    private fun checkAndRequestPermissions() {
        val neededPermissions = mutableListOf<String>()
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_PHONE_STATE)
            != PackageManager.PERMISSION_GRANTED
        ) {
            neededPermissions.add(Manifest.permission.READ_PHONE_STATE)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                neededPermissions.add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        if (neededPermissions.isNotEmpty()) {
            permissionLauncher.launch(neededPermissions.toTypedArray())
        }
    }

    private fun updateStatusUI() {
        val isAdmin = dpm.isAdminActive(adminComponent)
        btnGrantAdmin.text = if (isAdmin) "1. Device Admin: ACTIVE ✓" else "1. Device Admin Permission Active Karein"

        val isEnabled = switchEnable.isChecked
        val modeText = if (radioAdminLock.isChecked) "Direct Lock (Device Admin)" else "Proximity Sensor"
        tvStatus.text = if (isEnabled) {
            "Status: ON | Mode: $modeText"
        } else {
            "Status: OFF"
        }
    }
}
