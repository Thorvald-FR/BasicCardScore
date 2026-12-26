package io.github.thorvald_fr.basiccardscore.ui

import android.content.Intent
import android.icu.text.ListFormatter
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.thorvald_fr.basiccardscore.BuildConfig
import io.github.thorvald_fr.basiccardscore.R
import io.github.thorvald_fr.basiccardscore.ui.components.AppLogo
import io.github.thorvald_fr.basiccardscore.ui.components.SparkleOverlay
import io.github.thorvald_fr.basiccardscore.ui.components.BeloteScoreTable
import io.github.thorvald_fr.basiccardscore.ui.components.PlayerRow
import io.github.thorvald_fr.basiccardscore.ui.games.EndCondition
import io.github.thorvald_fr.basiccardscore.ui.games.WinDirection
import io.github.thorvald_fr.basiccardscore.ui.theme.CardOrange
import io.github.thorvald_fr.basiccardscore.ui.theme.CardTeal
import io.github.thorvald_fr.basiccardscore.ui.theme.CardYellow
import io.github.thorvald_fr.basiccardscore.ui.theme.Ink
import java.util.Locale

private const val LIBERAPAY_URL = "https://liberapay.com/Thorvald-FR"
private const val GITHUB_SPONSORS_URL = "https://github.com/sponsors/Thorvald-FR"

/** Locale-aware "Alice, Bob and Charlie" joining, used for the winner banner and podium ties. */
private fun joinNames(names: List<String>): String =
    ListFormatter.getInstance(Locale.getDefault()).format(names)

@Composable
fun ScoreScreen(viewModel: GameViewModel = viewModel()) {
    val winners = viewModel.winners
    val isGameOver = winners.isNotEmpty()

    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.systemBars)
                .padding(horizontal = 20.dp),
            contentPadding = PaddingValues(vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(28.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = { viewModel.openHome() }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back_to_home),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    AppLogo(compact = true)
                }
            }

            item {
                val game = viewModel.selectedGame
                val roundsPlayed = viewModel.roundsPlayed
                Column(modifier = Modifier.fillMaxWidth()) {
                    if (game != null) {
                        Text(
                            text = game.displayName,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(bottom = 8.dp),
                        )
                    }
                    if (game?.endCondition == EndCondition.FIXED_ROUNDS) {
                        // A rounds count of 0 means "as many rounds as there are players" (e.g.
                        // Papayoo, see GameRules.defaultRounds) — kept in sync automatically by
                        // GameViewModel.syncDynamicRoundsTarget, so it's locked here rather than
                        // user-editable.
                        val isDynamicRounds = game.defaultRounds == 0
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                            TargetScoreField(
                                label = stringResource(R.string.rounds_count_label),
                                viewModel = viewModel,
                                locked = isGameOver || isDynamicRounds,
                                modifier = Modifier.weight(1f),
                            )
                            RoundsPlayedIndicator(count = roundsPlayed)
                        }
                    } else {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                            TargetScoreField(
                                label = stringResource(
                                    if (game?.winDirection == WinDirection.LOWEST) {
                                        R.string.target_score_label_lowest
                                    } else {
                                        R.string.target_score_label
                                    },
                                ),
                                viewModel = viewModel,
                                locked = isGameOver,
                                modifier = Modifier.weight(1f),
                            )
                            RoundsPlayedIndicator(count = roundsPlayed)
                        }
                    }
                }
            }

            if (winners.isNotEmpty()) {
                item {
                    val bannerText = if (winners.size == 1) {
                        stringResource(R.string.winner_banner, winners.first().name)
                    } else {
                        stringResource(R.string.winner_banner_tie, joinNames(winners.map { it.name }))
                    }
                    Text(
                        text = bannerText,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            if (viewModel.selectedGame?.hasBeloteBonus == true && viewModel.players.size == 2) {
                item {
                    val teamA = viewModel.players[0]
                    val teamB = viewModel.players[1]
                    BeloteScoreTable(
                        teamA = teamA,
                        teamB = teamB,
                        isLocked = isGameOver,
                        isWinnerA = isGameOver && teamA in winners,
                        isWinnerB = isGameOver && teamB in winners,
                        onPendingScoreChange = { player, value -> viewModel.setPendingScore(player, value) },
                        onRoundScoreChange = { player, index, value -> viewModel.setRoundScore(player, index, value) },
                        onPendingBeloteToggle = { player -> viewModel.setPendingBelote(player, !player.pendingBelote) },
                        onRoundBeloteToggle = { player, index ->
                            val checked = player.rounds.getOrNull(index)?.hasBelote ?: false
                            viewModel.setRoundBelote(player, index, !checked)
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            } else {
                items(viewModel.players, key = { it.id }) { player ->
                    PlayerRow(
                        player = player,
                        isWinner = isGameOver && player in winners,
                        isLocked = isGameOver,
                        canRemove = viewModel.players.size > GameViewModel.MIN_PLAYERS,
                        allowNegativeScores = viewModel.selectedGame?.allowNegativeScores ?: false,
                        showMembersField = viewModel.selectedGame?.teamsMode == true,
                        onRemove = { viewModel.removePlayer(player) },
                    )
                }
            }

            item {
                if (isGameOver) {
                    NewGameButton(onClick = { viewModel.startNewGame() })
                } else if (viewModel.selectedGame?.teamsMode == true) {
                    // Teams are 2 fixed rows (see GameRules.teamsMode) — no "add player" button.
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                        EndRoundButton(onClick = { viewModel.endRound() })
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AddPlayerButton(
                            onClick = { viewModel.addPlayer() },
                            modifier = Modifier.weight(1f),
                        )
                        EndRoundButton(onClick = { viewModel.endRound() })
                    }
                }
            }
        }

        if (isGameOver) {
            SparkleOverlay(modifier = Modifier.fillMaxSize())
        }

        if (isGameOver && viewModel.players.size >= 3) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                PodiumCard(
                    players = viewModel.players,
                    winDirection = viewModel.selectedGame?.winDirection ?: WinDirection.HIGHEST,
                )
            }
        }
    }
}

