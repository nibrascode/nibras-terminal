package com.nibras.terminal

import com.nibras.terminal.core.NumberTable
import com.nibras.terminal.core.NumberTable.Change
import com.nibras.terminal.core.NumberTable.Source
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class NumberTableTest {
    private val defaultsText = listOf("src/main/assets/guest/numbers-default.tsv", "app/src/main/assets/guest/numbers-default.tsv")
        .map { File(it) }.first { it.isFile }.readText()
    private val defaults = NumberTable.parseDefaults(defaultsText)

    private fun view(changes: List<Change>, lang: String = "en") = NumberTable.effective(defaults, changes, lang)

    @Test
    fun defaultTableHasEveryNumberOnceInFiveLanguages() {
        assertTrue(defaults.size >= 50)
        assertEquals((1..defaults.size).toList(), defaults.map { it.n })
        for (d in defaults) {
            assertTrue("cmd ${d.n}", d.cmd.isNotBlank())
            for (l in listOf("en", "az", "tr", "ru", "ar")) assertTrue("label ${d.n} $l", !d.labels[l].isNullOrBlank())
        }
    }

    @Test
    fun labelsFollowTheLanguageAndFallBackToEnglish() {
        assertEquals("Update all packages", view(emptyList())[0].label)
        assertEquals("Bütün paketləri yenilə", view(emptyList(), "az")[0].label)
        assertEquals("Update all packages", view(emptyList(), "ja")[0].label)
    }

    @Test
    fun deleteChangeAndResetOfADefault() {
        var ch = NumberTable.remove(defaults, emptyList(), 6)
        assertTrue(view(ch).none { it.n == 6 })
        ch = NumberTable.put(defaults, ch, Change(5, cmd = "pkg list-installed | sort", label = "Mine"))
        val e = view(ch).first { it.n == 5 }
        assertEquals("Mine", e.label); assertEquals(Source.MINE, e.source)
        // a change that equals the default is not stored
        ch = NumberTable.put(defaults, ch, Change(5, key = "installed", cmd = "pkg list-installed"))
        assertTrue(ch.none { it.n == 5 })
        assertEquals(1, ch.size)
    }

    @Test
    fun addingYourOwnAndRemovingIt() {
        val next = NumberTable.nextFree(view(emptyList()))
        assertEquals(defaults.size + 1, next)
        var ch = NumberTable.put(defaults, emptyList(), Change(next, cmd = "htop", label = "Monitor", confirm = true))
        assertEquals(Source.MINE, view(ch).last().source)
        assertTrue(view(ch).last().confirm)
        ch = NumberTable.remove(defaults, ch, next)
        assertTrue(ch.isEmpty())
    }

    @Test
    fun moveSwapsWhenTheTargetIsUsed() {
        var ch = NumberTable.put(defaults, emptyList(), Change(100, cmd = "htop", label = "Monitor"))
        ch = NumberTable.move(defaults, ch, "en", 100, 1)
        val v = view(ch)
        assertEquals("htop", v.first { it.n == 1 }.cmd)
        assertEquals("pkg update && pkg upgrade", v.first { it.n == 100 }.cmd)
        assertEquals("Update all packages", v.first { it.n == 100 }.label)
        val back = NumberTable.move(defaults, ch, "en", 100, 1)
        assertEquals(listOf(Change(100, cmd = "htop", label = "Monitor")), back)
        val moved = NumberTable.move(defaults, emptyList(), "en", 7, 200)
        assertTrue(view(moved).none { it.n == 7 })
        assertEquals("pwd", view(moved).first { it.n == 200 }.cmd)
    }

    @Test
    fun userFileRoundTripAndTabsAreCleaned() {
        val ch = listOf(Change(5, cmd = "a\tb", label = "x"), Change(6, deleted = true), Change(100, key = "update", confirm = true, cmd = "pkg update"))
        val parsed = NumberTable.parseUser(NumberTable.formatUser(ch))
        assertEquals(3, parsed.size)
        assertEquals("a b", parsed[0].cmd)
        assertTrue(parsed[1].deleted)
        assertEquals("update", parsed[2].key); assertTrue(parsed[2].confirm)
    }

    @Test
    fun jsonRoundTripKeepsBracesQuotesAndBackslashes() {
        val ch = listOf(
            Change(7, deleted = true),
            Change(500, cmd = "echo \"a\" \${HOME} {?X}", label = "Quote \"q\" \\ back"),
            Change(2, key = "install", cmd = "pkg install {?}"),
        )
        val json = NumberTable.toJson(ch)
        for (l in json.lines().map { it.trim().trimEnd(',') }.filter { it.startsWith("{") }) {
            assertFalse("raw brace left in a string: $l", l.substring(1, l.length - 1).any { it == '{' || it == '}' })
        }
        val back = NumberTable.fromJson(json, defaults).sortedBy { it.n }
        assertEquals(listOf(2, 7, 500), back.map { it.n })
        assertEquals("echo \"a\" \${HOME} {?X}", back[2].cmd)
        assertEquals("Quote \"q\" \\ back", back[2].label)
        assertEquals("pkg install {?}", back[0].cmd)
    }

    @Test
    fun importMergesOrReplacesAndAcceptsAKeyWithoutACommand() {
        val base = listOf(Change(100, cmd = "htop", label = "Monitor"))
        val imported = NumberTable.fromJson("""[{"n":3,"key":"search"},{"n":9,"cmd":""},{"n":8,"deleted":true},{"n":0,"cmd":"x"}]""", defaults)
        assertEquals(listOf(3, 8), imported.map { it.n })
        val merged = NumberTable.applyImport(defaults, base, imported, replace = false)
        assertTrue(merged.any { it.n == 100 })
        assertTrue(view(merged).none { it.n == 8 })
        assertTrue(merged.none { it.n == 3 }) // same as the default: nothing stored
        val replaced = NumberTable.applyImport(defaults, base, imported, replace = true)
        assertTrue(replaced.none { it.n == 100 })
    }
}
