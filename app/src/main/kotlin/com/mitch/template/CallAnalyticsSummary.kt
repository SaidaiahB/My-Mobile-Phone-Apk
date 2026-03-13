package com.mitch.template.data.model

data class CallAnalyticsSummary(
    val totalCalls: Int,
    val incomingCalls: Int,
    val outgoingCalls: Int,
    val missedCalls: Int,
    val totalDurationSeconds: Long,
    val averageDurationSeconds: Long,
    val mostContactedNumber: String?
)
