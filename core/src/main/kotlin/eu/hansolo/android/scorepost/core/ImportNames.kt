package eu.hansolo.android.scorepost.core

/** How imported files are named, as on iOS. */
object ImportNames {
    /** The file name without its ending, "_" and "-" read as spaces. */
    fun fromFile(fileName: String?, fallback: String): String {
        val name: String = fileName.orEmpty()
        val plain: String = if (name.lastIndexOf('.') > 0) name.substring(0, name.lastIndexOf('.')) else name
        return plain.replace('_', ' ').replace('-', ' ').trim().ifEmpty { fallback }
    }

    /** Without the JPEGs a camera wrote next to its RAW files: same name, other ending. */
    fun <T> withoutRawCopies(photos: List<T>, name: (T) -> String, isRaw: (T) -> Boolean): List<T> {
        fun key(item: T): String = name(item).substringBeforeLast('.').lowercase()
        val raws: Set<String> = photos.filter(isRaw).map { key(it) }.toSet()
        return photos.filter { isRaw(it) || key(it) !in raws }
    }

    /** A picture from the photo gallery has no useful name: "Team 3", "Icon 4". */
    fun numbered(kind: String, existing: Int, index: Int): String = "$kind ${existing + index + 1}"
}
