/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.compose

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.telen.easylineup.R
import com.telen.easylineup.domain.model.PlayerSide

private fun PlayerSide.shortLabelRes(): Int = when (this) {
    PlayerSide.LEFT -> R.string.player_side_abbr_left
    PlayerSide.RIGHT -> R.string.player_side_abbr_right
    PlayerSide.BOTH -> R.string.player_side_abbr_both
}

/** Shared "L"/"R"/"B" abbreviation for a batting/throwing side (Roster rows, Player profile). */
@Composable
fun PlayerSide.shortLabel(): String = stringResource(shortLabelRes())

@DugoutPreviews
@Composable
private fun PlayerSideShortLabelPreview() {
    DugoutTheme {
        Text(text = PlayerSide.LEFT.shortLabel())
    }
}
