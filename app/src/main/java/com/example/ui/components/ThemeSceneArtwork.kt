package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.domain.model.SceneRecipeId
import com.example.domain.model.ThemePreset
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Renders a visually distinct vector silhouette for every single one of the 50
 * [SceneRecipeId] entries in ThemeManifest v3 using Jetpack Compose [Canvas].
 * Used in both the 50-theme gallery cards, side-by-side comparison, and native hero preview.
 */
@Composable
fun ThemeSceneArtwork(
    preset: ThemePreset,
    modifier: Modifier = Modifier
) {
    val t = preset.tokens
    val primary = remember(t.primaryHex) { parseHex(t.primaryHex, Color(0xFF0E7490)) }
    val secondary = remember(t.secondaryHex) { parseHex(t.secondaryHex, Color(0xFF335C73)) }
    val accent = remember(t.accentHex) { parseHex(t.accentHex, Color(0xFFF59E0B)) }
    val bg = remember(t.backgroundHex) { parseHex(t.backgroundHex, Color(0xFFF8FAFC)) }
    val bgAlt = remember(t.backgroundAltHex) { parseHex(t.backgroundAltHex, bg) }
    val surface = remember(t.surfaceHex) { parseHex(t.surfaceHex, Color.White) }
    val border = remember(t.borderHex) { parseHex(t.borderHex, Color(0xFFCBD5E1)) }
    val text = remember(t.textHex) { parseHex(t.textHex, Color(0xFF0F172A)) }

    Box(modifier = modifier.background(bg)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            when (t.recipeId) {
                SceneRecipeId.TERMINAL_CONSOLE -> drawTerminal(w, h, primary, border, bgAlt)
                SceneRecipeId.SILENT_GALLERY -> drawSilentGallery(w, h, primary, border, surface)
                SceneRecipeId.FROSTED_PANELS -> drawFrostedPanels(w, h, primary, accent, surface)
                SceneRecipeId.SOFT_EXTRUDE -> drawSoftExtrude(w, h, bgAlt, surface, primary)
                SceneRecipeId.POSTER_BRUTAL -> drawPosterBrutal(w, h, primary, secondary, accent, text)
                SceneRecipeId.CYBER_HUD -> drawCyberHud(w, h, primary, secondary, accent)
                SceneRecipeId.PIXEL_WINDOW -> drawPixelWindow(w, h, primary, secondary, accent, bgAlt)
                SceneRecipeId.PASTEL_CLAY_BLOBS -> drawPastelClay(w, h, primary, secondary, accent, surface)
                SceneRecipeId.BENTO_MODULES -> drawBento(w, h, primary, secondary, surface, border)
                SceneRecipeId.MAGAZINE_SPREAD -> drawMagazine(w, h, primary, border, surface, text)
                SceneRecipeId.SWISS_RULE_GRID -> drawSwissGrid(w, h, primary, border, text)
                SceneRecipeId.AURORA_RIBBONS -> drawAurora(w, h, primary, secondary, accent, bg)
                SceneRecipeId.Y2K_CHROME_CAPSULE -> drawY2K(w, h, primary, accent, border)
                SceneRecipeId.VAPORWAVE_HORIZON -> drawVaporwave(w, h, primary, secondary, accent)
                SceneRecipeId.MEMPHIS_SHAPES -> drawMemphis(w, h, primary, secondary, accent, text)
                SceneRecipeId.ARCHITECT_BLUEPRINT -> drawBlueprint(w, h, primary, accent, border)
                SceneRecipeId.SLATE_CHALKBOARD -> drawChalkboard(w, h, primary, accent, border)
                SceneRecipeId.SKETCH_NOTEBOOK -> drawSketch(w, h, primary, secondary, accent, text)
                SceneRecipeId.TACTILE_PAPER_BEVEL -> drawTactilePaper(w, h, bgAlt, surface, border, primary)
                SceneRecipeId.ART_DECO_SUNBURST -> drawArtDeco(w, h, primary, border)
                SceneRecipeId.ISOMETRIC_PLATFORM -> drawIsometricPlatform(w, h, primary, secondary, accent)
                SceneRecipeId.LOW_POLY_FACETS -> drawLowPoly(w, h, primary, secondary, accent, bgAlt)
                SceneRecipeId.CLAY_STUDIO_SPHERES -> drawClaySpheres(w, h, primary, secondary, accent)
                SceneRecipeId.GLASS_PRISM_3D -> drawGlassPrism(w, h, primary, secondary, accent)
                SceneRecipeId.LIQUID_CHROME_RIBBON -> drawLiquidChrome(w, h, primary, secondary, border)
                SceneRecipeId.HOLO_FOIL_SWEEP -> drawHoloFoil(w, h, primary, secondary, accent)
                SceneRecipeId.VOXEL_ISLAND -> drawVoxelIsland(w, h, primary, secondary, accent)
                SceneRecipeId.PARALLAX_LAYERS -> drawParallax(w, h, primary, secondary, accent)
                SceneRecipeId.IMMERSIVE_ORBIT -> drawImmersiveOrbit(w, h, primary, secondary, accent)
                SceneRecipeId.INFLATED_VINYL -> drawInflatedVinyl(w, h, primary, secondary, accent)
                SceneRecipeId.GEODESIC_WIREFRAME -> drawWireframe(w, h, primary, secondary)
                SceneRecipeId.PARTICLE_CONSTELLATION -> drawParticles(w, h, primary, secondary, accent)
                SceneRecipeId.PAPER_CUT_LAYERS -> drawPaperCut(w, h, primary, secondary, accent, bgAlt)
                SceneRecipeId.ORIGAMI_FOLD -> drawOrigami(w, h, primary, secondary, accent)
                SceneRecipeId.TOON_CEL_HERO -> drawToonCel(w, h, primary, secondary, accent, text)
                SceneRecipeId.CINEMATIC_BOKEH -> drawBokeh(w, h, primary, secondary, accent, bgAlt)
                SceneRecipeId.FLOATING_SOLIDS -> drawFloatingSolids(w, h, primary, secondary, accent)
                SceneRecipeId.EXPLODED_ASSEMBLY -> drawExploded(w, h, primary, secondary, accent, border)
                SceneRecipeId.SCROLL_CHAPTERS -> drawScrollChapters(w, h, primary, secondary, accent, border)
                SceneRecipeId.PRODUCT_TURNTABLE -> drawTurntable(w, h, primary, secondary, accent)
                SceneRecipeId.ISOMETRIC_ROOM -> drawIsometricRoom(w, h, primary, secondary, accent, bgAlt)
                SceneRecipeId.DEEP_SPACE_GALAXY -> drawGalaxy(w, h, primary, secondary, accent)
                SceneRecipeId.SYNTHWAVE_SUN_GRID -> drawSynthwave(w, h, primary, secondary, accent)
                SceneRecipeId.EXTRUDED_TITLE_3D -> drawTypography3D(w, h, primary, secondary, accent)
                SceneRecipeId.SMOOTH_METABALLS -> drawMetaballs(w, h, primary, secondary, accent)
                SceneRecipeId.FROSTED_POLYMER -> drawFrostedPolymer(w, h, primary, secondary, surface)
                SceneRecipeId.FACETED_CRYSTAL -> drawCrystal(w, h, primary, secondary, accent)
                SceneRecipeId.RETRO_PS1_DITHER -> drawRetroPs1(w, h, primary, secondary, accent, bgAlt)
                SceneRecipeId.PHYSICS_SANDBOX -> drawPhysics(w, h, primary, secondary, accent, border)
                SceneRecipeId.FLUID_VELOCITY_DYE -> drawFluid(w, h, primary, secondary, accent)
            }
        }
    }
}

