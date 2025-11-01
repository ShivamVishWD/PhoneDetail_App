package com.awesomeproject.callmodule

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.util.Log
import com.facebook.react.bridge.*

class OverlayPermissionModule(private val reactContext: ReactApplicationContext) :
    ReactContextBaseJavaModule(reactContext) {

    override fun getName(): String = "OverlayPermissionModule"

    @ReactMethod
    fun requestOverlayPermission(promise: Promise) {
        try {
            if (Settings.canDrawOverlays(reactContext)) {
                promise.resolve(true)
            } else {
                val intent = Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:${reactContext.packageName}")
                )
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                reactContext.startActivity(intent)
                promise.resolve(false)
            }
        } catch (e: Exception) {
            Log.e("OverlayPermissionModule", "Error requesting overlay permission", e)
            promise.reject("ERROR", e.message)
        }
    }
}
