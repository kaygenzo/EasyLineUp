/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.compose

import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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

/**
 * Photo-or-dashed-placeholder picker with an overflowing add/delete corner badge, shared by any
 * form that lets a user attach a photo (Team form, Player form) - same dashed-empty-state and
 * sibling-offset-badge language as everything else in this system, just a different corner
 * radius and placeholder glyph per caller ([cornerRadius] = size/2 gives Player form's circle,
 * Team form keeps its own rounded-square ratio). The badge has its own tap target
 * ([onRemoveClick]), separate from tapping the photo itself ([onClick], which always (re)opens
 * the picker) - clearing the photo is a real, distinct action, not just a relabeled "pick again".
 */
@Composable
fun AvatarPicker(
    imageUri: Uri?,
    onClick: () -> Unit,
    onRemoveClick: () -> Unit,
    size: Dp,
    cornerRadius: Dp,
    placeholderIcon: Int,
    modifier: Modifier = Modifier
) {
    val bitmap = rememberDugoutAvatarBitmap(imageUri, size)
    // The badge is a sibling of the clipped photo content, not a child of it, and pushed
    // outward via offset - matches the mockup's avatar-picker__badge, which sits at
    // right:-6px;bottom:-6px, overflowing the tile rather than being cropped by its own
    // rounded corners.
    Box(modifier = modifier.size(size)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(cornerRadius))
                .let {
                    if (bitmap == null) {
                        it.dashedBorder(MaterialTheme.colorScheme.outline, cornerRadius)
                    } else {
                        it
                    }
                }
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .clickable(onClick = onClick),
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
                    painter = painterResource(placeholderIcon),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(size * 0.33f)
                )
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = 8.dp, y = 8.dp)
                .size(34.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(MaterialTheme.colorScheme.primary)
                .border(2.dp, MaterialTheme.colorScheme.background, RoundedCornerShape(11.dp))
                .clickable(onClick = if (bitmap != null) onRemoveClick else onClick),
            contentAlignment = Alignment.Center
        ) {
            val badgeIcon = if (bitmap != null) {
                R.drawable.ic_delete_white_24dp
            } else {
                R.drawable.ic_add_white_24dp
            }
            Icon(
                painter = painterResource(badgeIcon),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(17.dp)
            )
        }
    }
}

@DugoutPreviews
@Composable
private fun AvatarPickerPreview() {
    DugoutTheme {
        AvatarPicker(
            imageUri = null,
            onClick = {},
            onRemoveClick = {},
            size = 84.dp,
            cornerRadius = 16.dp,
            placeholderIcon = R.drawable.ic_person_silhouette_24dp
        )
    }
}
