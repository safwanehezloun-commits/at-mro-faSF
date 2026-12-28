package com.example.domain.model

/**
 * Themes #21–#50 (3D / Material / Spatial / Interactive Canvas) built strictly from
 * FormStudio Ultimate Stable Release Spec (ThemeManifest v3, Engine v3.0.0).
 */
internal object ThemeCatalog3DImmersive {

    val manifests: List<ThemeManifestV3> = listOf(
        // 21. Isometric 3D
        ThemeManifestV3(
            id = ThemePresetId.ISOMETRIC_3D, number = 21, slug = "isometric-3d",
            nameAr = "أيزومتري 3D", nameEn = "Isometric 3D", category = ThemeCategory.THREE_D,
            bestForAr = "المنتجات التقنية والتعليم",
            signatureAr = "منصة أيزومترية متوازية المحاور بزاوية 30° فوق نموذج ثنائي الأبعاد واضح",
            avoidConfusables = listOf("low-poly", "voxel", "room-diorama"),
            tags = listOf("isometric", "iso", "3d", "cube", "مجسم", "ايزومتري", "ثلاثي", "هندسي", "منصة"),
            isDark = false, fontChoice = FormFontChoice.IBM_PLEX, effect = ThemeEffectType.NONE,
            layoutPreset = FormLayoutPreset.LAYOUT_STANDARD, recipeId = SceneRecipeId.ISOMETRIC_PLATFORM,
            palette = ThemePaletteV3(
                canvas = "#E8F0F3", canvasAlt = "#D8E6EB", surface = "#FFFFFF", inputBg = "#F5F9FA",
                text = "#263442", mutedText = "#4B6070", border = "#7F909C",
                primary = "#1F6D78", secondary = "#E3A45D", accent = "#2B6C7A",
                error = "#DC2626", success = "#05855E"
            ),
            geometry = ThemeGeometryV3(12, 1.2f, 18, 155, 200, 10),
            material = ThemeMaterialV3("matte", 0.65f, 0f, "0 10px 26px rgba(38,52,66,0.12)"),
            motion = ThemeMotionV3("subtle-fade", 200)
        ),
        // 22. Low Poly
        ThemeManifestV3(
            id = ThemePresetId.LOW_POLY, number = 22, slug = "low-poly",
            nameAr = "لو بولي Low Poly", nameEn = "Low Poly", category = ThemeCategory.THREE_D,
            bestForAr = "المشاريع التقنية والإبداعية",
            signatureAr = "شبكة مضلعات مثلثية ذات أوجه مضاءة متباينة وحواف حادة واضحة",
            avoidConfusables = listOf("isometric-3d", "voxel", "crystal"),
            tags = listOf("lowpoly", "poly", "triangle", "mesh", "3d", "مثلثات", "مضلعات", "مجسم", "تقني"),
            isDark = true, fontChoice = FormFontChoice.CAIRO, effect = ThemeEffectType.NONE,
            layoutPreset = FormLayoutPreset.LAYOUT_STANDARD, recipeId = SceneRecipeId.LOW_POLY_FACETS,
            palette = ThemePaletteV3(
                canvas = "#102B42", canvasAlt = "#163B5B", surface = "#153652", inputBg = "#0E2438",
                text = "#F0F9FF", mutedText = "#BAE6FD", border = "#428995",
                primary = "#2DD4BF", secondary = "#E5A06B", accent = "#E5A06B",
                error = "#FDA4AF", success = "#6EE7B7"
            ),
            geometry = ThemeGeometryV3(6, 1.2f, 18, 155, 200, 8),
            material = ThemeMaterialV3("flat", 0.85f, 0f, "0 10px 24px rgba(0,0,0,0.32)"),
            motion = ThemeMotionV3("subtle-fade", 220)
        ),
        // 23. Clay 3D
        ThemeManifestV3(
            id = ThemePresetId.CLAY_3D, number = 23, slug = "clay-3d",
            nameAr = "مجسمات طينية 3D", nameEn = "Clay 3D", category = ThemeCategory.THREE_D,
            bestForAr = "التعليم والمنتجات الودية",
            signatureAr = "كرات ومجسمات طينية مطفية ناعمة مع ظل اتصال دافئ باستوديو فاتح",
            avoidConfusables = listOf("claymorphism", "inflated-3d", "toon-shading"),
            tags = listOf("clay3d", "3d", "matte", "soft", "studio", "طين", "مجسم", "ثلاثي", "ناعم", "تعليم"),
            isDark = false, fontChoice = FormFontChoice.CAIRO, effect = ThemeEffectType.SOFT_BEVEL,
            layoutPreset = FormLayoutPreset.LAYOUT_STANDARD, recipeId = SceneRecipeId.CLAY_STUDIO_SPHERES,
            palette = ThemePaletteV3(
                canvas = "#F7F1EA", canvasAlt = "#EDE2D5", surface = "#FFFDF9", inputBg = "#FAF5EE",
                text = "#3D4654", mutedText = "#5C6675", border = "#908B89",
                primary = "#CA6350", secondary = "#A7B7E2", accent = "#E99B89",
                error = "#DC2626", success = "#05845E"
            ),
            geometry = ThemeGeometryV3(20, 1f, 20, 155, 200, 12),
            material = ThemeMaterialV3("clay", 0.86f, 0f, "0 14px 28px rgba(61,70,84,0.12)"),
            motion = ThemeMotionV3("subtle-fade", 220)
        ),
        // 24. 3D Glass
        ThemeManifestV3(
            id = ThemePresetId.GLASS_3D, number = 24, slug = "3d-glass",
            nameAr = "زجاج ثلاثي 3D", nameEn = "3D Glass", category = ThemeCategory.THREE_D,
            bestForAr = "نماذج المنتجات الحديثة",
            signatureAr = "كتلة زجاجية منشورية بسماكة وانكسار ضوئي واضح فوق بطاقة معتمة",
            avoidConfusables = listOf("glassmorphism", "frosted-plastic", "crystal"),
            tags = listOf("glass3d", "prism", "refraction", "3d", "زجاج", "منشور", "شفاف", "ثلاثي", "انكسار"),
            isDark = true, fontChoice = FormFontChoice.CAIRO, effect = ThemeEffectType.CSS_BLUR,
            layoutPreset = FormLayoutPreset.LAYOUT_STANDARD, recipeId = SceneRecipeId.GLASS_PRISM_3D,
            palette = ThemePaletteV3(
                canvas = "#081B2C", canvasAlt = "#0E2D47", surface = "#102C45", inputBg = "#0A1F33",
                text = "#EFF9FF", mutedText = "#B6E3F7", border = "#4C8CAE",
                primary = "#38BDF8", secondary = "#75D5E8", accent = "#D9F5FF",
                error = "#FDA4AF", success = "#6EE7B7"
            ),
            geometry = ThemeGeometryV3(16, 1.2f, 20, 160, 210, 12),
            material = ThemeMaterialV3("glass", 0.08f, 0f, "0 16px 36px rgba(0,12,28,0.45)"),
            motion = ThemeMotionV3("slow-orbit", 260),
            fallback = ThemeFallbackV3("static-svg-css", "بديل انكسار ضوئي SVG/CSS ثابت دون الحاجة إلى WebGL.")
        ),
        // 25. Liquid Metal
        ThemeManifestV3(
            id = ThemePresetId.LIQUID_METAL, number = 25, slug = "liquid-metal",
            nameAr = "معدن سائل", nameEn = "Liquid Metal", category = ThemeCategory.THREE_D,
            bestForAr = "الفعاليات الفاخرة والتقنية",
            signatureAr = "كتلة كروم معدني عاكس بانحناءات استوديو داكنة سلسة",
            avoidConfusables = listOf("holographic", "crystal"),
            tags = listOf("liquid", "metal", "chrome", "silver", "3d", "معدن", "سائل", "كروم", "فضي", "فاخر"),
            isDark = true, fontChoice = FormFontChoice.IBM_PLEX, effect = ThemeEffectType.GRADIENT,
            layoutPreset = FormLayoutPreset.LAYOUT_STANDARD, recipeId = SceneRecipeId.LIQUID_CHROME_RIBBON,
            palette = ThemePaletteV3(
                canvas = "#0B1018", canvasAlt = "#151D2B", surface = "#131B28", inputBg = "#0C121B",
                text = "#F4F7FA", mutedText = "#B8C4D4", border = "#596980",
                primary = "#D8DCE3", secondary = "#718096", accent = "#F4F7FA",
                error = "#FCA5A5", success = "#6EE7B7"
            ),
            geometry = ThemeGeometryV3(14, 1f, 20, 160, 210, 10),
            material = ThemeMaterialV3("chrome", 0.1f, 1f, "0 14px 32px rgba(0,0,0,0.48)"),
            motion = ThemeMotionV3("slow-orbit", 260)
        ),
        // 26. Holographic
        ThemeManifestV3(
            id = ThemePresetId.HOLOGRAPHIC, number = 26, slug = "holographic",
            nameAr = "هولوغرافي", nameEn = "Holographic", category = ThemeCategory.THREE_D,
            bestForAr = "التسجيل والمنتجات الرقمية",
            signatureAr = "طبقة فيلم رقيق قزحي متدرج مع حقول معتمة عالية التباين",
            avoidConfusables = listOf("liquid-metal", "crystal", "y2k"),
            tags = listOf("holo", "iridescent", "foil", "rainbow", "هولو", "قزحي", "رقمي", "لامع", "تدرج"),
            isDark = false, fontChoice = FormFontChoice.CAIRO, effect = ThemeEffectType.GRADIENT,
            layoutPreset = FormLayoutPreset.LAYOUT_STANDARD, recipeId = SceneRecipeId.HOLO_FOIL_SWEEP,
            palette = ThemePaletteV3(
                canvas = "#F5F2FF", canvasAlt = "#EBF7FA", surface = "#FFFFFF", inputBg = "#FAF9FF",
                text = "#1E1B4B", mutedText = "#4C4775", border = "#908AB9",
                primary = "#6D28D9", secondary = "#0EA5E9", accent = "#EC4899",
                error = "#DC2626", success = "#05855E"
            ),
            geometry = ThemeGeometryV3(18, 1.5f, 18, 130, 165, 4),
            material = ThemeMaterialV3("foil", 0.2f, 0.45f, "0 12px 26px rgba(109,40,217,0.14)"),
            motion = ThemeMotionV3("subtle-fade", 240)
        ),
        // 27. Voxel
        ThemeManifestV3(
            id = ThemePresetId.VOXEL, number = 27, slug = "voxel",
            nameAr = "مكعبات Voxel", nameEn = "Voxel", category = ThemeCategory.THREE_D,
            bestForAr = "الألعاب والمجتمعات الشبابية",
            signatureAr = "جزيرة مكعبات ثلاثية الأبعاد على شبكة 90° بوجوه علوية وجانبية واضحة",
            avoidConfusables = listOf("isometric-3d", "retro-ps1", "retro-pixel-art"),
            tags = listOf("voxel", "blocks", "minecraft", "cube", "3d", "مكعبات", "فوكسل", "العاب", "مجسم"),
            isDark = false, fontChoice = FormFontChoice.CAIRO, effect = ThemeEffectType.HARD_SHADOW,
            layoutPreset = FormLayoutPreset.LAYOUT_STANDARD, recipeId = SceneRecipeId.VOXEL_ISLAND,
            palette = ThemePaletteV3(
                canvas = "#E2F2E9", canvasAlt = "#D0E8DC", surface = "#FFFFFF", inputBg = "#F5FBF8",
                text = "#1D2A33", mutedText = "#3F5462", border = "#293B46",
                primary = "#3E7A50", secondary = "#4A8EAE", accent = "#8A6447",
                error = "#DC2626", success = "#15803D"
            ),
            geometry = ThemeGeometryV3(4, 2f, 18, 160, 205, 6),
            material = ThemeMaterialV3("matte", 0.9f, 0f, "4px 4px 0px #293B46"),
            motion = ThemeMotionV3("static", 180)
        ),
        // 28. Parallax Depth
        ThemeManifestV3(
            id = ThemePresetId.PARALLAX_DEPTH, number = 28, slug = "parallax-depth",
            nameAr = "عمق بارالاكس", nameEn = "Parallax Depth", category = ThemeCategory.IMMERSIVE,
            bestForAr = "صفحات النماذج التفاعلية القصيرة",
            signatureAr = "طبقات عمق متتابعة تستجيب برفق للتمرير مع تعطيل كامل في وضع تقليل الحركة",
            avoidConfusables = listOf("scrollytelling-3d", "floating-objects"),
            tags = listOf("parallax", "depth", "scroll", "layers", "بارالاكس", "عمق", "طبقات", "تمرير", "متحرك"),
            isDark = true, fontChoice = FormFontChoice.IBM_PLEX, effect = ThemeEffectType.PARALLAX,
            layoutPreset = FormLayoutPreset.LAYOUT_STANDARD, recipeId = SceneRecipeId.PARALLAX_LAYERS,
            palette = ThemePaletteV3(
                canvas = "#10213C", canvasAlt = "#173156", surface = "#EDF4F6", inputBg = "#FFFFFF",
                text = "#10213C", mutedText = "#334E68", border = "#7B8D9B",
                primary = "#1C6E85", secondary = "#2C5970", accent = "#E9B77F",
                error = "#D42525", success = "#047857",
                canvasText = "#F1F5F9"
            ),
            geometry = ThemeGeometryV3(16, 1f, 20, 145, 190, 10),
            material = ThemeMaterialV3("matte", 0.5f, 0f, "0 16px 36px rgba(0,0,0,0.3)"),
            motion = ThemeMotionV3("parallax", 240),
            fallback = ThemeFallbackV3("static-layers", "يتوقف تحريك الطبقات تلقائيًا عند تفعيل تقليل الحركة.")
        ),
        // 29. Immersive WebGL
        ThemeManifestV3(
            id = ThemePresetId.IMMERSIVE_WEBGL, number = 29, slug = "immersive-webgl",
            nameAr = "غامر تفاعلي 3D", nameEn = "Immersive WebGL", category = ThemeCategory.IMMERSIVE,
            bestForAr = "العروض التجريبية والفعاليات الخاصة",
            signatureAr = "مشهد مداري تفاعلي يعلو النموذج دون حجبه مع زر إيقاف/تخطي وبديل فوري",
            avoidConfusables = listOf("product-viewer-3d", "space-galaxy"),
            tags = listOf("webgl", "immersive", "orbit", "interactive", "3d", "غامر", "تفاعلي", "مداري", "ثلاثي"),
            isDark = true, fontChoice = FormFontChoice.CAIRO, effect = ThemeEffectType.WEBGL,
            layoutPreset = FormLayoutPreset.LAYOUT_STANDARD, recipeId = SceneRecipeId.IMMERSIVE_ORBIT,
            palette = ThemePaletteV3(
                canvas = "#08111F", canvasAlt = "#112440", surface = "#F1F7F8", inputBg = "#FFFFFF",
                text = "#0F1E33", mutedText = "#334E68", border = "#7F8FA2",
                primary = "#1E6AA3", secondary = "#163E58", accent = "#56D6CB",
                error = "#D72626", success = "#057F5A",
                canvasText = "#F1F5F9"
            ),
            geometry = ThemeGeometryV3(16, 1f, 20, 175, 230, 12),
            material = ThemeMaterialV3("glass", 0.25f, 0.2f, "0 20px 44px rgba(0,0,0,0.4)"),
            motion = ThemeMotionV3("slow-orbit", 300),
            fallback = ThemeFallbackV3("canvas2d-orbit", "يستخدم مشهد Canvas 2D تفاعلي مدمجًا دون أي مكتبة خارجية لضمان العمل الفوري.")
        ),
        // 30. Inflated 3D
        ThemeManifestV3(
            id = ThemePresetId.INFLATED_3D, number = 30, slug = "inflated-3d",
            nameAr = "بالوني منتفخ 3D", nameEn = "Inflated 3D", category = ThemeCategory.THREE_D,
            bestForAr = "الأنشطة والفعاليات والتسجيل المرح",
            signatureAr = "أشكال فينيل لامعة منتفخة بلمعات بارزة وحواف دائرية مريحة",
            avoidConfusables = listOf("clay-3d", "claymorphism"),
            tags = listOf("inflated", "balloon", "vinyl", "glossy", "3d", "بالون", "منتفخ", "لامع", "مرح", "فعاليات"),
            isDark = false, fontChoice = FormFontChoice.CAIRO, effect = ThemeEffectType.SOFT_BEVEL,
            layoutPreset = FormLayoutPreset.LAYOUT_STANDARD, recipeId = SceneRecipeId.INFLATED_VINYL,
            palette = ThemePaletteV3(
                canvas = "#F9F2FF", canvasAlt = "#EFE0FF", surface = "#FFFFFF", inputBg = "#FFF8FE",
                text = "#3A2347", mutedText = "#644B73", border = "#9D89A9",
                primary = "#C0267D", secondary = "#0EA5E9", accent = "#6BCFE0",
                error = "#DC2626", success = "#05855E"
            ),
            geometry = ThemeGeometryV3(22, 1.2f, 20, 155, 200, 10),
            material = ThemeMaterialV3("vinyl", 0.22f, 0.1f, "0 14px 28px rgba(192,38,125,0.16)"),
            motion = ThemeMotionV3("subtle-fade", 220)
        ),

        // 31. Wireframe (NEW)
        ThemeManifestV3(
            id = ThemePresetId.WIREFRAME, number = 31, slug = "wireframe",
            nameAr = "شبكة سلكية", nameEn = "Wireframe", category = ThemeCategory.THREE_D,
            bestForAr = "المطورين ومشاريع التصميم والـ CAD",
            signatureAr = "هيكل خطوط وعقد مكشوف بالكامل بلا أسطح معبأة فوق كحلي عميق",
            avoidConfusables = listOf("blueprint", "low-poly"),
            tags = listOf("wireframe", "mesh", "cad", "vector", "3d", "سلكي", "هيكل", "شبكة", "خطوط", "هندسي"),
            isDark = true, fontChoice = FormFontChoice.MONO, effect = ThemeEffectType.GRID_PATTERN,
            layoutPreset = FormLayoutPreset.LAYOUT_STANDARD, recipeId = SceneRecipeId.GEODESIC_WIREFRAME,
            palette = ThemePaletteV3(
                canvas = "#07131D", canvasAlt = "#0D2030", surface = "#0C1C2A", inputBg = "#061019",
                text = "#F0F7FA", mutedText = "#A7D3CC", border = "#44E3D1",
                primary = "#44E3D1", secondary = "#1C5260", accent = "#44E3D1",
                error = "#FDA4AF", success = "#6EE7B7"
            ),
            geometry = ThemeGeometryV3(4, 1f, 18, 155, 200, 4),
            material = ThemeMaterialV3("flat", 1f, 0f, "none"),
            motion = ThemeMotionV3("slow-orbit", 240)
        ),
        // 32. Particles (NEW)
        ThemeManifestV3(
            id = ThemePresetId.PARTICLES, number = 32, slug = "particles",
            nameAr = "جزيئات مترابطة", nameEn = "Particles", category = ThemeCategory.IMMERSIVE,
            bestForAr = "المنصات الرقمية والابتكار والفعاليات",
            signatureAr = "سحابة نقاط وروابط كوكبية متفاعلة في الخلفية مع نموذج معتم مستقل",
            avoidConfusables = listOf("floating-objects", "space-galaxy"),
            tags = listOf("particles", "dots", "constellation", "network", "جزيئات", "نقاط", "شبكة", "تفاعلي", "ابتكار"),
            isDark = true, fontChoice = FormFontChoice.IBM_PLEX, effect = ThemeEffectType.WEBGL,
            layoutPreset = FormLayoutPreset.LAYOUT_STANDARD, recipeId = SceneRecipeId.PARTICLE_CONSTELLATION,
            palette = ThemePaletteV3(
                canvas = "#090F20", canvasAlt = "#111A36", surface = "#131E3A", inputBg = "#0B1226",
                text = "#F2F6FF", mutedText = "#B2C4E8", border = "#5A6A8F",
                primary = "#6ED9F5", secondary = "#A58BFF", accent = "#6ED9F5",
                error = "#FDA4AF", success = "#6EE7B7"
            ),
            geometry = ThemeGeometryV3(14, 1f, 18, 155, 205, 2),
            material = ThemeMaterialV3("flat", 0.6f, 0f, "0 12px 28px rgba(0,0,0,0.4)"),
            motion = ThemeMotionV3("particle-drift", 260),
            fallback = ThemeFallbackV3("static-svg-dots", "يُخفَّض عدد النقاط على الهاتف ويتوقف التحديث في الخلفية.")
        ),
        // 33. Paper Cut (NEW)
        ThemeManifestV3(
            id = ThemePresetId.PAPER_CUT, number = 33, slug = "paper-cut",
            nameAr = "ورق مقصوص", nameEn = "Paper Cut", category = ThemeCategory.THREE_D,
            bestForAr = "الثقافة والفنون والمبادرات المجتمعية",
            signatureAr = "طبقات ورق مقصوص يدويًا بظلال سقوط تُظهر سماكة كل طبقة",
            avoidConfusables = listOf("origami", "hand-drawn"),
            tags = listOf("paper", "cutout", "craft", "layers", "ورق", "مقصوص", "طبقات", "فنون", "حرفي"),
            isDark = false, fontChoice = FormFontChoice.CAIRO, effect = ThemeEffectType.SOFT_BEVEL,
            layoutPreset = FormLayoutPreset.LAYOUT_STANDARD, recipeId = SceneRecipeId.PAPER_CUT_LAYERS,
            palette = ThemePaletteV3(
                canvas = "#F8F2E9", canvasAlt = "#EDE4D6", surface = "#FFFDF9", inputBg = "#FFFFFF",
                text = "#293B46", mutedText = "#4C606C", border = "#98918A",
                primary = "#D95B48", secondary = "#4A7A87", accent = "#E77F65",
                error = "#B91C1C", success = "#0F766E"
            ),
            geometry = ThemeGeometryV3(6, 1f, 20, 150, 195, 6),
            material = ThemeMaterialV3("paper", 0.92f, 0f, "0 6px 14px rgba(41,59,70,0.12)"),
            motion = ThemeMotionV3("subtle-fade", 200)
        ),
        // 34. Origami (NEW)
        ThemeManifestV3(
            id = ThemePresetId.ORIGAMI, number = 34, slug = "origami",
            nameAr = "أوريغامي مطوي", nameEn = "Origami", category = ThemeCategory.THREE_D,
            bestForAr = "المعارض الإبداعية والمشاريع التعليمية",
            signatureAr = "ورقة واحدة مطوية بخطوط طيّ هندسية حادة وظل متدرج لكل وجه",
            avoidConfusables = listOf("paper-cut", "low-poly"),
            tags = listOf("origami", "fold", "paper", "crane", "اوريغامي", "طي", "ورق", "هندسي", "تعليم"),
            isDark = false, fontChoice = FormFontChoice.IBM_PLEX, effect = ThemeEffectType.NONE,
            layoutPreset = FormLayoutPreset.LAYOUT_STANDARD, recipeId = SceneRecipeId.ORIGAMI_FOLD,
            palette = ThemePaletteV3(
                canvas = "#F8F9F6", canvasAlt = "#ECEFE9", surface = "#FFFFFF", inputBg = "#FAFBFA",
                text = "#1F2937", mutedText = "#4B5563", border = "#87919F",
                primary = "#C93B3B", secondary = "#355F83", accent = "#E7B85A",
                error = "#B91C1C", success = "#15803D"
            ),
            geometry = ThemeGeometryV3(2, 1f, 20, 150, 195, 6),
            material = ThemeMaterialV3("paper", 0.9f, 0f, "0 4px 10px rgba(31,41,55,0.08)"),
            motion = ThemeMotionV3("subtle-fade", 240)
        ),
        // 35. Toon Shading (NEW)
        ThemeManifestV3(
            id = ThemePresetId.TOON_SHADING, number = 35, slug = "toon-shading",
            nameAr = "كرتوني Toon", nameEn = "Toon Shading", category = ThemeCategory.THREE_D,
            bestForAr = "الورش الشبابية والألعاب والفعاليات",
            signatureAr = "إضاءة مقسمة إلى نطاقات حادة ومحيط داكن سميك بأسلوب الكرتون",
            avoidConfusables = listOf("clay-3d", "neo-brutalism"),
            tags = listOf("toon", "cel", "cartoon", "comic", "anime", "كرتوني", "انمي", "مرح", "تلوين", "العاب"),
            isDark = false, fontChoice = FormFontChoice.CAIRO, effect = ThemeEffectType.HARD_SHADOW,
            layoutPreset = FormLayoutPreset.LAYOUT_STANDARD, recipeId = SceneRecipeId.TOON_CEL_HERO,
            palette = ThemePaletteV3(
                canvas = "#F5F2E8", canvasAlt = "#EAE3D0", surface = "#FFFFFF", inputBg = "#FFFDF8",
                text = "#263543", mutedText = "#425466", border = "#263543",
                primary = "#CE461C", secondary = "#4B7A6D", accent = "#F4A340",
                error = "#B91C1C", success = "#0F766E"
            ),
            geometry = ThemeGeometryV3(12, 2.5f, 18, 155, 200, 5),
            material = ThemeMaterialV3("matte", 0.8f, 0f, "4px 4px 0px #263543"),
            motion = ThemeMotionV3("subtle-fade", 180)
        ),
        // 36. Photorealistic (NEW)
        ThemeManifestV3(
            id = ThemePresetId.PHOTOREALISTIC, number = 36, slug = "photorealistic",
            nameAr = "واقعي سينمائي", nameEn = "Photorealistic", category = ThemeCategory.THREE_D,
            bestForAr = "استبيانات العلامات الفاخرة والضيافة",
            signatureAr = "مشهد إضاءة وعمق مجال سينمائي ناعم مع لوحة نموذج هادئة عالية التباين",
            avoidConfusables = listOf("product-viewer-3d", "aurora"),
            tags = listOf("photo", "realistic", "cinema", "bokeh", "واقعي", "سينمائي", "تصوير", "فخم", "ضيافة"),
            isDark = true, fontChoice = FormFontChoice.IBM_PLEX, effect = ThemeEffectType.GRADIENT,
            layoutPreset = FormLayoutPreset.LAYOUT_STANDARD, recipeId = SceneRecipeId.CINEMATIC_BOKEH,
            palette = ThemePaletteV3(
                canvas = "#101820", canvasAlt = "#1E2D3B", surface = "#FFFFFF", inputBg = "#F8FAFC",
                text = "#101820", mutedText = "#475569", border = "#858F9D",
                primary = "#1E3A5F", secondary = "#8C6D46", accent = "#D4AF7A",
                error = "#DC2626", success = "#047857",
                canvasText = "#F1F5F9"
            ),
            geometry = ThemeGeometryV3(12, 1f, 22, 165, 215, 6),
            material = ThemeMaterialV3("matte", 0.45f, 0.1f, "0 20px 44px rgba(0,0,0,0.4)"),
            motion = ThemeMotionV3("subtle-fade", 240)
        ),
        // 37. Floating Objects (NEW)
        ThemeManifestV3(
            id = ThemePresetId.FLOATING_OBJECTS, number = 37, slug = "floating-objects",
            nameAr = "أجسام عائمة", nameEn = "Floating Objects", category = ThemeCategory.THREE_D,
            bestForAr = "المنتجات الإبداعية وتجارب الاستكشاف",
            signatureAr = "خمسة مجسمات مستقلة عائمة بمستويات عمق مختلفة وظلال اتصال هادئة",
            avoidConfusables = listOf("particles", "parallax-depth"),
            tags = listOf("floating", "objects", "spheres", "air", "3d", "عائمة", "اجسام", "فراغ", "مجسم", "ابداعي"),
            isDark = false, fontChoice = FormFontChoice.CAIRO, effect = ThemeEffectType.SOFT_BEVEL,
            layoutPreset = FormLayoutPreset.LAYOUT_STANDARD, recipeId = SceneRecipeId.FLOATING_SOLIDS,
            palette = ThemePaletteV3(
                canvas = "#EEF4F8", canvasAlt = "#DFECF4", surface = "#FFFFFF", inputBg = "#F9FCFE",
                text = "#2D3B52", mutedText = "#4E5F78", border = "#8491A2",
                primary = "#4C58D6", secondary = "#E07A47", accent = "#6C7FEA",
                error = "#DC2626", success = "#05855E"
            ),
            geometry = ThemeGeometryV3(18, 1f, 20, 155, 200, 10),
            material = ThemeMaterialV3("matte", 0.55f, 0.1f, "0 14px 30px rgba(45,59,82,0.1)"),
            motion = ThemeMotionV3("subtle-fade", 240)
        ),
        // 38. Exploded View (NEW)
        ThemeManifestV3(
            id = ThemePresetId.EXPLODED_VIEW, number = 38, slug = "exploded-view",
            nameAr = "تفكيك هندسي", nameEn = "Exploded View", category = ThemeCategory.THREE_D,
            bestForAr = "الهندسة والمنتجات التقنية والكتالوجات",
            signatureAr = "أجزاء منفصلة على محورها مع خطوط ربط وتسميات هندسية واضحة",
            avoidConfusables = listOf("scrollytelling-3d", "blueprint"),
            tags = listOf("exploded", "assembly", "parts", "tech", "3d", "تفكيك", "اجزاء", "هندسي", "منتج", "تقني"),
            isDark = false, fontChoice = FormFontChoice.IBM_PLEX, effect = ThemeEffectType.NONE,
            layoutPreset = FormLayoutPreset.LAYOUT_STANDARD, recipeId = SceneRecipeId.EXPLODED_ASSEMBLY,
            palette = ThemePaletteV3(
                canvas = "#F4F5F6", canvasAlt = "#E5E8EB", surface = "#FFFFFF", inputBg = "#F9FAFB",
                text = "#1F2933", mutedText = "#485A6B", border = "#878F9A",
                primary = "#BC5619", secondary = "#1E7898", accent = "#4E9DB1",
                error = "#DC2626", success = "#047857"
            ),
            geometry = ThemeGeometryV3(8, 1.2f, 18, 165, 210, 6),
            material = ThemeMaterialV3("matte", 0.6f, 0.2f, "0 6px 18px rgba(31,41,51,0.08)"),
            motion = ThemeMotionV3("subtle-fade", 220)
        ),
        // 39. Scrollytelling 3D (NEW)
        ThemeManifestV3(
            id = ThemePresetId.SCROLLYTELLING_3D, number = 39, slug = "scrollytelling-3d",
            nameAr = "سرد تفاعلي", nameEn = "Scrollytelling 3D", category = ThemeCategory.IMMERSIVE,
            bestForAr = "القصص التعريفية وإطلاق الحملات",
            signatureAr = "مسرح فصول سردية مرتبط بشريط مراحل مع زر واضح لتخطي السرد للأسئلة",
            avoidConfusables = listOf("parallax-depth", "exploded-view"),
            tags = listOf("story", "scrollytelling", "chapters", "scroll", "سرد", "قصة", "فصول", "حملة", "تفاعلي"),
            isDark = true, fontChoice = FormFontChoice.CAIRO, effect = ThemeEffectType.PARALLAX,
            layoutPreset = FormLayoutPreset.EDITORIAL_COLUMNS, recipeId = SceneRecipeId.SCROLL_CHAPTERS,
            palette = ThemePaletteV3(
                canvas = "#101820", canvasAlt = "#1A2938", surface = "#F6F7F8", inputBg = "#FFFFFF",
                text = "#101820", mutedText = "#475569", border = "#858F9D",
                primary = "#0E7490", secondary = "#334155", accent = "#38BDF8",
                error = "#DC2626", success = "#047857",
                canvasText = "#F1F5F9"
            ),
            geometry = ThemeGeometryV3(12, 1f, 22, 165, 210, 4),
            material = ThemeMaterialV3("matte", 0.6f, 0f, "0 14px 32px rgba(0,0,0,0.28)"),
            motion = ThemeMotionV3("parallax", 240)
        ),
        // 40. 3D Product Viewer (NEW)
        ThemeManifestV3(
            id = ThemePresetId.PRODUCT_VIEWER_3D, number = 40, slug = "3d-product-viewer",
            nameAr = "عارض منتج 3D", nameEn = "3D Product Viewer", category = ThemeCategory.THREE_D,
            bestForAr = "طلبات المنتجات وتقييم التصاميم",
            signatureAr = "منصة دوّارة تفاعلية للمجسم بالسحب والتكبير وإعادة الضبط فوق النموذج",
            avoidConfusables = listOf("immersive-webgl", "photorealistic"),
            tags = listOf("product", "viewer", "turntable", "rotate", "3d", "منتج", "عارض", "تدوير", "تكبير", "مجسم"),
            isDark = false, fontChoice = FormFontChoice.IBM_PLEX, effect = ThemeEffectType.WEBGL,
            layoutPreset = FormLayoutPreset.LAYOUT_STANDARD, recipeId = SceneRecipeId.PRODUCT_TURNTABLE,
            palette = ThemePaletteV3(
                canvas = "#F5F6F7", canvasAlt = "#E7EAEE", surface = "#FFFFFF", inputBg = "#F9FAFB",
                text = "#1C2833", mutedText = "#4B5968", border = "#878F9C",
                primary = "#1C2833", secondary = "#0E7490", accent = "#2B8CA3",
                error = "#DC2626", success = "#05855E"
            ),
            geometry = ThemeGeometryV3(14, 1f, 20, 190, 235, 8),
            material = ThemeMaterialV3("matte", 0.35f, 0.25f, "0 10px 24px rgba(28,40,51,0.1)"),
            motion = ThemeMotionV3("slow-orbit", 250)
        ),
        // 41. Room Diorama (NEW)
        ThemeManifestV3(
            id = ThemePresetId.ROOM_DIORAMA, number = 41, slug = "room-diorama",
            nameAr = "غرفة مصغّرة", nameEn = "Room Diorama", category = ThemeCategory.THREE_D,
            bestForAr = "استبيانات التصميم الداخلي والسكن والعمل",
            signatureAr = "غرفة أيزومترية مقطوعة بجدران وأرضية ومكتب ومصباح بدفء طيني هادئ",
            avoidConfusables = listOf("isometric-3d"),
            tags = listOf("room", "diorama", "interior", "desk", "3d", "غرفة", "ديكور", "اثاث", "مصغرة", "داخلي"),
            isDark = false, fontChoice = FormFontChoice.CAIRO, effect = ThemeEffectType.NONE,
            layoutPreset = FormLayoutPreset.LAYOUT_STANDARD, recipeId = SceneRecipeId.ISOMETRIC_ROOM,
            palette = ThemePaletteV3(
                canvas = "#E8E0D2", canvasAlt = "#DCD2C0", surface = "#FFFDF9", inputBg = "#FAF6EF",
                text = "#33434A", mutedText = "#52636B", border = "#938D83",
                primary = "#9E5C45", secondary = "#52827A", accent = "#C98E6C",
                error = "#B91C1C", success = "#15803D"
            ),
            geometry = ThemeGeometryV3(14, 1f, 20, 165, 210, 8),
            material = ThemeMaterialV3("matte", 0.8f, 0f, "0 10px 24px rgba(51,67,74,0.12)"),
            motion = ThemeMotionV3("static", 200)
        ),
        // 42. Space / Galaxy (NEW)
        ThemeManifestV3(
            id = ThemePresetId.SPACE_GALAXY, number = 42, slug = "space-galaxy",
            nameAr = "فضاء ومجرة", nameEn = "Space / Galaxy", category = ThemeCategory.IMMERSIVE,
            bestForAr = "العلوم والفلك والفعاليات المستقبلية",
            signatureAr = "سماء نجوم متعددة الطبقات مع كوكب ذي حلقات وسديم بنفسجي خافت",
            avoidConfusables = listOf("particles", "synthwave-grid", "aurora"),
            tags = listOf("space", "galaxy", "stars", "planet", "cosmic", "فضاء", "مجرة", "نجوم", "كوكب", "فلك"),
            isDark = true, fontChoice = FormFontChoice.CAIRO, effect = ThemeEffectType.WEBGL,
            layoutPreset = FormLayoutPreset.LAYOUT_STANDARD, recipeId = SceneRecipeId.DEEP_SPACE_GALAXY,
            palette = ThemePaletteV3(
                canvas = "#050817", canvasAlt = "#0D1536", surface = "#111A3A", inputBg = "#090F26",
                text = "#E6D8FF", mutedText = "#B7A6DC", border = "#5B6599",
                primary = "#8463BE", secondary = "#38BDF8", accent = "#60A5FA",
                error = "#FDA4AF", success = "#6EE7B7"
            ),
            geometry = ThemeGeometryV3(16, 1.2f, 20, 165, 210, 4),
            material = ThemeMaterialV3("matte", 0.7f, 0f, "0 14px 36px rgba(0,0,0,0.45)"),
            motion = ThemeMotionV3("particle-drift", 260)
        ),
        // 43. Synthwave Grid (NEW)
        ThemeManifestV3(
            id = ThemePresetId.SYNTHWAVE_GRID, number = 43, slug = "synthwave-grid",
            nameAr = "سينثويف Sunset", nameEn = "Synthwave Grid", category = ThemeCategory.IMMERSIVE,
            bestForAr = "الموسيقى والألعاب والحفلات",
            signatureAr = "قرص شمس مقطّع عند الأفق وشبكة منظور تمتد للأمام بألوان الثمانينات",
            avoidConfusables = listOf("vaporwave", "cyberpunk"),
            tags = listOf("synthwave", "outrun", "sunset", "grid", "80s", "سينث", "شمس", "غروب", "موسيقى", "شبكة"),
            isDark = true, fontChoice = FormFontChoice.CAIRO, effect = ThemeEffectType.GRADIENT,
            layoutPreset = FormLayoutPreset.LAYOUT_STANDARD, recipeId = SceneRecipeId.SYNTHWAVE_SUN_GRID,
            palette = ThemePaletteV3(
                canvas = "#100B2B", canvasAlt = "#24134A", surface = "#1A123E", inputBg = "#110B2E",
                text = "#FFF7ED", mutedText = "#FDE68A", border = "#FF4F9A",
                primary = "#FF4F9A", secondary = "#37D7E8", accent = "#FFC66D",
                error = "#FCA5A5", success = "#5EEAD4"
            ),
            geometry = ThemeGeometryV3(8, 1.5f, 18, 160, 205, 4),
            material = ThemeMaterialV3("flat", 0.4f, 0f, "0 10px 28px rgba(255,79,154,0.22)"),
            motion = ThemeMotionV3("subtle-fade", 220)
        ),
        // 44. 3D Typography (NEW)
        ThemeManifestV3(
            id = ThemePresetId.TYPOGRAPHY_3D, number = 44, slug = "3d-typography",
            nameAr = "طباعة بارزة 3D", nameEn = "3D Typography", category = ThemeCategory.THREE_D,
            bestForAr = "الإعلانات الجريئة وصفحات الإطلاق",
            signatureAr = "عنوان رئيسي مجسّم ببثق طباعي أنيق مع حقول إدخال مسطحة سهلة القراءة",
            avoidConfusables = listOf("inflated-3d", "editorial-magazine"),
            tags = listOf("typography", "type", "extrude", "title", "3d", "طباعة", "حروف", "بارز", "عنوان", "اطلاق"),
            isDark = true, fontChoice = FormFontChoice.CAIRO, effect = ThemeEffectType.HARD_SHADOW,
            layoutPreset = FormLayoutPreset.LAYOUT_STANDARD, recipeId = SceneRecipeId.EXTRUDED_TITLE_3D,
            palette = ThemePaletteV3(
                canvas = "#101727", canvasAlt = "#18223A", surface = "#172136", inputBg = "#0E1525",
                text = "#F3F4F6", mutedText = "#CBD5E1", border = "#5D6E8C",
                primary = "#67D6D0", secondary = "#526EBB", accent = "#67D6D0",
                error = "#FCA5A5", success = "#6EE7B7"
            ),
            geometry = ThemeGeometryV3(10, 1.2f, 20, 130, 165, 8),
            material = ThemeMaterialV3("flat", 0.5f, 0.2f, "0 8px 20px rgba(0,0,0,0.35)"),
            motion = ThemeMotionV3("subtle-fade", 200)
        ),
        // 45. Metaballs (NEW)
        ThemeManifestV3(
            id = ThemePresetId.METABALLS, number = 45, slug = "metaballs",
            nameAr = "كتل مندمجة", nameEn = "Metaballs", category = ThemeCategory.IMMERSIVE,
            bestForAr = "المنتجات الإبداعية والتطبيقات الذكية",
            signatureAr = "كتل عضوية ناعمة تقترب وتندمج بسلاسة داخل مسرح تفاعلي أعلى النموذج",
            avoidConfusables = listOf("fluid-simulation", "clay-3d"),
            tags = listOf("metaballs", "blobs", "organic", "merge", "كتل", "عضوي", "مندمجة", "متحرك", "تفاعلي"),
            isDark = true, fontChoice = FormFontChoice.CAIRO, effect = ThemeEffectType.WEBGL,
            layoutPreset = FormLayoutPreset.LAYOUT_STANDARD, recipeId = SceneRecipeId.SMOOTH_METABALLS,
            palette = ThemePaletteV3(
                canvas = "#0E1630", canvasAlt = "#17224A", surface = "#162044", inputBg = "#0D152E",
                text = "#F1F5FF", mutedText = "#C4D0F2", border = "#5E6C99",
                primary = "#55C5BD", secondary = "#A98BEF", accent = "#F7B16B",
                error = "#FDA4AF", success = "#6EE7B7"
            ),
            geometry = ThemeGeometryV3(18, 1f, 20, 160, 205, 4),
            material = ThemeMaterialV3("vinyl", 0.35f, 0.1f, "0 14px 32px rgba(0,0,0,0.38)"),
            motion = ThemeMotionV3("particle-drift", 260)
        ),
        // 46. Frosted Plastic (NEW)
        ThemeManifestV3(
            id = ThemePresetId.FROSTED_PLASTIC, number = 46, slug = "frosted-plastic",
            nameAr = "بلاستيك مصنفر", nameEn = "Frosted Plastic", category = ThemeCategory.THREE_D,
            bestForAr = "المنتجات الاستهلاكية والتصاميم النظيفة",
            signatureAr = "بوليمر حليبي نصف شفاف أكثر عتامة وأقل انكسارًا من الزجاج",
            avoidConfusables = listOf("glassmorphism", "3d-glass"),
            tags = listOf("frosted", "plastic", "milk", "polymer", "بلاستيك", "مصنفر", "حليبي", "ناعم", "نظيف"),
            isDark = false, fontChoice = FormFontChoice.IBM_PLEX, effect = ThemeEffectType.SOFT_BEVEL,
            layoutPreset = FormLayoutPreset.LAYOUT_STANDARD, recipeId = SceneRecipeId.FROSTED_POLYMER,
            palette = ThemePaletteV3(
                canvas = "#DCE7EA", canvasAlt = "#CBDCE1", surface = "#F7FBFC", inputBg = "#FFFFFF",
                text = "#233648", mutedText = "#4B6275", border = "#81929D",
                primary = "#2C6B82", secondary = "#6892A3", accent = "#AFC4CC",
                error = "#DC2626", success = "#047857"
            ),
            geometry = ThemeGeometryV3(18, 2f, 20, 115, 145, 6),
            material = ThemeMaterialV3("frosted", 0.5f, 0f, "0 10px 26px rgba(50,70,83,0.12), inset 0 2px 0 rgba(255,255,255,0.9)"),
            motion = ThemeMotionV3("subtle-fade", 200)
        ),
        // 47. Crystal (NEW)
        ThemeManifestV3(
            id = ThemePresetId.CRYSTAL, number = 47, slug = "crystal",
            nameAr = "كريستال بلوري", nameEn = "Crystal", category = ThemeCategory.THREE_D,
            bestForAr = "المناسبات الفاخرة والمجوهرات والتقنية",
            signatureAr = "عنقود بلورات حادة الأوجه بدرجات السماوي والجمشت والفضة",
            avoidConfusables = listOf("holographic", "liquid-metal", "3d-glass"),
            tags = listOf("crystal", "gem", "prism", "faceted", "كريستال", "بلوري", "الماس", "فاخر", "بنفسجي"),
            isDark = true, fontChoice = FormFontChoice.IBM_PLEX, effect = ThemeEffectType.GRADIENT,
            layoutPreset = FormLayoutPreset.LAYOUT_STANDARD, recipeId = SceneRecipeId.FACETED_CRYSTAL,
            palette = ThemePaletteV3(
                canvas = "#10192A", canvasAlt = "#192642", surface = "#162138", inputBg = "#0E1626",
                text = "#F8FAFC", mutedText = "#CBD5E1", border = "#6D8EC4",
                primary = "#9E9BEA", secondary = "#56C7DF", accent = "#D8F2F5",
                error = "#FDA4AF", success = "#6EE7B7"
            ),
            geometry = ThemeGeometryV3(8, 1.5f, 20, 165, 210, 8),
            material = ThemeMaterialV3("glass", 0.08f, 0.2f, "0 14px 30px rgba(86,199,223,0.18)"),
            motion = ThemeMotionV3("slow-orbit", 250)
        ),
        // 48. Retro PS1 (NEW)
        ThemeManifestV3(
            id = ThemePresetId.RETRO_PS1, number = 48, slug = "retro-ps1",
            nameAr = "ريترو PS1", nameEn = "Retro PS1", category = ThemeCategory.THREE_D,
            bestForAr = "ألعاب التسعينات ومجتمعات الريترو",
            signatureAr = "واجهة قوائم ألعاب التسعينات منخفضة الدقة بنمط تنقيط dither وأزرق كلاسيكي",
            avoidConfusables = listOf("retro-pixel-art", "voxel"),
            tags = listOf("ps1", "retro", "90s", "dither", "console", "بلايستيشن", "تسعينات", "ريترو", "العاب", "قديمة"),
            isDark = true, fontChoice = FormFontChoice.MONO, effect = ThemeEffectType.SCANLINE,
            layoutPreset = FormLayoutPreset.LAYOUT_STANDARD, recipeId = SceneRecipeId.RETRO_PS1_DITHER,
            palette = ThemePaletteV3(
                canvas = "#1C2436", canvasAlt = "#26314A", surface = "#222E47", inputBg = "#141B2B",
                text = "#EDE8D5", mutedText = "#C6C4A6", border = "#8FB9A7",
                primary = "#8FB9A7", secondary = "#B97A67", accent = "#C6C4A6",
                error = "#FCA5A5", success = "#86EFAC"
            ),
            geometry = ThemeGeometryV3(0, 2f, 18, 145, 185, 2),
            material = ThemeMaterialV3("flat", 1f, 0f, "3px 3px 0px #0B0F1A"),
            motion = ThemeMotionV3("static", 180)
        ),
        // 49. Physics Playground (NEW)
        ThemeManifestV3(
            id = ThemePresetId.PHYSICS_PLAYGROUND, number = 49, slug = "physics-playground",
            nameAr = "ساحة فيزياء", nameEn = "Physics Playground", category = ThemeCategory.IMMERSIVE,
            bestForAr = "التعليم التفاعلي والأنشطة الشبابية",
            signatureAr = "ساحة فيزياء حقيقية فوق النموذج يمكن سحب كراتها وإفلاتها لترتد بجاذبية",
            avoidConfusables = listOf("floating-objects", "fluid-simulation"),
            tags = listOf("physics", "gravity", "bounce", "sandbox", "فيزياء", "جاذبية", "كرات", "تفاعلي", "تعليم"),
            isDark = false, fontChoice = FormFontChoice.CAIRO, effect = ThemeEffectType.WEBGL,
            layoutPreset = FormLayoutPreset.LAYOUT_STANDARD, recipeId = SceneRecipeId.PHYSICS_SANDBOX,
            palette = ThemePaletteV3(
                canvas = "#F4F0E8", canvasAlt = "#EAE3D4", surface = "#FFFFFF", inputBg = "#FCFBF8",
                text = "#27364A", mutedText = "#4B5D73", border = "#938F88",
                primary = "#2C73A8", secondary = "#E86C55", accent = "#4E99C6",
                error = "#DC2626", success = "#047857"
            ),
            geometry = ThemeGeometryV3(16, 1.5f, 18, 190, 230, 4),
            material = ThemeMaterialV3("matte", 0.65f, 0f, "0 8px 20px rgba(39,54,74,0.1)"),
            motion = ThemeMotionV3("physics", 180),
            fallback = ThemeFallbackV3("static-bodies", "تتوقف المحاكاة تلقائيًا عند تفعيل تقليل الحركة مع زر إعادة التشغيل.")
        ),
        // 50. Fluid Simulation (NEW)
        ThemeManifestV3(
            id = ThemePresetId.FLUID_SIMULATION, number = 50, slug = "fluid-simulation",
            nameAr = "محاكاة سائل", nameEn = "Fluid Simulation", category = ThemeCategory.IMMERSIVE,
            bestForAr = "الفعاليات الفنية والتقنية المميزة",
            signatureAr = "حقل صبغة سائل يتدفق ويتفاعل مع اللمس والمؤشر داخل مساحة مستقلة أعلى النموذج",
            avoidConfusables = listOf("metaballs", "aurora"),
            tags = listOf("fluid", "liquid", "swirl", "dye", "flow", "سائل", "محاكاة", "تدفق", "الوان", "تفاعلي"),
            isDark = true, fontChoice = FormFontChoice.CAIRO, effect = ThemeEffectType.WEBGL,
            layoutPreset = FormLayoutPreset.LAYOUT_STANDARD, recipeId = SceneRecipeId.FLUID_VELOCITY_DYE,
            palette = ThemePaletteV3(
                canvas = "#091A28", canvasAlt = "#0E283D", surface = "#10283B", inputBg = "#0A1B29",
                text = "#EDF8FF", mutedText = "#B0D6EA", border = "#3B7792",
                primary = "#2AA7B8", secondary = "#7865D8", accent = "#D9F8F5",
                error = "#FDA4AF", success = "#6EE7B7"
            ),
            geometry = ThemeGeometryV3(16, 1.2f, 20, 180, 225, 4),
            material = ThemeMaterialV3("glass", 0.25f, 0f, "0 16px 36px rgba(0,0,0,0.42)"),
            motion = ThemeMotionV3("fluid", 240),
            fallback = ThemeFallbackV3("static-swirl", "يحترم وضع تقليل الحركة ويعرض دوامة لونية ثابتة دون استهلاك المعالج.")
        )
    )
}
