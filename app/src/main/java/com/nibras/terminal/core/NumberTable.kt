package com.nibras.terminal.core

import org.json.JSONArray
import org.json.JSONObject

/**
 * Numbered commands (`n 5`). Same rules as the guest script `nibras-num`:
 * the shipped table (numbers-default.tsv) plus the user's own changes (~/.nibras/numbers.tsv), which
 * only hold what differs from the defaults. A default that is deleted is stored as a "deleted" line.
 */
object NumberTable {
    const val MAX = 9999
    private val LANGS = listOf("en", "az", "tr", "ru", "ar")

    data class Default(val n: Int, val confirm: Boolean, val key: String, val labels: Map<String, String>, val cmd: String)

    /** One line of the user's file. [deleted] hides a default; [key] ties the name to a translated default name. */
    data class Change(val n: Int, val deleted: Boolean = false, val confirm: Boolean = false, val key: String = "", val label: String = "", val cmd: String = "")

    enum class Source { DEFAULT, CHANGED, MINE }

    data class Entry(val n: Int, val confirm: Boolean, val key: String, val label: String, val cmd: String, val source: Source)

    fun parseDefaults(text: String): List<Default> = text.lines().mapNotNull { line ->
        if (line.isBlank() || line.startsWith("#")) return@mapNotNull null
        val f = line.split('\t', limit = 9)
        if (f.size < 9) return@mapNotNull null
        val n = f[0].toIntOrNull() ?: return@mapNotNull null
        Default(n, f[1] == "c", f[2], LANGS.mapIndexed { i, l -> l to f[3 + i] }.toMap(), f[8].trim())
    }

    fun parseUser(text: String): List<Change> = text.lines().mapNotNull { line ->
        if (line.isBlank() || line.startsWith("#")) return@mapNotNull null
        val f = line.split('\t', limit = 5)
        if (f.size < 5) return@mapNotNull null
        val n = f[0].toIntOrNull()?.takeIf { it in 1..MAX } ?: return@mapNotNull null
        if (f[1] == "x") Change(n, deleted = true)
        else Change(n, confirm = f[1] == "c", key = f[2].dash(), label = f[3].dash(), cmd = f[4].trim())
    }.distinctBy { it.n }

    fun formatUser(changes: List<Change>): String = buildString {
        append("# Nibras numbered commands: only your changes. Fields (tab separated): number, flags (c = ask first, x = deleted), key, label, command. Use n set / n add / n del.\n")
        for (c in changes.sortedBy { it.n }) {
            if (c.deleted) append("${c.n}\tx\t-\t-\t-\n")
            else append("${c.n}\t${if (c.confirm) "c" else "-"}\t${c.key.undash()}\t${c.label.clean().undash()}\t${c.cmd.clean()}\n")
        }
    }

    private fun String.dash() = if (this == "-") "" else this
    private fun String.undash() = ifEmpty { "-" }
    fun String.clean() = replace('\t', ' ').replace('\r', ' ').replace('\n', ' ').trim()

    fun langOf(code: String) = if (code in LANGS) code else "en"

    fun shortCmd(cmd: String) = if (cmd.length > 40) cmd.take(39) + "…" else cmd

    fun effective(defaults: List<Default>, changes: List<Change>, lang: String): List<Entry> {
        val l = langOf(lang)
        val byN = LinkedHashMap<Int, Entry>()
        for (d in defaults) byN[d.n] = Entry(d.n, d.confirm, d.key, d.labels[l].orEmpty(), d.cmd, Source.DEFAULT)
        for (c in changes) {
            if (c.deleted) { byN.remove(c.n); continue }
            val label = when {
                c.label.isNotEmpty() -> c.label
                c.key.isNotEmpty() -> defaults.firstOrNull { it.key == c.key }?.labels?.get(l) ?: shortCmd(c.cmd)
                else -> shortCmd(c.cmd)
            }
            byN[c.n] = Entry(c.n, c.confirm, c.key, label, c.cmd, if (c.key.isNotEmpty()) Source.CHANGED else Source.MINE)
        }
        return byN.values.sortedBy { it.n }
    }

    private fun sameAsDefault(defaults: List<Default>, c: Change): Boolean =
        defaults.firstOrNull { it.n == c.n }?.let { !c.deleted && it.confirm == c.confirm && it.key == c.key && c.label.isEmpty() && it.cmd == c.cmd } == true

    /** Puts [c] in the change list for its number; a change that equals the default is dropped. */
    fun put(defaults: List<Default>, changes: List<Change>, c: Change): List<Change> {
        val rest = changes.filter { it.n != c.n }
        return if (sameAsDefault(defaults, c)) rest else (rest + c).sortedBy { it.n }
    }

