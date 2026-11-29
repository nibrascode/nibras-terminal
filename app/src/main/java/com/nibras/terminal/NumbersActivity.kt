package com.nibras.terminal

import android.app.Activity
import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Typeface
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.nibras.terminal.core.Lang
import com.nibras.terminal.core.NumberTable
import com.nibras.terminal.core.NumberTable.Change
import com.nibras.terminal.core.NumberTable.Entry
import com.nibras.terminal.core.NumberTable.Source
import com.nibras.terminal.core.Rootfs
import com.nibras.terminal.ui.HostPaths
import com.nibras.terminal.ui.Ui
import java.io.File

/**
 * Numbered commands (`n 5`): every main command has a number, and the list is yours.
 * Tap = run it in the current terminal session, long press = change / move / delete.
 * The list lives in the same files as the `n` command, so the app and the terminal always agree.
 */
class NumbersActivity : Activity() {
    private lateinit var env: String
    private lateinit var userFile: File
    private val lang by lazy { Lang.current(this) }
    private val defaults by lazy {
        NumberTable.parseDefaults(runCatching { assets.open("guest/numbers-default.tsv").bufferedReader().use { it.readText() } }.getOrDefault(""))
    }
    private var changes = listOf<Change>()
    private lateinit var list: LinearLayout
    private lateinit var search: android.widget.EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        env = HostPaths.envId(this, intent.getStringExtra("env"))
        userFile = File(Rootfs.homeOf(this, env), ".nibras/numbers.tsv")
        val root = Ui.screen(this, "123  " + getString(R.string.num_title))
        root.addView(Ui.label(this, getString(R.string.num_hint)).apply { setPadding(Ui.dp(this@NumbersActivity, 16), 0, Ui.dp(this@NumbersActivity, 16), Ui.dp(this@NumbersActivity, 6)) })
        search = Ui.field(this, getString(R.string.num_search)).apply {
            setSingleLine(); inputType = InputType.TYPE_CLASS_TEXT
            addTextChangedListener(object : android.text.TextWatcher {
                override fun afterTextChanged(s: android.text.Editable?) { render() }
                override fun beforeTextChanged(s: CharSequence?, st: Int, c: Int, a: Int) {}
                override fun onTextChanged(s: CharSequence?, st: Int, b: Int, c: Int) {}
            })
        }
        root.addView(search, Ui.lp(this))
        root.addView(Ui.row(this,
            Ui.button(this, "+ " + getString(R.string.num_add), accent = true) { edit(null) },
            Ui.button(this, "⋯ " + getString(R.string.num_more)) { more() },
        ), Ui.lp(this, 4))
        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(ScrollView(this).apply { addView(list) }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        load(); render()
    }

    private fun load() {
        changes = if (userFile.isFile) runCatching { NumberTable.parseUser(userFile.readText()) }.getOrDefault(emptyList()) else emptyList()
    }

    private fun save(list: List<Change>) {
        changes = list
        runCatching {
            userFile.parentFile?.mkdirs()
            if (list.isEmpty()) userFile.delete() else userFile.writeText(NumberTable.formatUser(list))
        }.onFailure { Toast.makeText(this, it.message ?: "error", Toast.LENGTH_LONG).show() }
        render()
    }

    private fun entries() = NumberTable.effective(defaults, changes, lang)

    private fun render() {
        list.removeAllViews()
        val q = search.text.toString().trim().lowercase()
        for (e in entries()) {
            if (q.isNotEmpty() && !(e.label.lowercase().contains(q) || e.cmd.lowercase().contains(q) || e.n.toString() == q)) continue
            list.addView(row(e), Ui.lp(this, 3))
        }
    }

