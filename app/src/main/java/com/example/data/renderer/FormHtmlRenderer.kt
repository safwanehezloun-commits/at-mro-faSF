package com.example.data.renderer

import com.example.core.security.UrlSecurity
import com.example.domain.model.DateTimeMode
import com.example.domain.model.FormQuestion
import com.example.domain.model.FormSchema
import com.example.domain.model.FormTemplateType
import com.example.domain.model.QuestionType
import com.example.domain.model.TextFormatType

/**
 * Generates the standalone XSS-safe HTML/CSS/JS FormStudio Web Engine.
 * Supports all 5 templates (Minimal, Glass, Gradient, Step-by-Step, Editorial),
 * all 9 question types + Sections, client-side validation, basic branching, RTL/LTR,
 * honeypot anti-spam, and dry-run local preview mode.
 */
object FormHtmlRenderer {

    fun renderPreviewHtml(schema: FormSchema, isPreviewMode: Boolean = true): String {
        val t = schema.theme
        val primary = UrlSecurity.sanitizeHexColor(t.primaryColorHex, "#0B4F6C")
        val secondary = UrlSecurity.sanitizeHexColor(t.secondaryColorHex, "#0D9488")
        val bg = UrlSecurity.sanitizeHexColor(t.backgroundColorHex, "#F6F9FB")
        val surface = UrlSecurity.sanitizeHexColor(t.surfaceColorHex, "#FFFFFF")
        val text = UrlSecurity.sanitizeHexColor(t.textColorHex, "#0F172A")
        val border = UrlSecurity.sanitizeHexColor(t.borderColorHex, "#CBD8E0")
        val error = UrlSecurity.sanitizeHexColor(t.errorColorHex, "#DC2626")
        val success = UrlSecurity.sanitizeHexColor(t.successColorHex, "#059669")
        val radius = t.cornerRadiusDp.coerceIn(0, 32)
        val spacing = t.fieldSpacingDp.coerceIn(8, 36)
        val maxWidth = t.pageWidth.cssMaxWidth
        val dir = schema.direction.htmlDir
        val isRtl = dir == "rtl"
        val isStepMode = t.template == FormTemplateType.STEP_BY_STEP
        val animCss = if (t.enableAnimations) "transition: all 0.22s ease;" else "transition: none;"

        val pageBgCss = when (t.template) {
            FormTemplateType.MINIMAL -> "background: $bg;"
            FormTemplateType.GLASS -> "background: radial-gradient(circle at top right, ${primary}28, transparent 55%), radial-gradient(circle at bottom left, ${secondary}28, transparent 55%), $bg;"
            FormTemplateType.GRADIENT -> "background: linear-gradient(135deg, $primary 0%, $secondary 100%);"
            FormTemplateType.STEP_BY_STEP -> "background: linear-gradient(180deg, ${primary}0F 0%, $bg 60%);"
            FormTemplateType.EDITORIAL -> "background: $bg; border-top: 6px solid $primary;"
        }

        val cardCss = when (t.template) {
            FormTemplateType.MINIMAL -> "background: $surface; border: 1px solid $border; box-shadow: 0 1px 3px rgba(15,23,42,0.05);"
            FormTemplateType.GLASS -> "background: rgba(255,255,255,0.90); border: 1.5px solid rgba(255,255,255,0.85); box-shadow: 0 10px 28px rgba(11,79,108,0.12);"
            FormTemplateType.GRADIENT -> "background: $surface; border: none; box-shadow: 0 18px 42px rgba(15,23,42,0.22);"
            FormTemplateType.STEP_BY_STEP -> "background: $surface; border: 1px solid $border; box-shadow: 0 10px 28px rgba(15,23,42,0.08);"
            FormTemplateType.EDITORIAL -> "background: $surface; border: none; border-bottom: 1px solid $border; box-shadow: none;"
        }

        val headerTextCss = if (t.template == FormTemplateType.EDITORIAL) {
            "font-size: ${(t.titleSizeSp + 6).coerceAtMost(40)}px; letter-spacing: -0.02em; border-inline-start: 4px solid $primary; padding-inline-start: 14px;"
        } else {
            "font-size: ${t.titleSizeSp.coerceIn(18, 36)}px;"
        }

        val questionsHtml = buildString {
            schema.questions.forEachIndexed { index, q ->
                append(renderQuestionHtml(q, index, isRtl, isStepMode, schema.questions))
            }
        }

        val safeTitle = UrlSecurity.escapeHtml(schema.title)
        val safeDesc = UrlSecurity.escapeHtml(schema.description)
        val safeSubmit = UrlSecurity.escapeHtml(schema.submitButtonText.ifBlank { if (isRtl) "إرسال" else "Submit" })
        val safeSuccess = UrlSecurity.escapeHtml(schema.successMessage.ifBlank { if (isRtl) "تم الإرسال بنجاح!" else "Submitted successfully!" })
        val previewBannerText = if (isRtl) "معاينة محلية تجريبية — لا يتم إرسال بيانات حقيقية" else "Local Preview — No real data is submitted"
        val prevText = if (isRtl) "السابق" else "Back"
        val nextText = if (isRtl) "التالي" else "Next"

        return """
<!DOCTYPE html>
<html lang="${UrlSecurity.escapeHtml(schema.locale)}" dir="$dir">
<head>
<meta charset="UTF-8">
<meta name="viewport" content="width=device-width, initial-scale=1.0">
<title>$safeTitle</title>
<style>
  * { box-sizing: border-box; margin: 0; padding: 0; }
  body {
    font-family: ${t.fontChoice.cssFamily};
    color: $text;
    $pageBgCss
    min-height: 100vh;
    padding: 16px;
    line-height: 1.6;
    font-size: ${t.bodySizeSp.coerceIn(13, 20)}px;
  }
  .preview-banner {
    max-width: $maxWidth;
    margin: 0 auto 12px auto;
    padding: 8px 14px;
    border-radius: 999px;
    background: #FEF3C7;
    color: #92400E;
    font-size: 12px;
    font-weight: 600;
    text-align: center;
    border: 1px solid #FCD34D;
  }
  .container {
    max-width: $maxWidth;
    margin: 0 auto 36px auto;
  }
  .hero-card {
    $cardCss
    border-radius: ${radius}px;
    padding: 24px 22px;
    margin-bottom: ${spacing}px;
    border-top: 5px solid $primary;
  }
  .hero-title {
    $headerTextCss
    font-weight: 700;
    color: $text;
    margin-bottom: 8px;
  }
  .hero-desc {
    color: #475569;
    font-size: 0.94em;
    white-space: pre-wrap;
  }
  .progress-wrap {
    margin-top: 16px;
    height: 7px;
    border-radius: 999px;
    background: ${border}88;
    overflow: hidden;
  }
  .progress-bar {
    height: 100%;
    width: 10%;
    background: linear-gradient(90deg, $primary, $secondary);
    border-radius: 999px;
    $animCss
  }
  .q-card {
    $cardCss
    border-radius: ${radius}px;
    padding: 20px;
    margin-bottom: ${spacing}px;
    $animCss
  }
  .q-card.hidden-step { display: none; }
  .section-card {
    background: ${primary}12;
    border-inline-start: 4px solid $primary;
    border-radius: ${radius}px;
    padding: 16px 18px;
    margin-bottom: ${spacing}px;
  }
  .q-label {
    display: block;
    font-weight: 700;
    font-size: 1.02em;
    margin-bottom: 6px;
  }
  .req-star { color: $error; margin-inline-start: 4px; }
  .q-desc {
    font-size: 0.86em;
    color: #64748B;
    margin-bottom: 12px;
  }
  .warning-pill {
    display: inline-block;
    margin-bottom: 10px;
    padding: 4px 10px;
    border-radius: 8px;
    background: #FEF3C7;
    color: #92400E;
    font-size: 12px;
  }
  input[type=text], input[type=email], input[type=url], input[type=number],
  input[type=date], input[type=time], input[type=datetime-local], textarea, select {
    width: 100%;
    padding: 12px 14px;
    border: 1.5px solid $border;
    border-radius: ${(radius - 4).coerceAtLeast(4)}px;
    font-family: inherit;
    font-size: 0.96em;
    color: $text;
    background: #FFFFFF;
    outline: none;
    $animCss
  }
  input:focus, textarea:focus, select:focus {
    border-color: $primary;
    box-shadow: 0 0 0 3px ${primary}22;
  }
  textarea { min-height: 110px; resize: vertical; }
  .opt-row {
    display: flex;
    align-items: center;
    gap: 10px;
    padding: 11px 12px;
    border: 1px solid $border;
    border-radius: ${(radius - 4).coerceAtLeast(4)}px;
    margin-bottom: 8px;
    cursor: pointer;
    background: #FFFFFF;
    $animCss
  }
  .opt-row:hover { border-color: $primary; background: ${primary}08; }
  .opt-row input { width: 18px; height: 18px; accent-color: $primary; }
  .scale-row {
    display: flex;
    justify-content: space-between;
    align-items: center;
    gap: 6px;
    flex-wrap: wrap;
    margin-top: 8px;
  }
  .scale-btn {
    flex: 1;
    min-width: 38px;
    padding: 10px 4px;
    border: 1.5px solid $border;
    border-radius: ${(radius - 4).coerceAtLeast(4)}px;
    background: #FFFFFF;
    color: $text;
    font-weight: 700;
    cursor: pointer;
    text-align: center;
    $animCss
  }
  .scale-btn.selected {
    background: $primary;
    color: #FFFFFF;
    border-color: $primary;
  }
  .scale-labels {
    display: flex;
    justify-content: space-between;
    font-size: 0.82em;
    color: #64748B;
    margin-top: 6px;
  }
  .file-box {
    border: 2px dashed $border;
    border-radius: ${(radius - 2).coerceAtLeast(6)}px;
    padding: 18px;
    text-align: center;
    background: ${bg}AA;
  }
  .file-meta { font-size: 0.8em; color: #64748B; margin-top: 6px; }
  .file-list { margin-top: 10px; text-align: start; font-size: 0.85em; }
  .err-msg {
    color: $error;
    font-size: 0.84em;
    font-weight: 600;
    margin-top: 8px;
    display: none;
  }
  .actions {
    display: flex;
    gap: 12px;
    justify-content: space-between;
    margin-top: 18px;
  }
  .btn {
    border: none;
    border-radius: ${radius}px;
    padding: 14px 24px;
    font-family: inherit;
    font-size: 1em;
    font-weight: 700;
    cursor: pointer;
    $animCss
  }
  .btn-primary {
    background: $primary;
    color: #FFFFFF;
    flex: 1;
    box-shadow: 0 6px 18px ${primary}33;
  }
  .btn-primary:hover { opacity: 0.94; transform: translateY(-1px); }
  .btn-secondary {
    background: $surface;
    color: $text;
    border: 1.5px solid $border;
  }
  .success-card {
    display: none;
    $cardCss
    border-radius: ${radius}px;
    padding: 36px 24px;
    text-align: center;
    border-top: 5px solid $success;
  }
  .success-icon {
    width: 60px; height: 60px; border-radius: 50%;
    background: ${success}1A; color: $success;
    display: inline-flex; align-items: center; justify-content: center;
    font-size: 30px; margin-bottom: 14px;
  }
  .hp-field { position: absolute; left: -9999px; opacity: 0; pointer-events: none; }
</style>
</head>
<body>
${if (isPreviewMode) """<div class="preview-banner">$previewBannerText</div>""" else ""}
<div class="container">
  <div class="hero-card">
    <h1 class="hero-title">$safeTitle</h1>
    ${if (safeDesc.isNotBlank()) """<p class="hero-desc">$safeDesc</p>""" else ""}
    ${if (isStepMode) """<div class="progress-wrap"><div class="progress-bar" id="progressBar"></div></div>""" else ""}
  </div>

  <form id="fsForm" novalidate>
    <input type="text" name="_fs_hp" class="hp-field" tabindex="-1" autocomplete="off">
    $questionsHtml
    <div class="actions">
      ${if (isStepMode) """<button type="button" class="btn btn-secondary" id="prevBtn" style="display:none">$prevText</button>""" else ""}
      ${if (isStepMode) """<button type="button" class="btn btn-primary" id="nextBtn">$nextText</button>""" else ""}
      <button type="submit" class="btn btn-primary" id="submitBtn" ${if (isStepMode) """style="display:none"""" else ""}>$safeSubmit</button>
    </div>
  </form>

  <div class="success-card" id="successCard">
    <div class="success-icon">✓</div>
    <h2 style="margin-bottom:8px;">$safeSuccess</h2>
    <p style="color:#64748B;font-size:0.9em;" id="receiptText"></p>
    <button type="button" class="btn btn-secondary" style="margin-top:20px" id="resetBtn">${if (isRtl) "إرسال رد آخر" else "Submit another"}</button>
  </div>
</div>

<script>
(function(){
  const form = document.getElementById('fsForm');
  const isStep = ${if (isStepMode) "true" else "false"};
  const isRtl = ${if (isRtl) "true" else "false"};
  const cards = Array.from(document.querySelectorAll('.step-item'));
  let currentStep = 0;

  // Linear scale interactive selection
  document.querySelectorAll('.scale-btn').forEach(btn => {
    btn.addEventListener('click', () => {
      const group = btn.dataset.qid;
      document.querySelectorAll('.scale-btn[data-qid="'+group+'"]').forEach(b => b.classList.remove('selected'));
      btn.classList.add('selected');
      const hidden = document.getElementById('input_' + group);
      if (hidden) hidden.value = btn.dataset.val;
    });
  });

  // File input preview & allowlist feedback
  document.querySelectorAll('input[type=file]').forEach(inp => {
    inp.addEventListener('change', () => {
      const listEl = document.getElementById('files_' + inp.dataset.qid);
      const allowed = (inp.dataset.exts || '').split(',').map(s => s.trim().toUpperCase()).filter(Boolean);
      const maxFiles = parseInt(inp.dataset.maxfiles || '3', 10);
      const maxMb = parseInt(inp.dataset.maxmb || '10', 10);
      const files = Array.from(inp.files || []);
      let html = '';
      if (files.length > maxFiles) {
        html += '<div style="color:$error">' + (isRtl ? 'تجاوزت الحد الأقصى لعدد الملفات' : 'Too many files selected') + ' ('+maxFiles+')</div>';
      }
      files.forEach(f => {
        const ext = (f.name.split('.').pop() || '').toUpperCase();
        const sizeMb = f.size / (1024*1024);
        const badExt = allowed.length && !allowed.includes(ext);
        const badSize = sizeMb > maxMb;
        const badge = (badExt || badSize) ? '❌ ' : '✅ ';
        html += '<div>' + badge + escapeText(f.name) + ' (' + sizeMb.toFixed(2) + ' MB)</div>';
      });
      if (listEl) listEl.innerHTML = html;
    });
  });

  function escapeText(str) {
    const d = document.createElement('div');
    d.textContent = str;
    return d.innerHTML;
  }

  function updateStepUI() {
    if (!isStep || cards.length === 0) return;
    cards.forEach((c, i) => c.classList.toggle('hidden-step', i !== currentStep));
    const prevBtn = document.getElementById('prevBtn');
    const nextBtn = document.getElementById('nextBtn');
    const submitBtn = document.getElementById('submitBtn');
    const bar = document.getElementById('progressBar');
    if (prevBtn) prevBtn.style.display = currentStep > 0 ? 'inline-block' : 'none';
    if (nextBtn) nextBtn.style.display = currentStep < cards.length - 1 ? 'inline-block' : 'none';
    if (submitBtn) submitBtn.style.display = currentStep === cards.length - 1 ? 'inline-block' : 'none';
    if (bar) bar.style.width = Math.round(((currentStep + 1) / cards.length) * 100) + '%';
  }

  function validateCard(card) {
    const err = card.querySelector('.err-msg');
    if (err) { err.style.display = 'none'; err.textContent = ''; }
    const req = card.dataset.required === 'true';
    const qtype = card.dataset.qtype;
    const qid = card.dataset.qid;
    let message = '';

    if (qtype === 'SHORT_ANSWER' || qtype === 'PARAGRAPH' || qtype === 'NUMBER' || qtype === 'DATE_TIME' || qtype === 'DROPDOWN' || qtype === 'LINEAR_SCALE') {
      const el = document.getElementById('input_' + qid);
      const val = el ? el.value.trim() : '';
      if (req && !val) message = isRtl ? 'هذا الحقل مطلوب.' : 'This field is required.';
      if (!message && val && qtype === 'SHORT_ANSWER') {
        const fmt = el.dataset.format;
        if (fmt === 'EMAIL' && !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(val)) message = isRtl ? 'أدخل بريدًا إلكترونيًا صحيحًا.' : 'Enter a valid email.';
        if (fmt === 'URL' && !/^https?:\/\/.+/.test(val)) message = isRtl ? 'أدخل رابطًا يبدأ بـ https:// أو http://' : 'Enter a valid URL.';
      }
      if (!message && val && qtype === 'NUMBER') {
        const n = parseFloat(val);
        const minN = el.dataset.min !== '' ? parseFloat(el.dataset.min) : null;
        const maxN = el.dataset.max !== '' ? parseFloat(el.dataset.max) : null;
        if (isNaN(n)) message = isRtl ? 'أدخل رقمًا صحيحًا.' : 'Enter a valid number.';
        else if (minN !== null && n < minN) message = (isRtl ? 'الحد الأدنى هو ' : 'Minimum is ') + minN;
        else if (maxN !== null && n > maxN) message = (isRtl ? 'الحد الأقصى هو ' : 'Maximum is ') + maxN;
      }
    } else if (qtype === 'MULTIPLE_CHOICE') {
      const checked = card.querySelector('input[type=radio]:checked');
      if (req && !checked) message = isRtl ? 'يرجى اختيار إجابة.' : 'Please select an option.';
    } else if (qtype === 'CHECKBOXES') {
      const checkedCount = card.querySelectorAll('input[type=checkbox]:checked').length;
      if (req && checkedCount === 0) message = isRtl ? 'يرجى اختيار خيار واحد على الأقل.' : 'Select at least one option.';
      const minC = parseInt(card.dataset.minchoices || '0', 10);
      const maxC = parseInt(card.dataset.maxchoices || '0', 10);
      if (!message && minC > 0 && checkedCount < minC) message = (isRtl ? 'اختر على الأقل ' : 'Select at least ') + minC;
      if (!message && maxC > 0 && checkedCount > maxC) message = (isRtl ? 'الحد الأقصى للاختيارات هو ' : 'Select at most ') + maxC;
    } else if (qtype === 'FILE_UPLOAD') {
      const fi = card.querySelector('input[type=file]');
      if (req && (!fi || !fi.files || fi.files.length === 0)) message = isRtl ? 'يرجى إرفاق ملف واحد على الأقل.' : 'Please attach a file.';
    }

    if (message && err) {
      err.textContent = message;
      err.style.display = 'block';
      return false;
    }
    return true;
  }

  if (isStep) {
    updateStepUI();
    document.getElementById('prevBtn')?.addEventListener('click', () => {
      if (currentStep > 0) { currentStep--; updateStepUI(); window.scrollTo({top:0, behavior:'smooth'}); }
    });
    document.getElementById('nextBtn')?.addEventListener('click', () => {
      if (!validateCard(cards[currentStep])) return;
      if (currentStep < cards.length - 1) { currentStep++; updateStepUI(); window.scrollTo({top:0, behavior:'smooth'}); }
    });
  }

  form.addEventListener('submit', (e) => {
    e.preventDefault();
    let ok = true;
    cards.forEach(c => { if (!validateCard(c)) ok = false; });
    if (!ok) {
      if (isStep) {
        const firstErrIdx = cards.findIndex(c => c.querySelector('.err-msg')?.style.display === 'block');
        if (firstErrIdx >= 0) { currentStep = firstErrIdx; updateStepUI(); }
      }
      return;
    }
    const receiptId = 'PREVIEW-' + Math.random().toString(36).slice(2, 8).toUpperCase();
    form.style.display = 'none';
    document.getElementById('successCard').style.display = 'block';
    document.getElementById('receiptText').textContent = (isRtl ? 'رقم الإيصال التجريبي: ' : 'Preview Receipt ID: ') + receiptId;
    window.scrollTo({top:0, behavior:'smooth'});
  });

  document.getElementById('resetBtn')?.addEventListener('click', () => {
    form.reset();
    document.querySelectorAll('.scale-btn.selected').forEach(b => b.classList.remove('selected'));
    document.querySelectorAll('.err-msg').forEach(el => { el.style.display = 'none'; el.textContent = ''; });
    document.querySelectorAll('.file-list').forEach(el => { el.innerHTML = ''; });
    currentStep = 0;
    updateStepUI();
    document.getElementById('successCard').style.display = 'none';
    form.style.display = 'block';
    window.scrollTo({top:0, behavior:'smooth'});
  });
})();
</script>
</body>
</html>
        """.trimIndent()
    }

