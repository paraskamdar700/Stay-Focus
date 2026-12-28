package com.regainfree.app.service

import android.app.admin.DeviceAdminReceiver
import android.content.Context
import android.content.Intent
import com.regainfree.app.data.FocusRepository

class FocusDeviceAdminReceiver : DeviceAdminReceiver() {

    override fun onDisableRequested(context: Context, intent: Intent): CharSequence {
        val repo = FocusRepository.get(context)
        return if (repo.isStrictProtectionActive()) {
            "Strict Mode or an active focus schedule is running. Complete your session before deactivating anti-uninstall."
        } else {
            "Deactivating Device Admin will allow uninstalling StayFocused."
        }
    }
}
