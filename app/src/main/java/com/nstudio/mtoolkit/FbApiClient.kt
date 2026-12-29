package com.nstudio.mtoolkit

import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

object FbApiClient {

    data class SessionInfo(
        val userId: String,
        val fbDtsg: String
    )

    fun extractUserId(cookie: String): String? {
        val match = Regex("""c_user=(\d+)""").find(cookie)
        return match?.groupValues?.getOrNull(1)
    }

    fun checkLive(cookie: String): Boolean {
        return fetchSessionInfo(cookie).isSuccess
    }

    fun fetchSessionInfo(cookie: String): Result<SessionInfo> = runCatching {
        val userId = extractUserId(cookie) ?: error("Không tìm thấy c_user trong cookie")
        val html = get("https://m.facebook.com/", cookie).getOrThrow()
        val dtsgMatch = Regex("""name="fb_dtsg"\s+value="([^"]+)"""").find(html)
            ?: Regex(""""DTSGInitialData",\[\],\{"token":"([^"]+)"""").find(html)
        val fbDtsg = dtsgMatch?.groupValues?.getOrNull(1)
            ?: error("Không lấy được fb_dtsg (phiên có thể đã hết hạn)")
        SessionInfo(userId = userId, fbDtsg = fbDtsg)
    }

    fun get(urlString: String, cookie: String): Result<String> = runCatching {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            setRequestProperty("Cookie", cookie)
            setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36")
            connectTimeout = 12000
            readTimeout = 12000
        }
        try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() } ?: ""
            if (code !in 200..299) error("HTTP $code")
            body
        } finally {
            conn.disconnect()
        }
    }

    fun postGraphql(
        cookie: String,
        fbDtsg: String,
        docId: String,
        variablesJson: String
    ): Result<String> = runCatching {
        val conn = (URL("https://www.facebook.com/api/graphql/").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            setRequestProperty("Cookie", cookie)
            setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
            setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36")
            connectTimeout = 12000
            readTimeout = 12000
        }
        val payload = "fb_dtsg=${URLEncoder.encode(fbDtsg, "UTF-8")}" +
            "&doc_id=${URLEncoder.encode(docId, "UTF-8")}" +
            "&variables=${URLEncoder.encode(variablesJson, "UTF-8")}"
        try {
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(payload) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() } ?: ""
            if (code !in 200..299) error("HTTP $code: $body")
            body
        } finally {
            conn.disconnect()
        }
    }
}
