/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.compose

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.telen.easylineup.R
import com.telen.easylineup.domain.model.DefenseStrategy
import com.telen.easylineup.domain.model.MatchType
import com.telen.easylineup.domain.model.PresetStrategies
import com.telen.easylineup.domain.model.PresetStrategy

private fun MatchType.labelRes(): Int = when (this) {
    MatchType.CLASSIC -> R.string.match_type_classic
    MatchType.SLOWPITCH -> R.string.match_type_slowpitch
    MatchType.BASEBALL_5 -> R.string.title_baseball_5
}

private fun PresetStrategy.labelRes(): Int = when (this) {
    PresetStrategy.CLASSIC -> R.string.strategy_classic
    PresetStrategy.FIVE_MAN -> R.string.strategy_five_man
}

/** A match type's name: "Classic", "Slowpitch". */
@Composable
fun MatchType.label(): String = stringResource(labelRes())

/** A strategy's name: translated for a preset, as its team named it otherwise. */
@Composable
fun DefenseStrategy.label(): String =
    preset?.let { stringResource(it.labelRes()) } ?: name.orEmpty()

/**
 * A strategy named with its match type, for a list mixing match types (a player's position
 * chart): "Classic", "Classic · 5th man", "Slowpitch". The preset classic strategy is just its
 * match type.
 */
@Composable
fun DefenseStrategy.labelWithMatchType(): String {
    val matchTypeLabel = matchType.label()
    return if (preset == PresetStrategy.CLASSIC) {
        matchTypeLabel
    } else {
        stringResource(R.string.match_type_with_strategy, matchTypeLabel, label())
    }
}

@DugoutPreviews
@Composable
private fun MatchTypeLabelPreview() {
    DugoutTheme {
        Text(text = MatchType.SLOWPITCH.label())
    }
}

@DugoutPreviews
@Composable
private fun DefenseStrategyLabelPreview() {
    DugoutTheme {
        Text(text = PresetStrategies.FIVE_MAN.label())
    }
}

@DugoutPreviews
@Composable
private fun DefenseStrategyLabelWithMatchTypePreview() {
    DugoutTheme {
        Text(text = PresetStrategies.FIVE_MAN.labelWithMatchType())
    }
}
