package com.shadow.info.util

import android.net.Uri
import com.shadow.info.model.DeviceInfoReport

data class FirmwareRoute(
    val titleEn: String,
    val titleBn: String,
    val url: String
)

object FirmwareHelper {

    fun getBrandPortal(info: DeviceInfoReport): FirmwareRoute {
        val brandLower = "${info.manufacturer} ${info.brand}".lowercase()
        val modelEncoded = Uri.encode(info.model)
        val deviceEncoded = Uri.encode(info.device)

        return when {
            brandLower.contains("samsung") -> FirmwareRoute(
                titleEn = "Open SamFW (${info.model})",
                titleBn = "SamFW ওপেন করুন (${info.model})",
                url = "https://samfw.com/firmware/$modelEncoded"
            )
            brandLower.contains("xiaomi") || brandLower.contains("redmi") || brandLower.contains("poco") -> FirmwareRoute(
                titleEn = "Open Xiaomi / HyperOS Firmware (${info.device})",
                titleBn = "Xiaomi / HyperOS ফার্মওয়্যার (${info.device})",
                url = "https://xmfirmwareupdater.com/hyperos/$deviceEncoded/"
            )
            brandLower.contains("google") -> FirmwareRoute(
                titleEn = "Open Google Pixel Official OTA (${info.device})",
                titleBn = "Google Pixel অফিশিয়াল OTA (${info.device})",
                url = "https://developers.google.com/android/ota#$deviceEncoded"
            )
            brandLower.contains("oneplus") -> FirmwareRoute(
                titleEn = "Open Oxygen Updater (OnePlus)",
                titleBn = "Oxygen Updater ওপেন করুন (OnePlus)",
                url = "https://oxygenupdater.com/"
            )
            else -> FirmwareRoute(
                titleEn = "Search ${info.manufacturer} Firmware Portal",
                titleBn = "${info.manufacturer} ফার্মওয়্যার খুঁজুন",
                url = getExactBuildSearchUrl(info)
            )
        }
    }

    fun getExactBuildSearchUrl(info: DeviceInfoReport): String {
        val query = "${info.manufacturer} ${info.model} ${info.buildDisplay} stock firmware download"
        return "https://www.google.com/search?q=${Uri.encode(query)}"
    }

    fun getSecondaryArchiveRoute(info: DeviceInfoReport): FirmwareRoute {
        val brandLower = "${info.manufacturer} ${info.brand}".lowercase()
        val deviceEncoded = Uri.encode(info.device)
        return if (brandLower.contains("xiaomi") || brandLower.contains("redmi") || brandLower.contains("poco")) {
            FirmwareRoute(
                titleEn = "MIUI Firmware Archive (${info.device})",
                titleBn = "MIUI ফার্মওয়্যার আর্কাইভ (${info.device})",
                url = "https://xmfirmwareupdater.com/miui/$deviceEncoded/"
            )
        } else {
            val query = "${info.model} ${info.device} boot.img OR init_boot.img site:xdaforums.com"
            FirmwareRoute(
                titleEn = "Search XDA Threads (${info.model})",
                titleBn = "XDA ফোরামে খুঁজুন (${info.model})",
                url = "https://www.google.com/search?q=${Uri.encode(query)}"
            )
        }
    }
}
