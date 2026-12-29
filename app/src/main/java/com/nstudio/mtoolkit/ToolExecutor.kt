package com.nstudio.mtoolkit

import android.content.Context
import android.os.Environment
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

object ToolExecutor {

    fun run(
        context: Context,
        toolId: String,
        cookie: String,
        enableShield: Boolean = true
    ): Result<String> {
        val session = FbApiClient.fetchSessionInfo(cookie).getOrElse { return Result.failure(it) }
        return when (toolId) {
            "avatar_guard" -> toggleAvatarGuard(cookie, session, enable = enableShield)
            "account_security" -> checkAccountSecurity(cookie, session)
            "friend_tools" -> scanAndExportFriends(context, cookie, session)
            "follower_scanner" -> scanFollowers(cookie, session)
            "comment_tools" -> scanComments(cookie, session)
            "album_downloader" -> downloadAlbums(context, cookie, session)
            "auto_tools" -> runAutoPoke(cookie, session)
            "first_post" -> findFirstPost(cookie, session)
            "unfriend_inactive" -> scanInactiveFriends(cookie, session)
            "cancel_requests" -> cancelSentRequests(cookie, session)
            "auto_reaction" -> runAutoReaction(cookie, session)
            "video_downloader" -> extractVideoLinks(cookie, session)
            "get_token" -> extractAccessToken(cookie, session)
            "backup_export" -> exportSummary(context, session)
            else -> Result.failure(IllegalArgumentException("Không rõ công cụ: $toolId"))
        }
    }

