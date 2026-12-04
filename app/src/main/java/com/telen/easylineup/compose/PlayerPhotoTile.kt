/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.compose

import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.telen.easylineup.R
import com.telen.easylineup.utils.shirtNumberLabel

/**
 * Photo-or-dashed-silhouette tile with a corner jersey-number badge, shared by anything that
 * shows a player's identity at a glance (Roster rows, Player profile's header) - same filled
 * tile or dashed placeholder either way, so identity reads consistently wherever a player shows
 * up. The badge size is derived from [size] (0.46 is exactly 23dp/50dp, Roster's original fixed
 * ratio) so existing call sites keep their exact look when this got promoted out of RosterScreen.
 */
@Composable
fun PlayerPhotoTile(imageUri: Uri?, shirtNumber: Int, size: Dp) {
    val bitmap = rememberDugoutAvatarBitmap(imageUri, size)
    val cornerRadius = RoundedCornerShape(size * 0.29f)
    val badgeSize = size * 0.46f
    // The badge is a sibling of the clipped photo box, not a child of it, and pushed outward
    // via offset - matches the mockup's player-photo__num, which sits at bottom:-6px;right:-6px,
    // overflowing the tile rather than being cropped by its rounded corners.
    Box(modifier = Modifier.size(size)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(cornerRadius)
                .let {
                    if (bitmap == null) {
                        it.dashedBorder(
                            MaterialTheme.colorScheme.outline,
                            cornerRadius = size * 0.29f
                        )
                    } else {
                        it
                    }
                }
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            if (bitmap != null) {
                Image(
                    painter = BitmapPainter(bitmap),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(
                    painter = painterResource(R.drawable.ic_person_silhouette_24dp),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(size * 0.4f)
                )
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = size * 0.12f, y = size * 0.12f)
                // As wide as "#07" (or "#100") needs, never narrower than square.
                .height(badgeSize)
                .widthIn(min = badgeSize)
                .clip(RoundedCornerShape(badgeSize * 0.3f))
                .background(MaterialTheme.colorScheme.primary)
                .border(
                    2.dp,
                    MaterialTheme.colorScheme.background,
                    RoundedCornerShape(badgeSize * 0.3f)
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = shirtNumberLabel(shirtNumber),
                modifier = Modifier.padding(horizontal = badgeSize * 0.15f),
                color = MaterialTheme.colorScheme.onPrimary,
                style = MaterialTheme.typography.badgeNumber(badgeSize)
            )
        }
    }
}

@DugoutPreviews
@Composable
private fun PlayerPhotoTilePreview() {
    DugoutTheme {
        PlayerPhotoTile(imageUri = null, shirtNumber = 7, size = 64.dp)
    }
}
