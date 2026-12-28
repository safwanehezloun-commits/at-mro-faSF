/**
 * FormStudio Backend (Code.gs) - Ultimate Stable Release (Engine v3.0.0)
 * Required Script Properties:
 *   ROOT_FOLDER_ID    -> Google Drive folder ID for FormStudio
 *   REGISTRY_SHEET_ID -> Metadata-only Registry spreadsheet ID
 *   ADMIN_TOKEN       -> Strong random secret matching Android app Settings
 *
 * Security Disclosure:
 *   Magic-byte MIME inspection and double-extension checks reduce spoofing risk,
 *   but Google Apps Script cannot run full antivirus/malware scanning.
 */

const ENGINE_VERSION = '3.0.0';
const MANIFEST_VERSION = 3;
const ALLOWED_STATUSES = ['DRAFT', 'PUBLISHED', 'PAUSED'];
const BLOCKED_EXTS = ['EXE','APK','SH','JS','BAT','CMD','MSI','PS1','DLL','JAR','VBS','HTA','PHP','PY','SCR','COM'];
const MAX_UPLOAD_RATE_PER_SESSION_MIN = 12;
const MAX_UPLOAD_RATE_PER_FORM_MIN = 80;
const DEFAULT_MAX_SUBMIT_RATE_PER_FORM_MIN = 120;
const MAX_SUBMIT_RATE_PER_FORM_DAY = 1000;
const MAX_SUBMIT_PAYLOAD_BYTES = 100 * 1024;
const MAX_ANSWER_LEN = 5000;
const MIN_FILL_TIME_MS = 1200;
const MAX_TOTAL_UPLOAD_BYTES_PER_SUBMISSION = 25 * 1024 * 1024;
const MAX_OTHER_TEXT_LEN = 200;

function assertOwnerContext_() {
  const active = String(Session.getActiveUser().getEmail() || '').trim().toLowerCase();
  const effective = String(Session.getEffectiveUser().getEmail() || '').trim().toLowerCase();
  if (!active || !effective || active !== effective) {
    throw { code: 'FORBIDDEN', message: 'Owner context required' };
  }
}

function setupProject() {
  assertOwnerContext_();
  const props = PropertiesService.getScriptProperties();
  if (!props.getProperty('ROOT_FOLDER_ID')) {
    const folder = DriveApp.createFolder('FormStudio');
    props.setProperty('ROOT_FOLDER_ID', folder.getId());
  }
  if (!props.getProperty('REGISTRY_SHEET_ID')) {
    const ss = SpreadsheetApp.create('FormStudio_Registry');
    const sh = ss.getActiveSheet();
    sh.setName('Registry');
    sh.appendRow(['form_id','title','status','folder_id','sheet_id','schema_version','created_at','updated_at','engine_version']);
    props.setProperty('REGISTRY_SHEET_ID', ss.getId());
    const root = DriveApp.getFolderById(props.getProperty('ROOT_FOLDER_ID'));
    DriveApp.getFileById(ss.getId()).moveTo(root);
  }
  ensureCleanupTrigger_();
  if (!props.getProperty('ADMIN_TOKEN')) {
    Logger.log('ACTION REQUIRED: Set ADMIN_TOKEN manually in Project Settings -> Script Properties.');
  }
  Logger.log('Setup complete. ENGINE_VERSION=' + ENGINE_VERSION + ' MANIFEST_VERSION=' + MANIFEST_VERSION);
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
    return HtmlService.createHtmlOutput(
      '<div style="font-family:system-ui;padding:32px;text-align:center">' +
      '<h2>FormStudio Web Engine v' + ENGINE_VERSION + ' (Manifest v' + MANIFEST_VERSION + ')</h2>' +
      '<p>Append <code>?f=FORM_ID</code> to open a published form.</p></div>'
    ).setTitle('FormStudio');
  }
  const tpl = HtmlService.createTemplateFromFile('Index');
  tpl.formId = cleanId_(formId);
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
          message: 'Connected to FormStudio Engine v' + ENGINE_VERSION + ' (Manifest v' + MANIFEST_VERSION + ').',
          engineVersion: ENGINE_VERSION,
          manifestVersion: MANIFEST_VERSION,
          lastCleanupAt: props.getProperty('LAST_CLEANUP_AT') || null
        });
      case 'publish':
        return jsonOk_(publishForm_(body));
      case 'rollback':
        return jsonOk_(rollbackRevision_(body.formId, Number(body.targetVersion || 0)));
      case 'listRevisions':
        return jsonOk_(listRevisions_(body.formId));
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
    return mapErrorResponse_(err);
  }
}

function getPublishedForm(formId) {
  const cleanId = cleanId_(formId);
  const rec = findRegistryRow_(cleanId);
  if (!rec) return { ok: false, error: 'Form not found.', code: 'FORM_NOT_FOUND' };
  if (rec.status !== 'PUBLISHED') return { ok: false, error: 'This form is paused and not accepting responses.', code: 'FORM_PAUSED' };
  const schema = loadSchema_(rec.folderId);
  if (!schema) return { ok: false, error: 'Form schema is missing.', code: 'SCHEMA_MISSING' };
  return { ok: true, schema: buildPublicSchema_(schema), engineVersion: ENGINE_VERSION, manifestVersion: MANIFEST_VERSION };
}

function buildPublicSchema_(schema) {
  const s = schema || {};
  const publicQuestions = (s.questions || []).map(function(q){
    if (!q) return null;
    const pub = {
      id: q.id,
      type: q.type,
      title: q.title,
      description: q.description || '',
      placeholder: q.placeholder || '',
      required: !!q.required,
      allowOtherOption: !!q.allowOtherOption
    };
    if (Array.isArray(q.options)) {
      pub.options = q.options.map(function(o){
        return { id: o.id, label: o.label, goToSectionId: o.goToSectionId || null };
      });
    }
    if (q.validation) pub.validation = q.validation;
    if (q.dateTimeMode) pub.dateTimeMode = q.dateTimeMode;
    if (q.scaleMin !== undefined) pub.scaleMin = q.scaleMin;
    if (q.scaleMax !== undefined) pub.scaleMax = q.scaleMax;
    if (q.scaleMinLabel) pub.scaleMinLabel = q.scaleMinLabel;
    if (q.scaleMaxLabel) pub.scaleMaxLabel = q.scaleMaxLabel;
    if (q.goToSectionId) pub.goToSectionId = q.goToSectionId;
    if (q.filePolicy) {
      pub.filePolicy = {
        maxFiles: q.filePolicy.maxFiles,
        maxFileSizeMb: q.filePolicy.maxFileSizeMb,
        allowedExtensions: q.filePolicy.allowedExtensions
      };
    }
    return pub;
  }).filter(Boolean);

  return {
    formId: s.formId,
    title: s.title,
    description: s.description || '',
    locale: s.locale || 'ar',
    direction: s.direction || 'RTL',
    submitButtonText: s.submitButtonText || '',
    successMessage: s.successMessage || '',
    theme: s.theme || {},
    engineVersion: ENGINE_VERSION,
    manifestVersion: MANIFEST_VERSION,
    publishedRevision: s.publishedRevision || 1,
    questions: publicQuestions
  };
}

