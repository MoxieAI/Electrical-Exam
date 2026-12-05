package com.aether.launcher.data

import android.content.pm.ApplicationInfo

/**
 * What an app is for, so it can be drawn as a little animation of what it does (a shutter
 * for the camera, bouncing bars for music) instead of a picture of a record.
 */
enum class AppKind {
    CAMERA, PHOTOS, MUSIC, VIDEO, MESSAGES, PHONE, MAIL, BROWSER, MAPS, CLOCK, CALENDAR,
    SETTINGS, STORE, GAME, SOCIAL, WEATHER, NOTES, CALCULATOR, CONTACTS, FILES, OTHER,
    ;

    companion object {
        // Checked in order; the first match wins, so specific names come before broad ones.
        private val RULES: List<Pair<AppKind, List<String>>> = listOf(
            CALCULATOR to listOf("calculator", "calc"),
            CALENDAR to listOf("calendar"),
            CLOCK to listOf("deskclock", "clock", "alarm"),
            CONTACTS to listOf("contacts", "people"),
            PHONE to listOf("dialer", "phone", "incallui"),
            CAMERA to listOf("camera", "snapchat"),
            PHOTOS to listOf("photos", "gallery", "photo"),
            MAIL to listOf("gmail", "mail", "outlook", "proton"),
            MESSAGES to listOf("messag", "mms", "sms", "whatsapp", "telegram", "signal", "discord", "wechat", "chat"),
            SOCIAL to listOf("instagram", "facebook", "twitter", "reddit", "pinterest", "linkedin", "threads", "bluesky", "mastodon", "tumblr", "x.android"),
            MUSIC to listOf("music", "spotify", "soundcloud", "deezer", "tidal", "pandora", "shazam", "podcast", "audible"),
            VIDEO to listOf("youtube", "netflix", "video", "tiktok", "twitch", "hulu", "disney", "primevideo", "plex", "vlc"),
            MAPS to listOf("maps", "waze", "navigation", "transit"),
            BROWSER to listOf("browser", "chrome", "firefox", "opera", "brave", "duckduckgo", "edge", "vivaldi"),
            STORE to listOf("vending", "play store", "store", "market", "shop", "amazon"),
            WEATHER to listOf("weather"),
            NOTES to listOf("notes", "keep", "memo", "notion", "docs", "obsidian", "evernote"),
            FILES to listOf("files", "filemanager", "documentsui", "drive", "dropbox", "myfiles"),
            SETTINGS to listOf("settings"),
            GAME to listOf("game"),
        )

        /** Best guess from the package name, the label and the category the app declares. */
        fun guess(packageName: String, label: String, category: Int = -1): AppKind {
            val hay = "${packageName.lowercase()} ${label.lowercase()}"
            RULES.firstOrNull { (_, words) -> words.any { it in hay } }?.let { return it.first }
            return when (category) {
                ApplicationInfo.CATEGORY_GAME -> GAME
                ApplicationInfo.CATEGORY_AUDIO -> MUSIC
                ApplicationInfo.CATEGORY_VIDEO -> VIDEO
                ApplicationInfo.CATEGORY_IMAGE -> PHOTOS
                ApplicationInfo.CATEGORY_SOCIAL -> SOCIAL
                ApplicationInfo.CATEGORY_MAPS -> MAPS
                ApplicationInfo.CATEGORY_PRODUCTIVITY -> NOTES
                else -> OTHER
            }
        }
    }
}
