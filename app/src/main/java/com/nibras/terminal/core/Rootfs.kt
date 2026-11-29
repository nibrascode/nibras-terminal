package com.nibras.terminal.core

import android.content.Context
import android.os.Build
import android.os.Environment
import com.nibras.terminal.Component
import com.nibras.terminal.R
import com.nibras.terminal.data.CatalogStore
import com.nibras.terminal.data.deleteTree
import com.nibras.terminal.data.extractArchive
import com.nibras.terminal.data.sha256
import java.io.File
import java.nio.file.Files
import java.nio.file.Paths

data class Env(val id: String, val name: String)

/** Linux environments (PRoot root filesystems) and how a terminal session enters them. */
object Rootfs {
    const val ANDROID = "android"
    private const val STAMP = ".nibras/rootfs-v2"

    val all = listOf(
        Env("rootfs-alpine", "Alpine"),
        Env("rootfs-debian", "Debian"),
        Env("rootfs-ubuntu", "Ubuntu"),
        Env("rootfs-arch", "Arch"),
        Env("rootfs-fedora", "Fedora"),
        Env("rootfs-kali", "Kali"),
        Env("rootfs-custom", "Custom"),
    )

    /** Environments shown and offered for install. The store flavor omits Kali/NetHunter. */
    fun offered() = all.filterNot { com.nibras.terminal.Channel.blockedEnv(it.id) }

    fun name(id: String) = all.firstOrNull { it.id == id }?.name ?: if (id == ANDROID) "Android" else id

    fun dir(context: Context, id: String) = File(context.filesDir, "unpacked/$id")

    fun isReady(context: Context, id: String) = File(dir(context, id), STAMP).isFile

    fun ready(context: Context) = offered().filter { isReady(context, it.id) }

    fun nativeDir(context: Context) = File(context.applicationInfo.nativeLibraryDir)

    fun prootAvailable(context: Context) = File(nativeDir(context), "libproot.so").isFile

    /** Picks the default environment, falling back to any ready one, then to the Android shell. */
    fun pick(context: Context, wanted: String?): String {
        val prefs = Prefs(context)
        if (!prootAvailable(context)) return ANDROID
        val order = listOfNotNull(wanted, prefs.defaultEnv, "rootfs-alpine") + all.map { it.id }
        return order.firstOrNull { it == ANDROID || isReady(context, it) } ?: ANDROID
    }

    /** First start: unpack the Alpine minirootfs bundled for this ABI. */
    fun ensureBundledAlpine(context: Context, progress: (String) -> Unit) {
        val id = "rootfs-alpine"
        if (isReady(context, id)) return
        val component = CatalogStore(context).bundled()
            .firstOrNull { it.id == id && DeviceAbi.matches(it.abi) }
            ?: error("Alpine ${DeviceAbi.label} not bundled")
        val tmp = File(context.cacheDir, component.filename)
        context.assets.open("payloads/${component.filename}.bin").use { input -> tmp.outputStream().use { input.copyTo(it) } }
        if (sha256(tmp) != component.sha256) {
            tmp.delete()
            error("Alpine SHA-256 mismatch")
        }
        installArchive(context, id, tmp, component, progress)
        tmp.delete()
    }

    /** Extracts a verified rootfs archive and prepares it for PRoot. */
    fun installArchive(context: Context, id: String, archive: File, component: Component?, progress: (String) -> Unit) {
        val target = dir(context, id)
        val staging = File(context.filesDir, "unpacked/.$id.staging")
        progress(context.getString(R.string.boot_extracting, name(id)))
        extractArchive(archive, staging) { n -> progress(context.getString(R.string.boot_extracting_n, name(id), n)) }
        deleteTree(target)
        target.parentFile?.mkdirs()
        if (!staging.renameTo(target)) error("rename failed")
        prepare(context, id)
        File(target, STAMP).apply { parentFile?.mkdirs() }.writeText(
            "${component?.filename ?: archive.name}\n${DeviceAbi.current}\n",
        )
    }

    fun remove(context: Context, id: String) {
        deleteTree(dir(context, id))
    }

