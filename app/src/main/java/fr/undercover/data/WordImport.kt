package fr.undercover.data

/** Une paire de mots : [a] pour les civils, [b] pour l'undercover (l'appli tire au sort lequel va à qui). */
data class WordPair(val a: String, val b: String, val theme: String? = null)

data class ImportResult(
    val pairs: List<WordPair>,
    /** Lignes ignorées, avec la raison (numéro de ligne à partir de 1). */
    val errors: List<String>,
    val duplicates: Int,
)

/**
 * Lecture des paires importées.
 *
 * Formats acceptés :
 * - texte / CSV : une paire par ligne, les deux mots séparés par « ; », une tabulation, « , », « / », « | » ou « - » entouré d'espaces ;
 * - JSON : ["mot1", "mot2"] , {"civil": "...", "undercover": "..."} (ou a/b, mot1/mot2), ou une liste de ces éléments,
 *   éventuellement dans un objet {"paires": [...]} / {"pairs": [...]}.
 */
object WordImport {

    private val separators = listOf(";", "\t", " / ", " | ", " - ", ",", "/")

    fun parse(text: String): ImportResult {
        val t = text.removePrefix("\uFEFF").trim()
        if (t.isEmpty()) return ImportResult(emptyList(), listOf("Le contenu est vide."), 0)
        return if (t.startsWith("[") || t.startsWith("{")) parseJson(t) else parseLines(t)
    }

    private fun clean(w: String): String =
        w.trim().trim('"', '\'', '«', '»', '“', '”').trim()

    fun parseLines(text: String): ImportResult {
        val out = mutableListOf<WordPair>()
        val errors = mutableListOf<String>()
        var dup = 0
        val seen = HashSet<String>()
        text.lines().forEachIndexed { i, raw ->
            val line = raw.removePrefix("\uFEFF").trim()
            if (line.isEmpty() || line.startsWith("#")) return@forEachIndexed
            var parts: List<String>? = null
            for (sep in separators) {
                if (line.contains(sep)) {
                    val p = line.split(sep).map { clean(it) }.filter { it.isNotEmpty() }
                    if (p.size == 2) { parts = p; break }
                }
            }
            // ligne d'en-tête éventuelle
            if (i == 0 && parts != null && parts[0].lowercase() in listOf("mot1", "civil", "civils", "mot des civils", "a", "word1")) return@forEachIndexed
            if (parts == null) {
                errors.add("Ligne " + (i + 1) + " ignorée (pas deux mots séparés) : " + line.take(60))
                return@forEachIndexed
            }
            val pair = WordPair(parts[0], parts[1])
            val key = pairKey(pair)
            if (pair.a.equals(pair.b, ignoreCase = true)) {
                errors.add("Ligne " + (i + 1) + " ignorée (les deux mots sont identiques).")
            } else if (!seen.add(key)) {
                dup++
            } else out.add(pair)
        }
        return ImportResult(out, errors, dup)
    }

    fun pairKey(p: WordPair): String {
        val x = p.a.trim().lowercase()
        val y = p.b.trim().lowercase()
        return if (x <= y) x + "|" + y else y + "|" + x
    }

    // ---- JSON minimal (sans dépendance) ----

    private class JsonParser(val s: String) {
        var i = 0
        fun ws() { while (i < s.length && s[i].isWhitespace()) i++ }
        fun parse(): Any? {
            ws()
            if (i >= s.length) throw IllegalArgumentException("fin inattendue")
            return when (s[i]) {
                '{' -> {
                    i++
                    val m = LinkedHashMap<String, Any?>()
                    ws()
                    if (i < s.length && s[i] == '}') { i++; return m }
                    while (true) {
                        ws()
                        val k = string()
                        ws()
                        if (i >= s.length || s[i] != ':') throw IllegalArgumentException("« : » attendu")
                        i++
                        m[k] = parse()
                        ws()
                        if (i < s.length && s[i] == ',') { i++; continue }
                        if (i < s.length && s[i] == '}') { i++; break }
                        throw IllegalArgumentException("« , » ou « } » attendu")
                    }
                    m
                }
                '[' -> {
                    i++
                    val l = mutableListOf<Any?>()
                    ws()
                    if (i < s.length && s[i] == ']') { i++; return l }
                    while (true) {
                        l.add(parse())
                        ws()
                        if (i < s.length && s[i] == ',') { i++; continue }
                        if (i < s.length && s[i] == ']') { i++; break }
                        throw IllegalArgumentException("« , » ou « ] » attendu")
                    }
                    l
                }
                '"' -> string()
                else -> {
                    val start = i
                    while (i < s.length && s[i] !in ",]} \t\n\r".replace("\\t", "\t").replace("\\n", "\n").replace("\\r", "\r")) i++
                    val tok = s.substring(start, i).trim()
                    when (tok) {
                        "true" -> true
                        "false" -> false
                        "null" -> null
                        else -> tok.toDoubleOrNull() ?: throw IllegalArgumentException("valeur invalide")
                    }
                }
            }
        }

