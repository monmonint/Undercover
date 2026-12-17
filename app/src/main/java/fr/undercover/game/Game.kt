package fr.undercover.game

import kotlin.random.Random

enum class Role { CIVIL, UNDERCOVER, MR_WHITE }

enum class Winner { CIVILS, UNDERCOVERS, MR_WHITE }

data class Player(
    val name: String,
    val role: Role,
    /** Mot reçu (null pour Mr. White). */
    val word: String?,
    val alive: Boolean = true,
)

enum class Phase {
    /** Distribution secrète des mots, joueur par joueur. */
    DEAL,
    /** Tour de description (chacun donne un indice), puis débat. */
    DESCRIBE,
    /** Vote pour éliminer un joueur. */
    VOTE,
    /** Égalité : les ex æquo redonnent un indice, puis on revote entre eux. */
    TIE,
    /** Révélation du rôle du joueur éliminé. */
    REVEAL,
    /** Mr. White éliminé : il tente de deviner le mot des civils. */
    MR_WHITE_GUESS,
    /** Fin de la manche. */
    END,
}

data class GameState(
    val players: List<Player>,
    val civilWord: String,
    val undercoverWord: String,
    val phase: Phase,
    val round: Int = 1,
    /** Index du joueur qui commence le tour de description. */
    val starter: Int = 0,
    /** Joueurs encore candidats lors d'un revote après égalité (vide = tous les vivants). */
    val candidates: List<Int> = emptyList(),
    /** Votes enregistrés : index du votant -> index du joueur visé. */
    val votes: Map<Int, Int> = emptyMap(),
    val eliminated: Int? = null,
    val winner: Winner? = null,
    val mrWhiteGuess: String? = null,
    /** Historique des éliminations (index). */
    val history: List<Int> = emptyList(),
    /** Distribution : joueur en cours. */
    val dealIndex: Int = 0,
)

data class GameConfig(
    val names: List<String>,
    val undercovers: Int,
    val mrWhite: Boolean,
)

object Rules {
    const val MIN_PLAYERS = 3
    const val MAX_PLAYERS = 20

    /** Nombre d'undercovers conseillé selon le nombre de joueurs. */
    fun recommendedUndercovers(players: Int): Int = when {
        players <= 6 -> 1
        players <= 9 -> 2
        else -> 3
    }

    /** Nombre maximal d'undercovers (+ Mr. White) pour que les civils restent majoritaires au départ. */
    fun maxUndercovers(players: Int, mrWhite: Boolean): Int {
        val extra = if (mrWhite) 1 else 0
        // civils > undercovers + mrWhite  =>  undercovers + extra < players - undercovers - extra
        var u = 0
        while (true) {
            val next = u + 1
            val civils = players - next - extra
            if (civils > next + extra && next >= 1) u = next else break
        }
        return maxOf(u, 0)
    }

    fun validate(config: GameConfig): String? {
        val n = config.names.size
        if (n < MIN_PLAYERS) return "Il faut au moins $MIN_PLAYERS joueurs."
        if (n > MAX_PLAYERS) return "$MAX_PLAYERS joueurs au maximum."
        if (config.names.any { it.isBlank() }) return "Tous les joueurs doivent avoir un nom."
        val dup = config.names.map { it.trim().lowercase() }.groupingBy { it }.eachCount().filter { it.value > 1 }.keys
        if (dup.isNotEmpty()) return "Deux joueurs ont le même nom : ajoute une initiale."
        if (config.undercovers < 0) return "Nombre d'undercovers invalide."
        if (config.undercovers == 0 && !config.mrWhite) return "Il faut au moins un undercover ou Mr. White."
        val max = maxUndercovers(n, config.mrWhite)
        if (config.undercovers > max) {
            return if (max == 0) "Pas assez de joueurs pour mettre un undercover" + (if (config.mrWhite) " et Mr. White" else "") + " : les civils doivent être majoritaires."
            else "Trop d'intrus : au maximum $max undercover" + (if (max > 1) "s" else "") + (if (config.mrWhite) " avec Mr. White" else "") + " pour $n joueurs (les civils doivent être majoritaires)."
        }
        return null
    }

