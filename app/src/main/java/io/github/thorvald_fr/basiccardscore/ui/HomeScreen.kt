package io.github.thorvald_fr.basiccardscore.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.thorvald_fr.basiccardscore.R
import io.github.thorvald_fr.basiccardscore.ui.components.AppLogo
import io.github.thorvald_fr.basiccardscore.ui.games.EndCondition
import io.github.thorvald_fr.basiccardscore.ui.games.GameCatalog
import io.github.thorvald_fr.basiccardscore.ui.games.GameCategory
import io.github.thorvald_fr.basiccardscore.ui.games.GameRules
import io.github.thorvald_fr.basiccardscore.ui.games.WinDirection

/**
 * Landing screen: game catalog grouped by category (or flat A→Z), a sort toggle, and a "Resume"
 * card when a game is already in progress. Tapping a game hands off to [ScoreScreen] (see
 * AppRoot.kt) via [GameViewModel.requestSelectGame].
 */
@Composable
fun HomeScreen(viewModel: GameViewModel) {
    var showLicense by remember { mutableStateOf(false) }
    var showAbout by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.systemBars)
                .padding(horizontal = 20.dp),
            contentPadding = PaddingValues(vertical = 16.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                ) {
                    AppLogo()
                    OverflowMenu(
                        onShowLicense = { showLicense = true },
                        onShowAbout = { showAbout = true },
                    )
                }
            }

            item {
                SortToggle(
                    sortMode = viewModel.sortMode,
                    onSortModeChange = { viewModel.sortMode = it },
                    modifier = Modifier.padding(bottom = 16.dp),
                )
            }

            val resumeGame = viewModel.selectedGame?.takeIf { viewModel.hasGameInProgress }
            if (resumeGame != null) {
                item {
                    ResumeCard(
                        game = resumeGame,
                        onClick = { viewModel.requestSelectGame(resumeGame) },
                        modifier = Modifier.padding(bottom = 16.dp),
                    )
                }
            }

            when (viewModel.sortMode) {
                SortMode.CATEGORY -> {
                    GameCatalog.categoryOrder.forEach { category ->
                        val gamesInCategory = GameCatalog.games.filter { it.category == category }
                        if (gamesInCategory.isNotEmpty()) {
                            item { CategoryHeader(category = category) }
                            items(gamesInCategory, key = { it.id }) { game ->
                                GameRow(game = game, onClick = { viewModel.requestSelectGame(game) })
                            }
                        }
                    }
                }
                SortMode.ALPHABETICAL -> {
                    items(GameCatalog.games.sortedBy { it.displayName }, key = { it.id }) { game ->
                        GameRow(game = game, onClick = { viewModel.requestSelectGame(game) })
                    }
                }
            }
        }
    }

    if (showLicense) {
        LicenseDialog(onDismiss = { showLicense = false })
    }

    if (showAbout) {
        AboutDialog(onDismiss = { showAbout = false })
    }

    viewModel.pendingGameSwitch?.let {
        SwitchGameConfirmDialog(
            onConfirm = { viewModel.confirmGameSwitch() },
            onCancel = { viewModel.cancelGameSwitch() },
        )
    }
}

@Composable
private fun SortToggle(sortMode: SortMode, onSortModeChange: (SortMode) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant),
    ) {
        SortToggleOption(
            label = stringResource(R.string.sort_by_category),
            selected = sortMode == SortMode.CATEGORY,
            onClick = { onSortModeChange(SortMode.CATEGORY) },
        )
        SortToggleOption(
            label = stringResource(R.string.sort_alphabetical),
            selected = sortMode == SortMode.ALPHABETICAL,
            onClick = { onSortModeChange(SortMode.ALPHABETICAL) },
        )
    }
}

@Composable
private fun SortToggleOption(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ResumeCard(game: GameRules, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClick = onClick)
            .padding(16.dp),
    ) {
        Text(
            text = stringResource(R.string.resume_game_banner, game.displayName),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun CategoryHeader(category: GameCategory) {
    Text(
        text = stringResource(categoryTitleRes(category)).uppercase(),
        style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 1.2.sp),
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 20.dp, bottom = 8.dp),
    )
}

private fun categoryTitleRes(category: GameCategory): Int = when (category) {
    GameCategory.SCORE_RACE -> R.string.category_score_race
    GameCategory.LOW_SCORE -> R.string.category_low_score
    GameCategory.TRICKS_AND_BIDS -> R.string.category_tricks_and_bids
    GameCategory.TEAMS -> R.string.category_teams
}

@Composable
private fun GameRow(game: GameRules, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = game.displayName,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = game.ruleSummary(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun GameRules.ruleSummary(): String = when (endCondition) {
    EndCondition.TARGET -> if (winDirection == WinDirection.HIGHEST) {
        stringResource(R.string.rule_summary_target_highest, defaultTarget)
    } else {
        stringResource(R.string.rule_summary_target_lowest, defaultTarget)
    }
    EndCondition.FIXED_ROUNDS -> if (defaultRounds > 0) {
        if (winDirection == WinDirection.HIGHEST) {
            stringResource(R.string.rule_summary_fixed_rounds_highest, defaultRounds)
        } else {
            stringResource(R.string.rule_summary_fixed_rounds_lowest, defaultRounds)
        }
    } else {
        stringResource(R.string.rule_summary_fixed_rounds_players_lowest)
    }
}

@Composable
private fun SwitchGameConfirmDialog(onConfirm: () -> Unit, onCancel: () -> Unit) {
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(stringResource(R.string.switch_game_dialog_title)) },
        text = { Text(stringResource(R.string.switch_game_dialog_message)) },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(stringResource(R.string.switch_game_dialog_confirm)) }
        },
        dismissButton = {
            TextButton(onClick = onCancel) { Text(stringResource(R.string.switch_game_dialog_cancel)) }
        },
    )
}
