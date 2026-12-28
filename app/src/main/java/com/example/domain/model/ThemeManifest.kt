package com.example.domain.model

import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * Typed allowlist of 50 scene recipes so no raw untrusted CSS/JS ever enters ThemeManifest v3.
 * Maps 1-to-1 with both the unified HTML Engine v3.0.0 renderer and Compose ThemeSceneArtwork.
 */
enum class SceneRecipeId(val slug: String, val engineTech: RenderEngineTech) {
    TERMINAL_CONSOLE("terminal-console", RenderEngineTech.CSS_2D),
    SILENT_GALLERY("silent-gallery", RenderEngineTech.CSS_2D),
    FROSTED_PANELS("frosted-panels", RenderEngineTech.CSS_2D),
    SOFT_EXTRUDE("soft-extrude", RenderEngineTech.CSS_2D),
    POSTER_BRUTAL("poster-brutal", RenderEngineTech.CSS_2D),
    CYBER_HUD("cyber-hud", RenderEngineTech.SVG_VECTOR),
    PIXEL_WINDOW("pixel-window", RenderEngineTech.SVG_VECTOR),
    PASTEL_CLAY_BLOBS("pastel-clay-blobs", RenderEngineTech.CSS_2D),
    BENTO_MODULES("bento-modules", RenderEngineTech.CSS_2D),
    MAGAZINE_SPREAD("magazine-spread", RenderEngineTech.CSS_2D),
    SWISS_RULE_GRID("swiss-rule-grid", RenderEngineTech.CSS_2D),
    AURORA_RIBBONS("aurora-ribbons", RenderEngineTech.CSS_2D),
    Y2K_CHROME_CAPSULE("y2k-chrome-capsule", RenderEngineTech.SVG_VECTOR),
    VAPORWAVE_HORIZON("vaporwave-horizon", RenderEngineTech.SVG_VECTOR),
    MEMPHIS_SHAPES("memphis-shapes", RenderEngineTech.SVG_VECTOR),
    ARCHITECT_BLUEPRINT("architect-blueprint", RenderEngineTech.SVG_VECTOR),
    SLATE_CHALKBOARD("slate-chalkboard", RenderEngineTech.SVG_VECTOR),
    SKETCH_NOTEBOOK("sketch-notebook", RenderEngineTech.SVG_VECTOR),
    TACTILE_PAPER_BEVEL("tactile-paper-bevel", RenderEngineTech.CSS_2D),
    ART_DECO_SUNBURST("art-deco-sunburst", RenderEngineTech.SVG_VECTOR),
    ISOMETRIC_PLATFORM("isometric-platform", RenderEngineTech.SVG_VECTOR),
    LOW_POLY_FACETS("low-poly-facets", RenderEngineTech.SVG_VECTOR),
    CLAY_STUDIO_SPHERES("clay-studio-spheres", RenderEngineTech.SVG_VECTOR),
    GLASS_PRISM_3D("glass-prism-3d", RenderEngineTech.SVG_VECTOR),
    LIQUID_CHROME_RIBBON("liquid-chrome-ribbon", RenderEngineTech.SVG_VECTOR),
    HOLO_FOIL_SWEEP("holo-foil-sweep", RenderEngineTech.CSS_2D),
    VOXEL_ISLAND("voxel-island", RenderEngineTech.SVG_VECTOR),
    PARALLAX_LAYERS("parallax-layers", RenderEngineTech.CSS_2D),
    IMMERSIVE_ORBIT("immersive-orbit", RenderEngineTech.CANVAS_3D_LITE),
    INFLATED_VINYL("inflated-vinyl", RenderEngineTech.SVG_VECTOR),
    GEODESIC_WIREFRAME("geodesic-wireframe", RenderEngineTech.SVG_VECTOR),
    PARTICLE_CONSTELLATION("particle-constellation", RenderEngineTech.CANVAS_2D),
    PAPER_CUT_LAYERS("paper-cut-layers", RenderEngineTech.SVG_VECTOR),
    ORIGAMI_FOLD("origami-fold", RenderEngineTech.SVG_VECTOR),
    TOON_CEL_HERO("toon-cel-hero", RenderEngineTech.SVG_VECTOR),
    CINEMATIC_BOKEH("cinematic-bokeh", RenderEngineTech.SVG_VECTOR),
    FLOATING_SOLIDS("floating-solids", RenderEngineTech.SVG_VECTOR),
    EXPLODED_ASSEMBLY("exploded-assembly", RenderEngineTech.SVG_VECTOR),
    SCROLL_CHAPTERS("scroll-chapters", RenderEngineTech.SVG_VECTOR),
    PRODUCT_TURNTABLE("product-turntable", RenderEngineTech.CANVAS_3D_LITE),
    ISOMETRIC_ROOM("isometric-room", RenderEngineTech.SVG_VECTOR),
    DEEP_SPACE_GALAXY("deep-space-galaxy", RenderEngineTech.CANVAS_2D),
    SYNTHWAVE_SUN_GRID("synthwave-sun-grid", RenderEngineTech.SVG_VECTOR),
    EXTRUDED_TITLE_3D("extruded-title-3d", RenderEngineTech.CSS_2D),
    SMOOTH_METABALLS("smooth-metaballs", RenderEngineTech.CANVAS_2D),
    FROSTED_POLYMER("frosted-polymer", RenderEngineTech.CSS_2D),
    FACETED_CRYSTAL("faceted-crystal", RenderEngineTech.SVG_VECTOR),
    RETRO_PS1_DITHER("retro-ps1-dither", RenderEngineTech.SVG_VECTOR),
    PHYSICS_SANDBOX("physics-sandbox", RenderEngineTech.CANVAS_2D),
    FLUID_VELOCITY_DYE("fluid-velocity-dye", RenderEngineTech.CANVAS_2D)
}

