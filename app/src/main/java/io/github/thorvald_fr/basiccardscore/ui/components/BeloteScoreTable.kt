package io.github.thorvald_fr.basiccardscore.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.thorvald_fr.basiccardscore.R
import io.github.thorvald_fr.basiccardscore.ui.PlayerState
import io.github.thorvald_fr.basiccardscore.ui.RoundEntry
import io.github.thorvald_fr.basiccardscore.ui.theme.Ink
import io.github.thorvald_fr.basiccardscore.ui.theme.RoundColors

private val BELOTE_CHECKBOX_WIDTH = 40.dp

/** A Belote deal always totals 162 points between the two teams, except for a declared "capot"
 *  (252, one side sweeping every trick) — so a round score can never exceed 162 unless it's
 *  exactly 252. Empty input is always valid (a round not yet scored). */
private fun isValidBeloteRoundScore(sanitized: String): Boolean {
    if (sanitized.isEmpty()) return true
    val value = sanitized.toIntOrNull() ?: return false
    return value <= 162 || value == 252
}

/**
 * Belote's own score layout (see [io.github.thorvald_fr.basiccardscore.ui.games.GameRules.hasBeloteBonus]),
 * used instead of the generic [PlayerRow] for the one game that needs it: points in columns
 * rather than rows — one main column per team, each split into a narrow "belote" checkbox
 * sub-column and a "points" sub-column — rather than each team's rounds scrolling horizontally
 * on their own. [teamA]/[teamB] are [PlayerRow.showMembersField]'s teamsMode pair (see
 * [io.github.thorvald_fr.basiccardscore.ui.GameViewModel.applyTeamsRoster] — always exactly 2).
 */
@Composable
fun BeloteScoreTable(
    teamA: PlayerState,
    teamB: PlayerState,
    isLocked: Boolean,
    isWinnerA: Boolean,
    isWinnerB: Boolean,
    onPendingScoreChange: (PlayerState, String) -> Unit,
    onRoundScoreChange: (PlayerState, Int, String) -> Unit,
    onPendingBeloteToggle: (PlayerState) -> Unit,
    onRoundBeloteToggle: (PlayerState, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth()) {
            BeloteTeamHeader(team = teamA, isWinner = isWinnerA, isLocked = isLocked, modifier = Modifier.weight(1f))
            Spacer(modifier = Modifier.width(16.dp))
            BeloteTeamHeader(team = teamB, isWinner = isWinnerB, isLocked = isLocked, modifier = Modifier.weight(1f))
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            BeloteColumnLabels(modifier = Modifier.weight(1f))
            Spacer(modifier = Modifier.width(16.dp))
            BeloteColumnLabels(modifier = Modifier.weight(1f))
        }

        Column(modifier = Modifier.fillMaxWidth()) {
            teamA.rounds.indices.forEach { index ->
                BeloteRoundRow(
                    index = index,
                    teamA = teamA,
                    teamB = teamB,
                    enabled = !isLocked,
                    onScoreChange = onRoundScoreChange,
                    onBeloteToggle = onRoundBeloteToggle,
                )
            }
            if (!isLocked) {
                BelotePendingRow(
                    teamA = teamA,
                    teamB = teamB,
                    onScoreChange = onPendingScoreChange,
                    onBeloteToggle = onPendingBeloteToggle,
                )
            }
        }
    }
}

@Composable
private fun BeloteTeamHeader(team: PlayerState, isWinner: Boolean, isLocked: Boolean, modifier: Modifier = Modifier) {
    val nameColor = when {
        isWinner -> MaterialTheme.colorScheme.primary
        isLocked -> MaterialTheme.colorScheme.onSurfaceVariant
        else -> MaterialTheme.colorScheme.onBackground
    }
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        BasicTextField(
            value = team.name,
            onValueChange = { team.name = it },
            readOnly = isLocked,
            singleLine = true,
            textStyle = TextStyle(
                color = nameColor,
                fontSize = 18.sp,
                fontWeight = if (isWinner) FontWeight.Black else FontWeight.SemiBold,
                textAlign = TextAlign.Center,
            ),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            modifier = Modifier.fillMaxWidth(),
        )
        MembersField(player = team, isLocked = isLocked)
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
            Text(
                text = "${team.total}",
                style = MaterialTheme.typography.headlineSmall,
                color = nameColor,
            )
            Text(
                text = " " + stringResource(R.string.points_suffix),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 2.dp),
            )
        }
    }
}

