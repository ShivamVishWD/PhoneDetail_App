package com.awesomeproject.siminfo

import android.annotation.SuppressLint
import android.content.Context
import android.telephony.SubscriptionManager
import android.telephony.TelephonyManager
import com.facebook.react.bridge.ReactApplicationContext
import com.facebook.react.bridge.ReactContextBaseJavaModule
import com.facebook.react.bridge.ReactMethod
import com.facebook.react.bridge.WritableNativeArray
import com.facebook.react.bridge.WritableNativeMap

class SimInfoModule(reactContext: ReactApplicationContext) :
    ReactContextBaseJavaModule(reactContext) {

    private val context: Context = reactContext

    override fun getName(): String {
        return "SimInfoModule"
    }

    @SuppressLint("MissingPermission")
    @ReactMethod
    fun getSimInfo(promise: com.facebook.react.bridge.Promise) {
        try {
            val subscriptionManager = context.getSystemService(Context.TELEPHONY_SUBSCRIPTION_SERVICE) as SubscriptionManager
            val telephonyManager = context.getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager
            val activeSubscriptionInfoList = subscriptionManager.activeSubscriptionInfoList

            val simArray = WritableNativeArray()

            activeSubscriptionInfoList?.forEach { info ->
                val simData = WritableNativeMap()
                simData.putString("carrierName", info.carrierName?.toString())
                simData.putString("displayName", info.displayName?.toString())
                simData.putString("number", info.number)
                simData.putInt("simSlotIndex", info.simSlotIndex)
                simData.putBoolean("roaming", telephonyManager.isNetworkRoaming)

                simArray.pushMap(simData)
            }

            promise.resolve(simArray)
        } catch (e: Exception) {
            promise.reject("ERROR", e.message)
        }
    }
}
