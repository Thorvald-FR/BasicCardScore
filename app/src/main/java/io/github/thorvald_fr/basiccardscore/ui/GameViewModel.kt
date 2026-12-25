package io.github.thorvald_fr.basiccardscore.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.thorvald_fr.basiccardscore.R
import io.github.thorvald_fr.basiccardscore.ui.games.EndCondition
import io.github.thorvald_fr.basiccardscore.ui.games.GameCatalog
import io.github.thorvald_fr.basiccardscore.ui.games.GameRules
import io.github.thorvald_fr.basiccardscore.ui.games.RulesEngine
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.launch

/** Points added to a round's score when a team declared "belote" (see [GameRules.hasBeloteBonus]). */
private const val BELOTE_BONUS = 20

/** A single round's score, editable in place (e.g. to fix a typo) via its own text state.
 *  [hasBelote] (see [GameRules.hasBeloteBonus]) adds a +20 point bonus on top of [text] — a side
 *  bonus independent of [text] itself, which is what [GameViewModel]'s complementary-score
 *  computation for Belote reads and writes. */
class RoundEntry(initial: Int, initialBelote: Boolean = false) {
    var text by mutableStateOf(initial.toString())
    var hasBelote by mutableStateOf(initialBelote)
    val value: Int get() = (text.toIntOrNull() ?: 0) + if (hasBelote) BELOTE_BONUS else 0
}

/** One player's name, running total and round-by-round history. [members] is only shown/edited
 *  for a teams-mode game (see [GameRules.teamsMode]) — a free-text description of who's on the
 *  team (e.g. "Alice & Bob"), not a structured per-player assignment. [pendingBelote] mirrors
 *  [RoundEntry.hasBelote] for the round still in progress, committed into the new entry by
 *  [GameViewModel.endRound]. */
class PlayerState(val id: Int, initialName: String) {
    var name by mutableStateOf(initialName)
    var members by mutableStateOf("")
    val rounds = mutableStateListOf<RoundEntry>()
    var pendingInput by mutableStateOf("")
    var pendingBelote by mutableStateOf(false)
    val total: Int get() = rounds.sumOf { it.value }
}

/** Which of the app's two screens is current. Plain ViewModel state rather than Navigation
 *  Compose: there are only two screens, so this plus a BackHandler (see AppRoot.kt) is enough. */
enum class Screen { HOME, SCORE }

/** Game list sort order on the home screen, persisted (see GamePrefsStore). */
enum class SortMode { CATEGORY, ALPHABETICAL }

