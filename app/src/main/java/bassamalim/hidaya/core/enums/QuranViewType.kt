package bassamalim.hidaya.core.enums

/** In the order the settings list them, from plain text to the printed page. */
enum class QuranViewType {
    LIST,
    PAGE,
    /** The printed mushaf's 15 lines, in the Hafs font */
    MUSHAF,
    /** [MUSHAF] in the printed mushaf's own per-page fonts, once they're downloaded */
    PRINTED
}