private fun parseHex(hex: String, fb: Color): Color =
    runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrDefault(fb)

private fun DrawScope.drawTerminal(w: Float, h: Float, p: Color, bd: Color, bgAlt: Color) {
    drawRect(bgAlt, size = Size(w, h * 0.28f))
    drawLine(bd, Offset(0f, h * 0.28f), Offset(w, h * 0.28f), strokeWidth = 1.5f)
    listOf(Color(0xFFFF5F56), Color(0xFFFFBD2E), Color(0xFF27C93F)).forEachIndexed { i, c ->
        drawCircle(c, radius = h * 0.055f, center = Offset(w * 0.08f + i * h * 0.16f, h * 0.14f))
    }
    drawLine(p, Offset(w * 0.08f, h * 0.50f), Offset(w * 0.42f, h * 0.50f), strokeWidth = h * 0.06f, cap = StrokeCap.Round)
    drawLine(p.copy(alpha = 0.45f), Offset(w * 0.08f, h * 0.72f), Offset(w * 0.68f, h * 0.72f), strokeWidth = h * 0.045f, cap = StrokeCap.Round)
    drawRect(p, topLeft = Offset(w * 0.47f, h * 0.45f), size = Size(w * 0.03f, h * 0.12f))
}

private fun DrawScope.drawSilentGallery(w: Float, h: Float, p: Color, bd: Color, sf: Color) {
    drawRoundRect(sf, Offset(w * 0.1f, h * 0.18f), Size(w * 0.8f, h * 0.64f), CornerRadius(8f), )
    drawRoundRect(bd, Offset(w * 0.1f, h * 0.18f), Size(w * 0.8f, h * 0.64f), CornerRadius(8f), style = Stroke(1.5f))
    drawRect(p, Offset(w * 0.18f, h * 0.36f), Size(w * 0.36f, h * 0.09f))
    drawLine(bd, Offset(w * 0.18f, h * 0.58f), Offset(w * 0.76f, h * 0.58f), strokeWidth = 2f)
}

private fun DrawScope.drawFrostedPanels(w: Float, h: Float, p: Color, a: Color, sf: Color) {
    drawCircle(p.copy(alpha = 0.55f), h * 0.55f, Offset(w * 0.25f, h * 0.3f))
    drawCircle(a.copy(alpha = 0.5f), h * 0.48f, Offset(w * 0.78f, h * 0.75f))
    drawRoundRect(sf.copy(alpha = 0.62f), Offset(w * 0.14f, h * 0.16f), Size(w * 0.72f, h * 0.68f), CornerRadius(18f))
    drawRoundRect(Color.White.copy(alpha = 0.65f), Offset(w * 0.14f, h * 0.16f), Size(w * 0.72f, h * 0.68f), CornerRadius(18f), style = Stroke(2f))
}

private fun DrawScope.drawSoftExtrude(w: Float, h: Float, bgAlt: Color, sf: Color, p: Color) {
    drawRoundRect(bgAlt.copy(alpha = 0.9f), Offset(w * 0.16f, h * 0.22f), Size(w * 0.68f, h * 0.58f), CornerRadius(24f))
    drawRoundRect(sf, Offset(w * 0.15f, h * 0.20f), Size(w * 0.68f, h * 0.58f), CornerRadius(24f))
    drawCircle(p.copy(alpha = 0.22f), h * 0.18f, Offset(w * 0.30f, h * 0.49f))
    drawRoundRect(p, Offset(w * 0.46f, h * 0.42f), Size(w * 0.28f, h * 0.14f), CornerRadius(12f))
}

private fun DrawScope.drawPosterBrutal(w: Float, h: Float, p: Color, s: Color, a: Color, ink: Color) {
    drawRect(a, Offset(w * 0.08f, h * 0.18f), Size(w * 0.5f, h * 0.64f))
    drawRect(ink, Offset(w * 0.11f, h * 0.22f), Size(w * 0.5f, h * 0.64f))
    drawRect(p, Offset(w * 0.08f, h * 0.18f), Size(w * 0.5f, h * 0.64f))
    drawRect(ink, Offset(w * 0.08f, h * 0.18f), Size(w * 0.5f, h * 0.64f), style = Stroke(4f))
    drawRect(ink, Offset(w * 0.66f, h * 0.28f), Size(w * 0.24f, h * 0.46f))
    drawRect(s, Offset(w * 0.63f, h * 0.24f), Size(w * 0.24f, h * 0.46f))
    drawRect(ink, Offset(w * 0.63f, h * 0.24f), Size(w * 0.24f, h * 0.46f), style = Stroke(4f))
}

