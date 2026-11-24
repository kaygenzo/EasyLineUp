/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.compose

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.telen.easylineup.R
import com.telen.easylineup.navigation.Routes

/**
 * The 4 top-level destinations the mockup's own `.bottomnav` component switches between,
 * replacing the retired drawer's tab-switching role. `route` matches the one
 * [com.telen.easylineup.navigation.AppNavHost] registers for each of them.
 */
enum class BottomNavTab(
    @StringRes val labelRes: Int,
    @DrawableRes val iconRes: Int,
    val route: Routes
) {
    HOME(R.string.title_last_lineup, R.drawable.ic_dashboard_black_24dp, Routes.Dashboard),
    ROSTER(R.string.title_team, R.drawable.ic_team, Routes.Roster),
    LINEUPS(R.string.title_lineups, R.drawable.ic_list_black_24dp, Routes.Tournaments),
    SETTINGS(R.string.title_settings, R.drawable.ic_settings_black_24dp, Routes.Settings)
}

@Composable
fun DugoutBottomNav(selected: BottomNavTab?, onSelect: (BottomNavTab) -> Unit) {
    val outlineColor = MaterialTheme.colorScheme.outline
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .drawBehind {
                drawLine(
                    color = outlineColor,
                    start = Offset(0f, 0f),
                    end = Offset(size.width, 0f),
                    strokeWidth = 1.dp.toPx()
                )
            }
            .padding(top = 10.dp, bottom = 16.dp, start = 8.dp, end = 8.dp),
        horizontalArrangement = Arrangement.SpaceAround
    ) {
        BottomNavTab.entries.forEach { tab ->
            NavTabItem(tab = tab, active = tab == selected, onSelect = onSelect)
        }
    }
}

/**
 * [DugoutBottomNav]'s tabs as a rail along the left edge, for a screen wider than tall: the
 * bottom bar took height, which a landscape phone has little of, where the rail takes width.
 */
@Composable
fun DugoutNavRail(selected: BottomNavTab?, onSelect: (BottomNavTab) -> Unit) {
    val outlineColor = MaterialTheme.colorScheme.outline
    Column(
        modifier = Modifier
            .fillMaxHeight()
            .background(MaterialTheme.colorScheme.surface)
            .drawBehind {
                drawLine(
                    color = outlineColor,
                    start = Offset(size.width, 0f),
                    end = Offset(size.width, size.height),
                    strokeWidth = 1.dp.toPx()
                )
            }
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 6.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        BottomNavTab.entries.forEach { tab ->
            NavTabItem(tab = tab, active = tab == selected, onSelect = onSelect)
        }
    }
}

/** One tab of [DugoutBottomNav] or [DugoutNavRail]: its icon over its label. */
@Composable
private fun NavTabItem(tab: BottomNavTab, active: Boolean, onSelect: (BottomNavTab) -> Unit) {
    val tint = if (active) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clickable { onSelect(tab) }
            .padding(4.dp)
    ) {
        Icon(
            painter = painterResource(tab.iconRes),
            contentDescription = stringResource(tab.labelRes),
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = stringResource(tab.labelRes).uppercaseLocalized(),
            style = MaterialTheme.typography.tabLabel,
            color = tint
        )
    }
}

@DugoutPreviews
@Composable
private fun DugoutBottomNavPreview() {
    DugoutTheme {
        DugoutBottomNav(selected = BottomNavTab.HOME, onSelect = {})
    }
}

@DugoutPreviews
@Composable
private fun DugoutNavRailPreview() {
    DugoutTheme {
        DugoutNavRail(selected = BottomNavTab.ROSTER, onSelect = {})
    }
}

@DugoutPreviews
@Composable
private fun NavTabItemPreview() {
    DugoutTheme {
        NavTabItem(tab = BottomNavTab.HOME, active = true, onSelect = {})
    }
}
