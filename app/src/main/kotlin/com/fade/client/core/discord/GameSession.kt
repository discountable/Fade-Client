package com.fade.client.core.discord

import android.content.Context
import android.os.Environment
import android.os.Process
import com.fade.client.core.game.GameLoader
import com.fade.client.core.minecraft.Edition
import com.fade.client.core.servers.ServerStore
import java.io.File
import java.util.regex.Pattern

/**
 * Live snapshot of what Minecraft is doing inside Fade.
 *
 * Server selected by Fade is exact. A server joined from Minecraft's own menu is discovered
 * best-effort from the current Bedrock log. Local worlds are inferred from recent writes.
 */
object GameSession {
    @Volatile var inGame = false; private set
    @Volatile var edition: Edition? = null; private set
    @Volatile var version: String? = null; private set
    @Volatile var startedAt = 0L; private set

    @Volatile private var target: Pair<String, Int>? = null
    @Volatile private var detectedTarget: Pair<String, Int>? = null
    @Volatile var currentFps: Int = 0; private set
    @Volatile var boostActive: Boolean = false; private set

    private var lastLogScan = 0L
    private var lastDetectedAt = 0L

    fun launching(edition: Edition, host: String?, port: Int) {
        this.edition = edition
        target = host?.let { it to port }
        detectedTarget = null
        lastDetectedAt = 0L
    }

    fun windowOpened() {
        inGame = true
        startedAt = System.currentTimeMillis()
        version = GameLoader.current?.versionName
        currentFps = 0
        boostActive = false
        lastLogScan = 0L
    }

    fun windowClosed() {
        inGame = false
        target = null
        detectedTarget = null
        startedAt = 0L
        currentFps = 0
        boostActive = false
    }

    fun updateFps(value: Int) {
        currentFps = value.coerceIn(0, 1000)
    }

    fun setBoostActive(value: Boolean) {
        boostActive = value
    }

    fun serverName(): String? = serverTarget()?.let { (host, port) ->
        ServerStore.items.firstOrNull { it.host.equals(host, true) && it.port == port }?.name ?: host
    }

    fun serverAddress(): String? = serverTarget()?.let { (host, port) ->
        if (port == 19132) host else "$host:$port"
    }

    fun hasServer(): Boolean = serverTarget() != null

    private fun serverTarget(): Pair<String, Int>? = target ?: detectedTarget

    /**
     * Called by RPC at a low frequency. This catches servers launched from Minecraft's own menu
     * without requiring root or packet interception.
     */
    fun refreshDetectedServer(ctx: Context) {
        if (!inGame || target != null) return
        val now = System.currentTimeMillis()
        if (now - lastLogScan < 5000L) return
        lastLogScan = now

        val root = ctx.getExternalFilesDir(null)?.let { File(it, "games/com.mojang") } ?: return
        val candidates = buildList {
            add(File(root, "logs/latest.log"))
            File(root, "logs").listFiles()
                ?.filter { it.isFile && it.extension.equals("log", true) }
                ?.sortedByDescending { it.lastModified() }
                ?.take(3)
                ?.forEach(::add)
        }.distinctBy { it.absolutePath }

        val patterns = listOf(
            Pattern.compile("""(?i)(?:connected|connecting|connect(?:ed)?).*?(?:server|remote).*?([a-z0-9][a-z0-9._-]{1,253})(?::(\d{2,5}))?"""),
            Pattern.compile("""(?i)(?:server|remote)\s*(?:address|ip|host)?\s*[:=]\s*([a-z0-9][a-z0-9._-]{1,253})(?::(\d{2,5}))?""")
        )

        for (file in candidates) {
            if (!file.exists() || file.lastModified() < startedAt) continue
            val text = runCatching {
                file.inputStream().bufferedReader().use { it.readText().takeLast(192 * 1024) }
            }.getOrNull() ?: continue

            for (pattern in patterns) {
                val matcher = pattern.matcher(text)
                var found: Pair<String, Int>? = null
                while (matcher.find()) {
                    val host = matcher.group(1)?.trim()?.trimEnd('.') ?: continue
                    if (host.equals("server", true) || host.equals("localhost", true)) continue
                    val port = matcher.group(2)?.toIntOrNull() ?: 19132
                    if (port in 1..65535) found = host to port
                }
                if (found != null) {
                    detectedTarget = found
                    lastDetectedAt = now
                    return
                }
            }
        }

        if (detectedTarget != null && now - lastDetectedAt > 20_000L) detectedTarget = null
    }

    /** Folders that can hold Minecraft's data: Fade's own (where the in-app game lives) and the legacy shared one. */
    private fun mojangRoots(ctx: Context): List<File> = listOfNotNull(
        ctx.getExternalFilesDir(null)?.let { File(it, "games/com.mojang") },
        runCatching { File(Environment.getExternalStorageDirectory(), "games/com.mojang") }.getOrNull()
    ).filter { it.isDirectory }

    /** Everything we are allowed to read where a world could be saved. */
    private fun scanRoots(ctx: Context): List<File> =
        (mojangRoots(ctx) + listOfNotNull(ctx.getExternalFilesDir(null), ctx.filesDir))
            .distinctBy { it.absolutePath }
            .filter { it.isDirectory }

    private val skipDirs = setOf("db", "logs", "cache", "behavior_packs", "resource_packs", "skin_packs")

    @Volatile private var worldCache: Pair<Long, List<File>> = 0L to emptyList()