class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsStore = GamePrefsStore(application)

    var targetScoreInput by mutableStateOf("200")

    val targetScore: Int
        get() = targetScoreInput.toIntOrNull()?.takeIf { it > 0 } ?: 0

    val players = mutableStateListOf<PlayerState>()

    var screen by mutableStateOf(Screen.HOME)
        private set

    var sortMode by mutableStateOf(SortMode.CATEGORY)

    var selectedGame by mutableStateOf<GameRules?>(null)
        private set

    /** Non-null while the "switch game?" confirmation dialog is up. */
    var pendingGameSwitch by mutableStateOf<GameRules?>(null)
        private set

    /** Set on the first [endRound] of a game, cleared by [startNewGame] — survives restarts
     *  (unlike the round history itself) so the home screen's "Resume" card can appear again. */
    private var gameInProgress by mutableStateOf(false)

    val hasGameInProgress: Boolean
        get() = selectedGame != null && gameInProgress

    private var nextId = 1

    init {
        viewModelScope.launch {
            val saved = prefsStore.load()
            if (saved != null) {
                targetScoreInput = saved.targetScore.toString()
                saved.playerNames.forEachIndexed { index, playerName ->
                    addPlayer(name = playerName)
                    players.last().members = saved.teamMembers.getOrElse(index) { "" }
                }
                selectedGame = saved.selectedGameId?.let { GameCatalog.byId(it) }
                sortMode = runCatching { SortMode.valueOf(saved.sortMode) }.getOrDefault(SortMode.CATEGORY)
                gameInProgress = saved.gameInProgress
            } else {
                addPlayer()
                addPlayer()
            }
            persistOnChange()
        }
    }

    private data class PersistSnapshot(
        val names: List<String>,
        val target: String,
        val gameId: String?,
        val sort: SortMode,
        val inProgress: Boolean,
        val members: List<String>,
    )

    /** Debounced autosave of the players list, the current objective, the selected game, the
     *  sort preference, the teams "members" text and whether that game has rounds played —
     *  never the round history. */
    @OptIn(FlowPreview::class)
    private fun persistOnChange() {
        viewModelScope.launch {
            snapshotFlow {
                PersistSnapshot(
                    names = players.map { it.name },
                    target = targetScoreInput,
                    gameId = selectedGame?.id,
                    sort = sortMode,
                    inProgress = gameInProgress,
                    members = players.map { it.members },
                )
            }
                .debounce(400)
                .collect { snapshot ->
                    val target = snapshot.target.toIntOrNull() ?: return@collect
                    prefsStore.save(
                        playerNames = snapshot.names,
                        targetScore = target,
                        selectedGameId = snapshot.gameId,
                        sortMode = snapshot.sort.name,
                        gameInProgress = snapshot.inProgress,
                        teamMembers = snapshot.members,
                    )
                }
        }
    }

    /**
     * Whether the selected game is over. TARGET games end the round in which any player
     * reaches or passes the objective, regardless of direction — a LOWEST game ends just as
     * much "on the threshold" as a HIGHEST one, only [winners] differs. FIXED_ROUNDS games end
     * once [roundsPlayed] reaches the objective, here read as a round count instead of a score.
     */
    val isGameOver: Boolean
        get() {
            val game = selectedGame ?: return false
            return RulesEngine.isGameOver(game, players.map { it.total }, roundsPlayed, targetScore)
        }

    /**
     * The game's winners once it is over: the best total for the selected game's win direction
     * among *all* players, not necessarily the one whose round crossed the TARGET threshold.
     * More than one player can come back here — a tie on the best total is a shared win, never
     * broken by list order (see CLAUDE.md). Empty while the game is still in progress. See
     * [RulesEngine] for the underlying, unit-tested logic.
     */
    val winners: List<PlayerState>
        get() {
            val game = selectedGame ?: return emptyList()
            val totals = players.map { it.total }
            val indices = RulesEngine.winnerIndices(game, totals, roundsPlayed, targetScore)
            return indices.map { players[it] }
        }

    /**
     * Number of rounds completed so far. Derived from the players' round histories (the max,
     * not e.g. the first player's, so it stays correct even if a player joined partway through
     * the game and so has fewer rounds recorded than the others) rather than a separate counter,
     * so it resets for free with [startNewGame] and never drifts from [PlayerState.rounds].
     */
    val roundsPlayed: Int
        get() = players.maxOfOrNull { it.rounds.size } ?: 0

    fun addPlayer(name: String? = null) {
        if (name == null && selectedGame?.teamsMode == true) return
        val id = nextId++
        val playerName = name ?: getApplication<Application>().getString(R.string.player_name_default, id)
        players.add(PlayerState(id, playerName))
        syncDynamicRoundsTarget()
    }

    fun removePlayer(player: PlayerState) {
        if (isGameOver) return
        if (players.size <= MIN_PLAYERS) return
        players.remove(player)
        syncDynamicRoundsTarget()
    }

    /**
     * Keeps the rounds target in sync with the live player count for a game whose round count is
     * "as many as there are players" (see [GameRules.defaultRounds] == 0, e.g. Papayoo) — called
     * whenever the roster or [roundsPlayed] changes. Never lets the target drop below rounds
     * already played, so removing a player mid-game can't retroactively end it on a target the
     * game had already passed before the removal. A no-op for every other game, whose rounds
     * target is only ever set once on selection (see [applySelectGame]) and stays user-editable.
     */
    private fun syncDynamicRoundsTarget() {
        val game = selectedGame ?: return
        if (game.endCondition == EndCondition.FIXED_ROUNDS && game.defaultRounds == 0) {
            targetScoreInput = maxOf(players.size, roundsPlayed).toString()
        }
    }

    /**
     * Commits every player's pending round input at once, ending the current round. This is the
     * only place a round gets committed — there is no longer a per-player immediate commit — so
     * [winner] is only ever evaluated right after a round ends, never mid-round: all totals
     * update together here before [winner] is next read, which is what lets several players
     * reach the target in the same round without the first one locking the rest out. A player
     * with no pending input gets a 0 for the round instead of being skipped, so every player
     * ends the round with the same number of rounds recorded.
     */
    fun endRound() {
        if (isGameOver) return
        players.forEach { player ->
            val value = player.pendingInput.trim().toIntOrNull() ?: 0
            player.rounds.add(RoundEntry(value, player.pendingBelote))
            player.pendingInput = ""
            player.pendingBelote = false
        }
        gameInProgress = true
        syncDynamicRoundsTarget()
    }

    fun startNewGame() {
        players.forEach {
            it.rounds.clear()
            it.pendingInput = ""
            it.pendingBelote = false
        }
        gameInProgress = false
        syncDynamicRoundsTarget()
    }

    /**
     * Sets [player]'s pending round score to [sanitizedValue] (already sanitized by the caller —
     * see `sanitizeScoreInput` in PlayerRow.kt). For a Belote-style game (see
     * [GameRules.autoComputeSecondScore]) this also recomputes the other team's pending score so
     * the two sum to 162 — or to 252 if [sanitizedValue] is itself 252 (a "capot": the entering
     * team takes every trick, the other scores 0) — so only one of the two ever needs to be typed.
     */
    fun setPendingScore(player: PlayerState, sanitizedValue: String) {
        player.pendingInput = sanitizedValue
        complementaryTeammate(player)?.pendingInput = complementaryValue(sanitizedValue)
    }

    /** As [setPendingScore], but for an already-committed round (in-place correction) at
     *  [roundIndex] rather than the one still in progress. */
    fun setRoundScore(player: PlayerState, roundIndex: Int, sanitizedValue: String) {
        player.rounds.getOrNull(roundIndex)?.text = sanitizedValue
        complementaryTeammate(player)?.rounds?.getOrNull(roundIndex)?.text = complementaryValue(sanitizedValue)
    }

    /** Toggles [player]'s pending "belote" bonus (see [GameRules.hasBeloteBonus]) for the round
     *  still in progress, unchecking every other player's — only one team can have it per round. */
    fun setPendingBelote(player: PlayerState, checked: Boolean) {
        player.pendingBelote = checked
        if (checked) {
            players.filter { it !== player }.forEach { it.pendingBelote = false }
        }
    }

    /** As [setPendingBelote], but for an already-committed round at [roundIndex]. */
    fun setRoundBelote(player: PlayerState, roundIndex: Int, checked: Boolean) {
        player.rounds.getOrNull(roundIndex)?.hasBelote = checked
        if (checked) {
            players.filter { it !== player }.forEach { it.rounds.getOrNull(roundIndex)?.hasBelote = false }
        }
    }

    /** The other player in a 2-entry Belote-style game (see [GameRules.autoComputeSecondScore]) —
     *  null for every other game, or if the roster isn't exactly 2 (shouldn't happen for a
     *  teamsMode game, see [applyTeamsRoster], but guards against it anyway). */
    private fun complementaryTeammate(player: PlayerState): PlayerState? {
        if (selectedGame?.autoComputeSecondScore != true || players.size != 2) return null
        return players.firstOrNull { it !== player }
    }

    /** The complementary Belote score for an entered raw trick score: the two teams' raw scores
     *  (before any belote bonus) sum to 162 normally, or to 252 if [entered] is itself 252 (a
     *  "capot"). Blank if [entered] isn't a number, clearing the other team's score too. */
    private fun complementaryValue(entered: String): String {
        val value = entered.toIntOrNull() ?: return ""
        val total = if (value == 252) 252 else 162
        return (total - value).toString()
    }

    /**
     * Selects a game from the home screen. If a different game is already in progress, this
     * only arms [pendingGameSwitch] — the caller must show a confirmation dialog and call
     * [confirmGameSwitch] or [cancelGameSwitch] — rather than switching outright, so a game
     * never gets silently reset. Re-selecting the same game (the "Resume" card) always goes
     * straight through.
     */
    fun requestSelectGame(game: GameRules) {
        val current = selectedGame
        if (current != null && current.id != game.id && hasGameInProgress) {
            pendingGameSwitch = game
        } else {
            applySelectGame(game)
        }
    }

    fun confirmGameSwitch() {
        val game = pendingGameSwitch ?: return
        startNewGame()
        applySelectGame(game)
        pendingGameSwitch = null
    }

    fun cancelGameSwitch() {
        pendingGameSwitch = null
    }

    private fun applySelectGame(game: GameRules) {
        if (selectedGame?.id != game.id) {
            targetScoreInput = when (game.endCondition) {
                EndCondition.TARGET -> game.defaultTarget
                EndCondition.FIXED_ROUNDS -> game.defaultRounds.takeIf { it > 0 } ?: players.size
            }.toString()
            if (game.teamsMode) {
                applyTeamsRoster()
            } else {
                resetDefaultPlayerNames()
            }
        }
        selectedGame = game
        screen = Screen.SCORE
    }

    /**
     * Trims the roster to exactly 2 entries when entering a teams-mode game (see
     * [GameRules.teamsMode]) — teams are 2 fixed rows, no add/remove button. A player still
     * carrying an untouched default name (see [isDefaultName]) is renamed to a default team name
     * ("Team 1"/"Team 2"); a custom name is left alone.
     */
    private fun applyTeamsRoster() {
        while (players.size > 2) {
            players.removeAt(players.lastIndex)
        }
        val context = getApplication<Application>()
        players.forEachIndexed { index, player ->
            if (isDefaultName(player, index)) {
                player.name = context.getString(R.string.team_name_default, index + 1)
            }
        }
    }

    /**
     * The inverse of [applyTeamsRoster]: entering a non-teams game renames a player still
     * carrying an untouched default team name (e.g. "Team 1", left over from a previous
     * teams-mode game — see [isDefaultName]) back to a default *player* name ("Player 1"). Names
     * are shared across every game (see [GameViewModel] persistence), so without this a player
     * would stay labelled "Team N" forever once any teams-mode game had been played, even for a
     * purely individual game. A custom name is left alone, same as [applyTeamsRoster].
     */
    private fun resetDefaultPlayerNames() {
        val context = getApplication<Application>()
        players.forEachIndexed { index, player ->
            if (isDefaultName(player, index)) {
                player.name = context.getString(R.string.player_name_default, player.id)
            }
        }
    }

    /** Whether [player]'s name is still an untouched default — either a player default
     *  ("Player <id>") or a team default ("Team <index + 1>") — rather than one the user typed
     *  in themselves. Used by [applyTeamsRoster]/[resetDefaultPlayerNames] to tell the two apart
     *  without clobbering a custom name when switching games. */
    private fun isDefaultName(player: PlayerState, index: Int): Boolean {
        val context = getApplication<Application>()
        return player.name == context.getString(R.string.player_name_default, player.id) ||
            player.name == context.getString(R.string.team_name_default, index + 1)
    }

    fun openHome() {
        screen = Screen.HOME
    }

    companion object {
        const val MIN_PLAYERS = 2
    }
}