    /** Démarre une manche : distribue les rôles et les mots. */
    fun newGame(config: GameConfig, pair: Pair<String, String>, random: Random = Random.Default): GameState {
        val err = validate(config)
        require(err == null) { err ?: "" }
        val n = config.names.size
        val idx = (0 until n).shuffled(random)
        val roles = MutableList(n) { Role.CIVIL }
        var k = 0
        repeat(config.undercovers) { roles[idx[k++]] = Role.UNDERCOVER }
        if (config.mrWhite) roles[idx[k]] = Role.MR_WHITE
        // on tire au sort quel mot de la paire va aux civils
        val swap = random.nextBoolean()
        val civil = if (swap) pair.second else pair.first
        val under = if (swap) pair.first else pair.second
        val players = config.names.mapIndexed { i, name ->
            Player(
                name = name.trim(),
                role = roles[i],
                word = when (roles[i]) {
                    Role.CIVIL -> civil
                    Role.UNDERCOVER -> under
                    Role.MR_WHITE -> null
                },
            )
        }
        // le premier à parler est un civil ou un undercover (jamais Mr. White), tiré au hasard
        val starters = players.indices.filter { players[it].role != Role.MR_WHITE }
        val starter = starters.random(random)
        return GameState(players, civil, under, Phase.DEAL, starter = starter)
    }

    fun aliveIndices(s: GameState): List<Int> = s.players.indices.filter { s.players[it].alive }

    /** Ordre de parole pour le tour de description, à partir du joueur qui commence. */
    fun speakingOrder(s: GameState): List<Int> {
        val n = s.players.size
        val alive = aliveIndices(s)
        var start = s.starter
        if (start !in alive) {
            start = (1..n).map { (s.starter + it) % n }.first { it in alive }
        }
        val order = (0 until n).map { (start + it) % n }.filter { it in alive }
        // Mr. White ne parle jamais en premier
        return if (order.size > 1 && s.players[order[0]].role == Role.MR_WHITE) order.drop(1) + order[0] else order
    }

    /** Distribution terminée : on passe au premier tour de description. */
    fun finishDeal(s: GameState): GameState = s.copy(phase = Phase.DESCRIBE)

    fun goToVote(s: GameState): GameState = s.copy(phase = Phase.VOTE, votes = emptyMap())

    /** Joueurs qui peuvent être éliminés lors du vote en cours. */
    fun voteTargets(s: GameState): List<Int> =
        if (s.candidates.isEmpty()) aliveIndices(s) else s.candidates.filter { s.players[it].alive }

    /** Comptage : joueur -> nombre de voix. */
    fun tally(votes: Map<Int, Int>): Map<Int, Int> = votes.values.groupingBy { it }.eachCount()

    /**
     * Dépouille le vote. [votes] : votant -> visé. Retourne l'état suivant :
     * révélation si un joueur est éliminé, sinon écran d'égalité.
     */
    fun resolveVote(s: GameState, votes: Map<Int, Int>): GameState {
        val counts = tally(votes)
        if (counts.isEmpty()) return s
        val max = counts.values.max()
        val top = counts.filter { it.value == max }.keys.toList()
        if (top.size > 1) {
            // en cas de nouvelle égalité entre les mêmes ex æquo, on garde la liste ; sinon on restreint
            return s.copy(phase = Phase.TIE, candidates = top.sorted(), votes = votes)
        }
        return eliminate(s.copy(votes = votes), top[0])
    }

    /** Nouvelle chance après égalité : tour d'indices entre les ex æquo, puis revote. */
    fun tieRevote(s: GameState): GameState = s.copy(phase = Phase.VOTE, votes = emptyMap())

