package fr.undercover.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Accès aux paires intégrées, aux paires perso et aux réglages (stockage local uniquement). */
class Store(private val context: Context) {
    private val prefs = context.getSharedPreferences("undercover", Context.MODE_PRIVATE)

    /** Paires intégrées : assets/words.json = [{"a":..,"b":..,"t":..}, ...] */
    val builtIn: List<WordPair> by lazy {
        val text = context.assets.open("words.json").bufferedReader().use { it.readText() }
        val arr = JSONArray(text)
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            WordPair(o.getString("a"), o.getString("b"), if (o.has("t")) o.getString("t") else null)
        }
    }

    fun loadCustom(): List<WordPair> {
        val text = prefs.getString("custom_pairs", null) ?: return emptyList()
        return try {
            val arr = JSONArray(text)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                WordPair(o.getString("a"), o.getString("b"))
            }
        } catch (_: Exception) { emptyList() }
    }

    fun saveCustom(pairs: List<WordPair>) {
        val arr = JSONArray()
        pairs.forEach { arr.put(JSONObject().put("a", it.a).put("b", it.b)) }
        prefs.edit().putString("custom_pairs", arr.toString()).apply()
    }

    /** Ajoute des paires perso (sans doublons). Retourne le nombre réellement ajouté. */
    fun addCustom(newPairs: List<WordPair>): Int {
        val current = loadCustom().toMutableList()
        val keys = current.map { WordImport.pairKey(it) }.toMutableSet()
        var added = 0
        for (p in newPairs) {
            if (keys.add(WordImport.pairKey(p))) { current.add(p); added++ }
        }
        saveCustom(current)
        return added
    }

    var useBuiltIn: Boolean
        get() = prefs.getBoolean("use_builtin", true)
        set(v) { prefs.edit().putBoolean("use_builtin", v).apply() }

    var useCustom: Boolean
        get() = prefs.getBoolean("use_custom", true)
        set(v) { prefs.edit().putBoolean("use_custom", v).apply() }

    fun loadNames(): List<String> {
        val text = prefs.getString("names", null) ?: return emptyList()
        return try {
            val arr = JSONArray(text)
            (0 until arr.length()).map { arr.getString(it) }
        } catch (_: Exception) { emptyList() }
    }

    fun saveNames(names: List<String>) {
        val arr = JSONArray()
        names.forEach { arr.put(it) }
        prefs.edit().putString("names", arr.toString()).apply()
    }

    fun saveSetup(undercovers: Int, mrWhite: Boolean) {
        prefs.edit().putInt("undercovers", undercovers).putBoolean("mrwhite", mrWhite).apply()
    }

    fun loadUndercovers(): Int = prefs.getInt("undercovers", -1)
    fun loadMrWhite(): Boolean = prefs.getBoolean("mrwhite", false)

    /** Paires déjà jouées récemment, pour éviter les répétitions. */
    fun recentKeys(): MutableList<String> {
        val text = prefs.getString("recent", null) ?: return mutableListOf()
        return try {
            val arr = JSONArray(text)
            (0 until arr.length()).map { arr.getString(it) }.toMutableList()
        } catch (_: Exception) { mutableListOf() }
    }

    fun rememberPair(p: WordPair, poolSize: Int) {
        val recent = recentKeys()
        recent.remove(WordImport.pairKey(p))
        recent.add(WordImport.pairKey(p))
        val max = (poolSize / 2).coerceIn(0, 300)
        while (recent.size > max) recent.removeAt(0)
        val arr = JSONArray()
        recent.forEach { arr.put(it) }
        prefs.edit().putString("recent", arr.toString()).apply()
    }

    /** Tire une paire dans les listes activées, en évitant celles jouées récemment. */
    fun drawPair(): WordPair? {
        val pool = mutableListOf<WordPair>()
        if (useBuiltIn) pool.addAll(builtIn)
        val custom = loadCustom()
        if (useCustom || !useBuiltIn) pool.addAll(custom)
        if (pool.isEmpty()) pool.addAll(builtIn)
        val distinct = pool.distinctBy { WordImport.pairKey(it) }
        if (distinct.isEmpty()) return null
        val recent = recentKeys().toSet()
        val fresh = distinct.filter { WordImport.pairKey(it) !in recent }
        val chosen = (if (fresh.isNotEmpty()) fresh else distinct).random()
        rememberPair(chosen, distinct.size)
        return chosen
    }

    fun poolSize(): Int {
        val pool = mutableListOf<WordPair>()
        if (useBuiltIn) pool.addAll(builtIn)
        val custom = loadCustom()
        if (useCustom || !useBuiltIn) pool.addAll(custom)
        if (pool.isEmpty()) pool.addAll(builtIn)
        return pool.distinctBy { WordImport.pairKey(it) }.size
    }
}