    /** Files Nibras owns inside every rootfs. Safe to run again on each update. */
    fun prepare(context: Context, id: String) {
        val root = dir(context, id)
        fun f(path: String) = File(root, path.removePrefix("/"))
        listOf("root", "root/.nibras", "root/storage", "root/downloads", "tmp", "etc/nibras", "etc/profile.d",
            "usr/local/bin", "usr/local/share/nibras", "usr/local/share/nibras/packs", ".nibras/proc", "run", "var/tmp").forEach { f(it).mkdirs() }
        chmod(f("tmp"), "1777".toInt(8))
        chmod(f("var/tmp"), "1777".toInt(8))
        chmod(f("root"), "700".toInt(8))

        writeReplacing(f("etc/resolv.conf"), resolvConf(context))
        val hosts = f("etc/hosts")
        if (!hosts.isFile || hosts.length() == 0L) {
            writeReplacing(hosts, "127.0.0.1 localhost\n::1 localhost ip6-localhost ip6-loopback\n")
        }
        addAndroidGroups(f("etc/group"))

        if (f("usr/bin/apt-get").exists()) {
            writeReplacing(
                f("etc/apt/apt.conf.d/99nibras"),
                "APT::Sandbox::User \"root\";\nAcquire::Retries \"3\";\nDpkg::Use-Pty \"0\";\n",
            )
        }

        // pacman 7 sandboxes downloads with Landlock and checks free space via mounts; neither works under PRoot.
        f("etc/pacman.conf").takeIf { it.isFile }?.let { conf ->
            var t = conf.readText()
            if (!t.contains("DisableSandbox")) t = t.replace("[options]", "[options]\nDisableSandbox\nDisableDownloadTimeout")
            t = t.replace(Regex("(?m)^CheckSpace"), "#CheckSpace")
            writeReplacing(conf, t)
        }
        // dnf: no sandboxed downloads / fewer parallel connections on phones
        f("etc/dnf/dnf.conf").takeIf { it.isFile }?.let { conf ->
            val t = conf.readText()
            if (!t.contains("max_parallel_downloads")) writeReplacing(conf, t.trimEnd() + "\nmax_parallel_downloads=4\ninstall_weak_deps=False\n")
        }
        writeReplacing(f("etc/profile.d/nibras.sh"), guest(context, "profile.sh"))
        exe(f("usr/local/bin/nibras-login"), guest(context, "nibras-login"))
        exe(f("usr/local/bin/pkg"), guest(context, "pkg"))
        exe(f("usr/local/bin/nibras-banner"), guest(context, "nibras-banner"))
        // Bundled packs stay off PATH until `pkg install <name>` copies them to /usr/local/bin.
        exe(f("usr/local/share/nibras/packs/nibras-show"), guest(context, "nibras-show"))
        // apt/apt-get wrappers so Termux-style commands work on Alpine (only when apk is present).
        if (f("sbin/apk").isFile || f("usr/bin/apk").isFile) {
            exe(f("usr/local/bin/apt"), guest(context, "apt"))
            exe(f("usr/local/bin/apt-get"), guest(context, "apt-get"))
        }
        exe(f("usr/local/bin/toilet"), guest(context, "toilet"))
        // Seed essential terminfo so curses apps (cmatrix, cacafire) work before
        // ncurses-terminfo-base can be fetched. Alpine minirootfs ships none.
        runCatching {
            context.assets.list("guest/terminfo")?.forEach { letter ->
                context.assets.list("guest/terminfo/$letter")?.forEach { name ->
                    val dest = f("usr/share/terminfo/$letter/$name")
                    dest.parentFile?.mkdirs()
                    context.assets.open("guest/terminfo/$letter/$name").use { input ->
                        dest.outputStream().use { input.copyTo(it) }
                    }
                }
            }
        }
        exe(f("usr/local/bin/nibras-api"), guest(context, "nibras-api"))
        exe(f("usr/local/bin/nibras-desktop"), guest(context, "nibras-desktop"))
        exe(f("usr/local/bin/nibras-sshd"), guest(context, "nibras-sshd"))
        exe(f("usr/local/bin/nibras-shell"), guest(context, "nibras-shell"))
        writeReplacing(f("usr/local/share/nibras/msg.sh"), guest(context, "nibras-msg.sh"))
        // Numbered commands (n 5): the script, the default table, and the short names n / num (last on PATH).
        exe(f("usr/local/bin/nibras-num"), guest(context, "nibras-num"))
        writeReplacing(f("usr/local/share/nibras/numbers-default.tsv"), guest(context, "numbers-default.tsv"))
        // Offline explain (every flag, 5 languages) and the safety guard for destructive commands.
        exe(f("usr/local/bin/nibras-explain"), guest(context, "nibras-explain"))
        exe(f("usr/local/bin/nibras-guard"), guest(context, "nibras-guard"))
        for (data in listOf("explain.tsv", "explain-flags.tsv")) writeReplacing(f("usr/local/share/nibras/$data"), guest(context, data))
        for (short in listOf("n", "num")) runCatching {
            val dir = f("usr/local/lib/nibras/short").apply { mkdirs() }
            val link = File(dir, short).toPath(); Files.deleteIfExists(link); Files.createSymbolicLink(link, Paths.get("/usr/local/bin/nibras-num"))
        }
        runCatching {
            val link = File(f("usr/local/lib/nibras/short"), "guard").toPath(); Files.deleteIfExists(link); Files.createSymbolicLink(link, Paths.get("/usr/local/bin/nibras-guard"))
        }
        // Messages of nibras-* commands in every built-in language (English is the fallback).
        runCatching {
            val dir = f("usr/local/share/nibras/i18n").apply { mkdirs() }
            context.assets.list("guest/i18n")?.forEach { n -> writeReplacing(File(dir, n), guest(context, "i18n/$n")) }
            val learn = f("usr/local/share/nibras/learn").apply { mkdirs() }
            context.assets.list("guest/learn")?.forEach { n -> writeReplacing(File(learn, n), guest(context, "learn/$n")) }
        }
        for (tool in listOf("nibras", "nibras-need", "nibras-adb", "nibras-apk", "nibras-rish", "nibras-usb")) exe(f("usr/local/bin/$tool"), guest(context, tool))
        runCatching { Files.deleteIfExists(f("usr/local/bin/termux-usb").toPath()); Files.createSymbolicLink(f("usr/local/bin/termux-usb").toPath(), Paths.get("nibras-usb")) }
        // termux-chsh = nibras-shell (login shell of new sessions)
        for ((l, t) in listOf("termux-chsh" to "nibras-shell", "nibras-chsh" to "nibras-shell"))
            runCatching { Files.deleteIfExists(f("usr/local/bin/$l").toPath()); Files.createSymbolicLink(f("usr/local/bin/$l").toPath(), Paths.get(t)) }
        exe(f("usr/local/bin/nibras-help"), guest(context, "nibras-help"))
        exe(f("usr/local/bin/nibras-plus"), guest(context, "nibras-plus"))
        for (cmd in listOf("update", "allow", "guest", "secret", "peer", "ports", "mirror", "setup", "import-termux", "phrase", "man", "job", "git-ask", "qr-run")) {
            val link = f("usr/local/bin/nibras-$cmd").toPath()
            runCatching { Files.deleteIfExists(link); Files.createSymbolicLink(link, Paths.get("nibras-plus")) }
        }
        writeReplacing(f("usr/local/share/nibras/man.tsv"), guest(context, "man.tsv"))
        exe(f("usr/local/bin/nibras-alias"), guest(context, "nibras-alias"))
        for (g in listOf("scripts", "remote", "learn")) exe(f("usr/local/bin/nibras-$g"), guest(context, "nibras-$g"))
        // Script store catalog (catalog/scripts, copied into the APK at build time).
        runCatching {
            val dir = f("usr/local/share/nibras/scripts").apply { mkdirs() }
            context.assets.list("scripts")?.forEach { n -> context.assets.open("scripts/$n").use { i -> File(dir, n).outputStream().use { i.copyTo(it) } } }
        }
        for (cmd in API_COMMANDS) {
            // termux-* names stay as hidden compatibility links; only nibras-* is shown anywhere.
            for (prefix in listOf("termux-", "nibras-")) {
                val link = f("usr/local/bin/$prefix$cmd")
                runCatching {
                    Files.deleteIfExists(link.toPath())
                    Files.createSymbolicLink(link.toPath(), Paths.get("nibras-api"))
                }
            }
        }
        // Termux core tools (termux-change-repo …) and Android wrappers; installed after the API links so they win.
        exe(f("usr/local/bin/nibras-tools"), guest(context, "nibras-tools"))
        exe(f("usr/local/bin/nibras-distro"), guest(context, "nibras-distro"))
        for (cmd in TOOL_COMMANDS) for (prefix in listOf("termux-", "nibras-")) {
            val link = f("usr/local/bin/$prefix$cmd").toPath()
            runCatching { Files.deleteIfExists(link); Files.createSymbolicLink(link, Paths.get("nibras-tools")) }
        }
        // Android binaries (getprop, logcat, pm, …) as plain commands, last on PATH so distro packages win.
        val shortTools = f("usr/local/lib/nibras/short").apply { mkdirs() }
        for (cmd in ANDROID_WRAPPERS + listOf("change-repo", "am")) runCatching {
            val link = File(shortTools, cmd).toPath(); Files.deleteIfExists(link); Files.createSymbolicLink(link, Paths.get("/usr/local/bin/nibras-tools"))
        }
        runCatching { val link = File(shortTools, "proot-distro").toPath(); Files.deleteIfExists(link); Files.createSymbolicLink(link, Paths.get("/usr/local/bin/nibras-distro")) }
        // Nibras toolkit: nibras-video … plus short names (video, download, ask …) in a directory
        // that comes last on PATH, so real programs are never shadowed.
        exe(f("usr/local/bin/nibras-kit"), guest(context, "nibras-kit"))
        val shortDir = f("usr/local/lib/nibras/short").apply { mkdirs() }
        for (cmd in KIT_COMMANDS) {
            runCatching {
                val long = f("usr/local/bin/nibras-$cmd").toPath()
                Files.deleteIfExists(long)
                Files.createSymbolicLink(long, Paths.get("nibras-kit"))
                val short = File(shortDir, cmd).toPath()
                Files.deleteIfExists(short)
                Files.createSymbolicLink(short, Paths.get("/usr/local/bin/nibras-kit"))
            }
        }
        // Short names for app screens (last on PATH): edit, files, hosts, media builder.
        for (cmd in listOf("edit", "files", "hosts", "scripts", "remote", "learn")) runCatching {
            val short = File(shortDir, cmd).toPath(); Files.deleteIfExists(short); Files.createSymbolicLink(short, Paths.get("/usr/local/bin/nibras-$cmd"))
        }
        exe(f("usr/local/bin/nibras-look"), guest(context, "nibras-look"))
        for (cmd in LOOK_COMMANDS) runCatching {
            val long = f("usr/local/bin/nibras-$cmd").toPath(); Files.deleteIfExists(long); Files.createSymbolicLink(long, Paths.get("nibras-look"))
            val short = File(shortDir, cmd).toPath(); Files.deleteIfExists(short); Files.createSymbolicLink(short, Paths.get("/usr/local/bin/nibras-look"))
        }
        installWork(context, f("usr/local/bin"), shortDir)
        // Language words as commands ("az dili yukle", "türkçe yükle", "تحميل العربية"): last on PATH, never shadow programs.
        for (w in LANG_WORDS) runCatching {
            val short = File(shortDir, w).toPath(); Files.deleteIfExists(short); Files.createSymbolicLink(short, Paths.get("/usr/local/bin/nibras-kit"))
        }
        // Native-language command names (kömək, qur, yardım, помощь, مساعدة …), last on PATH; English names always work.
        runCatching {
            guest(context, "i18n/commands.tsv").lineSequence().filter { it.isNotBlank() && !it.startsWith("#") }
                .mapNotNull { it.split('\t').getOrNull(1) }.distinct().forEach { w ->
                    runCatching {
                        val short = File(shortDir, w).toPath()
                        if (!Files.exists(short, java.nio.file.LinkOption.NOFOLLOW_LINKS)) Files.createSymbolicLink(short, Paths.get("/usr/local/bin/nibras-alias"))
                    }
                }
        }
        // Storage shortcuts like Termux's ~/storage (work after "nibras-setup-storage").
        // The store flavor uses the app's own folder, not all-files access to /sdcard.
        val storeRoot = if (com.nibras.terminal.Channel.store) scopedStorageDir(context) else null
        if (storeRoot != null) {
            listOf("shared", "downloads", "dcim", "pictures", "music", "movies", "documents").forEach { name ->
                File(storeRoot, name).mkdirs()
            }
        }
        mapOf("shared" to (storeRoot?.let { File(it, "shared").absolutePath } ?: "/sdcard"),
            "downloads" to (storeRoot?.let { File(it, "downloads").absolutePath } ?: "/sdcard/Download"),
            "dcim" to (storeRoot?.let { File(it, "dcim").absolutePath } ?: "/sdcard/DCIM"),
            "pictures" to (storeRoot?.let { File(it, "pictures").absolutePath } ?: "/sdcard/Pictures"),
            "music" to (storeRoot?.let { File(it, "music").absolutePath } ?: "/sdcard/Music"),
            "movies" to (storeRoot?.let { File(it, "movies").absolutePath } ?: "/sdcard/Movies"),
            "documents" to (storeRoot?.let { File(it, "documents").absolutePath } ?: "/sdcard/Documents")).forEach { (name, target) ->
            val link = f("root/storage/$name").toPath()
            if (!Files.exists(link, java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
                runCatching { Files.createSymbolicLink(link, Paths.get(target)) }
            }
        }
        listOf(".shortcuts", ".shortcuts/tasks", ".nibras/boot", "bin").forEach { f("root/$it").mkdirs() }

        // Android hides some /proc files from apps; tools like top need them.
        writeReplacing(f(".nibras/proc/loadavg"), "0.12 0.07 0.02 2/165 765\n")
        writeReplacing(f(".nibras/proc/stat"), guest(context, "proc-stat"))
        writeReplacing(f(".nibras/proc/uptime"), "124.08 932.80\n")
        writeReplacing(f(".nibras/proc/version"), "Linux version ${System.getProperty("os.version")} (nibras@android) #1 SMP PREEMPT\n")
        writeReplacing(f(".nibras/proc/vmstat"), guest(context, "proc-vmstat"))

        // Bundled helper scripts and the command booklet.
        runCatching {
            context.assets.list("payloads")?.filter { it.endsWith(".sh") || it.endsWith(".txt") || it.endsWith(".zip") }?.forEach { name ->
                val out = f("usr/local/share/nibras/$name")
                context.assets.open("payloads/$name").use { input -> out.outputStream().use { input.copyTo(it) } }
                if (name.endsWith(".sh")) chmod(out, "755".toInt(8))
            }
        }
    }

    /** Per-session files: localized motd/help and the phone bridge address. */
    fun refreshSessionFiles(context: Context, id: String, apiPort: Int, apiToken: String) {
        val root = dir(context, id)
        val etc = File(root, "etc/nibras").apply { mkdirs() }
        val version = runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: ""
        val envName = name(id)
        val banner = Banner.text(envName, DeviceAbi.label, version)
        writeReplacing(File(etc, "banner"), banner)
        writeReplacing(File(etc, "banner-meta"), "$envName · ${DeviceAbi.label} · $version\n")
        // Help lines only; nibras-login prints the width-aware banner first.
        writeReplacing(File(etc, "motd"), Banner.motdHelp(context, envName, DeviceAbi.label) + "\n")
        writeReplacing(File(etc, "lang"), guestLang(context) + "\n")
        writeReplacing(File(etc, "help"), context.getString(R.string.shell_help) + "\n")
        // Android environment for /system binaries run from Linux (getprop, logcat, cmd, pm …).
        val androidEnv = listOf("ANDROID_ROOT", "ANDROID_DATA", "ANDROID_ART_ROOT", "ANDROID_I18N_ROOT", "ANDROID_TZDATA_ROOT", "ANDROID_RUNTIME_ROOT",
            "BOOTCLASSPATH", "DEX2OATBOOTCLASSPATH", "SYSTEMSERVERCLASSPATH", "ANDROID_STORAGE", "EXTERNAL_STORAGE")
            .mapNotNull { k -> System.getenv(k)?.let { "$k=$it" } }
        writeReplacing(File(etc, "android-env"), androidEnv.joinToString("\n") + "\n")
        val api = File(etc, "api")
        writeReplacing(api, "NIBRAS_API_PORT=$apiPort\nNIBRAS_API_TOKEN=$apiToken\n")
        chmod(api, "600".toInt(8))
    }

    data class Launch(val exe: String, val args: Array<String>, val env: Array<String>, val cwd: String)

    /** Builds the PTY command for a session in [id]; [command] runs a script instead of a login shell. */
    fun guestLang(context: Context): String =
        Lang.current(context)

    /** Android-side helpers (Android shell sessions): banner + Shizuku shell. */
    fun prepareAndroidHome(context: Context) {
        val home = File(context.filesDir, "home")
        val bin = File(home, "bin").apply { mkdirs() }
        runCatching { exe(File(bin, "nibras-rish"), guest(context, "nibras-rish")) }
        runCatching { exe(File(bin, "pkg"), guest(context, "pkg")) }
        runCatching { exe(File(bin, "nibras-banner"), guest(context, "nibras-banner")) }
        runCatching { exe(File(bin, "nibras-num"), guest(context, "nibras-num")) }
        runCatching { writeReplacing(File(home, ".nibras/numbers-default.tsv").apply { parentFile?.mkdirs() }, guest(context, "numbers-default.tsv")) }
        runCatching { exe(File(bin, "nibras-explain"), guest(context, "nibras-explain")) }
        runCatching { exe(File(bin, "nibras-guard"), guest(context, "nibras-guard")) }
        for (data in listOf("explain.tsv", "explain-flags.tsv")) runCatching { writeReplacing(File(home, ".nibras/$data"), guest(context, data)) }
        // Bundled packs stay off PATH until `pkg install <name>` copies them to ~/bin.
        runCatching {
            val packs = File(home, ".nibras/packs").apply { mkdirs() }
            exe(File(packs, "nibras-show"), guest(context, "nibras-show"))
        }
        val version = runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: ""
        val abi = DeviceAbi.label
        runCatching { writeReplacing(File(home, ".nibras-banner"), Banner.text("Android", abi, version)) }
        runCatching { writeReplacing(File(home, ".nibras/banner-meta").apply { parentFile?.mkdirs() }, "Android · $abi · $version\n") }
        runCatching { writeReplacing(File(home, ".nibras-motd"), Banner.motdHelp(context, "Android", abi) + "\n") }
        writeAndroidRc(context)
    }

    /** Phone commands (nibras-* / termux-*) in the plain Android shell too, using toybox nc + base64. */
    fun refreshAndroidApi(context: Context, apiPort: Int, apiToken: String) {
        val home = File(context.filesDir, "home")
        val bin = File(home, "bin").apply { mkdirs() }
        exe(File(bin, "nibras-api"), guest(context, "nibras-api"))
        val conf = File(home, ".nibras/api").apply { parentFile?.mkdirs() }
        writeReplacing(conf, "NIBRAS_API_PORT=$apiPort\nNIBRAS_API_TOKEN=$apiToken\n")
        chmod(conf, "600".toInt(8))
        for (cmd in API_COMMANDS) for (prefix in listOf("termux-", "nibras-")) {
            val link = File(bin, "$prefix$cmd").toPath()
            runCatching { Files.deleteIfExists(link); Files.createSymbolicLink(link, Paths.get("nibras-api")) }
        }
        writeAndroidRc(context)
    }

    /**
     * Android 10+ forbids exec() of files in app data for apps targeting API 29+, so in the plain
     * Android shell every script in ~/bin is exposed as a shell function that runs it through sh.
     * mksh loads this for interactive shells via ENV; scripts can `. "$ENV"`.
     */
    fun writeAndroidRc(context: Context) {
        val home = File(context.filesDir, "home")
        val bin = File(home, "bin").apply { mkdirs() }
        installWork(context, bin, bin)
        val names = (API_COMMANDS.flatMap { listOf("termux-$it", "nibras-$it") } + (bin.list()?.toList() ?: emptyList())).distinct()
            .filter { n -> n.all { it.isLetterOrDigit() || it == '-' || it == '_' || it == '.' } }
        val rc = buildString {
            append("# Nibras Terminal: commands for the Android shell (generated)\n")
            append("NB=\"\$HOME/bin\"\n")
            for (n in names) {
                val target = if (n.startsWith("termux-") || (n.startsWith("nibras-") && n.removePrefix("nibras-") in API_COMMANDS)) "nibras-api" else n
                // nibras-api reads its command name from $0, so pass it explicitly when run through sh
                if (target == "nibras-api" && n != "nibras-api") append("$n() { sh \"\$NB/nibras-api\" ${n.removePrefix("termux-").removePrefix("nibras-")} \"\$@\"; }\n")
                else if (n == "nibras-work") append("nibras-work() { sh \"\$NB/nibras-work\" \"\$@\"; }\n")
                else if (n in WORK_SHORT) append("$n() { sh \"\$NB/nibras-work\" $n \"\$@\"; }\n")
                else append("$n() { sh \"\$NB/$n\" \"\$@\"; }\n")
            }
            append(runCatching { guest(context, "android-fns.sh") }.getOrDefault(""))
        }
        val langFn = "lang() { sh \"\$NB/nibras-api\" lang \"\$@\"; }\ndil() { lang \"\$@\"; }\n"
        val user = "[ -r \"\$HOME/.nibras/android-rc.local\" ] && . \"\$HOME/.nibras/android-rc.local\"\n"
        runCatching { writeReplacing(File(home, ".nibras/android-rc").apply { parentFile?.mkdirs() }, rc + langFn + user) }
    }

    fun launch(context: Context, id: String, command: List<String>? = null, extraEnv: List<String> = emptyList()): Launch {
        val home = File(context.filesDir, "home").apply { mkdirs() }
        val tmp = File(context.cacheDir, "proot-tmp").apply { mkdirs() }
        val lang = "LANG=C.UTF-8"
        val term = "TERM=xterm-256color"
        if (id == ANDROID || !isReady(context, id)) {
            runCatching { prepareAndroidHome(context) }
            val start = extraEnv.firstOrNull { it.startsWith("NIBRAS_START_DIR=") }?.substringAfter('=')?.takeIf { File(it).isDirectory }
            val args = if (command != null) arrayOf("sh", "-c", ". \"\$ENV\" 2>/dev/null; " + command.joinToString(" ") { quote(it) })
                else arrayOf("sh", "-c", "sh \"\$HOME/bin/nibras-banner\" 2>/dev/null || cat \"\$HOME/.nibras-banner\" 2>/dev/null; cat \"\$HOME/.nibras-motd\" 2>/dev/null; exec /system/bin/sh -i")
            return Launch(
                "/system/bin/sh", args,
                (listOf("HOME=${home.absolutePath}", "TMPDIR=${tmp.absolutePath}", term, lang, "COLORTERM=truecolor",
                    "PATH=${home.absolutePath}/bin:/system/bin:/system/xbin", "ANDROID_ROOT=/system", "ANDROID_DATA=/data", "NIBRAS_ENV=android", "ENV=${home.absolutePath}/.nibras/android-rc") + extraEnv).toTypedArray(),
                start ?: home.absolutePath,
            )
        }
        val native = nativeDir(context)
        val root = dir(context, id)
        val proot = File(native, "libproot.so").absolutePath
        val args = mutableListOf(
            proot, "--kill-on-exit", "--link2symlink", "--sysvipc", "-L", "-0",
            "-r", root.absolutePath, "-w", "/root",
            "-b", "/dev", "-b", "/proc", "-b", "/sys",
            "-b", "/dev/urandom:/dev/random",
            "-b", "/proc/self/fd:/dev/fd",
            "-b", "/proc/self/fd/0:/dev/stdin",
            "-b", "/proc/self/fd/1:/dev/stdout",
            "-b", "/proc/self/fd/2:/dev/stderr",
            "-b", "${File(root, "tmp").absolutePath}:/dev/shm",
        )
        for (name in listOf("loadavg", "stat", "uptime", "version", "vmstat")) {
            if (!File("/proc/$name").canRead()) {
                args += listOf("-b", "${File(root, ".nibras/proc/$name").absolutePath}:/proc/$name")
            }
        }
        for (sys in listOf("/system", "/apex", "/vendor", "/linkerconfig/ld.config.txt")) {
            if (File(sys).exists()) args += listOf("-b", sys)
        }
        val shared = Environment.getExternalStorageDirectory()
        if (shared.isDirectory) {
            args += listOf("-b", "${shared.absolutePath}:/sdcard", "-b", "/storage")
        }
        context.getExternalFilesDir(null)?.let { ext ->
            ext.mkdirs()
            args += listOf("-b", "${ext.absolutePath}:/root/storage/nibras")
        }
        runtimeHome(context, "runtime-python", "bin/python3")?.let { args += listOf("-b", "${it.absolutePath}:/opt/python") }
        runtimeHome(context, "runtime-node", "bin/node")?.let { args += listOf("-b", "${it.absolutePath}:/opt/node") }

        args += listOf(
            "/usr/bin/env", "-i",
            "HOME=/root", "USER=root", "LOGNAME=root", term, "COLORTERM=truecolor", lang,
            "PATH=/root/bin:/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin:/opt/python/bin:/opt/node/bin",
            "TMPDIR=/tmp", "NIBRAS_ENV=${name(id).lowercase()}", "NIBRAS_ABI=${DeviceAbi.current}",
            "ANDROID_ROOT=/system", "ANDROID_DATA=/data",
        )
        args += extraEnv
        args += listOf(
            "/usr/local/bin/nibras-login",
        )
        if (command != null) args += command

        val env = mutableListOf(
            "PROOT_TMP_DIR=${tmp.absolutePath}",
            "PROOT_LOADER=${File(native, "libproot-loader.so").absolutePath}",
            "LD_LIBRARY_PATH=${native.absolutePath}",
            "HOME=${home.absolutePath}", term, lang, "PATH=/system/bin:/system/xbin",
            "ANDROID_ROOT=/system", "ANDROID_DATA=/data",
        )
        val loader32 = File(native, "libproot-loader32.so")
        if (loader32.isFile) env += "PROOT_LOADER_32=${loader32.absolutePath}"
        return Launch(proot, args.toTypedArray(), env.toTypedArray(), root.absolutePath)
    }

    fun hasSharedStorage(context: Context): Boolean =
        if (com.nibras.terminal.Channel.store) true // scoped app storage, not all-files access
        else if (Build.VERSION.SDK_INT >= 30) Environment.isExternalStorageManager()
        else context.checkSelfPermission(android.Manifest.permission.WRITE_EXTERNAL_STORAGE) == android.content.pm.PackageManager.PERMISSION_GRANTED

    fun scopedStorageDir(context: Context): File =
        File(context.getExternalFilesDir(null), "storage").apply { mkdirs() }

    /** Directory inside an unpacked runtime archive that contains [marker] (e.g. bin/python3). */
    fun runtimeHome(context: Context, id: String, marker: String): File? {
        val base = File(context.filesDir, "unpacked/$id")
        if (!base.isDirectory) return null
        if (File(base, marker).exists()) return base
        return base.listFiles()?.firstOrNull { File(it, marker).exists() }
    }

    /** Host path of the default environment's /root (for ~/.shortcuts, ~/.nibras, share). */
    fun homeOf(context: Context, id: String = pick(context, null)): File =
        if (id == ANDROID) File(context.filesDir, "home").apply { mkdirs() } else File(dir(context, id), "root")

    private fun addAndroidGroups(group: File) {
        if (!group.isFile) return
        val text = group.readText()
        if (text.contains("aid_inet")) return
        val appId = android.os.Process.myUid() % 100000
        val extra = buildString {
            append("aid_inet:x:3003:root\n")
            append("aid_net_raw:x:3004:root\n")
            append("aid_everybody:x:9997:root\n")
            append("aid_u0_a${appId - 10000}:x:$appId:root\n")
            append("aid_u0_a${appId - 10000}_cache:x:${appId + 10000}:root\n")
            append("aid_all_a${appId - 10000}:x:${appId + 40000}:root\n")
        }
        writeReplacing(group, text.trimEnd('\n') + "\n" + extra)
    }


    /** Phone DNS first, then public resolvers. Written into every rootfs. */
    private fun resolvConf(context: Context): String {
        val servers = linkedSetOf<String>()
        runCatching {
            val cm = context.getSystemService(android.content.Context.CONNECTIVITY_SERVICE)
                as? android.net.ConnectivityManager
            cm?.allNetworks?.forEach { n ->
                cm.getLinkProperties(n)?.dnsServers?.forEach { addr ->
                    addr.hostAddress?.let { if (it.isNotBlank()) servers += it }
                }
            }
        }
        if (servers.isEmpty()) {
            File("/etc/resolv.conf").takeIf { it.isFile }?.readLines()?.forEach { line ->
                val t = line.trim()
                if (t.startsWith("nameserver ")) {
                    val ip = t.substringAfter("nameserver ").trim()
                    if (ip.isNotBlank()) servers += ip
                }
            }
        }
        servers += "8.8.8.8"
        servers += "1.1.1.1"
        return servers.take(4).joinToString("") { "nameserver $it\n" }
    }

    private fun writeReplacing(file: File, text: String) {
        file.parentFile?.mkdirs()
        val path = file.toPath()
        if (Files.isSymbolicLink(path)) Files.delete(path)
        file.writeText(text)
    }

    /** nibras-work plus short names. An existing short name (font, edit, …) is left alone. */
    private fun installWork(context: Context, bin: File, shortDir: File) {
        shortDir.mkdirs()
        runCatching { exe(File(bin, "nibras-work"), guest(context, "nibras-work")) }
        val same = bin.absolutePath == shortDir.absolutePath
        val target = if (same) "nibras-work" else "/usr/local/bin/nibras-work"
        for (cmd in WORK_SHORT) runCatching {
            if (cmd == "test" || cmd == "env" || cmd == "sync" || cmd == "zip" || cmd == "fmt") return@runCatching
            val link = File(shortDir, cmd).toPath()
            if (!Files.exists(link, java.nio.file.LinkOption.NOFOLLOW_LINKS))
                Files.createSymbolicLink(link, Paths.get(target))
        }
    }

    private fun exe(file: File, text: String) {
        writeReplacing(file, text)
        chmod(file, "755".toInt(8))
    }

    fun chmod(file: File, mode: Int) {
        runCatching { android.system.Os.chmod(file.absolutePath, mode) }
    }

    private fun guest(context: Context, name: String): String =
        context.assets.open("guest/$name").bufferedReader().use { it.readText() }

    /** Phone commands served by [com.nibras.terminal.api.ApiBridge]; each gets termux-* and nibras-* names. */
    val API_COMMANDS = listOf(
        "battery-status", "clipboard-get", "clipboard-set", "toast", "vibrate", "tts-speak",
        "notification", "notification-list", "notification-remove", "wake-lock", "wake-unlock",
        "share", "wifi-connectioninfo", "torch", "brightness", "volume", "camera-info",
        "microphone-record", "location", "sensor", "fingerprint", "download", "setup-storage",
        "open-url", "open", "info", "media-player", "contact-list", "call-log", "sms-list", "sms-send",
        "reload-settings", "new-session", "edit", "files", "hosts", "dialog", "storage-get", "job-scheduler",
        "audio-info", "telephony-deviceinfo", "wifi-scaninfo", "wallpaper", "camera-photo", "speech-to-text",
        "telephony-call", "media-scan", "infrared-transmit", "telephony-cellinfo", "keystore", "nfc", "prayer-alarm", "media-builder", "env-install",
        "infrared-frequencies", "notification-channel", "sms-inbox", "tts-engines", "wifi-enable", "api-start", "api-stop",
        "install-apk", "env-list", "env-open", "environments", "lang", "apps", "install-apks", "res-edit",
        "saf-managedir", "saf-dirs", "saf-ls", "saf-stat", "saf-read", "saf-write", "saf-mkdir", "saf-create", "saf-rm",
        "storage-put", "crypt", "remote-server", "widget-refresh", "app-data",
    )

    /** Termux core tools served by assets/guest/nibras-tools (termux-* and nibras-* names). */
    val TOOL_COMMANDS = listOf("change-repo", "fix-shebang", "backup", "restore", "reset", "info", "setup-package-manager", "am", "x11")
    val ANDROID_WRAPPERS = listOf("getprop", "logcat", "cmd", "pm", "settings", "dumpsys", "wm", "input", "svc")

    /** Toolkit commands (assets/guest/nibras-kit). "download" replaces the old Android-only nibras-download. */
    val KIT_COMMANDS = listOf(
        "video", "audio", "image", "pdf", "download", "web", "py", "backup", "snapshot", "net", "share", "webterm",
        "qr", "ocr", "llm", "quran", "hadith", "prayer", "games", "ask", "explain", "recipes", "fix", "trash",
        "clip", "notes", "vault", "record", "cron", "plugin", "hs", "sysinfo", "monitor", "office", "media",
        "lang", "run", "rtl", "restore", "pin", "servers",
    )
    /** Look & feel commands (nibras-look): colored text, themes, fonts, prompt, banner, keys… */
    val LOOK_COMMANDS = listOf(
        "color", "colors", "ccat", "theme", "font", "cursor", "wallpaper", "background", "bell", "margin", "fullscreen",
        "prompt", "banner", "keys", "motd", "aliases", "reset-look", "customize", "look",
    )
    /** Short names of nibras-work. Last on PATH. Never shadow test, env, sync, zip, fmt, or an existing short name such as font. */
    val WORK_SHORT = listOf(
        "use", "here", "jump", "mark", "goto", "title", "layout", "palette", "hist", "again", "snip", "todo",
        "dotenv", "pretty", "check", "alert", "disk", "large", "clean", "pack", "alike", "open", "pick", "saf",
        "opacity", "quiet", "health", "crash", "hostfp", "sayit", "clone", "gdiff", "cmsg", "gpush", "apkbuild",
        "signapk", "installapk", "logmine", "pyfile", "runweb", "panes", "lesson", "moveto", "homebak",
        "homerestore", "daily", "pingdown", "sendtext", "scan", "shrinkpic", "trimaudio", "voicenote",
        "themehere", "links", "abbr", "hold", "qs", "incognito", "jobtest",
    )
    val LANG_WORDS = listOf(
        "az", "AZ", "en", "EN", "tr", "TR", "ru", "RU", "ar", "AR", "fa", "ur", "ms", "fr", "de", "es", "pt", "it", "zh", "ja", "ko", "hi", "bn",
        "dil", "dili", "Dil", "DIL", "yukle", "yüklə", "yükle", "YUKLE", "language", "english", "English", "türkçe", "Türkçe", "azərbaycan", "Azərbaycan",
        "azerbaycan", "русский", "Русский", "العربية", "تحميل", "اللغة", "فارسی", "اردو", "français", "deutsch", "español", "中文", "日本語", "한국어", "हिन्दी", "বাংলা",
    )

    fun quote(value: String) = "'" + value.replace("'", "'\\''") + "'"
}
