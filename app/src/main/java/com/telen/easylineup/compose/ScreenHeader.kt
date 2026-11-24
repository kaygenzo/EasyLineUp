/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.compose

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.telen.easylineup.R

/**
 * The mockup's own `.appbar` (icon chip + eyebrow/title column + optional trailing action
 * chips), built as ordinary screen content - every already-Compose screen still sits inside the
 * real drawer/system toolbar, which keeps doing its real job (back navigation, edit/delete
 * menu items) untouched. This header duplicates those same real actions for now, so once the
 * drawer/toolbar are eventually retired (a separate, later pass), nothing here needs to change.
 */
@Composable
fun ScreenHeader(
    icon: Int,
    onIconClick: () -> Unit,
    iconContentDescription: String?,
    eyebrow: String?,
    title: String,
    modifier: Modifier = Modifier,
    actions: (@Composable RowScope.() -> Unit)? = null
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
    ) {
        HeaderIconChip(
            icon = icon,
            contentDescription = iconContentDescription,
            onClick = onIconClick
        )
        Column(modifier = Modifier.weight(1f)) {
            if (eyebrow != null) {
                Text(
                    text = eyebrow.uppercaseLocalized(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.eyebrow
                )
            }
            // One line, shrunk to fit: a long translation would otherwise break mid-word next
            // to the header's action chips on a small screen.
            val titleStyle = MaterialTheme.typography.screenTitle
            BasicText(
                text = title,
                style = titleStyle.copy(color = MaterialTheme.colorScheme.onBackground),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                autoSize = TextAutoSize.StepBased(
                    minFontSize = SCREEN_TITLE_MIN_FONT_SIZE,
                    maxFontSize = titleStyle.fontSize
                )
            )
        }
        actions?.invoke(this)
    }
}

@DugoutPreviews
@Composable
private fun ScreenHeaderPreview() {
    DugoutTheme {
        ScreenHeader(
            icon = R.drawable.ic_arrow_left_white_24dp,
            onIconClick = {},
            iconContentDescription = "Back",
            eyebrow = "Settings",
            title = "Team details",
            actions = {
                HeaderActionIconChip(
                    icon = R.drawable.ic_edit_outline_24dp,
                    contentDescription = "Edit",
                    onClick = {}
                )
            }
        )
    }
}

/** The header's own leading icon - a 30dp neutral rounded-square chip (mockup's `appbar__icon`). */
@Composable
fun HeaderIconChip(icon: Int, contentDescription: String?, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = contentDescription,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp)
        )
    }
}

@DugoutPreviews
@Composable
private fun HeaderIconChipPreview() {
    DugoutTheme {
        HeaderIconChip(
            icon = R.drawable.ic_arrow_left_white_24dp,
            contentDescription = "Back",
            onClick = {}
        )
    }
}

/**
 * A header's trailing action icon - a larger 34dp accent-tinted chip (mockup's `appbar__action`),
 * visually distinct from the neutral leading [HeaderIconChip].
 */
@Composable
fun HeaderActionIconChip(icon: Int, contentDescription: String?, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = contentDescription,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(17.dp)
        )
    }
}

@DugoutPreviews
@Composable
private fun HeaderActionIconChipPreview() {
    DugoutTheme {
        HeaderActionIconChip(
            icon = R.drawable.ic_edit_outline_24dp,
            contentDescription = "Edit",
            onClick = {}
        )
    }
}
