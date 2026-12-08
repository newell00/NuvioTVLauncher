package com.nuvio.tv.ui.scale

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.nuvio.tv.domain.model.SectionScale

/**
 * The active profile's section sizes, provided above the navigation host.
 * The key is one of [com.nuvio.tv.domain.model.SectionScales]'s section names.
 */
val LocalSectionScales = staticCompositionLocalOf<Map<String, SectionScale>> { emptyMap() }

/**
 * Draws [content] at the size chosen for [sectionKey].
 *
 * Text size is applied through the density's font scale (so it affects text only), and the
 * interface size through the density itself (so spacing, cards and text all follow). A section
 * left at 100%/100% adds no wrapper at all.
 */
@Composable
fun SectionScaleHost(
    sectionKey: String?,
    content: @Composable () -> Unit
) {
    val scale = sectionKey?.let { LocalSectionScales.current[it] }
    if (scale == null || (scale.textPercent == 100 && scale.uiPercent == 100)) {
        content()
        return
    }

    val baseDensity = LocalDensity.current
    // Keyed on the factors rather than the [SectionScale] instance: the map is rebuilt on every
    // preference emission, so the data class would compare equal but the density must still be
    // recomputed when the percentages actually change. Keying on the instance alone meant a
    // page could keep the size it was composed with and never shrink back.
    val scaledDensity = remember(baseDensity, scale.textFactor, scale.uiFactor) {
        Density(
            density = baseDensity.density * scale.uiFactor,
            fontScale = baseDensity.fontScale * scale.textFactor
        )
    }
    CompositionLocalProvider(LocalDensity provides scaledDensity) {
        content()
    }
}

/**
 * The real screen size in this page's dp. Below 100% a section draws at a smaller density, so
 * `screenWidthDp`/`screenHeightDp` would cover only part of the screen.
 */
@Composable
fun rememberScreenDpSize(): androidx.compose.ui.unit.DpSize {
    val config = androidx.compose.ui.platform.LocalConfiguration.current
    val density = LocalDensity.current.density
    return remember(config.screenWidthDp, config.screenHeightDp, config.densityDpi, density) {
        val f = config.densityDpi / 160f / density
        androidx.compose.ui.unit.DpSize((config.screenWidthDp * f).dp, (config.screenHeightDp * f).dp)
    }
}
