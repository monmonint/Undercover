package fr.undercover.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.zIndex
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.undercover.data.WordImport
import fr.undercover.data.WordPair
import fr.undercover.game.Rules
import fr.undercover.update.Updater

@Composable
fun HomeScreen(app: AppState, um: UpdateManager) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(24.dp))
        Text("🕵️", fontSize = 64.sp)
        Text("Undercover", fontSize = 44.sp, fontWeight = FontWeight.Bold)
        Text("Le jeu de mots à rôles cachés, sur un seul téléphone qu'on se passe.", textAlign = TextAlign.Center, color = Color.Gray)
        Spacer(Modifier.height(16.dp))
        Button(onClick = { app.screen = Screen.SETUP }, modifier = Modifier.fillMaxWidth().height(60.dp)) { Text("Nouvelle partie", fontSize = 20.sp) }
        OutlinedButton(onClick = { app.screen = Screen.WORDS }, modifier = Modifier.fillMaxWidth().height(52.dp)) { Text("Mes mots / Importer des mots") }
        OutlinedButton(onClick = { app.screen = Screen.RULES }, modifier = Modifier.fillMaxWidth().height(52.dp)) { Text("Règles du jeu") }
        OutlinedButton(onClick = { app.screen = Screen.ABOUT }, modifier = Modifier.fillMaxWidth().height(52.dp)) { Text("À propos et mises à jour") }
        Spacer(Modifier.height(8.dp))
        Text(app.store.poolSize().toString() + " paires de mots disponibles · version " + um.currentVersion, color = Color.Gray, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
fun SetupScreen(app: AppState) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { app.screen = Screen.HOME }) { Text("‹ Retour") }
            Text("Préparer la partie", style = MaterialTheme.typography.titleLarge)
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Joueurs : " + app.names.size, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                    OutlinedButton(onClick = { app.setCount(app.names.size - 1) }, enabled = app.names.size > Rules.MIN_PLAYERS) { Text("−", fontSize = 20.sp) }
                    Spacer(Modifier.width(8.dp))
                    OutlinedButton(onClick = { app.setCount(app.names.size + 1) }, enabled = app.names.size < Rules.MAX_PLAYERS) { Text("+", fontSize = 20.sp) }
                }
                app.names.indices.toList().forEach { i ->
                    key(app.nameIds[i]) {
                        PlayerOrderRow(app, i)
                    }
                }
                Text(
                    "Les joueurs sont dans l'ordre où vous êtes assis. Pour changer l'ordre : flèches ▲ ▼, ou maintiens la poignée ≡ et fais glisser.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.Gray,
                )
            }
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val max = Rules.maxUndercovers(app.names.size, app.mrWhite)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Undercovers : " + app.undercovers, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, color = UnderColor)
                    OutlinedButton(onClick = { app.undercoversManual = true; app.undercovers = (app.undercovers - 1).coerceAtLeast(0); app.setupError = null }, enabled = app.undercovers > 0) { Text("−", fontSize = 20.sp) }
                    Spacer(Modifier.width(8.dp))
                    OutlinedButton(onClick = { app.undercoversManual = true; app.undercovers += 1; app.setupError = null }, enabled = app.undercovers < max) { Text("+", fontSize = 20.sp) }
                }
                Text("Conseil : 1 undercover jusqu'à 6 joueurs, 2 de 7 à 9, 3 ensuite. Maximum ici : " + max + ".", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                HorizontalDivider()
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Mr. White", style = MaterialTheme.typography.titleMedium)
                        Text("Ne reçoit aucun mot. S'il est éliminé, il peut gagner en devinant le mot des civils.", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                    }
                    Switch(checked = app.mrWhite, onCheckedChange = { app.mrWhite = it; app.clampUndercovers(); app.setupError = null })
                }
            }
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Mots utilisés", style = MaterialTheme.typography.titleSmall)
                Text(app.store.poolSize().toString() + " paires · " + app.store.loadCustom().size + " paires perso", color = Color.Gray)
                TextButton(onClick = { app.screen = Screen.WORDS }) { Text("Choisir ou importer des mots") }
            }
        }
        app.setupError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        Button(onClick = { app.startGame() }, modifier = Modifier.fillMaxWidth().height(60.dp)) { Text("Distribuer les mots", fontSize = 20.sp) }
    }
}