private fun DrawScope.drawCyberHud(w: Float, h: Float, p: Color, s: Color, a: Color) {
    for (i in 1..4) drawLine(p.copy(alpha = 0.18f), Offset(0f, h * i / 5f), Offset(w, h * i / 5f), 1f)
    val bracket = h * 0.24f
    listOf(
        Offset(w * 0.06f, h * 0.16f) to Offset(1f, 1f),
        Offset(w * 0.94f, h * 0.16f) to Offset(-1f, 1f),
        Offset(w * 0.06f, h * 0.84f) to Offset(1f, -1f),
        Offset(w * 0.94f, h * 0.84f) to Offset(-1f, -1f)
    ).forEach { (pt, dir) ->
        drawLine(p, pt, Offset(pt.x + bracket * dir.x, pt.y), 3f)
        drawLine(p, pt, Offset(pt.x, pt.y + bracket * dir.y), 3f)
    }
    drawRect(s, Offset(w * 0.22f, h * 0.44f), Size(w * 0.36f, h * 0.12f))
    drawCircle(a, h * 0.08f, Offset(w * 0.72f, h * 0.5f), style = Stroke(3f))
}

private fun DrawScope.drawPixelWindow(w: Float, h: Float, p: Color, s: Color, a: Color, bgAlt: Color) {
    val px = (h / 7f).coerceAtLeast(6f)
    drawRect(bgAlt, Offset(0f, 0f), Size(w, px * 1.8f))
    drawRect(p, Offset(px * 0.6f, px * 2.8f), Size(px, px))
    drawRect(p, Offset(px * 1.8f, px * 2.8f), Size(px, px))
    drawRect(s, Offset(px * 3.0f, px * 2.8f), Size(px, px))
    drawRect(a, Offset(w * 0.6f, px * 2.5f), Size(px * 3f, px * 1.2f))
    drawRect(p, Offset(w * 0.6f, px * 4.2f), Size(px * 2f, px * 1.2f))
}

private fun DrawScope.drawPastelClay(w: Float, h: Float, p: Color, s: Color, a: Color, sf: Color) {
    drawRoundRect(a.copy(alpha = 0.8f), Offset(w * 0.08f, h * 0.2f), Size(w * 0.44f, h * 0.6f), CornerRadius(h * 0.32f))
    drawRoundRect(p.copy(alpha = 0.85f), Offset(w * 0.48f, h * 0.16f), Size(w * 0.42f, h * 0.52f), CornerRadius(h * 0.28f))
    drawCircle(s, h * 0.2f, Offset(w * 0.55f, h * 0.68f))
    drawCircle(sf.copy(alpha = 0.5f), h * 0.07f, Offset(w * 0.22f, h * 0.36f))
}

private fun DrawScope.drawBento(w: Float, h: Float, p: Color, s: Color, sf: Color, bd: Color) {
    val pad = 8f
    drawRoundRect(p, Offset(pad, pad), Size(w * 0.52f - pad, h - pad * 2), CornerRadius(12f))
    drawRoundRect(sf, Offset(w * 0.55f, pad), Size(w * 0.45f - pad, h * 0.45f - pad), CornerRadius(10f))
    drawRoundRect(bd, Offset(w * 0.55f, pad), Size(w * 0.45f - pad, h * 0.45f - pad), CornerRadius(10f), style = Stroke(1.5f))
    drawRoundRect(s, Offset(w * 0.55f, h * 0.52f), Size(w * 0.45f - pad, h * 0.48f - pad), CornerRadius(10f))
}

private fun DrawScope.drawMagazine(w: Float, h: Float, p: Color, bd: Color, sf: Color, ink: Color) {
    drawRect(sf, size = size)
    drawRect(p, Offset(w * 0.08f, h * 0.18f), Size(w * 0.28f, h * 0.08f))
    drawLine(ink, Offset(w * 0.08f, h * 0.36f), Offset(w * 0.92f, h * 0.36f), 3f)
    drawLine(bd, Offset(w * 0.08f, h * 0.54f), Offset(w * 0.72f, h * 0.54f), 2f)
    drawLine(bd, Offset(w * 0.08f, h * 0.72f), Offset(w * 0.58f, h * 0.72f), 2f)
    drawRect(p.copy(alpha = 0.22f), Offset(w * 0.76f, h * 0.46f), Size(w * 0.16f, h * 0.36f))
}

private fun DrawScope.drawSwissGrid(w: Float, h: Float, p: Color, bd: Color, ink: Color) {
    for (i in 1..3) drawLine(bd, Offset(w * i / 4f, 0f), Offset(w * i / 4f, h), 1.5f)
    drawLine(bd, Offset(0f, h * 0.5f), Offset(w, h * 0.5f), 1.5f)
    drawRect(p, Offset(w * 0.0f, 0f), Size(w * 0.25f, h * 0.5f))
    drawRect(ink, Offset(w * 0.25f, h * 0.5f), Size(w * 0.5f, h * 0.14f))
}

private fun DrawScope.drawAurora(w: Float, h: Float, p: Color, s: Color, a: Color, bg: Color) {
    drawRect(bg, size = size)
    val path1 = Path().apply {
        moveTo(0f, h * 0.7f); cubicTo(w * 0.3f, h * 0.1f, w * 0.65f, h * 0.95f, w, h * 0.25f)
        lineTo(w, h); lineTo(0f, h); close()
    }
    drawPath(path1, Brush.horizontalGradient(listOf(p.copy(alpha = 0.55f), s.copy(alpha = 0.55f), a.copy(alpha = 0.55f))))
    val path2 = Path().apply {
        moveTo(0f, h * 0.45f); cubicTo(w * 0.35f, h * 0.85f, w * 0.7f, h * 0.1f, w, h * 0.5f)
        lineTo(w, 0f); lineTo(0f, 0f); close()
    }
    drawPath(path2, Brush.horizontalGradient(listOf(a.copy(alpha = 0.35f), p.copy(alpha = 0.45f))))
}

