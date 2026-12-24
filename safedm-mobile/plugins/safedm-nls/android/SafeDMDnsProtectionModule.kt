package com.safedmmobile.dns

import android.content.Intent
import android.net.VpnService
import android.app.Activity
import com.facebook.react.bridge.Arguments
import com.facebook.react.bridge.Promise
import com.facebook.react.bridge.ReactApplicationContext
import com.facebook.react.bridge.ReactContextBaseJavaModule
import com.facebook.react.bridge.ReactMethod
import com.facebook.react.bridge.ReadableArray
import com.facebook.react.bridge.ActivityEventListener
import com.facebook.react.module.annotations.ReactModule

@ReactModule(name = SafeDMDnsProtectionModule.NAME)
class SafeDMDnsProtectionModule(
  private val reactContext: ReactApplicationContext,
) : ReactContextBaseJavaModule(reactContext) {
  init {
    reactContext.addActivityEventListener(object : ActivityEventListener {
      override fun onActivityResult(
        activity: Activity?,
        requestCode: Int,
        resultCode: Int,
        data: Intent?,
      ) {
        if (requestCode != REQUEST_CODE) return
        val promise = pendingPermissionPromise ?: return
        pendingPermissionPromise = null
        promise.resolve(resultCode == Activity.RESULT_OK)
      }

      override fun onNewIntent(intent: Intent?) = Unit
    })
  }

  override fun getName(): String = NAME

  @ReactMethod
  fun getStatus(promise: Promise) {
    val result = Arguments.createMap()
    result.putBoolean("supported", true)
    result.putBoolean("active", SafeDMDnsProtectionService.isRunning)
    result.putString("platform", "android")
    promise.resolve(result)
  }

  @ReactMethod
  fun requestPermission(promise: Promise) {
    val intent = VpnService.prepare(reactContext)
    if (intent == null) {
      promise.resolve(true)
      return
    }
    val activity = currentActivity
    if (activity == null) {
      promise.reject("VPN_ACTIVITY_UNAVAILABLE", "SafeDM doit être ouvert pour demander l'autorisation VPN.")
      return
    }
    SafeDMDnsProtectionModule.pendingPermissionPromise = promise
    activity.startActivityForResult(intent, REQUEST_CODE)
  }

  @ReactMethod
  fun start(blockedDomains: ReadableArray, promise: Promise) {
    try {
      val domains = buildSet {
        for (index in 0 until blockedDomains.size()) {
          blockedDomains.getString(index)
            ?.trim()
            ?.lowercase()
            ?.trimEnd('.')
            ?.takeIf { it.isNotEmpty() }
            ?.let(::add)
        }
      }
      val intent = Intent(reactContext, SafeDMDnsProtectionService::class.java)
        .putStringArrayListExtra(SafeDMDnsProtectionService.EXTRA_BLOCKED_DOMAINS, ArrayList(domains))
      reactContext.startService(intent)
      promise.resolve(true)
    } catch (error: Exception) {
      promise.reject("VPN_START_FAILED", error.message, error)
    }
  }

  @ReactMethod
  fun stop(promise: Promise) {
    try {
      reactContext.stopService(Intent(reactContext, SafeDMDnsProtectionService::class.java))
      promise.resolve(true)
    } catch (error: Exception) {
      promise.reject("VPN_STOP_FAILED", error.message, error)
    }
  }

  companion object {
    const val NAME = "SafeDMDnsProtection"
    private const val REQUEST_CODE = 7441
    private var pendingPermissionPromise: Promise? = null
  }
}
