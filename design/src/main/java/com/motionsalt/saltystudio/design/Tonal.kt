package com.motionsalt.saltystudio.design

import palettes.TonalPalette

/** The colour roles derived from one seed colour with Material's tonal method (HCT). ARGB ints. */
data class SeedRoles(
    val primary: Int, val onPrimary: Int, val primaryContainer: Int, val onPrimaryContainer: Int,
    val secondary: Int, val onSecondary: Int, val secondaryContainer: Int, val onSecondaryContainer: Int,
    val tertiary: Int, val onTertiary: Int,
    val surface: Int, val onSurface: Int, val onSurfaceVariant: Int, val outline: Int,
    val containerLow: Int, val container: Int, val containerHigh: Int, val containerHighest: Int,
    val error: Int, val onError: Int, val errorContainer: Int, val onErrorContainer: Int,
)

/** Brighter accents in dark mode, darker ones in light mode; the tone distances keep text readable. */
fun seedRoles(seed: Int, dark: Boolean): SeedRoles {
    val hct = hct.Hct.fromInt(seed)
    val p = TonalPalette.fromHueAndChroma(hct.hue, maxOf(40.0, hct.chroma))
    val s = TonalPalette.fromHueAndChroma(hct.hue, 16.0)
    val t = TonalPalette.fromHueAndChroma((hct.hue + 60.0) % 360.0, 24.0)
    val n = TonalPalette.fromHueAndChroma(hct.hue, 6.0)
    val v = TonalPalette.fromHueAndChroma(hct.hue, 8.0)
    val e = TonalPalette.fromHueAndChroma(25.0, 84.0)
    fun TonalPalette.at(d: Int, l: Int) = tone(if (dark) d else l)
    return SeedRoles(
        p.at(80, 40), p.at(20, 100), p.at(30, 90), p.at(90, 10),
        s.at(80, 40), s.at(20, 100), s.at(30, 90), s.at(90, 10),
        t.at(80, 40), t.at(20, 100),
        n.at(6, 98), n.at(90, 10), v.at(80, 30), v.at(60, 50),
        n.at(10, 96), n.at(12, 94), n.at(17, 92), n.at(22, 90),
        e.at(80, 40), e.at(20, 100), e.at(30, 90), e.at(90, 10),
    )
}
