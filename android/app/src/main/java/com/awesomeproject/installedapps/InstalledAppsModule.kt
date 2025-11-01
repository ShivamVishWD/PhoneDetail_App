package com.awesomeproject.installedapps

import android.content.pm.PackageManager
import android.content.pm.ApplicationInfo
import com.facebook.react.bridge.*

class InstalledAppsModule(private val reactContext: ReactApplicationContext) :
    ReactContextBaseJavaModule(reactContext) {

    override fun getName(): String {
        return "InstalledAppsModule"
    }

    @ReactMethod
    fun getInstalledApps(promise: Promise) {
        try {
            val pm: PackageManager = reactContext.packageManager
            val packages = pm.getInstalledApplications(PackageManager.GET_META_DATA)
            val appsArray = WritableNativeArray()

            for (packageInfo in packages) {
                // Skip system apps if you want only user-installed apps
                if ((packageInfo.flags and ApplicationInfo.FLAG_SYSTEM) == 0) {
                    val app = WritableNativeMap()
                    app.putString("appName", pm.getApplicationLabel(packageInfo).toString())
                    app.putString("packageName", packageInfo.packageName)
                    app.putString("versionName", pm.getPackageInfo(packageInfo.packageName, 0).versionName)
                    app.putInt("versionCode", pm.getPackageInfo(packageInfo.packageName, 0).versionCode)
                    app.putString("sourceDir", packageInfo.sourceDir)
                    app.putString("firstInstallTime", pm.getPackageInfo(packageInfo.packageName, 0).firstInstallTime.toString())
                    app.putString("lastUpdateTime", pm.getPackageInfo(packageInfo.packageName, 0).lastUpdateTime.toString())
                    appsArray.pushMap(app)
                }
            }

            promise.resolve(appsArray)
        } catch (e: Exception) {
            promise.reject("ERROR_GETTING_APPS", e)
        }
    }
}
