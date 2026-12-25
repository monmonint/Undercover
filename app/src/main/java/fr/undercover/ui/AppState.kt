package fr.undercover.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import fr.undercover.data.Store
import fr.undercover.data.WordPair
import fr.undercover.game.GameConfig
import fr.undercover.game.GameState
import fr.undercover.game.Rules

enum class Screen { HOME, SETUP, GAME, WORDS, ABOUT, RULES }

class AppState(val store: Store) {
    var screen by mutableStateOf(Screen.HOME)
    val names = mutableStateListOf<String>()
    /** Identifiant stable de chaque ligne de joueur (même position que [names]), pour réordonner la liste. */
    val nameIds = mutableStateListOf<Int>()
    private var nextNameId = 0
    var undercovers by mutableStateOf(1)
    var mrWhite by mutableStateOf(false)
    var undercoversManual = false
    var setupError by mutableStateOf<String?>(null)

    var game by mutableStateOf<GameState?>(null)
    var currentPair by mutableStateOf<WordPair?>(null)
    /** Scores cumulés par nom de joueur sur la soirée. */
    val scores = androidx.compose.runtime.mutableStateMapOf<String, Int>()
    var roundsPlayed by mutableStateOf(0)

    // distribution
    var wordVisible by mutableStateOf(false)
    var dealHandover by mutableStateOf(true)

    init {
        val saved = store.loadNames()
        if (saved.size >= Rules.MIN_PLAYERS) names.addAll(saved) else names.addAll(listOf("Joueur 1", "Joueur 2", "Joueur 3", "Joueur 4"))
        repeat(names.size) { nameIds.add(nextNameId++) }
        mrWhite = store.loadMrWhite()
        val u = store.loadUndercovers()
        undercovers = if (u >= 0) u else Rules.recommendedUndercovers(names.size)
    }


    fun setCount(n: Int) {
        val c = n.coerceIn(Rules.MIN_PLAYERS, Rules.MAX_PLAYERS)
        while (names.size < c) { names.add("Joueur " + (names.size + 1)); nameIds.add(nextNameId++) }
        while (names.size > c) { names.removeAt(names.size - 1); nameIds.removeAt(nameIds.size - 1) }
        if (!undercoversManual) undercovers = Rules.recommendedUndercovers(c)
        clampUndercovers()
    }

    /** Déplace le joueur [from] à la position [to] (ordre autour de la table). */
    fun movePlayer(from: Int, to: Int) {
        if (from == to || from !in names.indices || to !in names.indices) return
        val n = names.removeAt(from)
        names.add(to, n)
        val id = nameIds.removeAt(from)
        nameIds.add(to, id)
        setupError = null
    }

    fun clampUndercovers() {
        val max = Rules.maxUndercovers(names.size, mrWhite)
        if (undercovers > max) undercovers = max
        if (undercovers < 0) undercovers = 0
        if (undercovers == 0 && !mrWhite && max >= 1) undercovers = 1
    }

    fun config() = GameConfig(names.toList(), undercovers, mrWhite)

    fun startGame(): Boolean {
        clampUndercovers()
        val err = Rules.validate(config())
        if (err != null) { setupError = err; return false }
        val pair = store.drawPair()
        if (pair == null) { setupError = "Aucune paire de mots disponible. Active une liste dans « Mes mots »."; return false }
        store.saveNames(names.toList())
        store.saveSetup(undercovers, mrWhite)
        currentPair = pair
        game = Rules.newGame(config(), pair.a to pair.b)
        dealIndexReset()
        setupError = null
        screen = Screen.GAME
        return true
    }

    private fun dealIndexReset() {
        wordVisible = false
        dealHandover = true
    }

    /** Nouvelle manche avec les mêmes joueurs et réglages. */
    fun newRound(): Boolean {
        val pair = store.drawPair() ?: return false
        currentPair = pair
        game = Rules.newGame(config(), pair.a to pair.b)
        dealIndexReset()
        screen = Screen.GAME
        return true
    }

    fun recordScores(g: GameState) {
        if (g.winner == null) return
        roundsPlayed++
        for (p in g.players) {
            val pts = when (g.winner) {
                fr.undercover.game.Winner.CIVILS -> if (p.role == fr.undercover.game.Role.CIVIL) 2 else 0
                fr.undercover.game.Winner.UNDERCOVERS -> if (p.role == fr.undercover.game.Role.UNDERCOVER) 10 else 0
                fr.undercover.game.Winner.MR_WHITE -> if (p.role == fr.undercover.game.Role.MR_WHITE) 6 else 0
                null -> 0
            }
            scores[p.name] = (scores[p.name] ?: 0) + pts
        }
    }
}