private fun DrawScope.drawY2K(w: Float, h: Float, p: Color, a: Color, bd: Color) {
    drawRect(Brush.horizontalGradient(listOf(Color(0xFFCBD5E1), Color(0xFFF8FAFC), Color(0xFFCBD5E1))))
    drawRoundRect(Brush.verticalGradient(listOf(Color.White, p.copy(alpha = 0.55f))), Offset(w * 0.12f, h * 0.26f), Size(w * 0.36f, h * 0.48f), CornerRadius(h * 0.3f))
    drawRoundRect(bd, Offset(w * 0.12f, h * 0.26f), Size(w * 0.36f, h * 0.48f), CornerRadius(h * 0.3f), style = Stroke(2f))
    drawRoundRect(Brush.verticalGradient(listOf(Color.White, a.copy(alpha = 0.65f))), Offset(w * 0.54f, h * 0.32f), Size(w * 0.34f, h * 0.36f), CornerRadius(h * 0.3f))
}

private fun DrawScope.drawVaporwave(w: Float, h: Float, p: Color, s: Color, a: Color) {
    drawRect(Brush.verticalGradient(listOf(s.copy(alpha = 0.8f), p.copy(alpha = 0.45f), Color(0xFF241047))))
    drawCircle(Brush.verticalGradient(listOf(a, p)), h * 0.34f, Offset(w * 0.5f, h * 0.52f))
    for (i in 0..3) {
        val y = h * (0.58f + i * 0.1f)
        drawLine(Color(0xFF241047), Offset(0f, y), Offset(w, y), 2.5f)
    }
    drawLine(s, Offset(0f, h * 0.72f), Offset(w, h * 0.72f), 2f)
}

private fun DrawScope.drawMemphis(w: Float, h: Float, p: Color, s: Color, a: Color, ink: Color) {
    drawCircle(a, h * 0.22f, Offset(w * 0.18f, h * 0.45f))
    drawCircle(ink, h * 0.22f, Offset(w * 0.18f, h * 0.45f), style = Stroke(2.5f))
    val tri = Path().apply { moveTo(w * 0.5f, h * 0.18f); lineTo(w * 0.64f, h * 0.78f); lineTo(w * 0.36f, h * 0.78f); close() }
    drawPath(tri, p)
    val zig = Path().apply { moveTo(w * 0.72f, h * 0.65f); lineTo(w * 0.78f, h * 0.35f); lineTo(w * 0.84f, h * 0.65f); lineTo(w * 0.9f, h * 0.35f) }
    drawPath(zig, s, style = Stroke(4f, cap = StrokeCap.Round))
}

private fun DrawScope.drawBlueprint(w: Float, h: Float, p: Color, a: Color, bd: Color) {
    val step = 18f
    var x = 0f; while (x < w) { drawLine(bd.copy(alpha = 0.28f), Offset(x, 0f), Offset(x, h), 1f); x += step }
    var y = 0f; while (y < h) { drawLine(bd.copy(alpha = 0.28f), Offset(0f, y), Offset(w, y), 1f); y += step }
    drawRect(p.copy(alpha = 0.85f), Offset(w * 0.2f, h * 0.22f), Size(w * 0.6f, h * 0.52f), style = Stroke(2.5f))
    drawLine(a, Offset(w * 0.2f, h * 0.84f), Offset(w * 0.8f, h * 0.84f), 2f)
    drawLine(a, Offset(w * 0.2f, h * 0.78f), Offset(w * 0.2f, h * 0.9f), 2f)
    drawLine(a, Offset(w * 0.8f, h * 0.78f), Offset(w * 0.8f, h * 0.9f), 2f)
}

private fun DrawScope.drawChalkboard(w: Float, h: Float, p: Color, a: Color, bd: Color) {
    drawRect(bd, Offset(0f, 0f), Size(w, h), style = Stroke(8f))
    val wave = Path().apply { moveTo(w * 0.14f, h * 0.55f); quadraticTo(w * 0.35f, h * 0.28f, w * 0.56f, h * 0.58f); quadraticTo(w * 0.74f, h * 0.8f, w * 0.88f, h * 0.42f) }
    drawPath(wave, p, style = Stroke(3.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 6f))))
    drawCircle(a, h * 0.12f, Offset(w * 0.22f, h * 0.35f), style = Stroke(3f))
}

private fun DrawScope.drawSketch(w: Float, h: Float, p: Color, s: Color, a: Color, ink: Color) {
    for (i in 1..3) drawLine(Color(0xFF93C5FD).copy(alpha = 0.5f), Offset(0f, h * i / 4f), Offset(w, h * i / 4f), 1.2f)
    val sq = Path().apply { moveTo(w * 0.14f, h * 0.25f); lineTo(w * 0.42f, h * 0.22f); lineTo(w * 0.44f, h * 0.74f); lineTo(w * 0.12f, h * 0.78f); close() }
    drawPath(sq, ink, style = Stroke(2.5f))
    drawCircle(p, h * 0.16f, Offset(w * 0.68f, h * 0.48f), style = Stroke(3f))
    drawLine(s, Offset(w * 0.46f, h * 0.5f), Offset(w * 0.54f, h * 0.5f), 2.5f)
}

private fun DrawScope.drawTactilePaper(w: Float, h: Float, bgAlt: Color, sf: Color, bd: Color, p: Color) {
    drawRoundRect(sf, Offset(w * 0.1f, h * 0.16f), Size(w * 0.8f, h * 0.68f), CornerRadius(12f))
    drawRoundRect(bd, Offset(w * 0.1f, h * 0.16f), Size(w * 0.8f, h * 0.68f), CornerRadius(12f), style = Stroke(2f))
    drawLine(Color.White.copy(alpha = 0.8f), Offset(w * 0.12f, h * 0.18f), Offset(w * 0.88f, h * 0.18f), 2f)
    drawRect(p, Offset(w * 0.18f, h * 0.35f), Size(w * 0.42f, h * 0.14f))
    drawRect(bgAlt, Offset(w * 0.18f, h * 0.56f), Size(w * 0.62f, h * 0.12f))
}

