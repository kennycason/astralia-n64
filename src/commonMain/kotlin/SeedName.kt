package game.astralia

// Groups of 16 reuse existing Kotlin/Native allocation sizes. Draw the
// words separately, so holding C to browse seeds never builds a string.
private val modifiers = arrayOf(
    arrayOf("SILENT","INDIGO","FIRST","FALLING","AMBER","PALE","LOST","SLEEPING",
        "SOLAR","RISING","INFINITE","HIDDEN","SILVER","HOLLOW","LAST","GOLDEN"),
    arrayOf("ANCIENT","FROZEN","VIOLET","LUCID","SCARLET","STILL","DISTANT","SUNKEN",
        "BURNING","MIDNIGHT","PEARL","LUNAR","SECRET","VELVET","OPEN","WAKING"),
    arrayOf("GENTLE","IVORY","ETERNAL","VANISHING","TWIN","SACRED","CRIMSON","FAINT",
        "FAR","WILD","QUIET","ENDLESS","LIVING","MOLTEN","ROYAL","DREAMING"),
    arrayOf("BROKEN","RADIANT","HUSHED","COSMIC","AZURE","STRANGE","WANDERING","JADE",
        "OBSIDIAN","FLEETING","NEON","BURIED","MIRRORED","DANCING","LONELY","NEW")
)
private val subjects = arrayOf(
    arrayOf("UNIVERSE","CROWN","BELL","PILGRIM","ECHO","MIRROR","LANTERN","TIDE",
        "GARDEN","ASTRA","COMET","THORN","HORIZON","SHORE","REVERIE","ORBIT"),
    arrayOf("HALO","SUN","SKY","CATHEDRAL","BLOOM","WISH","EMBER","MOTH",
        "TEMPLE","HEART","MACHINE","MEMORY","STAR","CREST","RIVER","KEY"),
    arrayOf("DUSK","EYE","MOON","SPIRAL","CHORUS","LIGHT","SIGNAL","SEA",
        "PARADOX","VOW","BLOSSOM","VEIL","DREAM","NEBULA","WAVE","FIRE"),
    arrayOf("ORACLE","DAWN","VAULT","FOREST","VISION","NOVA","MIST","GATE",
        "ECLIPSE","VOID","GHOST","HARBOR","TOWER","LOTUS","RAIN","INFINITY")
)

// Fold all six digits into two six-bit indices. Each group of 4096
// consecutive codes with the same upper digits uses every pairing once.
internal fun seedModifier(seed: Int): String {
    val n = seed xor (seed ushr 12)
    val i = (n + 17*(n ushr 6)) and 63
    return modifiers[i ushr 4][i and 15]
}

internal fun seedSubject(seed: Int): String {
    val n = seed xor (seed ushr 12)
    val i = (n*23 + 2*(n ushr 6)) and 63
    return subjects[i ushr 4][i and 15]
}
