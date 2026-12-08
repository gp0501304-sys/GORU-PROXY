package com.goru.proxy

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.net.InetSocketAddress
import java.net.Socket
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.net.ssl.SSLSocket
import javax.net.ssl.SSLSocketFactory

enum class ProxyProtocol { HTTP, HTTPS, SOCKS4, SOCKS5 }

data class ProxyProfile(
    val id: String,
    val name: String,
    val protocol: ProxyProtocol,
    val host: String,
    val port: Int,
    val username: String = "",
    val password: String = ""
)

data class ProxyTestResult(val success: Boolean, val message: String, val elapsedMs: Long)

object ProxyProfileStore {
    private const val PREFS = "goru_proxy_profiles"
    private const val KEY = "profiles"

    fun load(context: Context): List<ProxyProfile> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "[]") ?: "[]"
        val array = JSONArray(raw)
        return (0 until array.length()).mapNotNull { i ->
            runCatching {
                val o = array.getJSONObject(i)
                ProxyProfile(
                    o.getString("id"), o.getString("name"),
                    ProxyProtocol.valueOf(o.getString("protocol")),
                    o.getString("host"), o.getInt("port"),
                    o.optString("username"), SecretBox.decrypt(context, o.optString("password"))
                )
            }.getOrNull()
        }
    }

    fun save(context: Context, profiles: List<ProxyProfile>) {
        val array = JSONArray()
        profiles.forEach { p ->
            array.put(JSONObject().apply {
                put("id", p.id); put("name", p.name); put("protocol", p.protocol.name)
                put("host", p.host); put("port", p.port); put("username", p.username)
                put("password", SecretBox.encrypt(context, p.password))
            })
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, array.toString()).apply()
    }
}

private object SecretBox {
    private const val ALIAS = "goru_proxy_profile_key"

    private fun key(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(KeyGenParameterSpec.Builder(
            ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        ).setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setRandomizedEncryptionRequired(true).build())
        return generator.generateKey()
    }

    fun encrypt(context: Context, value: String): String {
        if (value.isEmpty()) return ""
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key())
        val iv = cipher.iv
        val encrypted = cipher.doFinal(value.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(iv + encrypted, Base64.NO_WRAP)
    }

    fun decrypt(context: Context, value: String): String {
        if (value.isEmpty()) return ""
        return runCatching {
            val bytes = Base64.decode(value, Base64.NO_WRAP)
            val iv = bytes.copyOfRange(0, 12)
            val encrypted = bytes.copyOfRange(12, bytes.size)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, iv))
            String(cipher.doFinal(encrypted), Charsets.UTF_8)
        }.getOrDefault("")
    }
}

object ProxyConnectionTester {
    private const val TEST_HOST = "example.com"
    private const val TEST_PORT = 443

    fun test(profile: ProxyProfile, timeoutMs: Int = 10000): ProxyTestResult {
        val start = System.currentTimeMillis()
        return try {
            require(profile.host.isNotBlank()) { "Proxy server is required" }
            require(profile.port in 1..65535) { "Port must be between 1 and 65535" }
            Socket().use { raw ->
                raw.connect(InetSocketAddress(profile.host, profile.port), timeoutMs)
                raw.soTimeout = timeoutMs
                val socket: Socket = if (profile.protocol == ProxyProtocol.HTTPS) {
                    val tlsSocket = (SSLSocketFactory.getDefault() as SSLSocketFactory)
                        .createSocket(raw, profile.host, profile.port, true) as SSLSocket
                    tlsSocket.also {
                        it.soTimeout = timeoutMs
                        it.startHandshake()
                    }
                } else raw
                socket.use { connected ->
                    when (profile.protocol) {
                        ProxyProtocol.HTTP, ProxyProtocol.HTTPS -> httpConnect(connected, profile)
                        ProxyProtocol.SOCKS4 -> socks4(connected, profile)
                        ProxyProtocol.SOCKS5 -> socks5(connected, profile)
                    }
                }
            }
            ProxyTestResult(true, "Proxy handshake successful", System.currentTimeMillis() - start)
        } catch (e: Exception) {
            ProxyTestResult(false, e.message ?: e.javaClass.simpleName, System.currentTimeMillis() - start)
        }
    }

