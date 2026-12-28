package com.example.domain.model

/**
 * Legacy v1 template enum preserved for lossless Moshi migration of Beta projects.
 * Use [ThemePresetId] + [FormFlowMode] for all Stable v1.0+ styling and flow behavior.
 */
enum class FormTemplateType(
    val labelAr: String,
    val labelEn: String,
    val bestForAr: String,
    val previewPrimaryHex: String,
    val previewBgHex: String
) {
    MINIMAL("بسيط Minimal", "Minimal", "الاستبيانات الأكاديمية والرسمية", "#0B4F6C", "#F8FAFC"),
    GLASS("زجاجي Glass", "Glass", "النماذج الحديثة القصيرة", "#0E7490", "#E0F2FE"),
    GRADIENT("متدرج Gradient", "Gradient", "التسجيل والفعاليات", "#0F766E", "#0B4F6C"),
    STEP_BY_STEP("خطوة بخطوة Step", "Step-by-Step", "النماذج الطويلة والتفاعلية", "#0D9488", "#F0FDFA"),
    EDITORIAL("تحريري Editorial", "Editorial", "النماذج التعريفية ذات المحتوى", "#1E3A5F", "#FAF8F5")
}

/**
 * Complete 50-theme catalog IDs required by FormStudio Ultimate Stable v1.0 (Engine v3.0.0).
 * ThemePresetId controls presentation ONLY and never mutates FormSchema question semantics.
 */
enum class ThemePresetId {
    // 1–30 (Upgraded v3 manifests preserving Beta/v2 IDs)
    TERMINAL_CLI,
    MINIMALISM,
    GLASSMORPHISM,
    NEUMORPHISM,
    NEO_BRUTALISM,
    CYBERPUNK,
    RETRO_PIXEL_ART,
    CLAYMORPHISM,
    BENTO_GRID,
    EDITORIAL_MAGAZINE,
    SWISS_STYLE,
    AURORA,
    Y2K,
    VAPORWAVE,
    MEMPHIS,
    BLUEPRINT,
    CHALKBOARD,
    HAND_DRAWN,
    SKEUOMORPHISM,
    ART_DECO,
    ISOMETRIC_3D,
    LOW_POLY,
    CLAY_3D,
    GLASS_3D,
    LIQUID_METAL,
    HOLOGRAPHIC,
    VOXEL,
    PARALLAX_DEPTH,
    IMMERSIVE_WEBGL,
    INFLATED_3D,

    // 31–50 (New distinct 3D, Material & Interactive themes)
    WIREFRAME,
    PARTICLES,
    PAPER_CUT,
    ORIGAMI,
    TOON_SHADING,
    PHOTOREALISTIC,
    FLOATING_OBJECTS,
    EXPLODED_VIEW,
    SCROLLYTELLING_3D,
    PRODUCT_VIEWER_3D,
    ROOM_DIORAMA,
    SPACE_GALAXY,
    SYNTHWAVE_GRID,
    TYPOGRAPHY_3D,
    METABALLS,
    FROSTED_PLASTIC,
    CRYSTAL,
    RETRO_PS1,
    PHYSICS_PLAYGROUND,
    FLUID_SIMULATION
}

enum class ThemeCategory(val labelAr: String, val labelEn: String) {
    CLASSIC("كلاسيكي", "Classic"),
    GRAPHIC("رسومي", "Graphic"),
    THREE_D("ثلاثي الأبعاد", "3D"),
    IMMERSIVE("متحرك وتفاعلي", "Immersive")
}

enum class ThemeEffectType {
    NONE,
    CSS_BLUR,
    GRADIENT,
    GRID_PATTERN,
    SCANLINE,
    HARD_SHADOW,
    SOFT_BEVEL,
    PARALLAX,
    WEBGL
}

/**
 * Navigation flow mode separated strictly from visual theme preset.
 */
enum class FormFlowMode(val labelAr: String, val labelEn: String) {
    ALL_AT_ONCE("جميع الأسئلة معًا", "All at once"),
    STEP_BY_STEP("خطوة بخطوة", "Step-by-Step")
}

enum class FormLayoutPreset(val labelAr: String, val labelEn: String) {
    LAYOUT_STANDARD("عمود قياسي", "Standard"),
    BENTO_GRID("شبكة Bento", "Bento Grid"),
    EDITORIAL_COLUMNS("أعمدة تحريرية", "Editorial")
}