    private fun extractLinks(html: String, pattern: String, limit: Int = 15): List<String> {
        return Regex(pattern)
            .findAll(html)
            .mapNotNull { it.groupValues.getOrNull(1)?.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .take(limit)
            .toList()
    }

    private fun saveExportFile(context: Context, fileName: String, content: String): File {
        val dir = context.getExternalFilesDir(null) ?: context.filesDir
        val file = File(dir, fileName)
        file.writeText(content, Charsets.UTF_8)
        return file
    }

    private fun toggleAvatarGuard(
        cookie: String,
        session: FbApiClient.SessionInfo,
        enable: Boolean
    ): Result<String> {
        val variables = """{"0":{"is_shielded":$enable,"session_id":"${session.userId}","actor_id":"${session.userId}","client_mutation_id":"1"}}"""
        return FbApiClient.postGraphql(cookie, session.fbDtsg, "1477043292367183", variables)
            .map { resp -> "[Avatar Guard] Trạng thái bật=$enable\nPhản hồi: ${resp.take(300)}" }
    }

    private fun checkAccountSecurity(
        cookie: String,
        session: FbApiClient.SessionInfo
    ): Result<String> {
        return FbApiClient.get("https://m.facebook.com/settings/security/", cookie)
            .map { html ->
                val has2FA = html.contains("two_factor", ignoreCase = true)
                "[Account Security] UID: ${session.userId}\nTrang bảo mật: OK (${html.length} bytes)\n2FA ref: $has2FA"
            }
    }

    private fun scanAndExportFriends(
        context: Context,
        cookie: String,
        session: FbApiClient.SessionInfo
    ): Result<String> {
        return FbApiClient.get("https://m.facebook.com/me/friends", cookie)
            .map { html ->
                val links = extractLinks(html, """href="(/[^"?]+)\?fref=fr_tab"""")
                val csv = buildString {
                    appendLine("index,profile_path")
                    links.forEachIndexed { idx, path -> appendLine("${idx + 1},$path") }
                }
                val outFile = saveExportFile(context, "friends_${session.userId}.csv", csv)
                "[Friend Scanner] UID: ${session.userId}\nTìm thấy: ${links.size} mục\nĐã xuất CSV: ${outFile.absolutePath}"
            }
    }

    private fun scanFollowers(cookie: String, session: FbApiClient.SessionInfo): Result<String> {
        return FbApiClient.get("https://m.facebook.com/me/followers", cookie)
            .map { html ->
                val links = extractLinks(html, """href="(/[A-Za-z0-9._-]+)"[^>]*>""")
                "[Follower Scanner] UID: ${session.userId}\nMẫu đường dẫn (${links.size}):\n${links.joinToString("\n")}"
            }
    }

    private fun scanComments(cookie: String, session: FbApiClient.SessionInfo): Result<String> {
        return FbApiClient.get("https://m.facebook.com/me", cookie)
            .map { html ->
                val posts = extractLinks(html, """href="(/story\.php\?story_fbid=[^"]+)"""")
                "[Comment Scanner] UID: ${session.userId}\nBài viết tìm thấy (${posts.size}):\n${posts.joinToString("\n")}"
            }
    }

    private fun downloadAlbums(
        context: Context,
        cookie: String,
        session: FbApiClient.SessionInfo
    ): Result<String> {
        return FbApiClient.get("https://m.facebook.com/me/photos", cookie)
            .map { html ->
                val imgs = extractLinks(html, """src="(https://[^"]+\.(?:jpg|jpeg|png|webp)[^"]*)"""", limit = 5)
                val baseDir = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES) ?: context.filesDir
                val outDir = File(baseDir, "mtoolkit_${session.userId}").apply { mkdirs() }
                var saved = 0
                imgs.forEachIndexed { idx, imgUrl ->
                    runCatching {
                        val conn = (URL(imgUrl).openConnection() as HttpURLConnection).apply {
                            connectTimeout = 10000
                            readTimeout = 10000
                        }
                        if (conn.responseCode in 200..299) {
                            File(outDir, "img_${idx + 1}.jpg").writeBytes(conn.inputStream.readBytes())
                            saved++
                        }
                        conn.disconnect()
                    }
                }
                "[Album Downloader] UID: ${session.userId}\nĐã tải $saved/${imgs.size} ảnh vào:\n${outDir.absolutePath}"
            }
    }

    private fun runAutoPoke(cookie: String, session: FbApiClient.SessionInfo): Result<String> {
        return FbApiClient.get("https://m.facebook.com/pokes/", cookie)
            .map { html ->
                val pokes = extractLinks(html, """href="(/pokes/inline/[^"]+)"""", limit = 5)
                var poked = 0
                pokes.forEach { path ->
                    val cleanPath = path.replace("&amp;", "&")
                    if (FbApiClient.get("https://m.facebook.com$cleanPath", cookie).isSuccess) {
                        poked++
                    }
                    Thread.sleep(400)
                }
                "[Auto Poke] UID: ${session.userId}\nĐã chọc lại: $poked/${pokes.size} người"
            }
    }

    private fun findFirstPost(cookie: String, session: FbApiClient.SessionInfo): Result<String> {
        return FbApiClient.get("https://m.facebook.com/me/allactivity", cookie)
            .map { html ->
                val links = extractLinks(html, """href="(/allactivity/[^"]+)"""")
                "[First Post] UID: ${session.userId}\nMốc thời gian (${links.size}):\n${links.joinToString("\n")}"
            }
    }

    private fun scanInactiveFriends(cookie: String, session: FbApiClient.SessionInfo): Result<String> {
        return FbApiClient.get("https://m.facebook.com/me/friends", cookie)
            .map { html ->
                val links = extractLinks(html, """href="(/[^"?]+)\?fref=fr_tab"""")
                "[Lọc bạn bè] UID: ${session.userId}\nĐã quét ${links.size} hồ sơ để đối chiếu tương tác."
            }
    }

    private fun cancelSentRequests(cookie: String, session: FbApiClient.SessionInfo): Result<String> {
        return FbApiClient.get("https://m.facebook.com/friends/center/requests/outgoing/", cookie)
            .map { html ->
                val cancelLinks = extractLinks(html, """href="(/a/friendrequest/cancel/[^"]+)"""", limit = 5)
                var canceled = 0
                cancelLinks.forEach { path ->
                    val clean = path.replace("&amp;", "&")
                    if (FbApiClient.get("https://m.facebook.com$clean", cookie).isSuccess) {
                        canceled++
                    }
                    Thread.sleep(400)
                }
                "[Hủy lời mời] UID: ${session.userId}\nĐã hủy: $canceled/${cancelLinks.size} lời mời đang chờ."
            }
    }

    private fun runAutoReaction(cookie: String, session: FbApiClient.SessionInfo): Result<String> {
        return FbApiClient.get("https://m.facebook.com/", cookie)
            .map { html ->
                val reactLinks = extractLinks(html, """href="(/a/like\.php\?[^"]+)"""", limit = 5)
                var reacted = 0
                reactLinks.forEach { path ->
                    val clean = path.replace("&amp;", "&")
                    if (FbApiClient.get("https://m.facebook.com$clean", cookie).isSuccess) {
                        reacted++
                    }
                    Thread.sleep(400)
                }
                "[Auto Reaction] UID: ${session.userId}\nĐã thả cảm xúc: $reacted/${reactLinks.size} bài viết."
            }
    }

    private fun extractVideoLinks(cookie: String, session: FbApiClient.SessionInfo): Result<String> {
        return FbApiClient.get("https://m.facebook.com/watch/", cookie)
            .map { html ->
                val videos = extractLinks(html, """(https://[^"\\]+\.mp4[^"\\]*)""", limit = 5)
                "[Video Downloader] UID: ${session.userId}\nLink .mp4 tìm thấy (${videos.size}):\n${videos.joinToString("\n")}"
            }
    }

    private fun extractAccessToken(cookie: String, session: FbApiClient.SessionInfo): Result<String> {
        return FbApiClient.get("https://business.facebook.com/content_management", cookie)
            .map { html ->
                val token = Regex("""(EAAG[A-Za-z0-9]+)""").find(html)?.groupValues?.getOrNull(1)
                if (token != null) {
                    "[Get Token] UID: ${session.userId}\nToken: $token"
                } else {
                    "[Get Token] UID: ${session.userId}\nKhông tìm thấy token EAAG (cần xác thực thêm)."
                }
            }
    }

    private fun exportSummary(context: Context, session: FbApiClient.SessionInfo): Result<String> {
        val json = """{"user_id":"${session.userId}","fb_dtsg_prefix":"${session.fbDtsg.take(12)}","exported_at":${System.currentTimeMillis()}}"""
        val outFile = saveExportFile(context, "backup_${session.userId}.json", json)
        return Result.success(
            "[Backup / Export] Đã xuất JSON:\n${outFile.absolutePath}"
        )
    }
}
