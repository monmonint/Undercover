package fr.undercover.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.undercover.game.GameState
import fr.undercover.game.Phase
import fr.undercover.game.Role
import fr.undercover.game.Rules
import fr.undercover.game.Winner

val CivilColor = Color(0xFF4FC3F7)
val UnderColor = Color(0xFFFF7043)
val WhiteColor = Color(0xFFE0E0E0)

fun roleColor(r: Role) = when (r) {
    Role.CIVIL -> CivilColor
    Role.UNDERCOVER -> UnderColor
    Role.MR_WHITE -> WhiteColor
}

@Composable
fun GameScreen(app: AppState, onQuit: () -> Unit) {
    val g = app.game ?: return
    var confirmQuit by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Manche en cours", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            TextButton(onClick = { confirmQuit = true }) { Text("Quitter") }
        }
        Box(Modifier.weight(1f)) {
            when (g.phase) {
                Phase.DEAL -> DealScreen(app, g)
                Phase.DESCRIBE -> DescribeScreen(app, g)
                Phase.VOTE -> VoteScreen(app, g)
                Phase.TIE -> TieScreen(app, g)
                Phase.REVEAL -> RevealScreen(app, g)
                Phase.MR_WHITE_GUESS -> MrWhiteScreen(app, g)
                Phase.END -> EndScreen(app, g)
            }
        }
    }
    if (confirmQuit) {
        AlertDialog(
            onDismissRequest = { confirmQuit = false },
            title = { Text("Quitter la manche ?") },
            text = { Text("La manche en cours sera abandonnée.") },
            confirmButton = { TextButton(onClick = { confirmQuit = false; onQuit() }) { Text("Quitter") } },
            dismissButton = { TextButton(onClick = { confirmQuit = false }) { Text("Continuer") } },
        )
    }
}

@Composable
private fun DealScreen(app: AppState, g: GameState) {
    val i = g.dealIndex
    val p = g.players[i]
    if (app.dealHandover) {
        Column(
            Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("Passe le téléphone à", style = MaterialTheme.typography.titleMedium, color = Color.Gray)
            Text(p.name, fontSize = 40.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            Spacer(Modifier.height(8.dp))
            Text("Joueur " + (i + 1) + " sur " + g.players.size, color = Color.Gray)
            Spacer(Modifier.height(32.dp))
            Text("Les autres, détournez les yeux 👀", color = Color.Gray)
            Spacer(Modifier.height(24.dp))
            Button(onClick = { app.dealHandover = false; app.wordVisible = false }, modifier = Modifier.fillMaxWidth().height(56.dp)) {
                Text("C'est moi, " + p.name, fontSize = 18.sp)
            }
        }
        return
    }
    var seen by remember(i) { mutableStateOf(false) }
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(p.name, style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(16.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(220.dp)
                .background(if (app.wordVisible) Color(0xFF263238) else Color(0xFF1E272C), RoundedCornerShape(20.dp))
                .pointerInput(i) {
                    detectTapGestures(
                        onPress = {
                            app.wordVisible = true
                            seen = true
                            try { awaitRelease() } finally { app.wordVisible = false }
                        },
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            if (app.wordVisible) {
                if (p.word == null) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Tu es Mr. White", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = WhiteColor)
                        Spacer(Modifier.height(8.dp))
                        Text("Tu n'as pas de mot.\nDevine celui des civils !", textAlign = TextAlign.Center, color = Color.LightGray)
                    }
                } else {
                    Text(p.word, fontSize = 38.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                }
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("🤫", fontSize = 40.sp)
                    Text("Maintiens ton doigt ici\npour voir ton mot", textAlign = TextAlign.Center, fontSize = 18.sp)
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Text("Ne montre ton mot à personne. Personne ne connaît son rôle.", color = Color.Gray, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.height(24.dp))
        Button(
            enabled = seen,
            onClick = {
                app.wordVisible = false
                if (i + 1 < g.players.size) {
                    app.game = g.copy(dealIndex = i + 1)
                    app.dealHandover = true
                } else {
                    app.game = Rules.finishDeal(g)
                }
            },
            modifier = Modifier.fillMaxWidth().height(56.dp),
        ) {
            Text(
                if (!seen) "Regarde d'abord ton mot"
                else if (i + 1 < g.players.size) "Cacher et passer au joueur suivant"
                else "Tout le monde a vu son mot : commencer",
                fontSize = 16.sp,
            )
        }
    }
}

@Composable
private fun PlayersAliveList(g: GameState) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        g.players.forEachIndexed { i, p ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(if (p.alive) "●" else "✕", color = if (p.alive) Color(0xFF81C784) else Color.Gray, modifier = Modifier.width(24.dp))
                Text(
                    p.name + if (!p.alive) "  (" + Rules.roleLabel(p.role) + ", éliminé)" else "",
                    color = if (p.alive) Color.Unspecified else Color.Gray,
                )
            }
        }
    }
}

@Composable
private fun DescribeScreen(app: AppState, g: GameState) {
    val order = Rules.speakingOrder(g)
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Tour " + g.round + " : les descriptions", style = MaterialTheme.typography.headlineSmall)
        Text("Chacun, dans cet ordre, donne UN seul mot (ou une courte expression) en lien avec son mot, sans le prononcer.")
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                order.forEachIndexed { k, idx ->
                    Text((k + 1).toString() + ".  " + g.players[idx].name + if (k == 0) "   ← commence" else "", fontSize = 18.sp,
                        fontWeight = if (k == 0) FontWeight.Bold else FontWeight.Normal)
                }
            }
        }
        val out = g.players.filter { !it.alive }
        if (out.isNotEmpty()) {
            Text("Éliminés : " + out.joinToString { it.name + " (" + Rules.roleLabel(it.role) + ")" }, color = Color.Gray, style = MaterialTheme.typography.bodySmall)
        }
        val alive = g.players.filter { it.alive }
        Text(
            "Encore en jeu : " + alive.size + " joueurs",
            color = Color.Gray, style = MaterialTheme.typography.bodySmall,
        )
        Spacer(Modifier.height(8.dp))
        Button(onClick = { app.game = Rules.goToVote(g) }, modifier = Modifier.fillMaxWidth().height(56.dp)) {
            Text("Passer au vote", fontSize = 18.sp)
        }
    }
}

