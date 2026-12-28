package ma.m3ak.app

import org.json.JSONObject
import java.io.BufferedReader
import java.net.HttpURLConnection
import java.net.URL

/**
 * The client of the brain that already runs on the server. It holds no logic of its own:
 * it sends the user's text with his personal key and hands back each piece of the answer
 * as it arrives.
 */
object Brain {
    const val BASE = "https://m3ak.oelachioui.workers.dev"

    /** The personal link is the key: "https://.../?k=xxxx" or just "xxxx". */
    fun keyFromLink(raw: String): String {
        val s = raw.trim()
        val i = s.indexOf("k=")
        val k = if (i >= 0) s.substring(i + 2) else s
        return k.split("&", "?", "/", " ").firstOrNull { it.isNotBlank() }?.trim() ?: ""
    }

    /** Streams the answer. onChunk gets each new piece of text; onError gets a plain message. */
    fun send(key: String, text: String, onChunk: (String) -> Unit, onError: (String) -> Unit) {
        var conn: HttpURLConnection? = null
        try {
            conn = (URL("$BASE/api/chat").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 20000
                readTimeout = 90000
                setRequestProperty("content-type", "application/json")
                setRequestProperty("x-app-key", key)
            }
            val body = JSONObject().put("text", text).toString()
            conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }

            val code = conn.responseCode
            if (code != 200) {
                onError("السيرفر جاوب بـ $code")
                return
            }
            BufferedReader(conn.inputStream.reader(Charsets.UTF_8)).use { r ->
                var line = r.readLine()
                while (line != null) {
                    if (line.startsWith("data: ")) {
                        val payload = line.removePrefix("data: ").trim()
                        if (payload.isNotEmpty()) {
                            try {
                                val o = JSONObject(payload)
                                if (o.has("d")) onChunk(o.getString("d"))
                            } catch (e: Exception) {
                                // a step or metadata line is not the answer
                            }
                        }
                    }
                    line = r.readLine()
                }
            }
        } catch (e: Exception) {
            onError(e.message ?: "ما قدرتش نوصل للسيرفر")
        } finally {
            conn?.disconnect()
        }
    }
}