    private fun httpConnect(socket: Socket, p: ProxyProfile) {
        val out = BufferedOutputStream(socket.getOutputStream())
        val auth = if (p.username.isNotEmpty()) {
            val token = Base64.encodeToString("${p.username}:${p.password}".toByteArray(), Base64.NO_WRAP)
            "Proxy-Authorization: Basic $token\\r\\n"
        } else ""
        out.write(("CONNECT $TEST_HOST:$TEST_PORT HTTP/1.1\\r\\nHost: $TEST_HOST:$TEST_PORT\\r\\n$authConnection: keep-alive\\r\\n\\r\\n").toByteArray(Charsets.US_ASCII))
        out.flush()
        val input = BufferedInputStream(socket.getInputStream())
        val status = readLine(input)
        if (!status.matches(Regex("HTTP/1\\.[01] 200(?: .*)?"))) {
            throw java.io.IOException("Proxy rejected CONNECT: $status")
        }
        while (true) {
            val line = readLine(input)
            if (line.isEmpty()) break
        }
    }

    private val authConnection = "Connection"

    private fun readLine(input: BufferedInputStream): String {
        val bytes = ArrayList<Byte>()
        while (bytes.size < 8192) {
            val b = input.read()
            if (b < 0) break
            if (b == 10) break
            if (b != 13) bytes.add(b.toByte())
        }
        return bytes.toByteArray().toString(Charsets.US_ASCII)
    }

    private fun socks4(socket: Socket, p: ProxyProfile) {
        val out = BufferedOutputStream(socket.getOutputStream())
        val user = p.username.toByteArray(Charsets.ISO_8859_1)
        val host = TEST_HOST.toByteArray(Charsets.US_ASCII)
        out.write(byteArrayOf(4, 1, (TEST_PORT shr 8).toByte(), TEST_PORT.toByte(), 0, 0, 0, 1))
        out.write(user); out.write(0)
        out.write(host); out.write(0); out.flush()
        val reply = readExact(socket, 8)
        if (reply[1].toInt() and 0xff != 90) throw java.io.IOException("SOCKS4 connection rejected (code ${reply[1].toInt() and 0xff})")
    }

    private fun socks5(socket: Socket, p: ProxyProfile) {
        val input = BufferedInputStream(socket.getInputStream())
        val out = BufferedOutputStream(socket.getOutputStream())
        val hasAuth = p.username.isNotEmpty()
        out.write(if (hasAuth) byteArrayOf(5, 2, 0, 2) else byteArrayOf(5, 1, 0))
        out.flush()
        val method = readExact(input, 2)
        if (method[0].toInt() != 5) throw java.io.IOException("Invalid SOCKS5 response")
        when (method[1].toInt() and 0xff) {
            0 -> Unit
            2 -> {
                val u = p.username.toByteArray(Charsets.UTF_8)
                val pw = p.password.toByteArray(Charsets.UTF_8)
                require(u.size in 1..255 && pw.size <= 255) { "SOCKS5 username/password must be at most 255 bytes" }
                out.write(byteArrayOf(1, u.size.toByte())); out.write(u)
                out.write(pw.size.toByte()); out.write(pw); out.flush()
                val auth = readExact(input, 2)
                if (auth[1].toInt() != 0) throw java.io.IOException("SOCKS5 username/password authentication failed")
            }
            255 -> throw java.io.IOException("SOCKS5 server offers no supported authentication method")
            else -> throw java.io.IOException("SOCKS5 selected an unsupported authentication method")
        }
        val host = TEST_HOST.toByteArray(Charsets.US_ASCII)
        out.write(byteArrayOf(5, 1, 0, 3, host.size.toByte())); out.write(host)
        out.write(byteArrayOf((TEST_PORT shr 8).toByte(), TEST_PORT.toByte())); out.flush()
        val head = readExact(input, 4)
        if (head[0].toInt() != 5 || head[1].toInt() != 0) {
            throw java.io.IOException("SOCKS5 connection failed (code ${head[1].toInt() and 0xff})")
        }
        val addressLength = when (head[3].toInt() and 0xff) {
            1 -> 4
            4 -> 16
            3 -> readExact(input, 1)[0].toInt() and 0xff
            else -> throw java.io.IOException("Invalid SOCKS5 address type")
        }
        readExact(input, addressLength + 2)
    }

    private fun readExact(socket: Socket, count: Int): ByteArray = readExact(BufferedInputStream(socket.getInputStream()), count)

    private fun readExact(input: BufferedInputStream, count: Int): ByteArray {
        val result = ByteArray(count)
        var offset = 0
        while (offset < count) {
            val n = input.read(result, offset, count - offset)
            if (n < 0) throw java.io.IOException("Proxy closed connection during handshake")
            offset += n
        }
        return result
    }
}
