package io.github.thorvald_fr.basiccardscore.ui.games

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Plain JUnit tests of [RulesEngine] — no Android/Compose dependency, see its doc comment. Covers
 * end condition + winner for all 7 catalog games, ties, negative scores and teams mode.
 */
class RulesEngineTest {

    private fun game(id: String): GameRules = requireNotNull(GameCatalog.byId(id)) { "Unknown game: $id" }

    // --- TARGET + HIGHEST (Flip 7, Uno) ---

    @Test
    fun `flip7 not over before target reached`() {
        val flip7 = game("flip7")
        assertFalse(RulesEngine.isGameOver(flip7, listOf(50, 150, 199), roundsPlayed = 3, targetValue = 200))
    }

    @Test
    fun `flip7 over once a player reaches target, winner is best total not the one who crossed it`() {
        val flip7 = game("flip7")
        val totals = listOf(205, 150, 230) // player 0 crossed 200 first in list order, but player 2 has the best total
        assertTrue(RulesEngine.isGameOver(flip7, totals, roundsPlayed = 5, targetValue = 200))
        assertEquals(listOf(2), RulesEngine.winnerIndices(flip7, totals, roundsPlayed = 5, targetValue = 200))
    }

    @Test
    fun `uno tie on best total is a shared win`() {
        val uno = game("uno")
        val totals = listOf(510, 510, 300)
        assertTrue(RulesEngine.isGameOver(uno, totals, roundsPlayed = 8, targetValue = 500))
        assertEquals(listOf(0, 1), RulesEngine.winnerIndices(uno, totals, roundsPlayed = 8, targetValue = 500))
    }

    // --- TARGET + LOWEST (Skyjo, 6 qui prend) ---

    @Test
    fun `skyjo not over before target reached`() {
        val skyjo = game("skyjo")
        assertFalse(RulesEngine.isGameOver(skyjo, listOf(80, 95, 99), roundsPlayed = 4, targetValue = 100))
    }

    @Test
    fun `skyjo over once a player reaches target, winner is lowest total not the one who crossed it`() {
        val skyjo = game("skyjo")
        val totals = listOf(105, 20, 60) // player 0 crossed 100, but player 1 has the lowest (best) total
        assertTrue(RulesEngine.isGameOver(skyjo, totals, roundsPlayed = 6, targetValue = 100))
        assertEquals(listOf(1), RulesEngine.winnerIndices(skyjo, totals, roundsPlayed = 6, targetValue = 100))
    }

    @Test
    fun `skyjo allows negative totals, winner can be negative`() {
        val skyjo = game("skyjo")
        val totals = listOf(-5, 110, 40)
        assertTrue(RulesEngine.isGameOver(skyjo, totals, roundsPlayed = 7, targetValue = 100))
        assertEquals(listOf(0), RulesEngine.winnerIndices(skyjo, totals, roundsPlayed = 7, targetValue = 100))
    }

    @Test
    fun `six qui prend tie on best total is a shared win`() {
        val sixQuiPrend = game("six_qui_prend")
        val totals = listOf(66, 40, 40)
        assertTrue(RulesEngine.isGameOver(sixQuiPrend, totals, roundsPlayed = 5, targetValue = 66))
        assertEquals(listOf(1, 2), RulesEngine.winnerIndices(sixQuiPrend, totals, roundsPlayed = 5, targetValue = 66))
    }

    // --- FIXED_ROUNDS + LOWEST (Papayoo) ---

    @Test
    fun `papayoo not over before all rounds played`() {
        val papayoo = game("papayoo")
        // targetValue here stands for the resolved round count (= player count by default), not a score.
        assertFalse(RulesEngine.isGameOver(papayoo, listOf(10, 20, 15, 5), roundsPlayed = 3, targetValue = 4))
    }

    @Test
    fun `papayoo over after the fixed round count regardless of score, winner is lowest total`() {
        val papayoo = game("papayoo")
        val totals = listOf(10, 20, 15, 5)
        assertTrue(RulesEngine.isGameOver(papayoo, totals, roundsPlayed = 4, targetValue = 4))
        assertEquals(listOf(3), RulesEngine.winnerIndices(papayoo, totals, roundsPlayed = 4, targetValue = 4))
    }

    // --- FIXED_ROUNDS + HIGHEST (Skull King) ---

    @Test
    fun `skull king not over before all rounds played even if a total is very high`() {
        val skullKing = game("skull_king")
        assertFalse(RulesEngine.isGameOver(skullKing, listOf(500, -30, 10), roundsPlayed = 9, targetValue = 10))
    }

    @Test
    fun `skull king over after fixed rounds, winner is highest total even if negative`() {
        val skullKing = game("skull_king")
        val totals = listOf(-5, -20, -40)
        assertTrue(RulesEngine.isGameOver(skullKing, totals, roundsPlayed = 10, targetValue = 10))
        assertEquals(listOf(0), RulesEngine.winnerIndices(skullKing, totals, roundsPlayed = 10, targetValue = 10))
    }

    @Test
    fun `skull king tie on best total is a shared win`() {
        val skullKing = game("skull_king")
        val totals = listOf(120, 120, 80)
        assertTrue(RulesEngine.isGameOver(skullKing, totals, roundsPlayed = 10, targetValue = 10))
        assertEquals(listOf(0, 1), RulesEngine.winnerIndices(skullKing, totals, roundsPlayed = 10, targetValue = 10))
    }

    // --- TARGET + HIGHEST + teams mode (Belote) ---

    @Test
    fun `belote behaves like any TARGET+HIGHEST game regardless of teamsMode, with exactly 2 totals`() {
        val belote = game("belote")
        assertTrue(belote.teamsMode)
        val totals = listOf(1020, 640)
        assertTrue(RulesEngine.isGameOver(belote, totals, roundsPlayed = 6, targetValue = 1000))
        assertEquals(listOf(0), RulesEngine.winnerIndices(belote, totals, roundsPlayed = 6, targetValue = 1000))
    }

    @Test
    fun `belote tie between the 2 teams is a shared win`() {
        val belote = game("belote")
        val totals = listOf(1010, 1010)
        assertEquals(listOf(0, 1), RulesEngine.winnerIndices(belote, totals, roundsPlayed = 6, targetValue = 1000))
    }

    // --- Cross-cutting edge cases ---

    @Test
    fun `no target set (targetValue 0 or less) never ends a TARGET game`() {
        val flip7 = game("flip7")
        assertFalse(RulesEngine.isGameOver(flip7, listOf(999), roundsPlayed = 1, targetValue = 0))
        assertFalse(RulesEngine.isGameOver(flip7, listOf(999), roundsPlayed = 1, targetValue = -5))
    }

    @Test
    fun `winnerIndices is empty while the game is still in progress`() {
        val flip7 = game("flip7")
        val totals = listOf(100, 150)
        assertEquals(emptyList<Int>(), RulesEngine.winnerIndices(flip7, totals, roundsPlayed = 2, targetValue = 200))
    }

    @Test
    fun `winnerIndices is empty with no players`() {
        val flip7 = game("flip7")
        assertEquals(emptyList<Int>(), RulesEngine.winnerIndices(flip7, emptyList(), roundsPlayed = 0, targetValue = 200))
    }
}