@Composable
fun OverflowMenu(onShowLicense: () -> Unit, onShowAbout: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val context = LocalContext.current

    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(
                imageVector = Icons.Default.MoreVert,
                contentDescription = stringResource(R.string.menu_open),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.menu_about)) },
                onClick = {
                    expanded = false
                    onShowAbout()
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.menu_license)) },
                onClick = {
                    expanded = false
                    onShowLicense()
                },
            )
            if (BuildConfig.SHOW_DONATE) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.menu_support_liberapay)) },
                    onClick = {
                        expanded = false
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(LIBERAPAY_URL)))
                    },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.menu_support_github_sponsors)) },
                    onClick = {
                        expanded = false
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(GITHUB_SPONSORS_URL)))
                    },
                )
            }
        }
    }
}

@Composable
fun LicenseDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.license_dialog_close))
            }
        },
        title = { Text(stringResource(R.string.license_dialog_title)) },
        text = {
            Box(modifier = Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                Text(stringResource(R.string.license_text))
            }
        },
    )
}

/** Unofficial-tool disclaimer and trademark credits for the card games listed in the home
 *  screen's catalog (see GameCatalog) — verified per game rather than guessed; see about_text. */
@Composable
fun AboutDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.license_dialog_close))
            }
        },
        title = { Text(stringResource(R.string.about_dialog_title)) },
        text = {
            Column {
                Text(
                    text = stringResource(R.string.about_version_label, BuildConfig.VERSION_NAME),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Box(
                    modifier = Modifier
                        .padding(top = 8.dp)
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    Text(stringResource(R.string.about_text))
                }
            }
        },
    )
}

/** Floating card centered over the screen, holding the end-of-game [Podium]. */
@Composable
private fun PodiumCard(players: List<PlayerState>, winDirection: WinDirection) {
    Box(
        modifier = Modifier
            .padding(32.dp)
            .shadow(elevation = 12.dp, shape = RoundedCornerShape(20.dp))
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(24.dp),
    ) {
        Podium(players = players, winDirection = winDirection)
    }
}