@Composable
private fun VoteScreen(app: AppState, g: GameState) {
    val voters = Rules.aliveIndices(g)
    val targets = Rules.voteTargets(g)
    val votes = remember(g.round, g.candidates) { mutableStateMapOf<Int, Int>() }
    var tieChoice by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Vote", style = MaterialTheme.typography.headlineSmall)
        if (g.candidates.isNotEmpty()) {
            Text("Revote après égalité : seuls " + g.candidates.joinToString(", ") { g.players[it].name } + " peuvent être éliminés.", color = MaterialTheme.colorScheme.secondary)
        }
        Text("Après le débat, note le vote de chacun (facultatif), ou touche directement le joueur désigné par la table.")
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Qui vote contre qui ?", style = MaterialTheme.typography.titleSmall)
                voters.forEach { v ->
                    Column {
                        Text(g.players[v].name, fontWeight = FontWeight.SemiBold)
                        FlowChips(
                            options = targets.filter { it != v },
                            label = { g.players[it].name },
                            selected = votes[v],
                            onSelect = { if (votes[v] == it) votes.remove(v) else votes[v] = it },
                        )
                    }
                }
                val counts = Rules.tally(votes)
                if (counts.isNotEmpty()) {
                    Text(
                        "Décompte : " + counts.entries.sortedByDescending { it.value }.joinToString(", ") { g.players[it.key].name + " : " + it.value },
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }
                Button(
                    enabled = votes.isNotEmpty(),
                    onClick = { app.game = Rules.resolveVote(g, votes.toMap()) },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Valider le vote (" + votes.size + "/" + voters.size + ")") }
            }
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Ou éliminer directement :", style = MaterialTheme.typography.titleSmall)
                targets.forEach { t ->
                    OutlinedButton(onClick = { app.game = Rules.eliminate(g, t) }, modifier = Modifier.fillMaxWidth()) {
                        Text("Éliminer " + g.players[t].name)
                    }
                }
            }
        }
    }
}

@Composable
fun FlowChips(options: List<Int>, label: (Int) -> String, selected: Int?, onSelect: (Int) -> Unit) {
    androidx.compose.foundation.layout.FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        options.forEach { o ->
            androidx.compose.material3.FilterChip(
                selected = selected == o,
                onClick = { onSelect(o) },
                label = { Text(label(o)) },
            )
        }
    }
}

@Composable
private fun TieScreen(app: AppState, g: GameState) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Égalité !", style = MaterialTheme.typography.headlineSmall)
        Text("Les joueurs à égalité : " + g.candidates.joinToString(", ") { g.players[it].name } + ".")
        Text("Chacun d'eux redonne un indice pour se défendre, puis la table revote uniquement entre eux.")
        Button(onClick = { app.game = Rules.tieRevote(g) }, modifier = Modifier.fillMaxWidth().height(52.dp)) { Text("Revoter entre les ex æquo") }
        Text("Ou la table tranche elle-même :", color = Color.Gray)
        g.candidates.forEach { t ->
            OutlinedButton(onClick = { app.game = Rules.eliminate(g, t) }, modifier = Modifier.fillMaxWidth()) { Text("Éliminer " + g.players[t].name) }
        }
    }
}

