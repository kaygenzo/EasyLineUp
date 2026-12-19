/*
    Copyright (c) Karim Yarboua. 2010-2024
*/

package com.telen.easylineup.team.swap

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.telen.easylineup.R
import com.telen.easylineup.compose.DugoutAvatar
import com.telen.easylineup.compose.DugoutBottomSheet
import com.telen.easylineup.compose.DugoutPreviews
import com.telen.easylineup.compose.DugoutTheme
import com.telen.easylineup.compose.chipLabel
import com.telen.easylineup.compose.dashedBorder
import com.telen.easylineup.compose.message
import com.telen.easylineup.compose.rowSubtitle
import com.telen.easylineup.compose.rowTitle
import com.telen.easylineup.compose.sheetSubtitle
import com.telen.easylineup.compose.sheetTitle
import com.telen.easylineup.compose.uppercaseLocalized
import com.telen.easylineup.domain.model.Team
import com.telen.easylineup.domain.model.TeamType
import com.telen.easylineup.utils.titleRes

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SwapTeamSheet(
    teams: List<Team>,
    onDismiss: () -> Unit,
    onTeamClick: (Team) -> Unit,
    onCreateTeamClick: () -> Unit
) {
    // Opened whole, never half: half open, a long list left "create a team" out of sight.
    DugoutBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        SwitchTeamSheetContent(
            teams = teams,
            onTeamClick = onTeamClick,
            onCreateTeamClick = onCreateTeamClick
        )
    }
}

@DugoutPreviews
@Composable
private fun SwapTeamSheetPreview() {
    DugoutTheme {
        SwapTeamSheet(
            teams = listOf(
                Team(id = 1, name = "Riverside Hawks", type = TeamType.BASEBALL.id, main = true),
                Team(id = 2, name = "Riverside Storm", type = TeamType.SOFTBALL.id)
            ),
            onDismiss = {},
            onTeamClick = {},
            onCreateTeamClick = {}
        )
    }
}

@Composable
fun SwitchTeamSheetContent(
    teams: List<Team>,
    onTeamClick: (Team) -> Unit,
    onCreateTeamClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        Text(
            text = stringResource(R.string.switch_team_sheet_title),
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.sheetTitle
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = pluralStringResource(
                R.plurals.switch_team_sheet_subtitle,
                teams.size,
                teams.size
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.sheetSubtitle
        )

        Spacer(modifier = Modifier.height(16.dp))

        if (teams.isEmpty()) {
            Text(
                text = stringResource(R.string.team_list_empty_text),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.message,
                modifier = Modifier.padding(vertical = 12.dp)
            )
        } else {
            // Only the teams scroll, in the height the title and "create a team" leave them.
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
            ) {
                teams.forEach { team ->
                    TeamRow(team = team, onClick = { onTeamClick(team) })
                    RowDivider()
                }
            }
        }

        CreateTeamRow(onClick = onCreateTeamClick)
    }
}

@Composable
private fun RowDivider() {
    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
}

@DugoutPreviews
@Composable
private fun RowDividerPreview() {
    DugoutTheme {
        RowDivider()
    }
}

@Composable
private fun TeamRow(team: Team, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        DugoutAvatar(name = team.name, imageUri = team.image?.let(Uri::parse), size = 44.dp)

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = team.name,
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.rowTitle
            )
            val teamType = TeamType.getTypeById(team.type)
            if (teamType.titleRes() != 0) {
                Text(
                    text = stringResource(teamType.titleRes()),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.rowSubtitle
                )
            }
        }

        if (team.main) {
            CurrentPill()
        }
    }
}

@DugoutPreviews
@Composable
private fun TeamRowPreview() {
    DugoutTheme {
        TeamRow(
            team = Team(id = 1, name = "Riverside Hawks", type = TeamType.BASEBALL.id, main = true),
            onClick = {}
        )
    }
}

@Composable
private fun CurrentPill() {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = stringResource(R.string.switch_team_sheet_current).uppercaseLocalized(),
            color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.chipLabel
        )
    }
}

@DugoutPreviews
@Composable
private fun CurrentPillPreview() {
    DugoutTheme {
        CurrentPill()
    }
}

@Composable
private fun CreateTeamRow(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .dashedBorder(MaterialTheme.colorScheme.outline, 13.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_add_white_24dp),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            text = stringResource(R.string.switch_team_sheet_create_row),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.rowTitle
        )
    }
}

@DugoutPreviews
@Composable
private fun CreateTeamRowPreview() {
    DugoutTheme {
        CreateTeamRow(onClick = {})
    }
}

@DugoutPreviews
@Composable
private fun SwitchTeamSheetContentManyTeamsPreview() {
    DugoutTheme {
        SwitchTeamSheetContent(
            teams = List(12) { index ->
                Team(id = index + 1L, name = "Riverside ${index + 1}", type = TeamType.BASEBALL.id)
            },
            onTeamClick = {},
            onCreateTeamClick = {}
        )
    }
}

@DugoutPreviews
@Composable
private fun SwitchTeamSheetContentPreview() {
    DugoutTheme {
        SwitchTeamSheetContent(
            teams = listOf(
                Team(id = 1, name = "Riverside Hawks", type = TeamType.BASEBALL.id, main = true),
                Team(id = 2, name = "Riverside Storm", type = TeamType.SOFTBALL.id),
                Team(id = 3, name = "Eastside Comets", type = TeamType.BASEBALL_5.id)
            ),
            onTeamClick = {},
            onCreateTeamClick = {}
        )
    }
}
