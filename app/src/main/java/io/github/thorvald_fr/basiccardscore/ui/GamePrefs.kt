package io.github.thorvald_fr.basiccardscore.ui

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first

private val Context.gamePrefsDataStore by preferencesDataStore(name = "card_score_prefs")

private object PrefsKeys {
    /** Player names, in order, joined by "\n" (names come from a single-line field, so they
     *  never contain this separator). */
    val PLAYER_NAMES = stringPreferencesKey("player_names")
    /** Current objective for the selected game: a target score or a number of rounds,
     *  depending on its EndCondition — see GameRules. */
    val TARGET_SCORE = intPreferencesKey("target_score")
    val SELECTED_GAME_ID = stringPreferencesKey("selected_game_id")
    val SORT_MODE = stringPreferencesKey("sort_mode")
    /** Whether the selected game has at least one round played — round-by-round history itself
     *  is never persisted, so this is the only way the home screen's "Resume" card can know a
     *  game is in progress after a process restart. */
    val GAME_IN_PROGRESS = booleanPreferencesKey("game_in_progress")
    /** Free-text "members" field of each player/team, in the same order as [PLAYER_NAMES] and
     *  joined the same way — empty for every non-team game, so blank entries are kept (never
     *  filtered out) to stay aligned by position with the names list. */
    val TEAM_MEMBERS = stringPreferencesKey("team_members")
}

data class SavedGameSetup(
    val playerNames: List<String>,
    val targetScore: Int,
    val selectedGameId: String?,
    val sortMode: String,
    val gameInProgress: Boolean,
    val teamMembers: List<String>,
)

/** Persists the players list, the current game objective, the home screen's sort preference,
 *  the selected game and whether it has rounds played — never the round-by-round history. */
class GamePrefsStore(private val context: Context) {

    suspend fun load(): SavedGameSetup? {
        val prefs = context.gamePrefsDataStore.data.first()
        val namesRaw = prefs[PrefsKeys.PLAYER_NAMES] ?: return null
        val names = namesRaw.split("\n").filter { it.isNotEmpty() }
        if (names.isEmpty()) return null
        val target = prefs[PrefsKeys.TARGET_SCORE] ?: 200
        val selectedGameId = prefs[PrefsKeys.SELECTED_GAME_ID]
        val sortMode = prefs[PrefsKeys.SORT_MODE] ?: SortMode.CATEGORY.name
        val gameInProgress = prefs[PrefsKeys.GAME_IN_PROGRESS] ?: false
        val membersSplit = (prefs[PrefsKeys.TEAM_MEMBERS] ?: "").split("\n")
        val teamMembers = names.indices.map { membersSplit.getOrElse(it) { "" } }
        return SavedGameSetup(names, target, selectedGameId, sortMode, gameInProgress, teamMembers)
    }

    suspend fun save(
        playerNames: List<String>,
        targetScore: Int,
        selectedGameId: String?,
        sortMode: String,
        gameInProgress: Boolean,
        teamMembers: List<String>,
    ) {
        context.gamePrefsDataStore.edit { prefs ->
            prefs[PrefsKeys.PLAYER_NAMES] = playerNames.joinToString("\n")
            prefs[PrefsKeys.TARGET_SCORE] = targetScore
            if (selectedGameId != null) {
                prefs[PrefsKeys.SELECTED_GAME_ID] = selectedGameId
            }
            prefs[PrefsKeys.SORT_MODE] = sortMode
            prefs[PrefsKeys.GAME_IN_PROGRESS] = gameInProgress
            prefs[PrefsKeys.TEAM_MEMBERS] = teamMembers.joinToString("\n")
        }
    }
}
