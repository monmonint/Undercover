package fr.undercover

import fr.undercover.data.WordImport
import fr.undercover.game.GameConfig
import fr.undercover.game.Phase
import fr.undercover.game.Role
import fr.undercover.game.Rules
import fr.undercover.game.Winner
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class GameTest {
    private fun names(n: Int) = (1..n).map { "J" + it }

    @Test fun distribution() {
        val g = Rules.newGame(GameConfig(names(6), 1, true), "Chat" to "Tigre", Random(1))
        assertEquals(1, g.players.count { it.role == Role.UNDERCOVER })
        assertEquals(1, g.players.count { it.role == Role.MR_WHITE })
        assertEquals(4, g.players.count { it.role == Role.CIVIL })
        g.players.forEach {
            when (it.role) {
                Role.CIVIL -> assertEquals(g.civilWord, it.word)
                Role.UNDERCOVER -> assertEquals(g.undercoverWord, it.word)
                Role.MR_WHITE -> assertNull(it.word)
            }
        }
        assertNotEquals(Role.MR_WHITE, g.players[g.starter].role)
        assertNotEquals(Role.MR_WHITE, g.players[Rules.speakingOrder(g)[0]].role)
    }

    @Test fun firstSpeakerIsRandomButNeverMrWhite() {
        val n = 5
        val startsBySeat = IntArray(n)
        val games = 3000
        for (seed in 0 until games) {
            val g = Rules.newGame(GameConfig(names(n), 1, true), "Chat" to "Tigre", Random(seed))
            val first = Rules.speakingOrder(g)[0]
            assertNotEquals("Mr. White ne commence jamais", Role.MR_WHITE, g.players[g.starter].role)
            assertNotEquals("Mr. White ne commence jamais", Role.MR_WHITE, g.players[first].role)
            assertEquals(g.starter, first)
            startsBySeat[first]++
        }
        // chaque place commence parfois : le premier joueur est bien tiré au hasard
        // (une place occupée par Mr. White sur certaines manches commence moins souvent, mais pas jamais)
        startsBySeat.forEach { assertTrue("place jamais tirée : " + startsBySeat.toList(), it > 0) }
        assertTrue("tirage peu varié : " + startsBySeat.toList(), startsBySeat.count { it > games / (n * 4) } >= n - 1)
    }

    @Test fun mrWhiteIsPushedBackIfHeWouldStartALaterRound() {
        val players = listOf(
            fr.undercover.game.Player("A", Role.CIVIL, "Chat"),
            fr.undercover.game.Player("B", Role.MR_WHITE, null),
            fr.undercover.game.Player("C", Role.UNDERCOVER, "Tigre"),
            fr.undercover.game.Player("D", Role.CIVIL, "Chat"),
            fr.undercover.game.Player("E", Role.CIVIL, "Chat"),
            fr.undercover.game.Player("F", Role.CIVIL, "Chat"),
        )
        // A est éliminé : le joueur vivant suivant serait B (Mr. White), qui est repoussé en fin d'ordre
        val g = fr.undercover.game.GameState(players, "Chat", "Tigre", Phase.DESCRIBE, starter = 0)
        val e = Rules.eliminate(g, 0)
        assertEquals(Phase.REVEAL, e.phase)
        val next = Rules.nextRound(e)
        assertEquals(1, next.starter)
        assertEquals(listOf(2, 3, 4, 5, 1), Rules.speakingOrder(next))
        assertNotEquals(Role.MR_WHITE, next.players[Rules.speakingOrder(next)[0]].role)
    }

    @Test fun playerOrderFollowsSetupOrder() {
        val order = listOf("Zoé", "Amir", "Lina", "Marc", "Nina")
        val g = Rules.newGame(GameConfig(order, 1, true), "Chat" to "Tigre", Random(9))
        assertEquals(order, g.players.map { it.name })
    }

    @Test fun validation() {
        assertNotNull(Rules.validate(GameConfig(names(2), 1, false)))
        assertNotNull(Rules.validate(GameConfig(names(4), 2, false)))
        assertNull(Rules.validate(GameConfig(names(4), 1, false)))
        assertNotNull(Rules.validate(GameConfig(names(4), 1, true)))
        assertNull(Rules.validate(GameConfig(names(5), 1, true)))
        assertNull(Rules.validate(GameConfig(names(4), 0, true)))
        assertEquals(1, Rules.recommendedUndercovers(6))
        assertEquals(2, Rules.recommendedUndercovers(7))
    }

    @Test fun civilsWinWhenAllIntrudersOut() {
        var g = Rules.newGame(GameConfig(names(5), 1, false), "Chat" to "Tigre", Random(2))
        val u = g.players.indexOfFirst { it.role == Role.UNDERCOVER }
        g = Rules.eliminate(g, u)
        assertEquals(Phase.END, g.phase)
        assertEquals(Winner.CIVILS, g.winner)
    }

    @Test fun undercoversWinWhenEqualToCivils() {
        var g = Rules.newGame(GameConfig(names(5), 1, false), "Chat" to "Tigre", Random(3))
        val civils = g.players.indices.filter { g.players[it].role == Role.CIVIL }
        g = Rules.eliminate(g, civils[0])
        assertEquals(Phase.REVEAL, g.phase)
        g = Rules.nextRound(Rules.eliminate(g, civils[1]))
        // reste 2 civils + 1 undercover
        assertNull(g.winner)
        val c3 = g.players.indices.first { g.players[it].alive && g.players[it].role == Role.CIVIL }
        g = Rules.eliminate(g, c3)
        assertEquals(Winner.UNDERCOVERS, g.winner)
    }

    @Test fun mrWhiteGuess() {
        var g = Rules.newGame(GameConfig(names(5), 1, true), "Chat" to "Tigre", Random(4))
        val w = g.players.indexOfFirst { it.role == Role.MR_WHITE }
        g = Rules.eliminate(g, w)
        assertEquals(Phase.MR_WHITE_GUESS, g.phase)
        val win = Rules.mrWhiteGuess(g, g.civilWord.uppercase() + " ")
        assertEquals(Winner.MR_WHITE, win.winner)
        val lose = Rules.mrWhiteGuess(g, "Banane")
        assertNotEquals(Winner.MR_WHITE, lose.winner)
        assertEquals(Phase.REVEAL, lose.phase)
    }

    @Test fun directElimination() {
        val g = Rules.newGame(GameConfig(names(5), 1, false), "Chat" to "Tigre", Random(5))
        val v = Rules.goToVote(g)
        assertEquals(Phase.VOTE, v.phase)
        assertEquals(listOf(0, 1, 2, 3, 4), Rules.voteTargets(v))
        val civil = v.players.indexOfFirst { it.role == Role.CIVIL }
        val e = Rules.eliminate(v, civil)
        assertEquals(Phase.REVEAL, e.phase)
        assertEquals(civil, e.eliminated)
        assertFalse(e.players[civil].alive)
        assertTrue(e.candidates.isEmpty())
    }

    @Test fun tieThenDirectEliminationBetweenTied() {
        val g = Rules.newGame(GameConfig(names(5), 1, false), "Chat" to "Tigre", Random(5)).copy(phase = Phase.VOTE)
        // moins de deux joueurs : pas d'égalité
        assertEquals(Phase.VOTE, Rules.declareTie(g, listOf(1)).phase)
        val t = Rules.declareTie(g, listOf(2, 0, 2))
        assertEquals(Phase.TIE, t.phase)
        assertEquals(listOf(0, 2), t.candidates)
        val back = Rules.tieRevote(t)
        assertEquals(Phase.VOTE, back.phase)
        assertEquals(listOf(0, 2), Rules.voteTargets(back))
        // une nouvelle égalité ne peut concerner que les ex æquo
        assertEquals(Phase.VOTE, Rules.declareTie(back, listOf(0, 3)).phase)
        val e = Rules.eliminate(back, 2)
        assertEquals(2, e.eliminated)
        assertTrue(e.candidates.isEmpty())
    }

    @Test fun importFormats() {
        val r = WordImport.parse("Café ; Thé\nPlage, Piscine\nChat / Tigre\nSki\tSnowboard\n\n# commentaire\nSeul")
        assertEquals(4, r.pairs.size)
        assertEquals(1, r.errors.size)
        val j = WordImport.parse("[[\"Café\", \"Thé\"], {\"civil\": \"Plage\", \"undercover\": \"Piscine\"}]")
        assertEquals(2, j.pairs.size)
        assertEquals("Café", j.pairs[0].a)
        val j2 = WordImport.parse("{\"paires\": [{\"a\": \"Ski\", \"b\": \"Snowboard\"}]}")
        assertEquals(1, j2.pairs.size)
        val dup = WordImport.parse("Thé ; Café\nCafé ; Thé")
        assertEquals(1, dup.pairs.size)
        assertEquals("Thé ; Café\n", WordImport.exportText(listOf(dup.pairs[0])))
    }
}
