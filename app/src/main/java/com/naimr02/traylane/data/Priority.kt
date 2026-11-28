package com.naimr02.traylane.data

import androidx.annotation.StringRes
import com.naimr02.traylane.R

enum class Priority(
    @StringRes val labelRes: Int,
    val sortWeight: Int,
) {
    URGENT(R.string.priority_urgent, 0),
    HIGH(R.string.priority_high, 1),
    MEDIUM(R.string.priority_medium, 2),
    LOW(R.string.priority_low, 3),
}
