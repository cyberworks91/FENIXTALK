package com.example.util

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.telephony.SubscriptionManager
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat

data class DetectedSimLine(
    val slotNumber: Int,
    val carrierLabel: String,
    val phoneNumber: String
) {
    val displayLabel: String
        get() = if (carrierLabel.isNotBlank()) {
            "Línea $slotNumber · $carrierLabel"
        } else {
            "Línea $slotNumber"
        }
}

object SimPhoneReader {

    fun requiredPermissions(): Array<String> =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            arrayOf(Manifest.permission.READ_PHONE_NUMBERS)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            arrayOf(
                Manifest.permission.READ_PHONE_NUMBERS,
                Manifest.permission.READ_PHONE_STATE
            )
        } else {
            arrayOf(Manifest.permission.READ_PHONE_STATE)
        }

    fun hasPermission(context: Context): Boolean =
        requiredPermissions().any { permission ->
            ContextCompat.checkSelfPermission(context, permission) ==
                PackageManager.PERMISSION_GRANTED
        }

    @SuppressLint("MissingPermission", "HardwareIds")
    @Suppress("DEPRECATION")
    fun readActiveSimNumbers(context: Context): List<DetectedSimLine> {
        if (!hasPermission(context)) return emptyList()

        val found = mutableListOf<DetectedSimLine>()
        val seenNumbers = mutableSetOf<String>()

        runCatching {
            val subscriptionManager =
                context.getSystemService(Context.TELEPHONY_SUBSCRIPTION_SERVICE) as? SubscriptionManager
            val subscriptions = subscriptionManager?.activeSubscriptionInfoList.orEmpty()

            subscriptions.sortedBy { it.simSlotIndex }.forEachIndexed { index, info ->
                val rawNumber = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    runCatching { subscriptionManager?.getPhoneNumber(info.subscriptionId) }.getOrNull()
                } else {
                    info.number
                }?.trim().orEmpty()

                val digits = rawNumber.replace(Regex("\\D"), "")
                if (digits.length >= 6 && seenNumbers.add(digits)) {
                    val carrier = info.carrierName?.toString()?.trim()
                        ?.takeIf { it.isNotBlank() && !it.equals("null", ignoreCase = true) }
                        ?: info.displayName?.toString()?.trim().orEmpty()
                    found += DetectedSimLine(
                        slotNumber = (info.simSlotIndex.takeIf { it >= 0 } ?: index) + 1,
                        carrierLabel = carrier,
                        phoneNumber = rawNumber
                    )
                }
            }
        }

        if (found.isEmpty()) {
            runCatching {
                val tm = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
                val fallback = tm?.line1Number?.trim().orEmpty()
                val digits = fallback.replace(Regex("\\D"), "")
                if (digits.length >= 6) {
                    val carrier = tm?.networkOperatorName?.trim().orEmpty()
                    found += DetectedSimLine(
                        slotNumber = 1,
                        carrierLabel = carrier,
                        phoneNumber = fallback
                    )
                }
            }
        }

        return found
    }
}
