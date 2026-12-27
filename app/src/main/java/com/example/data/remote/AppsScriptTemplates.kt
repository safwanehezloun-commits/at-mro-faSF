package com.example.data.remote

/**
 * Production-ready Google Apps Script backend kit — Stable v1.0
 * Closes all audit P0/P1 findings:
 *  - Unified HTML/CSS/JS renderer matching FormHtmlRenderer (all 5 templates, all 9 field types, full theme tokens)
 *  - Contextual CSS hex sanitization + HTML escaping + Formula Injection neutralization
 *  - Real Base64 file upload flow linked to submitResponse (PENDING -> LINKED) + cleanupPendingUploads()
 *  - Size check BEFORE base64Decode, per-question FileUploadPolicy enforcement, magic-byte MIME verification
 *  - Server-side schema validation + CacheService idempotency + honeypot + double-submit lock
 *  - Compensating rollback on publish failure + status enum allowlist + paginated stats + UTF-8 CSV export
 */
object AppsScriptTemplates {

    val codeGs: String = """
/**
 * FormStudio Backend (Code.gs) — Stable v1.0
 * Script Properties required:
 *   ROOT_FOLDER_ID    -> Google Drive folder ID for FormStudio
 *   REGISTRY_SHEET_ID -> Metadata-only Registry spreadsheet ID
 *   ADMIN_TOKEN       -> Strong random secret matching the Android app Settings
 */

const ALLOWED_STATUSES = ['DRAFT', 'PUBLISHED', 'PAUSED'];
const BLOCKED_EXTS = ['EXE','APK','SH','JS','BAT','CMD','MSI','PS1','DLL','JAR'];
const MAX_UPLOAD_RATE_PER_MIN = 20;

function setupProject() {
  const props = PropertiesService.getScriptProperties();
  if (!props.getProperty('ROOT_FOLDER_ID')) {
    const folder = DriveApp.createFolder('FormStudio');
    props.setProperty('ROOT_FOLDER_ID', folder.getId());
  }
  if (!props.getProperty('REGISTRY_SHEET_ID')) {
    const ss = SpreadsheetApp.create('FormStudio_Registry');
    const sh = ss.getActiveSheet();
    sh.setName('Registry');
    sh.appendRow(['form_id','title','status','folder_id','sheet_id','schema_version','created_at','updated_at']);
    props.setProperty('REGISTRY_SHEET_ID', ss.getId());
    const root = DriveApp.getFolderById(props.getProperty('ROOT_FOLDER_ID'));
    DriveApp.getFileById(ss.getId()).moveTo(root);
  }
  if (!props.getProperty('ADMIN_TOKEN')) {
    Logger.log('ACTION REQUIRED: Set ADMIN_TOKEN manually in Project Settings -> Script Properties.');
  }
  Logger.log('Setup complete. ROOT_FOLDER_ID=' + props.getProperty('ROOT_FOLDER_ID'));
}

function doGet(e) {
  const formId = (e && e.parameter && e.parameter.f) ? String(e.parameter.f).trim() : '';
  if (!formId) {
    return HtmlService.createHtmlOutput('<div style="font-family:system-ui;padding:32px;text-align:center"><h2>FormStudio Web Engine v1.0</h2><p>Append <code>?f=FORM_ID</code> to open a published form.</p></div>')
      .setTitle('FormStudio');
  }
  const tpl = HtmlService.createTemplateFromFile('Index');
  tpl.formId = formId.replace(/[^a-zA-Z0-9_-]/g, '');
  return tpl.evaluate()
    .setTitle('FormStudio Form')
    .addMetaTag('viewport', 'width=device-width, initial-scale=1');
}

function doPost(e) {
  try {
    const body = JSON.parse((e && e.postData && e.postData.contents) || '{}');
    const action = String(body.action || '');
    assertAdmin_(body.adminToken);

    switch (action) {
      case 'ping':
        return jsonOk_({ message: 'Connected to FormStudio Stable v1.0 backend.' });
      case 'publish':
        return jsonOk_(publishForm_(body));
      case 'setStatus':
        return jsonOk_(setFormStatus_(body.formId, body.status));
      case 'stats':
        return jsonOk_(getFormStats_(body.formId, body.page, body.pageSize));
      case 'exportCsv':
        return jsonOk_({ csv: exportFormCsv_(body.formId) });
      default:
        return jsonErr_('Unsupported action: ' + action, 'UNSUPPORTED_ACTION');
    }
  } catch (err) {
    return jsonErr_(err && err.message ? err.message : 'Internal server error', err && err.code ? err.code : 'SERVER_ERROR');
  }
}

function getPublishedForm(formId) {
  const cleanId = cleanId_(formId);
  const rec = findRegistryRow_(cleanId);
  if (!rec) return { ok: false, error: 'النموذج غير موجود.', code: 'FORM_NOT_FOUND' };
  if (rec.status !== 'PUBLISHED') return { ok: false, error: 'هذا النموذج متوقف مؤقتًا ولا يستقبل ردودًا.', code: 'FORM_PAUSED' };
  const schema = loadSchema_(rec.folderId);
  if (!schema) return { ok: false, error: 'ملف تعريف النموذج مفقود.', code: 'SCHEMA_MISSING' };
  return { ok: true, schema: schema };
}

function uploadAllowedFile(payload) {
  const formId = cleanId_(payload && payload.formId);
  const submissionId = cleanId_(payload && payload.submissionId);
  const questionId = cleanId_(payload && payload.questionId);
  if (!formId || !submissionId || !questionId) {
    return { ok: false, error: 'معرفات الرفع غير مكتملة.', code: 'INVALID_UPLOAD_IDS' };
  }

  // Per-form rate limit via CacheService
  checkRateLimit_('up_' + formId, MAX_UPLOAD_RATE_PER_MIN);

  const rec = findRegistryRow_(formId);
  if (!rec || rec.status !== 'PUBLISHED') {
    return { ok: false, error: 'النموذج لا يستقبل ملفات حاليًا.', code: 'FORM_PAUSED' };
  }
  const schema = loadSchema_(rec.folderId);
  if (!schema) return { ok: false, error: 'تعذر قراءة مخطط النموذج.', code: 'SCHEMA_MISSING' };

  const question = (schema.questions || []).find(function(q){ return q.id === questionId && q.type === 'FILE_UPLOAD'; });
  if (!question) {
    return { ok: false, error: 'حقل رفع الملفات غير موجود في النموذج.', code: 'INVALID_QUESTION' };
  }

  const policy = question.filePolicy || {};
  const maxFiles = Math.min(Math.max(Number(policy.maxFiles || 3), 1), 10);
  const maxMb = Math.min(Math.max(Number(policy.maxFileSizeMb || 10), 1), 25);
  const maxBytes = maxMb * 1024 * 1024;
  const allowedExts = (policy.allowedExtensions || ['PDF','DOCX','XLSX','PPTX','JPG','PNG','TXT','CSV'])
    .map(function(x){ return String(x).toUpperCase().trim(); })
    .filter(function(x){ return x && BLOCKED_EXTS.indexOf(x) === -1; });

  const safeName = String(payload.filename || 'file').replace(/[^a-zA-Z0-9._-\u0600-\u06FF]/g, '_').slice(0, 120);
  const ext = (safeName.split('.').pop() || '').toUpperCase();
  if (BLOCKED_EXTS.indexOf(ext) !== -1 || allowedExts.indexOf(ext) === -1) {
    return { ok: false, error: 'نوع الملف غير مسموح به: ' + ext, code: 'DISALLOWED_EXTENSION' };
  }

  // Enforce Base64 size BEFORE decoding to prevent memory exhaustion
  const rawBase64 = String(payload.base64 || '');
  const estimatedBytes = Math.ceil((rawBase64.length * 3) / 4);
  if (!rawBase64 || estimatedBytes > maxBytes) {
    return { ok: false, error: 'حجم الملف يتجاوز الحد المسموح (' + maxMb + ' MB).', code: 'FILE_TOO_LARGE' };
  }

  // Enforce maxFiles per submission & question
  const ss = SpreadsheetApp.openById(rec.sheetId);
  const uSheet = ss.getSheetByName('Uploads');
  const existingRows = uSheet.getDataRange().getValues();
  let countForField = 0;
  for (let i = 1; i < existingRows.length; i++) {
    if (String(existingRows[i][1]) === submissionId && String(existingRows[i][2]) === questionId && String(existingRows[i][8]) !== 'DELETED') {
      countForField++;
    }
  }
  if (countForField >= maxFiles) {
    return { ok: false, error: 'تم تجاوز الحد الأقصى لعدد الملفات (' + maxFiles + ').', code: 'MAX_FILES_EXCEEDED' };
  }

  const bytes = Utilities.base64Decode(rawBase64);
  if (bytes.length > maxBytes) {
    return { ok: false, error: 'حجم الملف الفعلي يتجاوز الحد المسموح.', code: 'FILE_TOO_LARGE' };
  }

  // Verify real file signature (magic bytes) instead of trusting client mimeType
  const verifiedMime = verifyMagicMime_(bytes, ext);
  if (!verifiedMime) {
    return { ok: false, error: 'محتوى الملف لا يطابق الامتداد المعلن (' + ext + ').', code: 'MIME_MISMATCH' };
  }

  const formFolder = DriveApp.getFolderById(rec.folderId);
  const uploadsRoot = getOrCreateSubfolder_(formFolder, 'uploads');
  const subFolder = getOrCreateSubfolder_(uploadsRoot, submissionId);
  const blob = Utilities.newBlob(bytes, verifiedMime, safeName);
  const saved = subFolder.createFile(blob);

  uSheet.appendRow([
    saved.getId(),
    submissionId,
    questionId,
    sanitizeCell_(safeName),
    verifiedMime,
    bytes.length,
    saved.getUrl(),
    'PENDING',
    new Date().toISOString()
  ]);

  return {
    ok: true,
    file_id: saved.getId(),
    question_id: questionId,
    filename: safeName,
    size_bytes: bytes.length,
    mime_type: verifiedMime
  };
}

function submitResponse(payload) {
  if (!payload || payload.honeypot) {
    return { ok: false, error: 'تم رفض الطلب.', code: 'SPAM_REJECTED' };
  }
  const formId = cleanId_(payload.formId);
  const submissionId = cleanId_(payload.submissionId || Utilities.getUuid());
  if (!formId || !submissionId) {
    return { ok: false, error: 'معرف النموذج أو الإرسال غير صالح.', code: 'INVALID_REQUEST' };
  }

  const cache = CacheService.getScriptCache();
  const dedupeKey = 'sub_' + formId + '_' + submissionId;
  if (cache.get(dedupeKey)) {
    return { ok: true, receiptId: submissionId, duplicate: true };
  }

  const lock = LockService.getScriptLock();
  if (!lock.tryLock(8000)) {
    return { ok: false, error: 'الخادم مشغول حاليًا، يرجى إعادة المحاولة خلال ثوانٍ.', code: 'RATE_LIMITED' };
  }
  try {
    const rec = findRegistryRow_(formId);
    if (!rec || rec.status !== 'PUBLISHED') {
      return { ok: false, error: 'النموذج غير متاح لاستقبال الردود.', code: 'FORM_PAUSED' };
    }
    const schema = loadSchema_(rec.folderId);
    if (!schema) {
      return { ok: false, error: 'تعذر قراءة بنية النموذج.', code: 'SCHEMA_MISSING' };
    }

    const ss = SpreadsheetApp.openById(rec.sheetId);
    const respSheet = ss.getSheetByName('Responses');

    // Bounded recent-row idempotency fallback if cache expired
    const lastRow = respSheet.getLastRow();
    if (lastRow > 1) {
      const startRow = Math.max(2, lastRow - 200);
      const recentIds = respSheet.getRange(startRow, 1, lastRow - startRow + 1, 1).getValues().flat().map(String);
      if (recentIds.indexOf(submissionId) !== -1) {
        cache.put(dedupeKey, '1', 21600);
        return { ok: true, receiptId: submissionId, duplicate: true };
      }
    }

    // Server-side schema-driven validation
    const answers = payload.answers || {};
    const uploadIds = Array.isArray(payload.uploadIds) ? payload.uploadIds.map(String) : [];
    const validationError = validateAnswersAgainstSchema_(schema, answers, uploadIds, ss, submissionId);
    if (validationError) {
      return { ok: false, error: validationError, code: 'VALIDATION_FAILED' };
    }

    // Sanitize all answer values against Formula Injection
    const safeAnswers = {};
    Object.keys(answers).forEach(function(k){
      const val = answers[k];
      if (Array.isArray(val)) safeAnswers[k] = val.map(function(v){ return sanitizeCell_(String(v)); });
      else safeAnswers[k] = sanitizeCell_(String(val));
    });

    const idempHash = Utilities.computeDigest(Utilities.DigestAlgorithm.SHA_256, formId + ':' + submissionId)
      .slice(0, 8).map(function(b){ return ('0' + (b & 0xFF).toString(16)).slice(-2); }).join('');

    respSheet.appendRow([
      submissionId,
      new Date().toISOString(),
      formId,
      rec.schemaVersion,
      '',
      JSON.stringify(safeAnswers),
      uploadIds.length,
      'accepted',
      idempHash
    ]);

    // Transition matching PENDING uploads to LINKED
    if (uploadIds.length > 0) {
      markUploadsLinked_(ss.getSheetByName('Uploads'), submissionId, uploadIds);
    }

    cache.put(dedupeKey, '1', 21600);
    return { ok: true, receiptId: submissionId };
  } finally {
    lock.releaseLock();
  }
}

function cleanupPendingUploads() {
  const props = PropertiesService.getScriptProperties();
  const regSheet = SpreadsheetApp.openById(props.getProperty('REGISTRY_SHEET_ID')).getSheetByName('Registry');
  const rows = regSheet.getDataRange().getValues();
  const cutoffMs = Date.now() - 24 * 60 * 60 * 1000;
  for (let i = 1; i < rows.length; i++) {
    const sheetId = String(rows[i][4] || '');
    if (!sheetId) continue;
    try {
      const ss = SpreadsheetApp.openById(sheetId);
      const uSheet = ss.getSheetByName('Uploads');
      if (!uSheet) continue;
      const uRows = uSheet.getDataRange().getValues();
      for (let r = 1; r < uRows.length; r++) {
        if (String(uRows[r][7]) === 'PENDING') {
          const ts = Date.parse(String(uRows[r][8] || ''));
          if (!isNaN(ts) && ts < cutoffMs) {
            try { DriveApp.getFileById(String(uRows[r][0])).setTrashed(true); } catch (e) {}
            uSheet.getRange(r + 1, 8).setValue('EXPIRED');
          }
        }
      }
    } catch (e) {}
  }
}

function publishForm_(body) {
  const formId = cleanId_(body.formId);
  if (!formId) throw { message: 'Missing formId', code: 'INVALID_FORM_ID' };
  const schema = body.schema || {};
  const title = String(body.title || schema.title || 'Untitled Form').slice(0, 180);
  const props = PropertiesService.getScriptProperties();
  const root = DriveApp.getFolderById(props.getProperty('ROOT_FOLDER_ID'));
  const formsRoot = getOrCreateSubfolder_(root, 'Forms');
  const rec = findRegistryRow_(formId);

  let folder = null, ss = null, createdNew = false, version = 1;
  try {
    if (!rec) {
      createdNew = true;
      folder = formsRoot.createFolder(formId);
      getOrCreateSubfolder_(folder, 'uploads');
      ss = SpreadsheetApp.create('FormStudio_' + title.slice(0, 40));
      const rSheet = ss.getActiveSheet();
      rSheet.setName('Responses');
      rSheet.appendRow(['submission_id','submitted_at','form_id','schema_version','respondent_ref','answers_json','upload_count','status','idempotency_key_hash']);
      const uSheet = ss.insertSheet('Uploads');
      uSheet.appendRow(['file_id','submission_id','question_id','filename','mime_type','size_bytes','drive_url','upload_status','uploaded_at']);
      DriveApp.getFileById(ss.getId()).moveTo(folder);
      const reg = SpreadsheetApp.openById(props.getProperty('REGISTRY_SHEET_ID')).getSheetByName('Registry');
      const nowIso = new Date().toISOString();
      reg.appendRow([formId, sanitizeCell_(title), 'PUBLISHED', folder.getId(), ss.getId(), version, nowIso, nowIso]);
    } else {
      folder = DriveApp.getFolderById(rec.folderId);
      ss = SpreadsheetApp.openById(rec.sheetId);
      version = Number(rec.schemaVersion || 1) + 1;
      updateRegistryRow_(rec.rowIndex, title, 'PUBLISHED', version);
    }

    const oldSchemas = folder.getFilesByName('schema.json');
    while (oldSchemas.hasNext()) oldSchemas.next().setTrashed(true);
    folder.createFile('schema.json', JSON.stringify(schema), MimeType.PLAIN_TEXT);

    const webAppUrl = ScriptApp.getService().getUrl();
    return {
      formId: formId,
      longUrl: webAppUrl + '?f=' + encodeURIComponent(formId),
      responseSheetUrl: ss.getUrl(),
      driveFolderUrl: folder.getUrl(),
      schemaVersion: version
    };
  } catch (err) {
    // Compensating rollback to avoid orphaned resources on partial publish failure
    if (createdNew) {
      if (ss) { try { DriveApp.getFileById(ss.getId()).setTrashed(true); } catch (e) {} }
      if (folder) { try { folder.setTrashed(true); } catch (e) {} }
    }
    throw { message: 'فشل النشر وتم التراجع عن الموارد الجزئية: ' + (err.message || err), code: 'PUBLISH_ROLLED_BACK' };
  }
}

function setFormStatus_(formId, status) {
  const safeStatus = String(status || '').toUpperCase();
  if (ALLOWED_STATUSES.indexOf(safeStatus) === -1) {
    throw { message: 'Invalid status value.', code: 'INVALID_STATUS' };
  }
  const rec = findRegistryRow_(cleanId_(formId));
  if (!rec) throw { message: 'Form not found', code: 'FORM_NOT_FOUND' };
  updateRegistryRow_(rec.rowIndex, rec.title, safeStatus, rec.schemaVersion);
  return { status: safeStatus };
}

function getFormStats_(formId, page, pageSize) {
  const rec = findRegistryRow_(cleanId_(formId));
  if (!rec) throw { message: 'Form not found', code: 'FORM_NOT_FOUND' };
  const safePage = Math.max(1, Number(page || 1));
  const safeSize = Math.min(100, Math.max(1, Number(pageSize || 25)));

  const ss = SpreadsheetApp.openById(rec.sheetId);
  const rSheet = ss.getSheetByName('Responses');
  const uSheet = ss.getSheetByName('Uploads');
  const rLast = rSheet.getLastRow();
  const count = Math.max(0, rLast - 1);
  const lastAt = count > 0 ? String(rSheet.getRange(rLast, 2).getValue()) : null;

  const uLast = uSheet.getLastRow();
  const totalUploads = Math.max(0, uLast - 1);
  const uploads = [];
  if (totalUploads > 0) {
    const startIdx = 2 + (safePage - 1) * safeSize;
    if (startIdx <= uLast) {
      const fetchRows = Math.min(safeSize, uLast - startIdx + 1);
      const uValues = uSheet.getRange(startIdx, 1, fetchRows, 9).getValues();
      uValues.forEach(function(row){
        uploads.push({
          file_id: row[0], submission_id: row[1], filename: row[3],
          mime_type: row[4], size_bytes: row[5], drive_url: row[6],
          upload_status: row[7] || 'LINKED', uploaded_at: String(row[8])
        });
      });
    }
  }
  return {
    responseCount: count,
    totalUploads: totalUploads,
    page: safePage,
    pageSize: safeSize,
    lastSubmissionAt: lastAt,
    uploads: uploads
  };
}

function exportFormCsv_(formId) {
  const rec = findRegistryRow_(cleanId_(formId));
  if (!rec) throw { message: 'Form not found', code: 'FORM_NOT_FOUND' };
  const ss = SpreadsheetApp.openById(rec.sheetId);
  const rows = ss.getSheetByName('Responses').getDataRange().getValues();
  return rows.map(function(row){
    return row.map(function(cell){
      const safe = sanitizeCell_(String(cell === null || cell === undefined ? '' : cell));
      return '"' + safe.replace(/"/g, '""') + '"';
    }).join(',');
  }).join('\n');
}

function validateAnswersAgainstSchema_(schema, answers, uploadIds, ss, submissionId) {
  const questions = schema.questions || [];
  for (let i = 0; i < questions.length; i++) {
    const q = questions[i];
    if (q.type === 'SECTION') continue;
    const raw = answers[q.id];
    const strVal = Array.isArray(raw) ? raw.join(',') : String(raw === undefined || raw === null ? '' : raw).trim();
    const v = q.validation || {};

    if (q.type === 'FILE_UPLOAD') {
      if (q.required) {
        const uRows = ss.getSheetByName('Uploads').getDataRange().getValues();
        const found = uRows.some(function(r, idx){
          return idx > 0 && String(r[1]) === submissionId && String(r[2]) === q.id && uploadIds.indexOf(String(r[0])) !== -1;
        });
        if (!found) return 'يرجى إرفاق ملف مطلوب للسؤال: ' + q.title;
      }
      continue;
    }

    if (q.required && !strVal) return 'الحقل مطلوب: ' + q.title;
    if (!strVal) continue;

    if (q.type === 'SHORT_ANSWER') {
      if (v.textFormat === 'EMAIL' && !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(strVal)) return 'صيغة بريد غير صالحة: ' + q.title;
      if (v.textFormat === 'URL' && !/^https?:\/\/.+/.test(strVal)) return 'صيغة رابط غير صالحة: ' + q.title;
    }
    if ((q.type === 'SHORT_ANSWER' || q.type === 'PARAGRAPH')) {
      if (v.minLength && strVal.length < Number(v.minLength)) return 'أقل من الطول المطلوب: ' + q.title;
      if (v.maxLength && strVal.length > Number(v.maxLength)) return 'أطول من الحد المسموح: ' + q.title;
    }
    if (q.type === 'NUMBER') {
      const n = Number(strVal);
      if (isNaN(n)) return 'يجب إدخال رقم: ' + q.title;
      if (v.minNumber !== undefined && v.minNumber !== null && n < Number(v.minNumber)) return 'القيمة أقل من الحد الأدنى: ' + q.title;
      if (v.maxNumber !== undefined && v.maxNumber !== null && n > Number(v.maxNumber)) return 'القيمة أكبر من الحد الأقصى: ' + q.title;
    }
    if (q.type === 'CHECKBOXES') {
      const arr = Array.isArray(raw) ? raw : (strVal ? [strVal] : []);
      if (v.minChoices && arr.length < Number(v.minChoices)) return 'عدد الاختيارات أقل من المطلوب: ' + q.title;
      if (v.maxChoices && arr.length > Number(v.maxChoices)) return 'عدد الاختيارات يتجاوز الحد: ' + q.title;
    }
    if (q.type === 'LINEAR_SCALE') {
      const n = Number(strVal);
      if (isNaN(n) || n < Number(q.scaleMin || 1) || n > Number(q.scaleMax || 5)) return 'قيمة المقياس خارج النطاق: ' + q.title;
    }
  }
  return null;
}

function markUploadsLinked_(uSheet, submissionId, uploadIds) {
  const rows = uSheet.getDataRange().getValues();
  for (let i = 1; i < rows.length; i++) {
    if (String(rows[i][1]) === submissionId && uploadIds.indexOf(String(rows[i][0])) !== -1) {
      uSheet.getRange(i + 1, 8).setValue('LINKED');
    }
  }
}

function verifyMagicMime_(bytes, ext) {
  const b = function(i){ return bytes.length > i ? (bytes[i] & 0xFF) : -1; };
  if (ext === 'PDF') return (b(0)===0x25 && b(1)===0x50 && b(2)===0x44 && b(3)===0x46) ? 'application/pdf' : null;
  if (ext === 'PNG') return (b(0)===0x89 && b(1)===0x50 && b(2)===0x4E && b(3)===0x47) ? 'image/png' : null;
  if (ext === 'JPG' || ext === 'JPEG') return (b(0)===0xFF && b(1)===0xD8 && b(2)===0xFF) ? 'image/jpeg' : null;
  if (ext === 'DOCX' || ext === 'XLSX' || ext === 'PPTX') return (b(0)===0x50 && b(1)===0x4B) ? 'application/zip' : null;
  if (ext === 'TXT' || ext === 'CSV') return ext === 'CSV' ? 'text/csv' : 'text/plain';
  return null;
}

function checkRateLimit_(key, maxPerMin) {
  const cache = CacheService.getScriptCache();
  const count = Number(cache.get(key) || '0');
  if (count >= maxPerMin) throw { message: 'تم تجاوز حد الطلبات مؤقتًا، يرجى المحاولة بعد دقيقة.', code: 'RATE_LIMITED' };
  cache.put(key, String(count + 1), 60);
}

function sanitizeCell_(s) {
  if (!s) return s;
  return /^[=+\-@\t\r]/.test(s) ? "'" + s : s;
}
function cleanId_(s) {
  return String(s || '').replace(/[^a-zA-Z0-9_-]/g, '');
}
function loadSchema_(folderId) {
  const files = DriveApp.getFolderById(folderId).getFilesByName('schema.json');
  return files.hasNext() ? JSON.parse(files.next().getBlob().getDataAsString('UTF-8')) : null;
}
function assertAdmin_(token) {
  const expected = PropertiesService.getScriptProperties().getProperty('ADMIN_TOKEN') || '';
  if (!expected || String(token || '') !== expected) throw { message: 'Unauthorized ADMIN_TOKEN', code: 'AUTH_FAILED' };
}
function findRegistryRow_(formId) {
  const sh = SpreadsheetApp.openById(PropertiesService.getScriptProperties().getProperty('REGISTRY_SHEET_ID')).getSheetByName('Registry');
  const rows = sh.getDataRange().getValues();
  for (let i = 1; i < rows.length; i++) {
    if (String(rows[i][0]) === String(formId)) {
      return { rowIndex: i + 1, formId: rows[i][0], title: rows[i][1], status: rows[i][2], folderId: rows[i][3], sheetId: rows[i][4], schemaVersion: rows[i][5] };
    }
  }
  return null;
}
function updateRegistryRow_(rowIdx, title, status, ver) {
  const sh = SpreadsheetApp.openById(PropertiesService.getScriptProperties().getProperty('REGISTRY_SHEET_ID')).getSheetByName('Registry');
  sh.getRange(rowIdx, 2, 1, 2).setValues([[sanitizeCell_(title), status]]);
  sh.getRange(rowIdx, 6, 1, 1).setValue(ver);
  sh.getRange(rowIdx, 8, 1, 1).setValue(new Date().toISOString());
}
function getOrCreateSubfolder_(parent, name) {
  const it = parent.getFoldersByName(name);
  return it.hasNext() ? it.next() : parent.createFolder(name);
}
function jsonOk_(obj) {
  return ContentService.createTextOutput(JSON.stringify(Object.assign({ ok: true }, obj))).setMimeType(ContentService.MimeType.JSON);
}
function jsonErr_(msg, code) {
  return ContentService.createTextOutput(JSON.stringify({ ok: false, error: msg, code: code || 'ERROR' })).setMimeType(ContentService.MimeType.JSON);
}
    """.trimIndent()

