package com.example.desktop

import com.example.game.GameScreen
import com.example.game.HudSnapshot
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.Closeable
import java.io.EOFException
import java.io.IOException
import java.io.RandomAccessFile
import java.net.StandardProtocolFamily
import java.net.UnixDomainSocketAddress
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.SocketChannel
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import java.util.Properties
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Lightweight, zero-dependency Discord Rich Presence (IPC) client for PC Desktop.
 * Connects to the locally running Discord desktop app over named pipes (Windows)
 * or Unix domain sockets (Linux/macOS) and publishes live gameplay status & icon.
 */
class DiscordPresence : Closeable {
    private data class PresencePayload(
        val details: String,
        val state: String,
    )

    private val properties = loadBundledProperties()
    private val defaultClientId = (
        System.getenv("NEXIS_DISCORD_CLIENT_ID")
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?: properties.getProperty("client_id", "").trim()
        )
    private val largeImageKey = properties.getProperty("large_image", "nexi_icon").trim()
        .ifEmpty { "nexi_icon" }
    private val largeImageUrl = properties.getProperty("large_image_url", "").trim()
    private val largeText = properties.getProperty("large_text", "Nexi's Playground").trim()
        .ifEmpty { "Nexi's Playground" }

    private val userIdFilePath: Path = resolveUserIdFilePath()
    private val sessionStartEpochSec: Long = System.currentTimeMillis() / 1000L

    private val _clientId = MutableStateFlow(loadPersistedClientId() ?: defaultClientId)
    val clientId: StateFlow<String> = _clientId.asStateFlow()

    private val _status = MutableStateFlow(initialStatusFor(_clientId.value))
    val status: StateFlow<String> = _status.asStateFlow()

    private val running = AtomicBoolean(false)
    private val wakeLock = Object()

    @Volatile
    private var desiredPayload = PresencePayload(
        details = "In Title Lobby",
        state = "Preparing for battle",
    )

    @Volatile
    private var lastSentPayload: PresencePayload? = null

    @Volatile
    private var lastSentAtMs: Long = 0L

    @Volatile
    private var activeTransport: IpcTransport? = null

    private var workerThread: Thread? = null

    fun start() {
        if (!running.compareAndSet(false, true)) return
        workerThread = Thread(::runLoop, "Nexi-Discord-IPC").apply {
            isDaemon = true
            start()
        }
    }

    fun updateFromHud(hud: HudSnapshot) {
        val next = when (hud.screen) {
            GameScreen.TITLE -> PresencePayload(
                details = "In Title Lobby",
                state = "Hero: ${hud.hero.displayName} • ${hud.difficulty.label}",
            )
            GameScreen.PLAYING -> PresencePayload(
                details = "${hud.hero.displayName} • Wave ${hud.wave} (Lv.${hud.level})",
                state = if (hud.bossName != null) {
                    "Boss Fight: ${hud.bossName}"
                } else {
                    "${hud.floorThemeName} • ${hud.kills} kills"
                },
            )
            GameScreen.SHOP -> PresencePayload(
                details = "${hud.hero.displayName} • Wave ${hud.wave} Shop",
                state = "${hud.gold} Gold • ${hud.kills} kills",
            )
            GameScreen.LEVEL_UP, GameScreen.SHRINE_BLESSING -> PresencePayload(
                details = "${hud.hero.displayName} • Wave ${hud.wave}",
                state = "Choosing upgrade (Lv.${hud.level})",
            )
            GameScreen.PAUSED -> PresencePayload(
                details = "${hud.hero.displayName} • Paused",
                state = "Wave ${hud.wave} • ${hud.kills} kills",
            )
            GameScreen.GAME_OVER -> PresencePayload(
                details = "Fell on Wave ${hud.wave}",
                state = "${hud.hero.displayName} • ${hud.kills} kills",
            )
            GameScreen.VICTORY -> PresencePayload(
                details = "Victory! Cleared Wave ${hud.wave}",
                state = "${hud.hero.displayName} • ${hud.kills} kills",
            )
        }

        if (next != desiredPayload) {
            desiredPayload = next
            synchronized(wakeLock) {
                wakeLock.notifyAll()
            }
        }
    }

    fun saveClientId(rawId: String) {
        val cleaned = rawId.trim()
        runCatching {
            Files.createDirectories(userIdFilePath.parent)
            if (cleaned.isEmpty()) {
                Files.deleteIfExists(userIdFilePath)
            } else {
                Files.writeString(userIdFilePath, cleaned, StandardCharsets.UTF_8)
            }
        }
        val effective = cleaned.ifEmpty { defaultClientId }
        _clientId.value = effective
        _status.value = initialStatusFor(effective)
        lastSentPayload = null
        closeTransport()
        synchronized(wakeLock) {
            wakeLock.notifyAll()
        }
    }

    override fun close() {
        if (!running.compareAndSet(true, false)) return
        closeTransport()
        synchronized(wakeLock) {
            wakeLock.notifyAll()
        }
        workerThread?.interrupt()
        workerThread = null
    }