function uploadAllowedFile(payload) {
  try {
    const formId = cleanId_(payload && payload.formId);
    const submissionId = cleanId_(payload && payload.submissionId);
    const questionId = cleanId_(payload && payload.questionId);
    if (!formId || !submissionId || !questionId) {
      return { ok: false, error: 'Incomplete upload identifiers.', code: 'INVALID_UPLOAD_IDS' };
    }

    // Multi-key rate limit: isolate individual abusive sessions from the whole form.
    checkRateLimit_('up_s_' + formId + '_' + submissionId.slice(0, 18), MAX_UPLOAD_RATE_PER_SESSION_MIN);
    checkRateLimit_('up_f_' + formId, MAX_UPLOAD_RATE_PER_FORM_MIN);

    const rec = findRegistryRow_(formId);
    if (!rec || rec.status !== 'PUBLISHED') {
      return { ok: false, error: 'This form is not accepting file uploads.', code: 'FORM_PAUSED' };
    }
    const schema = loadSchema_(rec.folderId);
    if (!schema) return { ok: false, error: 'Unable to read form schema.', code: 'SCHEMA_MISSING' };

    const question = (schema.questions || []).find(function(q){ return q.id === questionId && q.type === 'FILE_UPLOAD'; });
    if (!question) {
      return { ok: false, error: 'File upload field not found in schema.', code: 'INVALID_QUESTION' };
    }

    const policy = question.filePolicy || {};
    const maxFiles = Math.min(Math.max(Number(policy.maxFiles || 3), 1), 10);
    const maxMb = Math.min(Math.max(Number(policy.maxFileSizeMb || 10), 1), 25);
    const maxBytes = maxMb * 1024 * 1024;
    const allowedExts = (policy.allowedExtensions || ['PDF','DOCX','XLSX','PPTX','JPG','JPEG','PNG','TXT','CSV'])
      .map(function(x){ return String(x).toUpperCase().trim(); })
      .filter(function(x){ return x && BLOCKED_EXTS.indexOf(x) === -1; });

    const rawName = String(payload.filename || 'file').replace(/[^a-zA-Z0-9._\u0600-\u06FF\u0750-\u077F\u00C0-\u024F -]/g, '_').trim().slice(0, 120) || 'file';
    if (hasDoubleBlockedExtension_(rawName)) {
      return { ok: false, error: 'Filename contains a blocked double extension.', code: 'DOUBLE_EXTENSION_BLOCKED' };
    }
    const ext = (rawName.split('.').pop() || '').toUpperCase();
    const extAllowed = allowedExts.indexOf(ext) !== -1 ||
      (ext === 'JPEG' && allowedExts.indexOf('JPG') !== -1) ||
      (ext === 'JPG' && allowedExts.indexOf('JPEG') !== -1);
    if (!ext || BLOCKED_EXTS.indexOf(ext) !== -1 || !extAllowed) {
      return { ok: false, error: 'File type not allowed: ' + ext, code: 'DISALLOWED_EXTENSION' };
    }

    const rawBase64 = String(payload.base64 || '').replace(/\s+/g, '');
    if (!rawBase64) {
      return { ok: false, error: 'Uploaded file cannot be empty (0 bytes).', code: 'EMPTY_FILE' };
    }
    const estimatedBytes = Math.ceil((rawBase64.length * 3) / 4);
    if (estimatedBytes > maxBytes) {
      return { ok: false, error: 'File exceeds maximum allowed size (' + maxMb + ' MB).', code: 'FILE_TOO_LARGE' };
    }

    // Decode and verify magic bytes OUTSIDE the lock to minimize lock contention.
    const bytes = Utilities.base64Decode(rawBase64);
    if (!bytes || bytes.length === 0) {
      return { ok: false, error: 'Uploaded file cannot be empty (0 bytes).', code: 'EMPTY_FILE' };
    }
    if (bytes.length > maxBytes) {
      return { ok: false, error: 'Decoded file exceeds maximum allowed size.', code: 'FILE_TOO_LARGE' };
    }
    const verifiedMime = verifyMagicMime_(bytes, ext);
    if (!verifiedMime) {
      return { ok: false, error: 'File content does not match declared extension (' + ext + ').', code: 'MIME_MISMATCH' };
    }

    const ss = SpreadsheetApp.openById(rec.sheetId);
    const uSheet = ensureUploadsSheet_(ss);
    const opaqueToken = Utilities.getUuid().replace(/-/g, '') + Utilities.getUuid().replace(/-/g, '').slice(0, 8);
    const reservationId = 'res_' + Utilities.getUuid().slice(0, 12);
    let reservationRow = -1;

    // Short critical section: atomically check quota and write RESERVED row.
    const lock = LockService.getScriptLock();
    if (!lock.tryLock(6000)) {
      return { ok: false, error: 'Server is temporarily busy; retry in a few seconds.', code: 'RATE_LIMITED' };
    }
    try {
      const existingRows = uSheet.getDataRange().getValues();
      let countForField = 0;
      let totalBytesForSub = 0;
      for (let i = 1; i < existingRows.length; i++) {
        // upload_status is column 8 (0-based index 7)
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
        return { ok: false, error: 'Maximum file count exceeded (' + maxFiles + ').', code: 'MAX_FILES_EXCEEDED' };
      }
      if (totalBytesForSub + bytes.length > MAX_TOTAL_UPLOAD_BYTES_PER_SUBMISSION) {
        return { ok: false, error: 'Total upload size for this submission exceeds 25 MB.', code: 'SUBMISSION_QUOTA_EXCEEDED' };
      }
      uSheet.appendRow([
        reservationId,
        submissionId,
        questionId,
        sanitizeCell_(rawName),
        verifiedMime,
        bytes.length,
        '',
        'RESERVED',
        new Date().toISOString(),
        opaqueToken
      ]);
      reservationRow = uSheet.getLastRow();
    } finally {
      lock.releaseLock();
    }

    // Drive write happens OUTSIDE ScriptLock; compensate to DELETED on any failure.
    try {
      const formFolder = DriveApp.getFolderById(rec.folderId);
      const uploadsRoot = getOrCreateSubfolder_(formFolder, 'uploads');
      const subFolder = getOrCreateSubfolder_(uploadsRoot, submissionId);
      const blob = Utilities.newBlob(bytes, verifiedMime, rawName);
      const saved = subFolder.createFile(blob);

      uSheet.getRange(reservationRow, 1).setValue(saved.getId());
      uSheet.getRange(reservationRow, 7).setValue(saved.getUrl());
      uSheet.getRange(reservationRow, 8).setValue('PENDING');

      return {
        ok: true,
        file_id: saved.getId(),
        upload_token: opaqueToken,
        question_id: questionId,
        filename: rawName,
        size_bytes: bytes.length,
        mime_type: verifiedMime
      };
    } catch (driveErr) {
      try { uSheet.getRange(reservationRow, 8).setValue('DELETED'); } catch (e) {}
      return { ok: false, error: 'Failed to save file to Drive; reservation released.', code: 'UPLOAD_DRIVE_FAILED' };
    }
  } catch (err) {
    return mapErrorPayload_(err);
  }
}

