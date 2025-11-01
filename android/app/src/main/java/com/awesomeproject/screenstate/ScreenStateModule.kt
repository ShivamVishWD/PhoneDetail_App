package com.awesomeproject.screenstate

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import com.facebook.react.bridge.ReactApplicationContext
import com.facebook.react.bridge.ReactContextBaseJavaModule
import com.facebook.react.bridge.ReactMethod
import com.facebook.react.bridge.WritableMap
import com.facebook.react.modules.core.DeviceEventManagerModule

class ScreenStateModule(private val reactContext: ReactApplicationContext) :
    ReactContextBaseJavaModule(reactContext) {

    private var receiver: BroadcastReceiver? = null

    override fun getName(): String = "ScreenStateModule"

    @ReactMethod
    fun startListening() {
        if (receiver != null) return

        val intentFilter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_USER_PRESENT)
        }

        receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                when (intent?.action) {
                    Intent.ACTION_SCREEN_OFF -> sendEvent("ScreenLocked", null)
                    Intent.ACTION_SCREEN_ON -> sendEvent("ScreenOn", null)
                    Intent.ACTION_USER_PRESENT -> sendEvent("ScreenUnlocked", null)
                }
            }
        }

        reactContext.registerReceiver(receiver, intentFilter)
    }

    @ReactMethod
    fun stopListening() {
        receiver?.let {
            reactContext.unregisterReceiver(it)
            receiver = null
        }
    }

    private fun sendEvent(eventName: String, params: WritableMap?) {
        reactContext
            .getJSModule(DeviceEventManagerModule.RCTDeviceEventEmitter::class.java)
            .emit(eventName, params)
    }
}
