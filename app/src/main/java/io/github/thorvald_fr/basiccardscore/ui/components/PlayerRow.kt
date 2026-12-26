package io.github.thorvald_fr.basiccardscore.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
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

/** Keeps digits and, when [allowNegative], a single leading "-" — never a sign in the middle.
 *  Internal rather than private: also used by [BeloteScoreTable], Belote's own table layout. */
internal fun sanitizeScoreInput(raw: String, allowNegative: Boolean, maxDigits: Int = Int.MAX_VALUE): String {
    val digits = raw.filter { it.isDigit() }.take(maxDigits)
    return if (allowNegative && raw.startsWith("-")) "-$digits" else digits
}

@Composable
fun PlayerRow(
    player: PlayerState,
    isWinner: Boolean,
    isLocked: Boolean,
    canRemove: Boolean,
    allowNegativeScores: Boolean,
    showMembersField: Boolean,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val nameColor = when {
        isWinner -> MaterialTheme.colorScheme.primary
        isLocked -> MaterialTheme.colorScheme.onSurfaceVariant
        else -> MaterialTheme.colorScheme.onBackground
    }
    val totalColor = nameColor

    Column(modifier = modifier.fillMaxWidth()) {
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            BasicTextField(
                value = player.name,
                onValueChange = { player.name = it },
                readOnly = isLocked,
                singleLine = true,
                textStyle = TextStyle(
                    color = nameColor,
                    fontSize = 20.sp,
                    fontWeight = if (isWinner) FontWeight.Black else FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                modifier = Modifier.fillMaxWidth(),
            )
            if (canRemove && !isLocked) {
                IconButton(
                    onClick = onRemove,
                    modifier = Modifier.align(Alignment.CenterEnd).size(32.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.remove_player),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        if (showMembersField) {
            MembersField(player = player, isLocked = isLocked)
        }
        Spacer(modifier = Modifier.padding(top = 6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "${player.total}",
                style = MaterialTheme.typography.headlineMedium,
                color = totalColor,
            )
            Text(
                text = " " + stringResource(R.string.points_suffix),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 2.dp),
            )
            Spacer(modifier = Modifier.width(12.dp))
            RoundHistoryBar(
                player = player,
                enabled = !isLocked,
                allowNegativeScores = allowNegativeScores,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/** Free-text "who's on this team" field, shown only for a teams-mode game (see
 *  [io.github.thorvald_fr.basiccardscore.ui.games.GameRules.teamsMode]) — a description like
 *  "Alice & Bob", not a structured per-player assignment. Internal rather than private: also
 *  used by [BeloteScoreTable]. */
@Composable
internal fun MembersField(player: PlayerState, isLocked: Boolean) {
    val textColor = MaterialTheme.colorScheme.onSurfaceVariant
    BasicTextField(
        value = player.members,
        onValueChange = { player.members = it },
        readOnly = isLocked,
        singleLine = true,
        textStyle = TextStyle(color = textColor, fontSize = 14.sp, textAlign = TextAlign.Center),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
        decorationBox = { inner ->
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                if (player.members.isEmpty()) {
                    Text(
                        text = stringResource(R.string.team_members_hint),
                        color = textColor.copy(alpha = 0.6f),
                        fontSize = 14.sp,
                    )
                }
                inner()
            }
        },
    )
}

@Composable
private fun RoundHistoryBar(
    player: PlayerState,
    enabled: Boolean,
    allowNegativeScores: Boolean,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    LaunchedEffect(player.rounds.size) {
        if (player.rounds.isNotEmpty()) {
            listState.animateScrollToItem(player.rounds.size)
        }
    }

    LazyRow(
        state = listState,
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        itemsIndexed(player.rounds) { index, entry ->
            RoundChip(
                entry = entry,
                color = RoundColors[index % RoundColors.size],
                enabled = enabled,
                allowNegativeScores = allowNegativeScores,
                onValueChange = { entry.text = sanitizeScoreInput(it, allowNegativeScores, maxDigits = 3) },
            )
        }
        if (enabled) {
            item {
                RoundInputChip(
                    value = player.pendingInput,
                    onValueChange = {
                        player.pendingInput = sanitizeScoreInput(it, allowNegativeScores)
                    },
                )
            }
        }
    }
}

/**
 * A past round's score. Editable in place while the game is still on (`enabled`), so a typo can
 * be fixed directly instead of leaving a wrong value baked into the total — locked once the
 * game is over, same as every other input in [PlayerRow].
 */
@Composable
private fun RoundChip(
    entry: RoundEntry,
    color: Color,
    enabled: Boolean,
    allowNegativeScores: Boolean,
    onValueChange: (String) -> Unit,
) {
    val dimmedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (enabled) color else color.copy(alpha = 0.25f)),
        contentAlignment = Alignment.Center,
    ) {
        if (enabled) {
            CompositionLocalProvider(LocalContentColor provides Ink) {
                BasicTextField(
                    value = entry.text,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        color = Ink,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                    ),
                    cursorBrush = SolidColor(Ink),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Done,
                    ),
                    modifier = Modifier.size(36.dp).padding(4.dp),
                )
            }
        } else {
            Text(
                text = entry.text,
                style = MaterialTheme.typography.labelLarge,
                color = dimmedTextColor,
            )
        }
    }
}

@Composable
private fun RoundInputChip(
    value: String,
    onValueChange: (String) -> Unit,
) {
    val dashColor = MaterialTheme.colorScheme.onSurfaceVariant
    val textColor = MaterialTheme.colorScheme.onBackground
    val accentColor = MaterialTheme.colorScheme.primary
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(RoundedCornerShape(8.dp))
            .drawBehind {
                drawRoundRect(
                    color = dashColor,
                    cornerRadius = CornerRadius(8.dp.toPx()),
                    style = Stroke(
                        width = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f)),
                    ),
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides textColor) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = TextStyle(
                    color = textColor,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                ),
                cursorBrush = SolidColor(accentColor),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done,
                ),
                modifier = Modifier.size(36.dp).padding(4.dp),
                decorationBox = { inner ->
                    Box(contentAlignment = Alignment.Center) {
                        if (value.isEmpty()) {
                            Text("+", color = dashColor, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        }
                        inner()
                    }
                },
            )
        }
    }
}
