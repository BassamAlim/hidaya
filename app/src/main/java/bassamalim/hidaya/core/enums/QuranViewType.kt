package bassamalim.hidaya.core.enums

/** Settings list MUSHAF, PAGE and LIST, with PRINTED as a switch under MUSHAF. */
enum class QuranViewType {
    LIST,
    PAGE,
    /** The printed mushaf's 15 lines, in the Hafs font */
    MUSHAF,
    /** [MUSHAF] in the printed mushaf's own per-page fonts, once they're downloaded */
    PRINTED
}
