package com.shubham.callscreenguard

import android.app.admin.DevicePolicyManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.telephony.TelephonyManager

class CallReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != TelephonyManager.ACTION_PHONE_STATE_CHANGED) return

        val prefs = context.getSharedPreferences("CallGuardPrefs", Context.MODE_PRIVATE)
        val isEnabled = prefs.getBoolean("is_enabled", false)
        if (!isEnabled) return

        val mode = prefs.getString("guard_mode", "PROXIMITY")
        val state = intent.getStringExtra(TelephonyManager.EXTRA_STATE)

        when (state) {
            TelephonyManager.EXTRA_STATE_RINGING -> {
                if (mode == "ADMIN_LOCK") {
                    lockScreenNow(context)
                } else {
                    startProximityService(context)
                }
            }
            TelephonyManager.EXTRA_STATE_OFFHOOK -> {
                if (mode == "PROXIMITY") {
                    startProximityService(context)
                }
            }
            TelephonyManager.EXTRA_STATE_IDLE -> {
                stopProximityService(context)
            }
        }
    }

    private fun lockScreenNow(context: Context) {
        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        val adminComponent = ComponentName(context, MyDeviceAdminReceiver::class.java)
        if (dpm.isAdminActive(adminComponent)) {
            dpm.lockNow()
        }
    }

    private fun startProximityService(context: Context) {
        val serviceIntent = Intent(context, ProximityService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.startForegroundService(serviceIntent)
        } else {
            context.startService(serviceIntent)
        }
    }

    private fun stopProximityService(context: Context) {
        val serviceIntent = Intent(context, ProximityService::class.java)
        context.stopService(serviceIntent)
    }
}
