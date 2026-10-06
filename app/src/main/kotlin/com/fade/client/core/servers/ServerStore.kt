package com.fade.client.core.servers

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.mutableStateListOf
import org.json.JSONArray
import org.json.JSONObject
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.nio.ByteBuffer
import java.util.UUID
import kotlin.random.Random

class Server(val id: String, val name: String, val host: String, val port: Int)

/** Saved Bedrock servers. */
object ServerStore {
    private var sp: SharedPreferences? = null
    val items = mutableStateListOf<Server>()

    fun init(ctx: Context) {
        if (sp != null) return
        sp = ctx.getSharedPreferences("fade_servers", Context.MODE_PRIVATE)
        val raw = sp?.getString("servers", null) ?: return
        try {
            val a = JSONArray(raw)
            for (i in 0 until a.length()) {
                val o = a.getJSONObject(i)
                items += Server(o.getString("id"), o.getString("name"), o.getString("host"), o.optInt("port", 19132))
            }
        } catch (_: Exception) {
        }
    }

    private fun save() {
        val a = JSONArray()
        items.forEach { a.put(JSONObject().put("id", it.id).put("name", it.name).put("host", it.host).put("port", it.port)) }
        sp?.edit()?.putString("servers", a.toString())?.apply()
    }

    fun add(name: String, host: String, port: Int) {
        items += Server(UUID.randomUUID().toString(), name.trim(), host.trim(), port)
        save()
    }

    fun remove(s: Server) {
        items.remove(s)
        save()
    }
}

/** RakNet "unconnected ping" over UDP: returns the server's MOTD, player count and latency. */
object ServerPing {
    class Status(val motd: String, val online: Int, val max: Int, val version: String, val pingMs: Int)

    private val MAGIC = byteArrayOf(
        0x00, 0xFF.toByte(), 0xFF.toByte(), 0x00, 0xFE.toByte(), 0xFE.toByte(), 0xFE.toByte(), 0xFE.toByte(),
        0xFD.toByte(), 0xFD.toByte(), 0xFD.toByte(), 0xFD.toByte(), 0x12, 0x34, 0x56, 0x78
    )

    fun query(host: String, port: Int, timeoutMs: Int = 2500): Status? {
        return try {
            DatagramSocket().use { socket ->
                socket.soTimeout = timeoutMs
                val buf = ByteBuffer.allocate(33)
                buf.put(1.toByte())
                buf.putLong(System.currentTimeMillis())
                buf.put(MAGIC)
                buf.putLong(Random.nextLong())
                val addr = InetAddress.getByName(host)
                val t0 = System.nanoTime()
                socket.send(DatagramPacket(buf.array(), buf.position(), addr, port))
                val resp = DatagramPacket(ByteArray(2048), 2048)
                socket.receive(resp)
                val ms = ((System.nanoTime() - t0) / 1_000_000L).toInt().coerceAtLeast(1)
                val d = resp.data
                if (resp.length < 35 || d[0] != 0x1C.toByte()) return@use null
                val len = ((d[33].toInt() and 0xFF) shl 8) or (d[34].toInt() and 0xFF)
                val text = String(d, 35, len.coerceAtMost(resp.length - 35), Charsets.UTF_8)
                val p = text.split(";") // MCPE;motd;protocol;version;online;max;...
                Status(
                    motd = p.getOrElse(1) { "" },
                    online = p.getOrNull(4)?.toIntOrNull() ?: 0,
                    max = p.getOrNull(5)?.toIntOrNull() ?: 0,
                    version = p.getOrElse(3) { "" },
                    pingMs = ms
                )
            }
        } catch (_: Exception) {
            null
        }
    }
}
