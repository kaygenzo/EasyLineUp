/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.utils

import androidx.annotation.StringRes
import com.telen.easylineup.R
import com.telen.easylineup.domain.model.TeamType

@StringRes
fun TeamType.titleRes(): Int = when (this) {
    TeamType.BASEBALL -> R.string.title_baseball
    TeamType.SOFTBALL -> R.string.title_softball
    TeamType.BASEBALL_5 -> R.string.title_baseball_5
    TeamType.UNKNOWN -> 0
}
