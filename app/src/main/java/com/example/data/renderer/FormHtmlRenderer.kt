package com.example.data.renderer

import com.example.domain.model.FormSchema
import com.example.domain.model.ThemeCatalog
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

/**
 * Single unified HTML/CSS/JS rendering engine for BOTH:
 *   1. Local standalone HTML preview/export ([renderPreviewHtml])
 *   2. Published Google Apps Script Web App ([buildAppsScriptIndexHtml])
 *
 * Guarantees zero visual or validation drift between preview and production.
 * All 30 themes from [ThemeCatalog] are embedded as CSS/token data and rendered
 * identically with RTL/LTR, Bento/Editorial/Standard layouts, Step-by-Step flow,
 * prefers-reduced-motion support, contextual hex sanitization, and XSS escaping.
 */
object FormHtmlRenderer {

    const val ENGINE_VERSION = "2.0.0"

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val schemaAdapter = moshi.adapter(FormSchema::class.java)

    /**
     * Generates the complete standalone HTML preview/export file for a given [FormSchema].
     */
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

    /**
     * Generates the exact Apps Script `Index.html` powered by the same renderer engine.
     */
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

    /**
     * Serializes all 30 theme token definitions into a compact JS object literal.
     */
    internal fun buildThemeRegistryJson(): String {
        return buildString {
            append("{")
            ThemeCatalog.allThemes.forEachIndexed { idx, preset ->
                if (idx > 0) append(",")
                val t = preset.tokens
                append("\"${preset.id.name}\":{")
                append("\"p\":\"${t.primaryHex}\",")
                append("\"s\":\"${t.secondaryHex}\",")
                append("\"a\":\"${t.accentHex}\",")
                append("\"bg\":\"${t.backgroundHex}\",")
                append("\"bg2\":\"${t.backgroundAltHex}\",")
                append("\"sf\":\"${t.surfaceHex}\",")
                append("\"in\":\"${t.inputBgHex}\",")
                append("\"tx\":\"${t.textHex}\",")
                append("\"mu\":\"${t.mutedTextHex}\",")
                append("\"bd\":\"${t.borderHex}\",")
                append("\"er\":\"${t.errorHex}\",")
                append("\"ok\":\"${t.successHex}\",")
                append("\"r\":${t.cornerRadiusDp},")
                append("\"bw\":${t.borderWidthDp},")
                append("\"sp\":${t.fieldSpacingDp},")
                append("\"dk\":${t.isDark},")
                append("\"fn\":\"${t.fontChoice.name}\",")
                append("\"ef\":\"${t.effect.name}\",")
                append("\"ly\":\"${t.layoutPreset.name}\",")
                append("\"sh\":\"${escapeJsString(t.shadowCss)}\",")
                append("\"pt\":\"${escapeJsString(t.patternCss)}\"")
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
    app.innerHTML = '<div class="hero-card"><h3>' + esc(res ? res.error : 'تعذر تحميل النموذج.') + '</h3></div>';
    return;
  }
  renderFormStudio(app, res.schema, false, FORM_ID);
}).withFailureHandler(function(err){
  document.getElementById('app').innerHTML = '<div class="hero-card"><h3>خطأ في الاتصال بالخادم: ' + esc(err && err.message ? err.message : err) + '</h3></div>';
}).getPublishedForm(FORM_ID);
            """.trimIndent()
        } else {
            """
const EMBEDDED_SCHEMA = $embeddedSchemaJson;
renderFormStudio(document.getElementById('app'), EMBEDDED_SCHEMA, ${if (isPreviewMode) "true" else "false"}, EMBEDDED_SCHEMA.formId || 'preview');
            """.trimIndent()
        }

        return """
<!DOCTYPE html>
<html lang="$lang" dir="$dir" data-fs-engine="$ENGINE_VERSION">
<head>
<meta charset="UTF-8">
<meta name="viewport" content="width=device-width, initial-scale=1.0">
<title>$safeTitle</title>
<style>
  :root {
    --primary:#0B4F6C; --secondary:#0D9488; --accent:#0284C7;
    --bg:#F8FAFC; --bg2:#F1F5F9; --surface:#FFFFFF; --input-bg:#FFFFFF;
    --text:#0F172A; --muted:#475569; --border:#CBD5E1;
    --error:#DC2626; --success:#059669;
    --radius:12px; --bw:1px; --spacing:16px;
    --shadow:0 4px 16px rgba(15,23,42,0.08);
  }
  * { box-sizing: border-box; margin: 0; padding: 0; }
  body {
    font-family: system-ui, -apple-system, 'Segoe UI', sans-serif;
    background: var(--bg); color: var(--text);
    min-height: 100vh; padding: 16px; line-height: 1.6;
  }
  body.ef-GRID_PATTERN { background-size: 28px 28px; }
  body.ef-SCANLINE { background-size: auto; }
  .preview-banner {
    margin: 0 auto 12px auto; padding: 8px 14px; border-radius: 999px;
    background: #FEF3C7; color: #92400E; border: 1px solid #FCD34D;
    font-size: 12px; font-weight: 700; text-align: center;
  }
  .container { margin: 0 auto 40px auto; max-width: 720px; }
  .hero-card, .q-card, .success-card {
    background: var(--surface); border: var(--bw) solid var(--border);
    border-radius: var(--radius); box-shadow: var(--shadow);
    padding: 20px; margin-bottom: var(--spacing);
    transition: border-color .2s ease, box-shadow .2s ease, transform .2s ease;
  }
  body.ef-CSS_BLUR .hero-card, body.ef-CSS_BLUR .q-card {
    background: rgba(255,255,255,0.88);
  }
  @supports (backdrop-filter: blur(12px)) {
    body.ef-CSS_BLUR .hero-card, body.ef-CSS_BLUR .q-card {
      backdrop-filter: blur(12px);
    }
  }
  body.is-dark.ef-CSS_BLUR .hero-card, body.is-dark.ef-CSS_BLUR .q-card {
    background: rgba(15,23,42,0.84);
  }
  .hero-card { border-top: 5px solid var(--primary); }
  .section-card {
    background: var(--bg2); border-inline-start: 4px solid var(--primary);
    border-radius: var(--radius); padding: 14px 18px; margin-bottom: var(--spacing);
    border-top: 1px solid var(--border); border-bottom: 1px solid var(--border);
  }
  .questions-wrap.layout-BENTO_GRID {
    display: grid; grid-template-columns: 1fr; gap: var(--spacing);
  }
  .questions-wrap.layout-BENTO_GRID .q-card,
  .questions-wrap.layout-BENTO_GRID .section-card { margin-bottom: 0; }
  @media (min-width: 700px) {
    .questions-wrap.layout-BENTO_GRID { grid-template-columns: repeat(2, minmax(0, 1fr)); }
    .questions-wrap.layout-BENTO_GRID .span-full { grid-column: 1 / -1; }
    .questions-wrap.layout-EDITORIAL_COLUMNS .q-card { padding: 26px 28px; }
  }
  .q-label { display: block; font-weight: 700; margin-bottom: 6px; font-size: 1.02em; }
  .q-desc { font-size: 0.86em; color: var(--muted); margin-bottom: 10px; }
  .req { color: var(--error); margin-inline-start: 4px; }
  .warn-pill {
    display: inline-block; margin-bottom: 10px; padding: 4px 10px; border-radius: 8px;
    background: #FEF3C7; color: #92400E; font-size: 12px; border: 1px solid #FCD34D;
  }
  input[type=text], input[type=email], input[type=url], input[type=number],
  input[type=date], input[type=time], input[type=datetime-local], textarea, select {
    width: 100%; padding: 12px 14px; border: var(--bw) solid var(--border);
    border-radius: max(4px, calc(var(--radius) - 4px));
    background: var(--input-bg); color: var(--text);
    font-family: inherit; font-size: 0.96em; outline: none;
  }
  input:focus, textarea:focus, select:focus, .btn:focus-visible, .scale-btn:focus-visible {
    border-color: var(--primary);
    box-shadow: 0 0 0 3px color-mix(in srgb, var(--primary) 26%, transparent);
    outline: 2px solid var(--primary); outline-offset: 1px;
  }
  textarea { min-height: 108px; resize: vertical; }
  .opt-row {
    display: flex; align-items: center; gap: 10px; padding: 10px 12px;
    border: 1px solid var(--border); border-radius: max(4px, calc(var(--radius) - 4px));
    margin-bottom: 8px; cursor: pointer; background: var(--input-bg); color: var(--text);
  }
  .opt-row input[type=radio], .opt-row input[type=checkbox] { width: 18px; height: 18px; accent-color: var(--primary); }
  .scale-row { display: flex; gap: 6px; flex-wrap: wrap; }
  .scale-btn {
    flex: 1; min-width: 40px; min-height: 44px; padding: 8px 4px;
    border: var(--bw) solid var(--border); border-radius: max(4px, calc(var(--radius) - 4px));
    background: var(--input-bg); color: var(--text); font-weight: 700; cursor: pointer;
  }
  .scale-btn.selected { background: var(--primary); color: #FFFFFF; border-color: var(--primary); }
  body.is-dark .scale-btn.selected { color: #090D0B; }
  .scale-labels { display: flex; justify-content: space-between; font-size: 0.8em; color: var(--muted); margin-top: 6px; }
  .file-box {
    border: 2px dashed var(--border); border-radius: max(6px, calc(var(--radius) - 2px));
    padding: 16px; text-align: center; background: var(--input-bg);
  }
  .err-msg { color: var(--error); font-size: 0.84em; font-weight: 700; margin-top: 6px; display: none; }
  .progress-wrap { height: 7px; border-radius: 999px; background: var(--border); overflow: hidden; margin-top: 12px; }
  .progress-bar { height: 100%; background: linear-gradient(90deg, var(--primary), var(--secondary)); transition: width .25s ease; }
  .actions { display: flex; gap: 10px; margin-top: 14px; }
  .btn {
    min-height: 48px; border: none; padding: 12px 22px; border-radius: var(--radius);
    font-family: inherit; font-weight: 700; cursor: pointer; font-size: 1em;
    transition: transform .15s ease, opacity .15s ease;
  }
  .btn-primary { flex: 1; background: var(--primary); color: #FFFFFF; box-shadow: var(--shadow); }
  body.is-dark .btn-primary { color: #090D0B; }
  .btn-primary:disabled { opacity: 0.55; cursor: not-allowed; }
  .btn-secondary { background: var(--surface); color: var(--text); border: var(--bw) solid var(--border); }
  .hidden-step { display: none !important; }
  .hp-field { position: absolute; left: -9999px; opacity: 0; pointer-events: none; }
  .engine-foot { text-align: center; font-size: 11px; color: var(--muted); opacity: 0.72; margin-top: 18px; }
  @media (prefers-reduced-motion: reduce) {
    *, *::before, *::after { animation: none !important; transition: none !important; scroll-behavior: auto !important; }
  }
  body.reduced-motion *, body.reduced-motion *::before, body.reduced-motion *::after {
    animation: none !important; transition: none !important;
  }
</style>
</head>
<body>
<div class="container" id="app"><div class="hero-card">جاري تحميل النموذج...</div></div>
<script>
const FS_ENGINE_VERSION = '$ENGINE_VERSION';
const FS_THEMES = $registryJson;
let CURRENT_SUB_ID = 'sub_' + Date.now() + '_' + Math.random().toString(36).slice(2, 8);
let SUBMITTING = false;

function esc(s){ const d=document.createElement('div'); d.textContent=s==null?'':String(s); return d.innerHTML; }
function safeHex(h, fb){ return /^#[0-9A-Fa-f]{6}$/.test(String(h||'').trim()) ? String(h).trim() : fb; }
function safeWidth(w){ return w==='NARROW'?'560px':(w==='WIDE'?'920px':'720px'); }
function fontCss(fn){
  if (fn==='CAIRO') return "'Cairo', system-ui, sans-serif";
  if (fn==='IBM_PLEX') return "'IBM Plex Sans Arabic', system-ui, sans-serif";
  if (fn==='MONO') return "'JetBrains Mono', ui-monospace, monospace";
  return "system-ui, -apple-system, sans-serif";
}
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
    p: safeHex(custom ? t.primaryColorHex : base.p, base.p),
    s: safeHex(custom ? t.secondaryColorHex : base.s, base.s),
    a: base.a,
    bg: safeHex(custom ? t.backgroundColorHex : base.bg, base.bg),
    bg2: base.bg2,
    sf: safeHex(custom ? t.surfaceColorHex : base.sf, base.sf),
    inBg: custom ? safeHex(t.surfaceColorHex, base.in) : base.in,
    tx: safeHex(custom ? t.textColorHex : base.tx, base.tx),
    mu: base.mu,
    bd: safeHex(custom ? t.borderColorHex : base.bd, base.bd),
    er: safeHex(custom ? t.errorColorHex : base.er, base.er),
    ok: safeHex(custom ? t.successColorHex : base.ok, base.ok),
    r: Math.min(Math.max(Number(t.cornerRadiusDp ?? base.r), 0), 30),
    bw: Number(base.bw || 1),
    sp: Math.min(Math.max(Number(t.fieldSpacingDp ?? base.sp), 8), 32),
    dk: !!base.dk,
    fn: t.fontChoice || base.fn,
    ef: base.ef || 'NONE',
    sh: base.sh || 'none',
    pt: base.pt || 'none',
    titleSize: Math.min(Math.max(Number(t.titleSizeSp || 26), 18), 40),
    bodySize: Math.min(Math.max(Number(t.bodySizeSp || 15), 13), 20),
    pageWidth: t.pageWidth || 'MEDIUM',
    reducedMotion: !!t.reducedMotion || t.enableAnimations === false
  };
}

function renderFormStudio(app, s, isPreview, formId) {
  const isRtl = s.direction !== 'LTR';
  document.documentElement.dir = isRtl ? 'rtl' : 'ltr';
  document.documentElement.lang = s.locale || (isRtl ? 'ar' : 'en');
  document.title = s.title || 'FormStudio';

  const th = migrateTheme(s.theme);
  const isStep = th.flowMode === 'STEP_BY_STEP';
  const root = document.documentElement.style;
  root.setProperty('--primary', th.p); root.setProperty('--secondary', th.s);
  root.setProperty('--accent', th.a); root.setProperty('--bg', th.bg);
  root.setProperty('--bg2', th.bg2); root.setProperty('--surface', th.sf);
  root.setProperty('--input-bg', th.inBg); root.setProperty('--text', th.tx);
  root.setProperty('--muted', th.mu); root.setProperty('--border', th.bd);
  root.setProperty('--error', th.er); root.setProperty('--success', th.ok);
  root.setProperty('--radius', th.r + 'px'); root.setProperty('--bw', th.bw + 'px');
  root.setProperty('--spacing', th.sp + 'px'); root.setProperty('--shadow', th.sh);

  document.body.className = 'ef-' + th.ef + (th.dk ? ' is-dark' : '') + (th.reducedMotion ? ' reduced-motion' : '');
  document.body.style.fontFamily = fontCss(th.fn);
  document.body.style.fontSize = th.bodySize + 'px';
  document.body.style.backgroundImage = th.pt !== 'none' ? th.pt : 'none';
  document.body.style.backgroundColor = th.bg;
  app.style.maxWidth = safeWidth(th.pageWidth);

  let html = '';
  if (isPreview) {
    html += '<div class="preview-banner">' + (isRtl ? 'معاينة محلية (Engine v'+FS_ENGINE_VERSION+') — لا يتم إرسال بيانات حقيقية' : 'Local Preview (Engine v'+FS_ENGINE_VERSION+') — No data submitted') + '</div>';
  }
  html += '<div class="hero-card"><h1 style="font-size:'+th.titleSize+'px;margin-bottom:8px">'+esc(s.title)+'</h1>';
  if (s.description) html += '<p style="color:var(--muted);white-space:pre-wrap">'+esc(s.description)+'</p>';
  if (isStep) html += '<div class="progress-wrap"><div class="progress-bar" id="pBar" style="width:10%"></div></div>';
  html += '</div><form id="fsForm" novalidate><input type="text" name="_fs_hp" id="fsHp" class="hp-field" tabindex="-1" autocomplete="off">';
  html += '<div class="questions-wrap layout-' + (isStep ? 'LAYOUT_STANDARD' : esc(th.layoutPreset)) + '">';

  (s.questions || []).forEach(function(q, idx){
    const qid = esc(q.id);
    const wideSpan = (q.type==='PARAGRAPH' || q.type==='SECTION' || q.type==='FILE_UPLOAD' || q.type==='LINEAR_SCALE') ? ' span-full' : '';
    if (q.type === 'SECTION') {
      html += '<div class="section-card step-item span-full" data-qid="'+qid+'" data-type="SECTION"><div class="q-label">'+esc(q.title)+'</div>'+(q.description?'<div class="q-desc" style="margin-bottom:0">'+esc(q.description)+'</div>':'')+'</div>';
      return;
    }
    html += '<div class="q-card step-item'+wideSpan+'" data-qid="'+qid+'" data-type="'+esc(q.type)+'" data-required="'+(q.required?'true':'false')+'" data-minc="'+Number((q.validation||{}).minChoices||0)+'" data-maxc="'+Number((q.validation||{}).maxChoices||0)+'">';
    html += '<label class="q-label" for="input_'+qid+'">'+(isStep?(idx+1)+'. ':'')+esc(q.title)+(q.required?'<span class="req">*</span>':'')+'</label>';
    if (q.description) html += '<div class="q-desc">'+esc(q.description)+'</div>';
    if (q.importWarning) html += '<div class="warn-pill">⚠ '+esc(q.importWarning)+'</div>';
    const v = q.validation || {};
    if (q.type === 'SHORT_ANSWER') {
      const it = v.textFormat==='EMAIL'?'email':(v.textFormat==='URL'?'url':'text');
      html += '<input id="input_'+qid+'" name="'+qid+'" type="'+it+'" data-format="'+esc(v.textFormat||'NONE')+'" '+(v.minLength?'minlength="'+v.minLength+'"':'')+' '+(v.maxLength?'maxlength="'+v.maxLength+'"':'')+' placeholder="'+esc(q.placeholder||(isRtl?'اكتب إجابتك...':'Your answer...'))+'">';
    } else if (q.type === 'PARAGRAPH') {
      html += '<textarea id="input_'+qid+'" name="'+qid+'" '+(v.maxLength?'maxlength="'+v.maxLength+'"':'')+' placeholder="'+esc(q.placeholder||'')+'"></textarea>';
    } else if (q.type === 'NUMBER') {
      html += '<input id="input_'+qid+'" name="'+qid+'" type="number" step="'+(v.allowDecimal===false?'1':'any')+'" data-min="'+(v.minNumber??'')+'" data-max="'+(v.maxNumber??'')+'" data-decimal="'+(v.allowDecimal===false?'false':'true')+'">';
    } else if (q.type === 'DATE_TIME') {
      const dt = q.dateTimeMode==='TIME'?'time':(q.dateTimeMode==='DATE_TIME'?'datetime-local':'date');
      html += '<input id="input_'+qid+'" name="'+qid+'" type="'+dt+'">';
    } else if (q.type === 'DROPDOWN') {
      html += '<select id="input_'+qid+'" name="'+qid+'"><option value="">'+(isRtl?'اختر...':'Choose...')+'</option>';
      (q.options||[]).forEach(function(o){ html += '<option value="'+esc(o.label)+'">'+esc(o.label)+'</option>'; });
      html += '</select>';
    } else if (q.type === 'MULTIPLE_CHOICE') {
      (q.options||[]).forEach(function(o,oi){ html += '<label class="opt-row"><input type="radio" name="'+qid+'" id="opt_'+qid+'_'+oi+'" value="'+esc(o.label)+'" data-jump="'+esc(o.goToSectionId||'')+'"><span>'+esc(o.label)+'</span></label>'; });
      if (q.allowOtherOption) html += '<label class="opt-row"><input type="radio" name="'+qid+'" value="__OTHER__"><span>'+(isRtl?'أخرى:':'Other:')+'</span><input type="text" id="other_'+qid+'" placeholder="..."></label>';
    } else if (q.type === 'CHECKBOXES') {
      (q.options||[]).forEach(function(o,oi){ html += '<label class="opt-row"><input type="checkbox" name="'+qid+'" id="opt_'+qid+'_'+oi+'" value="'+esc(o.label)+'"><span>'+esc(o.label)+'</span></label>'; });
      if (q.allowOtherOption) html += '<label class="opt-row"><input type="checkbox" name="'+qid+'" value="__OTHER__"><span>'+(isRtl?'أخرى:':'Other:')+'</span><input type="text" id="other_'+qid+'" placeholder="..."></label>';
    } else if (q.type === 'LINEAR_SCALE') {
      const mn = Number(q.scaleMin||1), mx = Number(q.scaleMax||5);
      html += '<input type="hidden" id="input_'+qid+'" name="'+qid+'" value=""><div class="scale-row">';
      for (let val=mn; val<=mx; val++) html += '<button type="button" class="scale-btn" data-qid="'+qid+'" data-val="'+val+'">'+val+'</button>';
      html += '</div><div class="scale-labels"><span>'+esc(q.scaleMinLabel||'')+'</span><span>'+esc(q.scaleMaxLabel||'')+'</span></div>';
    } else if (q.type === 'FILE_UPLOAD') {
      const p = q.filePolicy || {};
      const exts = (p.allowedExtensions||['PDF','DOCX','XLSX','PPTX','JPG','PNG','TXT','CSV']).join(',');
      html += '<div class="file-box"><input type="file" id="input_'+qid+'" name="'+qid+'" data-qid="'+qid+'" data-maxfiles="'+(p.maxFiles||3)+'" data-maxmb="'+(p.maxFileSizeMb||10)+'" data-exts="'+esc(exts)+'" '+((p.maxFiles||3)>1?'multiple':'')+'>';
      html += '<div id="fstat_'+qid+'" style="font-size:0.82em;color:var(--muted);margin-top:6px">'+(isRtl?'الحد الأقصى:':'Max:')+' '+(p.maxFiles||3)+' | '+(p.maxFileSizeMb||10)+' MB | '+esc(exts)+'</div></div>';
    }
    html += '<div class="err-msg" role="alert"></div></div>';
  });

  html += '</div><div id="formErr" class="err-msg" role="alert" style="margin-bottom:10px"></div>';
  html += '<div class="actions">';
  if (isStep) html += '<button type="button" class="btn btn-secondary" id="prevBtn" style="display:none">'+(isRtl?'السابق':'Back')+'</button>';
  if (isStep) html += '<button type="button" class="btn btn-primary" id="nextBtn">'+(isRtl?'التالي':'Next')+'</button>';
  html += '<button type="submit" class="btn btn-primary" id="submitBtn" style="'+(isStep?'display:none':'')+'">'+esc(s.submitButtonText||(isRtl?'إرسال الإجابة':'Submit'))+'</button>';
  html += '</div></form>';
  html += '<div class="success-card" id="okCard" style="border-top:5px solid var(--success);display:none;text-align:center"><h2 style="color:var(--success)">✓ '+esc(s.successMessage||(isRtl?'تم الإرسال بنجاح!':'Submitted!'))+'</h2><p id="rcpt" style="margin-top:8px;color:var(--muted)"></p><button type="button" class="btn btn-secondary" style="margin-top:16px" id="resetBtn">'+(isRtl?'إرسال رد آخر':'Submit another')+'</button></div>';
  html += '<div class="engine-foot">FormStudio Engine v'+FS_ENGINE_VERSION+' • '+esc(th.presetId)+'</div>';
  app.innerHTML = html;

  const cards = Array.from(app.querySelectorAll('.step-item'));
  let step = 0;
  function showStep(){
    if (!isStep || !cards.length) return;
    cards.forEach((c,i)=>c.classList.toggle('hidden-step', i!==step));
    document.getElementById('prevBtn').style.display = step>0?'inline-block':'none';
    document.getElementById('nextBtn').style.display = step<cards.length-1?'inline-block':'none';
    document.getElementById('submitBtn').style.display = step===cards.length-1?'inline-block':'none';
    document.getElementById('pBar').style.width = Math.round(((step+1)/cards.length)*100)+'%';
  }
  if (isStep) {
    showStep();
    document.getElementById('prevBtn').addEventListener('click', ()=>{ if(step>0){step--;showStep();} });
    document.getElementById('nextBtn').addEventListener('click', ()=>{
      if (!validateCard(cards[step], isRtl)) return;
      const checkedJump = cards[step].querySelector('input[type=radio]:checked')?.dataset?.jump;
      if (checkedJump) {
        const targetIdx = cards.findIndex(c => c.dataset.qid === checkedJump);
        if (targetIdx > step) { step = targetIdx; showStep(); return; }
      }
      if (step < cards.length - 1) { step++; showStep(); }
    });
  }

  app.querySelectorAll('.scale-btn').forEach(b=>b.addEventListener('click',()=>{
    const qid = b.dataset.qid;
    app.querySelectorAll('.scale-btn[data-qid="'+qid+'"]').forEach(x=>x.classList.remove('selected'));
    b.classList.add('selected');
    document.getElementById('input_'+qid).value = b.dataset.val;
  }));

  document.getElementById('resetBtn')?.addEventListener('click', ()=>{
    document.getElementById('fsForm').reset();
    app.querySelectorAll('.scale-btn.selected').forEach(b=>b.classList.remove('selected'));
    app.querySelectorAll('.err-msg').forEach(el=>{el.style.display='none';el.textContent='';});
    CURRENT_SUB_ID = 'sub_' + Date.now() + '_' + Math.random().toString(36).slice(2, 8);
    SUBMITTING = false;
    const sb = document.getElementById('submitBtn');
    sb.disabled = false; sb.textContent = s.submitButtonText || (isRtl?'إرسال الإجابة':'Submit');
    step = 0; showStep();
    document.getElementById('okCard').style.display = 'none';
    document.getElementById('fsForm').style.display = 'block';
  });

  document.getElementById('fsForm').addEventListener('submit', async function(e){
    e.preventDefault();
    if (SUBMITTING) return;
    const formErr = document.getElementById('formErr');
    formErr.style.display = 'none';
    let ok = true;
    cards.forEach(c=>{ if(!validateCard(c, isRtl)) ok=false; });
    if (!ok) {
      if (isStep) { const fi = cards.findIndex(c=>c.querySelector('.err-msg')?.style.display==='block'); if(fi>=0){step=fi;showStep();} }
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
      const uploadIds = [];
      for (const fi of Array.from(app.querySelectorAll('input[type=file]'))) {
        const qid = fi.dataset.qid;
        const statEl = document.getElementById('fstat_'+qid);
        const files = Array.from(fi.files || []);
        for (const f of files) {
          if (statEl) statEl.textContent = (isRtl?'جاري رفع: ':'Uploading: ') + f.name;
          const b64 = await readFileBase64(f);
          const upRes = await callGas('uploadAllowedFile', { formId: formId, submissionId: CURRENT_SUB_ID, questionId: qid, filename: f.name, base64: b64 });
          if (!upRes || !upRes.ok) throw new Error(upRes ? upRes.error : 'File upload failed');
          uploadIds.push(upRes.file_id);
        }
        if (files.length && statEl) statEl.textContent = (isRtl?'تم رفع ':'Uploaded ') + files.length + (isRtl?' ملفات ✓':' files ✓');
      }
      const answers = collectAnswers(s);
      const subRes = await callGas('submitResponse', {
        formId: formId, submissionId: CURRENT_SUB_ID,
        honeypot: document.getElementById('fsHp').value || '',
        answers: answers, uploadIds: uploadIds
      });
      if (!subRes || subRes.ok !== true || !subRes.receiptId) {
        throw new Error(subRes ? subRes.error : (isRtl?'لم يؤكد الخادم حفظ الإجابة.':'Server did not confirm submission.'));
      }
      document.getElementById('fsForm').style.display = 'none';
      document.getElementById('okCard').style.display = 'block';
      document.getElementById('rcpt').textContent = (isRtl?'رقم الإيصال المؤكد: ':'Receipt ID: ') + subRes.receiptId;
    } catch (err) {
      formErr.textContent = err && err.message ? err.message : String(err);
      formErr.style.display = 'block';
      SUBMITTING = false; submitBtn.disabled = false; submitBtn.textContent = s.submitButtonText || (isRtl?'إرسال الإجابة':'Submit');
    }
  });
}

function callGas(fn, payload){
  return new Promise((resolve, reject)=>{
    google.script.run.withSuccessHandler(resolve).withFailureHandler(reject)[fn](payload);
  });
}
function readFileBase64(file){
  return new Promise((resolve, reject)=>{
    const r = new FileReader();
    r.onload = ()=>resolve(String(r.result||'').split(',')[1] || '');
    r.onerror = ()=>reject(new Error('Failed to read file'));
    r.readAsDataURL(file);
  });
}
function collectAnswers(s){
  const out = {};
  (s.questions||[]).forEach(q=>{
    if (q.type==='SECTION' || q.type==='FILE_UPLOAD') return;
    if (q.type==='MULTIPLE_CHOICE') {
      const r = document.querySelector('input[type=radio][name="'+q.id+'"]:checked');
      if (r) out[q.id] = r.value==='__OTHER__' ? (document.getElementById('other_'+q.id)?.value || 'أخرى') : r.value;
    } else if (q.type==='CHECKBOXES') {
      out[q.id] = Array.from(document.querySelectorAll('input[type=checkbox][name="'+q.id+'"]:checked')).map(c=>c.value==='__OTHER__'?(document.getElementById('other_'+q.id)?.value||'أخرى'):c.value);
    } else {
      const el = document.getElementById('input_'+q.id);
      if (el) out[q.id] = el.value;
    }
  });
  return out;
}
function validateCard(card, isRtl){
  const err = card.querySelector('.err-msg');
  if (err) { err.style.display='none'; err.textContent=''; }
  const req = card.dataset.required==='true', type = card.dataset.type, qid = card.dataset.qid;
  let msg = '';
  if (type==='MULTIPLE_CHOICE') { if (req && !card.querySelector('input[type=radio]:checked')) msg = isRtl?'يرجى اختيار إجابة.':'Select an option.'; }
  else if (type==='CHECKBOXES') {
    const cnt = card.querySelectorAll('input[type=checkbox]:checked').length;
    const mn = Number(card.dataset.minc||0), mx = Number(card.dataset.maxc||0);
    if (req && cnt===0) msg = isRtl?'اختر خيارًا واحدًا على الأقل.':'Select at least one.';
    else if (mn>0 && cnt<mn) msg = (isRtl?'اختر على الأقل ':'Min ')+mn;
    else if (mx>0 && cnt>mx) msg = (isRtl?'الحد الأقصى ':'Max ')+mx;
  } else if (type==='FILE_UPLOAD') {
    const fi = card.querySelector('input[type=file]');
    const files = Array.from(fi?.files||[]);
    const maxF = Number(fi?.dataset?.maxfiles||3), maxMb = Number(fi?.dataset?.maxmb||10);
    const exts = (fi?.dataset?.exts||'').split(',').map(x=>x.trim().toUpperCase()).filter(Boolean);
    if (req && files.length===0) msg = isRtl?'يرجى إرفاق ملف.':'Attach a file.';
    else if (files.length>maxF) msg = (isRtl?'الحد الأقصى للملفات: ':'Max files: ')+maxF;
    else {
      for (const f of files) {
        const ext = (f.name.split('.').pop()||'').toUpperCase();
        if (exts.length && !exts.includes(ext)) msg = (isRtl?'امتداد غير مسموح: ':'Disallowed: ')+ext;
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
    } else if (val && type==='NUMBER') {
      const n = Number(val);
      if (isNaN(n)) msg = isRtl?'أدخل رقمًا صحيحًا.':'Invalid number.';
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