@Composable
private fun RevealScreen(app: AppState, g: GameState) {
    val e = g.eliminated
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (e != null) {
            val p = g.players[e]
            Text(p.name + " est éliminé", fontSize = 28.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            Spacer(Modifier.height(16.dp))
            Text("Son rôle :", color = Color.Gray)
            Text(Rules.roleLabel(p.role), fontSize = 36.sp, fontWeight = FontWeight.Bold, color = roleColor(p.role))
            if (p.role == Role.MR_WHITE && g.mrWhiteGuess != null) {
                Spacer(Modifier.height(8.dp))
                Text("Sa proposition « " + g.mrWhiteGuess + " » n'était pas le mot des civils.", textAlign = TextAlign.Center)
            }
        }
        Spacer(Modifier.height(24.dp))
        PlayersAliveList(g)
        Spacer(Modifier.height(24.dp))
        Button(onClick = { app.game = Rules.nextRound(g) }, modifier = Modifier.fillMaxWidth().height(56.dp)) { Text("Tour suivant", fontSize = 18.sp) }
    }
}

@Composable
private fun MrWhiteScreen(app: AppState, g: GameState) {
    val e = g.eliminated ?: return
    var guess by remember { mutableStateOf("") }
    var wrong by remember { mutableStateOf<String?>(null) }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(g.players[e].name + " est éliminé…", fontSize = 26.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Text("C'était Mr. White !", fontSize = 32.sp, fontWeight = FontWeight.Bold, color = WhiteColor)
        Spacer(Modifier.height(16.dp))
        Text("Dernière chance : Mr. White peut annoncer le mot des civils. S'il le trouve, il gagne la manche.", textAlign = TextAlign.Center)
        Spacer(Modifier.height(16.dp))
        androidx.compose.material3.OutlinedTextField(
            value = guess,
            onValueChange = { guess = it; wrong = null },
            label = { Text("Proposition de Mr. White") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(12.dp))
        Button(
            enabled = guess.isNotBlank(),
            onClick = {
                if (Rules.guessMatches(guess, g.civilWord)) app.game = Rules.mrWhiteGuess(g, guess)
                else wrong = guess
            },
            modifier = Modifier.fillMaxWidth().height(52.dp),
        ) { Text("Valider la proposition") }
        wrong?.let { w ->
            Spacer(Modifier.height(12.dp))
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF3E2723))) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("« " + w + " » ne correspond pas au mot des civils. Si la réponse était proche (synonyme, faute de frappe), la table peut l'accepter.")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { app.game = Rules.mrWhiteGuess(g, w, accepted = true) }) { Text("La table accepte") }
                        Button(onClick = { app.game = Rules.mrWhiteGuess(g, w, accepted = false) }) { Text("Raté, on continue") }
                    }
                }
            }
        }
    }
}

@Composable
private fun EndScreen(app: AppState, g: GameState) {
    var scored by remember(g) { mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(g) {
        if (!scored) { app.recordScores(g); scored = true }
    }
    val w = g.winner
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Spacer(Modifier.height(8.dp))
        Text(
            if (w != null) Rules.winnerLabel(w) else "Fin de la manche",
            fontSize = 32.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
            color = when (w) { Winner.CIVILS -> CivilColor; Winner.UNDERCOVERS -> UnderColor; else -> WhiteColor },
            modifier = Modifier.fillMaxWidth(),
        )
        if (w == Winner.MR_WHITE && g.mrWhiteGuess != null) {
            Text("Mr. White a trouvé le mot des civils : « " + g.mrWhiteGuess + " ».", textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Mot des civils : " + g.civilWord, fontSize = 18.sp, color = CivilColor, fontWeight = FontWeight.Bold)
                Text("Mot des undercovers : " + g.undercoverWord, fontSize = 18.sp, color = UnderColor, fontWeight = FontWeight.Bold)
            }
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Les rôles", style = MaterialTheme.typography.titleMedium)
                g.players.forEach { p ->
                    Row {
                        Text(p.name, Modifier.weight(1f))
                        Text(Rules.roleLabel(p.role) + (p.word?.let { " · " + it } ?: ""), color = roleColor(p.role))
                        if (!p.alive) Text("  ✕", color = Color.Gray)
                    }
                }
            }
        }
        if (app.scores.isNotEmpty()) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Scores de la soirée (" + app.roundsPlayed + " manche" + (if (app.roundsPlayed > 1) "s" else "") + ")", style = MaterialTheme.typography.titleMedium)
                    app.scores.entries.sortedByDescending { it.value }.forEach { (n, s) ->
                        Row { Text(n, Modifier.weight(1f)); Text(s.toString() + " pts") }
                    }
                    Text("Civil gagnant : 2 pts · Undercover gagnant : 10 pts · Mr. White gagnant : 6 pts", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                }
            }
        }
        Button(onClick = { app.newRound() }, modifier = Modifier.fillMaxWidth().height(56.dp)) { Text("Nouvelle manche (mêmes joueurs)", fontSize = 17.sp) }
        OutlinedButton(onClick = { app.screen = Screen.SETUP }, modifier = Modifier.fillMaxWidth()) { Text("Modifier les joueurs ou les réglages") }
        TextButton(onClick = { app.screen = Screen.HOME }, modifier = Modifier.fillMaxWidth()) { Text("Retour à l'accueil") }
    }
}
