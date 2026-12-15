package com.chessmaster.ui.game

import androidx.compose.ui.graphics.Color

/** Visual labels used for engine-reviewed moves. No label is assigned until an analyzer supplies it. */
enum class MoveQuality(val shortLabel: String, val symbol: String, val tint: Color) {
    BRILLIANT("BRILL", "✦", Color(0xFF21C7A8)),
    GREAT("GREAT", "★", Color(0xFF58B6E8)),
    BEST("BEST", "✓", Color(0xFF45B86B)),
    EXCELLENT("EXCL", "◆", Color(0xFF76C98A)),
    GOOD("GOOD", "•", Color(0xFF8FA8B8)),
    BOOK("BOOK", "▤", Color(0xFF9B8AE8)),
    INACCURACY("INACC", "?!", Color(0xFFE5B84C)),
    MISTAKE("MIST", "?", Color(0xFFE58A42)),
    MISS("MISS", "∅", Color(0xFFE58A42)),
    BLUNDER("BLUND", "??", Color(0xFFE05262)),
}
