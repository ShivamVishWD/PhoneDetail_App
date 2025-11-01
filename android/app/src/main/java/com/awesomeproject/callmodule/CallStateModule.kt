package com.awesomeproject.callmodule

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.telephony.PhoneStateListener
import android.telephony.TelephonyManager
import android.util.Log
import android.view.WindowManager
import android.widget.TextView
import com.facebook.react.bridge.ReactApplicationContext
import com.facebook.react.bridge.ReactContextBaseJavaModule
import com.facebook.react.bridge.ReactMethod
import com.facebook.react.modules.core.DeviceEventManagerModule
import com.awesomeproject.CallMonitorService

class CallStateModule(private val reactContext: ReactApplicationContext) :
    ReactContextBaseJavaModule(reactContext) {

    private var telephonyManager: TelephonyManager? = null
    private val TAG = "CallStateModule"

    override fun getName(): String = "CallStateModule"

    override fun initialize() {
        super.initialize()
        startListening()
    }

    private fun startListening() {
        telephonyManager = reactContext.getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager

        val listener = object : PhoneStateListener() {
            override fun onCallStateChanged(state: Int, phoneNumber: String?) {
                when (state) {
                    TelephonyManager.CALL_STATE_RINGING -> {
                        sendEvent("CallRinging", phoneNumber ?: "")
                        showPopup("📞 Incoming call from: ${phoneNumber ?: "Unknown"}")
                        Log.d(TAG, "📞 Incoming call from: ${phoneNumber ?: "Unknown"}")
                    }
                    TelephonyManager.CALL_STATE_OFFHOOK -> {
                        sendEvent("CallConnected", phoneNumber ?: "")
                        showPopup("✅ Call connected with: ${phoneNumber ?: "Unknown"}")
                        Log.d(TAG, "✅ Call connected with: ${phoneNumber ?: "Unknown"}")
                    }
                    TelephonyManager.CALL_STATE_IDLE -> {
                        sendEvent("CallDisconnected", phoneNumber ?: "")
                        showPopup("📴 Call ended/disconnected")
                        Log.d(TAG, "📴 Call ended/disconnected with: ${phoneNumber ?: "Unknown"}")
                    }
                }
            }
        }

        telephonyManager?.listen(listener, PhoneStateListener.LISTEN_CALL_STATE)

        val outgoingCallReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                val number = intent?.getStringExtra(Intent.EXTRA_PHONE_NUMBER) ?: "Unknown"
                Log.d(TAG, "📤 Outgoing call started to: $number")
                sendEvent("OutgoingCallStarted", number)
                showPopup("📤 Outgoing call started to: $number")
            }
        }

        reactContext.registerReceiver(outgoingCallReceiver, IntentFilter(Intent.ACTION_NEW_OUTGOING_CALL))
    }

    private fun sendEvent(eventName: String, data: String) {
        reactContext
            .getJSModule(DeviceEventManagerModule.RCTDeviceEventEmitter::class.java)
            .emit(eventName, data)
    }

    @ReactMethod
    fun stopListening() {
        telephonyManager?.listen(null, PhoneStateListener.LISTEN_NONE)
    }

    // @ReactMethod
    // fun startCallMonitorService() {
    //     val serviceIntent = Intent(reactContext, CallMonitorService::class.java)
    //     if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
    //         reactContext.startForegroundService(serviceIntent)
    //     } else {
    //         reactContext.startService(serviceIntent)
    //     }
    // }

    // 👇 ADD THIS METHOD (popup logic)
    private fun showPopup(message: String) {
        if (!android.provider.Settings.canDrawOverlays(reactContext)) {
            Log.w(TAG, "Overlay permission not granted")
            return
        }

        val windowManager = reactContext.getSystemService(Context.WINDOW_SERVICE) as WindowManager

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else
                WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        )

        val textView = TextView(reactContext)
        textView.text = message
        textView.setBackgroundColor(Color.argb(200, 0, 0, 0))
        textView.setTextColor(Color.WHITE)
        textView.setPadding(40, 40, 40, 40)
        textView.textSize = 16f

        try {
            windowManager.addView(textView, params)
            Handler(Looper.getMainLooper()).postDelayed({
                windowManager.removeView(textView)
            }, 4000)
        } catch (e: Exception) {
            Log.e(TAG, "Error showing popup: ${e.message}")
        }
    }
}