    private fun runLoop() {
        var connectedClientId: String? = null
        while (running.get()) {
            val activeId = _clientId.value.trim()
            if (!isValidClientId(activeId)) {
                closeTransport()
                connectedClientId = null
                _status.value = initialStatusFor(activeId)
                waitBriefly(2500L)
                continue
            }

            if (activeTransport == null || connectedClientId != activeId) {
                closeTransport()
                connectedClientId = null
                val opened = openDiscordTransport()
                if (opened == null) {
                    _status.value = "Waiting for Discord app"
                    waitBriefly(5000L)
                    continue
                }
                val handshakeErr = performHandshake(opened, activeId)
                if (handshakeErr != null) {
                    runCatching { opened.close() }
                    _status.value = handshakeErr
                    waitBriefly(6000L)
                    continue
                }
                activeTransport = opened
                connectedClientId = activeId
                lastSentPayload = null
                _status.value = "Connected to Discord"
            }

            val transport = activeTransport ?: continue
            val current = desiredPayload
            val nowMs = System.currentTimeMillis()
            val needsUpdate = current != lastSentPayload && (lastSentPayload == null || nowMs - lastSentAtMs >= 1800L)
            if (needsUpdate) {
                val ok = sendActivity(transport, current)
                if (ok) {
                    lastSentPayload = current
                    lastSentAtMs = nowMs
                    _status.value = "Connected to Discord"
                } else {
                    closeTransport()
                    connectedClientId = null
                    _status.value = "Waiting for Discord app"
                    waitBriefly(3000L)
                    continue
                }
            }

            waitBriefly(1800L)
        }
        closeTransport()
    }

    private fun waitBriefly(ms: Long) {
        synchronized(wakeLock) {
            if (running.get()) {
                runCatching { wakeLock.wait(ms) }
            }
        }
    }

    private fun closeTransport() {
        val t = activeTransport
        activeTransport = null
        if (t != null) {
            runCatching { t.close() }
        }
    }

    private fun performHandshake(transport: IpcTransport, appId: String): String? {
        val json = """{"v":1,"client_id":"${escapeJson(appId)}"}"""
        return runCatching {
            transport.writeFrame(OP_HANDSHAKE, json)
            val reply = transport.readFrame()
            if (reply.op == OP_CLOSE || reply.payload.contains("\"evt\":\"ERROR\"")) {
                extractDiscordError(reply.payload) ?: "Discord rejected App ID"
            } else {
                null
            }
        }.getOrElse { "Waiting for Discord app" }
    }

    private fun extractDiscordError(payload: String): String? {
        val marker = "\"message\":\""
        val start = payload.indexOf(marker)
        if (start < 0) return null
        val from = start + marker.length
        val end = payload.indexOf('"', from)
        if (end <= from) return null
        val msg = payload.substring(from, end).trim()
        return if (msg.isEmpty()) null else "Discord: $msg"
    }