    /** Removes number [n]: a default gets a "deleted" line, one of your own just disappears. */
    fun remove(defaults: List<Default>, changes: List<Change>, n: Int): List<Change> {
        val rest = changes.filter { it.n != n }
        return if (defaults.any { it.n == n }) (rest + Change(n, deleted = true)).sortedBy { it.n } else rest
    }

    /** Moves [from] to [to]; when [to] is used the two swap. */
    fun move(defaults: List<Default>, changes: List<Change>, lang: String, from: Int, to: Int): List<Change> {
        if (from == to || to !in 1..MAX) return changes
        val all = effective(defaults, changes, lang).associateBy { it.n }
        val a = all[from] ?: return changes
        val b = all[to]
        var out = changes
        out = if (b != null) put(defaults, out, rawChange(defaults, changes, from, to, b)) else remove(defaults, out, from)
        return put(defaults, out, rawChange(defaults, changes, to, from, a))
    }

    /** Change for number [at] holding what lives at [src] now (looked up in the current change list so labels survive). */
    private fun rawChange(defaults: List<Default>, changes: List<Change>, at: Int, src: Int, e: Entry): Change {
        val own = changes.firstOrNull { it.n == src && !it.deleted }
        if (own != null) return own.copy(n = at)
        // an untouched default: keep its key so the name stays translated
        return Change(at, false, e.confirm, e.key, "", e.cmd)
    }

    fun nextFree(entries: List<Entry>) = (entries.maxOfOrNull { it.n } ?: 0) + 1

    // ---- JSON (same shape as `n export`) ----
    fun toJson(changes: List<Change>): String {
        val arr = JSONArray()
        for (c in changes.sortedBy { it.n }) {
            val o = JSONObject().put("n", c.n)
            if (c.deleted) o.put("deleted", true)
            else {
                if (c.key.isNotEmpty()) o.put("key", c.key)
                if (c.label.isNotEmpty()) o.put("label", c.label)
                o.put("cmd", c.cmd).put("confirm", c.confirm)
            }
            arr.put(o)
        }
        // Braces inside strings are written as \u007b / \u007d so the shell importer (`n import`) can read the file too.
        val sb = StringBuilder("[\n")
        for (i in 0 until arr.length()) {
            sb.append(' ').append(arr.getJSONObject(i).toString().let { escapeBraces(it) }).append(if (i < arr.length() - 1) ",\n" else "\n")
        }
        return sb.append("]\n").toString()
    }

    /** Escapes `{` and `}` inside string values only; the object's own braces stay. */
    private fun escapeBraces(obj: String): String {
        val out = StringBuilder()
        var inStr = false; var esc = false
        for (ch in obj) {
            if (inStr) {
                when {
                    esc -> { out.append(ch); esc = false }
                    ch == '\\' -> { out.append(ch); esc = true }
                    ch == '"' -> { out.append(ch); inStr = false }
                    ch == '{' -> out.append("\\u007b")
                    ch == '}' -> out.append("\\u007d")
                    else -> out.append(ch)
                }
            } else { out.append(ch); if (ch == '"') inStr = true }
        }
        return out.toString()
    }

    /** Reads a JSON list written by `n export` or by hand. Entries without a command (and without a default key) are skipped. */
    fun fromJson(text: String, defaults: List<Default>): List<Change> {
        val arr = JSONArray(text.trim())
        val out = mutableListOf<Change>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val n = o.optInt("n", 0).takeIf { it in 1..MAX } ?: continue
            if (o.optBoolean("deleted", false)) { out += Change(n, deleted = true); continue }
            val key = o.optString("key", "")
            val label = o.optString("label", "").clean()
            var cmd = o.optString("cmd", "").clean()
            if (cmd.isEmpty() && key.isNotEmpty()) cmd = defaults.firstOrNull { it.key == key }?.cmd.orEmpty()
            if (cmd.isEmpty()) continue
            out += Change(n, false, o.optBoolean("confirm", false), if (label.isNotEmpty()) "" else key, label, cmd)
        }
        return out
    }

    /** Applies imported changes on top of [changes] (merge) or instead of them (replace). */
    fun applyImport(defaults: List<Default>, changes: List<Change>, imported: List<Change>, replace: Boolean): List<Change> {
        var cur = if (replace) emptyList() else changes
        for (c in imported) cur = if (c.deleted) remove(defaults, cur, c.n) else put(defaults, cur, c)
        return cur
    }
}