    /**
     * Every folder that looks like a world (it holds levelname.txt or level.dat), wherever this Minecraft
     * version keeps them: the search goes a few levels deep instead of trusting one fixed path.
     */
    private fun findWorlds(ctx: Context, useCache: Boolean = true): List<File> {
        val now = System.currentTimeMillis()
        if (useCache && now - worldCache.first < 20_000L) return worldCache.second
        val out = ArrayList<File>()
        val seen = HashSet<String>()
        var visited = 0
        for (root in scanRoots(ctx)) {
            val queue = ArrayDeque<Pair<File, Int>>()
            queue.add(root to 0)
            while (queue.isNotEmpty() && visited < 3000) {
                val (dir, depth) = queue.removeFirst()
                visited++
                if (!seen.add(dir.absolutePath)) continue
                if (File(dir, "levelname.txt").exists() || File(dir, "level.dat").exists()) { out.add(dir); continue }
                if (depth >= 6) continue
                dir.listFiles()?.forEach { c ->
                    if (c.isDirectory && c.name !in skipDirs) queue.add(c to depth + 1)
                }
            }
        }
        worldCache = now to out
        return out
    }

    private fun worldActivity(world: File): Long = maxOf(
        File(world, "level.dat").lastModified(),
        File(world, "levelname.txt").lastModified(),
        world.lastModified(),
        newestIn(File(world, "db"))
    )

    private fun worldName(dir: File): String =
        runCatching { File(dir, "levelname.txt").readText().trim() }.getOrNull()?.takeIf { it.isNotEmpty() } ?: dir.name

    /** Name of a local world that has written data since this game session started. */
    fun currentWorld(ctx: Context): String? {
        if (!inGame || hasServer()) return null

        var best: File? = null
        var bestTime = 0L
        for (world in findWorlds(ctx)) {
            val t = worldActivity(world)
            if (t >= startedAt - 5000L && t > bestTime) {
                best = world
                bestTime = t
            }
        }
        return best?.let(::worldName)
    }

    private fun newestIn(dir: File): Long =
        dir.listFiles()?.maxOfOrNull { it.lastModified() } ?: 0L

    private fun tree(dir: File, depth: Int, indent: String, sb: StringBuilder, budget: IntArray) {
        if (depth > 3) return
        dir.listFiles()?.sortedBy { it.name }?.forEach { f ->
            if (budget[0]-- <= 0) return
            sb.appendLine("$indent${f.name}${if (f.isDirectory) "/" else " (${f.length()}B)"}")
            if (f.isDirectory) tree(f, depth + 1, "$indent  ", sb, budget)
        }
    }

    /**
     * Writes everything the detection can see to Android/data/<fade>/files/rpc_debug.txt and returns a one-line
     * summary. Used to find out why a world or server is not recognised. Blocking: call it off the main thread.
     */
    fun debugReport(ctx: Context): String {
        val now = System.currentTimeMillis()
        fun rel(t: Long) = if (t <= 0L) "never" else "${(t - startedAt) / 1000}s"
        val sb = StringBuilder()
        sb.appendLine("inGame=$inGame version=$version edition=$edition startedAgo=${(now - startedAt) / 1000}s")
        sb.appendLine("fadeServer=$target logServer=$detectedTarget")

        val roots = scanRoots(ctx)
        sb.appendLine("roots=${roots.map { it.absolutePath }}")
        val worlds = findWorlds(ctx, useCache = false)
        var newest = 0L
        var newestName = "-"
        worlds.forEach { w ->
            val t = worldActivity(w)
            val name = worldName(w)
            sb.appendLine("world '$name' at ${w.absolutePath}: level.dat=${rel(File(w, "level.dat").lastModified())} " +
                "db=${rel(newestIn(File(w, "db")))} dir=${rel(w.lastModified())}  (vs session start)")
            if (t > newest) { newest = t; newestName = name }
        }
        if (worlds.isEmpty()) sb.appendLine("no world folder found under the roots")

        // Folder layout (3 levels) so we can see where this Minecraft version really saves things.
        roots.forEach { r ->
            sb.appendLine("--- tree of ${r.absolutePath} ---")
            tree(r, 1, "  ", sb, intArrayOf(150))
        }

        // Lines the game printed to logcat about connections/worlds (own process only, no permission needed).
        val lines = runCatching {
            val p = ProcessBuilder("logcat", "-d", "-v", "brief", "-t", "4000", "--pid=${Process.myPid()}")
                .redirectErrorStream(true).start()
            val out = p.inputStream.bufferedReader().readLines()
            if (!p.waitFor(3, java.util.concurrent.TimeUnit.SECONDS)) p.destroyForcibly()
            out
        }.getOrDefault(emptyList())
        val interesting = Regex("(?i)connect|join|server|world|level|realm|raknet|address|host")
        val picked = lines.filter { interesting.containsMatchIn(it) }.takeLast(150)
        sb.appendLine("--- logcat: ${lines.size} lines, ${picked.size} matching ---")
        picked.forEach { sb.appendLine(it.take(220)) }

        runCatching { File(ctx.getExternalFilesDir(null), "rpc_debug.txt").writeText(sb.toString()) }

        return "worlds=${worlds.size} newest='$newestName' ${rel(newest)} after start, roots=${roots.size}, " +
            "logcat=${picked.size}/${lines.size}"
    }
}