enum class RenderEngineTech(val badgeAr: String) {
    CSS_2D("خفيف CSS"),
    SVG_VECTOR("رسومي SVG"),
    CANVAS_2D("تفاعلي 2D"),
    CANVAS_3D_LITE("تفاعلي 3D")
}

enum class ThemeQualityTier(val labelAr: String, val maxDpr: Float, val enableLiveLoop: Boolean) {
    AUTO("تلقائي (متوازن)", 1.5f, true),
    HIGH("عالي الجودة", 2.0f, true),
    MEDIUM("متوسط", 1.25f, true),
    LOW("خفيف (توفير طاقة)", 1.0f, false)
}

data class ThemePaletteV3(
    val canvas: String,
    val canvasAlt: String,
    val surface: String,
    val inputBg: String,
    val text: String,
    val mutedText: String,
    val border: String,
    val primary: String,
    val secondary: String,
    val accent: String,
    val error: String,
    val success: String,
    val canvasText: String = text
)

data class ThemeGeometryV3(
    val cornerRadiusPx: Int,
    val borderWidthPx: Float,
    val fieldSpacingPx: Int,
    val heroHeightMobilePx: Int,
    val heroHeightDesktopPx: Int,
    val depthPx: Int = 0
)

data class ThemeMaterialV3(
    val model: String, // flat, frosted, clay, chrome, matte, glass, foil, paper, slate, vinyl
    val roughness: Float = 0.5f,
    val metalness: Float = 0.0f,
    val shadowCss: String = "0 2px 8px rgba(15,23,42,0.08)"
)

data class ThemeMotionV3(
    val preset: String, // static, subtle-fade, slow-orbit, parallax, particle-drift, physics, fluid
    val durationMs: Int = 180,
    val reducedMotionStrategy: String = "static-poster"
)

data class ThemeFallbackV3(
    val type: String = "static-svg-css",
    val noteAr: String? = null
)

/**
 * Authoritative ThemeManifest v3 contract (Engine v3.0.0).
 * Defines presentation metadata strictly separated from FormSchema question semantics.
 */
data class ThemeManifestV3(
    val manifestVersion: Int = MANIFEST_VERSION,
    val rendererVersion: String = RENDERER_VERSION,
    val id: ThemePresetId,
    val number: Int,
    val slug: String,
    val nameAr: String,
    val nameEn: String,
    val category: ThemeCategory,
    val bestForAr: String,
    val signatureAr: String,
    val avoidConfusables: List<String>,
    val tags: List<String>,
    val isDark: Boolean,
    val fontChoice: FormFontChoice,
    val effect: ThemeEffectType,
    val layoutPreset: FormLayoutPreset,
    val recipeId: SceneRecipeId,
    val palette: ThemePaletteV3,
    val geometry: ThemeGeometryV3,
    val material: ThemeMaterialV3,
    val motion: ThemeMotionV3,
    val fallback: ThemeFallbackV3 = ThemeFallbackV3()
) {
    fun toTokens(): ThemeTokens = ThemeTokens(
        primaryHex = palette.primary,
        secondaryHex = palette.secondary,
        accentHex = palette.accent,
        backgroundHex = palette.canvas,
        backgroundAltHex = palette.canvasAlt,
        surfaceHex = palette.surface,
        inputBgHex = palette.inputBg,
        textHex = palette.text,
        canvasTextHex = palette.canvasText,
        mutedTextHex = palette.mutedText,
        borderHex = palette.border,
        errorHex = palette.error,
        successHex = palette.success,
        cornerRadiusDp = geometry.cornerRadiusPx,
        borderWidthDp = geometry.borderWidthPx,
        fieldSpacingDp = geometry.fieldSpacingPx,
        isDark = isDark,
        fontChoice = fontChoice,
        effect = effect,
        layoutPreset = layoutPreset,
        shadowCss = material.shadowCss,
        recipeId = recipeId,
        fallbackNoteAr = fallback.noteAr
    )

    fun toPreset(): ThemePreset = ThemePreset(
        id = id,
        number = number,
        nameAr = nameAr,
        nameEn = nameEn,
        bestForAr = bestForAr,
        identityAr = signatureAr,
        category = category,
        tokens = toTokens(),
        manifest = this
    )

    companion object {
        const val MANIFEST_VERSION = 3
        const val RENDERER_VERSION = "3.0.0"
    }
}

/**
 * Validates ThemeManifest v3 entries against schema bounds, hex format, and safe allowlists.
 */