/**
 * Une ligne de joueur sur l'écran de préparation : poignée ≡ (maintenir puis glisser pour déplacer), nom, flèches ▲ ▼.
 * Le glissement se fait sur la poignée uniquement, pour ne pas gêner le défilement de la page ni la saisie du nom.
 */
@Composable
private fun PlayerOrderRow(app: AppState, i: Int) {
    val id = app.nameIds[i]
    val density = LocalDensity.current
    val spacingPx = with(density) { 8.dp.toPx() }
    var rowHeightPx by remember { mutableStateOf(0) }
    var dragOffset by remember { mutableStateOf(0f) }
    var dragging by remember { mutableStateOf(false) }
    val currentIndex by rememberUpdatedState(i)

    Row(
        Modifier
            .fillMaxWidth()
            .onSizeChanged { rowHeightPx = it.height }
            .zIndex(if (dragging) 1f else 0f)
            .graphicsLayer { translationY = if (dragging) dragOffset else 0f },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .width(44.dp)
                .height(56.dp)
                .pointerInput(id) {
                    detectDragGesturesAfterLongPress(
                        onDragStart = { dragging = true; dragOffset = 0f },
                        onDragEnd = { dragging = false; dragOffset = 0f },
                        onDragCancel = { dragging = false; dragOffset = 0f },
                        onDrag = { change, amount ->
                            change.consume()
                            dragOffset += amount.y
                            val step = rowHeightPx + spacingPx
                            if (step > 0f) {
                                var idx = currentIndex
                                while (dragOffset > step / 2f && idx < app.names.size - 1) {
                                    app.movePlayer(idx, idx + 1)
                                    idx++
                                    dragOffset -= step
                                }
                                while (dragOffset < -step / 2f && idx > 0) {
                                    app.movePlayer(idx, idx - 1)
                                    idx--
                                    dragOffset += step
                                }
                            }
                        },
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            Text("≡", fontSize = 28.sp, color = if (dragging) MaterialTheme.colorScheme.primary else Color.Gray)
        }
        OutlinedTextField(
            value = app.names[i],
            onValueChange = { v ->
                val idx = app.nameIds.indexOf(id)
                if (idx >= 0) { app.names[idx] = v; app.setupError = null }
            },
            label = { Text("Joueur " + (i + 1)) },
            singleLine = true,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = { val idx = app.nameIds.indexOf(id); app.movePlayer(idx, idx - 1) }, enabled = i > 0) {
            Text("▲", fontSize = 20.sp, color = if (i > 0) MaterialTheme.colorScheme.primary else Color.LightGray)
        }
        IconButton(onClick = { val idx = app.nameIds.indexOf(id); app.movePlayer(idx, idx + 1) }, enabled = i < app.names.size - 1) {
            Text("▼", fontSize = 20.sp, color = if (i < app.names.size - 1) MaterialTheme.colorScheme.primary else Color.LightGray)
        }
    }
}

@Composable
fun WordsScreen(app: AppState) {
    val ctx = LocalContext.current
    var custom by remember { mutableStateOf(app.store.loadCustom()) }
    var useBuiltIn by remember { mutableStateOf(app.store.useBuiltIn) }
    var useCustom by remember { mutableStateOf(app.store.useCustom) }
    var pasteOpen by remember { mutableStateOf(false) }
    var pasteText by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }
    var showBuiltIn by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }
    var manualA by remember { mutableStateOf("") }
    var manualB by remember { mutableStateOf("") }

    fun importText(text: String, origin: String) {
        val r = WordImport.parse(text)
        val added = app.store.addCustom(r.pairs)
        custom = app.store.loadCustom()
        val sb = StringBuilder()
        sb.append(added).append(if (added > 1) " paires importées" else " paire importée").append(" depuis ").append(origin).append(".")
        val already = r.pairs.size - added + r.duplicates
        if (already > 0) sb.append(" ").append(already).append(" déjà présente(s), ignorée(s).")
        if (r.errors.isNotEmpty()) {
            sb.append("\n").append(r.errors.size).append(" ligne(s) ignorée(s) :\n")
            sb.append(r.errors.take(5).joinToString("\n"))
            if (r.errors.size > 5) sb.append("\n…")
        }
        if (r.pairs.isEmpty() && r.errors.isEmpty()) sb.append("\nAucune paire trouvée.")
        message = sb.toString()
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            try {
                val bytes = ctx.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: ByteArray(0)
                var text = String(bytes, Charsets.UTF_8)
                if (text.contains('\uFFFD')) text = String(bytes, charset("windows-1252"))
                val name = uri.lastPathSegment?.substringAfterLast('/') ?: "le fichier"
                importText(text, name)
            } catch (e: Exception) {
                message = "Impossible de lire le fichier : " + (e.message ?: "erreur inconnue")
            }
        }
    }
    val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri: Uri? ->
        if (uri != null) {
            try {
                ctx.contentResolver.openOutputStream(uri)?.use { it.write(WordImport.exportText(custom).toByteArray(Charsets.UTF_8)) }
                message = custom.size.toString() + " paires perso exportées."
            } catch (e: Exception) {
                message = "Export impossible : " + (e.message ?: "erreur inconnue")
            }
        }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { app.screen = Screen.HOME }) { Text("‹ Retour") }
            Text("Mes mots", style = MaterialTheme.typography.titleLarge)
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Listes utilisées en partie", style = MaterialTheme.typography.titleSmall)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = useBuiltIn, onCheckedChange = {
                        useBuiltIn = it; app.store.useBuiltIn = it
                        if (!it && !useCustom) { useCustom = true; app.store.useCustom = true }
                    })
                    Text("Paires intégrées (" + app.store.builtIn.size + ")")
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = useCustom, onCheckedChange = {
                        useCustom = it; app.store.useCustom = it
                        if (!it && !useBuiltIn) { useBuiltIn = true; app.store.useBuiltIn = true }
                    })
                    Text("Mes paires perso (" + custom.size + ")")
                }
            }
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Importer des mots", style = MaterialTheme.typography.titleSmall)
                Text(
                    "Format : une paire par ligne, les deux mots séparés par un point-virgule (ou une virgule, une tabulation, « / »).\n" +
                        "Exemple :\nCafé ; Thé\nPlage ; Piscine\n\n" +
                        "Les fichiers JSON sont aussi acceptés, par exemple :\n[[\"Café\", \"Thé\"], [\"Plage\", \"Piscine\"]]\n" +
                        "ou [{\"civil\": \"Café\", \"undercover\": \"Thé\"}]",
                    style = MaterialTheme.typography.bodySmall, color = Color.LightGray,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { picker.launch(arrayOf("*/*")) }) { Text("Importer un fichier") }
                    OutlinedButton(onClick = { pasteOpen = true }) { Text("Coller du texte") }
                }
                OutlinedButton(enabled = custom.isNotEmpty(), onClick = { exporter.launch("undercover-mes-mots.txt") }) { Text("Exporter mes paires perso") }
            }
        }
        message?.let {
            Card(Modifier.fillMaxWidth()) { Text(it, Modifier.padding(12.dp), color = MaterialTheme.colorScheme.secondary) }
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Ajouter une paire", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = manualA, onValueChange = { manualA = it }, label = { Text("Mot 1") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = manualB, onValueChange = { manualB = it }, label = { Text("Mot 2") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Button(
                    enabled = manualA.isNotBlank() && manualB.isNotBlank() && !manualA.trim().equals(manualB.trim(), true),
                    onClick = {
                        val added = app.store.addCustom(listOf(WordPair(manualA.trim(), manualB.trim())))
                        custom = app.store.loadCustom()
                        message = if (added == 1) "Paire ajoutée." else "Cette paire existe déjà."
                        manualA = ""; manualB = ""
                    },
                ) { Text("Ajouter") }
            }
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Mes paires perso (" + custom.size + ")", Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                    if (custom.isNotEmpty()) TextButton(onClick = { confirmClear = true }) { Text("Tout supprimer") }
                }
                if (custom.isEmpty()) Text("Aucune paire perso pour l'instant.", color = Color.Gray)
                custom.forEachIndexed { i, p ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(p.a + "  /  " + p.b, Modifier.weight(1f))
                        IconButton(onClick = {
                            val l = custom.toMutableList(); l.removeAt(i); app.store.saveCustom(l); custom = l
                        }) { Text("🗑") }
                    }
                }
            }
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = { showBuiltIn = !showBuiltIn }) {
                    Text((if (showBuiltIn) "Masquer" else "Voir") + " les " + app.store.builtIn.size + " paires intégrées")
                }
                if (showBuiltIn) app.store.builtIn.forEach { p -> Text(p.a + "  /  " + p.b, style = MaterialTheme.typography.bodySmall) }
            }
        }
    }

    if (pasteOpen) {
        AlertDialog(
            onDismissRequest = { pasteOpen = false },
            title = { Text("Coller des paires") },
            text = {
                Column {
                    Text("Une paire par ligne, par exemple :\nCafé ; Thé", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        value = pasteText, onValueChange = { pasteText = it },
                        modifier = Modifier.fillMaxWidth().height(220.dp),
                        placeholder = { Text("Café ; Thé\nPlage ; Piscine") },
                    )
                }
            },
            confirmButton = {
                TextButton(enabled = pasteText.isNotBlank(), onClick = { importText(pasteText, "le texte collé"); pasteText = ""; pasteOpen = false }) { Text("Importer") }
            },
            dismissButton = { TextButton(onClick = { pasteOpen = false }) { Text("Annuler") } },
        )
    }
    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Supprimer toutes les paires perso ?") },
            confirmButton = { TextButton(onClick = { app.store.saveCustom(emptyList()); custom = emptyList(); confirmClear = false }) { Text("Supprimer") } },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text("Annuler") } },
        )
    }
}

