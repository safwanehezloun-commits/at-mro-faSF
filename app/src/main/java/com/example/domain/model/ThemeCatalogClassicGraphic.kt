package com.example.domain.model

/**
 * Themes #1–#20 (2D / Classic / Graphic / Editorial / Tactile) built strictly from
 * FormStudio Ultimate Stable Release Spec (ThemeManifest v3, Engine v3.0.0).
 */
internal object ThemeCatalogClassicGraphic {

    val manifests: List<ThemeManifestV3> = listOf(
        // 01. Terminal / CLI
        ThemeManifestV3(
            id = ThemePresetId.TERMINAL_CLI, number = 1, slug = "terminal-cli",
            nameAr = "الطرفية CLI", nameEn = "Terminal / CLI", category = ThemeCategory.GRAPHIC,
            bestForAr = "نماذج المطورين والتسجيل التقني",
            signatureAr = "لوحة طرفية حقيقية بأخضر فوسفوري وشريط نافذة ومؤشر كتابة",
            avoidConfusables = listOf("cyberpunk", "retro-pixel-art"),
            tags = listOf("terminal", "cli", "console", "code", "dev", "طرفية", "برمجة", "مطورين", "داكن", "اسود", "اخضر"),
            isDark = true, fontChoice = FormFontChoice.MONO, effect = ThemeEffectType.SCANLINE,
            layoutPreset = FormLayoutPreset.LAYOUT_STANDARD, recipeId = SceneRecipeId.TERMINAL_CONSOLE,
            palette = ThemePaletteV3(
                canvas = "#070B09", canvasAlt = "#0D1510", surface = "#101A14", inputBg = "#050807",
                text = "#DCFCE7", mutedText = "#86EFAC", border = "#4A6F59",
                primary = "#22C55E", secondary = "#10B981", accent = "#4ADE80",
                error = "#F87171", success = "#4ADE80"
            ),
            geometry = ThemeGeometryV3(6, 1.5f, 16, 110, 140, 2),
            material = ThemeMaterialV3("flat", 0.9f, 0f, "0 0 0 1px rgba(34,197,94,0.22)"),
            motion = ThemeMotionV3("subtle-fade", 160)
        ),
        // 02. Minimalism
        ThemeManifestV3(
            id = ThemePresetId.MINIMALISM, number = 2, slug = "minimalism",
            nameAr = "بسيط Minimal", nameEn = "Minimalism", category = ThemeCategory.CLASSIC,
            bestForAr = "الاستبيانات الأكاديمية والرسمية",
            signatureAr = "واجهة صامتة تعتمد المساحة البيضاء والترتيب والوضوح دون زخارف",
            avoidConfusables = listOf("swiss-style", "editorial-magazine"),
            tags = listOf("minimal", "clean", "simple", "academic", "بسيط", "رسمي", "اكاديمي", "هادي", "ابيض", "فاتح"),
            isDark = false, fontChoice = FormFontChoice.IBM_PLEX, effect = ThemeEffectType.NONE,
            layoutPreset = FormLayoutPreset.LAYOUT_STANDARD, recipeId = SceneRecipeId.SILENT_GALLERY,
            palette = ThemePaletteV3(
                canvas = "#FAFAFA", canvasAlt = "#F3F4F6", surface = "#FFFFFF", inputBg = "#FFFFFF",
                text = "#1F2937", mutedText = "#4B5563", border = "#8D929C",
                primary = "#1F3D4F", secondary = "#335C73", accent = "#0E7490",
                error = "#DC2626", success = "#05855E"
            ),
            geometry = ThemeGeometryV3(8, 1f, 22, 60, 80, 0),
            material = ThemeMaterialV3("flat", 1f, 0f, "none"),
            motion = ThemeMotionV3("static", 120)
        ),
        // 03. Glassmorphism
        ThemeManifestV3(
            id = ThemePresetId.GLASSMORPHISM, number = 3, slug = "glassmorphism",
            nameAr = "زجاجي Glass", nameEn = "Glassmorphism", category = ThemeCategory.IMMERSIVE,
            bestForAr = "الفعاليات والمنتجات الحديثة",
            signatureAr = "ألواح شفافة طبقية فوق كرات ضوئية مرئية مع بديل واضح عند تعطيل التمويه",
            avoidConfusables = listOf("3d-glass", "frosted-plastic"),
            tags = listOf("glass", "frosted", "blur", "modern", "زجاجي", "شفاف", "تمويه", "ضبابي", "حديث"),
            isDark = true, fontChoice = FormFontChoice.CAIRO, effect = ThemeEffectType.CSS_BLUR,
            layoutPreset = FormLayoutPreset.LAYOUT_STANDARD, recipeId = SceneRecipeId.FROSTED_PANELS,
            palette = ThemePaletteV3(
                canvas = "#10213D", canvasAlt = "#172A46", surface = "#1C3554", inputBg = "#132842",
                text = "#F0F9FF", mutedText = "#BAE6FD", border = "#5683AF",
                primary = "#38BDF8", secondary = "#0EA5E9", accent = "#64C9D8",
                error = "#FDA4AF", success = "#6EE7B7"
            ),
            geometry = ThemeGeometryV3(22, 1.2f, 20, 120, 150, 4),
            material = ThemeMaterialV3("frosted", 0.25f, 0f, "0 18px 40px rgba(3,10,28,0.42)"),
            motion = ThemeMotionV3("subtle-fade", 180),
            fallback = ThemeFallbackV3("opaque-surface", "يُستبدل التمويه بلوح شبه معتم عالي التباين على المتصفحات القديمة.")
        ),
        // 04. Neumorphism
        ThemeManifestV3(
            id = ThemePresetId.NEUMORPHISM, number = 4, slug = "neumorphism",
            nameAr = "ناعم بارز Neu", nameEn = "Neumorphism", category = ThemeCategory.CLASSIC,
            bestForAr = "نماذج قصيرة وتجارب ناعمة",
            signatureAr = "سطح موحّد اللون مع ظلين متعاكسين لإحساس البروز والحفر",
            avoidConfusables = listOf("claymorphism", "skeuomorphism"),
            tags = listOf("neu", "soft", "emboss", "minimal", "ناعم", "بارز", "ظلال", "رمادي", "هادئ"),
            isDark = false, fontChoice = FormFontChoice.IBM_PLEX, effect = ThemeEffectType.SOFT_BEVEL,
            layoutPreset = FormLayoutPreset.LAYOUT_STANDARD, recipeId = SceneRecipeId.SOFT_EXTRUDE,
            palette = ThemePaletteV3(
                canvas = "#E7EBEF", canvasAlt = "#DCE2E9", surface = "#ECF0F4", inputBg = "#E1E6EC",
                text = "#243442", mutedText = "#526777", border = "#798290",
                primary = "#3B5BDB", secondary = "#4C6EF5", accent = "#228BE6",
                error = "#D02525", success = "#057B58"
            ),
            geometry = ThemeGeometryV3(16, 1f, 20, 90, 110, 6),
            material = ThemeMaterialV3("matte", 0.78f, 0f, "7px 7px 14px #BEC6CF, -7px -7px 14px #FFFFFF"),
            motion = ThemeMotionV3("subtle-fade", 160)
        ),
        // 05. Neo-Brutalism
        ThemeManifestV3(
            id = ThemePresetId.NEO_BRUTALISM, number = 5, slug = "neo-brutalism",
            nameAr = "بروتالي جريء", nameEn = "Neo-Brutalism", category = ThemeCategory.GRAPHIC,
            bestForAr = "نماذج إبداعية واستطلاعات شبابية",
            signatureAr = "حواف سوداء سميكة وظل صلب مزاح وألوان ملصقات جريئة",
            avoidConfusables = listOf("memphis", "toon-shading"),
            tags = listOf("brutal", "bold", "poster", "pop", "بروتالي", "جريء", "ملصق", "اصفر", "اسود", "شبابي"),
            isDark = false, fontChoice = FormFontChoice.CAIRO, effect = ThemeEffectType.HARD_SHADOW,
            layoutPreset = FormLayoutPreset.LAYOUT_STANDARD, recipeId = SceneRecipeId.POSTER_BRUTAL,
            palette = ThemePaletteV3(
                canvas = "#FCEB4F", canvasAlt = "#FFF394", surface = "#FFFFFF", inputBg = "#FFFDF0",
                text = "#111111", mutedText = "#2A2A2A", border = "#111111",
                primary = "#FF6B5E", secondary = "#8ED8C8", accent = "#111111",
                error = "#B91C1C", success = "#047857"
            ),
            geometry = ThemeGeometryV3(2, 3f, 20, 110, 130, 6),
            material = ThemeMaterialV3("flat", 1f, 0f, "6px 6px 0px #111111"),
            motion = ThemeMotionV3("static", 100)
        ),
        // 06. Cyberpunk
        ThemeManifestV3(
            id = ThemePresetId.CYBERPUNK, number = 6, slug = "cyberpunk",
            nameAr = "سايبربانك", nameEn = "Cyberpunk", category = ThemeCategory.IMMERSIVE,
            bestForAr = "الألعاب والفعاليات التقنية",
            signatureAr = "واجهة HUD مستقبلية داكنة بزوايا مقطوعة ولمسات نيون سماوي وفوشيا",
            avoidConfusables = listOf("synthwave-grid", "terminal-cli"),
            tags = listOf("cyber", "neon", "hud", "gaming", "tech", "سايبر", "نيون", "العاب", "مستقبلي", "داكن"),
            isDark = true, fontChoice = FormFontChoice.MONO, effect = ThemeEffectType.SCANLINE,
            layoutPreset = FormLayoutPreset.LAYOUT_STANDARD, recipeId = SceneRecipeId.CYBER_HUD,
            palette = ThemePaletteV3(
                canvas = "#090A1C", canvasAlt = "#10132E", surface = "#151832", inputBg = "#0C0E22",
                text = "#E8F9FF", mutedText = "#94D8EB", border = "#35E8FF",
                primary = "#35E8FF", secondary = "#FF3EA5", accent = "#FF3EA5",
                error = "#FB7185", success = "#34D399"
            ),
            geometry = ThemeGeometryV3(4, 1.5f, 18, 125, 160, 4),
            material = ThemeMaterialV3("flat", 0.4f, 0.3f, "0 0 0 1px rgba(53,232,255,0.45), 0 8px 24px rgba(255,62,165,0.16)"),
            motion = ThemeMotionV3("subtle-fade", 180)
        ),
        // 07. Retro / Pixel Art
        ThemeManifestV3(
            id = ThemePresetId.RETRO_PIXEL_ART, number = 7, slug = "retro-pixel-art",
            nameAr = "بكسل ريترو", nameEn = "Retro / Pixel Art", category = ThemeCategory.GRAPHIC,
            bestForAr = "الألعاب والمجتمعات الشبابية",
            signatureAr = "نافذة ألعاب 8-bit بإطارات مربعة وخطوات بكسليّة صريحة",
            avoidConfusables = listOf("retro-ps1", "voxel"),
            tags = listOf("pixel", "retro", "8bit", "arcade", "game", "بكسل", "لعبة", "قديمة", "ريترو", "العاب"),
            isDark = true, fontChoice = FormFontChoice.MONO, effect = ThemeEffectType.HARD_SHADOW,
            layoutPreset = FormLayoutPreset.LAYOUT_STANDARD, recipeId = SceneRecipeId.PIXEL_WINDOW,
            palette = ThemePaletteV3(
                canvas = "#15152B", canvasAlt = "#1D1D3B", surface = "#232346", inputBg = "#111124",
                text = "#F8FAFC", mutedText = "#CBD5E1", border = "#F5D76E",
                primary = "#34907B", secondary = "#E87578", accent = "#F5D76E",
                error = "#FF7B7B", success = "#5CE0A8"
            ),
            geometry = ThemeGeometryV3(0, 3f, 18, 120, 145, 4),
            material = ThemeMaterialV3("flat", 1f, 0f, "4px 4px 0px #090915"),
            motion = ThemeMotionV3("static", 180)
        ),
        // 08. Claymorphism
        ThemeManifestV3(
            id = ThemePresetId.CLAYMORPHISM, number = 8, slug = "claymorphism",
            nameAr = "طيني ناعم Clay", nameEn = "Claymorphism", category = ThemeCategory.CLASSIC,
            bestForAr = "التعليم والنماذج الودية",
            signatureAr = "بطاقات منفوخة باستيل بإحساس عجينة ناعمة وظل مزدوج لطيف",
            avoidConfusables = listOf("clay-3d", "inflated-3d"),
            tags = listOf("clay", "pastel", "soft", "kids", "edu", "طيني", "باستيل", "تعليم", "ودود", "ناعم"),
            isDark = false, fontChoice = FormFontChoice.CAIRO, effect = ThemeEffectType.SOFT_BEVEL,
            layoutPreset = FormLayoutPreset.LAYOUT_STANDARD, recipeId = SceneRecipeId.PASTEL_CLAY_BLOBS,
            palette = ThemePaletteV3(
                canvas = "#F5EFFF", canvasAlt = "#EDE4FF", surface = "#FFFFFF", inputBg = "#FAF7FF",
                text = "#35285A", mutedText = "#6E5A85", border = "#9289B0",
                primary = "#7C5CE0", secondary = "#FF8E7A", accent = "#C9B6F2",
                error = "#DC2626", success = "#05855E"
            ),
            geometry = ThemeGeometryV3(24, 1.5f, 20, 115, 140, 8),
            material = ThemeMaterialV3("clay", 0.72f, 0f, "0 12px 24px rgba(124,92,224,0.18), inset 0 -3px 0 rgba(124,92,224,0.12)"),
            motion = ThemeMotionV3("subtle-fade", 200)
        ),
        // 09. Bento Grid
        ThemeManifestV3(
            id = ThemePresetId.BENTO_GRID, number = 9, slug = "bento-grid",
            nameAr = "شبكة Bento", nameEn = "Bento Grid", category = ThemeCategory.CLASSIC,
            bestForAr = "التسجيل والملفات متعددة الأقسام",
            signatureAr = "وحدات شبكية متناسقة على الحاسوب مع تكديس أنيق أحادي العمود على الهاتف",
            avoidConfusables = listOf("minimalism", "swiss-style"),
            tags = listOf("bento", "grid", "cards", "modular", "بينتو", "شبكة", "بطاقات", "منظم"),
            isDark = false, fontChoice = FormFontChoice.IBM_PLEX, effect = ThemeEffectType.NONE,
            layoutPreset = FormLayoutPreset.BENTO_GRID, recipeId = SceneRecipeId.BENTO_MODULES,
            palette = ThemePaletteV3(
                canvas = "#F3F5F8", canvasAlt = "#E9EDF2", surface = "#FFFFFF", inputBg = "#F8FAFC",
                text = "#202938", mutedText = "#4B5563", border = "#888F9C",
                primary = "#4359D6", secondary = "#0EA5E9", accent = "#5C72E8",
                error = "#DC2626", success = "#05855E"
            ),
            geometry = ThemeGeometryV3(18, 1f, 16, 100, 120, 2),
            material = ThemeMaterialV3("flat", 0.9f, 0f, "0 2px 10px rgba(32,41,56,0.06)"),
            motion = ThemeMotionV3("subtle-fade", 180)
        ),
        // 10. Editorial / Magazine
        ThemeManifestV3(
            id = ThemePresetId.EDITORIAL_MAGAZINE, number = 10, slug = "editorial-magazine",
            nameAr = "تحريري مجلة", nameEn = "Editorial / Magazine", category = ThemeCategory.CLASSIC,
            bestForAr = "الاستبيانات ذات المقدمة أو الوصف الطويل",
            signatureAr = "افتتاحية مجلة بخط فاصل رفيع وعنوان عريض وألوان ورق دافئ وحبر",
            avoidConfusables = listOf("swiss-style", "minimalism"),
            tags = listOf("editorial", "magazine", "journal", "paper", "مجلة", "تحريري", "صحفي", "ورق", "مقال"),
            isDark = false, fontChoice = FormFontChoice.IBM_PLEX, effect = ThemeEffectType.NONE,
            layoutPreset = FormLayoutPreset.EDITORIAL_COLUMNS, recipeId = SceneRecipeId.MAGAZINE_SPREAD,
            palette = ThemePaletteV3(
                canvas = "#F8F5EF", canvasAlt = "#EFE9DF", surface = "#FFFDF9", inputBg = "#FFFDF9",
                text = "#1C1D20", mutedText = "#57534E", border = "#949190",
                primary = "#A33A32", secondary = "#1C1D20", accent = "#A33A32",
                error = "#B91C1C", success = "#15803D"
            ),
            geometry = ThemeGeometryV3(2, 1f, 22, 115, 145, 0),
            material = ThemeMaterialV3("paper", 0.95f, 0f, "none"),
            motion = ThemeMotionV3("subtle-fade", 220)
        ),
        // 11. Swiss Style
        ThemeManifestV3(
            id = ThemePresetId.SWISS_STYLE, number = 11, slug = "swiss-style",
            nameAr = "سويسري Swiss", nameEn = "Swiss Style", category = ThemeCategory.GRAPHIC,
            bestForAr = "النماذج المهنية والمؤسسية",
            signatureAr = "انضباط شبكي صارم وزوايا حادة وأحمر سويسري مع تدرج طباعي واضح",
            avoidConfusables = listOf("minimalism", "editorial-magazine"),
            tags = listOf("swiss", "grid", "bauhaus", "corporate", "سويسري", "مؤسسي", "مهني", "احمر", "شبكة"),
            isDark = false, fontChoice = FormFontChoice.IBM_PLEX, effect = ThemeEffectType.GRID_PATTERN,
            layoutPreset = FormLayoutPreset.EDITORIAL_COLUMNS, recipeId = SceneRecipeId.SWISS_RULE_GRID,
            palette = ThemePaletteV3(
                canvas = "#FFFFFF", canvasAlt = "#F4F4F4", surface = "#FFFFFF", inputBg = "#FFFFFF",
                text = "#111111", mutedText = "#444444", border = "#111111",
                primary = "#D92626", secondary = "#111111", accent = "#E53935",
                error = "#B91C1C", success = "#15803D"
            ),
            geometry = ThemeGeometryV3(0, 1.5f, 20, 105, 130, 0),
            material = ThemeMaterialV3("flat", 1f, 0f, "none"),
            motion = ThemeMotionV3("static", 140)
        ),
        // 12. Aurora
        ThemeManifestV3(
            id = ThemePresetId.AURORA, number = 12, slug = "aurora",
            nameAr = "شفق قطبي Aurora", nameEn = "Aurora", category = ThemeCategory.IMMERSIVE,
            bestForAr = "إطلاق المنتجات والفعاليات",
            signatureAr = "ستائر ضوئية متداخلة بألوان الشفق خلف بطاقة نموذج داكنة عالية الوضوح",
            avoidConfusables = listOf("space-galaxy", "fluid-simulation"),
            tags = listOf("aurora", "gradient", "northern", "glow", "شفق", "تدرج", "متدرج", "اضاءة", "ليلي"),
            isDark = true, fontChoice = FormFontChoice.CAIRO, effect = ThemeEffectType.GRADIENT,
            layoutPreset = FormLayoutPreset.LAYOUT_STANDARD, recipeId = SceneRecipeId.AURORA_RIBBONS,
            palette = ThemePaletteV3(
                canvas = "#08152D", canvasAlt = "#0D2140", surface = "#10203A", inputBg = "#0A172B",
                text = "#F1F5F9", mutedText = "#B6D2E8", border = "#50708E",
                primary = "#00BFA6", secondary = "#6466F1", accent = "#D36BCE",
                error = "#FB7185", success = "#34D399"
            ),
            geometry = ThemeGeometryV3(20, 1.2f, 20, 135, 170, 2),
            material = ThemeMaterialV3("matte", 0.5f, 0.1f, "0 14px 36px rgba(0,0,0,0.35)"),
            motion = ThemeMotionV3("subtle-fade", 220)
        ),
        // 13. Y2K
        ThemeManifestV3(
            id = ThemePresetId.Y2K, number = 13, slug = "y2k",
            nameAr = "الألفية Y2K", nameEn = "Y2K", category = ThemeCategory.GRAPHIC,
            bestForAr = "الفعاليات الشبابية والإبداعية",
            signatureAr = "كروم فضي وأزرار كبسولية لامعة وأزرق كهربائي من روح عام 2000",
            avoidConfusables = listOf("holographic", "vaporwave"),
            tags = listOf("y2k", "2000s", "chrome", "bubble", "glossy", "الالفية", "كروم", "فضي", "لامع", "كبسولي"),
            isDark = false, fontChoice = FormFontChoice.CAIRO, effect = ThemeEffectType.GRADIENT,
            layoutPreset = FormLayoutPreset.LAYOUT_STANDARD, recipeId = SceneRecipeId.Y2K_CHROME_CAPSULE,
            palette = ThemePaletteV3(
                canvas = "#DCE4F0", canvasAlt = "#C8D5E8", surface = "#F7FAFF", inputBg = "#FFFFFF",
                text = "#1E293B", mutedText = "#475569", border = "#8391A6",
                primary = "#2563EB", secondary = "#EC4899", accent = "#67C7F3",
                error = "#DC2626", success = "#05825C"
            ),
            geometry = ThemeGeometryV3(22, 1.5f, 18, 125, 155, 4),
            material = ThemeMaterialV3("chrome", 0.18f, 0.72f, "0 8px 20px rgba(37,99,235,0.16)"),
            motion = ThemeMotionV3("subtle-fade", 200)
        ),
        // 14. Vaporwave
        ThemeManifestV3(
            id = ThemePresetId.VAPORWAVE, number = 14, slug = "vaporwave",
            nameAr = "فيبرويف Vapor", nameEn = "Vaporwave", category = ThemeCategory.IMMERSIVE,
            bestForAr = "الموسيقى والفنون",
            signatureAr = "أفق غروب نيون حالم بأقواس وردي وسماوي وبنفسجي هادئ",
            avoidConfusables = listOf("synthwave-grid", "cyberpunk"),
            tags = listOf("vaporwave", "sunset", "music", "dream", "فيبرويف", "موسيقى", "فنون", "وردي", "بنفسجي"),
            isDark = true, fontChoice = FormFontChoice.CAIRO, effect = ThemeEffectType.GRADIENT,
            layoutPreset = FormLayoutPreset.LAYOUT_STANDARD, recipeId = SceneRecipeId.VAPORWAVE_HORIZON,
            palette = ThemePaletteV3(
                canvas = "#241047", canvasAlt = "#381866", surface = "#2E1757", inputBg = "#1F0E3D",
                text = "#FDF2F8", mutedText = "#E9D5FF", border = "#F06ACD",
                primary = "#F06ACD", secondary = "#45D7E8", accent = "#F7BAD2",
                error = "#FDA4AF", success = "#5EEAD4"
            ),
            geometry = ThemeGeometryV3(14, 1.5f, 20, 145, 185, 2),
            material = ThemeMaterialV3("flat", 0.5f, 0f, "0 12px 30px rgba(240,106,205,0.22)"),
            motion = ThemeMotionV3("subtle-fade", 220)
        ),
        // 15. Memphis
        ThemeManifestV3(
            id = ThemePresetId.MEMPHIS, number = 15, slug = "memphis",
            nameAr = "ممفيس مرح", nameEn = "Memphis", category = ThemeCategory.GRAPHIC,
            bestForAr = "استبيانات العلامات والأنشطة",
            signatureAr = "زخارف دوائر ومثلثات وخطوط متعرجة حول بطاقة بسيطة مرحة",
            avoidConfusables = listOf("neo-brutalism"),
            tags = listOf("memphis", "playful", "shapes", "geometric", "ممفيس", "مرح", "هندسي", "الوان", "انشطة"),
            isDark = false, fontChoice = FormFontChoice.CAIRO, effect = ThemeEffectType.NONE,
            layoutPreset = FormLayoutPreset.LAYOUT_STANDARD, recipeId = SceneRecipeId.MEMPHIS_SHAPES,
            palette = ThemePaletteV3(
                canvas = "#FFF7EA", canvasAlt = "#FFEED3", surface = "#FFFFFF", inputBg = "#FFFDF8",
                text = "#1E293B", mutedText = "#475569", border = "#1E293B",
                primary = "#E24D5F", secondary = "#39A9A5", accent = "#F6C945",
                error = "#DC2626", success = "#0F766E"
            ),
            geometry = ThemeGeometryV3(14, 1.8f, 18, 120, 150, 4),
            material = ThemeMaterialV3("flat", 0.9f, 0f, "4px 4px 0px #39A9A5"),
            motion = ThemeMotionV3("subtle-fade", 200)
        ),
        // 16. Blueprint
        ThemeManifestV3(
            id = ThemePresetId.BLUEPRINT, number = 16, slug = "blueprint",
            nameAr = "مخطط هندسي", nameEn = "Blueprint", category = ThemeCategory.GRAPHIC,
            bestForAr = "الاستمارات الهندسية والتقنية",
            signatureAr = "أزرق مخططات معمارية بشبكة قياس بيضاء وخطوط أبعاد دقيقة",
            avoidConfusables = listOf("wireframe", "cyberpunk"),
            tags = listOf("blueprint", "cad", "engineering", "draft", "مخطط", "هندسي", "معماري", "ازرق", "تقني"),
            isDark = true, fontChoice = FormFontChoice.MONO, effect = ThemeEffectType.GRID_PATTERN,
            layoutPreset = FormLayoutPreset.LAYOUT_STANDARD, recipeId = SceneRecipeId.ARCHITECT_BLUEPRINT,
            palette = ThemePaletteV3(
                canvas = "#072B55", canvasAlt = "#0A3975", surface = "#0C386E", inputBg = "#062347",
                text = "#F0F8FF", mutedText = "#BADBFF", border = "#6AC8EF",
                primary = "#38BDF8", secondary = "#6AC8EF", accent = "#E6F4FF",
                error = "#FCA5A5", success = "#6EE7B7"
            ),
            geometry = ThemeGeometryV3(2, 1.5f, 18, 125, 160, 0),
            material = ThemeMaterialV3("paper", 0.9f, 0f, "none"),
            motion = ThemeMotionV3("static", 160)
        ),
        // 17. Chalkboard
        ThemeManifestV3(
            id = ThemePresetId.CHALKBOARD, number = 17, slug = "chalkboard",
            nameAr = "سبورة طباشير", nameEn = "Chalkboard", category = ThemeCategory.CLASSIC,
            bestForAr = "التعليم والمدارس والورش",
            signatureAr = "سطح سبورة أخضر داكن مع خطوط طباشير صفراء وبيضاء عالية التباين",
            avoidConfusables = listOf("hand-drawn"),
            tags = listOf("chalk", "school", "teacher", "board", "سبورة", "طباشير", "مدرسة", "تعليم", "اخضر"),
            isDark = true, fontChoice = FormFontChoice.CAIRO, effect = ThemeEffectType.NONE,
            layoutPreset = FormLayoutPreset.LAYOUT_STANDARD, recipeId = SceneRecipeId.SLATE_CHALKBOARD,
            palette = ThemePaletteV3(
                canvas = "#18372F", canvasAlt = "#1F443A", surface = "#20473D", inputBg = "#153028",
                text = "#F1EBDD", mutedText = "#D1E2D8", border = "#8AB3A3",
                primary = "#F2D68A", secondary = "#6F8F85", accent = "#F2D68A",
                error = "#FCA5A5", success = "#86EFAC"
            ),
            geometry = ThemeGeometryV3(6, 1.5f, 20, 115, 145, 0),
            material = ThemeMaterialV3("slate", 0.95f, 0f, "inset 0 0 0 2px rgba(241,235,221,0.12)"),
            motion = ThemeMotionV3("static", 160)
        ),
        // 18. Hand-drawn
        ThemeManifestV3(
            id = ThemePresetId.HAND_DRAWN, number = 18, slug = "hand-drawn",
            nameAr = "رسم يدوي", nameEn = "Hand-drawn", category = ThemeCategory.GRAPHIC,
            bestForAr = "الاستبيانات الشخصية والورش الإبداعية",
            signatureAr = "ورق ملاحظات دافئ بحواف مرسومة وتفاصيل قلم رصاص ومرجان",
            avoidConfusables = listOf("chalkboard", "paper-cut"),
            tags = listOf("hand", "sketch", "doodle", "note", "يدوي", "رسم", "دفتر", "ملاحظات", "ورقي"),
            isDark = false, fontChoice = FormFontChoice.CAIRO, effect = ThemeEffectType.HARD_SHADOW,
            layoutPreset = FormLayoutPreset.LAYOUT_STANDARD, recipeId = SceneRecipeId.SKETCH_NOTEBOOK,
            palette = ThemePaletteV3(
                canvas = "#FFFDF5", canvasAlt = "#F7F3E3", surface = "#FFFFFF", inputBg = "#FFFEF9",
                text = "#242424", mutedText = "#52525B", border = "#242424",
                primary = "#0F766E", secondary = "#E99B85", accent = "#7BA6A1",
                error = "#DC2626", success = "#047857"
            ),
            geometry = ThemeGeometryV3(10, 1.8f, 20, 115, 140, 2),
            material = ThemeMaterialV3("paper", 0.95f, 0f, "3px 4px 0px #7BA6A1"),
            motion = ThemeMotionV3("subtle-fade", 180)
        ),
        // 19. Skeuomorphism
        ThemeManifestV3(
            id = ThemePresetId.SKEUOMORPHISM, number = 19, slug = "skeuomorphism",
            nameAr = "مادي واقعي", nameEn = "Skeuomorphism", category = ThemeCategory.CLASSIC,
            bestForAr = "النماذج التراثية والخدمات الرسمية الفاخرة",
            signatureAr = "ملمس ورق وجلد محاكي بحواف مضاءة وظلال اتصال مادية",
            avoidConfusables = listOf("neumorphism"),
            tags = listOf("skeuo", "leather", "paper", "classic", "تراثي", "مادي", "جلد", "ورق", "فاخر"),
            isDark = false, fontChoice = FormFontChoice.IBM_PLEX, effect = ThemeEffectType.SOFT_BEVEL,
            layoutPreset = FormLayoutPreset.LAYOUT_STANDARD, recipeId = SceneRecipeId.TACTILE_PAPER_BEVEL,
            palette = ThemePaletteV3(
                canvas = "#E8E1D5", canvasAlt = "#DDD3C2", surface = "#F7F3EB", inputBg = "#FFFDF9",
                text = "#253849", mutedText = "#4B5D6B", border = "#958A7C",
                primary = "#64513E", secondary = "#253849", accent = "#8B7355",
                error = "#B91C1C", success = "#15803D"
            ),
            geometry = ThemeGeometryV3(12, 1.2f, 20, 110, 135, 6),
            material = ThemeMaterialV3("paper", 0.72f, 0.1f, "0 6px 14px rgba(60,45,30,0.16), inset 0 1px 0 rgba(255,255,255,0.8)"),
            motion = ThemeMotionV3("subtle-fade", 180)
        ),
        // 20. Art Deco
        ThemeManifestV3(
            id = ThemePresetId.ART_DECO, number = 20, slug = "art-deco",
            nameAr = "آرت ديكو فاخر", nameEn = "Art Deco", category = ThemeCategory.CLASSIC,
            bestForAr = "الدعوات الرسمية والخدمات الراقية",
            signatureAr = "أسود ملكي وذهب عتيق بإطارات متماثلة وزخرفة أشعة شمس هندسية",
            avoidConfusables = listOf("swiss-style", "y2k"),
            tags = listOf("deco", "gold", "luxury", "invite", "دعوة", "فاخر", "ذهبي", "اسود", "ملكي", "ارت ديكو"),
            isDark = true, fontChoice = FormFontChoice.IBM_PLEX, effect = ThemeEffectType.NONE,
            layoutPreset = FormLayoutPreset.LAYOUT_STANDARD, recipeId = SceneRecipeId.ART_DECO_SUNBURST,
            palette = ThemePaletteV3(
                canvas = "#101014", canvasAlt = "#17171D", surface = "#18181F", inputBg = "#111116",
                text = "#F3E6C7", mutedText = "#CDBB93", border = "#C5A15B",
                primary = "#C5A15B", secondary = "#8C6D32", accent = "#F3E6C7",
                error = "#FCA5A5", success = "#6EE7B7"
            ),
            geometry = ThemeGeometryV3(2, 1.5f, 22, 135, 170, 0),
            material = ThemeMaterialV3("chrome", 0.35f, 0.7f, "inset 0 0 0 1px rgba(197,161,91,0.35)"),
            motion = ThemeMotionV3("subtle-fade", 220)
        )
    )
}
