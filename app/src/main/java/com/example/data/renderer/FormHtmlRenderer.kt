package com.example.data.renderer

import com.example.domain.model.FormSchema
import com.example.domain.model.ThemeCatalog
import com.example.domain.model.ThemeManifestV3
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

/**
 * Single unified HTML/CSS/JS rendering engine for ALL targets:
 *   1. Local standalone HTML preview/export ([renderPreviewHtml])
 *   2. Sandboxed Android WebView parity preview
 *   3. Published Google Apps Script Web App ([buildAppsScriptIndexHtml])
 *
 * Engine v3.0.0 / ThemeManifest v3:
 *  - Embeds ALL 50 unique ThemeManifest v3 definitions using safe typed `recipeId` allowlist
 *  - Zero raw untrusted CSS/JS injection from catalog or user input
 *  - Distinct SVG/CSS/Canvas 2D interactive scenes via [SceneRecipesJs]
 *  - Strict RTL/LTR logical CSS properties, fieldset/legend, aria-describedby, focus rings
 *  - Separate `answersOther` (`otherText` decoupled from `selectedOptionIds`)
 *  - Real calendar date validation, upload queue with pre-submit removal, double-submit lock
 *  - Full `prefers-reduced-motion`, `visibilitychange` loop pause, and quality tier control
 */
object FormHtmlRenderer {

    const val ENGINE_VERSION = "3.0.0"
    const val MANIFEST_VERSION = ThemeManifestV3.MANIFEST_VERSION

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val schemaAdapter = moshi.adapter(FormSchema::class.java)

    fun renderPreviewHtml(schema: FormSchema, isPreviewMode: Boolean = true): String {
        val migratedSchema = schema.copy(theme = schema.theme.migrated())
        val rawJson = schemaAdapter.toJson(migratedSchema)
            .replace("</script", "<\\/script", ignoreCase = true)
            .replace("<!--", "<\\!--")
        return buildUnifiedHtml(
            pageTitle = migratedSchema.title,
            dir = migratedSchema.direction.htmlDir,
            lang = migratedSchema.locale.ifBlank { if (migratedSchema.direction.htmlDir == "rtl") "ar" else "en" },
            embeddedSchemaJson = rawJson,
            isPreviewMode = isPreviewMode,
            isAppsScript = false
        )
    }

    fun buildAppsScriptIndexHtml(): String {
        return buildUnifiedHtml(
            pageTitle = "FormStudio",
            dir = "rtl",
            lang = "ar",
            embeddedSchemaJson = null,
            isPreviewMode = false,
            isAppsScript = true
        )
    }

    internal fun buildThemeRegistryJson(): String {
        return buildString {
            append("{")
            ThemeCatalog.allManifests.forEachIndexed { idx, m ->
                if (idx > 0) append(",")
                val p = m.palette
                val g = m.geometry
                append("\"${m.id.name}\":{")
                append("\"mv\":${m.manifestVersion},")
                append("\"sl\":\"${m.slug}\",")
                append("\"p\":\"${p.primary}\",")
                append("\"s\":\"${p.secondary}\",")
                append("\"a\":\"${p.accent}\",")
                append("\"bg\":\"${p.canvas}\",")
                append("\"bg2\":\"${p.canvasAlt}\",")
                append("\"sf\":\"${p.surface}\",")
                append("\"in\":\"${p.inputBg}\",")
                append("\"tx\":\"${p.text}\",")
                append("\"ct\":\"${p.canvasText}\",")
                append("\"mu\":\"${p.mutedText}\",")
                append("\"bd\":\"${p.border}\",")
                append("\"er\":\"${p.error}\",")
                append("\"ok\":\"${p.success}\",")
                append("\"r\":${g.cornerRadiusPx},")
                append("\"bw\":${g.borderWidthPx},")
                append("\"sp\":${g.fieldSpacingPx},")
                append("\"hh\":${g.heroHeightMobilePx},")
                append("\"dk\":${m.isDark},")
                append("\"fn\":\"${m.fontChoice.name}\",")
                append("\"ef\":\"${m.effect.name}\",")
                append("\"ly\":\"${m.layoutPreset.name}\",")
                append("\"rc\":\"${m.recipeId.slug}\",")
                append("\"sh\":\"${escapeJsString(m.material.shadowCss)}\"")
                append("}")
            }
            append("}")
        }
    }

    private fun escapeJsString(s: String): String =
        s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", " ").replace("\r", "")

