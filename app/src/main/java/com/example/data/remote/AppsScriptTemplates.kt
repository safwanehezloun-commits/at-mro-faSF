package com.example.data.remote

/**
 * Production-ready Google Apps Script backend kit aligned with FormStudio PDF Section 12 & 14.
 * Users can inspect and one-tap copy these files directly from their phone into script.google.com.
 */
object AppsScriptTemplates {

    val codeGs: String = """
/**
 * FormStudio Backend (Code.gs) — MVP v1.0
 * Separate Spreadsheet per Form + Separate Drive Folder per Form
 * Script Properties required:
 *   ROOT_FOLDER_ID  -> Google Drive folder ID for FormStudio
 *   REGISTRY_SHEET_ID -> Metadata-only Registry spreadsheet ID
 *   ADMIN_TOKEN -> Strong random secret matching the Android app Settings
 */

const ALLOWED_EXTS = ['PDF','DOCX','XLSX','PPTX','JPG','PNG','TXT','CSV'];
const BLOCKED_EXTS = ['EXE','APK','SH','JS','BAT','CMD','MSI','PS1','DLL','JAR'];
const MAX_FILE_BYTES = 10 * 1024 * 1024;
const MAX_FILES_PER_FIELD = 3;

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
    sh.appendRow(['form_id','title','status','folder_id','sheet_id','schema_version','updated_at']);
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
    return HtmlService.createHtmlOutput('<h2>FormStudio Web Engine</h2><p>Append ?f=FORM_ID to open a published form.</p>')
      .setTitle('FormStudio');
  }
  const tpl = HtmlService.createTemplateFromFile('Index');
  tpl.formId = formId;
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
        return jsonOk_({ message: 'Connected to FormStudio Apps Script backend.' });
      case 'publish':
        return jsonOk_(publishForm_(body));
      case 'setStatus':
        return jsonOk_(setFormStatus_(body.formId, body.status));
      case 'stats':
        return jsonOk_(getFormStats_(body.formId));
      default:
        return jsonErr_('Unsupported action: ' + action);
    }
  } catch (err) {
    return jsonErr_(err && err.message ? err.message : 'Internal server error');
  }
}

function getPublishedForm(formId) {
  const rec = findRegistryRow_(formId);
  if (!rec) return { ok: false, error: 'النموذج غير موجود.' };
  if (rec.status !== 'PUBLISHED') return { ok: false, error: 'هذا النموذج متوقف مؤقتًا.' };
  const folder = DriveApp.getFolderById(rec.folderId);
  const files = folder.getFilesByName('schema.json');
  if (!files.hasNext()) return { ok: false, error: 'ملف تعريف النموذج مفقود.' };
  const schema = JSON.parse(files.next().getBlob().getDataAsString('UTF-8'));
  return { ok: true, schema: schema };
}

function submitResponse(payload) {
  const lock = LockService.getScriptLock();
  lock.waitLock(15000);
  try {
    if (payload && payload.honeypot) return { ok: false, error: 'Rejected spam request.' };
    const formId = String(payload.formId || '');
    const submissionId = String(payload.submissionId || Utilities.getUuid());
    const rec = findRegistryRow_(formId);
    if (!rec || rec.status !== 'PUBLISHED') return { ok: false, error: 'النموذج غير متاح لاستقبال الردود.' };

    const ss = SpreadsheetApp.openById(rec.sheetId);
    const respSheet = ss.getSheetByName('Responses');
    // Idempotency check (prevent duplicate submission_id)
    const lastRow = respSheet.getLastRow();
    if (lastRow > 1) {
      const ids = respSheet.getRange(2, 1, lastRow - 1, 1).getValues().flat();
      if (ids.indexOf(submissionId) !== -1) {
        return { ok: true, receiptId: submissionId, duplicate: true };
      }
    }

    const uploads = payload.uploads || [];
    respSheet.appendRow([
      submissionId,
      new Date().toISOString(),
      formId,
      rec.schemaVersion,
      '',
      JSON.stringify(payload.answers || {}),
      uploads.length,
      'accepted'
    ]);
    return { ok: true, receiptId: submissionId };
  } finally {
    lock.releaseLock();
  }
}

function uploadAllowedFile(payload) {
  const rec = findRegistryRow_(payload.formId);
  if (!rec || rec.status !== 'PUBLISHED') throw new Error('Form is not accepting uploads.');
  const safeName = String(payload.filename || 'file').replace(/[^a-zA-Z0-9._-\u0600-\u06FF]/g, '_');
  const ext = (safeName.split('.').pop() || '').toUpperCase();
  if (BLOCKED_EXTS.indexOf(ext) !== -1 || ALLOWED_EXTS.indexOf(ext) === -1) {
    throw new Error('File extension not allowed: ' + ext);
  }
  const bytes = Utilities.base64Decode(String(payload.base64 || ''));
  if (bytes.length > MAX_FILE_BYTES) throw new Error('File exceeds 10 MB limit.');
  const formFolder = DriveApp.getFolderById(rec.folderId);
  let uploadsRoot = getOrCreateSubfolder_(formFolder, 'uploads');
  let subFolder = getOrCreateSubfolder_(uploadsRoot, String(payload.submissionId || 'misc'));
  const blob = Utilities.newBlob(bytes, payload.mimeType || 'application/octet-stream', safeName);
  const saved = subFolder.createFile(blob);

  const ss = SpreadsheetApp.openById(rec.sheetId);
  ss.getSheetByName('Uploads').appendRow([
    saved.getId(), payload.submissionId, payload.questionId, safeName,
    saved.getMimeType(), bytes.length, saved.getUrl(), new Date().toISOString()
  ]);
  return { file_id: saved.getId(), filename: safeName, size_bytes: bytes.length, mime_type: saved.getMimeType() };
}

function publishForm_(body) {
  const formId = String(body.formId || '').trim();
  if (!formId) throw new Error('Missing formId');
  const schema = body.schema || {};
  const title = String(body.title || schema.title || 'Untitled Form');
  const props = PropertiesService.getScriptProperties();
  const root = DriveApp.getFolderById(props.getProperty('ROOT_FOLDER_ID'));
  const formsRoot = getOrCreateSubfolder_(root, 'Forms');
  let rec = findRegistryRow_(formId);

  let folder, ss, version = 1;
  if (!rec) {
    folder = formsRoot.createFolder(formId);
    getOrCreateSubfolder_(folder, 'uploads');
    ss = SpreadsheetApp.create('FormStudio_' + title.slice(0, 40));
    const rSheet = ss.getActiveSheet();
    rSheet.setName('Responses');
    rSheet.appendRow(['submission_id','submitted_at','form_id','schema_version','respondent_ref','answers_json','upload_count','status']);
    const uSheet = ss.insertSheet('Uploads');
    uSheet.appendRow(['file_id','submission_id','question_id','filename','mime_type','size_bytes','drive_url','uploaded_at']);
    DriveApp.getFileById(ss.getId()).moveTo(folder);
    const reg = SpreadsheetApp.openById(props.getProperty('REGISTRY_SHEET_ID')).getSheetByName('Registry');
    reg.appendRow([formId, title, 'PUBLISHED', folder.getId(), ss.getId(), version, new Date().toISOString()]);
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
}

function setFormStatus_(formId, status) {
  const rec = findRegistryRow_(formId);
  if (!rec) throw new Error('Form not found');
  updateRegistryRow_(rec.rowIndex, rec.title, status === 'PAUSED' ? 'PAUSED' : 'PUBLISHED', rec.schemaVersion);
  return { status: status };
}

function getFormStats_(formId) {
  const rec = findRegistryRow_(formId);
  if (!rec) throw new Error('Form not found');
  const ss = SpreadsheetApp.openById(rec.sheetId);
  const rSheet = ss.getSheetByName('Responses');
  const uSheet = ss.getSheetByName('Uploads');
  const rValues = rSheet.getDataRange().getValues();
  const count = Math.max(0, rValues.length - 1);
  const lastAt = count > 0 ? String(rValues[rValues.length - 1][1]) : null;
  const uValues = uSheet.getDataRange().getValues();
  const uploads = [];
  for (let i = 1; i < Math.min(uValues.length, 51); i++) {
    uploads.push({
      file_id: uValues[i][0], submission_id: uValues[i][1], filename: uValues[i][3],
      mime_type: uValues[i][4], size_bytes: uValues[i][5], drive_url: uValues[i][6], uploaded_at: String(uValues[i][7])
    });
  }
  return { responseCount: count, lastSubmissionAt: lastAt, uploads: uploads };
}

function assertAdmin_(token) {
  const expected = PropertiesService.getScriptProperties().getProperty('ADMIN_TOKEN') || '';
  if (!expected || String(token || '') !== expected) throw new Error('Unauthorized ADMIN_TOKEN');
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
  sh.getRange(rowIdx, 2, 1, 2).setValues([[title, status]]);
  sh.getRange(rowIdx, 6, 1, 2).setValues([[ver, new Date().toISOString()]]);
}
function getOrCreateSubfolder_(parent, name) {
  const it = parent.getFoldersByName(name);
  return it.hasNext() ? it.next() : parent.createFolder(name);
}
function jsonOk_(obj) {
  return ContentService.createTextOutput(JSON.stringify(Object.assign({ ok: true }, obj))).setMimeType(ContentService.MimeType.JSON);
}
function jsonErr_(msg) {
  return ContentService.createTextOutput(JSON.stringify({ ok: false, error: msg })).setMimeType(ContentService.MimeType.JSON);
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
  body { font-family: system-ui, -apple-system, sans-serif; background:#F6F9FB; color:#0F172A; margin:0; padding:16px; }
  .card { max-width:720px; margin:0 auto 14px auto; background:#fff; border-radius:14px; padding:22px; border:1px solid #CBD8E0; }
  .btn { background:#0B4F6C; color:#fff; border:none; border-radius:12px; padding:13px 22px; font-weight:700; width:100%; cursor:pointer; }
  input, textarea, select { width:100%; box-sizing:border-box; padding:11px; border:1px solid #CBD8E0; border-radius:10px; margin-top:6px; font-family:inherit; }
</style>
</head>
<body>
<div id="app" class="card">جاري تحميل النموذج...</div>
<script>
const FORM_ID = '<?= formId ?>';
function esc(s){ const d=document.createElement('div'); d.textContent=s||''; return d.innerHTML; }
google.script.run.withSuccessHandler(function(res){
  const app = document.getElementById('app');
  if (!res || !res.ok) { app.innerHTML = '<h3>' + esc(res ? res.error : 'خطأ في التحميل') + '</h3>'; return; }
  const s = res.schema;
  document.documentElement.dir = (s.direction === 'LTR') ? 'ltr' : 'rtl';
  document.title = s.title || 'FormStudio';
  const primary = (s.theme && s.theme.primaryColorHex) || '#0B4F6C';
  let html = '<h1 style="margin-top:0;color:'+esc(primary)+'">' + esc(s.title) + '</h1><p>' + esc(s.description) + '</p><form id="f">';
  (s.questions || []).forEach(function(q){
    if (q.type === 'SECTION') { html += '<hr><h3>' + esc(q.title) + '</h3>'; return; }
    html += '<div style="margin:16px 0"><label><b>' + esc(q.title) + (q.required ? ' *' : '') + '</b></label>';
    if (q.type === 'PARAGRAPH') html += '<textarea name="'+esc(q.id)+'" '+(q.required?'required':'')+'></textarea>';
    else if (q.type === 'NUMBER') html += '<input type="number" name="'+esc(q.id)+'" '+(q.required?'required':'')+'>';
    else if (q.type === 'DROPDOWN') {
      html += '<select name="'+esc(q.id)+'" '+(q.required?'required':'')+'><option value="">...</option>';
      (q.options||[]).forEach(function(o){ html += '<option>'+esc(o.label)+'</option>'; });
      html += '</select>';
    } else if (q.type === 'MULTIPLE_CHOICE') {
      (q.options||[]).forEach(function(o){ html += '<div><label><input type="radio" style="width:auto" name="'+esc(q.id)+'" value="'+esc(o.label)+'"> '+esc(o.label)+'</label></div>'; });
    } else if (q.type === 'CHECKBOXES') {
      (q.options||[]).forEach(function(o){ html += '<div><label><input type="checkbox" style="width:auto" name="'+esc(q.id)+'" value="'+esc(o.label)+'"> '+esc(o.label)+'</label></div>'; });
    } else if (q.type === 'FILE_UPLOAD') {
      html += '<input type="file" data-qid="'+esc(q.id)+'">';
    } else html += '<input type="text" name="'+esc(q.id)+'" '+(q.required?'required':'')+'>';
    html += '</div>';
  });
  html += '<button class="btn" style="background:'+esc(primary)+'" type="submit">' + esc(s.submitButtonText || 'إرسال') + '</button></form>';
  app.innerHTML = html;
  document.getElementById('f').addEventListener('submit', function(e){
    e.preventDefault();
    const data = {};
    new FormData(e.target).forEach(function(v, k){ data[k] = data[k] ? [].concat(data[k], v) : v; });
    const subId = 'sub_' + Date.now() + '_' + Math.random().toString(36).slice(2,7);
    google.script.run.withSuccessHandler(function(r){
      app.innerHTML = '<h2>✓ ' + esc(s.successMessage || 'تم الإرسال بنجاح!') + '</h2><p>ID: ' + esc(r.receiptId) + '</p>';
    }).submitResponse({ formId: FORM_ID, submissionId: subId, answers: data });
  });
}).getPublishedForm(FORM_ID);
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