private fun DrawScope.drawArtDeco(w: Float, h: Float, p: Color, bd: Color) {
    val cx = w / 2f; val cy = h * 0.92f
    for (i in -5..5) {
        val ang = -PI / 2 + i * 0.22
        drawLine(p.copy(alpha = 0.7f), Offset(cx, cy), Offset(cx + (cos(ang) * h * 1.15f).toFloat(), cy + (sin(ang) * h * 1.15f).toFloat()), 2f)
    }
    drawRect(bd, Offset(w * 0.08f, h * 0.14f), Size(w * 0.84f, h * 0.72f), style = Stroke(2f))
    drawArc(p, 180f, 180f, false, Offset(cx - h * 0.36f, cy - h * 0.36f), Size(h * 0.72f, h * 0.72f), style = Stroke(3f))
}

private fun DrawScope.drawIsometricPlatform(w: Float, h: Float, p: Color, s: Color, a: Color) {
    val cx = w * 0.5f; val cy = h * 0.48f; val r = h * 0.36f
    val top = Path().apply { moveTo(cx, cy - r * 0.8f); lineTo(cx + r * 1.4f, cy - r * 0.1f); lineTo(cx, cy + r * 0.6f); lineTo(cx - r * 1.4f, cy - r * 0.1f); close() }
    val left = Path().apply { moveTo(cx - r * 1.4f, cy - r * 0.1f); lineTo(cx, cy + r * 0.6f); lineTo(cx, cy + r * 1.15f); lineTo(cx - r * 1.4f, cy + r * 0.45f); close() }
    val right = Path().apply { moveTo(cx + r * 1.4f, cy - r * 0.1f); lineTo(cx, cy + r * 0.6f); lineTo(cx, cy + r * 1.15f); lineTo(cx + r * 1.4f, cy + r * 0.45f); close() }
    drawPath(top, p); drawPath(left, s); drawPath(right, a)
}

private fun DrawScope.drawLowPoly(w: Float, h: Float, p: Color, s: Color, a: Color, bgAlt: Color) {
    drawPath(Path().apply { moveTo(0f, h); lineTo(w * 0.25f, h * 0.2f); lineTo(w * 0.48f, h); close() }, p)
    drawPath(Path().apply { moveTo(w * 0.25f, h * 0.2f); lineTo(w * 0.62f, h * 0.32f); lineTo(w * 0.48f, h); close() }, s)
    drawPath(Path().apply { moveTo(w * 0.62f, h * 0.32f); lineTo(w, h * 0.15f); lineTo(w, h); lineTo(w * 0.48f, h); close() }, a)
    drawPath(Path().apply { moveTo(w * 0.25f, h * 0.2f); lineTo(w * 0.62f, h * 0.32f); lineTo(w * 0.46f, 0f); close() }, bgAlt)
}

private fun DrawScope.drawClaySpheres(w: Float, h: Float, p: Color, s: Color, a: Color) {
    drawCircle(Brush.radialGradient(listOf(Color.White.copy(0.6f), p), Offset(w * 0.28f, h * 0.38f), h * 0.38f), h * 0.32f, Offset(w * 0.32f, h * 0.52f))
    drawCircle(Brush.radialGradient(listOf(Color.White.copy(0.55f), a), Offset(w * 0.56f, h * 0.32f), h * 0.32f), h * 0.26f, Offset(w * 0.6f, h * 0.46f))
    drawCircle(Brush.radialGradient(listOf(Color.White.copy(0.55f), s), Offset(w * 0.76f, h * 0.56f), h * 0.24f), h * 0.2f, Offset(w * 0.78f, h * 0.66f))
}

private fun DrawScope.drawGlassPrism(w: Float, h: Float, p: Color, s: Color, a: Color) {
    val tri = Path().apply { moveTo(w * 0.5f, h * 0.1f); lineTo(w * 0.78f, h * 0.85f); lineTo(w * 0.22f, h * 0.85f); close() }
    drawPath(tri, Brush.linearGradient(listOf(a.copy(0.65f), p.copy(0.45f), s.copy(0.55f))))
    drawPath(tri, Color.White.copy(0.8f), style = Stroke(2.5f))
    drawLine(a, Offset(w * 0.05f, h * 0.62f), Offset(w * 0.38f, h * 0.48f), 3f)
    drawLine(p, Offset(w * 0.62f, h * 0.48f), Offset(w * 0.95f, h * 0.35f), 3f)
}

private fun DrawScope.drawLiquidChrome(w: Float, h: Float, p: Color, s: Color, bd: Color) {
    val ribbon = Path().apply { moveTo(0f, h * 0.68f); cubicTo(w * 0.28f, h * 0.02f, w * 0.62f, h * 1.05f, w, h * 0.28f) }
    drawPath(ribbon, Brush.horizontalGradient(listOf(s, p, bd, p)), style = Stroke(h * 0.26f, cap = StrokeCap.Round))
    drawPath(ribbon, Color.White.copy(0.7f), style = Stroke(h * 0.06f, cap = StrokeCap.Round))
}

private fun DrawScope.drawHoloFoil(w: Float, h: Float, p: Color, s: Color, a: Color) {
    drawRect(Brush.linearGradient(listOf(p, a, s, Color(0xFFF6A6C7), p), start = Offset(0f, 0f), end = Offset(w, h)))
    drawLine(Color.White.copy(0.7f), Offset(w * 0.15f, h), Offset(w * 0.48f, 0f), 14f)
    drawLine(Color.White.copy(0.45f), Offset(w * 0.58f, h), Offset(w * 0.85f, 0f), 8f)
}

