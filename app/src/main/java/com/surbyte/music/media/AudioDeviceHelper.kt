package com.surbyte.music.media

import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioManager

/**
 * Reads the active Android audio output device name (e.g. "Noise Buds N1",
 * "Wired Headphones", "USB Audio", or "Phone Speaker").
 */
object AudioDeviceHelper {
    fun getActiveOutputName(context: Context): String = runCatching {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            ?: return@runCatching "Phone Speaker"
        val devices = am.getDevices(AudioManager.GET_DEVICES_OUTPUTS)

        val bt = devices.firstOrNull {
            it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                it.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
                it.type == AudioDeviceInfo.TYPE_BLE_HEADSET ||
                it.type == AudioDeviceInfo.TYPE_BLE_SPEAKER
        }
        if (bt != null) {
            return@runCatching bt.productName?.toString()?.trim()?.takeIf { it.isNotBlank() } ?: "Bluetooth Audio"
        }

        val wired = devices.firstOrNull {
            it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                it.type == AudioDeviceInfo.TYPE_USB_HEADSET
        }
        if (wired != null) {
            return@runCatching wired.productName?.toString()?.trim()?.takeIf { it.isNotBlank() } ?: "Wired Headphones"
        }

        "Phone Speaker"
    }.getOrDefault("Phone Speaker")
}
