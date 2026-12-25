package io.github.thorvald_fr.basiccardscore.ui.games

/** Which total wins once the game ends. */
enum class WinDirection { HIGHEST, LOWEST }

/**
 * How a game decides it is over. TARGET: the game ends at the end of the round in which a
 * player reaches or passes the objective. FIXED_ROUNDS: the game ends after a fixed number of
 * rounds, regardless of score.
 */
enum class EndCondition { TARGET, FIXED_ROUNDS }

/**
 * Home screen grouping for a game — independent of [WinDirection]/[EndCondition]: e.g. Skull
 * King is HIGHEST but grouped under "Tricks & bids", not under the "highest score wins" category.
 */
enum class GameCategory { SCORE_RACE, LOW_SCORE, TRICKS_AND_BIDS, TEAMS }

/**
 * Static scoring rules for one game. The app only ever records one number per player (or team)
 * per round — there is no per-game scoring logic beyond [WinDirection]/[EndCondition] (no trick
 * counting, no contract bonuses, etc.).
 */
data class GameRules(
    val id: String,
    /** Brand name, never translated — same treatment as logo_title (see Internationalisation). */
    val displayName: String,
    val category: GameCategory,
    val winDirection: WinDirection,
    val endCondition: EndCondition,
    /** Used when [endCondition] is TARGET. */
    val defaultTarget: Int = 0,
    /** Used when [endCondition] is FIXED_ROUNDS. 0 means "as many rounds as there are players"
     *  (Papayoo's default), resolved against the live player count rather than a fixed number. */
    val defaultRounds: Int = 0,
    val allowNegativeScores: Boolean = false,
    val teamsMode: Boolean = false,
    /** Entering one team's round score auto-computes the other's, so the two sum to 162 — or to
     *  252 if the entered score is itself 252 (a "capot", one side takes every trick). Only
     *  meaningful when [teamsMode] is true (Belote). */
    val autoComputeSecondScore: Boolean = false,
    /** Each round, one team may be marked as having declared "belote" (holding king + queen of
     *  trumps), worth +20 points added on top of its entered score — mutually exclusive between
     *  the two teams in the same round. Only meaningful when [teamsMode] is true (Belote). */
    val hasBeloteBonus: Boolean = false,
)

object GameCatalog {
    val games: List<GameRules> = listOf(
        GameRules(
            id = "flip7",
            displayName = "Flip 7",
            category = GameCategory.SCORE_RACE,
            winDirection = WinDirection.HIGHEST,
            endCondition = EndCondition.TARGET,
            defaultTarget = 200,
        ),
        GameRules(
            id = "uno",
            displayName = "Uno",
            category = GameCategory.SCORE_RACE,
            winDirection = WinDirection.HIGHEST,
            endCondition = EndCondition.TARGET,
            defaultTarget = 500,
        ),
        GameRules(
            id = "skyjo",
            displayName = "Skyjo",
            category = GameCategory.LOW_SCORE,
            winDirection = WinDirection.LOWEST,
            endCondition = EndCondition.TARGET,
            defaultTarget = 100,
            allowNegativeScores = true,
        ),
        GameRules(
            id = "six_qui_prend",
            displayName = "6 qui prend",
            category = GameCategory.LOW_SCORE,
            winDirection = WinDirection.LOWEST,
            endCondition = EndCondition.TARGET,
            defaultTarget = 66,
        ),
        GameRules(
            id = "papayoo",
            displayName = "Papayoo",
            category = GameCategory.LOW_SCORE,
            winDirection = WinDirection.LOWEST,
            endCondition = EndCondition.FIXED_ROUNDS,
            defaultRounds = 0,
        ),
        GameRules(
            id = "skull_king",
            displayName = "Skull King",
            category = GameCategory.TRICKS_AND_BIDS,
            winDirection = WinDirection.HIGHEST,
            endCondition = EndCondition.FIXED_ROUNDS,
            defaultRounds = 10,
            allowNegativeScores = true,
        ),
        GameRules(
            id = "belote",
            displayName = "Belote",
            category = GameCategory.TEAMS,
            winDirection = WinDirection.HIGHEST,
            endCondition = EndCondition.TARGET,
            defaultTarget = 1000,
            teamsMode = true,
            autoComputeSecondScore = true,
            hasBeloteBonus = true,
        ),
    )

    /** Display order for the "by category" sort mode on the home screen. */
    val categoryOrder: List<GameCategory> = listOf(
        GameCategory.SCORE_RACE,
        GameCategory.LOW_SCORE,
        GameCategory.TRICKS_AND_BIDS,
        GameCategory.TEAMS,
    )

    fun byId(id: String): GameRules? = games.find { it.id == id }
}

/**
 * End-of-game and winner logic, extracted out of [io.github.thorvald_fr.basiccardscore.ui.GameViewModel]
 * so it can be unit-tested with plain JUnit — no Android/Compose dependency, operates only on
 * player totals. [targetValue] is the live objective for a TARGET game or the round count for a
 * FIXED_ROUNDS game (same dual meaning as [GameViewModel]'s `targetScoreInput`/`targetScore`).
 */
object RulesEngine {
    fun isGameOver(game: GameRules, totals: List<Int>, roundsPlayed: Int, targetValue: Int): Boolean {
        if (targetValue <= 0) return false
        return when (game.endCondition) {
            EndCondition.TARGET -> totals.any { it >= targetValue }
            EndCondition.FIXED_ROUNDS -> roundsPlayed >= targetValue
        }
    }

    /**
     * Indices into [totals] of the winner(s) once the game is over — empty if it isn't. More
     * than one index on a tie for the best total: a shared win, never broken by list order.
     */
    fun winnerIndices(game: GameRules, totals: List<Int>, roundsPlayed: Int, targetValue: Int): List<Int> {
        if (totals.isEmpty()) return emptyList()
        if (!isGameOver(game, totals, roundsPlayed, targetValue)) return emptyList()
        val best = when (game.winDirection) {
            WinDirection.HIGHEST -> totals.max()
            WinDirection.LOWEST -> totals.min()
        }
        return totals.indices.filter { totals[it] == best }
    }
}