private fun DrawScope.drawVoxelIsland(w: Float, h: Float, p: Color, s: Color, a: Color) {
    val sz = (h * 0.26f)
    for (i in 0..3) {
        val x = w * 0.22f + i * sz * 1.15f
        val y = h * (if (i == 1 || i == 2) 0.38f else 0.52f)
        drawRect(s, Offset(x, y + sz * 0.4f), Size(sz, sz * 0.7f))
        drawRect(p, Offset(x, y), Size(sz, sz * 0.45f))
    }
    drawRect(a, Offset(w * 0.52f, h * 0.2f), Size(sz * 0.9f, sz * 0.9f))
}

private fun DrawScope.drawParallax(w: Float, h: Float, p: Color, s: Color, a: Color) {
    drawCircle(a.copy(0.38f), h * 0.55f, Offset(w * 0.18f, h * 0.25f))
    drawRoundRect(p.copy(0.55f), Offset(w * 0.42f, h * 0.42f), Size(w * 0.65f, h * 0.75f), CornerRadius(40f))
    drawRoundRect(s.copy(0.7f), Offset(-w * 0.08f, h * 0.62f), Size(w * 0.7f, h * 0.6f), CornerRadius(30f))
}

private fun DrawScope.drawImmersiveOrbit(w: Float, h: Float, p: Color, s: Color, a: Color) {
    val cx = w * 0.5f; val cy = h * 0.5f
    drawOval(p.copy(0.6f), Offset(cx - h * 0.75f, cy - h * 0.2f), Size(h * 1.5f, h * 0.4f), style = Stroke(2.5f))
    drawOval(a.copy(0.65f), Offset(cx - h * 0.55f, cy - h * 0.38f), Size(h * 1.1f, h * 0.76f), style = Stroke(2f))
    drawCircle(s, h * 0.19f, Offset(cx, cy))
    drawCircle(a, h * 0.06f, Offset(cx + h * 0.72f, cy))
}

private fun DrawScope.drawInflatedVinyl(w: Float, h: Float, p: Color, s: Color, a: Color) {
    drawRoundRect(Brush.verticalGradient(listOf(p, s)), Offset(w * 0.12f, h * 0.2f), Size(w * 0.42f, h * 0.62f), CornerRadius(h * 0.34f))
    drawOval(Color.White.copy(0.6f), Offset(w * 0.19f, h * 0.27f), Size(w * 0.16f, h * 0.14f))
    drawCircle(Brush.radialGradient(listOf(Color.White.copy(0.75f), a), Offset(w * 0.68f, h * 0.38f), h * 0.34f), h * 0.28f, Offset(w * 0.72f, h * 0.5f))
}

private fun DrawScope.drawWireframe(w: Float, h: Float, p: Color, s: Color) {
    val cx = w * 0.5f; val cy = h * 0.5f; val r = h * 0.38f
    drawCircle(p, r, Offset(cx, cy), style = Stroke(1.8f))
    drawOval(p, Offset(cx - r, cy - r * 0.42f), Size(r * 2, r * 0.84f), style = Stroke(1.4f))
    drawOval(s, Offset(cx - r * 0.42f, cy - r), Size(r * 0.84f, r * 2), style = Stroke(1.4f))
    drawCircle(p, 4f, Offset(cx - r, cy))
    drawCircle(p, 4f, Offset(cx + r, cy))
}

private fun DrawScope.drawParticles(w: Float, h: Float, p: Color, s: Color, a: Color) {
    val pts = listOf(0.12f to 0.3f, 0.28f to 0.65f, 0.42f to 0.25f, 0.56f to 0.72f, 0.7f to 0.38f, 0.86f to 0.6f, 0.34f to 0.42f)
    pts.forEachIndexed { i, (px, py) ->
        if (i > 0) drawLine(p.copy(0.35f), Offset(w * pts[i - 1].first, h * pts[i - 1].second), Offset(w * px, h * py), 1.3f)
    }
    pts.forEachIndexed { i, (px, py) ->
        drawCircle(if (i % 3 == 0) a else if (i % 2 == 0) p else s, if (i % 2 == 0) 5f else 3.5f, Offset(w * px, h * py))
    }
}

private fun DrawScope.drawPaperCut(w: Float, h: Float, p: Color, s: Color, a: Color, bgAlt: Color) {
    drawPath(Path().apply { moveTo(0f, h * 0.38f); cubicTo(w * 0.3f, h * 0.12f, w * 0.7f, h * 0.62f, w, h * 0.28f); lineTo(w, h); lineTo(0f, h); close() }, bgAlt)
    drawPath(Path().apply { moveTo(0f, h * 0.56f); cubicTo(w * 0.35f, h * 0.34f, w * 0.68f, h * 0.78f, w, h * 0.46f); lineTo(w, h); lineTo(0f, h); close() }, p)
    drawPath(Path().apply { moveTo(0f, h * 0.74f); cubicTo(w * 0.28f, h * 0.56f, w * 0.72f, h * 0.92f, w, h * 0.68f); lineTo(w, h); lineTo(0f, h); close() }, s)
    drawCircle(a, h * 0.16f, Offset(w * 0.78f, h * 0.26f))
}

private fun DrawScope.drawOrigami(w: Float, h: Float, p: Color, s: Color, a: Color) {
    drawPath(Path().apply { moveTo(w * 0.5f, h * 0.12f); lineTo(w * 0.2f, h * 0.8f); lineTo(w * 0.5f, h * 0.62f); close() }, p)
    drawPath(Path().apply { moveTo(w * 0.5f, h * 0.12f); lineTo(w * 0.8f, h * 0.8f); lineTo(w * 0.5f, h * 0.62f); close() }, s)
    drawPath(Path().apply { moveTo(w * 0.2f, h * 0.8f); lineTo(w * 0.5f, h * 0.62f); lineTo(w * 0.8f, h * 0.8f); close() }, a)
}