        fun string(): String {
            if (i >= s.length || s[i] != '"') throw IllegalArgumentException("chaîne attendue")
            i++
            val sb = StringBuilder()
            while (i < s.length) {
                val c = s[i++]
                when (c) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        if (i >= s.length) break
                        when (val e = s[i++]) {
                            'n' -> sb.append('\n')
                            't' -> sb.append('\t')
                            'r' -> sb.append('\r')
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'u' -> { sb.append(s.substring(i, i + 4).toInt(16).toChar()); i += 4 }
                            else -> sb.append(e)
                        }
                    }
                    else -> sb.append(c)
                }
            }
            throw IllegalArgumentException("chaîne non terminée")
        }
    }

    private val keyA = listOf("civil", "civils", "a", "mot1", "mot_civil", "civilian", "word1", "motcivils")
    private val keyB = listOf("undercover", "undercovers", "b", "mot2", "mot_undercover", "imposteur", "word2", "espion")

    private fun fromElement(e: Any?, out: MutableList<WordPair>, errors: MutableList<String>, line: Int) {
        when (e) {
            is List<*> -> {
                val words = e.filterIsInstance<String>().map { clean(it) }
                if (e.size == 2 && words.size == 2 && words.all { it.isNotEmpty() }) out.add(WordPair(words[0], words[1]))
                else if (e.all { it is List<*> || it is Map<*, *> }) e.forEachIndexed { k, x -> fromElement(x, out, errors, k + 1) }
                else errors.add("Élément JSON " + line + " ignoré (il faut deux mots).")
            }
            is Map<*, *> -> {
                val lower = e.entries.associate { (k, v) -> k.toString().lowercase() to v }
                val a = keyA.firstNotNullOfOrNull { lower[it] as? String }
                val b = keyB.firstNotNullOfOrNull { lower[it] as? String }
                if (a != null && b != null && clean(a).isNotEmpty() && clean(b).isNotEmpty()) {
                    out.add(WordPair(clean(a), clean(b), lower["theme"] as? String))
                } else {
                    // objet contenant une liste : {"paires": [...]}
                    val list = e.values.firstOrNull { it is List<*> }
                    if (list != null) fromElement(list, out, errors, line)
                    else errors.add("Élément JSON " + line + " ignoré (clés de mots introuvables).")
                }
            }
            is String -> {
                val r = parseLines(e)
                out.addAll(r.pairs)
                if (r.pairs.isEmpty()) errors.add("Élément JSON " + line + " ignoré.")
            }
            else -> errors.add("Élément JSON " + line + " ignoré.")
        }
    }

    fun parseJson(text: String): ImportResult {
        val root = try {
            JsonParser(text).parse()
        } catch (e: Exception) {
            // JSON invalide : on tente quand même une lecture ligne par ligne
            val r = parseLines(text)
            return if (r.pairs.isNotEmpty()) r else ImportResult(emptyList(), listOf("JSON illisible : " + (e.message ?: "format invalide")), 0)
        }
        val raw = mutableListOf<WordPair>()
        val errors = mutableListOf<String>()
        fromElement(root, raw, errors, 1)
        val out = mutableListOf<WordPair>()
        val seen = HashSet<String>()
        var dup = 0
        for (p in raw) {
            if (p.a.equals(p.b, ignoreCase = true)) { errors.add("Paire ignorée (deux mots identiques) : " + p.a); continue }
            if (!seen.add(pairKey(p))) { dup++; continue }
            out.add(p)
        }
        return ImportResult(out, errors, dup)
    }

    /** Export texte : une paire par ligne, « mot1 ; mot2 ». */
    fun exportText(pairs: List<WordPair>): String =
        pairs.joinToString("\n", postfix = if (pairs.isEmpty()) "" else "\n") { it.a + " ; " + it.b }
}