    val indexHtml: String = """
<!DOCTYPE html>
<html lang="ar" dir="rtl">
<head>
<meta charset="UTF-8">
<meta name="viewport" content="width=device-width, initial-scale=1.0">
<title>FormStudio</title>
<style>
  * { box-sizing: border-box; margin: 0; padding: 0; }
  body { font-family: system-ui, -apple-system, sans-serif; min-height: 100vh; padding: 16px; line-height: 1.6; }
  .container { margin: 0 auto 36px auto; }
  .hero-card, .q-card, .success-card { padding: 22px; margin-bottom: 16px; }
  .section-card { padding: 14px 18px; margin-bottom: 16px; border-inline-start: 4px solid var(--primary); background: rgba(11,79,108,0.08); }
  .q-label { display: block; font-weight: 700; margin-bottom: 6px; }
  .q-desc { font-size: 0.86em; opacity: 0.72; margin-bottom: 10px; }
  .req { color: var(--error); margin-inline-start: 4px; }
  input[type=text], input[type=email], input[type=url], input[type=number], input[type=date], input[type=time], input[type=datetime-local], textarea, select {
    width: 100%; padding: 12px 14px; border: 1.5px solid var(--border); background: #fff; color: var(--text); font-family: inherit; font-size: 0.96em;
  }
  textarea { min-height: 108px; resize: vertical; }
  .opt-row { display: flex; align-items: center; gap: 10px; padding: 10px 12px; border: 1px solid var(--border); margin-bottom: 8px; cursor: pointer; background: #fff; }
  .opt-row input { width: 18px; height: 18px; accent-color: var(--primary); }
  .scale-row { display: flex; gap: 6px; flex-wrap: wrap; }
  .scale-btn { flex: 1; min-width: 38px; padding: 10px 4px; border: 1.5px solid var(--border); background: #fff; font-weight: 700; cursor: pointer; }
  .scale-btn.selected { background: var(--primary); color: #fff; border-color: var(--primary); }
  .scale-labels { display: flex; justify-content: space-between; font-size: 0.8em; opacity: 0.7; margin-top: 6px; }
  .err-msg { color: var(--error); font-size: 0.84em; font-weight: 600; margin-top: 6px; display: none; }
  .progress-wrap { height: 7px; border-radius: 999px; background: rgba(148,163,184,0.35); overflow: hidden; margin-top: 12px; }
  .progress-bar { height: 100%; background: linear-gradient(90deg, var(--primary), var(--secondary)); }
  .actions { display: flex; gap: 10px; margin-top: 12px; }
  .btn { border: none; padding: 14px 22px; font-family: inherit; font-weight: 700; cursor: pointer; font-size: 1em; }
  .btn-primary { flex: 1; background: var(--primary); color: #fff; }
  .btn-primary:disabled { opacity: 0.55; cursor: not-allowed; }
  .btn-secondary { background: var(--surface); color: var(--text); border: 1.5px solid var(--border); }
  .hidden-step { display: none; }
  .hp-field { position: absolute; left: -9999px; opacity: 0; pointer-events: none; }
</style>
</head>
<body>
<div class="container" id="app"><div class="hero-card">جاري تحميل النموذج...</div></div>
<script>
const FORM_ID = '<?= formId ?>';
const MAX_UPLOAD_TRIES = 1;
let CURRENT_SUB_ID = 'sub_' + Date.now() + '_' + Math.random().toString(36).slice(2, 8);
let SUBMITTING = false;

function esc(s){ const d=document.createElement('div'); d.textContent=s==null?'':String(s); return d.innerHTML; }
function safeHex(h, fb){ return /^#[0-9A-Fa-f]{6}$/.test(String(h||'').trim()) ? String(h).trim() : fb; }
function safeWidth(w){ return w==='NARROW'?'560px':(w==='WIDE'?'920px':'720px'); }

google.script.run.withSuccessHandler(function(res){
  const app = document.getElementById('app');
  if (!res || !res.ok || !res.schema) {
    app.innerHTML = '<div class="hero-card"><h3>' + esc(res ? res.error : 'تعذر تحميل النموذج.') + '</h3></div>';
    return;
  }
  renderSchema(app, res.schema);
}).withFailureHandler(function(err){
  document.getElementById('app').innerHTML = '<div class="hero-card"><h3>خطأ في الاتصال بالخادم: ' + esc(err.message || err) + '</h3></div>';
}).getPublishedForm(FORM_ID);

function renderSchema(app, s) {
  const isRtl = s.direction !== 'LTR';
  document.documentElement.dir = isRtl ? 'rtl' : 'ltr';
  document.documentElement.lang = s.locale || (isRtl ? 'ar' : 'en');
  document.title = s.title || 'FormStudio';

  const t = s.theme || {};
  const primary = safeHex(t.primaryColorHex, '#0B4F6C');
  const secondary = safeHex(t.secondaryColorHex, '#0D9488');
  const bg = safeHex(t.backgroundColorHex, '#F6F9FB');
  const surface = safeHex(t.surfaceColorHex, '#FFFFFF');
  const text = safeHex(t.textColorHex, '#0F172A');
  const border = safeHex(t.borderColorHex, '#CBD8E0');
  const error = safeHex(t.errorColorHex, '#DC2626');
  const success = safeHex(t.successColorHex, '#059669');
  const radius = Math.min(Math.max(Number(t.cornerRadiusDp || 14), 0), 28);
  const spacing = Math.min(Math.max(Number(t.fieldSpacingDp || 16), 8), 32);
  const tpl = t.template || 'MINIMAL';
  const isStep = tpl === 'STEP_BY_STEP';
  const font = t.fontChoice === 'CAIRO' ? "'Cairo', system-ui, sans-serif" : (t.fontChoice === 'IBM_PLEX' ? "'IBM Plex Sans Arabic', system-ui, sans-serif" : "system-ui, sans-serif");

  const root = document.documentElement.style;
  root.setProperty('--primary', primary); root.setProperty('--secondary', secondary);
  root.setProperty('--bg', bg); root.setProperty('--surface', surface);
  root.setProperty('--text', text); root.setProperty('--border', border);
  root.setProperty('--error', error); root.setProperty('--success', success);

  document.body.style.fontFamily = font;
  document.body.style.color = text;
  document.body.style.fontSize = Math.min(Math.max(Number(t.bodySizeSp || 15), 13), 20) + 'px';
  document.body.style.background = tpl === 'GRADIENT' ? 'linear-gradient(135deg,'+primary+','+secondary+')'
    : (tpl === 'GLASS' ? 'radial-gradient(circle at top right,'+primary+'24,transparent 55%),'+bg : bg);
  app.style.maxWidth = safeWidth(t.pageWidth);

  const cardStyle = 'border-radius:'+radius+'px;margin-bottom:'+spacing+'px;background:'+(tpl==='GLASS'?'rgba(255,255,255,0.92)':surface)+';border:'+(tpl==='GRADIENT'?'none':'1px solid '+border)+';box-shadow:'+(tpl==='EDITORIAL'?'none':'0 8px 24px rgba(15,23,42,0.08)')+';';
  const inputStyle = 'border-radius:'+Math.max(4,radius-4)+'px;';

  let html = '<div class="hero-card" style="'+cardStyle+'border-top:5px solid '+primary+'">';
  html += '<h1 style="font-size:'+Math.min(Math.max(Number(t.titleSizeSp||26),18),38)+'px;margin-bottom:8px">'+esc(s.title)+'</h1>';
  if (s.description) html += '<p style="opacity:0.78;white-space:pre-wrap">'+esc(s.description)+'</p>';
  if (isStep) html += '<div class="progress-wrap"><div class="progress-bar" id="pBar" style="width:10%"></div></div>';
  html += '</div><form id="fsForm" novalidate><input type="text" name="_fs_hp" id="fsHp" class="hp-field" tabindex="-1" autocomplete="off">';

  (s.questions || []).forEach(function(q, idx){
    const qid = esc(q.id);
    if (q.type === 'SECTION') {
      html += '<div class="section-card step-item" data-qid="'+qid+'" data-type="SECTION" style="border-radius:'+radius+'px"><div class="q-label">'+esc(q.title)+'</div>'+(q.description?'<div class="q-desc">'+esc(q.description)+'</div>':'')+'</div>';
      return;
    }
    html += '<div class="q-card step-item" data-qid="'+qid+'" data-type="'+esc(q.type)+'" data-required="'+(q.required?'true':'false')+'" data-minc="'+Number((q.validation||{}).minChoices||0)+'" data-maxc="'+Number((q.validation||{}).maxChoices||0)+'" style="'+cardStyle+'">';
    html += '<label class="q-label" for="input_'+qid+'">'+(isStep?(idx+1)+'. ':'')+esc(q.title)+(q.required?'<span class="req">*</span>':'')+'</label>';
    if (q.description) html += '<div class="q-desc">'+esc(q.description)+'</div>';
    const v = q.validation || {};
    if (q.type === 'SHORT_ANSWER') {
      const it = v.textFormat==='EMAIL'?'email':(v.textFormat==='URL'?'url':'text');
      html += '<input id="input_'+qid+'" name="'+qid+'" type="'+it+'" style="'+inputStyle+'" data-format="'+esc(v.textFormat||'NONE')+'" placeholder="'+esc(q.placeholder||(isRtl?'اكتب إجابتك...':'Your answer...'))+'">';
    } else if (q.type === 'PARAGRAPH') {
      html += '<textarea id="input_'+qid+'" name="'+qid+'" style="'+inputStyle+'" placeholder="'+esc(q.placeholder||'')+'"></textarea>';
    } else if (q.type === 'NUMBER') {
      html += '<input id="input_'+qid+'" name="'+qid+'" type="number" step="'+(v.allowDecimal===false?'1':'any')+'" data-min="'+(v.minNumber??'')+'" data-max="'+(v.maxNumber??'')+'" style="'+inputStyle+'">';
    } else if (q.type === 'DATE_TIME') {
      const dt = q.dateTimeMode==='TIME'?'time':(q.dateTimeMode==='DATE_TIME'?'datetime-local':'date');
      html += '<input id="input_'+qid+'" name="'+qid+'" type="'+dt+'" style="'+inputStyle+'">';
    } else if (q.type === 'DROPDOWN') {
      html += '<select id="input_'+qid+'" name="'+qid+'" style="'+inputStyle+'"><option value="">'+(isRtl?'اختر...':'Choose...')+'</option>';
      (q.options||[]).forEach(function(o){ html += '<option value="'+esc(o.label)+'">'+esc(o.label)+'</option>'; });
      html += '</select>';
    } else if (q.type === 'MULTIPLE_CHOICE') {
      (q.options||[]).forEach(function(o,oi){ html += '<label class="opt-row" style="'+inputStyle+'"><input type="radio" name="'+qid+'" id="opt_'+qid+'_'+oi+'" value="'+esc(o.label)+'" data-jump="'+esc(o.goToSectionId||'')+'"><span>'+esc(o.label)+'</span></label>'; });
      if (q.allowOtherOption) html += '<label class="opt-row" style="'+inputStyle+'"><input type="radio" name="'+qid+'" value="__OTHER__"><span>'+(isRtl?'أخرى:':'Other:')+'</span><input type="text" id="other_'+qid+'" placeholder="..."></label>';
    } else if (q.type === 'CHECKBOXES') {
      (q.options||[]).forEach(function(o,oi){ html += '<label class="opt-row" style="'+inputStyle+'"><input type="checkbox" name="'+qid+'" id="opt_'+qid+'_'+oi+'" value="'+esc(o.label)+'"><span>'+esc(o.label)+'</span></label>'; });
      if (q.allowOtherOption) html += '<label class="opt-row" style="'+inputStyle+'"><input type="checkbox" name="'+qid+'" value="__OTHER__"><span>'+(isRtl?'أخرى:':'Other:')+'</span><input type="text" id="other_'+qid+'" placeholder="..."></label>';
    } else if (q.type === 'LINEAR_SCALE') {
      const mn = Number(q.scaleMin||1), mx = Number(q.scaleMax||5);
      html += '<input type="hidden" id="input_'+qid+'" name="'+qid+'" value=""><div class="scale-row">';
      for (let val=mn; val<=mx; val++) html += '<button type="button" class="scale-btn" style="'+inputStyle+'" data-qid="'+qid+'" data-val="'+val+'">'+val+'</button>';
      html += '</div><div class="scale-labels"><span>'+esc(q.scaleMinLabel||'')+'</span><span>'+esc(q.scaleMaxLabel||'')+'</span></div>';
    } else if (q.type === 'FILE_UPLOAD') {
      const p = q.filePolicy || {};
      const exts = (p.allowedExtensions||['PDF','DOCX','XLSX','PPTX','JPG','PNG','TXT','CSV']).join(',');
      html += '<input type="file" id="input_'+qid+'" name="'+qid+'" data-qid="'+qid+'" data-maxfiles="'+(p.maxFiles||3)+'" data-maxmb="'+(p.maxFileSizeMb||10)+'" data-exts="'+esc(exts)+'" '+((p.maxFiles||3)>1?'multiple':'')+'>';
      html += '<div id="fstat_'+qid+'" style="font-size:0.82em;opacity:0.75;margin-top:6px">'+(isRtl?'الحد الأقصى:':'Max:')+' '+(p.maxFiles||3)+' | '+(p.maxFileSizeMb||10)+' MB | '+esc(exts)+'</div>';
    }
    html += '<div class="err-msg"></div></div>';
  });

  html += '<div id="formErr" class="err-msg" style="margin-bottom:10px"></div>';
  html += '<div class="actions">';
  if (isStep) html += '<button type="button" class="btn btn-secondary" id="prevBtn" style="border-radius:'+radius+'px;display:none">'+(isRtl?'السابق':'Back')+'</button>';
  if (isStep) html += '<button type="button" class="btn btn-primary" id="nextBtn" style="border-radius:'+radius+'px">'+(isRtl?'التالي':'Next')+'</button>';
  html += '<button type="submit" class="btn btn-primary" id="submitBtn" style="border-radius:'+radius+'px;'+(isStep?'display:none':'')+'">'+esc(s.submitButtonText||(isRtl?'إرسال الإجابة':'Submit'))+'</button>';
  html += '</div></form>';
  html += '<div class="success-card" id="okCard" style="'+cardStyle+'border-top:5px solid '+success+';display:none;text-align:center"><h2 style="color:'+success+'">✓ '+esc(s.successMessage||(isRtl?'تم الإرسال بنجاح!':'Submitted!'))+'</h2><p id="rcpt" style="margin-top:8px;opacity:0.7"></p></div>';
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

    const submitBtn = document.getElementById('submitBtn');
    SUBMITTING = true; submitBtn.disabled = true; submitBtn.textContent = isRtl?'جاري الرفع والإرسال...':'Uploading & submitting...';

    try {
      const uploadIds = [];
      const fileInputs = Array.from(app.querySelectorAll('input[type=file]'));
      for (const fi of fileInputs) {
        const qid = fi.dataset.qid;
        const statEl = document.getElementById('fstat_'+qid);
        const files = Array.from(fi.files || []);
        for (const f of files) {
          if (statEl) statEl.textContent = (isRtl?'جاري رفع: ':'Uploading: ') + f.name;
          const b64 = await readFileBase64(f);
          const upRes = await callGas('uploadAllowedFile', { formId: FORM_ID, submissionId: CURRENT_SUB_ID, questionId: qid, filename: f.name, base64: b64 });
          if (!upRes || !upRes.ok) throw new Error(upRes ? upRes.error : 'File upload failed');
          uploadIds.push(upRes.file_id);
        }
        if (files.length && statEl) statEl.textContent = (isRtl?'تم رفع ':'Uploaded ') + files.length + (isRtl?' ملفات ✓':' files ✓');
      }

      const answers = collectAnswers(s);
      const subRes = await callGas('submitResponse', {
        formId: FORM_ID,
        submissionId: CURRENT_SUB_ID,
        honeypot: document.getElementById('fsHp').value || '',
        answers: answers,
        uploadIds: uploadIds
      });
      if (!subRes || subRes.ok !== true || !subRes.receiptId) {
        throw new Error(subRes ? subRes.error : (isRtl?'لم يؤكد الخادم حفظ الإجابة.':'Server did not confirm submission.'));
      }
      document.getElementById('fsForm').style.display = 'none';
      document.getElementById('okCard').style.display = 'block';
      document.getElementById('rcpt').textContent = (isRtl?'رقم الإيصال المؤكد: ':'Receipt ID: ') + subRes.receiptId;
    } catch (err) {
      formErr.textContent = err.message || String(err);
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
    }
  }
  if (msg && err) { err.textContent=msg; err.style.display='block'; return false; }
  return true;
}
</script>
</body>
</html>
    """.trimIndent()

    val manifestJson: String = """
{
  "timeZone": "UTC",
  "dependencies": {},
  "exceptionLogging": "STACKDRIVER",
  "runtimeVersion": "V8",
  "webapp": {
    "executeAs": "USER_DEPLOYING",
    "access": "ANYONE_ANONYMOUS"
  },
  "oauthScopes": [
    "https://www.googleapis.com/auth/spreadsheets",
    "https://www.googleapis.com/auth/drive"
  ]
}
    """.trimIndent()
}