    /** Élimine directement un joueur (choix de la table). */
    fun eliminate(s: GameState, index: Int): GameState {
        val players = s.players.mapIndexed { i, p -> if (i == index) p.copy(alive = false) else p }
        val next = s.copy(players = players, eliminated = index, candidates = emptyList(), history = s.history + index)
        if (players[index].role == Role.MR_WHITE) {
            return next.copy(phase = Phase.MR_WHITE_GUESS)
        }
        val w = checkWinner(next)
        return if (w != null) next.copy(phase = Phase.END, winner = w) else next.copy(phase = Phase.REVEAL)
    }

    /** Normalise un mot pour comparer la proposition de Mr. White (casse, accents, espaces, ponctuation, pluriel simple). */
    fun normalizeWord(w: String): String {
        val decomposed = java.text.Normalizer.normalize(w.trim().lowercase(), java.text.Normalizer.Form.NFD)
        val noAccent = decomposed.replace(Regex("\\p{Mn}+"), "")
        return noAccent.replace(Regex("[^a-z0-9]"), "")
    }

    fun guessMatches(guess: String, civilWord: String): Boolean {
        val g = normalizeWord(guess)
        val c = normalizeWord(civilWord)
        if (g.isEmpty()) return false
        if (g == c) return true
        // pluriel simple toléré
        return g.trimEnd('s') == c.trimEnd('s') && g.trimEnd('s').isNotEmpty()
    }

    /** Mr. White propose un mot. [accepted] permet à la table de valider une réponse proche (synonyme, faute). */
    fun mrWhiteGuess(s: GameState, guess: String, accepted: Boolean? = null): GameState {
        val ok = accepted ?: guessMatches(guess, s.civilWord)
        if (ok) return s.copy(phase = Phase.END, winner = Winner.MR_WHITE, mrWhiteGuess = guess)
        val next = s.copy(mrWhiteGuess = guess)
        val w = checkWinner(next)
        return if (w != null) next.copy(phase = Phase.END, winner = w) else next.copy(phase = Phase.REVEAL)
    }

    /** Après la révélation : tour suivant. */
    fun nextRound(s: GameState): GameState {
        val n = s.players.size
        val eliminated = s.eliminated
        var starter = s.starter
        if (eliminated != null) {
            // le joueur suivant (vivant) après l'éliminé commence
            starter = (1..n).map { (eliminated + it) % n }.first { s.players[it].alive }
        }
        return s.copy(phase = Phase.DESCRIBE, round = s.round + 1, starter = starter, eliminated = null, votes = emptyMap(), candidates = emptyList(), mrWhiteGuess = null)
    }

    /**
     * Conditions de victoire classiques :
     * - les civils gagnent quand tous les undercovers et Mr. White sont éliminés ;
     * - les undercovers gagnent quand le nombre d'intrus encore en jeu (undercovers + Mr. White)
     *   est supérieur ou égal au nombre de civils restants.
     */
    fun checkWinner(s: GameState): Winner? {
        val alive = s.players.filter { it.alive }
        val civils = alive.count { it.role == Role.CIVIL }
        val unders = alive.count { it.role == Role.UNDERCOVER }
        val whites = alive.count { it.role == Role.MR_WHITE }
        if (unders + whites == 0) return Winner.CIVILS
        if (unders + whites >= civils) return if (unders > 0) Winner.UNDERCOVERS else Winner.MR_WHITE
        return null
    }

    fun roleLabel(r: Role): String = when (r) {
        Role.CIVIL -> "Civil"
        Role.UNDERCOVER -> "Undercover"
        Role.MR_WHITE -> "Mr. White"
    }

    fun winnerLabel(w: Winner): String = when (w) {
        Winner.CIVILS -> "Les civils gagnent !"
        Winner.UNDERCOVERS -> "Les undercovers gagnent !"
        Winner.MR_WHITE -> "Mr. White gagne !"
    }
}
