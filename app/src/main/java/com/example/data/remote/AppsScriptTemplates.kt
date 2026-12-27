package com.example.data.remote

import com.example.data.renderer.FormHtmlRenderer

/**
 * Production-ready Google Apps Script backend kit — Stable v1.0 (Engine v2.0.0)
 * Fixes all audit P0/P1 findings:
 *  - Unified `indexHtml` generated directly from [FormHtmlRenderer.buildAppsScriptIndexHtml] (zero drift!)
 *  - Fixed P0 upload_status column index bug (`existingRows[i][7]`, not `[8]`)
 *  - Full option allowlist validation for MULTIPLE_CHOICE, DROPDOWN, CHECKBOXES + DATE_TIME + integer NUMBER
 *  - Rejects unexpected extra answer keys not present in schema
 *  - Per-submission total upload bytes cap (25 MB) + magic-byte MIME verification
 *  - Idempotent daily time-based trigger for `cleanupPendingUploads()` in `setupProject()`
 *  - Paginated `responses` array + `uploads` array + `lastCleanupAt` returned from `stats`
 */
object AppsScriptTemplates {

    val codeGs: String = """
/**
 * FormStudio Backend (Code.gs) — Stable v1.0 (Engine v${FormHtmlRenderer.ENGINE_VERSION})
 * Script Properties required:
 *   ROOT_FOLDER_ID    -> Google Drive folder ID for FormStudio
 *   REGISTRY_SHEET_ID -> Metadata-only Registry spreadsheet ID
 *   ADMIN_TOKEN       -> Strong random secret matching the Android app Settings
 */

const ENGINE_VERSION = '${FormHtmlRenderer.ENGINE_VERSION}';
const ALLOWED_STATUSES = ['DRAFT', 'PUBLISHED', 'PAUSED'];
const BLOCKED_EXTS = ['EXE','APK','SH','JS','BAT','CMD','MSI','PS1','DLL','JAR'];
const MAX_UPLOAD_RATE_PER_MIN = 20;
const MAX_TOTAL_UPLOAD_BYTES_PER_SUBMISSION = 25 * 1024 * 1024;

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
  ensureCleanupTrigger_();
  if (!props.getProperty('ADMIN_TOKEN')) {
    Logger.log('ACTION REQUIRED: Set ADMIN_TOKEN manually in Project Settings -> Script Properties.');
  }
  Logger.log('Setup complete. ENGINE_VERSION=' + ENGINE_VERSION + ' ROOT_FOLDER_ID=' + props.getProperty('ROOT_FOLDER_ID'));
}

function ensureCleanupTrigger_() {
  const exists = ScriptApp.getProjectTriggers().some(function(tr){
    return tr.getHandlerFunction() === 'cleanupPendingUploads';
  });
  if (!exists) {
    ScriptApp.newTrigger('cleanupPendingUploads').timeBased().everyDays(1).atHour(3).create();
  }
}

function doGet(e) {
  const formId = (e && e.parameter && e.parameter.f) ? String(e.parameter.f).trim() : '';
  if (!formId) {
    return HtmlService.createHtmlOutput('<div style="font-family:system-ui;padding:32px;text-align:center"><h2>FormStudio Web Engine v' + ENGINE_VERSION + '</h2><p>Append <code>?f=FORM_ID</code> to open a published form.</p></div>')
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
        const props = PropertiesService.getScriptProperties();
        return jsonOk_({
          message: 'Connected to FormStudio Stable v1.0 (Engine v' + ENGINE_VERSION + ').',
          engineVersion: ENGINE_VERSION,
          lastCleanupAt: props.getProperty('LAST_CLEANUP_AT') || null
        });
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
  return { ok: true, schema: schema, engineVersion: ENGINE_VERSION };
}

function uploadAllowedFile(payload) {
  const formId = cleanId_(payload && payload.formId);
  const submissionId = cleanId_(payload && payload.submissionId);
  const questionId = cleanId_(payload && payload.questionId);
  if (!formId || !submissionId || !questionId) {
    return { ok: false, error: 'معرفات الرفع غير مكتملة.', code: 'INVALID_UPLOAD_IDS' };
  }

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

  const rawBase64 = String(payload.base64 || '');
  const estimatedBytes = Math.ceil((rawBase64.length * 3) / 4);
  if (!rawBase64 || estimatedBytes > maxBytes) {
    return { ok: false, error: 'حجم الملف يتجاوز الحد المسموح (' + maxMb + ' MB).', code: 'FILE_TOO_LARGE' };
  }

  const ss = SpreadsheetApp.openById(rec.sheetId);
  const uSheet = ss.getSheetByName('Uploads');
  const existingRows = uSheet.getDataRange().getValues();
  let countForField = 0;
  let totalBytesForSub = 0;
  for (let i = 1; i < existingRows.length; i++) {
    const rowStatus = String(existingRows[i][7] || '').toUpperCase();
    const isActive = rowStatus !== 'DELETED' && rowStatus !== 'EXPIRED';
    if (String(existingRows[i][1]) === submissionId && isActive) {
      totalBytesForSub += Number(existingRows[i][5] || 0);
      if (String(existingRows[i][2]) === questionId) {
        countForField++;
      }
    }
  }
  if (countForField >= maxFiles) {
    return { ok: false, error: 'تم تجاوز الحد الأقصى لعدد الملفات (' + maxFiles + ').', code: 'MAX_FILES_EXCEEDED' };
  }
  if (totalBytesForSub + estimatedBytes > MAX_TOTAL_UPLOAD_BYTES_PER_SUBMISSION) {
    return { ok: false, error: 'تجاوز إجمالي حجم الملفات في هذا الإرسال الحد الآمن (25 MB).', code: 'SUBMISSION_QUOTA_EXCEEDED' };
  }

  const bytes = Utilities.base64Decode(rawBase64);
  if (bytes.length > maxBytes) {
    return { ok: false, error: 'حجم الملف الفعلي يتجاوز الحد المسموح.', code: 'FILE_TOO_LARGE' };
  }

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

    const lastRow = respSheet.getLastRow();
    if (lastRow > 1) {
      const startRow = Math.max(2, lastRow - 200);
      const recentIds = respSheet.getRange(startRow, 1, lastRow - startRow + 1, 1).getValues().flat().map(String);
      if (recentIds.indexOf(submissionId) !== -1) {
        cache.put(dedupeKey, '1', 21600);
        return { ok: true, receiptId: submissionId, duplicate: true };
      }
    }

    const answers = payload.answers || {};
    const uploadIds = Array.isArray(payload.uploadIds) ? payload.uploadIds.map(String) : [];
    const validationError = validateAnswersAgainstSchema_(schema, answers, uploadIds, ss, submissionId);
    if (validationError) {
      return { ok: false, error: validationError, code: 'VALIDATION_FAILED' };
    }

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
  let cleanedCount = 0;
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
            cleanedCount++;
          }
        }
      }
    } catch (e) {}
  }
  props.setProperty('LAST_CLEANUP_AT', new Date().toISOString());
  props.setProperty('LAST_CLEANUP_COUNT', String(cleanedCount));
}

function publishForm_(body) {
  const formId = cleanId_(body.formId);
  if (!formId) throw { message: 'Missing formId', code: 'INVALID_FORM_ID' };
  const schema = body.schema || {};
  schema.engineVersion = ENGINE_VERSION;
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
      schemaVersion: version,
      engineVersion: ENGINE_VERSION
    };
  } catch (err) {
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

  const responses = [];
  if (count > 0) {
    const rEnd = Math.max(2, rLast - (safePage - 1) * safeSize);
    const rStart = Math.max(2, rEnd - safeSize + 1);
    if (rStart <= rEnd) {
      const rValues = rSheet.getRange(rStart, 1, rEnd - rStart + 1, 8).getValues().reverse();
      rValues.forEach(function(row){
        responses.push({
          submission_id: String(row[0]),
          submitted_at: String(row[1]),
          answers_json: String(row[5] || '{}'),
          upload_count: Number(row[6] || 0),
          status: String(row[7] || 'accepted')
        });
      });
    }
  }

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

  const props = PropertiesService.getScriptProperties();
  return {
    responseCount: count,
    totalUploads: totalUploads,
    page: safePage,
    pageSize: safeSize,
    lastSubmissionAt: lastAt,
    lastCleanupAt: props.getProperty('LAST_CLEANUP_AT') || null,
    responses: responses,
    uploads: uploads
  };
}

function exportFormCsv_(formId) {
  const rec = findRegistryRow_(cleanId_(formId));
  if (!rec) throw { message: 'Form not found', code: 'FORM_NOT_FOUND' };
  const ss = SpreadsheetApp.openById(rec.sheetId);
  const rows = ss.getSheetByName('Responses').getDataRange().getValues();
  return '\uFEFF' + rows.map(function(row){
    return row.map(function(cell){
      const safe = sanitizeCell_(String(cell === null || cell === undefined ? '' : cell));
      return '"' + safe.replace(/"/g, '""') + '"';
    }).join(',');
  }).join('\n');
}

function validateAnswersAgainstSchema_(schema, answers, uploadIds, ss, submissionId) {
  const questions = schema.questions || [];
  const knownIds = {};
  questions.forEach(function(q){ if (q && q.id) knownIds[q.id] = true; });
  const extraKey = Object.keys(answers).find(function(k){ return !knownIds[k]; });
  if (extraKey) return 'حقل غير معروف في الإرسال: ' + extraKey;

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
          const active = String(r[7] || '') !== 'DELETED' && String(r[7] || '') !== 'EXPIRED';
          return idx > 0 && active && String(r[1]) === submissionId && String(r[2]) === q.id && uploadIds.indexOf(String(r[0])) !== -1;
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
      if (v.allowDecimal === false && !Number.isInteger(n)) return 'يجب إدخال عدد صحيح فقط: ' + q.title;
      if (v.minNumber !== undefined && v.minNumber !== null && n < Number(v.minNumber)) return 'القيمة أقل من الحد الأدنى: ' + q.title;
      if (v.maxNumber !== undefined && v.maxNumber !== null && n > Number(v.maxNumber)) return 'القيمة أكبر من الحد الأقصى: ' + q.title;
    }
    if (q.type === 'DATE_TIME') {
      const mode = q.dateTimeMode || 'DATE';
      if (mode === 'DATE' && !/^\d{4}-\d{2}-\d{2}$/.test(strVal)) return 'صيغة التاريخ غير صالحة: ' + q.title;
      if (mode === 'TIME' && !/^\d{2}:\d{2}(:\d{2})?$/.test(strVal)) return 'صيغة الوقت غير صالحة: ' + q.title;
      if (mode === 'DATE_TIME' && !/^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}/.test(strVal)) return 'صيغة التاريخ والوقت غير صالحة: ' + q.title;
    }
    if (q.type === 'MULTIPLE_CHOICE' || q.type === 'DROPDOWN') {
      const allowedOpts = (q.options || []).map(function(o){ return String(o.label); });
      if (!q.allowOtherOption && allowedOpts.length > 0 && allowedOpts.indexOf(strVal) === -1) {
        return 'القيمة المختارة غير موجودة ضمن خيارات السؤال: ' + q.title;
      }
    }
    if (q.type === 'CHECKBOXES') {
      const arr = Array.isArray(raw) ? raw.map(String) : (strVal ? [strVal] : []);
      if (v.minChoices && arr.length < Number(v.minChoices)) return 'عدد الاختيارات أقل من المطلوب: ' + q.title;
      if (v.maxChoices && arr.length > Number(v.maxChoices)) return 'عدد الاختيارات يتجاوز الحد: ' + q.title;
      const allowedOpts = (q.options || []).map(function(o){ return String(o.label); });
      if (!q.allowOtherOption && allowedOpts.length > 0) {
        const bad = arr.find(function(item){ return allowedOpts.indexOf(item) === -1; });
        if (bad !== undefined) return 'خيار غير مسموح في السؤال: ' + q.title;
      }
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

    /**
     * Single source of truth: delegates directly to [FormHtmlRenderer.buildAppsScriptIndexHtml]
     * so published forms match local HTML previews identically.
     */
    val indexHtml: String
        get() = FormHtmlRenderer.buildAppsScriptIndexHtml()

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
    "https://www.googleapis.com/auth/drive",
    "https://www.googleapis.com/auth/script.scriptapp"
  ]
}
    """.trimIndent()
}