@Composable
private fun BeloteColumnLabels(modifier: Modifier = Modifier) {
    Row(modifier = modifier) {
        Text(
            text = stringResource(R.string.belote_column_label),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(BELOTE_CHECKBOX_WIDTH),
        )
        Text(
            text = stringResource(R.string.score_column_label),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun BeloteRoundRow(
    index: Int,
    teamA: PlayerState,
    teamB: PlayerState,
    enabled: Boolean,
    onScoreChange: (PlayerState, Int, String) -> Unit,
    onBeloteToggle: (PlayerState, Int) -> Unit,
) {
    val color = RoundColors[index % RoundColors.size]
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 1.dp)) {
        BeloteScoreCell(
            entry = teamA.rounds[index],
            color = color,
            enabled = enabled,
            onTextChange = { onScoreChange(teamA, index, it) },
            onBeloteToggle = { onBeloteToggle(teamA, index) },
            modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(16.dp))
        BeloteScoreCell(
            entry = teamB.rounds[index],
            color = color,
            enabled = enabled,
            onTextChange = { onScoreChange(teamB, index, it) },
            onBeloteToggle = { onBeloteToggle(teamB, index) },
            modifier = Modifier.weight(1f),
        )
    }
}

/** One team's cell for an already-committed round: belote checkbox + its score, editable in
 *  place while the game is still on, same as [PlayerRow]'s round history. */
@Composable
private fun BeloteScoreCell(
    entry: RoundEntry,
    color: Color,
    enabled: Boolean,
    onTextChange: (String) -> Unit,
    onBeloteToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Checkbox(
            checked = entry.hasBelote,
            onCheckedChange = if (enabled) { _ -> onBeloteToggle() } else null,
            colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.primary),
            modifier = Modifier.width(BELOTE_CHECKBOX_WIDTH),
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(36.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(if (enabled) color else color.copy(alpha = 0.25f)),
            contentAlignment = Alignment.Center,
        ) {
            if (enabled) {
                CompositionLocalProvider(LocalContentColor provides Ink) {
                    BasicTextField(
                        value = entry.text,
                        onValueChange = {
                            val sanitized = sanitizeScoreInput(it, allowNegative = false, maxDigits = 3)
                            if (isValidBeloteRoundScore(sanitized)) onTextChange(sanitized)
                        },
                        singleLine = true,
                        textStyle = TextStyle(
                            color = Ink,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                        ),
                        cursorBrush = SolidColor(Ink),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                    )
                }
            } else {
                Text(
                    text = entry.text,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun BelotePendingRow(
    teamA: PlayerState,
    teamB: PlayerState,
    onScoreChange: (PlayerState, String) -> Unit,
    onBeloteToggle: (PlayerState) -> Unit,
) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 1.dp)) {
        BelotePendingCell(
            player = teamA,
            onTextChange = { onScoreChange(teamA, it) },
            onBeloteToggle = { onBeloteToggle(teamA) },
            modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(16.dp))
        BelotePendingCell(
            player = teamB,
            onTextChange = { onScoreChange(teamB, it) },
            onBeloteToggle = { onBeloteToggle(teamB) },
            modifier = Modifier.weight(1f),
        )
    }
}

/** One team's cell for the round still in progress — a dashed input box (same look as
 *  [RoundInputChip]) plus its belote checkbox. */
@Composable
private fun BelotePendingCell(
    player: PlayerState,
    onTextChange: (String) -> Unit,
    onBeloteToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dashColor = MaterialTheme.colorScheme.onSurfaceVariant
    val textColor = MaterialTheme.colorScheme.onBackground
    val accentColor = MaterialTheme.colorScheme.primary
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Checkbox(
            checked = player.pendingBelote,
            onCheckedChange = { onBeloteToggle() },
            colors = CheckboxDefaults.colors(checkedColor = accentColor),
            modifier = Modifier.width(BELOTE_CHECKBOX_WIDTH),
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(36.dp)
                .clip(RoundedCornerShape(8.dp))
                .drawBehind {
                    drawRoundRect(
                        color = dashColor,
                        cornerRadius = CornerRadius(8.dp.toPx()),
                        style = Stroke(width = 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f))),
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            CompositionLocalProvider(LocalContentColor provides textColor) {
                BasicTextField(
                    value = player.pendingInput,
                    onValueChange = {
                        val sanitized = sanitizeScoreInput(it, allowNegative = false, maxDigits = 3)
                        if (isValidBeloteRoundScore(sanitized)) onTextChange(sanitized)
                    },
                    singleLine = true,
                    textStyle = TextStyle(
                        color = textColor,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                    ),
                    cursorBrush = SolidColor(accentColor),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                    decorationBox = { inner ->
                        Box(contentAlignment = Alignment.Center) {
                            if (player.pendingInput.isEmpty()) {
                                Text("+", color = dashColor, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            }
                            inner()
                        }
                    },
                )
            }
        }
    }
}