function releaseUpload(payload) {
  try {
    const formId = cleanId_(payload && payload.formId);
    const submissionId = cleanId_(payload && payload.submissionId);
    const fileId = String((payload && payload.fileId) || '').trim();
    const token = String((payload && payload.token) || '').trim();
    if (!formId || !submissionId || !fileId || !token) {
      return { ok: false, error: 'Incomplete upload release payload.', code: 'INVALID_TOKEN' };
    }
    checkRateLimit_('rel_' + formId, 60);
    const rec = findRegistryRow_(formId);
    if (!rec) return { ok: false, error: 'Form not found.', code: 'FORM_NOT_FOUND' };
    const ss = SpreadsheetApp.openById(rec.sheetId);
    const uSheet = ensureUploadsSheet_(ss);
    const lock = LockService.getScriptLock();
    if (!lock.tryLock(5000)) {
      return { ok: false, error: 'Server is temporarily busy.', code: 'RATE_LIMITED' };
    }
    let released = false;
    try {
      const rows = uSheet.getDataRange().getValues();
      for (let i = 1; i < rows.length; i++) {
        if (String(rows[i][0]) === fileId &&
            String(rows[i][1]) === submissionId &&
            String(rows[i][9] || '') === token &&
            String(rows[i][7] || '').toUpperCase() === 'PENDING') {
          uSheet.getRange(i + 1, 8).setValue('DELETED');
          released = true;
          break;
        }
      }
    } finally {
      lock.releaseLock();
    }
    if (!released) {
      return { ok: false, error: 'Invalid upload token or already linked.', code: 'INVALID_TOKEN' };
    }
    try { DriveApp.getFileById(fileId).setTrashed(true); } catch (e) {}
    return { ok: true, released: true, file_id: fileId };
  } catch (err) {
    return mapErrorPayload_(err);
  }
}

