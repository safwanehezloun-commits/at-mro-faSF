package com.example.domain.model

/**
 * Single source of truth for all 30 FormStudio visual themes.
 * Used identically by:
 *   1. Design Studio visual gallery cards
 *   2. NativeInteractiveFormPreview (Android device preview)
 *   3. SharedWebRenderer (HTML/CSS/JS preview export & Apps Script Index.html)
 */
object ThemeCatalog {

    val allThemes: List<ThemePreset> = listOf(
        ThemePreset(
            id = ThemePresetId.TERMINAL_CLI, number = 1,
            nameAr = "الطرفية CLI", nameEn = "Terminal / CLI",
            bestForAr = "نماذج المطورين والتسجيل التقني",
            identityAr = "أسود عميق وأخضر طرفية وخط أحادي العرض",
            category = ThemeCategory.GRAPHIC,
            tokens = ThemeTokens(
                primaryHex = "#22C55E", secondaryHex = "#10B981", accentHex = "#4ADE80",
                backgroundHex = "#090D0B", backgroundAltHex = "#0F1713", surfaceHex = "#111A15",
                inputBgHex = "#070B09", textHex = "#DCFCE7", mutedTextHex = "#86EFAC",
                borderHex = "#1F4D32", errorHex = "#F87171", successHex = "#4ADE80",
                cornerRadiusDp = 6, borderWidthDp = 1.5f, fieldSpacingDp = 16, isDark = true,
                fontChoice = FormFontChoice.MONO, effect = ThemeEffectType.SCANLINE,
                shadowCss = "0 0 0 1px rgba(34,197,94,0.22)",
                patternCss = "repeating-linear-gradient(0deg, rgba(34,197,94,0.035) 0px, rgba(34,197,94,0.035) 1px, transparent 1px, transparent 4px)"
            )
        ),
        ThemePreset(
            id = ThemePresetId.MINIMALISM, number = 2,
            nameAr = "بسيط Minimal", nameEn = "Minimalism",
            bestForAr = "الاستبيانات الأكاديمية والرسمية",
            identityAr = "مساحات بيضاء نقية وحدود دقيقة",
            category = ThemeCategory.CLASSIC,
            tokens = ThemeTokens(
                primaryHex = "#0B4F6C", secondaryHex = "#0D9488", accentHex = "#0284C7",
                backgroundHex = "#F8FAFC", backgroundAltHex = "#F1F5F9", surfaceHex = "#FFFFFF",
                inputBgHex = "#FFFFFF", textHex = "#0F172A", mutedTextHex = "#475569",
                borderHex = "#CBD5E1", errorHex = "#DC2626", successHex = "#059669",
                cornerRadiusDp = 12, borderWidthDp = 1f, fieldSpacingDp = 16,
                fontChoice = FormFontChoice.IBM_PLEX, effect = ThemeEffectType.NONE,
                shadowCss = "0 1px 3px rgba(15,23,42,0.06)"
            )
        ),
        ThemePreset(
            id = ThemePresetId.GLASSMORPHISM, number = 3,
            nameAr = "زجاجي Glass", nameEn = "Glassmorphism",
            bestForAr = "الفعاليات والمنتجات الحديثة",
            identityAr = "ألواح شبه شفافة وتمويه خلفي أنيق",
            category = ThemeCategory.IMMERSIVE,
            tokens = ThemeTokens(
                primaryHex = "#0284C7", secondaryHex = "#0D9488", accentHex = "#38BDF8",
                backgroundHex = "#DCEEFB", backgroundAltHex = "#E0F2FE", surfaceHex = "#FFFFFF",
                inputBgHex = "#F8FCFF", textHex = "#0C2D48", mutedTextHex = "#335C7A",
                borderHex = "#BAE6FD", errorHex = "#DC2626", successHex = "#059669",
                cornerRadiusDp = 18, borderWidthDp = 1.5f, fieldSpacingDp = 18,
                fontChoice = FormFontChoice.CAIRO, effect = ThemeEffectType.CSS_BLUR,
                shadowCss = "0 10px 30px rgba(2,132,199,0.14)",
                patternCss = "radial-gradient(circle at 85% 10%, rgba(2,132,199,0.22), transparent 45%), radial-gradient(circle at 10% 85%, rgba(13,148,136,0.20), transparent 45%)",
                fallbackNoteAr = "يُعطَّل التمويه تلقائيًا عند عدم دعم المتصفح مع الحفاظ على وضوح البطاقات."
            )
        ),
        ThemePreset(
            id = ThemePresetId.NEUMORPHISM, number = 4,
            nameAr = "ناعم بارز Neu", nameEn = "Neumorphism",
            bestForAr = "نماذج قصيرة وتجارب هادئة",
            identityAr = "سطوح بارزة وظلال ناعمة متوازنة",
            category = ThemeCategory.CLASSIC,
            tokens = ThemeTokens(
                primaryHex = "#3B5BDB", secondaryHex = "#4C6EF5", accentHex = "#228BE6",
                backgroundHex = "#E8ECF2", backgroundAltHex = "#DFE5EE", surfaceHex = "#ECF0F5",
                inputBgHex = "#E3E8F0", textHex = "#1E293B", mutedTextHex = "#475569",
                borderHex = "#C4CEE0", errorHex = "#DC2626", successHex = "#059669",
                cornerRadiusDp = 20, borderWidthDp = 1f, fieldSpacingDp = 20,
                fontChoice = FormFontChoice.IBM_PLEX, effect = ThemeEffectType.SOFT_BEVEL,
                shadowCss = "8px 8px 18px #CBD3DF, -8px -8px 18px #FFFFFF"
            )
        ),
        ThemePreset(
            id = ThemePresetId.NEO_BRUTALISM, number = 5,
            nameAr = "بروتالي جريء", nameEn = "Neo-Brutalism",
            bestForAr = "نماذج إبداعية واستطلاعات شبابية",
            identityAr = "حدود سوداء سميكة وظلال صلبة وألوان جريئة",
            category = ThemeCategory.GRAPHIC,
            tokens = ThemeTokens(
                primaryHex = "#FF5C35", secondaryHex = "#FFD43B", accentHex = "#2563EB",
                backgroundHex = "#FFF6D6", backgroundAltHex = "#FEF08A", surfaceHex = "#FFFFFF",
                inputBgHex = "#FFFDF5", textHex = "#111111", mutedTextHex = "#2D2D2D",
                borderHex = "#111111", errorHex = "#B91C1C", successHex = "#047857",
                cornerRadiusDp = 6, borderWidthDp = 2.5f, fieldSpacingDp = 18,
                fontChoice = FormFontChoice.CAIRO, effect = ThemeEffectType.HARD_SHADOW,
                shadowCss = "5px 5px 0px #111111"
            )
        ),
        ThemePreset(
            id = ThemePresetId.CYBERPUNK, number = 6,
            nameAr = "سايبربانك", nameEn = "Cyberpunk",
            bestForAr = "الألعاب والفعاليات التقنية",
            identityAr = "خلفية ليلية ونيون سماوي ووردي بتباين عالٍ",
            category = ThemeCategory.IMMERSIVE,
            tokens = ThemeTokens(
                primaryHex = "#00E5FF", secondaryHex = "#FF2E93", accentHex = "#FACC15",
                backgroundHex = "#0B0F1F", backgroundAltHex = "#131933", surfaceHex = "#141A33",
                inputBgHex = "#0C1021", textHex = "#F1F5F9", mutedTextHex = "#A5B4FC",
                borderHex = "#00E5FF", errorHex = "#FF4D6D", successHex = "#2DD4BF",
                cornerRadiusDp = 6, borderWidthDp = 1.5f, fieldSpacingDp = 18, isDark = true,
                fontChoice = FormFontChoice.MONO, effect = ThemeEffectType.GRID_PATTERN,
                shadowCss = "0 0 18px rgba(0,229,255,0.20), 3px 3px 0px rgba(255,46,147,0.55)",
                patternCss = "linear-gradient(rgba(0,229,255,0.06) 1px, transparent 1px), linear-gradient(90deg, rgba(255,46,147,0.06) 1px, transparent 1px)"
            )
        ),
        ThemePreset(
            id = ThemePresetId.RETRO_PIXEL_ART, number = 7,
            nameAr = "بيكسل 8-bit", nameEn = "Retro / Pixel Art",
            bestForAr = "الألعاب والمجتمعات الشبابية",
            identityAr = "زوايا حادة ومربعات بكسل كلاسيكية",
            category = ThemeCategory.GRAPHIC,
            tokens = ThemeTokens(
                primaryHex = "#6D28D9", secondaryHex = "#EC4899", accentHex = "#10B981",
                backgroundHex = "#F5F0FF", backgroundAltHex = "#EDE9FE", surfaceHex = "#FFFFFF",
                inputBgHex = "#FAF8FF", textHex = "#1E1B4B", mutedTextHex = "#4C1D95",
                borderHex = "#1E1B4B", errorHex = "#DC2626", successHex = "#047857",
                cornerRadiusDp = 0, borderWidthDp = 2.5f, fieldSpacingDp = 16,
                fontChoice = FormFontChoice.MONO, effect = ThemeEffectType.HARD_SHADOW,
                shadowCss = "4px 4px 0px #1E1B4B",
                patternCss = "radial-gradient(rgba(109,40,217,0.12) 1.5px, transparent 1.5px)"
            )
        ),
        ThemePreset(
            id = ThemePresetId.CLAYMORPHISM, number = 8,
            nameAr = "صلصال ناعم", nameEn = "Claymorphism",
            bestForAr = "التعليم والنماذج الودية",
            identityAr = "بطاقات منفوخة بألوان باستيل دافئة",
            category = ThemeCategory.THREE_D,
            tokens = ThemeTokens(
                primaryHex = "#5B5BD6", secondaryHex = "#F59E0B", accentHex = "#EC4899",
                backgroundHex = "#F3F0FF", backgroundAltHex = "#E9E4FF", surfaceHex = "#FFFFFF",
                inputBgHex = "#F7F5FF", textHex = "#1E1B4B", mutedTextHex = "#52527A",
                borderHex = "#D8D2F8", errorHex = "#DC2626", successHex = "#059669",
                cornerRadiusDp = 26, borderWidthDp = 1.5f, fieldSpacingDp = 20,
                fontChoice = FormFontChoice.CAIRO, effect = ThemeEffectType.SOFT_BEVEL,
                shadowCss = "0 14px 28px rgba(91,91,214,0.14), inset 0 -4px 8px rgba(91,91,214,0.08)"
            )
        ),
        ThemePreset(
            id = ThemePresetId.BENTO_GRID, number = 9,
            nameAr = "شبكة Bento", nameEn = "Bento Grid",
            bestForAr = "التسجيل والملفات متعددة الأقسام",
            identityAr = "بطاقات منظمة بتقسيم شبكي مرن على الشاشات الواسعة",
            category = ThemeCategory.CLASSIC,
            tokens = ThemeTokens(
                primaryHex = "#0F766E", secondaryHex = "#0B4F6C", accentHex = "#14B8A6",
                backgroundHex = "#F1F5F9", backgroundAltHex = "#E2E8F0", surfaceHex = "#FFFFFF",
                inputBgHex = "#F8FAFC", textHex = "#0F172A", mutedTextHex = "#475569",
                borderHex = "#CBD5E1", errorHex = "#DC2626", successHex = "#059669",
                cornerRadiusDp = 20, borderWidthDp = 1f, fieldSpacingDp = 14,
                fontChoice = FormFontChoice.CAIRO, effect = ThemeEffectType.NONE,
                layoutPreset = FormLayoutPreset.BENTO_GRID,
                shadowCss = "0 4px 14px rgba(15,23,42,0.05)"
            )
        ),
        ThemePreset(
            id = ThemePresetId.EDITORIAL_MAGAZINE, number = 10,
            nameAr = "تحريري Magazine", nameEn = "Editorial / Magazine",
            bestForAr = "الاستبيانات ذات الوصف الطويل",
            identityAr = "عناوين بارزة وتسلسل طباعي تحريري فاخر",
            category = ThemeCategory.CLASSIC,
            tokens = ThemeTokens(
                primaryHex = "#1E3A5F", secondaryHex = "#9A3412", accentHex = "#B45309",
                backgroundHex = "#FAF8F5", backgroundAltHex = "#F3EFE9", surfaceHex = "#FFFFFF",
                inputBgHex = "#FCFBF9", textHex = "#1C1917", mutedTextHex = "#57534E",
                borderHex = "#D6CFC5", errorHex = "#B91C1C", successHex = "#047857",
                cornerRadiusDp = 4, borderWidthDp = 1f, fieldSpacingDp = 22,
                fontChoice = FormFontChoice.IBM_PLEX, effect = ThemeEffectType.NONE,
                layoutPreset = FormLayoutPreset.EDITORIAL_COLUMNS,
                shadowCss = "none"
            )
        ),
        ThemePreset(
            id = ThemePresetId.SWISS_STYLE, number = 11,
            nameAr = "سويسري Swiss", nameEn = "Swiss Style",
            bestForAr = "النماذج المهنية والمؤسسية",
            identityAr = "شبكة صارمة ومحاذاة دقيقة ولون أحمر واحد",
            category = ThemeCategory.CLASSIC,
            tokens = ThemeTokens(
                primaryHex = "#D90429", secondaryHex = "#111827", accentHex = "#EF233C",
                backgroundHex = "#FFFFFF", backgroundAltHex = "#F4F4F5", surfaceHex = "#FFFFFF",
                inputBgHex = "#FAFAFA", textHex = "#111111", mutedTextHex = "#4B5563",
                borderHex = "#111111", errorHex = "#B91C1C", successHex = "#047857",
                cornerRadiusDp = 0, borderWidthDp = 1.5f, fieldSpacingDp = 16,
                fontChoice = FormFontChoice.IBM_PLEX, effect = ThemeEffectType.NONE,
                shadowCss = "none"
            )
        ),
        ThemePreset(
            id = ThemePresetId.AURORA, number = 12,
            nameAr = "شفق Aurora", nameEn = "Aurora",
            bestForAr = "المنتجات والفعاليات العصرية",
            identityAr = "تدرجات شفق ناعمة خلف بطاقات واضحة",
            category = ThemeCategory.IMMERSIVE,
            tokens = ThemeTokens(
                primaryHex = "#0F766E", secondaryHex = "#4F46E5", accentHex = "#06B6D4",
                backgroundHex = "#0F172A", backgroundAltHex = "#1E293B", surfaceHex = "#FFFFFF",
                inputBgHex = "#F8FAFC", textHex = "#0F172A", mutedTextHex = "#475569",
                borderHex = "#CBD5E1", errorHex = "#DC2626", successHex = "#059669",
                cornerRadiusDp = 20, borderWidthDp = 1f, fieldSpacingDp = 18,
                fontChoice = FormFontChoice.CAIRO, effect = ThemeEffectType.GRADIENT,
                shadowCss = "0 18px 40px rgba(15,23,42,0.28)",
                patternCss = "linear-gradient(135deg, #0B4F6C 0%, #0F766E 50%, #4338CA 100%)"
            )
        ),
        ThemePreset(
            id = ThemePresetId.Y2K, number = 13,
            nameAr = "ألفينات Y2K", nameEn = "Y2K",
            bestForAr = "الفعاليات الشبابية والإبداعية",
            identityAr = "لمعان كروم وأزرق كهربائي وتباين واضح",
            category = ThemeCategory.GRAPHIC,
            tokens = ThemeTokens(
                primaryHex = "#2563EB", secondaryHex = "#EC4899", accentHex = "#06B6D4",
                backgroundHex = "#E2E8F0", backgroundAltHex = "#CBD5E1", surfaceHex = "#FFFFFF",
                inputBgHex = "#F8FAFC", textHex = "#0F172A", mutedTextHex = "#334155",
                borderHex = "#94A3B8", errorHex = "#DC2626", successHex = "#047857",
                cornerRadiusDp = 22, borderWidthDp = 1.5f, fieldSpacingDp = 16,
                fontChoice = FormFontChoice.CAIRO, effect = ThemeEffectType.GRADIENT,
                shadowCss = "0 10px 24px rgba(37,99,235,0.16)",
                patternCss = "linear-gradient(135deg, #E2E8F0 0%, #DBEAFE 50%, #FCE7F3 100%)"
            )
        ),
        ThemePreset(
            id = ThemePresetId.VAPORWAVE, number = 14,
            nameAr = "فيبورويف", nameEn = "Vaporwave",
            bestForAr = "الموسيقى والفنون",
            identityAr = "وردي وبنفسجي وسماوي بطبقة خلفية مهدئة",
            category = ThemeCategory.GRAPHIC,
            tokens = ThemeTokens(
                primaryHex = "#C026D3", secondaryHex = "#0891B2", accentHex = "#F43F5E",
                backgroundHex = "#2E1065", backgroundAltHex = "#4C1D95", surfaceHex = "#FFFFFF",
                inputBgHex = "#FAF5FF", textHex = "#1E1B4B", mutedTextHex = "#4C1D95",
                borderHex = "#DDD6FE", errorHex = "#DC2626", successHex = "#059669",
                cornerRadiusDp = 14, borderWidthDp = 1.5f, fieldSpacingDp = 18,
                fontChoice = FormFontChoice.CAIRO, effect = ThemeEffectType.GRADIENT,
                shadowCss = "0 12px 28px rgba(192,38,211,0.25)",
                patternCss = "linear-gradient(160deg, #F472B6 0%, #A855F7 48%, #06B6D4 100%)"
            )
        ),
        ThemePreset(
            id = ThemePresetId.MEMPHIS, number = 15,
            nameAr = "ممفيس مرح", nameEn = "Memphis",
            bestForAr = "استبيانات العلامات والأنشطة",
            identityAr = "ألوان متباينة ولمسات هندسية مرحة",
            category = ThemeCategory.GRAPHIC,
            tokens = ThemeTokens(
                primaryHex = "#0D9488", secondaryHex = "#F43F5E", accentHex = "#FACC15",
                backgroundHex = "#FFF7ED", backgroundAltHex = "#FFEDD5", surfaceHex = "#FFFFFF",
                inputBgHex = "#FFFFFF", textHex = "#18181B", mutedTextHex = "#3F3F46",
                borderHex = "#18181B", errorHex = "#BE123C", successHex = "#047857",
                cornerRadiusDp = 16, borderWidthDp = 2f, fieldSpacingDp = 18,
                fontChoice = FormFontChoice.CAIRO, effect = ThemeEffectType.HARD_SHADOW,
                shadowCss = "4px 4px 0px #0D9488",
                patternCss = "radial-gradient(circle, rgba(244,63,94,0.14) 2px, transparent 2px)"
            )
        ),
        ThemePreset(
            id = ThemePresetId.BLUEPRINT, number = 16,
            nameAr = "مخطط هندسي", nameEn = "Blueprint",
            bestForAr = "الاستمارات الهندسية والتقنية",
            identityAr = "أزرق مخطط وشبكة هندسية بيضاء دقيقة",
            category = ThemeCategory.GRAPHIC,
            tokens = ThemeTokens(
                primaryHex = "#E0F2FE", secondaryHex = "#38BDF8", accentHex = "#FACC15",
                backgroundHex = "#0C4A6E", backgroundAltHex = "#075985", surfaceHex = "#0F5E8C",
                inputBgHex = "#08334D", textHex = "#F0F9FF", mutedTextHex = "#BAE6FD",
                borderHex = "#7DD3FC", errorHex = "#FCA5A5", successHex = "#6EE7B7",
                cornerRadiusDp = 4, borderWidthDp = 1.2f, fieldSpacingDp = 16, isDark = true,
                fontChoice = FormFontChoice.MONO, effect = ThemeEffectType.GRID_PATTERN,
                shadowCss = "none",
                patternCss = "linear-gradient(rgba(224,242,254,0.11) 1px, transparent 1px), linear-gradient(90deg, rgba(224,242,254,0.11) 1px, transparent 1px)"
            )
        ),
        ThemePreset(
            id = ThemePresetId.CHALKBOARD, number = 17,
            nameAr = "سبورة Chalk", nameEn = "Chalkboard",
            bestForAr = "التعليم والمدارس",
            identityAr = "خلفية سبورة داكنة وألوان طباشير هادئة",
            category = ThemeCategory.GRAPHIC,
            tokens = ThemeTokens(
                primaryHex = "#FDE047", secondaryHex = "#86EFAC", accentHex = "#93C5FD",
                backgroundHex = "#1E3229", backgroundAltHex = "#243B30", surfaceHex = "#263F34",
                inputBgHex = "#1A2B23", textHex = "#F8FAFC", mutedTextHex = "#CBD5E1",
                borderHex = "#64748B", errorHex = "#FCA5A5", successHex = "#86EFAC",
                cornerRadiusDp = 12, borderWidthDp = 1.5f, fieldSpacingDp = 18, isDark = true,
                fontChoice = FormFontChoice.CAIRO, effect = ThemeEffectType.NONE,
                shadowCss = "0 4px 12px rgba(0,0,0,0.22)"
            )
        ),
        ThemePreset(
            id = ThemePresetId.HAND_DRAWN, number = 18,
            nameAr = "رسم يدوي", nameEn = "Hand-drawn",
            bestForAr = "الاستبيانات الشخصية والورش",
            identityAr = "ملمس ورق وحدود دافئة غير تقليدية",
            category = ThemeCategory.GRAPHIC,
            tokens = ThemeTokens(
                primaryHex = "#2F3E46", secondaryHex = "#E07A5F", accentHex = "#81B29A",
                backgroundHex = "#FBF7EF", backgroundAltHex = "#F4ECE0", surfaceHex = "#FFFDF9",
                inputBgHex = "#FFFFFF", textHex = "#26221E", mutedTextHex = "#5E564E",
                borderHex = "#3D405B", errorHex = "#B91C1C", successHex = "#2D6A4F",
                cornerRadiusDp = 14, borderWidthDp = 2f, fieldSpacingDp = 18,
                fontChoice = FormFontChoice.CAIRO, effect = ThemeEffectType.HARD_SHADOW,
                shadowCss = "3px 4px 0px #3D405B"
            )
        ),
        ThemePreset(
            id = ThemePresetId.SKEUOMORPHISM, number = 19,
            nameAr = "واقعي مادي", nameEn = "Skeuomorphism",
            bestForAr = "النماذج التراثية والخدمات",
            identityAr = "ملمس الورق الكلاسيكي وظلال مادية متزنة",
            category = ThemeCategory.CLASSIC,
            tokens = ThemeTokens(
                primaryHex = "#7C4A21", secondaryHex = "#9F6B3B", accentHex = "#0B4F6C",
                backgroundHex = "#EDE6DC", backgroundAltHex = "#E3D9CB", surfaceHex = "#FFFBF5",
                inputBgHex = "#FFFFFF", textHex = "#2B2118", mutedTextHex = "#5F4F40",
                borderHex = "#C2B29F", errorHex = "#B91C1C", successHex = "#166534",
                cornerRadiusDp = 10, borderWidthDp = 1.2f, fieldSpacingDp = 18,
                fontChoice = FormFontChoice.IBM_PLEX, effect = ThemeEffectType.SOFT_BEVEL,
                shadowCss = "inset 0 1px 0 #FFFFFF, 0 4px 10px rgba(43,33,24,0.16)"
            )
        ),
        ThemePreset(
            id = ThemePresetId.ART_DECO, number = 20,
            nameAr = "آرت ديكو", nameEn = "Art Deco",
            bestForAr = "الدعوات والخدمات الراقية",
            identityAr = "أسود فخم وخطوط هندسية ذهبية متناظرة",
            category = ThemeCategory.CLASSIC,
            tokens = ThemeTokens(
                primaryHex = "#D4AF37", secondaryHex = "#B8860B", accentHex = "#F3E5AB",
                backgroundHex = "#121212", backgroundAltHex = "#1B1B1B", surfaceHex = "#1A1A1A",
                inputBgHex = "#101010", textHex = "#F8F3E6", mutedTextHex = "#D1C4A5",
                borderHex = "#D4AF37", errorHex = "#F87171", successHex = "#4ADE80",
                cornerRadiusDp = 2, borderWidthDp = 1.5f, fieldSpacingDp = 20, isDark = true,
                fontChoice = FormFontChoice.IBM_PLEX, effect = ThemeEffectType.NONE,
                shadowCss = "0 0 0 1px rgba(212,175,55,0.35)"
            )
        ),
        ThemePreset(
            id = ThemePresetId.ISOMETRIC_3D, number = 21,
            nameAr = "أيزومتري 3D", nameEn = "Isometric 3D",
            bestForAr = "المنتجات التقنية والتعليم",
            identityAr = "عمق بصري بطبقات مائلة غير معيقة للحقول",
            category = ThemeCategory.THREE_D,
            tokens = ThemeTokens(
                primaryHex = "#2563EB", secondaryHex = "#0EA5E9", accentHex = "#F97316",
                backgroundHex = "#EFF6FF", backgroundAltHex = "#DBEAFE", surfaceHex = "#FFFFFF",
                inputBgHex = "#F8FBFF", textHex = "#0F172A", mutedTextHex = "#475569",
                borderHex = "#93C5FD", errorHex = "#DC2626", successHex = "#059669",
                cornerRadiusDp = 14, borderWidthDp = 1.5f, fieldSpacingDp = 18,
                fontChoice = FormFontChoice.CAIRO, effect = ThemeEffectType.HARD_SHADOW,
                shadowCss = "6px 6px 0px #BFDBFE, 12px 12px 0px rgba(37,99,235,0.12)",
                patternCss = "linear-gradient(30deg, rgba(37,99,235,0.05) 12%, transparent 12.5%, transparent 87%, rgba(37,99,235,0.05) 87.5%), linear-gradient(150deg, rgba(37,99,235,0.05) 12%, transparent 12.5%, transparent 87%, rgba(37,99,235,0.05) 87.5%)"
            )
        ),
        ThemePreset(
            id = ThemePresetId.LOW_POLY, number = 22,
            nameAr = "مضلعات Low Poly", nameEn = "Low Poly",
            bestForAr = "المشاريع التقنية والإبداعية",
            identityAr = "أوجه هندسية وتدرجات لونية مقطعة",
            category = ThemeCategory.THREE_D,
            tokens = ThemeTokens(
                primaryHex = "#0E7490", secondaryHex = "#6366F1", accentHex = "#14B8A6",
                backgroundHex = "#ECFEFF", backgroundAltHex = "#E0E7FF", surfaceHex = "#FFFFFF",
                inputBgHex = "#F8FAFC", textHex = "#0F172A", mutedTextHex = "#334155",
                borderHex = "#A5F3FC", errorHex = "#DC2626", successHex = "#059669",
                cornerRadiusDp = 8, borderWidthDp = 1.2f, fieldSpacingDp = 18,
                fontChoice = FormFontChoice.CAIRO, effect = ThemeEffectType.GRADIENT,
                shadowCss = "0 10px 24px rgba(14,116,144,0.14)",
                patternCss = "conic-gradient(from 120deg at 80% 20%, rgba(14,116,144,0.14), rgba(99,102,241,0.12), transparent 55%)"
            )
        ),
        ThemePreset(
            id = ThemePresetId.CLAY_3D, number = 23,
            nameAr = "صلصال 3D", nameEn = "Clay 3D",
            bestForAr = "التعليم والمنتجات الودية",
            identityAr = "إضاءة ناعمة وزوايا مستديرة بظلال حجمية",
            category = ThemeCategory.THREE_D,
            tokens = ThemeTokens(
                primaryHex = "#0D9488", secondaryHex = "#F472B6", accentHex = "#FBBF24",
                backgroundHex = "#ECFDF5", backgroundAltHex = "#FDF2F8", surfaceHex = "#FFFFFF",
                inputBgHex = "#F0FDFA", textHex = "#134E4A", mutedTextHex = "#3F6212",
                borderHex = "#99F6E4", errorHex = "#DC2626", successHex = "#047857",
                cornerRadiusDp = 28, borderWidthDp = 1.5f, fieldSpacingDp = 20,
                fontChoice = FormFontChoice.CAIRO, effect = ThemeEffectType.SOFT_BEVEL,
                shadowCss = "0 16px 32px rgba(13,148,136,0.16), inset 0 -5px 10px rgba(13,148,136,0.10)"
            )
        ),
        ThemePreset(
            id = ThemePresetId.GLASS_3D, number = 24,
            nameAr = "زجاج 3D", nameEn = "3D Glass",
            bestForAr = "نماذج المنتجات الحديثة",
            identityAr = "لمعات وانعكاسات زجاجية بحواف مضيئة",
            category = ThemeCategory.THREE_D,
            tokens = ThemeTokens(
                primaryHex = "#0EA5E9", secondaryHex = "#8B5CF6", accentHex = "#38BDF8",
                backgroundHex = "#0F172A", backgroundAltHex = "#1E1B4B", surfaceHex = "#1E293B",
                inputBgHex = "#0F172A", textHex = "#F8FAFC", mutedTextHex = "#CBD5E1",
                borderHex = "#60A5FA", errorHex = "#FCA5A5", successHex = "#6EE7B7",
                cornerRadiusDp = 20, borderWidthDp = 1.5f, fieldSpacingDp = 18, isDark = true,
                fontChoice = FormFontChoice.CAIRO, effect = ThemeEffectType.CSS_BLUR,
                shadowCss = "0 18px 40px rgba(14,165,233,0.22), inset 0 1px 0 rgba(255,255,255,0.24)",
                patternCss = "radial-gradient(circle at 20% 20%, rgba(56,189,248,0.26), transparent 45%), radial-gradient(circle at 80% 80%, rgba(139,92,246,0.26), transparent 45%)",
                fallbackNoteAr = "يستخدم نسخة CSS ثابتة عند عدم توفر التمويه أو تسريع الرسومات."
            )
        ),
        ThemePreset(
            id = ThemePresetId.LIQUID_METAL, number = 25,
            nameAr = "معدن سائل", nameEn = "Liquid Metal",
            bestForAr = "الفعاليات الفاخرة والتقنية",
            identityAr = "أسطح معدنية لامعة بتدرجات فضية هادئة",
            category = ThemeCategory.IMMERSIVE,
            tokens = ThemeTokens(
                primaryHex = "#334155", secondaryHex = "#94A3B8", accentHex = "#0EA5E9",
                backgroundHex = "#E2E8F0", backgroundAltHex = "#CBD5E1", surfaceHex = "#F8FAFC",
                inputBgHex = "#FFFFFF", textHex = "#0F172A", mutedTextHex = "#334155",
                borderHex = "#94A3B8", errorHex = "#DC2626", successHex = "#047857",
                cornerRadiusDp = 18, borderWidthDp = 1.5f, fieldSpacingDp = 18,
                fontChoice = FormFontChoice.CAIRO, effect = ThemeEffectType.GRADIENT,
                shadowCss = "0 12px 28px rgba(15,23,42,0.16), inset 0 2px 4px rgba(255,255,255,0.85)",
                patternCss = "linear-gradient(135deg, #CBD5E1 0%, #F8FAFC 45%, #94A3B8 100%)"
            )
        ),
        ThemePreset(
            id = ThemePresetId.HOLOGRAPHIC, number = 26,
            nameAr = "هولوغرافي", nameEn = "Holographic",
            bestForAr = "التسجيل والمنتجات الرقمية",
            identityAr = "ألوان طيفية متغيرة ولمعة هولوغرافية ناعمة",
            category = ThemeCategory.IMMERSIVE,
            tokens = ThemeTokens(
                primaryHex = "#7C3AED", secondaryHex = "#06B6D4", accentHex = "#EC4899",
                backgroundHex = "#F5F3FF", backgroundAltHex = "#ECFEFF", surfaceHex = "#FFFFFF",
                inputBgHex = "#FFFFFF", textHex = "#1E1B4B", mutedTextHex = "#4C1D95",
                borderHex = "#C4B5FD", errorHex = "#DC2626", successHex = "#059669",
                cornerRadiusDp = 18, borderWidthDp = 1.5f, fieldSpacingDp = 18,
                fontChoice = FormFontChoice.CAIRO, effect = ThemeEffectType.GRADIENT,
                shadowCss = "0 12px 30px rgba(124,58,237,0.16)",
                patternCss = "linear-gradient(120deg, #E0E7FF 0%, #FCE7F3 35%, #CFFAFE 70%, #EDE9FE 100%)"
            )
        ),
        ThemePreset(
            id = ThemePresetId.VOXEL, number = 27,
            nameAr = "فوكسل مكعبات", nameEn = "Voxel",
            bestForAr = "الألعاب والمجتمعات",
            identityAr = "مكعبات Pixel ثلاثية الأبعاد بترتيب عمودي واضح",
            category = ThemeCategory.THREE_D,
            tokens = ThemeTokens(
                primaryHex = "#16A34A", secondaryHex = "#2563EB", accentHex = "#EA580C",
                backgroundHex = "#ECFCCB", backgroundAltHex = "#D9F99D", surfaceHex = "#FFFFFF",
                inputBgHex = "#F7FEE7", textHex = "#1A2E05", mutedTextHex = "#3F6212",
                borderHex = "#365314", errorHex = "#DC2626", successHex = "#15803D",
                cornerRadiusDp = 4, borderWidthDp = 2f, fieldSpacingDp = 16,
                fontChoice = FormFontChoice.MONO, effect = ThemeEffectType.HARD_SHADOW,
                shadowCss = "5px 5px 0px #365314",
                patternCss = "linear-gradient(rgba(54,83,20,0.08) 1px, transparent 1px), linear-gradient(90deg, rgba(54,83,20,0.08) 1px, transparent 1px)"
            )
        ),
        ThemePreset(
            id = ThemePresetId.PARALLAX_DEPTH, number = 28,
            nameAr = "عمق Parallax", nameEn = "Parallax Depth",
            bestForAr = "صفحات النماذج التفاعلية القصيرة",
            identityAr = "طبقات خلفية متدرجة تحترم تقليل الحركة",
            category = ThemeCategory.IMMERSIVE,
            tokens = ThemeTokens(
                primaryHex = "#0B4F6C", secondaryHex = "#2563EB", accentHex = "#14B8A6",
                backgroundHex = "#0B192C", backgroundAltHex = "#13294B", surfaceHex = "#FFFFFF",
                inputBgHex = "#F8FAFC", textHex = "#0F172A", mutedTextHex = "#475569",
                borderHex = "#CBD5E1", errorHex = "#DC2626", successHex = "#059669",
                cornerRadiusDp = 18, borderWidthDp = 1f, fieldSpacingDp = 18,
                fontChoice = FormFontChoice.CAIRO, effect = ThemeEffectType.PARALLAX,
                shadowCss = "0 18px 42px rgba(11,25,44,0.34)",
                patternCss = "radial-gradient(circle at 15% 20%, rgba(20,184,166,0.28), transparent 40%), radial-gradient(circle at 85% 75%, rgba(37,99,235,0.28), transparent 42%)",
                fallbackNoteAr = "يُوقف تأثير الحركة تلقائيًا عند تفعيل تقليل الحركة (Reduced Motion)."
            )
        ),
        ThemePreset(
            id = ThemePresetId.IMMERSIVE_WEBGL, number = 29,
            nameAr = "تفاعلي غامر", nameEn = "Immersive WebGL",
            bestForAr = "العروض التجريبية والفعاليات الخاصة",
            identityAr = "خلفية طيفية غامرة مع fallback CSS مستقر تمامًا",
            category = ThemeCategory.IMMERSIVE,
            tokens = ThemeTokens(
                primaryHex = "#38BDF8", secondaryHex = "#A855F7", accentHex = "#2DD4BF",
                backgroundHex = "#050816", backgroundAltHex = "#0F172A", surfaceHex = "#0F172A",
                inputBgHex = "#090E1E", textHex = "#F1F5F9", mutedTextHex = "#94A3B8",
                borderHex = "#334155", errorHex = "#FB7185", successHex = "#34D399",
                cornerRadiusDp = 20, borderWidthDp = 1.2f, fieldSpacingDp = 18, isDark = true,
                fontChoice = FormFontChoice.CAIRO, effect = ThemeEffectType.WEBGL,
                shadowCss = "0 20px 50px rgba(56,189,248,0.18)",
                patternCss = "radial-gradient(circle at 30% 15%, rgba(56,189,248,0.24), transparent 45%), radial-gradient(circle at 75% 85%, rgba(168,85,247,0.24), transparent 45%)",
                fallbackNoteAr = "يعمل بنسخة CSS ثابتة وآمنة على الهاتف أو عند غياب WebGL دون تعطيل النموذج."
            )
        ),
        ThemePreset(
            id = ThemePresetId.INFLATED_3D, number = 30,
            nameAr = "منتفخ 3D", nameEn = "Inflated 3D",
            bestForAr = "الأنشطة والفعاليات والتسجيل",
            identityAr = "حواف ناعمة منتفخة وألوان حيوية عالية الوضوح",
            category = ThemeCategory.THREE_D,
            tokens = ThemeTokens(
                primaryHex = "#EA580C", secondaryHex = "#FACC15", accentHex = "#EC4899",
                backgroundHex = "#FFF7ED", backgroundAltHex = "#FEF9C3", surfaceHex = "#FFFFFF",
                inputBgHex = "#FFFBF5", textHex = "#431407", mutedTextHex = "#7C2D12",
                borderHex = "#FDBA74", errorHex = "#B91C1C", successHex = "#15803D",
                cornerRadiusDp = 28, borderWidthDp = 2f, fieldSpacingDp = 20,
                fontChoice = FormFontChoice.CAIRO, effect = ThemeEffectType.SOFT_BEVEL,
                shadowCss = "0 14px 26px rgba(234,88,12,0.18), inset 0 -5px 8px rgba(234,88,12,0.10)"
            )
        )
    )

    private val byId: Map<ThemePresetId, ThemePreset> = allThemes.associateBy { it.id }

    fun get(id: ThemePresetId): ThemePreset = byId[id] ?: allThemes.first { it.id == ThemePresetId.MINIMALISM }

    fun byCategory(category: ThemeCategory): List<ThemePreset> = allThemes.filter { it.category == category }

    fun search(query: String): List<ThemePreset> {
        val q = query.trim()
        if (q.isEmpty()) return allThemes
        return allThemes.filter {
            it.nameAr.contains(q, ignoreCase = true) ||
                it.nameEn.contains(q, ignoreCase = true) ||
                it.bestForAr.contains(q, ignoreCase = true) ||
                it.category.labelAr.contains(q, ignoreCase = true)
        }
    }
}
