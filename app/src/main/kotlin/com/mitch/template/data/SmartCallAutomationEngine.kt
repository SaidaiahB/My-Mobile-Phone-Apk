package com.mitch.template.data

import java.time.LocalTime

data class SmartCallRule(
    val autoRejectUnknownAfterHour: Int? = null,
    val autoRecordForFavoriteContacts: Boolean = false,
    val autoBlockSpam: Boolean = true
)

class SmartCallAutomationEngine {
    fun shouldRejectUnknownNumber(rule: SmartCallRule, isKnownContact: Boolean, now: LocalTime = LocalTime.now()): Boolean {
        val threshold = rule.autoRejectUnknownAfterHour ?: return false
        return !isKnownContact && now.hour >= threshold
    }
}