function submitResponse(payload) {
  try {
    if (!payload || payload.honeypot) {
      recordRejectedAttempt_('spam_' + cleanId_(payload && payload.formId));
      return { ok: false, error: 'Request rejected.', code: 'SPAM_REJECTED' };
    }
    if (JSON.stringify(payload).length > MAX_SUBMIT_PAYLOAD_BYTES) {
      recordRejectedAttempt_('size_' + cleanId_(payload && payload.formId));
      return { ok: false, error: 'Submission payload exceeds 100 KB limit.', code: 'PAYLOAD_TOO_LARGE' };
    }
    const loadedAt = Number(payload.formLoadedAt || 0);
    if (loadedAt > 0) {
      const elapsed = Date.now() - loadedAt;
      if (elapsed >= 0 && elapsed < MIN_FILL_TIME_MS) {
        recordRejectedAttempt_('fast_' + cleanId_(payload && payload.formId));
        return { ok: false, error: 'Submission rejected: form submitted too quickly.', code: 'SPAM_REJECTED' };
      }
    }
    const formId = cleanId_(payload.formId);
    const submissionId = cleanId_(payload.submissionId || Utilities.getUuid());
    if (!formId || !submissionId) {
      return { ok: false, error: 'Invalid formId or submissionId.', code: 'INVALID_REQUEST' };
    }

    const cache = CacheService.getScriptCache();
    const compositeKey = formId + ':' + submissionId;
    const dedupeKey = 'sub_' + compositeKey;
    const cachedReceipt = cache.get(dedupeKey);
    if (cachedReceipt) {
      return { ok: true, receiptId: cachedReceipt, duplicate: true };
    }

    const rec = findRegistryRow_(formId);
    if (!rec || rec.status !== 'PUBLISHED') {
      return { ok: false, error: 'Form is not available to accept responses.', code: 'FORM_PAUSED' };
    }
    const schema = loadSchema_(rec.folderId);
    if (!schema) {
      return { ok: false, error: 'Unable to load form schema.', code: 'SCHEMA_MISSING' };
    }

    const ss = SpreadsheetApp.openById(rec.sheetId);
    const idempSheet = ensureIdempotencySheet_(ss);

    // F07: Check durable Idempotency BEFORE rate limits so saved retries never fail on cold cache.
    const preExistingReceipt = findIdempotencyReceipt_(idempSheet, compositeKey);
    if (preExistingReceipt) {
      cache.put(dedupeKey, preExistingReceipt, 21600);
      return { ok: true, receiptId: preExistingReceipt, duplicate: true };
    }

    const respSheet = ss.getSheetByName('Responses');
    const colsSheet = ensureColumnsSheet_(ss);
    const rawSheet = ensureRawSheet_(ss);
    const uSheet = ensureUploadsSheet_(ss);

    const answers = payload.answers || {};
    const answersOther = payload.answersOther || {};
    const rawTokens = Array.isArray(payload.uploadTokens) ? payload.uploadTokens : [];
    const uploadTokens = [];
    const seenTokenIds = {};
    rawTokens.forEach(function(tk) {
      if (!tk || typeof tk !== 'object') return;
      const fid = String(tk.fileId || '').trim();
      if (fid) {
        if (seenTokenIds[fid]) return;
        seenTokenIds[fid] = true;
      }
      uploadTokens.push(tk);
    });

    // F01: Validate payload BEFORE counting or enforcing valid-submission quotas.
    const validationError = validateAnswersAgainstSchema_(schema, answers, answersOther, uploadTokens, uSheet, submissionId);
    if (validationError) {
      recordRejectedAttempt_('sub_rej_d_' + formId);
      return { ok: false, error: validationError, code: 'VALIDATION_FAILED' };
    }

    // Short critical section covering durable idempotency re-check, valid-only quota check, and append.
    const lock = LockService.getScriptLock();
    if (!lock.tryLock(8000)) {
      return { ok: false, error: 'Server is currently busy; retry in a few seconds.', code: 'RATE_LIMITED' };
    }
    try {
      const existingReceipt = findIdempotencyReceipt_(idempSheet, compositeKey);
      if (existingReceipt) {
        cache.put(dedupeKey, existingReceipt, 21600);
        return { ok: true, receiptId: existingReceipt, duplicate: true };
      }

      assertDurableDailyQuotaAvailable_(formId, MAX_SUBMIT_RATE_PER_FORM_DAY);
      checkRateLimit_('sub_f_' + formId, resolveSubmitRateLimitMin_(schema));

      // Re-verify upload tokens inside lock if files are attached to guard against concurrent consume
      if (uploadTokens.length > 0) {
        const lockUploadErr = verifyUploadTokensPending_(uSheet, submissionId, uploadTokens);
        if (lockUploadErr) {
          return { ok: false, error: lockUploadErr, code: 'VALIDATION_FAILED' };
        }
      }

      // E02: Keep raw values intact in JSON (no leading apostrophe on +213... or -3.5)
      const rawAnswers = {};
      Object.keys(answers).forEach(function(k){
        const val = answers[k];
        if (Array.isArray(val)) rawAnswers[k] = val.map(function(v){ return String(v).slice(0, MAX_ANSWER_LEN); });
        else rawAnswers[k] = String(val === undefined || val === null ? '' : val).slice(0, MAX_ANSWER_LEN);
      });
      const rawOther = {};
      Object.keys(answersOther).forEach(function(k){
        const t = String(answersOther[k] || '').trim().slice(0, MAX_OTHER_TEXT_LEN);
        if (t) rawOther[k] = t;
      });

      const rawAnswersJson = JSON.stringify(rawAnswers);
      const rawOtherJson = Object.keys(rawOther).length > 0 ? JSON.stringify(rawOther) : '';
      const idempHash = Utilities.computeDigest(Utilities.DigestAlgorithm.SHA_256, compositeKey)
        .slice(0, 8).map(function(b){ return ('0' + (b & 0xFF).toString(16)).slice(-2); }).join('');
      const nowIso = new Date().toISOString();

      // E03: Sync readable per-question columns non-destructively and write cell-sanitized values
      const layout = syncQuestionColumns_(respSheet, colsSheet, schema);
      const row = new Array(layout.totalCols).fill('');
      if (layout.isLegacy) {
        row[0] = submissionId;
        row[1] = nowIso;
        row[2] = formId;
        row[3] = rec.schemaVersion;
        row[4] = '';
        row[5] = rawAnswersJson;
        row[6] = uploadTokens.length;
        row[7] = 'accepted';
        row[8] = idempHash;
        row[9] = rawOtherJson;
      } else {
        row[0] = submissionId;
        row[1] = nowIso;
        row[2] = formId;
        row[3] = rec.schemaVersion;
        row[4] = 'accepted';
        row[5] = uploadTokens.length;
      }
      (schema.questions || []).forEach(function(q){
        if (!q || q.type === 'SECTION' || !layout.map[q.id]) return;
        const readable = formatReadableAnswer_(rawAnswers[q.id], rawOther[q.id]);
        row[layout.map[q.id].colIndex - 1] = sanitizeCell_(readable);
      });

      respSheet.appendRow(row);
      rawSheet.appendRow([submissionId, rawAnswersJson, rawOtherJson, idempHash]);
      idempSheet.appendRow([compositeKey, submissionId, 'accepted', nowIso]);

      if (uploadTokens.length > 0) {
        markUploadsLinked_(uSheet, submissionId, uploadTokens);
      }

      incrementDurableDailyQuota_(formId);
      cache.put(dedupeKey, submissionId, 21600);
      return { ok: true, receiptId: submissionId };
    } finally {
      lock.releaseLock();
    }
  } catch (err) {
    return mapErrorPayload_(err);
  }
}

function cleanupPendingUploads(e) {
  const triggerUid = e && e.triggerUid ? String(e.triggerUid) : '';
  const validTrigger = triggerUid && ScriptApp.getProjectTriggers().some(function(tr){
    return tr.getUniqueId() === triggerUid && tr.getHandlerFunction() === 'cleanupPendingUploads';
  });
  if (!validTrigger) {
    return { ok: false, error: 'Unauthorized trigger invocation.', code: 'FORBIDDEN' };
  }
  const props = PropertiesService.getScriptProperties();
  const regSheet = SpreadsheetApp.openById(props.getProperty('REGISTRY_SHEET_ID')).getSheetByName('Registry');
  const rows = regSheet.getDataRange().getValues();
  const cutoffMs = Date.now() - 24 * 60 * 60 * 1000;
  const reservedCutoffMs = Date.now() - 30 * 60 * 1000;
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
        const st = String(uRows[r][7] || '').toUpperCase();
        const ts = Date.parse(String(uRows[r][8] || ''));
        if (st === 'PENDING' && !isNaN(ts) && ts < cutoffMs) {
          try { DriveApp.getFileById(String(uRows[r][0])).setTrashed(true); } catch (e2) {}
          uSheet.getRange(r + 1, 8).setValue('EXPIRED');
          cleanedCount++;
        } else if (st === 'RESERVED' && !isNaN(ts) && ts < reservedCutoffMs) {
          uSheet.getRange(r + 1, 8).setValue('DELETED');
          cleanedCount++;
        }
      }
    } catch (e3) {}
  }
  props.setProperty('LAST_CLEANUP_AT', new Date().toISOString());
  props.setProperty('LAST_CLEANUP_COUNT', String(cleanedCount));
}

