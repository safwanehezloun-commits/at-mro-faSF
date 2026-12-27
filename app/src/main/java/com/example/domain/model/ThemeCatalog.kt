package com.example.domain.model

/**
 * Single authoritative catalog for all 50 FormStudio visual themes (ThemeManifest v3, Engine v3.0.0).
 * Used identically by:
 *   1. Design Studio visual gallery (50 distinct ThemeSceneArtwork previews)
 *   2. Theme Comparison side-by-side dialog
 *   3. NativeInteractiveFormPreview (safe Android device preview)
 *   4. FormHtmlRenderer v3.0.0 (local HTML export, sandboxed WebView, & Apps Script Index.html)
 */
object ThemeCatalog {

    val allManifests: List<ThemeManifestV3> =
        ThemeCatalogClassicGraphic.manifests + ThemeCatalog3DImmersive.manifests

    val allThemes: List<ThemePreset> = allManifests.map { it.toPreset() }

    private val byId: Map<ThemePresetId, ThemePreset> = allThemes.associateBy { it.id }
    private val manifestById: Map<ThemePresetId, ThemeManifestV3> = allManifests.associateBy { it.id }

    fun get(id: ThemePresetId): ThemePreset = byId[id] ?: allThemes.first { it.id == ThemePresetId.MINIMALISM }

    fun manifest(id: ThemePresetId): ThemeManifestV3 = manifestById[id] ?: allManifests.first { it.id == ThemePresetId.MINIMALISM }

    fun byCategory(category: ThemeCategory): List<ThemePreset> =
        allThemes.filter { it.category == category }

    /**
     * Natural bilingual search matching Arabic/English names, slug, category, best-for,
     * signature identity, AND curated synonym tags (e.g. "شفاف", "لعبة", "مجسم", "رسمي").
     */
    fun search(query: String): List<ThemePreset> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return allThemes
        val tokens = q.split(' ').filter { it.isNotBlank() }
        return allThemes.filter { p ->
            val m = p.manifest
            val haystack = buildString {
                append(p.number).append(' ')
                append(p.nameAr).append(' ')
                append(p.nameEn).append(' ')
                append(m.slug).append(' ')
                append(p.bestForAr).append(' ')
                append(p.identityAr).append(' ')
                append(p.category.labelAr).append(' ')
                append(p.category.labelEn).append(' ')
                append(m.tags.joinToString(" "))
            }.lowercase()
            tokens.all { haystack.contains(it) }
        }
    }
}