object ThemeManifestValidator {
    private val HEX_REGEX = Regex("^#[0-9A-Fa-f]{6}$")
    private val SLUG_REGEX = Regex("^[a-z0-9]+(?:-[a-z0-9]+)*$")

    data class ValidationResult(val isValid: Boolean, val errors: List<String>)

    fun validate(m: ThemeManifestV3): ValidationResult {
        val errors = mutableListOf<String>()
        if (m.manifestVersion != ThemeManifestV3.MANIFEST_VERSION) errors += "Invalid manifestVersion: ${m.manifestVersion}"
        if (m.rendererVersion != ThemeManifestV3.RENDERER_VERSION) errors += "Invalid rendererVersion: ${m.rendererVersion}"
        if (!SLUG_REGEX.matches(m.slug)) errors += "Invalid slug format: ${m.slug}"
        if (m.number !in 1..50) errors += "Theme number out of range: ${m.number}"
        if (m.avoidConfusables.isEmpty()) errors += "Missing avoidConfusables for ${m.slug}"
        if (m.signatureAr.isBlank()) errors += "Missing signatureAr for ${m.slug}"
        if (m.geometry.cornerRadiusPx !in 0..32) errors += "cornerRadiusPx out of bounds: ${m.geometry.cornerRadiusPx}"
        if (m.geometry.borderWidthPx !in 0f..5f) errors += "borderWidthPx out of bounds: ${m.geometry.borderWidthPx}"
        if (m.geometry.fieldSpacingPx !in 8..36) errors += "fieldSpacingPx out of bounds: ${m.geometry.fieldSpacingPx}"
        if (m.material.roughness !in 0f..1f) errors += "roughness out of bounds: ${m.material.roughness}"
        if (m.material.metalness !in 0f..1f) errors += "metalness out of bounds: ${m.material.metalness}"
        if (m.fallback.type.isBlank()) errors += "Missing fallback.type for ${m.slug}"

        val p = m.palette
        listOf(
            "canvas" to p.canvas, "canvasAlt" to p.canvasAlt, "surface" to p.surface,
            "inputBg" to p.inputBg, "text" to p.text, "canvasText" to p.canvasText, "mutedText" to p.mutedText,
            "border" to p.border, "primary" to p.primary, "secondary" to p.secondary,
            "accent" to p.accent, "error" to p.error, "success" to p.success
        ).forEach { (field, hex) ->
            if (!HEX_REGEX.matches(hex)) errors += "Invalid hex for $field in ${m.slug}: $hex"
        }
        return ValidationResult(errors.isEmpty(), errors)
    }
}

/**
 * WCAG 2.2 relative luminance and contrast checker used by Design Studio & QA tests.
 */
object ThemeContrastGuard {
    data class ContrastReport(
        val textOnSurfaceRatio: Double,
        val buttonTextRatio: Double,
        val meetsAaNormalText: Boolean,
        val meetsAaButtonText: Boolean,
        val suggestedTextHex: String,
        val suggestedButtonTextHex: String
    ) {
        val hasWarning: Boolean get() = !meetsAaNormalText || !meetsAaButtonText
    }

    fun relativeLuminance(hex: String): Double {
        val clean = hex.trim().removePrefix("#")
        if (clean.length != 6) return 0.5
        val r = clean.substring(0, 2).toIntOrNull(16) ?: return 0.5
        val g = clean.substring(2, 4).toIntOrNull(16) ?: return 0.5
        val b = clean.substring(4, 6).toIntOrNull(16) ?: return 0.5
        fun channel(v: Int): Double {
            val s = v / 255.0
            return if (s <= 0.03928) s / 12.92 else ((s + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * channel(r) + 0.7152 * channel(g) + 0.0722 * channel(b)
    }

    fun contrastRatio(hexA: String, hexB: String): Double {
        val l1 = relativeLuminance(hexA)
        val l2 = relativeLuminance(hexB)
        return (max(l1, l2) + 0.05) / (min(l1, l2) + 0.05)
    }

    fun bestForegroundFor(backgroundHex: String): String {
        val darkRatio = contrastRatio("#0F172A", backgroundHex)
        val lightRatio = contrastRatio("#FFFFFF", backgroundHex)
        return if (darkRatio >= lightRatio) "#0F172A" else "#FFFFFF"
    }

    fun evaluate(textHex: String, surfaceHex: String, primaryHex: String, isDark: Boolean): ContrastReport {
        val textRatio = contrastRatio(textHex, surfaceHex)
        val btnFg = bestForegroundFor(primaryHex)
        val btnRatio = contrastRatio(btnFg, primaryHex)
        val suggestedText = if (textRatio >= 4.5) textHex else bestForegroundFor(surfaceHex)
        return ContrastReport(
            textOnSurfaceRatio = textRatio,
            buttonTextRatio = btnRatio,
            meetsAaNormalText = textRatio >= 4.5,
            meetsAaButtonText = btnRatio >= 4.5,
            suggestedTextHex = suggestedText,
            suggestedButtonTextHex = if (isDark && contrastRatio("#090D0B", primaryHex) >= 4.5) "#090D0B" else btnFg
        )
    }
}