@Composable
fun AboutScreen(um: UpdateManager) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Undercover", style = MaterialTheme.typography.titleLarge)
                Text("Version installée : v" + um.currentVersion, style = MaterialTheme.typography.titleSmall)
                um.available?.let { Text("Dernière version disponible : v" + it.version, color = MaterialTheme.colorScheme.secondary) }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(enabled = !um.checking && !um.downloading, onClick = { um.check(manual = true) }) { Text("Vérifier les mises à jour") }
                    if (um.available != null) OutlinedButton(onClick = { um.showDialog = true }) { Text("Mettre à jour") }
                }
                if (um.checking) LinearProgressIndicator(Modifier.fillMaxWidth())
                um.status?.let { Text(it, color = MaterialTheme.colorScheme.secondary) }
                Text(
                    "La vérification se fait aussi automatiquement au lancement. Les mises à jour viennent des releases GitHub de " +
                        Updater.REPO + " et s'installent par-dessus la version actuelle, sans perdre tes mots perso.",
                    style = MaterialTheme.typography.bodySmall, color = Color.Gray,
                )
            }
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Confidentialité", style = MaterialTheme.typography.titleSmall)
                Text(
                    "L'application fonctionne sans compte et sans débogage. Elle n'accède à Internet que pour vérifier les mises à jour. " +
                        "Les joueurs et les mots perso restent sur le téléphone. Rien ne tourne en arrière-plan.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

@Composable
fun RulesScreen() {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Règles du jeu", style = MaterialTheme.typography.headlineSmall)
        val rules = listOf(
            "But du jeu" to "Les civils (la majorité) reçoivent tous le même mot. Les undercovers reçoivent un mot proche mais différent, sans savoir qu'ils sont les intrus. Mr. White, facultatif, ne reçoit aucun mot.",
            "Distribution" to "Le téléphone passe de joueur en joueur. Chacun maintient son doigt sur la carte pour voir son mot en secret, puis passe le téléphone.",
            "Descriptions" to "À chaque tour, chacun donne à son tour un seul mot pour décrire le sien : assez précis pour montrer qu'il connaît son mot, assez vague pour ne pas le révéler. L'ordre est affiché par l'appli ; au premier tour, le joueur qui commence est tiré au hasard parmi les joueurs qui ne sont pas Mr. White. Mr. White ne commence jamais.",
            "Vote" to "Après le débat, touche le joueur désigné par la table pour l'éliminer directement : son rôle est alors révélé. En cas d'égalité, coche les ex æquo : ils redonnent un indice puis la table élimine directement l'un d'eux.",
            "Mr. White éliminé" to "Il a une dernière chance : s'il devine le mot des civils, il gagne la manche.",
            "Victoire" to "Les civils gagnent quand tous les undercovers et Mr. White sont éliminés. Les undercovers gagnent quand les intrus encore en jeu (undercovers + Mr. White) sont aussi nombreux que les civils restants.",
            "Interdits" to "Dire son mot, l'épeler, le mimer ou montrer son écran.",
        )
        rules.forEach { (t, d) ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text(t, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                    Text(d)
                }
            }
        }
    }
}