    private fun row(e: Entry): View {
        val num = TextView(this).apply {
            text = e.n.toString(); setTextColor(Ui.GOLD); textSize = 18f; gravity = Gravity.CENTER
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            minWidth = Ui.dp(this@NumbersActivity, 52)
        }
        val mark = (if (e.confirm) " ⚠" else "") + (if (e.source != Source.DEFAULT) " ✎" else "")
        val body = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(TextView(this@NumbersActivity).apply { text = e.label + mark; setTextColor(Ui.INK); textSize = 15f })
            addView(TextView(this@NumbersActivity).apply { text = e.cmd; setTextColor(Ui.MUTED); textSize = 12f; typeface = Typeface.MONOSPACE; maxLines = 2 })
        }
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(Ui.PANEL)
            setPadding(Ui.dp(this@NumbersActivity, 4), Ui.dp(this@NumbersActivity, 8), Ui.dp(this@NumbersActivity, 8), Ui.dp(this@NumbersActivity, 8))
            addView(num); addView(body, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            setOnClickListener { runNumber(e) }
            setOnLongClickListener { menu(e); true }
        }
    }

    /** Types `n <number>` into the current terminal session; the shell asks its own questions and "Run?" for ⚠ commands. */
    private fun runNumber(e: Entry) {
        startActivity(
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                .putExtra(MainActivity.EXTRA_NUMBER, e.n),
        )
        finish()
    }

    private fun menu(e: Entry) {
        val items = mutableListOf<Pair<String, () -> Unit>>()
        items += getString(R.string.num_run) to { runNumber(e) }
        items += getString(R.string.num_edit) to { edit(e) }
        items += getString(R.string.num_move) to { moveTo(e) }
        items += getString(R.string.num_copy_cmd) to { copy(e.cmd) }
        if (e.source != Source.MINE) items += getString(R.string.num_reset_one) to { save(changes.filter { it.n != e.n }) }
        items += getString(R.string.num_delete) to {
            AlertDialog.Builder(this).setMessage("${e.n}  ${e.label}\n${getString(R.string.num_delete)}?")
                .setPositiveButton(R.string.ok) { _, _ -> save(NumberTable.remove(defaults, changes, e.n)) }
                .setNegativeButton(R.string.cancel, null).show()
        }
        AlertDialog.Builder(this).setTitle("${e.n}  ${e.label}").setItems(items.map { it.first }.toTypedArray()) { _, w -> items[w].second() }.show()
    }

    private fun intField(hint: String, value: String) = Ui.field(this, hint, value).apply { inputType = InputType.TYPE_CLASS_NUMBER; setSingleLine() }

    private fun moveTo(e: Entry) {
        val f = intField(getString(R.string.num_number), e.n.toString())
        AlertDialog.Builder(this).setTitle(getString(R.string.num_move)).setMessage(getString(R.string.num_move_note)).setView(pad(f))
            .setPositiveButton(R.string.ok) { _, _ ->
                val to = f.text.toString().toIntOrNull()
                if (to == null || to !in 1..NumberTable.MAX) { Toast.makeText(this, R.string.num_bad_number, Toast.LENGTH_SHORT).show(); return@setPositiveButton }
                save(NumberTable.move(defaults, changes, lang, e.n, to))
            }.setNegativeButton(R.string.cancel, null).show()
    }

    private fun pad(v: View) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL; setPadding(Ui.dp(this@NumbersActivity, 20), Ui.dp(this@NumbersActivity, 8), Ui.dp(this@NumbersActivity, 20), 0); addView(v)
    }

    /** Add (e == null) or change one entry. A changed number moves it; a number that is already used is refused here (use Move to swap). */
    private fun edit(e: Entry?) {
        val number = intField(getString(R.string.num_number), (e?.n ?: NumberTable.nextFree(entries())).toString())
        val label = Ui.field(this, getString(R.string.num_label), e?.label.orEmpty())
        val cmd = Ui.field(this, getString(R.string.num_command), e?.cmd.orEmpty(), mono = true).apply { minLines = 2 }
        val ask = CheckBox(this).apply { text = getString(R.string.num_confirm); setTextColor(Ui.INK); isChecked = e?.confirm == true }
        val hint = Ui.label(this, getString(R.string.num_placeholder_hint))
        val form = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(Ui.dp(this@NumbersActivity, 20), Ui.dp(this@NumbersActivity, 8), Ui.dp(this@NumbersActivity, 20), 0)
            addView(number); addView(label); addView(cmd); addView(ask); addView(hint)
        }
        AlertDialog.Builder(this).setTitle(if (e == null) R.string.num_add else R.string.num_edit).setView(form)
            .setPositiveButton(R.string.ok) { _, _ ->
                val n = number.text.toString().toIntOrNull()
                val c = with(NumberTable) { cmd.text.toString().clean() }
                if (n == null || n !in 1..NumberTable.MAX) { Toast.makeText(this, R.string.num_bad_number, Toast.LENGTH_SHORT).show(); return@setPositiveButton }
                if (c.isEmpty()) { Toast.makeText(this, R.string.num_need_command, Toast.LENGTH_SHORT).show(); return@setPositiveButton }
                if (n != e?.n && entries().any { it.n == n }) { Toast.makeText(this, getString(R.string.num_taken, n), Toast.LENGTH_LONG).show(); return@setPositiveButton }
                val l = with(NumberTable) { label.text.toString().clean() }
                // an untouched name of a default keeps following the app language
                val keepKey = e != null && e.key.isNotEmpty() && l == e.label
                var out = if (e != null && n != e.n) NumberTable.remove(defaults, changes, e.n) else changes
                out = NumberTable.put(defaults, out, Change(n, false, ask.isChecked, if (keepKey) e!!.key else "", if (keepKey) "" else l, c))
                save(out)
            }.setNegativeButton(R.string.cancel, null).show()
    }

    private fun copy(text: String) {
        (getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("nibras", text))
        Toast.makeText(this, R.string.copied, Toast.LENGTH_SHORT).show()
    }

    private fun more() {
        val items = listOf(
            getString(R.string.num_export) to { export() },
            getString(R.string.num_export_copy) to { copy(NumberTable.toJson(changes)) },
            getString(R.string.num_import) to { startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"), 61) },
            getString(R.string.num_import_clip) to { importText((getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).primaryClip?.getItemAt(0)?.coerceToText(this)?.toString().orEmpty()) },
            getString(R.string.num_reset_all) to { resetAll() },
        )
        AlertDialog.Builder(this).setItems(items.map { it.first }.toTypedArray()) { _, w -> items[w].second() }.show()
    }

    private fun export() {
        val out = File(cacheDir, "shared/nibras-numbers.json").also { it.parentFile?.mkdirs(); it.writeText(NumberTable.toJson(changes)) }
        val uri = SharedFiles.expose(this, out)
        startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("application/json")
            .putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION), "numbers.json"))
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        val uri = data?.data ?: return
        if (requestCode != 61 || resultCode != RESULT_OK) return
        importText(runCatching { contentResolver.openInputStream(uri)!!.bufferedReader().use { it.readText() } }.getOrDefault(""))
    }

    private fun importText(text: String) {
        val imported = runCatching { NumberTable.fromJson(text, defaults) }.getOrNull()
        if (imported == null || imported.isEmpty()) { Toast.makeText(this, R.string.num_bad_file, Toast.LENGTH_LONG).show(); return }
        AlertDialog.Builder(this).setTitle(getString(R.string.num_import) + " (${imported.size})")
            .setItems(arrayOf(getString(R.string.num_merge), getString(R.string.num_replace))) { _, w ->
                if (w == 1 && userFile.isFile) runCatching { userFile.copyTo(File(userFile.path + ".bak"), overwrite = true) }
                save(NumberTable.applyImport(defaults, changes, imported, replace = w == 1))
            }.setNegativeButton(R.string.cancel, null).show()
    }

    private fun resetAll() {
        AlertDialog.Builder(this).setMessage(getString(R.string.num_reset_all) + "?\n" + getString(R.string.num_reset_note))
            .setPositiveButton(R.string.ok) { _, _ ->
                if (userFile.isFile) runCatching { userFile.copyTo(File(userFile.path + ".bak"), overwrite = true) }
                save(emptyList())
            }.setNegativeButton(R.string.cancel, null).show()
    }
}