enum class LayoutDirectionMode(val labelAr: String, val htmlDir: String) {
    RTL("من اليمين لليسار (RTL)", "rtl"),
    LTR("من اليسار لليمين (LTR)", "ltr")
}

enum class PageWidthMode(val labelAr: String, val cssMaxWidth: String) {
    NARROW("ضيق", "560px"),
    MEDIUM("متوسط", "720px"),
    WIDE("واسع", "920px")
}

enum class FormFontChoice(val labelAr: String, val cssFamily: String) {
    CAIRO("Cairo (عصري)", "'Cairo', system-ui, sans-serif"),
    IBM_PLEX("IBM Plex Sans Arabic", "'IBM Plex Sans Arabic', system-ui, sans-serif"),
    MONO("JetBrains Mono", "'JetBrains Mono', monospace"),
    SYSTEM("خط النظام", "system-ui, -apple-system, sans-serif")
}

data class ThemeTokens(
    val primaryHex: String,
    val secondaryHex: String,
    val accentHex: String,
    val backgroundHex: String,
    val backgroundAltHex: String,
    val surfaceHex: String,
    val inputBgHex: String,
    val textHex: String,
    val mutedTextHex: String,
    val borderHex: String,
    val errorHex: String,
    val successHex: String,
    val cornerRadiusDp: Int,
    val borderWidthDp: Float,
    val fieldSpacingDp: Int,
    val isDark: Boolean = false,
    val fontChoice: FormFontChoice = FormFontChoice.IBM_PLEX,
    val effect: ThemeEffectType = ThemeEffectType.NONE,
    val layoutPreset: FormLayoutPreset = FormLayoutPreset.LAYOUT_STANDARD,
    val shadowCss: String = "0 4px 16px rgba(15,23,42,0.08)",
    val recipeId: SceneRecipeId = SceneRecipeId.SILENT_GALLERY,
    val fallbackNoteAr: String? = null,
    val canvasTextHex: String = textHex
)

data class ThemePreset(
    val id: ThemePresetId,
    val number: Int,
    val nameAr: String,
    val nameEn: String,
    val bestForAr: String,
    val identityAr: String,
    val category: ThemeCategory,
    val tokens: ThemeTokens,
    val manifest: ThemeManifestV3
)

/**
 * Backwards-compatible theme configuration stored inside FormSchema JSON.
 * Supports Beta v1 (`template`), Stable v2 (`presetId`), and Ultimate v3 (`manifestVersion`, `qualityTier`).
 */