private fun DrawScope.drawToonCel(w: Float, h: Float, p: Color, s: Color, a: Color, ink: Color) {
    drawCircle(ink, h * 0.32f, Offset(w * 0.38f + 5f, h * 0.5f + 5f))
    drawCircle(p, h * 0.32f, Offset(w * 0.38f, h * 0.5f))
    drawArc(a, 180f, 120f, true, Offset(w * 0.38f - h * 0.32f, h * 0.18f), Size(h * 0.64f, h * 0.64f))
    drawCircle(ink, h * 0.32f, Offset(w * 0.38f, h * 0.5f), style = Stroke(3.5f))
    drawRoundRect(s, Offset(w * 0.6f, h * 0.34f), Size(w * 0.26f, h * 0.32f), CornerRadius(12f))
    drawRoundRect(ink, Offset(w * 0.6f, h * 0.34f), Size(w * 0.26f, h * 0.32f), CornerRadius(12f), style = Stroke(3f))
}

private fun DrawScope.drawBokeh(w: Float, h: Float, p: Color, s: Color, a: Color, bgAlt: Color) {
    drawRect(Brush.linearGradient(listOf(bgAlt, p.copy(0.28f))))
    drawCircle(a.copy(0.36f), h * 0.34f, Offset(w * 0.22f, h * 0.38f))
    drawCircle(Color.White.copy(0.28f), h * 0.24f, Offset(w * 0.54f, h * 0.62f))
    drawCircle(s.copy(0.34f), h * 0.28f, Offset(w * 0.78f, h * 0.32f))
    drawCircle(p.copy(0.24f), h * 0.18f, Offset(w * 0.42f, h * 0.26f))
}

private fun DrawScope.drawFloatingSolids(w: Float, h: Float, p: Color, s: Color, a: Color) {
    drawCircle(p, h * 0.2f, Offset(w * 0.2f, h * 0.38f))
    drawRoundRect(a, Offset(w * 0.44f, h * 0.2f), Size(h * 0.36f, h * 0.36f), CornerRadius(10f))
    drawCircle(s, h * 0.16f, Offset(w * 0.78f, h * 0.62f), style = Stroke(8f))
}

private fun DrawScope.drawExploded(w: Float, h: Float, p: Color, s: Color, a: Color, bd: Color) {
    drawLine(bd, Offset(w * 0.5f, h * 0.12f), Offset(w * 0.5f, h * 0.88f), 1.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f)))
    drawRect(p, Offset(w * 0.34f, h * 0.14f), Size(w * 0.32f, h * 0.15f))
    drawRect(s, Offset(w * 0.3f, h * 0.42f), Size(w * 0.4f, h * 0.16f))
    drawRect(a, Offset(w * 0.36f, h * 0.71f), Size(w * 0.28f, h * 0.15f))
}

private fun DrawScope.drawScrollChapters(w: Float, h: Float, p: Color, s: Color, a: Color, bd: Color) {
    listOf(0.2f, 0.5f, 0.8f).forEachIndexed { idx, xFrac ->
        val col = if (idx == 0) p else if (idx == 1) s else a
        drawRoundRect(col, Offset(w * xFrac - h * 0.14f, h * 0.28f), Size(h * 0.28f, h * 0.44f), CornerRadius(8f))
        if (idx < 2) drawLine(bd, Offset(w * xFrac + h * 0.18f, h * 0.5f), Offset(w * (xFrac + 0.3f) - h * 0.18f, h * 0.5f), 2f)
    }
}

private fun DrawScope.drawTurntable(w: Float, h: Float, p: Color, s: Color, a: Color) {
    drawOval(s.copy(0.32f), Offset(w * 0.2f, h * 0.64f), Size(w * 0.6f, h * 0.24f))
    drawRoundRect(p, Offset(w * 0.38f, h * 0.22f), Size(w * 0.24f, h * 0.48f), CornerRadius(12f))
    drawOval(a, Offset(w * 0.2f, h * 0.64f), Size(w * 0.6f, h * 0.24f), style = Stroke(2.5f))
}

private fun DrawScope.drawIsometricRoom(w: Float, h: Float, p: Color, s: Color, a: Color, bgAlt: Color) {
    drawPath(Path().apply { moveTo(w * 0.15f, h * 0.18f); lineTo(w * 0.5f, h * 0.35f); lineTo(w * 0.5f, h * 0.86f); lineTo(w * 0.15f, h * 0.68f); close() }, bgAlt)
    drawPath(Path().apply { moveTo(w * 0.85f, h * 0.18f); lineTo(w * 0.5f, h * 0.35f); lineTo(w * 0.5f, h * 0.86f); lineTo(w * 0.85f, h * 0.68f); close() }, s.copy(0.4f))
    drawPath(Path().apply { moveTo(w * 0.5f, h * 0.86f); lineTo(w * 0.15f, h * 0.68f); lineTo(w * 0.5f, h * 0.52f); lineTo(w * 0.85f, h * 0.68f); close() }, p.copy(0.65f))
    drawRect(a, Offset(w * 0.3f, h * 0.38f), Size(w * 0.12f, h * 0.2f))
}

private fun DrawScope.drawGalaxy(w: Float, h: Float, p: Color, s: Color, a: Color) {
    drawCircle(Brush.radialGradient(listOf(s.copy(0.55f), Color.Transparent), Offset(w * 0.35f, h * 0.5f), h * 0.65f), h * 0.65f, Offset(w * 0.35f, h * 0.5f))
    drawOval(a.copy(0.7f), Offset(w * 0.48f, h * 0.42f), Size(w * 0.32f, h * 0.18f), style = Stroke(3f))
    drawCircle(p, h * 0.2f, Offset(w * 0.64f, h * 0.5f))
    listOf(0.12f to 0.25f, 0.24f to 0.72f, 0.42f to 0.18f, 0.86f to 0.24f, 0.9f to 0.74f).forEach { (sx, sy) ->
        drawCircle(Color.White, 2.5f, Offset(w * sx, h * sy))
    }
}

