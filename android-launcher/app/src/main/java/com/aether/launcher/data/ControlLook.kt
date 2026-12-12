package com.aether.launcher.data

/** The shape of the control center's tiles. */
enum class TileShape(val label: String) {
    ROUNDED("Rounded"),
    CIRCLE("Circle"),
    SQUARE("Square"),

    /** Wide tiles with the name inside, two to a row, like a phone's quick settings. */
    WIDE("Wide"),
}

/** The color a tile lights up in: the world's own, or one you pick. */
enum class TileColor(val label: String, val argb: Long?) {
    WORLD("World", null),
    OCEAN("Ocean", 0xFF4F8DFF),
    MINT("Mint", 0xFF3DDBB0),
    ROSE("Rose", 0xFFFF6F9C),
    SUNSET("Sunset", 0xFFFF9547),
    VIOLET("Violet", 0xFFA77BFF),
    LEMON("Lemon", 0xFFFFE066),
    SNOW("Snow", 0xFFF2F4F8),
}

/** What's behind the control center. */
enum class ControlBackdrop(val label: String) {
    WORLD("World sky"),
    DARK("Dark glass"),
    CLEAR("See-through"),
    GLOW("Color glow"),
}

/**
 * How the control center looks and what's in it. Kept on the phone, never in share codes.
 * [tiles] are tile names in order; null shows every tile in the usual order.
 */
data class ControlLook(
    val tiles: List<String>? = null,
    val columns: Int = 4,
    val shape: TileShape = TileShape.ROUNDED,
    val color: TileColor = TileColor.WORLD,
    val backdrop: ControlBackdrop = ControlBackdrop.WORLD,
    val clock: Boolean = true,
    val labels: Boolean = true,
    val sliders: Boolean = true,
    val media: Boolean = true,
    val buttons: Boolean = true,
) {
    fun encode(): String = listOf(
        "tiles" to (tiles?.joinToString(",") ?: "*"),
        "columns" to columns.toString(),
        "shape" to shape.name,
        "color" to color.name,
        "backdrop" to backdrop.name,
        "clock" to clock.toString(),
        "labels" to labels.toString(),
        "sliders" to sliders.toString(),
        "media" to media.toString(),
        "buttons" to buttons.toString(),
    ).joinToString(";") { (k, v) -> "$k=$v" }

    companion object {
        const val MIN_COLUMNS = 3
        const val MAX_COLUMNS = 5

        fun decode(raw: String?): ControlLook {
            if (raw.isNullOrBlank()) return ControlLook()
            val m = raw.split(';').mapNotNull { part ->
                val i = part.indexOf('=')
                if (i <= 0) null else part.substring(0, i) to part.substring(i + 1)
            }.toMap()
            val d = ControlLook()
            fun bool(k: String, def: Boolean) = m[k]?.toBooleanStrictOrNull() ?: def
            return ControlLook(
                tiles = m["tiles"]?.takeIf { it != "*" }?.split(',')?.filter { it.isNotBlank() }?.distinct(),
                columns = m["columns"]?.toIntOrNull()?.coerceIn(MIN_COLUMNS, MAX_COLUMNS) ?: d.columns,
                shape = enumOr(m["shape"], d.shape),
                color = enumOr(m["color"], d.color),
                backdrop = enumOr(m["backdrop"], d.backdrop),
                clock = bool("clock", d.clock),
                labels = bool("labels", d.labels),
                sliders = bool("sliders", d.sliders),
                media = bool("media", d.media),
                buttons = bool("buttons", d.buttons),
            )
        }

        private inline fun <reified T : Enum<T>> enumOr(name: String?, default: T): T =
            enumValues<T>().firstOrNull { it.name == name } ?: default
    }
}