    private fun renderQuestionHtml(
        q: FormQuestion,
        index: Int,
        isRtl: Boolean,
        isStepMode: Boolean,
        allQuestions: List<FormQuestion>
    ): String {
        val safeId = UrlSecurity.escapeHtml(q.id)
        val safeTitle = UrlSecurity.escapeHtml(q.title)
        val safeDesc = UrlSecurity.escapeHtml(q.description)
        val safePlaceholder = UrlSecurity.escapeHtml(q.placeholder)
        val reqStar = if (q.required) """<span class="req-star">*</span>""" else ""
        val warnHtml = q.importWarning?.takeIf { it.isNotBlank() }?.let {
            """<div class="warning-pill">⚠ ${UrlSecurity.escapeHtml(it)}</div>"""
        }.orEmpty()

        if (q.type == QuestionType.SECTION) {
            return """
            <div class="section-card step-item" data-qid="$safeId" data-qtype="SECTION" data-required="false">
              <div class="q-label">$safeTitle</div>
              ${if (safeDesc.isNotBlank()) """<div class="q-desc" style="margin-bottom:0">$safeDesc</div>""" else ""}
            </div>
            """.trimIndent()
        }

        val inputHtml = when (q.type) {
            QuestionType.SHORT_ANSWER -> {
                val inputType = when (q.validation.textFormat) {
                    TextFormatType.EMAIL -> "email"
                    TextFormatType.URL -> "url"
                    TextFormatType.NONE -> "text"
                }
                val minL = q.validation.minLength?.let { "minlength=\"$it\"" }.orEmpty()
                val maxL = q.validation.maxLength?.let { "maxlength=\"$it\"" }.orEmpty()
                """<input id="input_$safeId" type="$inputType" data-format="${q.validation.textFormat.name}" $minL $maxL placeholder="${safePlaceholder.ifBlank { if (isRtl) "اكتب إجابتك هنا..." else "Your answer..." }}">"""
            }
            QuestionType.PARAGRAPH -> {
                val maxL = q.validation.maxLength?.let { "maxlength=\"$it\"" }.orEmpty()
                """<textarea id="input_$safeId" $maxL placeholder="${safePlaceholder.ifBlank { if (isRtl) "اكتب إجابتك التفصيلية..." else "Long answer text..." }}"></textarea>"""
            }
            QuestionType.NUMBER -> {
                val step = if (q.validation.allowDecimal) "any" else "1"
                val min = q.validation.minNumber?.toString().orEmpty()
                val max = q.validation.maxNumber?.toString().orEmpty()
                """<input id="input_$safeId" type="number" step="$step" data-min="$min" data-max="$max" placeholder="${safePlaceholder.ifBlank { "0" }}">"""
            }
            QuestionType.DATE_TIME -> {
                val modeType = when (q.dateTimeMode) {
                    DateTimeMode.DATE -> "date"
                    DateTimeMode.TIME -> "time"
                    DateTimeMode.DATE_TIME -> "datetime-local"
                }
                """<input id="input_$safeId" type="$modeType">"""
            }
            QuestionType.MULTIPLE_CHOICE -> buildString {
                q.options.forEach { opt ->
                    append("""<label class="opt-row"><input type="radio" name="q_$safeId" value="${UrlSecurity.escapeHtml(opt.label)}"><span>${UrlSecurity.escapeHtml(opt.label)}</span></label>""")
                }
                if (q.allowOtherOption) {
                    append("""<label class="opt-row"><input type="radio" name="q_$safeId" value="__OTHER__"><span>${if (isRtl) "أخرى:" else "Other:"}</span><input type="text" id="other_$safeId" placeholder="..."></label>""")
                }
            }
            QuestionType.CHECKBOXES -> buildString {
                q.options.forEach { opt ->
                    append("""<label class="opt-row"><input type="checkbox" name="q_$safeId" value="${UrlSecurity.escapeHtml(opt.label)}"><span>${UrlSecurity.escapeHtml(opt.label)}</span></label>""")
                }
                if (q.allowOtherOption) {
                    append("""<label class="opt-row"><input type="checkbox" name="q_$safeId" value="__OTHER__"><span>${if (isRtl) "أخرى:" else "Other:"}</span><input type="text" id="other_$safeId" placeholder="..."></label>""")
                }
            }
            QuestionType.DROPDOWN -> buildString {
                append("""<select id="input_$safeId"><option value="">${if (isRtl) "اختر إجابة..." else "Choose..."}</option>""")
                q.options.forEach { opt ->
                    append("""<option value="${UrlSecurity.escapeHtml(opt.label)}">${UrlSecurity.escapeHtml(opt.label)}</option>""")
                }
                append("</select>")
            }
            QuestionType.LINEAR_SCALE -> buildString {
                append("""<input type="hidden" id="input_$safeId" value="">""")
                append("""<div class="scale-row">""")
                for (v in q.scaleMin..q.scaleMax) {
                    append("""<button type="button" class="scale-btn" data-qid="$safeId" data-val="$v">$v</button>""")
                }
                append("</div>")
                if (q.scaleMinLabel.isNotBlank() || q.scaleMaxLabel.isNotBlank()) {
                    append("""<div class="scale-labels"><span>${UrlSecurity.escapeHtml(q.scaleMinLabel)}</span><span>${UrlSecurity.escapeHtml(q.scaleMaxLabel)}</span></div>""")
                }
            }
            QuestionType.FILE_UPLOAD -> {
                val exts = q.filePolicy.allowedExtensions.joinToString(", ")
                val acceptAttr = q.filePolicy.allowedExtensions.joinToString(",") { ".${it.lowercase()}" }
                """
                <div class="file-box">
                  <input type="file" id="input_$safeId" name="$safeId" data-qid="$safeId" data-exts="${UrlSecurity.escapeHtml(q.filePolicy.allowedExtensions.joinToString(","))}" data-maxfiles="${q.filePolicy.maxFiles}" data-maxmb="${q.filePolicy.maxFileSizeMb}" accept="${UrlSecurity.escapeHtml(acceptAttr)}" ${if (q.filePolicy.maxFiles > 1) "multiple" else ""}>
                  <div class="file-meta">${if (isRtl) "الحد الأقصى:" else "Max:"} ${q.filePolicy.maxFiles} ${if (isRtl) "ملفات،" else "files,"} ${q.filePolicy.maxFileSizeMb} MB | $exts</div>
                  <div class="file-list" id="files_$safeId"></div>
                </div>
                """.trimIndent()
            }
            QuestionType.SECTION -> ""
        }

        val minChoices = q.validation.minChoices ?: 0
        val maxChoices = q.validation.maxChoices ?: 0

        return """
        <div class="q-card step-item" data-qid="$safeId" data-qtype="${q.type.name}" data-required="${q.required}" data-minchoices="$minChoices" data-maxchoices="$maxChoices">
          <label class="q-label" for="input_$safeId">${if (isStepMode) "${index + 1}. " else ""}$safeTitle$reqStar</label>
          ${if (safeDesc.isNotBlank()) """<div class="q-desc">$safeDesc</div>""" else ""}
          $warnHtml
          $inputHtml
          <div class="err-msg"></div>
        </div>
        """.trimIndent()
    }
}
