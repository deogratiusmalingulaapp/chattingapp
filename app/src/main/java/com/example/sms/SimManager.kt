package com.example.sms

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import android.telephony.SubscriptionInfo
import android.telephony.SubscriptionManager
import android.telephony.TelephonyManager

data class SimInfo(
    val subscriptionId: Int,
    val slotIndex: Int,
    val displayName: String,
    val carrierName: String,
    val phoneNumber: String?
) {
    val slotLabel: String get() = "SIM ${slotIndex + 1}"
    val fullLabel: String get() = "$slotLabel • ${carrierName.ifBlank { displayName }}"
}

class SimManager(private val context: Context) {

    @SuppressLint("MissingPermission")
    fun getActiveSims(): List<SimInfo> {
        if (!DefaultSmsHelper.hasPhoneStatePermission(context)) {
            return emptyList()
        }
        return runCatching {
            val subscriptionManager =
                context.getSystemService(Context.TELEPHONY_SUBSCRIPTION_SERVICE) as? SubscriptionManager
                    ?: return emptyList()
            val list: List<SubscriptionInfo> =
                subscriptionManager.activeSubscriptionInfoList.orEmpty()
            list.sortedBy { it.simSlotIndex }.map { info ->
                val number = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    runCatching { subscriptionManager.getPhoneNumber(info.subscriptionId) }.getOrNull()
                } else {
                    @Suppress("DEPRECATION")
                    info.number
                }
                SimInfo(
                    subscriptionId = info.subscriptionId,
                    slotIndex = info.simSlotIndex.coerceAtLeast(0),
                    displayName = info.displayName?.toString()?.takeIf { it.isNotBlank() }
                        ?: "SIM ${info.simSlotIndex + 1}",
                    carrierName = info.carrierName?.toString()?.takeIf { it.isNotBlank() }
                        ?: "Mobile Network",
                    phoneNumber = number?.takeIf { it.isNotBlank() }
                )
            }
        }.getOrDefault(emptyList())
    }

    fun hasTelephonyHardware(): Boolean {
        val tm = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
        return tm != null && tm.phoneType != TelephonyManager.PHONE_TYPE_NONE
    }

    fun resolveSimLabel(subscriptionId: Int?): String? {
        if (subscriptionId == null || subscriptionId < 0) return null
        val sims = getActiveSims()
        return sims.firstOrNull { it.subscriptionId == subscriptionId }?.slotLabel
    }

    fun getDefaultSmsSubscriptionId(): Int {
        return SubscriptionManager.getDefaultSmsSubscriptionId()
    }
}