    private fun sendActivity(transport: IpcTransport, payload: PresencePayload): Boolean {
        val pid = ProcessHandle.current().pid()
        val nonce = UUID.randomUUID().toString()
        val resolvedLargeImage = if (largeImageUrl.startsWith("https://")) {
            largeImageUrl
        } else {
            largeImageKey
        }
        val json = buildString {
            append("""{"cmd":"SET_ACTIVITY","args":{"pid":""")
            append(pid)
            append(""","activity":{"details":"""")
            append(escapeJson(payload.details))
            append("""","state":"""")
            append(escapeJson(payload.state))
            append("""","timestamps":{"start":""")
            append(sessionStartEpochSec)
            append("""},"assets":{"large_image":"""")
            append(escapeJson(resolvedLargeImage))
            append("""","large_text":"""")
            append(escapeJson(largeText))
            append(""""},"instance":false}},"nonce":"""")
            append(nonce)
            append(""""}""")
        }
        return runCatching {
            transport.writeFrame(OP_FRAME, json)
            val reply = transport.readFrame()
            reply.op != OP_CLOSE && !reply.payload.contains("\"evt\":\"ERROR\"")
        }.getOrDefault(false)
    }

    private fun initialStatusFor(id: String): String {
        val trimmed = id.trim()
        return when {
            trimmed.isEmpty() -> "Needs Discord App ID"
            !isValidClientId(trimmed) -> "Invalid App ID (digits only)"
            else -> "Waiting for Discord app"
        }
    }

    private fun isValidClientId(id: String): Boolean {
        if (id.length !in 15..24) return false
        return id.all { it in '0'..'9' }
    }

    private fun loadPersistedClientId(): String? = runCatching {
        if (!Files.exists(userIdFilePath)) return@runCatching null
        Files.readString(userIdFilePath, StandardCharsets.UTF_8).trim().ifEmpty { null }
    }.getOrNull()

    private fun loadBundledProperties(): Properties {
        val props = Properties()
        runCatching {
            val stream = DiscordPresence::class.java.classLoader.getResourceAsStream("discord.properties")
                ?: Thread.currentThread().contextClassLoader.getResourceAsStream("discord.properties")
            stream?.use { props.load(it) }
        }
        return props
    }

    private fun resolveUserIdFilePath(): Path {
        val osName = System.getProperty("os.name").orEmpty().lowercase()
        val baseDir = if (osName.contains("win")) {
            val localAppData = System.getenv("LOCALAPPDATA")
            if (!localAppData.isNullOrBlank()) {
                Path.of(localAppData, "NexisPlayground")
            } else {
                Path.of(System.getProperty("user.home"), ".nexis_playground")
            }
        } else {
            Path.of(System.getProperty("user.home"), ".nexis_playground")
        }
        return baseDir.resolve("discord_client_id.txt")
    }

    private fun escapeJson(value: String): String = buildString(value.length + 8) {
        for (ch in value) {
            when (ch) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> append(ch)
            }
        }
    }

    private data class IpcFrame(val op: Int, val payload: String)

    private interface IpcTransport : Closeable {
        fun writeFrame(op: Int, json: String)
        fun readFrame(): IpcFrame
    }

    private class WindowsPipeTransport(
        private val pipe: RandomAccessFile,
    ) : IpcTransport {
        override fun writeFrame(op: Int, json: String) {
            val bytes = json.toByteArray(StandardCharsets.UTF_8)
            val packet = ByteBuffer.allocate(8 + bytes.size)
                .order(ByteOrder.LITTLE_ENDIAN)
                .putInt(op)
                .putInt(bytes.size)
                .put(bytes)
                .array()
            pipe.write(packet)
        }

        override fun readFrame(): IpcFrame {
            val header = ByteArray(8)
            pipe.readFully(header)
            val buf = ByteBuffer.wrap(header).order(ByteOrder.LITTLE_ENDIAN)
            val op = buf.int
            val len = buf.int
            if (len < 0 || len > MAX_FRAME_BYTES) {
                throw IOException("Invalid Discord IPC frame length: $len")
            }
            val body = ByteArray(len)
            pipe.readFully(body)
            return IpcFrame(op, String(body, StandardCharsets.UTF_8))
        }

        override fun close() {
            pipe.close()
        }
    }

    private class UnixSocketTransport(
        private val channel: SocketChannel,
    ) : IpcTransport {
        override fun writeFrame(op: Int, json: String) {
            val bytes = json.toByteArray(StandardCharsets.UTF_8)
            val buf = ByteBuffer.allocate(8 + bytes.size)
                .order(ByteOrder.LITTLE_ENDIAN)
                .putInt(op)
                .putInt(bytes.size)
                .put(bytes)
                .flip()
            while (buf.hasRemaining()) {
                channel.write(buf)
            }
        }

        override fun readFrame(): IpcFrame {
            val header = ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN)
            readFully(header)
            header.flip()
            val op = header.int
            val len = header.int
            if (len < 0 || len > MAX_FRAME_BYTES) {
                throw IOException("Invalid Discord IPC frame length: $len")
            }
            val body = ByteBuffer.allocate(len)
            readFully(body)
            return IpcFrame(op, String(body.array(), StandardCharsets.UTF_8))
        }

        private fun readFully(dst: ByteBuffer) {
            while (dst.hasRemaining()) {
                val read = channel.read(dst)
                if (read < 0) throw EOFException("Discord IPC socket closed")
            }
        }

        override fun close() {
            channel.close()
        }
    }

    private fun openDiscordTransport(): IpcTransport? {
        val osName = System.getProperty("os.name").orEmpty().lowercase()
        if (osName.contains("win")) {
            for (i in 0..9) {
                val opened = runCatching {
                    WindowsPipeTransport(RandomAccessFile("\\\\.\\pipe\\discord-ipc-$i", "rw"))
                }.getOrNull()
                if (opened != null) return opened
            }
            return null
        }

        val candidateDirs = listOfNotNull(
            System.getenv("XDG_RUNTIME_DIR"),
            System.getenv("TMPDIR"),
            System.getenv("TMP"),
            System.getenv("TEMP"),
            "/tmp",
        ).distinct()

        for (dir in candidateDirs) {
            for (suffix in listOf("", "/app/com.discordapp.Discord", "/snap.discord")) {
                for (i in 0..9) {
                    val path = Path.of(dir + suffix, "discord-ipc-$i")
                    if (!Files.exists(path)) continue
                    val ch = runCatching {
                        val addr = UnixDomainSocketAddress.of(path)
                        SocketChannel.open(StandardProtocolFamily.UNIX).apply {
                            connect(addr)
                        }
                    }.getOrNull()
                    if (ch != null) return UnixSocketTransport(ch)
                }
            }
        }
        return null
    }

    companion object {
        private const val OP_HANDSHAKE = 0
        private const val OP_FRAME = 1
        private const val OP_CLOSE = 2
        private const val MAX_FRAME_BYTES = 1024 * 1024
    }
}