function publishForm_(body) {
  const formId = cleanId_(body.formId);
  if (!formId) throw { message: 'Missing formId', code: 'INVALID_FORM_ID' };
  const lock = LockService.getScriptLock();
  lock.waitLock(15000);
  try {
    return publishFormLocked_(formId, body);
  } finally {
    try { lock.releaseLock(); } catch (e) {}
  }
}

function publishFormLocked_(formId, body) {
  const schema = body.schema || {};
  schema.engineVersion = ENGINE_VERSION;
  schema.manifestVersion = MANIFEST_VERSION;
  const title = String(body.title || schema.title || 'Untitled Form').slice(0, 180);
  const props = PropertiesService.getScriptProperties();
  const root = DriveApp.getFolderById(props.getProperty('ROOT_FOLDER_ID'));
  const formsRoot = getOrCreateSubfolder_(root, 'Forms');
  const rec = findRegistryRow_(formId);

  const targetStatus = rec
    ? (String(rec.status || '').toUpperCase() === 'PAUSED' ? 'PAUSED' : 'PUBLISHED')
    : 'PUBLISHED';
  let folder = null, ss = null, createdNew = false, version = 1, revisionsDir = null;
  try {
    if (!rec) {
      createdNew = true;
      folder = formsRoot.createFolder(formId);
      getOrCreateSubfolder_(folder, 'uploads');
      revisionsDir = getOrCreateSubfolder_(folder, 'revisions');
      ss = SpreadsheetApp.create('FormStudio_' + title.slice(0, 40));
      const rSheet = ss.getActiveSheet();
      rSheet.setName('Responses');
      rSheet.appendRow(['submission_id','submitted_at','form_id','schema_version','status','upload_count']);
      const colsSheet = ensureColumnsSheet_(ss);
      ensureRawSheet_(ss);
      syncQuestionColumns_(rSheet, colsSheet, schema);
      ensureUploadsSheet_(ss);
      ensureIdempotencySheet_(ss);
      DriveApp.getFileById(ss.getId()).moveTo(folder);
    } else {
      folder = DriveApp.getFolderById(rec.folderId);
      ss = SpreadsheetApp.openById(rec.sheetId);
      const rSheet = ss.getSheetByName('Responses');
      const colsSheet = ensureColumnsSheet_(ss);
      ensureRawSheet_(ss);
      if (rSheet) syncQuestionColumns_(rSheet, colsSheet, schema);
      ensureUploadsSheet_(ss);
      ensureIdempotencySheet_(ss);
      revisionsDir = getOrCreateSubfolder_(folder, 'revisions');
      let maxExistingRev = 0;
      const revIt = revisionsDir.getFiles();
      while (revIt.hasNext()) {
        const m = /^v(\d+)\.json$/i.exec(revIt.next().getName());
        if (m) {
          const n = Number(m[1]);
          if (n > maxExistingRev) maxExistingRev = n;
        }
      }
      version = Math.max(Number(rec.schemaVersion || 1), maxExistingRev) + 1;
    }

    // Write immutable revision snapshot and live schema.json BEFORE committing Registry row
    schema.publishedRevision = version;
    schema.publishedAt = new Date().toISOString();
    const serialized = JSON.stringify(schema);
    revisionsDir.createFile('v' + version + '.json', serialized, MimeType.PLAIN_TEXT);

    const oldSchemas = folder.getFilesByName('schema.json');
    while (oldSchemas.hasNext()) oldSchemas.next().setTrashed(true);
    folder.createFile('schema.json', serialized, MimeType.PLAIN_TEXT);

    if (createdNew) {
      const reg = SpreadsheetApp.openById(props.getProperty('REGISTRY_SHEET_ID')).getSheetByName('Registry');
      const nowIso = new Date().toISOString();
      reg.appendRow([formId, sanitizeCell_(title), targetStatus, folder.getId(), ss.getId(), version, nowIso, nowIso, ENGINE_VERSION]);
    } else {
      updateRegistryRow_(rec.rowIndex, title, targetStatus, version);
    }

    const webAppUrl = ScriptApp.getService().getUrl();
    return {
      formId: formId,
      status: targetStatus,
      longUrl: webAppUrl + '?f=' + encodeURIComponent(formId),
      responseSheetUrl: ss.getUrl(),
      driveFolderUrl: folder.getUrl(),
      schemaVersion: version,
      engineVersion: ENGINE_VERSION,
      manifestVersion: MANIFEST_VERSION
    };
  } catch (err) {
    if (createdNew) {
      if (ss) { try { DriveApp.getFileById(ss.getId()).setTrashed(true); } catch (e) {} }
      if (folder) { try { folder.setTrashed(true); } catch (e) {} }
    }
    throw { message: 'Publish failed and partial resources were rolled back: ' + (err.message || err), code: 'PUBLISH_ROLLED_BACK' };
  }
}

function listRevisions_(formId) {
  const rec = findRegistryRow_(cleanId_(formId));
  if (!rec) throw { message: 'Form not found', code: 'FORM_NOT_FOUND' };
  const folder = DriveApp.getFolderById(rec.folderId);
  const revDirIt = folder.getFoldersByName('revisions');
  const revisions = [];
  if (revDirIt.hasNext()) {
    const files = revDirIt.next().getFiles();
    while (files.hasNext()) {
      const f = files.next();
      const m = f.getName().match(/^v(\d+)\.json$/);
      if (m) {
        revisions.push({ version: Number(m[1]), createdAt: f.getDateCreated().toISOString(), sizeBytes: f.getSize() });
      }
    }
  }
  revisions.sort(function(a, b){ return b.version - a.version; });
  return { formId: rec.formId, currentVersion: Number(rec.schemaVersion || 1), revisions: revisions };
}

