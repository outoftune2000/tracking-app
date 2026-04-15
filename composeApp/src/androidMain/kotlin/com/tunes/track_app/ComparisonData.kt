package com.tunes.track_app

data class ComparisonData(
    val label: String,
    val currentValue: Long,
    val previousValue: Long,
    val unit: String = "",
    val lowerIsBetter: Boolean = true
) {
    val percentChange: Float
        get() = if (previousValue == 0L) {
            if (currentValue > 0) 100f else 0f
        } else {
            ((currentValue - previousValue).toFloat() / previousValue.toFloat()) * 100f
        }

    val isPositiveChange: Boolean
        get() = if (lowerIsBetter) percentChange <= 0 else percentChange >= 0
}