    private fun buildUnifiedHtml(
        pageTitle: String,
        dir: String,
        lang: String,
        embeddedSchemaJson: String?,
        isPreviewMode: Boolean,
        isAppsScript: Boolean
    ): String {
        val registryJson = buildThemeRegistryJson()
        val safeTitle = pageTitle.replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")
        val bootstrapJs = if (isAppsScript) {
            """
const FORM_ID = '<?= formId ?>';
google.script.run.withSuccessHandler(function(res){
  const app = document.getElementById('app');
  if (!res || !res.ok || !res.schema) {
    const errText = fsLocalizeErr(res, document.documentElement.dir !== 'rtl' ? false : true);
    app.innerHTML = '<div class="hero-card"><h3><bdi>' + esc(errText) + '</bdi></h3></div>';
    return;
  }
  renderFormStudio(app, res.schema, false, FORM_ID);
}).withFailureHandler(function(err){
  const msg = err && err.message ? err.message : 'تعذر الاتصال بالخادم.';
  document.getElementById('app').innerHTML = '<div class="hero-card"><h3><bdi>' + esc(msg) + '</bdi></h3></div>';
}).getPublishedForm(FORM_ID);
            """.trimIndent()
        } else {
            """
const EMBEDDED_SCHEMA = $embeddedSchemaJson;
renderFormStudio(document.getElementById('app'), EMBEDDED_SCHEMA, $isPreviewMode, EMBEDDED_SCHEMA.formId || 'preview');
            """.trimIndent()
        }

        return """
<!DOCTYPE html>
<html lang="$lang" dir="$dir" data-fs-engine="$ENGINE_VERSION" data-fs-manifest="$MANIFEST_VERSION">
<head>
<meta charset="UTF-8">
<meta name="viewport" content="width=device-width, initial-scale=1.0">
<title>$safeTitle</title>
<link rel="preconnect" href="https://fonts.googleapis.com">
<link rel="preconnect" href="https://fonts.gstatic.com" crossorigin>
<link rel="stylesheet" href="https://fonts.googleapis.com/css2?family=Cairo:wght@400;600;700&family=IBM+Plex+Sans+Arabic:wght@400;600;700&family=JetBrains+Mono:wght@400;600;700&display=swap">
<style>
  :root {
    --primary:#1F3D4F; --secondary:#335C73; --accent:#0E7490;
    --bg:#FAFAFA; --bg2:#F3F4F6; --surface:#FFFFFF; --input-bg:#FFFFFF;
    --text:#1F2937; --canvas-text:#1F2937; --muted:#4B5563; --border:#8D929C;
    --btn-fg:#FFFFFF; --error:#DC2626; --success:#05855E;
    --radius:12px; --bw:1px; --spacing:18px; --shadow:none;
  }
  * { box-sizing: border-box; margin: 0; padding: 0; }
  html, body { min-height: 100%; overflow-x: hidden; }
  body {
    font-family: 'IBM Plex Sans Arabic', 'Cairo', system-ui, -apple-system, 'Segoe UI', sans-serif;
    background: var(--bg); color: var(--canvas-text);
    line-height: 1.55; padding: 14px;
    transition: background-color .2s ease, color .2s ease;
  }
  .container { width: 100%; max-width: 720px; margin: 0 auto; padding-bottom: 48px; }
  .preview-banner {
    background: #FEF3C7; color: #78350F; border: 1px solid #F59E0B;
    border-radius: 10px; padding: 10px 14px; margin-bottom: 12px;
    font-size: 13px; font-weight: 600; text-align: center;
  }
  .fs-scene {
    position: relative; width: 100%; border-radius: var(--radius) var(--radius) 0 0;
    overflow: hidden; background: var(--bg2); margin-bottom: -2px;
    border: var(--bw) solid var(--border); border-bottom: none;
  }
  .fs-scene.compact { min-height: 92px !important; }
  .fs-svg, .fs-canvas { display: block; width: 100%; height: 100%; min-height: inherit; }
  .fs-canvas { touch-action: pan-y; }
  .fs-scene-ctrls { position: absolute; inset-block-end: 10px; inset-inline-end: 10px; display: flex; gap: 6px; z-index: 2; }
  .fs-mini-btn {
    border: 1px solid var(--border); background: rgba(15,23,42,0.82); color: #FFFFFF;
    padding: 6px 12px; border-radius: 999px; font-size: 12px; font-weight: 600;
    cursor: pointer; text-decoration: none; min-height: 36px; display: inline-flex; align-items: center;
  }
  .fs-chrome-bar { display: flex; align-items: center; gap: 6px; padding: 10px 14px; background: #0D1510; border: var(--bw) solid var(--border); border-bottom: none; border-radius: var(--radius) var(--radius) 0 0; }
  .fs-chrome-bar .dot { width: 10px; height: 10px; border-radius: 50%; }
  .fs-chrome-title { font-family: monospace; font-size: 12px; color: #A7F3D0; margin-inline-start: 8px; }
  .fs-pixel-bar { display: flex; justify-content: space-between; padding: 8px 12px; background: var(--primary); color: var(--btn-fg); font-family: monospace; font-weight: 700; font-size: 12px; border: var(--bw) solid var(--border); border-bottom: none; }
  .fs-brutal-ribbon { padding: 10px 14px; font-weight: 900; letter-spacing: 1px; background: var(--primary); color: #111; text-align: center; }
  .fs-y2k-strip { display: flex; gap: 8px; padding: 12px; justify-content: center; flex-wrap: wrap; background: linear-gradient(90deg, #CBD5E1, #F8FAFC, #CBD5E1); }
  .fs-pill { padding: 4px 12px; border-radius: 999px; border: 1px solid #94A3B8; background: linear-gradient(180deg, #FFF, #DCE4F0); color: #1E293B; font-size: 11px; font-weight: 700; }
  .fs-holo-band { min-height: 68px; background: linear-gradient(120deg, #F7DCEB, #D8DCF5, #F6A6C7, #C7F5F2); }
  .fs-polymer-band { min-height: 54px; background: linear-gradient(180deg, rgba(255,255,255,0.9), rgba(175,196,204,0.45)); }
  .fs-bento-mini { display: grid; grid-template-columns: 2fr 1fr 1fr; gap: 8px; padding: 12px; }
  .fs-bento-mini div { height: 42px; border-radius: 10px; border: 1px solid var(--border); }
  .fs-bento-mini .b1 { background: var(--primary); } .fs-bento-mini .b2 { background: var(--surface); } .fs-bento-mini .b3 { background: var(--secondary); opacity: 0.75; }
  .fs-swiss-head { display: flex; align-items: center; gap: 10px; padding: 14px 18px; font-weight: 900; font-size: 18px; color: var(--primary); }
  .fs-swiss-head .rule { flex: 1; height: 2px; background: var(--border); }
  .fs-mag-head { padding: 12px 18px; font-size: 11px; letter-spacing: 2px; font-weight: 700; color: var(--primary); }
  .fs-mag-head .rule { height: 1px; background: var(--border); margin-top: 8px; }
  .fs-chapters { display: flex; gap: 8px; justify-content: space-between; padding: 12px 16px; font-size: 12px; font-weight: 700; color: var(--accent); flex-wrap: wrap; }
  .fs-glass-orbs { position: relative; min-height: 80px; }
  .fs-glass-orbs .orb { position: absolute; border-radius: 50%; filter: blur(18px); opacity: 0.65; }
  .fs-glass-orbs .o1 { width: 110px; height: 110px; background: var(--primary); inset-inline-start: 10%; top: -20px; }
  .fs-glass-orbs .o2 { width: 90px; height: 90px; background: var(--accent); inset-inline-end: 14%; bottom: -25px; }
  .fs-clay-blobs { position: relative; min-height: 76px; }
  .fs-clay-blobs .cb { position: absolute; border-radius: 40% 60% 55% 45%; }
  .fs-clay-blobs .c1 { width: 90px; height: 60px; background: var(--accent); inset-inline-start: 14px; top: 10px; }
  .fs-clay-blobs .c2 { width: 70px; height: 50px; background: var(--secondary); opacity: 0.6; inset-inline-end: 18px; bottom: 8px; }
  .fs-parallax-stage { position: relative; min-height: 86px; background: linear-gradient(180deg, var(--bg), var(--bg2)); }
  .fs-parallax-stage .pl { position: absolute; border-radius: 999px; }
  .fs-parallax-stage .l1 { width: 120px; height: 120px; background: var(--accent); opacity: 0.35; inset-inline-start: 12%; top: -30px; }
  .fs-parallax-stage .l2 { width: 140px; height: 60px; background: var(--primary); opacity: 0.45; inset-inline-end: 10%; bottom: -16px; }
  .fs-parallax-stage .l3 { width: 60px; height: 60px; background: #FFF; opacity: 0.16; inset-inline-start: 48%; top: 14px; }

  .hero-card, .q-card, .section-card, .success-card {
    background: var(--surface); color: var(--text); border: var(--bw) solid var(--border);
    border-radius: var(--radius); padding: 20px; margin-bottom: var(--spacing);
    box-shadow: var(--shadow);
  }
  .has-scene .hero-card { border-radius: 0 0 var(--radius) var(--radius); }
  body.ef-CSS_BLUR .hero-card, body.ef-CSS_BLUR .q-card {
    background: rgba(255,255,255,0.92);
  }
  body.is-dark.ef-CSS_BLUR .hero-card, body.is-dark.ef-CSS_BLUR .q-card {
    background: rgba(16,44,69,0.92);
  }
  @supports (backdrop-filter: blur(12px)) {
    body.ef-CSS_BLUR .hero-card, body.ef-CSS_BLUR .q-card {
      backdrop-filter: blur(14px); -webkit-backdrop-filter: blur(14px);
    }
  }
  .hero-title-3d { text-shadow: 2px 2px 0 var(--secondary), 4px 4px 0 rgba(0,0,0,0.45); }
  .section-card { border-inline-start: 5px solid var(--primary); background: var(--surface); color: var(--text); }
  .questions-wrap.layout-BENTO_GRID { display: grid; grid-template-columns: 1fr; gap: var(--spacing); }
  @media (min-width: 680px) {
    .questions-wrap.layout-BENTO_GRID { grid-template-columns: 1fr 1fr; }
    .questions-wrap.layout-BENTO_GRID .span-full { grid-column: 1 / -1; }
    .questions-wrap.layout-BENTO_GRID .q-card, .questions-wrap.layout-BENTO_GRID .section-card { margin-bottom: 0; }
  }
  .questions-wrap.layout-EDITORIAL_COLUMNS .q-card { padding: 22px 26px; }
  .progress-wrap { height: 6px; background: var(--border); border-radius: 999px; overflow: hidden; margin-top: 14px; }
  .progress-bar { height: 100%; background: var(--primary); transition: width .25s ease; }
  fieldset.q-fs { border: none; padding: 0; margin: 0; min-width: 0; }
  .q-label, legend.q-label { display: block; font-weight: 700; font-size: 1.05em; margin-bottom: 6px; }
  .req { color: var(--error); margin-inline-start: 4px; }
  .q-desc { font-size: 0.88em; color: var(--muted); margin-bottom: 10px; }
  .warn-pill { background: #FEF3C7; color: #78350F; font-size: 12px; padding: 6px 10px; border-radius: 8px; margin-bottom: 10px; }
  input[type=text], input[type=email], input[type=url], input[type=number], input[type=date], input[type=time], input[type=datetime-local], textarea, select {
    width: 100%; min-height: 48px; padding: 12px 14px;
    border: var(--bw) solid var(--border); border-radius: calc(var(--radius) * 0.72);
    background: var(--input-bg); color: var(--text); font-size: 15px; font-family: inherit;
    outline: none; transition: border-color .15s ease, box-shadow .15s ease;
  }
  input:focus-visible, textarea:focus-visible, select:focus-visible, button:focus-visible {
    outline: 2px solid var(--primary); outline-offset: 2px;
  }
  textarea { min-height: 108px; resize: vertical; }
  .opt-row {
    display: flex; align-items: center; gap: 10px; min-height: 48px;
    padding: 8px 12px; margin-bottom: 6px; cursor: pointer;
    border: var(--bw) solid var(--border); border-radius: calc(var(--radius) * 0.65);
    background: var(--input-bg);
  }
  .opt-row input[type=radio], .opt-row input[type=checkbox] { width: 20px; height: 20px; accent-color: var(--primary); flex-shrink: 0; }
  .scale-row { display: flex; flex-wrap: wrap; gap: 6px; margin: 10px 0; }
  .scale-btn {
    flex: 1; min-width: 44px; min-height: 48px;
    border: var(--bw) solid var(--border); border-radius: calc(var(--radius) * 0.65);
    background: var(--input-bg); color: var(--text); font-weight: 700; cursor: pointer;
  }
  .scale-btn.selected { background: var(--primary); color: var(--btn-fg); border-color: var(--primary); }
  .scale-labels { display: flex; justify-content: space-between; font-size: 12px; color: var(--muted); }
  .file-box { border: 2px dashed var(--border); border-radius: calc(var(--radius) * 0.72); padding: 14px; background: var(--input-bg); color: var(--text); }
  .file-chip { display: flex; justify-content: space-between; align-items: center; padding: 6px 10px; margin-top: 6px; background: var(--input-bg); color: var(--text); border: 1px solid var(--border); border-radius: 8px; font-size: 12px; }
  .file-rm { border: none; background: transparent; color: var(--error); font-weight: 700; cursor: pointer; min-width: 32px; min-height: 32px; }
  .err-msg { color: var(--error); font-size: 13px; margin-top: 6px; font-weight: 600; display: none; }
  .actions { display: flex; gap: 10px; margin-top: 8px; }
  .btn {
    min-height: 50px; padding: 0 22px; border: none; border-radius: var(--radius);
    font-size: 15px; font-weight: 700; font-family: inherit; cursor: pointer;
  }
  .btn-primary { flex: 1; background: var(--primary); color: var(--btn-fg); box-shadow: var(--shadow); }
  .btn-primary:disabled { opacity: 0.55; cursor: not-allowed; }
  .btn-secondary { background: var(--surface); color: var(--text); border: var(--bw) solid var(--border); }
  .hidden-step { display: none !important; }
  .hp-field { position: absolute; inset-inline-start: -9999px; opacity: 0; pointer-events: none; }
  .engine-foot { text-align: center; font-size: 11px; color: var(--canvas-text); opacity: 0.85; margin-top: 18px; }
  @media (prefers-reduced-motion: reduce) {
    *, *::before, *::after { animation: none !important; transition: none !important; scroll-behavior: auto !important; }
  }
  body.reduced-motion *, body.reduced-motion *::before, body.reduced-motion *::after {
    animation: none !important; transition: none !important;
  }
  /* F28: Distinct structural CSS rules per theme recipe family */
  body.rc-terminal-console .q-card .q-label::before,
  body.rc-terminal-console legend.q-label::before {
    content: "$ "; color: var(--primary); font-family: 'JetBrains Mono', ui-monospace, monospace; font-weight: 700;
  }
  body.rc-terminal-console .btn-primary,
  body.rc-terminal-console .q-card,
  body.rc-terminal-console input { border-radius: 2px; }
  body.rc-terminal-console .btn-primary { font-family: 'JetBrains Mono', ui-monospace, monospace; letter-spacing: 0.5px; }

  body.rc-poster-brutal .q-card,
  body.rc-poster-brutal .hero-card,
  body.rc-poster-brutal .section-card { box-shadow: 5px 5px 0 #111111; border-width: 2.5px; border-color: #111111; }
  body.rc-poster-brutal .btn-primary { box-shadow: 4px 4px 0 #111111; border: 2.5px solid #111111; transition: transform .08s ease; }
  body.rc-poster-brutal .btn-primary:active { transform: translate(2px, 2px); box-shadow: 2px 2px 0 #111111; }

  body.rc-cyber-hud .q-card,
  body.rc-cyber-hud .btn-primary {
    clip-path: polygon(0 12px, 12px 0, 100% 0, 100% calc(100% - 12px), calc(100% - 12px) 100%, 0 100%);
  }
  body.rc-cyber-hud input:focus-visible,
  body.rc-cyber-hud textarea:focus-visible,
  body.rc-cyber-hud select:focus-visible {
    box-shadow: 0 0 0 2px var(--accent), 0 0 10px rgba(53,232,255,0.45);
  }

  body.rc-magazine-spread input[type=text],
  body.rc-magazine-spread input[type=email],
  body.rc-magazine-spread input[type=url],
  body.rc-magazine-spread input[type=number],
  body.rc-magazine-spread select {
    border-width: 0 0 2px 0; border-radius: 0; background: transparent; padding-inline: 2px;
  }
  body.rc-magazine-spread .q-card { border-inline: none; border-radius: 0; box-shadow: none; }

  body.rc-swiss-rule-grid .q-card,
  body.rc-swiss-rule-grid .hero-card,
  body.rc-swiss-rule-grid .btn-primary,
  body.rc-swiss-rule-grid input { border-radius: 0; box-shadow: none; }
  body.rc-swiss-rule-grid .q-card { border-width: 1px; border-inline-start: 3px solid var(--primary); }

  body.rc-soft-neumorphic input[type=text],
  body.rc-soft-neumorphic input[type=email],
  body.rc-soft-neumorphic input[type=url],
  body.rc-soft-neumorphic input[type=number],
  body.rc-soft-neumorphic textarea,
  body.rc-soft-neumorphic select {
    box-shadow: inset 3px 3px 6px rgba(174,186,198,0.55), inset -3px -3px 6px rgba(255,255,255,0.85);
    border-color: rgba(148,163,184,0.35);
  }

  body.rc-pixel-window .q-card,
  body.rc-pixel-window .btn-primary,
  body.rc-retro-ps1-dither .q-card,
  body.rc-retro-ps1-dither .btn-primary {
    border-radius: 0; box-shadow: 4px 4px 0 var(--border);
  }

  body.rc-architect-blueprint {
    background-image:
      linear-gradient(rgba(255,255,255,0.09) 1px, transparent 1px),
      linear-gradient(90deg, rgba(255,255,255,0.09) 1px, transparent 1px);
    background-size: 24px 24px;
  }
  body.rc-architect-blueprint .q-card { border-style: dashed; border-width: 1.5px; }

  body.rc-paper-cut-layers .q-card,
  body.rc-origami-fold .q-card { box-shadow: 0 3px 0 rgba(15,23,42,0.10), 0 8px 18px rgba(15,23,42,0.12); }
  body.rc-origami-fold .hero-card { position: relative; }
  body.rc-origami-fold .hero-card::after {
    content: ""; position: absolute; inset-block-start: 0; inset-inline-end: 0;
    border-style: solid; border-width: 0 22px 22px 0;
    border-color: transparent var(--bg2) transparent transparent;
  }

  body.rc-slate-chalkboard input[type=text],
  body.rc-slate-chalkboard textarea,
  body.rc-sketch-notebook input[type=text],
  body.rc-sketch-notebook textarea {
    border-width: 0 0 2px 0; border-style: dashed; border-radius: 0; background: transparent;
  }
</style>
</head>
<body>
<div class="container" id="app"><div class="hero-card">جاري تحميل النموذج...</div></div>
<script>
const FS_ENGINE_VERSION = '$ENGINE_VERSION';
const FS_MANIFEST_VERSION = $MANIFEST_VERSION;
const FS_THEMES = $registryJson;
let CURRENT_SUB_ID = 'sub_' + Date.now() + '_' + Math.random().toString(36).slice(2, 10);
let FORM_LOADED_AT = Date.now();
let SUBMITTING = false;
const PENDING_FILES = {};
const UPLOADED_CACHE = {};
function fileFingerprint(qid, f){ return qid + '|' + (f.name||'') + '|' + Number(f.size||0) + '|' + Number(f.lastModified||0); }

function esc(s){ const d=document.createElement('div'); d.textContent=s==null?'':String(s); return d.innerHTML; }
function fsLocalizeErr(res, isRtl){
  if (!res) return isRtl ? 'تعذر الاتصال بالخادم.' : 'Server connection failed.';
  if (!isRtl) return res.error || res.message || 'Request failed.';
  const map = {
    FORBIDDEN: 'غير مصرح بتنفيذ هذا الإجراء.',
    FORM_NOT_FOUND: 'النموذج غير موجود.',
    FORM_PAUSED: 'هذا النموذج متوقف مؤقتًا ولا يستقبل ردودًا.',
    SCHEMA_MISSING: 'ملف تعريف النموذج مفقود.',
    INVALID_UPLOAD_IDS: 'معرفات الرفع غير مكتملة.',
    INVALID_QUESTION: 'حقل رفع الملفات غير موجود في النموذج.',
    DOUBLE_EXTENSION_BLOCKED: 'اسم الملف يحتوي على امتداد مزدوج محظور لأسباب أمنية.',
    DISALLOWED_EXTENSION: 'نوع الملف غير مسموح به.',
    FILE_TOO_LARGE: 'حجم الملف يتجاوز الحد المسموح.',
    EMPTY_FILE: 'لا يمكن رفع ملف فارغ (0 بايت).',
    MIME_MISMATCH: 'محتوى الملف لا يطابق الامتداد المعلن.',
    RATE_LIMITED: 'تم تجاوز حد الطلبات مؤقتًا، أعد المحاولة خلال دقيقة.',
    MAX_FILES_EXCEEDED: 'تم تجاوز الحد الأقصى لعدد الملفات.',
    SUBMISSION_QUOTA_EXCEEDED: 'تجاوز إجمالي حجم الملفات في هذا الإرسال الحد الآمن (25 MB).',
    UPLOAD_DRIVE_FAILED: 'فشل حفظ الملف في Drive وتم تحرير الحصة.',
    INVALID_TOKEN: 'رمز المرفق غير صالح أو منتهي الصلاحية.',
    SPAM_REJECTED: 'تم رفض الطلب.',
    PAYLOAD_TOO_LARGE: 'حجم الإرسال يتجاوز الحد المسموح (100 KB).',
    INVALID_REQUEST: 'بيانات الإرسال غير صالحة.',
    VALIDATION_FAILED: 'يرجى التحقق من صحة الإجابات المدخلة.',
    QUOTA_EXCEEDED: 'تم الوصول مؤقتًا لحصة Google Apps Script اليومية. يرجى المحاولة لاحقًا.'
  };
  if (res.code && map[res.code]) {
    return (res.code === 'VALIDATION_FAILED' && res.error) ? (map[res.code] + ' (' + res.error + ')') : map[res.code];
  }
  return res.error || res.message || 'حدث خطأ أثناء تنفيذ الطلب.';
}
function safeHex(h, fb){ return /^#[0-9A-Fa-f]{6}$/.test(String(h||'').trim()) ? String(h).trim() : fb; }
function safeWidth(w){ return w==='NARROW'?'560px':(w==='WIDE'?'920px':'720px'); }
function fontCss(fn){
  if (fn==='CAIRO') return "'Cairo', system-ui, sans-serif";
  if (fn==='IBM_PLEX') return "'IBM Plex Sans Arabic', system-ui, sans-serif";
  if (fn==='MONO') return "'JetBrains Mono', ui-monospace, monospace";
  return "system-ui, -apple-system, sans-serif";
}
function lum(hex){
  const c = safeHex(hex,'#000000').slice(1);
  const ch = i => { const s = parseInt(c.substr(i,2),16)/255; return s<=0.03928 ? s/12.92 : Math.pow((s+0.055)/1.055,2.4); };
  return 0.2126*ch(0) + 0.7152*ch(2) + 0.0722*ch(4);
}
function btnFgFor(bgHex){
  const lb = lum(bgHex);
  const cw = 1.05 / (lb + 0.05), cd = (lb + 0.05) / 0.059;
  return cw >= cd ? '#FFFFFF' : '#0F172A';
}
function isValidCalendarDate(val, mode){
  const s = String(val||'').trim();
  if (!s) return true;
  if (mode === 'TIME') return /^([01]\d|2[0-3]):[0-5]\d/.test(s);
  const m = s.match(/^(\d{4})-(\d{2})-(\d{2})(?:T(\d{2}):(\d{2}))?/);
  if (!m) return false;
  const y=+m[1], mo=+m[2], d=+m[3];
  if (mo<1 || mo>12 || d<1 || d>31) return false;
  const dt = new Date(Date.UTC(y, mo-1, d));
  if (dt.getUTCFullYear()!==y || dt.getUTCMonth()!==mo-1 || dt.getUTCDate()!==d) return false;
  if (mode==='DATE_TIME' && m[4]!==undefined) return (+m[4]<=23 && +m[5]<=59);
  return true;
}

${SceneRecipesJs.javascript}

function migrateTheme(t){
  t = t || {};
  const legacyMap = { MINIMAL:'MINIMALISM', GLASS:'GLASSMORPHISM', GRADIENT:'AURORA', STEP_BY_STEP:'MINIMALISM', EDITORIAL:'EDITORIAL_MAGAZINE' };
  const presetId = (t.presetId && FS_THEMES[t.presetId]) ? t.presetId : (legacyMap[t.template] || 'MINIMALISM');
  const flowMode = t.flowMode || (t.template === 'STEP_BY_STEP' ? 'STEP_BY_STEP' : 'ALL_AT_ONCE');
  const base = FS_THEMES[presetId] || FS_THEMES.MINIMALISM;
  const custom = !!t.useCustomColors;
  return {
    presetId, flowMode,
    layoutPreset: t.layoutPreset || base.ly || 'LAYOUT_STANDARD',
    qualityTier: t.qualityTier || 'AUTO',
    p: safeHex(custom ? t.primaryColorHex : base.p, base.p),
    s: safeHex(custom ? t.secondaryColorHex : base.s, base.s),
    a: base.a, bg: safeHex(custom ? t.backgroundColorHex : base.bg, base.bg),
    bg2: base.bg2, sf: safeHex(custom ? t.surfaceColorHex : base.sf, base.sf),
    inBg: custom ? safeHex(t.surfaceColorHex, base.in) : base.in,
    tx: safeHex(custom ? t.textColorHex : base.tx, base.tx),
    ct: safeHex(custom ? btnFgFor(safeHex(t.backgroundColorHex, base.bg)) : base.ct, base.ct || base.tx),
    mu: base.mu, bd: safeHex(custom ? t.borderColorHex : base.bd, base.bd),
    er: safeHex(custom ? t.errorColorHex : base.er, base.er),
    ok: safeHex(custom ? t.successColorHex : base.ok, base.ok),
    r: Math.min(Math.max(Number(t.cornerRadiusDp ?? base.r), 0), 32),
    bw: Number(base.bw || 1), sp: Math.min(Math.max(Number(t.fieldSpacingDp ?? base.sp), 8), 36),
    hh: Number(base.hh || 130), dk: !!base.dk, fn: t.fontChoice || base.fn,
    ef: base.ef || 'NONE', rc: base.rc || 'silent-gallery', sh: base.sh || 'none',
    titleSize: Math.min(Math.max(Number(t.titleSizeSp || 26), 18), 44),
    bodySize: Math.min(Math.max(Number(t.bodySizeSp || 15), 13), 20),
    pageWidth: t.pageWidth || 'MEDIUM',
    reducedMotion: !!t.reducedMotion || t.enableAnimations === false || window.matchMedia('(prefers-reduced-motion: reduce)').matches
  };
}

function renderFormStudio(app, s, isPreview, formId) {
  const isRtl = s.direction !== 'LTR';
  document.documentElement.dir = isRtl ? 'rtl' : 'ltr';
  document.documentElement.lang = s.locale || (isRtl ? 'ar' : 'en');
  document.title = s.title || 'FormStudio';

  const th = migrateTheme(s.theme);
  const isStep = th.flowMode === 'STEP_BY_STEP';
  const btnFg = btnFgFor(th.p);
  const root = document.documentElement.style;
  root.setProperty('--primary', th.p); root.setProperty('--secondary', th.s);
  root.setProperty('--accent', th.a); root.setProperty('--bg', th.bg);
  root.setProperty('--bg2', th.bg2); root.setProperty('--surface', th.sf);
  root.setProperty('--input-bg', th.inBg); root.setProperty('--text', th.tx);
  root.setProperty('--canvas-text', th.ct); root.setProperty('--btn-fg', btnFg);
  root.setProperty('--muted', th.mu); root.setProperty('--border', th.bd);
  root.setProperty('--error', th.er); root.setProperty('--success', th.ok);
  root.setProperty('--radius', th.r + 'px'); root.setProperty('--bw', th.bw + 'px');
  root.setProperty('--spacing', th.sp + 'px'); root.setProperty('--shadow', th.sh);

  document.body.className = 'ef-' + th.ef + ' rc-' + th.rc + (th.dk ? ' is-dark' : '') + (th.reducedMotion ? ' reduced-motion' : '');
  document.body.style.fontFamily = fontCss(th.fn);
  document.body.style.fontSize = th.bodySize + 'px';
  app.style.maxWidth = safeWidth(th.pageWidth);

  const sceneHtml = buildSceneStage(th, s.title, isRtl);
  const hasScene = sceneHtml.length > 0;
  let html = '';
  if (isPreview) {
    html += '<div class="preview-banner">' + (isRtl ? 'معاينة محلية (Engine v'+FS_ENGINE_VERSION+' • Manifest v'+FS_MANIFEST_VERSION+') — لا تُرسل بيانات حقيقية' : 'Local Preview (Engine v'+FS_ENGINE_VERSION+' • Manifest v'+FS_MANIFEST_VERSION+') — No data submitted') + '</div>';
  }
  html += '<div class="' + (hasScene ? 'has-scene' : '') + '">' + sceneHtml;
  const titleCls = th.rc === 'extruded-title-3d' ? ' class="hero-title-3d"' : '';
  html += '<div class="hero-card"><h1'+titleCls+' style="font-size:'+th.titleSize+'px;margin-bottom:8px">'+esc(s.title)+'</h1>';
  if (s.description) html += '<p style="color:var(--muted);white-space:pre-wrap">'+esc(s.description)+'</p>';
  if (isStep) html += '<div class="progress-wrap"><div class="progress-bar" id="pBar" style="width:10%"></div></div>';
  html += '</div></div>';
  html += '<form id="fsForm" novalidate><input type="text" name="_fs_hp" id="fsHp" class="hp-field" tabindex="-1" autocomplete="off">';
  html += '<div class="questions-wrap layout-' + (isStep ? 'LAYOUT_STANDARD' : esc(th.layoutPreset)) + '">';

  (s.questions || []).forEach(function(q, idx){
    const qid = esc(q.id), errId = 'err_' + qid;
    const wideSpan = (q.type==='PARAGRAPH' || q.type==='SECTION' || q.type==='FILE_UPLOAD' || q.type==='LINEAR_SCALE') ? ' span-full' : '';
    if (q.type === 'SECTION') {
      html += '<div class="section-card step-item span-full" data-qid="'+qid+'" data-type="SECTION" data-jump="'+esc(q.goToSectionId||'')+'"><div class="q-label">'+esc(q.title)+'</div>'+(q.description?'<div class="q-desc" style="margin-bottom:0">'+esc(q.description)+'</div>':'')+'</div>';
      return;
    }
    const isChoiceGroup = (q.type==='MULTIPLE_CHOICE' || q.type==='CHECKBOXES');
    html += '<div class="q-card step-item'+wideSpan+'" data-qid="'+qid+'" data-type="'+esc(q.type)+'" data-required="'+(q.required?'true':'false')+'" data-minc="'+Number((q.validation||{}).minChoices||0)+'" data-maxc="'+Number((q.validation||{}).maxChoices||0)+'" data-dtmode="'+esc(q.dateTimeMode||'DATE')+'">';
    if (isChoiceGroup) {
      html += '<fieldset class="q-fs" aria-describedby="'+errId+'"><legend class="q-label">'+(isStep?(idx+1)+'. ':'')+esc(q.title)+(q.required?'<span class="req">*</span>':'')+'</legend>';
    } else {
      html += '<label class="q-label" for="input_'+qid+'">'+(isStep?(idx+1)+'. ':'')+esc(q.title)+(q.required?'<span class="req">*</span>':'')+'</label>';
    }
    if (q.description) html += '<div class="q-desc">'+esc(q.description)+'</div>';
    if (isPreview && q.importWarning) html += '<div class="warn-pill">⚠ '+esc(q.importWarning)+'</div>';
    const v = q.validation || {};
    if (q.type === 'SHORT_ANSWER') {
      const it = v.textFormat==='EMAIL'?'email':(v.textFormat==='URL'?'url':'text');
      html += '<input id="input_'+qid+'" name="'+qid+'" type="'+it+'" aria-describedby="'+errId+'" data-format="'+esc(v.textFormat||'NONE')+'" '+(v.minLength?'minlength="'+v.minLength+'"':'')+' '+(v.maxLength?'maxlength="'+v.maxLength+'"':'')+' placeholder="'+esc(q.placeholder||(isRtl?'اكتب إجابتك...':'Your answer...'))+'">';
    } else if (q.type === 'PARAGRAPH') {
      html += '<textarea id="input_'+qid+'" name="'+qid+'" aria-describedby="'+errId+'" '+(v.maxLength?'maxlength="'+v.maxLength+'"':'')+' placeholder="'+esc(q.placeholder||'')+'"></textarea>';
    } else if (q.type === 'NUMBER') {
      html += '<input id="input_'+qid+'" name="'+qid+'" type="number" aria-describedby="'+errId+'" step="'+(v.allowDecimal===false?'1':'any')+'" data-min="'+(v.minNumber??'')+'" data-max="'+(v.maxNumber??'')+'" data-decimal="'+(v.allowDecimal===false?'false':'true')+'">';
    } else if (q.type === 'DATE_TIME') {
      const dt = q.dateTimeMode==='TIME'?'time':(q.dateTimeMode==='DATE_TIME'?'datetime-local':'date');
      html += '<input id="input_'+qid+'" name="'+qid+'" type="'+dt+'" aria-describedby="'+errId+'">';
    } else if (q.type === 'DROPDOWN') {
      html += '<select id="input_'+qid+'" name="'+qid+'" aria-describedby="'+errId+'"><option value="">'+(isRtl?'اختر...':'Choose...')+'</option>';
      (q.options||[]).forEach(function(o){ html += '<option value="'+esc(o.label)+'" data-jump="'+esc(o.goToSectionId||'')+'">'+esc(o.label)+'</option>'; });
      html += '</select>';
    } else if (q.type === 'MULTIPLE_CHOICE') {
      (q.options||[]).forEach(function(o,oi){ html += '<label class="opt-row"><input type="radio" name="'+qid+'" id="opt_'+qid+'_'+oi+'" value="'+esc(o.label)+'" data-jump="'+esc(o.goToSectionId||'')+'"><span>'+esc(o.label)+'</span></label>'; });
      if (q.allowOtherOption) html += '<label class="opt-row"><input type="radio" name="'+qid+'" value="__OTHER__"><span>'+(isRtl?'أخرى:':'Other:')+'</span><input type="text" id="other_'+qid+'" maxlength="200" placeholder="..."></label>';
      html += '</fieldset>';
    } else if (q.type === 'CHECKBOXES') {
      (q.options||[]).forEach(function(o,oi){ html += '<label class="opt-row"><input type="checkbox" name="'+qid+'" id="opt_'+qid+'_'+oi+'" value="'+esc(o.label)+'"><span>'+esc(o.label)+'</span></label>'; });
      if (q.allowOtherOption) html += '<label class="opt-row"><input type="checkbox" name="'+qid+'" value="__OTHER__"><span>'+(isRtl?'أخرى:':'Other:')+'</span><input type="text" id="other_'+qid+'" maxlength="200" placeholder="..."></label>';
      html += '</fieldset>';
    } else if (q.type === 'LINEAR_SCALE') {
      const mn = Number(q.scaleMin ?? 1), mx = Number(q.scaleMax ?? 5);
      html += '<input type="hidden" id="input_'+qid+'" name="'+qid+'" value=""><div class="scale-row">';
      for (let val=mn; val<=mx; val++) html += '<button type="button" class="scale-btn" data-qid="'+qid+'" data-val="'+val+'">'+val+'</button>';
      html += '</div><div class="scale-labels"><span>'+esc(q.scaleMinLabel||'')+'</span><span>'+esc(q.scaleMaxLabel||'')+'</span></div>';
    } else if (q.type === 'FILE_UPLOAD') {
      const p = q.filePolicy || {};
      const exts = (p.allowedExtensions||['PDF','DOCX','XLSX','PPTX','JPG','JPEG','PNG','TXT','CSV']).join(',');
      html += '<div class="file-box"><input type="file" id="input_'+qid+'" name="'+qid+'" data-qid="'+qid+'" data-maxfiles="'+(p.maxFiles||3)+'" data-maxmb="'+(p.maxFileSizeMb||10)+'" data-exts="'+esc(exts)+'" '+((p.maxFiles||3)>1?'multiple':'')+'>';
      html += '<div id="flist_'+qid+'"></div>';
      html += '<div id="fstat_'+qid+'" style="font-size:0.82em;color:var(--muted);margin-top:6px">'+(isRtl?'الحد الأقصى:':'Max:')+' '+(p.maxFiles||3)+' | '+(p.maxFileSizeMb||10)+' MB | '+esc(exts)+'</div></div>';
    }
    html += '<div class="err-msg" id="'+errId+'" role="alert"></div></div>';
  });

  html += '</div><div id="formErr" class="err-msg" role="alert" style="margin-bottom:10px"></div>';
  html += '<div class="actions">';
  if (isStep) html += '<button type="button" class="btn btn-secondary" id="prevBtn" style="display:none">'+(isRtl?'السابق':'Back')+'</button>';
  if (isStep) html += '<button type="button" class="btn btn-primary" id="nextBtn" style="color:'+btnFg+'">'+(isRtl?'التالي':'Next')+'</button>';
  html += '<button type="submit" class="btn btn-primary" id="submitBtn" style="color:'+btnFg+';'+(isStep?'display:none':'')+'">'+esc(s.submitButtonText||(isRtl?'إرسال الإجابة':'Submit'))+'</button>';
  html += '</div></form>';
  html += '<div class="success-card" id="okCard" style="border-top:5px solid var(--success);display:none;text-align:center"><h2 style="color:var(--success)">✓ '+esc(s.successMessage||(isRtl?'تم الإرسال بنجاح!':'Submitted!'))+'</h2><p id="rcpt" style="margin-top:8px;color:var(--muted)"></p><button type="button" class="btn btn-secondary" style="margin-top:16px" id="resetBtn">'+(isRtl?'إرسال رد آخر':'Submit another')+'</button></div>';
  if (isPreview) html += '<div class="engine-foot">FormStudio Engine v'+FS_ENGINE_VERSION+' • Manifest v'+FS_MANIFEST_VERSION+' • '+esc(th.sl)+'</div>';
  app.innerHTML = html;

  mountInteractiveScenes(app, th, th.reducedMotion, th.qualityTier);

  FORM_LOADED_AT = Date.now();
  // Manage queued files with pre-submit removal + releaseUpload for already uploaded files
  app.querySelectorAll('input[type=file]').forEach(fi => {
    const qid = fi.dataset.qid; PENDING_FILES[qid] = [];
    fi.addEventListener('change', ()=>{
      PENDING_FILES[qid] = Array.from(fi.files || []);
      renderFileList(qid, isRtl, formId, isPreview);
    });
  });

  const cards = Array.from(app.querySelectorAll('.step-item'));
  function getCardSelectedJump(card){
    if (!card) return '';
    const rJump = card.querySelector('input[type=radio]:checked')?.dataset?.jump || '';
    if (rJump) return rJump;
    const sel = card.querySelector('select');
    return sel?.selectedOptions?.[0]?.dataset?.jump || '';
  }
  function refreshBranchVisibility(){
    if (isStep) return;
    const reachable = computeReachableMap(s, currentDomAnswers(s));
    cards.forEach(c => {
      const isReachable = !!reachable[c.dataset.qid];
      c.classList.toggle('hidden-step', !isReachable);
    });
  }

  let step = 0;
  let VISITED_STEPS = [0];
  function currentActiveSectionJump(){
    for (let k = VISITED_STEPS.length - 1; k >= 0; k--) {
      const c = cards[VISITED_STEPS[k]];
      if (c && c.dataset.type === 'SECTION') return c.dataset.jump || '';
    }
    return '';
  }
  function isStepTerminalSubmit(){
    if (!cards.length) return true;
    const cj = getCardSelectedJump(cards[step]);
    if (cj === 'SUBMIT') return true;
    if (step >= cards.length - 1) return true;
    const nextCard = cards[step + 1];
    if (nextCard && nextCard.dataset.type === 'SECTION' && currentActiveSectionJump() === 'SUBMIT') return true;
    return false;
  }
  function showStep(){
    if (!isStep || !cards.length) return;
    cards.forEach((c,i)=>c.classList.toggle('hidden-step', i!==step));
    const atEnd = isStepTerminalSubmit();
    document.getElementById('prevBtn').style.display = VISITED_STEPS.length>1?'inline-block':'none';
    document.getElementById('nextBtn').style.display = !atEnd?'inline-block':'none';
    document.getElementById('submitBtn').style.display = atEnd?'inline-block':'none';
    document.getElementById('pBar').style.width = Math.round(((step+1)/cards.length)*100)+'%';
  }
  if (isStep) {
    showStep();
    app.querySelectorAll('input[type=radio], select').forEach(el => {
      el.addEventListener('change', () => showStep());
    });
    document.getElementById('prevBtn').addEventListener('click', ()=>{
      if (VISITED_STEPS.length > 1) {
        VISITED_STEPS.pop();
        step = VISITED_STEPS[VISITED_STEPS.length - 1];
        showStep();
      }
    });
    document.getElementById('nextBtn').addEventListener('click', ()=>{
      if (!validateCard(cards[step], isRtl)) return;
      let nextIdx = step + 1;
      const checkedJump = getCardSelectedJump(cards[step]);
      if (checkedJump === 'SUBMIT') {
        document.getElementById('submitBtn').click();
        return;
      }
      if (checkedJump) {
        const targetIdx = cards.findIndex(c => c.dataset.qid === checkedJump);
        if (targetIdx > step) nextIdx = targetIdx;
      } else if (nextIdx < cards.length && cards[nextIdx].dataset.type === 'SECTION') {
        const secExit = currentActiveSectionJump();
        if (secExit === 'SUBMIT') {
          document.getElementById('submitBtn').click();
          return;
        }
        if (secExit) {
          const secTarget = cards.findIndex(c => c.dataset.qid === secExit);
          if (secTarget > nextIdx) nextIdx = secTarget;
        }
      }
      if (nextIdx <= cards.length - 1) {
        step = nextIdx;
        if (VISITED_STEPS[VISITED_STEPS.length - 1] !== step) VISITED_STEPS.push(step);
        showStep();
      }
    });
  } else {
    refreshBranchVisibility();
    app.querySelectorAll('input[type=radio], select').forEach(el => {
      el.addEventListener('change', refreshBranchVisibility);
    });
  }

  const DRAFT_KEY = 'fs_draft_' + String(formId || s.formId || 'default');
  function clearDraft(){
    try { localStorage.removeItem(DRAFT_KEY); } catch(_){}
  }
  function saveDraft(){
    try {
      const payload = { answers: {}, other: {} };
      (s.questions || []).forEach(q => {
        if (!q || q.type === 'SECTION' || q.type === 'FILE_UPLOAD') return;
        if (q.type === 'MULTIPLE_CHOICE') {
          const r = app.querySelector('input[type=radio][name="'+q.id+'"]:checked');
          if (r) payload.answers[q.id] = r.value;
          const ot = document.getElementById('other_' + q.id);
          if (ot && ot.value) payload.other[q.id] = ot.value;
        } else if (q.type === 'CHECKBOXES') {
          const checked = Array.from(app.querySelectorAll('input[type=checkbox][name="'+q.id+'"]:checked')).map(c => c.value);
          if (checked.length) payload.answers[q.id] = checked;
          const ot = document.getElementById('other_' + q.id);
          if (ot && ot.value) payload.other[q.id] = ot.value;
        } else {
          const el = document.getElementById('input_' + q.id);
          if (el && el.value !== '') payload.answers[q.id] = el.value;
        }
      });
      localStorage.setItem(DRAFT_KEY, JSON.stringify(payload));
    } catch(_){}
  }
  function restoreDraft(){
    try {
      const raw = localStorage.getItem(DRAFT_KEY);
      if (!raw) return;
      const parsed = JSON.parse(raw);
      if (!parsed || typeof parsed !== 'object') return;
      const ans = parsed.answers || {};
      const oth = parsed.other || {};
      (s.questions || []).forEach(q => {
        if (!q || q.type === 'SECTION' || q.type === 'FILE_UPLOAD') return;
        if (q.type === 'MULTIPLE_CHOICE') {
          const val = ans[q.id];
          if (val !== undefined) {
            app.querySelectorAll('input[type=radio][name="'+q.id+'"]').forEach(r => { r.checked = (r.value === String(val)); });
          }
          if (oth[q.id] !== undefined) {
            const ot = document.getElementById('other_' + q.id);
            if (ot) ot.value = String(oth[q.id]);
          }
        } else if (q.type === 'CHECKBOXES') {
          const arr = Array.isArray(ans[q.id]) ? ans[q.id].map(String) : [];
          app.querySelectorAll('input[type=checkbox][name="'+q.id+'"]').forEach(c => { c.checked = arr.includes(c.value); });
          if (oth[q.id] !== undefined) {
            const ot = document.getElementById('other_' + q.id);
            if (ot) ot.value = String(oth[q.id]);
          }
        } else if (ans[q.id] !== undefined) {
          const el = document.getElementById('input_' + q.id);
          if (el) {
            el.value = String(ans[q.id]);
            if (q.type === 'LINEAR_SCALE') {
              app.querySelectorAll('.scale-btn[data-qid="'+q.id+'"]').forEach(x => {
                x.classList.toggle('selected', x.dataset.val === String(ans[q.id]));
              });
            }
          }
        }
      });
    } catch(_){}
  }

  restoreDraft();
  if (isStep) { showStep(); } else { refreshBranchVisibility(); }

  app.querySelectorAll('.scale-btn').forEach(b=>b.addEventListener('click',()=>{
    const qid = b.dataset.qid;
    app.querySelectorAll('.scale-btn[data-qid="'+qid+'"]').forEach(x=>x.classList.remove('selected'));
    b.classList.add('selected');
    document.getElementById('input_'+qid).value = b.dataset.val;
    saveDraft();
  }));
  const fsFormEl = document.getElementById('fsForm');
  fsFormEl.addEventListener('input', saveDraft);
  fsFormEl.addEventListener('change', saveDraft);

  document.getElementById('resetBtn')?.addEventListener('click', ()=>{
    document.getElementById('fsForm').reset();
    clearDraft();
    Object.keys(PENDING_FILES).forEach(k=>{ PENDING_FILES[k]=[]; const el=document.getElementById('flist_'+k); if(el) el.innerHTML=''; });
    Object.keys(UPLOADED_CACHE).forEach(k=>{ delete UPLOADED_CACHE[k]; });
    app.querySelectorAll('.scale-btn.selected').forEach(b=>b.classList.remove('selected'));
    app.querySelectorAll('.err-msg').forEach(el=>{el.style.display='none';el.textContent='';});
    CURRENT_SUB_ID = 'sub_' + Date.now() + '_' + Math.random().toString(36).slice(2, 10);
    FORM_LOADED_AT = Date.now();
    SUBMITTING = false;
    const sb = document.getElementById('submitBtn');
    sb.disabled = false; sb.textContent = s.submitButtonText || (isRtl?'إرسال الإجابة':'Submit');
    VISITED_STEPS = [0];
    step = 0; showStep(); refreshBranchVisibility();
    document.getElementById('okCard').style.display = 'none';
    document.getElementById('fsForm').style.display = 'block';
  });

  document.getElementById('fsForm').addEventListener('submit', async function(e){
    e.preventDefault();
    if (SUBMITTING) return;
    const formErr = document.getElementById('formErr'); formErr.style.display = 'none';
    let activeCards = cards;
    let visitedQids = null;
    if (isStep) {
      activeCards = VISITED_STEPS.map(i => cards[i]).filter(Boolean);
      visitedQids = new Set(activeCards.map(c => c.dataset.qid));
    } else {
      const reachable = computeReachableMap(s, currentDomAnswers(s));
      activeCards = cards.filter(c => !!reachable[c.dataset.qid]);
      visitedQids = new Set(activeCards.map(c => c.dataset.qid));
    }
    let ok = true;
    activeCards.forEach(c=>{ if(!validateCard(c, isRtl)) ok=false; });
    if (!ok) {
      if (isStep) {
        const badIdx = VISITED_STEPS.find(i => cards[i]?.querySelector('.err-msg')?.style.display==='block');
        if (badIdx !== undefined) { step = badIdx; showStep(); }
      }
      return;
    }
    if (isPreview) {
      document.getElementById('fsForm').style.display = 'none';
      document.getElementById('okCard').style.display = 'block';
      document.getElementById('rcpt').textContent = (isRtl?'رقم الإيصال التجريبي: ':'Preview Receipt: ') + 'PREVIEW-' + Math.random().toString(36).slice(2,8).toUpperCase();
      return;
    }
    const submitBtn = document.getElementById('submitBtn');
    SUBMITTING = true; submitBtn.disabled = true; submitBtn.textContent = isRtl?'جاري الرفع والإرسال...':'Uploading & submitting...';
    try {
      const uploadTokens = [];
      for (const fi of Array.from(app.querySelectorAll('input[type=file]'))) {
        const qid = fi.dataset.qid, statEl = document.getElementById('fstat_'+qid);
        if (visitedQids && !visitedQids.has(qid)) continue;
        const files = PENDING_FILES[qid] || [];
        for (const f of files) {
          const fp = fileFingerprint(qid, f);
          if (UPLOADED_CACHE[fp]) {
            uploadTokens.push(UPLOADED_CACHE[fp]);
            continue;
          }
          if (statEl) statEl.textContent = (isRtl?'جاري رفع: ':'Uploading: ') + f.name;
          const b64 = await readFileBase64(f);
          const upRes = await callGas('uploadAllowedFile', { formId: formId, submissionId: CURRENT_SUB_ID, questionId: qid, filename: f.name, base64: b64 });
          if (!upRes || !upRes.ok) throw new Error(fsLocalizeErr(upRes, isRtl));
          const tokenObj = { fileId: upRes.file_id, token: upRes.upload_token, questionId: qid };
          UPLOADED_CACHE[fp] = tokenObj;
          uploadTokens.push(tokenObj);
        }
        if (files.length && statEl) statEl.textContent = (isRtl?'تم رفع ':'Uploaded ') + files.length + (isRtl?' ملفات ✓':' files ✓');
      }
      const { answers, answersOther } = collectAnswers(s, visitedQids);
      const subRes = await callGasSubmitWithRetry({
        formId: formId, submissionId: CURRENT_SUB_ID,
        formLoadedAt: FORM_LOADED_AT,
        honeypot: document.getElementById('fsHp').value || '',
        answers: answers, answersOther: answersOther, uploadTokens: uploadTokens
      }, isRtl, submitBtn);
      if (!subRes || subRes.ok !== true || !subRes.receiptId) {
        throw new Error(subRes ? fsLocalizeErr(subRes, isRtl) : (isRtl?'لم يؤكد الخادم حفظ الإجابة.':'Server did not confirm submission.'));
      }
      Object.keys(UPLOADED_CACHE).forEach(k=>{ delete UPLOADED_CACHE[k]; });
      clearDraft();
      document.getElementById('fsForm').style.display = 'none';
      document.getElementById('okCard').style.display = 'block';
      document.getElementById('rcpt').innerHTML = (isRtl?'رقم الإيصال المؤكد: ':'Receipt ID: ') + '<bdi>' + esc(subRes.receiptId) + '</bdi>';
    } catch (err) {
      formErr.innerHTML = '<bdi>' + esc(err && err.message ? err.message : String(err)) + '</bdi>';
      formErr.style.display = 'block';
      SUBMITTING = false; submitBtn.disabled = false; submitBtn.textContent = s.submitButtonText || (isRtl?'إرسال الإجابة':'Submit');
    }
  });
}

function renderFileList(qid, isRtl, formId, isPreview){
  const listEl = document.getElementById('flist_'+qid); if (!listEl) return;
  const files = PENDING_FILES[qid] || [];
  listEl.innerHTML = files.map((f,i)=>'<div class="file-chip"><span><bdi>'+esc(f.name)+'</bdi> ('+(f.size/1024).toFixed(0)+' KB)</span><button type="button" class="file-rm" data-qid="'+qid+'" data-idx="'+i+'" aria-label="Remove">✕</button></div>').join('');
  listEl.querySelectorAll('.file-rm').forEach(b=>b.addEventListener('click',()=>{
    const idx = Number(b.dataset.idx);
    const removed = PENDING_FILES[qid].splice(idx, 1)[0];
    if (removed) {
      const fp = fileFingerprint(qid, removed);
      const cached = UPLOADED_CACHE[fp];
      if (cached) {
        delete UPLOADED_CACHE[fp];
        if (!isPreview) {
          callGas('releaseUpload', { formId: formId, submissionId: CURRENT_SUB_ID, fileId: cached.fileId, token: cached.token }).catch(()=>{});
        }
      }
    }
    renderFileList(qid, isRtl, formId, isPreview);
  }));
}
function callGas(fn, payload){ return new Promise((res, rej)=>google.script.run.withSuccessHandler(res).withFailureHandler(rej)[fn](payload)); }
async function callGasSubmitWithRetry(payload, isRtl, submitBtn){
  const delays = [1200, 2600, 4800];
  let lastRes = null;
  for (let attempt = 0; attempt <= delays.length; attempt++) {
    lastRes = await callGas('submitResponse', payload);
    if (!lastRes || lastRes.code !== 'RATE_LIMITED' || attempt === delays.length) return lastRes;
    if (submitBtn) submitBtn.textContent = isRtl ? ('ضغط مؤقت، إعادة المحاولة (' + (attempt + 2) + ')...') : ('Server busy, retrying (' + (attempt + 2) + ')...');
    const jitter = Math.floor(Math.random() * 450);
    await new Promise(r => setTimeout(r, delays[attempt] + jitter));
  }
  return lastRes;
}
function currentDomAnswers(s){
  const ans = {};
  (s.questions||[]).forEach(q => {
    if (!q || q.type === 'SECTION' || q.type === 'FILE_UPLOAD') return;
    if (q.type === 'MULTIPLE_CHOICE') {
      const r = document.querySelector('input[type=radio][name="'+q.id+'"]:checked');
      if (r) ans[q.id] = r.value;
    } else if (q.type === 'CHECKBOXES') {
      ans[q.id] = Array.from(document.querySelectorAll('input[type=checkbox][name="'+q.id+'"]:checked')).map(c => c.value);
    } else {
      const el = document.getElementById('input_' + q.id);
      if (el) ans[q.id] = el.value;
    }
  });
  return ans;
}
function computeReachableMap(schema, answers){
  const questions = (schema && schema.questions) || [];
  const idToIdx = {};
  questions.forEach((q, idx) => { if (q && q.id) idToIdx[q.id] = idx; });
  const reachable = {};
  const visitedIdx = {};
  let activeSection = null;
  let idx = 0;
  while (idx >= 0 && idx < questions.length && !visitedIdx[idx]) {
    visitedIdx[idx] = true;
    const q = questions[idx];
    if (!q) break;
    if (q.type === 'SECTION') {
      if (activeSection && activeSection !== q && activeSection.goToSectionId) {
        const secExit = String(activeSection.goToSectionId);
        if (secExit === 'SUBMIT') break;
        const secTarget = idToIdx[secExit];
        if (secTarget !== undefined && secTarget > idx) {
          activeSection = null;
          idx = secTarget;
          continue;
        }
      }
      activeSection = q;
      if (q.id) reachable[q.id] = true;
      idx++;
      continue;
    }
    if (q.id) reachable[q.id] = true;
    let jumped = false;
    if ((q.type === 'MULTIPLE_CHOICE' || q.type === 'DROPDOWN') && Array.isArray(q.options)) {
      const ans = String(answers[q.id] === undefined || answers[q.id] === null ? '' : answers[q.id]).trim();
      if (ans && ans !== '__OTHER__') {
        const opt = q.options.find(o => String(o.label) === ans);
        if (opt && opt.goToSectionId) {
          const target = String(opt.goToSectionId);
          if (target === 'SUBMIT') break;
          const targetIdx = idToIdx[target];
          if (targetIdx !== undefined && targetIdx > idx) {
            activeSection = null;
            idx = targetIdx;
            jumped = true;
          }
        }
      }
    }
    if (!jumped) idx++;
  }
  return reachable;
}
function readFileBase64(file){ return new Promise((res, rej)=>{ const r=new FileReader(); r.onload=()=>res(String(r.result||'').split(',')[1]||''); r.onerror=()=>rej(new Error('Failed to read file')); r.readAsDataURL(file); }); }
function collectAnswers(s, visitedQids){
  const answers = {}, answersOther = {};
  (s.questions||[]).forEach(q=>{
    if (q.type==='SECTION' || q.type==='FILE_UPLOAD') return;
    if (visitedQids && !visitedQids.has(q.id)) return;
    if (q.type==='MULTIPLE_CHOICE') {
      const r = document.querySelector('input[type=radio][name="'+q.id+'"]:checked');
      if (r) {
        if (r.value==='__OTHER__') { answers[q.id]='__OTHER__'; answersOther[q.id]=(document.getElementById('other_'+q.id)?.value||'').trim().slice(0,200); }
        else answers[q.id] = r.value;
      }
    } else if (q.type==='CHECKBOXES') {
      const arr = Array.from(document.querySelectorAll('input[type=checkbox][name="'+q.id+'"]:checked'));
      answers[q.id] = arr.map(c=>c.value);
      if (arr.some(c=>c.value==='__OTHER__')) answersOther[q.id]=(document.getElementById('other_'+q.id)?.value||'').trim().slice(0,200);
    } else {
      const el = document.getElementById('input_'+q.id);
      if (el) answers[q.id] = el.value;
    }
  });
  return { answers, answersOther };
}
function validateCard(card, isRtl){
  const err = card.querySelector('.err-msg');
  if (err) { err.style.display='none'; err.textContent=''; }
  const req = card.dataset.required==='true', type = card.dataset.type, qid = card.dataset.qid;
  let msg = '';
  if (type==='MULTIPLE_CHOICE') {
    const checked = card.querySelector('input[type=radio]:checked');
    if (req && !checked) msg = isRtl?'يرجى اختيار إجابة.':'Select an option.';
    else if (checked && checked.value==='__OTHER__') {
      const ot = (document.getElementById('other_'+qid)?.value||'').trim();
      if (!ot) msg = isRtl?'يرجى كتابة نص خيار «أخرى».':'Please specify Other text.';
    }
  } else if (type==='CHECKBOXES') {
    const checkedEls = Array.from(card.querySelectorAll('input[type=checkbox]:checked'));
    const cnt = checkedEls.length;
    const mn = Number(card.dataset.minc||0), mx = Number(card.dataset.maxc||0);
    if (req && cnt===0) msg = isRtl?'اختر خيارًا واحدًا على الأقل.':'Select at least one.';
    else if (mn>0 && cnt<mn) msg = (isRtl?'اختر على الأقل ':'Min ')+mn;
    else if (mx>0 && cnt>mx) msg = (isRtl?'الحد الأقصى ':'Max ')+mx;
    else if (checkedEls.some(c => c.value==='__OTHER__')) {
      const ot = (document.getElementById('other_'+qid)?.value||'').trim();
      if (!ot) msg = isRtl?'يرجى كتابة نص خيار «أخرى».':'Please specify Other text.';
    }
  } else if (type==='FILE_UPLOAD') {
    const fi = card.querySelector('input[type=file]');
    const files = PENDING_FILES[qid] || [];
    const maxF = Number(fi?.dataset?.maxfiles||3), maxMb = Number(fi?.dataset?.maxmb||10);
    const exts = (fi?.dataset?.exts||'').split(',').map(x=>x.trim().toUpperCase()).filter(Boolean);
    if (req && files.length===0) msg = isRtl?'يرجى إرفاق ملف.':'Attach a file.';
    else if (files.length>maxF) msg = (isRtl?'الحد الأقصى للملفات: ':'Max files: ')+maxF;
    else {
      for (const f of files) {
        const ext = (f.name.split('.').pop()||'').toUpperCase();
        const extAllowed = exts.length===0 || exts.includes(ext) || (ext==='JPEG' && exts.includes('JPG')) || (ext==='JPG' && exts.includes('JPEG'));
        if (Number(f.size||0) === 0) msg = isRtl ? 'لا يمكن رفع ملف فارغ (0 بايت).' : 'Empty file (0 bytes / EMPTY_FILE) is not allowed.';
        else if (!extAllowed) msg = (isRtl?'امتداد غير مسموح: ':'Disallowed: ')+ext;
        else if (f.size > maxMb*1024*1024) msg = (isRtl?'حجم الملف يتجاوز ':'File exceeds ')+maxMb+' MB';
      }
    }
  } else if (type!=='SECTION') {
    const el = document.getElementById('input_'+qid);
    const val = (el?.value||'').trim();
    if (req && !val) msg = isRtl?'هذا الحقل مطلوب.':'Required.';
    else if (val && type==='SHORT_ANSWER') {
      if (el.dataset.format==='EMAIL' && !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(val)) msg = isRtl?'بريد إلكتروني غير صالح.':'Invalid email.';
      if (el.dataset.format==='URL' && !/^https?:\/\/.+/.test(val)) msg = isRtl?'رابط غير صالح.':'Invalid URL.';
    } else if (val && type==='DATE_TIME' && !isValidCalendarDate(val, card.dataset.dtmode||'DATE')) {
      msg = isRtl?'تاريخ/وقت غير صالح تقويميًا.':'Invalid calendar date/time.';
    } else if (val && type==='NUMBER') {
      const n = Number(val);
      if (!isFinite(n)) msg = isRtl?'أدخل رقمًا صالحًا.':'Invalid number.';
      else if (el.dataset.decimal==='false' && !Number.isInteger(n)) msg = isRtl?'يجب إدخال عدد صحيح فقط.':'Integers only.';
      else if (el.dataset.min!=='' && n < Number(el.dataset.min)) msg = (isRtl?'الحد الأدنى ':'Min ')+el.dataset.min;
      else if (el.dataset.max!=='' && n > Number(el.dataset.max)) msg = (isRtl?'الحد الأقصى ':'Max ')+el.dataset.max;
    }
  }
  if (msg && err) { err.textContent=msg; err.style.display='block'; return false; }
  return true;
}

$bootstrapJs
</script>
</body>
</html>
        """.trimIndent()
    }
}