function rollbackRevision_(formId, targetVersion) {
  const cleanFormId = cleanId_(formId);
  if (!targetVersion || targetVersion < 1) throw { message: 'Invalid target version number.', code: 'INVALID_VERSION' };
  const lock = LockService.getScriptLock();
  lock.waitLock(15000);
  try {
    const rec = findRegistryRow_(cleanFormId);
    if (!rec) throw { message: 'Form not found', code: 'FORM_NOT_FOUND' };

    const folder = DriveApp.getFolderById(rec.folderId);
    const revDirIt = folder.getFoldersByName('revisions');
    if (!revDirIt.hasNext()) throw { message: 'No previous revisions found.', code: 'REVISION_NOT_FOUND' };
    const files = revDirIt.next().getFilesByName('v' + targetVersion + '.json');
    if (!files.hasNext()) throw { message: 'Requested revision not found: v' + targetVersion, code: 'REVISION_NOT_FOUND' };

    const snapshot = files.next().getBlob().getDataAsString('UTF-8');
    const parsed = JSON.parse(snapshot);
    const oldSchemas = folder.getFilesByName('schema.json');
    while (oldSchemas.hasNext()) oldSchemas.next().setTrashed(true);
    folder.createFile('schema.json', snapshot, MimeType.PLAIN_TEXT);

    updateRegistryRow_(rec.rowIndex, String(parsed.title || rec.title), rec.status, targetVersion);
    return { formId: rec.formId, rolledBackTo: targetVersion, schemaVersion: targetVersion };
  } finally {
    try { lock.releaseLock(); } catch (e) {}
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
  const uSheet = ensureUploadsSheet_(ss);
  const rLast = rSheet.getLastRow();
  const count = Math.max(0, rLast - 1);
  const lastAt = count > 0 ? String(rSheet.getRange(rLast, 2).getValue()) : null;

  const responses = [];
  if (count > 0) {
    const isLegacy = String(rSheet.getRange(1, 6).getValue() || '') === 'answers_json';
    const rawSheet = ss.getSheetByName('_raw');
    const rawBySubId = {};
    if (rawSheet && rawSheet.getLastRow() > 1) {
      const rawRows = rawSheet.getRange(2, 1, rawSheet.getLastRow() - 1, 3).getValues();
      rawRows.forEach(function(rr){
        rawBySubId[String(rr[0])] = {
          answers_json: String(rr[1] || '{}'),
          answers_other_json: String(rr[2] || '')
        };
      });
    }
    const rEnd = Math.max(2, rLast - (safePage - 1) * safeSize);
    const rStart = Math.max(2, rEnd - safeSize + 1);
    const colCount = Math.min(isLegacy ? 10 : 6, Math.max(6, rSheet.getLastColumn()));
    if (rStart <= rEnd) {
      const rValues = rSheet.getRange(rStart, 1, rEnd - rStart + 1, colCount).getValues().reverse();
      rValues.forEach(function(row){
        const subId = String(row[0]);
        const rawRec = rawBySubId[subId];
        responses.push({
          submission_id: subId,
          submitted_at: String(row[1]),
          answers_json: rawRec ? rawRec.answers_json : (isLegacy ? String(row[5] || '{}') : '{}'),
          answers_other_json: rawRec ? rawRec.answers_other_json : (isLegacy && row.length > 9 ? String(row[9] || '') : ''),
          upload_count: Number(isLegacy ? (row[6] || 0) : (row[5] || 0)),
          status: String(isLegacy ? (row[7] || 'accepted') : (row[4] || 'accepted'))
        });
      });
    }
  }

  const uLast = uSheet.getLastRow();
  const totalUploads = Math.max(0, uLast - 1);
  const uploads = [];
  if (totalUploads > 0) {
    if (responses.length > 0) {
      const subIdSet = {};
      responses.forEach(function(r){ subIdSet[String(r.submission_id)] = true; });
      const uValuesAll = uSheet.getRange(2, 1, totalUploads, 9).getValues();
      for (let idx = uValuesAll.length - 1; idx >= 0; idx--) {
        const row = uValuesAll[idx];
        if (subIdSet[String(row[1])]) {
          uploads.push({
            file_id: row[0], submission_id: row[1], filename: row[3],
            mime_type: row[4], size_bytes: row[5], drive_url: row[6],
            upload_status: row[7] || 'LINKED', uploaded_at: String(row[8])
          });
        }
      }
    } else {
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

function computeReachableQuestionIds_(schema, answers) {
  const questions = schema.questions || [];
  const idToIdx = {};
  questions.forEach(function(q, idx){ if (q && q.id) idToIdx[q.id] = idx; });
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
        const secTargetIdx = idToIdx[secExit];
        if (secTargetIdx !== undefined && secTargetIdx > idx) {
          activeSection = null;
          idx = secTargetIdx;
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
        const opt = q.options.find(function(o){ return String(o.label) === ans; });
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

function verifyUploadTokensPending_(uSheet, submissionId, uploadTokens) {
  if (!uploadTokens || uploadTokens.length === 0) return null;
  const uRows = uSheet.getDataRange().getValues();
  for (let t = 0; t < uploadTokens.length; t++) {
    const tk = uploadTokens[t] || {};
    const matched = uRows.some(function(r, idx){
      return idx > 0 &&
        String(r[0]) === String(tk.fileId || '') &&
        String(r[1]) === submissionId &&
        String(r[2]) === String(tk.questionId || '') &&
        String(r[7] || '').toUpperCase() === 'PENDING' &&
        String(r[9] || '') !== '' &&
        String(r[9] || '') === String(tk.token || '');
    });
    if (!matched) return 'Invalid or expired upload verification token.';
  }
  return null;
}

function validateAnswersAgainstSchema_(schema, answers, answersOther, uploadTokens, uSheet, submissionId) {
  const questions = schema.questions || [];
  const knownIds = {};
  questions.forEach(function(q){ if (q && q.id) knownIds[q.id] = true; });
  const extraKey = Object.keys(answers).find(function(k){ return !knownIds[k]; });
  if (extraKey) return 'Unknown field in submission: ' + extraKey;
  const extraOtherKey = Object.keys(answersOther || {}).find(function(k){ return !knownIds[k]; });
  if (extraOtherKey) return 'Unknown Other field in submission: ' + extraOtherKey;

  const reachableIds = computeReachableQuestionIds_(schema, answers);

  const tokenErr = verifyUploadTokensPending_(uSheet, submissionId, uploadTokens);
  if (tokenErr) return tokenErr;

  for (let i = 0; i < questions.length; i++) {
    const q = questions[i];
    if (q.type === 'SECTION') continue;
    if (q.id && !reachableIds[q.id]) continue;
    const raw = answers[q.id];
    const strVal = Array.isArray(raw) ? raw.join(',') : String(raw === undefined || raw === null ? '' : raw).trim();
    const otherVal = String((answersOther && answersOther[q.id]) || '').trim();
    const v = q.validation || {};

    if (strVal.length > MAX_ANSWER_LEN) return 'Answer exceeds maximum length: ' + q.id;

    if (q.type === 'FILE_UPLOAD') {
      if (q.required) {
        const found = uploadTokens.some(function(tk){ return tk && String(tk.questionId) === q.id; });
        if (!found) return 'Required file missing: ' + q.id;
      }
      continue;
    }

    if (q.required && !strVal) return 'Required field missing: ' + q.id;
    if (!strVal) continue;

    if (q.type === 'SHORT_ANSWER') {
      if (v.textFormat === 'EMAIL' && !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(strVal)) return 'Invalid email format: ' + q.id;
      if (v.textFormat === 'URL' && !/^https?:\/\/.+/.test(strVal)) return 'Invalid URL format: ' + q.id;
    }
    if ((q.type === 'SHORT_ANSWER' || q.type === 'PARAGRAPH')) {
      if (v.minLength && strVal.length < Number(v.minLength)) return 'Answer shorter than minimum length: ' + q.id;
      if (v.maxLength && strVal.length > Number(v.maxLength)) return 'Answer longer than maximum length: ' + q.id;
    }
    if (q.type === 'NUMBER') {
      const n = Number(strVal);
      if (!isFinite(n)) return 'Numeric value required: ' + q.id;
      if (v.allowDecimal === false && !Number.isInteger(n)) return 'Integer value required: ' + q.id;
      if (v.minNumber !== undefined && v.minNumber !== null && n < Number(v.minNumber)) return 'Value below minimum: ' + q.id;
      if (v.maxNumber !== undefined && v.maxNumber !== null && n > Number(v.maxNumber)) return 'Value above maximum: ' + q.id;
    }
    if (q.type === 'DATE_TIME') {
      if (!isValidCalendarDate_(strVal, q.dateTimeMode || 'DATE')) return 'Invalid calendar date or time: ' + q.id;
    }
    if (q.type === 'MULTIPLE_CHOICE' || q.type === 'DROPDOWN') {
      const allowedOpts = (q.options || []).map(function(o){ return String(o.label); });
      if (strVal === '__OTHER__') {
        if (!q.allowOtherOption) return 'Other option is not enabled: ' + q.id;
        if (!otherVal) return 'Other option text is required: ' + q.id;
        if (otherVal.length > MAX_OTHER_TEXT_LEN) return 'Other text exceeds maximum length: ' + q.id;
      } else if (allowedOpts.length > 0 && allowedOpts.indexOf(strVal) === -1) {
        return 'Selected value is not a valid option: ' + q.id;
      }
    }
    if (q.type === 'CHECKBOXES') {
      const arr = Array.isArray(raw) ? raw.map(String) : (strVal ? [strVal] : []);
      if (v.minChoices && arr.length < Number(v.minChoices)) return 'Too few choices selected: ' + q.id;
      if (v.maxChoices && arr.length > Number(v.maxChoices)) return 'Too many choices selected: ' + q.id;
      const allowedOpts = (q.options || []).map(function(o){ return String(o.label); });
      const bad = arr.find(function(item){
        if (item === '__OTHER__') return !q.allowOtherOption;
        return allowedOpts.length > 0 && allowedOpts.indexOf(item) === -1;
      });
      if (bad !== undefined) return 'Disallowed choice selected: ' + q.id;
      if (arr.indexOf('__OTHER__') !== -1) {
        if (!otherVal) return 'Other option text is required: ' + q.id;
        if (otherVal.length > MAX_OTHER_TEXT_LEN) return 'Other text exceeds maximum length: ' + q.id;
      }
    }
    if (q.type === 'LINEAR_SCALE') {
      const sMin = (q.scaleMin !== undefined && q.scaleMin !== null) ? Number(q.scaleMin) : 1;
      const sMax = (q.scaleMax !== undefined && q.scaleMax !== null) ? Number(q.scaleMax) : 5;
      const n = Number(strVal);
      if (!isFinite(n) || !Number.isInteger(n) || n < sMin || n > sMax) return 'Scale value out of range: ' + q.id;
    }
  }
  return null;
}

function isValidCalendarDate_(val, mode) {
  const s = String(val || '').trim();
  if (!s) return false;
  if (mode === 'TIME') {
    return /^([01]\d|2[0-3]):[0-5]\d(:[0-5]\d)?$/.test(s);
  }
  const m = s.match(/^(\d{4})-(\d{2})-(\d{2})(?:T(\d{2}):(\d{2})(?::(\d{2}))?)?$/);
  if (!m) return false;
  const y = Number(m[1]), mo = Number(m[2]), d = Number(m[3]);
  if (mo < 1 || mo > 12 || d < 1 || d > 31) return false;
  const dt = new Date(Date.UTC(y, mo - 1, d));
  if (dt.getUTCFullYear() !== y || dt.getUTCMonth() !== (mo - 1) || dt.getUTCDate() !== d) return false;
  if (mode === 'DATE_TIME') {
    if (m[4] === undefined || m[5] === undefined) return false;
    if (Number(m[4]) > 23 || Number(m[5]) > 59) return false;
  }
  return true;
}

function hasDoubleBlockedExtension_(filename) {
  const parts = String(filename || '').split('.');
  if (parts.length < 3) return false;
  for (let i = 1; i < parts.length - 1; i++) {
    if (BLOCKED_EXTS.indexOf(parts[i].toUpperCase()) !== -1) return true;
  }
  return false;
}

function markUploadsLinked_(uSheet, submissionId, uploadTokens) {
  const ids = uploadTokens.map(function(t){ return String(t.fileId || ''); });
  const rows = uSheet.getDataRange().getValues();
  for (let i = 1; i < rows.length; i++) {
    if (String(rows[i][1]) === submissionId && ids.indexOf(String(rows[i][0])) !== -1) {
      uSheet.getRange(i + 1, 8).setValue('LINKED');
    }
  }
}

function ensureUploadsSheet_(ss) {
  let sh = ss.getSheetByName('Uploads');
  if (!sh) {
    sh = ss.insertSheet('Uploads');
    sh.appendRow(['file_id','submission_id','question_id','filename','mime_type','size_bytes','drive_url','upload_status','uploaded_at','upload_token']);
  } else if (sh.getLastColumn() < 10) {
    sh.getRange(1, 10).setValue('upload_token');
  }
  return sh;
}

function ensureColumnsSheet_(ss) {
  let sh = ss.getSheetByName('_columns');
  if (!sh) {
    sh = ss.insertSheet('_columns');
    sh.appendRow(['question_id','column_index','current_title']);
  }
  return sh;
}

function ensureRawSheet_(ss) {
  let sh = ss.getSheetByName('_raw');
  if (!sh) {
    sh = ss.insertSheet('_raw');
    sh.appendRow(['submission_id','answers_json','answers_other_json','idempotency_hash']);
  }
  return sh;
}

function syncQuestionColumns_(rSheet, colsSheet, schema) {
  const isLegacy = String(rSheet.getRange(1, 6).getValue() || '') === 'answers_json';
  const baseMinCols = isLegacy ? 10 : 6;
  const rows = colsSheet.getDataRange().getValues();
  const map = {};
  let maxCol = Math.max(rSheet.getLastColumn(), baseMinCols);
  for (let i = 1; i < rows.length; i++) {
    const qid = String(rows[i][0] || '');
    const colIdx = Number(rows[i][1] || 0);
    if (!qid || colIdx < 1) continue;
    map[qid] = { rowIndex: i + 1, colIndex: colIdx, title: String(rows[i][2] || '') };
    if (colIdx > maxCol) maxCol = colIdx;
  }
  (schema.questions || []).forEach(function(q){
    if (!q || q.type === 'SECTION' || !q.id) return;
    const headerTitle = sanitizeCell_(String(q.title || q.id).trim().slice(0, 120));
    if (map[q.id]) {
      if (map[q.id].title !== headerTitle) {
        rSheet.getRange(1, map[q.id].colIndex).setValue(headerTitle).setNote(q.id);
        colsSheet.getRange(map[q.id].rowIndex, 3).setValue(headerTitle);
        map[q.id].title = headerTitle;
      }
    } else {
      maxCol += 1;
      rSheet.getRange(1, maxCol).setValue(headerTitle).setNote(q.id);
      colsSheet.appendRow([q.id, maxCol, headerTitle]);
      map[q.id] = { rowIndex: colsSheet.getLastRow(), colIndex: maxCol, title: headerTitle };
    }
  });
  return { isLegacy: isLegacy, map: map, totalCols: maxCol };
}

function formatReadableAnswer_(val, otherText) {
  if (val === undefined || val === null) return '';
  if (Array.isArray(val)) {
    return val.map(function(item){
      const s = String(item);
      if (s === '__OTHER__') return otherText ? ('Other: ' + otherText) : 'Other';
      return s;
    }).join(', ');
  }
  const s = String(val);
  if (s === '__OTHER__') return otherText ? ('Other: ' + otherText) : 'Other';
  return s;
}

function ensureIdempotencySheet_(ss) {
  let sh = ss.getSheetByName('Idempotency');
  if (!sh) {
    sh = ss.insertSheet('Idempotency');
    sh.appendRow(['idemp_key','receipt_id','status','created_at']);
  }
  return sh;
}

function findIdempotencyReceipt_(idempSheet, compositeKey) {
  const last = idempSheet.getLastRow();
  if (last <= 1) return null;
  const keys = idempSheet.getRange(2, 1, last - 1, 2).getValues();
  for (let i = keys.length - 1; i >= 0; i--) {
    if (String(keys[i][0]) === compositeKey) return String(keys[i][1]);
  }
  return null;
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

function resolveSubmitRateLimitMin_(schema) {
  const raw = Number(schema && schema.maxSubmitsPerMinute);
  if (isFinite(raw) && raw >= 10 && raw <= 600) {
    return Math.floor(raw);
  }
  return DEFAULT_MAX_SUBMIT_RATE_PER_FORM_MIN;
}

function recordRejectedAttempt_(key) {
  try {
    const bucketKey = key + ':' + Math.floor(Date.now() / 60000);
    const cache = CacheService.getScriptCache();
    const count = Number(cache.get(bucketKey) || '0');
    cache.put(bucketKey, String(count + 1), 90);
  } catch (e) {}
}

function checkRateLimit_(key, maxPerMin) {
  const bucketKey = key + ':' + Math.floor(Date.now() / 60000);
  const cache = CacheService.getScriptCache();
  const count = Number(cache.get(bucketKey) || '0');
  if (count >= maxPerMin) throw { message: 'Rate limit exceeded; retry in a minute.', code: 'RATE_LIMITED' };
  cache.put(bucketKey, String(count + 1), 90);
}

function assertDurableDailyQuotaAvailable_(formId, maxPerDay) {
  const day = new Date().toISOString().slice(0, 10);
  const propKey = 'quota_d_' + formId;
  const raw = PropertiesService.getScriptProperties().getProperty(propKey) || '';
  const parts = raw.split(':');
  const count = (parts.length === 2 && parts[0] === day) ? Number(parts[1] || '0') : 0;
  if (count >= maxPerDay) throw { message: 'Daily submission limit reached for this form.', code: 'RATE_LIMITED' };
}

function incrementDurableDailyQuota_(formId) {
  const day = new Date().toISOString().slice(0, 10);
  const propKey = 'quota_d_' + formId;
  const props = PropertiesService.getScriptProperties();
  const raw = props.getProperty(propKey) || '';
  const parts = raw.split(':');
  const count = (parts.length === 2 && parts[0] === day) ? Number(parts[1] || '0') : 0;
  props.setProperty(propKey, day + ':' + (count + 1));
}

function mapErrorPayload_(err) {
  const raw = err && err.message ? String(err.message) : String(err || 'Server error');
  if (/quota|service invoked too many times/i.test(raw)) {
    return { ok: false, error: 'Google Apps Script daily quota exceeded; try again later.', code: 'QUOTA_EXCEEDED' };
  }
  return { ok: false, error: raw, code: (err && err.code) ? err.code : 'SERVER_ERROR' };
}

function mapErrorResponse_(err) {
  const p = mapErrorPayload_(err);
  return jsonErr_(p.error, p.code);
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
