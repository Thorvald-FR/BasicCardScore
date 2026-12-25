package io.github.thorvald_fr.basiccardscore.ui

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel

/**
 * Switches between [HomeScreen] and [ScoreScreen] from [GameViewModel.screen] — two screens
 * don't justify pulling in Navigation Compose, so this plus a [BackHandler] is the whole
 * "navigation layer".
 */
@Composable
fun CardScoreApp(viewModel: GameViewModel = viewModel()) {
    BackHandler(enabled = viewModel.screen == Screen.SCORE) {
        viewModel.openHome()
    }
    when (viewModel.screen) {
        Screen.HOME -> HomeScreen(viewModel)
        Screen.SCORE -> ScoreScreen(viewModel)
    }
}
