package com.nstudio.mtoolkit

data class ToolItem(
    val id: String,
    val title: String,
    val description: String,
    val category: String,
    val iconText: String
)

object ToolCatalog {
    val all: List<ToolItem> = listOf(
        ToolItem("account_manager", "Quản lý tài khoản", "Lưu, chuyển đổi và quản lý nhiều acc Facebook", "Tài khoản", "👤"),
        ToolItem("avatar_guard", "Avatar Guard", "Bật/tắt khiên bảo vệ ảnh đại diện", "Tài khoản", "🛡"),
        ToolItem("account_security", "Account Security", "Kiểm tra bảo mật tài khoản", "Tài khoản", "🔐"),
        ToolItem("get_token", "Get Access Token", "Lấy nhanh token phiên từ cookie đang dùng", "Tài khoản", "🔑"),
        ToolItem("friend_tools", "Friend Scanner & Exporter", "Quét, lọc và xuất danh sách bạn bè / lời mời", "Quét & Tải", "👥"),
        ToolItem("follower_scanner", "Follower Scanner", "Quét danh sách người theo dõi", "Quét & Tải", "📡"),
        ToolItem("comment_tools", "Comment Scanner & Boom", "Quét và tương tác bình luận", "Quét & Tải", "💬"),
        ToolItem("album_downloader", "Album Downloader", "Tải xuống album ảnh", "Quét & Tải", "🖼"),
        ToolItem("video_downloader", "Video Downloader", "Trích xuất link .mp4 từ bài viết/Reel", "Quét & Tải", "🎬"),
        ToolItem("first_post", "First Post", "Tìm và xem bài đăng đầu tiên", "Quét & Tải", "📌"),
        ToolItem("auto_tools", "Auto Poke & Auto Reply", "Tự động chọc và tự động trả lời", "Tự động hóa", "⚡"),
        ToolItem("unfriend_inactive", "Lọc bạn bè không tương tác", "Quét bạn bè ít tương tác để hủy kết bạn", "Tự động hóa", "🧹"),
        ToolItem("cancel_requests", "Hủy lời mời đã gửi", "Quét và hủy lời mời kết bạn đang chờ", "Tự động hóa", "✖"),
        ToolItem("auto_reaction", "Auto Reaction", "Tự động thả cảm xúc trên Newsfeed", "Tự động hóa", "❤"),
        ToolItem("backup_export", "Backup / Export / Import", "Sao lưu, xuất và nhập dữ liệu", "Tài khoản", "💾")
    )
}
