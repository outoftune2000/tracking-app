package com.tunes.track_app

import androidx.compose.ui.graphics.Color

enum class AppCategory(val label: String, val color: Color) {
    SOCIAL("Social", Color(0xFFE91E63)),
    PRODUCTIVITY("Productivity", Color(0xFF4CAF50)),
    ENTERTAINMENT("Entertainment", Color(0xFFFF9800)),
    NEWS("News", Color(0xFF2196F3)),
    GAMES("Games", Color(0xFF9C27B0)),
    COMMUNICATION("Communication", Color(0xFF00BCD4)),
    SHOPPING("Shopping", Color(0xFFF44336)),
    HEALTH("Health", Color(0xFF8BC34A)),
    EDUCATION("Education", Color(0xFF3F51B5)),
    OTHER("Other", Color(0xFF9E9E9E));

    companion object {
        fun fromPackageName(packageName: String): AppCategory {
            val pkg = packageName.lowercase()
            return when {
                pkg.contains("whatsapp") || pkg.contains("telegram") || pkg.contains("discord")
                    || pkg.contains("snapchat") || pkg.contains("instagram") || pkg.contains("facebook")
                    || pkg.contains("twitter") || pkg.contains("tiktok") || pkg.contains("reddit")
                    || pkg.contains("threads") || pkg.contains("linkedin") || pkg.contains("mastodon")
                    || pkg.contains("mastodon") || pkg.contains("tumblr") || pkg.contains("pinterest")
                    -> SOCIAL
                pkg.contains("docs") || pkg.contains("sheets") || pkg.contains("slides")
                    || pkg.contains("drive") || pkg.contains("dropbox") || pkg.contains("evernote")
                    || pkg.contains("notion") || pkg.contains("todoist") || pkg.contains("trello")
                    || pkg.contains(" Slack") || pkg.contains("asana") || pkg.contains("office")
                    || pkg.contains("word") || pkg.contains("excel") || pkg.contains("powerpoint")
                    || pkg.contains("outlook") || pkg.contains("gmail") || pkg.contains(" agenda")
                    -> PRODUCTIVITY
                pkg.contains("youtube") || pkg.contains("netflix") || pkg.contains("spotify")
                    || pkg.contains("prime") || pkg.contains("hulu") || pkg.contains("disney")
                    || pkg.contains("twitch") || pkg.contains("soundcloud") || pkg.contains("pandora")
                    || pkg.contains("apple.music") || pkg.contains("music")
                    -> ENTERTAINMENT
                pkg.contains("news") || pkg.contains("feedly") || pkg.contains("flipboard")
                    || pkg.contains("bbc") || pkg.contains("cnn") || pkg.contains("reuters")
                    || pkg.contains("nytimes") || pkg.contains("guardian")
                    -> NEWS
                pkg.contains("game") || pkg.contains("play.games") || pkg.contains("roblox")
                    || pkg.contains("minecraft") || pkg.contains("clash") || pkg.contains("candy")
                    || pkg.contains("pubg") || pkg.contains("cod.mobile") || pkg.contains("genshin")
                    -> GAMES
                pkg.contains("gmail") || pkg.contains("outlook") || pkg.contains("mail")
                    || pkg.contains("zoom") || pkg.contains("meet") || pkg.contains("skype")
                    || pkg.contains("hangouts") || pkg.contains("viber") || pkg.contains("line")
                    -> COMMUNICATION
                pkg.contains("amazon") || pkg.contains("ebay") || pkg.contains("aliexpress")
                    || pkg.contains("wish") || pkg.contains("shein") || pkg.contains("temu")
                    || pkg.contains("shop") || pkg.contains("market")
                    -> SHOPPING
                pkg.contains("health") || pkg.contains("fit") || pkg.contains("strava")
                    || pkg.contains("myfitnesspal") || pkg.contains("calm") || pkg.contains("headspace")
                    || pkg.contains("step") || pkg.contains("workout") || pkg.contains("exercise")
                    -> HEALTH
                pkg.contains("learn") || pkg.contains("course") || pkg.contains("duolingo")
                    || pkg.contains("khan") || pkg.contains("udemy") || pkg.contains("coursera")
                    || pkg.contains("book") || pkg.contains("read") || pkg.contains("study")
                    -> EDUCATION
                else -> OTHER
            }
        }
    }
}