data class FormThemeConfig(
    val template: FormTemplateType = FormTemplateType.MINIMAL,
    val presetId: ThemePresetId? = null,
    val manifestVersion: Int = ThemeManifestV3.MANIFEST_VERSION,
    val flowMode: FormFlowMode? = null,
    val layoutPreset: FormLayoutPreset? = null,
    val qualityTier: ThemeQualityTier = ThemeQualityTier.AUTO,
    val useCustomColors: Boolean = false,
    val primaryColorHex: String = "#0B4F6C",
    val secondaryColorHex: String = "#0D9488",
    val backgroundColorHex: String = "#F6F9FB",
    val surfaceColorHex: String = "#FFFFFF",
    val textColorHex: String = "#0F172A",
    val borderColorHex: String = "#CBD8E0",
    val errorColorHex: String = "#DC2626",
    val successColorHex: String = "#059669",
    val fontChoice: FormFontChoice = FormFontChoice.IBM_PLEX,
    val titleSizeSp: Int = 26,
    val bodySizeSp: Int = 15,
    val cornerRadiusDp: Int = 14,
    val fieldSpacingDp: Int = 18,
    val pageWidth: PageWidthMode = PageWidthMode.MEDIUM,
    val enableAnimations: Boolean = true,
    val reducedMotion: Boolean = false
) {
    val resolvedPresetId: ThemePresetId
        get() = presetId ?: ThemeMigration.presetForLegacy(template)

    val resolvedFlowMode: FormFlowMode
        get() = flowMode ?: ThemeMigration.flowForLegacy(template)

    val resolvedLayoutPreset: FormLayoutPreset
        get() = layoutPreset ?: ThemeCatalog.get(resolvedPresetId).tokens.layoutPreset

    fun effectiveTokens(): ThemeTokens {
        val base = ThemeCatalog.get(resolvedPresetId).tokens
        return if (useCustomColors) {
            base.copy(
                primaryHex = primaryColorHex,
                secondaryHex = secondaryColorHex,
                backgroundHex = backgroundColorHex,
                surfaceHex = surfaceColorHex,
                textHex = textColorHex,
                canvasTextHex = ThemeContrastGuard.bestForegroundFor(backgroundColorHex),
                borderHex = borderColorHex,
                errorHex = errorColorHex,
                successHex = successColorHex,
                cornerRadiusDp = cornerRadiusDp,
                fieldSpacingDp = fieldSpacingDp,
                fontChoice = fontChoice,
                layoutPreset = resolvedLayoutPreset
            )
        } else {
            base.copy(
                cornerRadiusDp = cornerRadiusDp,
                fieldSpacingDp = fieldSpacingDp,
                fontChoice = fontChoice,
                layoutPreset = resolvedLayoutPreset
            )
        }
    }

    /**
     * Applies a new visual preset WITHOUT altering flowMode or question semantics.
     */
    fun withPreset(newPresetId: ThemePresetId): FormThemeConfig {
        val preset = ThemeCatalog.get(newPresetId)
        val t = preset.tokens
        return copy(
            presetId = newPresetId,
            manifestVersion = ThemeManifestV3.MANIFEST_VERSION,
            template = ThemeMigration.legacyForPreset(newPresetId),
            flowMode = resolvedFlowMode,
            layoutPreset = t.layoutPreset,
            useCustomColors = false,
            primaryColorHex = t.primaryHex,
            secondaryColorHex = t.secondaryHex,
            backgroundColorHex = t.backgroundHex,
            surfaceColorHex = t.surfaceHex,
            textColorHex = t.textHex,
            borderColorHex = t.borderHex,
            errorColorHex = t.errorHex,
            successColorHex = t.successHex,
            fontChoice = t.fontChoice,
            cornerRadiusDp = t.cornerRadiusDp,
            fieldSpacingDp = t.fieldSpacingDp
        )
    }

    fun resetColorsOnly(): FormThemeConfig {
        val t = ThemeCatalog.get(resolvedPresetId).tokens
        return copy(
            useCustomColors = false,
            primaryColorHex = t.primaryHex,
            secondaryColorHex = t.secondaryHex,
            backgroundColorHex = t.backgroundHex,
            surfaceColorHex = t.surfaceHex,
            textColorHex = t.textHex,
            borderColorHex = t.borderHex,
            errorColorHex = t.errorHex,
            successColorHex = t.successHex
        )
    }

    fun migrated(): FormThemeConfig {
        val pid = resolvedPresetId
        val fm = resolvedFlowMode
        val legacyCustom = presetId == null && template == FormTemplateType.GRADIENT
        return copy(
            presetId = pid,
            manifestVersion = ThemeManifestV3.MANIFEST_VERSION,
            flowMode = fm,
            useCustomColors = useCustomColors || legacyCustom
        )
    }
}

object ThemeMigration {
    fun presetForLegacy(legacy: FormTemplateType): ThemePresetId = when (legacy) {
        FormTemplateType.MINIMAL -> ThemePresetId.MINIMALISM
        FormTemplateType.GLASS -> ThemePresetId.GLASSMORPHISM
        FormTemplateType.GRADIENT -> ThemePresetId.AURORA
        FormTemplateType.STEP_BY_STEP -> ThemePresetId.MINIMALISM
        FormTemplateType.EDITORIAL -> ThemePresetId.EDITORIAL_MAGAZINE
    }

    fun flowForLegacy(legacy: FormTemplateType): FormFlowMode =
        if (legacy == FormTemplateType.STEP_BY_STEP) FormFlowMode.STEP_BY_STEP else FormFlowMode.ALL_AT_ONCE

    fun legacyForPreset(presetId: ThemePresetId): FormTemplateType = when (presetId) {
        ThemePresetId.GLASSMORPHISM, ThemePresetId.GLASS_3D, ThemePresetId.FROSTED_PLASTIC -> FormTemplateType.GLASS
        ThemePresetId.AURORA, ThemePresetId.CYBERPUNK, ThemePresetId.VAPORWAVE,
        ThemePresetId.SYNTHWAVE_GRID, ThemePresetId.HOLOGRAPHIC, ThemePresetId.Y2K,
        ThemePresetId.SPACE_GALAXY, ThemePresetId.FLUID_SIMULATION -> FormTemplateType.GRADIENT
        ThemePresetId.EDITORIAL_MAGAZINE, ThemePresetId.SWISS_STYLE, ThemePresetId.ART_DECO -> FormTemplateType.EDITORIAL
        else -> FormTemplateType.MINIMAL
    }
}