private fun DrawScope.drawSynthwave(w: Float, h: Float, p: Color, s: Color, a: Color) {
    drawCircle(Brush.verticalGradient(listOf(a, p)), h * 0.36f, Offset(w * 0.5f, h * 0.48f))
    val hor = h * 0.56f
    drawLine(s, Offset(0f, hor), Offset(w, hor), 2.5f)
    for (i in 1..3) drawLine(p.copy(0.7f), Offset(0f, hor + i * (h - hor) / 3.5f), Offset(w, hor + i * (h - hor) / 3.5f), 1.8f)
    for (i in -3..3) drawLine(s.copy(0.65f), Offset(w * 0.5f, hor), Offset(w * 0.5f + i * w * 0.24f, h), 1.6f)
}

private fun DrawScope.drawTypography3D(w: Float, h: Float, p: Color, s: Color, a: Color) {
    for (d in 4 downTo 1) {
        drawRoundRect(s, Offset(w * 0.2f + d * 3f, h * 0.26f + d * 3f), Size(w * 0.6f, h * 0.46f), CornerRadius(6f))
    }
    drawRoundRect(p, Offset(w * 0.2f, h * 0.26f), Size(w * 0.6f, h * 0.46f), CornerRadius(6f))
    drawRect(a, Offset(w * 0.28f, h * 0.42f), Size(w * 0.44f, h * 0.14f))
}

private fun DrawScope.drawMetaballs(w: Float, h: Float, p: Color, s: Color, a: Color) {
    drawCircle(Brush.radialGradient(listOf(p, s.copy(0.2f)), Offset(w * 0.34f, h * 0.5f), h * 0.44f), h * 0.42f, Offset(w * 0.34f, h * 0.5f))
    drawCircle(Brush.radialGradient(listOf(s, p.copy(0.2f)), Offset(w * 0.56f, h * 0.52f), h * 0.4f), h * 0.38f, Offset(w * 0.56f, h * 0.52f))
    drawCircle(Brush.radialGradient(listOf(a, s.copy(0.2f)), Offset(w * 0.72f, h * 0.44f), h * 0.3f), h * 0.28f, Offset(w * 0.72f, h * 0.44f))
}

private fun DrawScope.drawFrostedPolymer(w: Float, h: Float, p: Color, s: Color, sf: Color) {
    drawRect(Brush.verticalGradient(listOf(Color.White.copy(0.85f), s.copy(0.35f))))
    drawRoundRect(sf.copy(0.75f), Offset(w * 0.1f, h * 0.18f), Size(w * 0.8f, h * 0.64f), CornerRadius(16f))
    drawRoundRect(p.copy(0.45f), Offset(w * 0.1f, h * 0.18f), Size(w * 0.8f, h * 0.64f), CornerRadius(16f), style = Stroke(3f))
}

private fun DrawScope.drawCrystal(w: Float, h: Float, p: Color, s: Color, a: Color) {
    val c1 = Path().apply { moveTo(w * 0.5f, h * 0.08f); lineTo(w * 0.68f, h * 0.46f); lineTo(w * 0.5f, h * 0.92f); lineTo(w * 0.32f, h * 0.46f); close() }
    val c2 = Path().apply { moveTo(w * 0.24f, h * 0.32f); lineTo(w * 0.36f, h * 0.6f); lineTo(w * 0.22f, h * 0.88f); lineTo(w * 0.12f, h * 0.62f); close() }
    drawPath(c1, Brush.linearGradient(listOf(a, p, s)))
    drawPath(c2, p.copy(0.75f))
    drawPath(c1, Color.White.copy(0.85f), style = Stroke(2f))
}

private fun DrawScope.drawRetroPs1(w: Float, h: Float, p: Color, s: Color, a: Color, bgAlt: Color) {
    drawRect(bgAlt, size = size)
    val step = 12f
    var y = 0f
    while (y < h) {
        var x = if (((y / step).toInt() % 2) == 0) 0f else step / 2f
        while (x < w) { drawRect(Color.Black.copy(0.08f), Offset(x, y), Size(4f, 4f)); x += step }
        y += step
    }
    drawPath(Path().apply { moveTo(w * 0.2f, h * 0.78f); lineTo(w * 0.46f, h * 0.18f); lineTo(w * 0.78f, h * 0.72f); close() }, p)
    drawPath(Path().apply { moveTo(w * 0.46f, h * 0.18f); lineTo(w * 0.78f, h * 0.72f); lineTo(w * 0.58f, h * 0.78f); close() }, s)
    drawRect(a, Offset(w * 0.1f, h * 0.18f), Size(w * 0.16f, h * 0.1f))
}

private fun DrawScope.drawPhysics(w: Float, h: Float, p: Color, s: Color, a: Color, bd: Color) {
    drawLine(bd, Offset(w * 0.08f, h * 0.82f), Offset(w * 0.92f, h * 0.82f), 4f)
    drawCircle(p, h * 0.18f, Offset(w * 0.26f, h * 0.64f))
    drawCircle(s, h * 0.14f, Offset(w * 0.52f, h * 0.36f))
    drawCircle(a, h * 0.16f, Offset(w * 0.74f, h * 0.66f))
    drawLine(s.copy(0.5f), Offset(w * 0.52f, h * 0.52f), Offset(w * 0.52f, h * 0.76f), 2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f)))
}

private fun DrawScope.drawFluid(w: Float, h: Float, p: Color, s: Color, a: Color) {
    val sw1 = Path().apply { moveTo(0f, h * 0.35f); cubicTo(w * 0.28f, h * 0.95f, w * 0.68f, -h * 0.1f, w, h * 0.65f) }
    val sw2 = Path().apply { moveTo(0f, h * 0.72f); cubicTo(w * 0.32f, h * 0.1f, w * 0.62f, h * 0.95f, w, h * 0.25f) }
    drawPath(sw1, Brush.horizontalGradient(listOf(p, s, a)), style = Stroke(h * 0.32f, cap = StrokeCap.Round))
    drawPath(sw2, Brush.horizontalGradient(listOf(a.copy(0.65f), p.copy(0.65f))), style = Stroke(h * 0.2f, cap = StrokeCap.Round))
}