/**
 * Top-3 standings by final total, shown once the game is over and there are at least 3 players.
 * Classic podium order left-to-right: 2nd, 1st, 3rd. Ranked by [winDirection] (ascending for a
 * LOWEST game) rather than always descending. Players tied on the same total share a rank —
 * grouped into the same step, names joined — rather than being split across two steps.
 */
@Composable
private fun Podium(players: List<PlayerState>, winDirection: WinDirection) {
    val sorted = when (winDirection) {
        WinDirection.HIGHEST -> players.sortedByDescending { it.total }
        WinDirection.LOWEST -> players.sortedBy { it.total }
    }
    val rankGroups = mutableListOf<List<PlayerState>>()
    for (player in sorted) {
        if (rankGroups.isNotEmpty() && rankGroups.last().first().total == player.total) {
            rankGroups[rankGroups.lastIndex] = rankGroups.last() + player
        } else {
            rankGroups.add(listOf(player))
        }
    }
    val top3 = rankGroups.take(3)

    val medalColors = listOf(
        MaterialTheme.colorScheme.primary,
        MaterialTheme.colorScheme.secondary,
        MaterialTheme.colorScheme.tertiary,
    )
    val stepHeights = listOf(84.dp, 64.dp, 52.dp)
    val displayOrder = listOf(1, 0, 2).filter { it < top3.size }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        displayOrder.forEach { rankIndex ->
            val group = top3[rankIndex]
            PodiumStep(
                rank = rankIndex + 1,
                name = joinNames(group.map { it.name }),
                score = group.first().total,
                color = medalColors[rankIndex],
                height = stepHeights[rankIndex],
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun PodiumStep(rank: Int, name: String, score: Int, color: Color, height: Dp, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = name,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                .background(color),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "$rank",
                style = MaterialTheme.typography.headlineMedium,
                color = Ink,
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "$score " + stringResource(R.string.points_suffix),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun RoundsPlayedIndicator(count: Int) {
    Column(
        horizontalAlignment = Alignment.End,
        modifier = Modifier.padding(start = 16.dp),
    ) {
        Text(
            text = stringResource(R.string.rounds_played_label),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = "$count",
            fontSize = 32.sp,
            fontWeight = FontWeight.Black,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(top = 4.dp, bottom = 6.dp),
        )
    }
}

@Composable
private fun TargetScoreField(label: String, viewModel: GameViewModel, locked: Boolean, modifier: Modifier = Modifier) {
    val accentColor = MaterialTheme.colorScheme.primary
    val dividerColor = MaterialTheme.colorScheme.outlineVariant
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Box(
            modifier = Modifier
                .padding(top = 4.dp)
                .drawBehind {
                    drawLine(
                        color = dividerColor,
                        start = Offset(0f, size.height),
                        end = Offset(size.width, size.height),
                        strokeWidth = 2.dp.toPx(),
                    )
                },
        ) {
            BasicTextField(
                value = viewModel.targetScoreInput,
                onValueChange = { viewModel.targetScoreInput = it.filter { c -> c.isDigit() }.take(4) },
                readOnly = locked,
                singleLine = true,
                textStyle = TextStyle(
                    color = accentColor,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Black,
                ),
                cursorBrush = SolidColor(accentColor),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp),
            )
        }
    }
}

@Composable
private fun AddPlayerButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(CardTeal),
            contentAlignment = Alignment.Center,
        ) {
            Icon(imageVector = Icons.Default.Add, contentDescription = null, tint = Ink)
        }
        Text(
            text = stringResource(R.string.add_player),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(start = 14.dp),
        )
    }
}

/** Commits every player's pending round input at once (see [GameViewModel.endRound]). */
@Composable
private fun EndRoundButton(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .height(40.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(CardOrange)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(R.string.end_round),
            style = MaterialTheme.typography.labelLarge,
            color = Ink,
        )
    }
}

@Composable
private fun NewGameButton(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(CardYellow)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(R.string.new_game),
            style = MaterialTheme.typography.labelLarge,
            color = Ink,
            fontSize = 16.sp,
        )
    }
}
