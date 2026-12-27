import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import vm from 'node:vm';
import crypto from 'node:crypto';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const CODE_GS_PATH = path.resolve(__dirname, '..', 'Code.gs');
const CODE_GS_SOURCE = fs.readFileSync(CODE_GS_PATH, 'utf8');

function makeAppsScriptEnv(options = {}) {
  const props = new Map(Object.entries(options.props || {}));
  const cache = new Map();
  const cacheTtls = new Map();
  const triggers = [];
  const logs = [];
  let seq = 1;
  const nextId = (prefix) => `${prefix}_${seq++}`;

  const filesById = new Map();
  const foldersById = new Map();
  const spreadsheetsById = new Map();

  let activeEmail = options.activeEmail ?? 'owner@example.com';
  let effectiveEmail = options.effectiveEmail ?? 'owner@example.com';
  let failOnSchemaWrite = false;
  let failOnRevisionWrite = false;
  let lockShouldFail = false;

  function makeIterator(arr) {
    let i = 0;
    return {
      hasNext: () => i < arr.length,
      next: () => arr[i++],
    };
  }

  function makeFile(name, content, mimeType, parentFolderId = null) {
    const id = nextId('file');
    const created = new Date();
    const rec = {
      id,
      name,
      content: typeof content === 'string' ? content : String(content ?? ''),
      mimeType: mimeType || 'text/plain',
      trashed: false,
      parentFolderId,
      created,
      url: `https://drive.google.com/file/d/${id}/view`,
    };
    const api = {
      getId: () => rec.id,
      getName: () => rec.name,
      getUrl: () => rec.url,
      getDateCreated: () => rec.created,
      getSize: () => Buffer.byteLength(rec.content, 'utf8'),
      getBlob: () => ({
        getDataAsString: () => rec.content,
      }),
      setTrashed: (v) => { rec.trashed = !!v; },
      moveTo: (folder) => {
        if (rec.parentFolderId && foldersById.has(rec.parentFolderId)) {
          const old = foldersById.get(rec.parentFolderId);
          old.files = old.files.filter((f) => f.getId() !== rec.id);
        }
        rec.parentFolderId = folder.getId();
        folder._raw.files.push(api);
      },
      _raw: rec,
    };
    filesById.set(id, api);
    return api;
  }

  function makeFolder(name) {
    const id = nextId('dir');
    const raw = { id, name, folders: [], files: [], trashed: false };
    const api = {
      _raw: raw,
      getId: () => raw.id,
      getName: () => raw.name,
      getUrl: () => `https://drive.google.com/drive/folders/${raw.id}`,
      setTrashed: (v) => { raw.trashed = !!v; },
      createFolder: (subName) => {
        const sub = makeFolder(subName);
        raw.folders.push(sub);
        return sub;
      },
      getFoldersByName: (subName) =>
        makeIterator(raw.folders.filter((f) => !f._raw.trashed && f.getName() === subName)),
      createFile: (arg1, content, mimeType) => {
        if (typeof arg1 === 'object' && arg1 !== null && arg1._isBlob) {
          const f = makeFile(arg1.name, Buffer.from(arg1.bytes).toString('base64'), arg1.mimeType, raw.id);
          raw.files.push(f);
          return f;
        }
        if (arg1 === 'schema.json' && failOnSchemaWrite) {
          throw new Error('Injected schema.json write failure');
        }
        if (/^v\d+\.json$/.test(String(arg1)) && failOnRevisionWrite) {
          throw new Error('Injected revision write failure');
        }
        const f = makeFile(arg1, content, mimeType, raw.id);
        raw.files.push(f);
        return f;
      },
      getFilesByName: (fname) =>
        makeIterator(raw.files.filter((f) => !f._raw.trashed && f.getName() === fname)),
      getFiles: () =>
        makeIterator(raw.files.filter((f) => !f._raw.trashed)),
    };
    foldersById.set(id, api);
    return api;
  }

  function makeSheet(name) {
    const grid = [];
    const notes = new Map();
    const api = {
      _grid: grid,
      _name: name,
      getName: () => api._name,
      setName: (n) => { api._name = n; },
      getLastRow: () => grid.length,
      getLastColumn: () => grid.reduce((m, r) => Math.max(m, r.length), 0),
      appendRow: (row) => {
        grid.push(row.map((v) => v));
      },
      getDataRange: () => ({
        getValues: () => grid.map((r) => r.slice()),
      }),
      getRange: (row, col, numRows = 1, numCols = 1) => {
        const rangeApi = {
          getValue: () => (grid[row - 1] && grid[row - 1][col - 1] !== undefined) ? grid[row - 1][col - 1] : '',
          getValues: () => {
            const out = [];
            for (let r = 0; r < numRows; r++) {
              const rowArr = [];
              for (let c = 0; c < numCols; c++) {
                rowArr.push((grid[row - 1 + r] && grid[row - 1 + r][col - 1 + c] !== undefined) ? grid[row - 1 + r][col - 1 + c] : '');
              }
              out.push(rowArr);
            }
            return out;
          },
          setValue: (v) => {
            while (grid.length < row) grid.push([]);
            grid[row - 1][col - 1] = v;
            return rangeApi;
          },
          setValues: (vals) => {
            for (let r = 0; r < vals.length; r++) {
              while (grid.length < row + r) grid.push([]);
              for (let c = 0; c < vals[r].length; c++) {
                grid[row - 1 + r][col - 1 + c] = vals[r][c];
              }
            }
            return rangeApi;
          },
          setNote: (n) => {
            notes.set(`${row}:${col}`, n);
            return rangeApi;
          },
        };
        return rangeApi;
      },
    };
    return api;
  }

  function makeSpreadsheet(name) {
    const id = nextId('ss');
    const firstSheet = makeSheet('Sheet1');
    const sheets = [firstSheet];
    const file = makeFile(name, '', 'application/vnd.google-apps.spreadsheet');
    filesById.set(id, file);
    file._raw.id = id;
    const api = {
      _sheets: sheets,
      getId: () => id,
      getUrl: () => `https://docs.google.com/spreadsheets/d/${id}/edit`,
      getActiveSheet: () => sheets[0],
      getSheetByName: (n) => sheets.find((s) => s.getName() === n) || null,
      insertSheet: (n) => {
        const s = makeSheet(n);
        sheets.push(s);
        return s;
      },
    };
    spreadsheetsById.set(id, api);
    return api;
  }

  const sandbox = {
    console,
    Date,
    Math,
    JSON,
    Object,
    Array,
    String,
    Number,
    Boolean,
    RegExp,
    Error,
    isNaN,
    parseInt,
    parseFloat,
    encodeURIComponent,
    decodeURIComponent,
    MimeType: { PLAIN_TEXT: 'text/plain' },
    Logger: { log: (m) => logs.push(String(m)) },
    Session: {
      getActiveUser: () => ({ getEmail: () => activeEmail }),
      getEffectiveUser: () => ({ getEmail: () => effectiveEmail }),
    },
    PropertiesService: {
      getScriptProperties: () => ({
        getProperty: (k) => (props.has(k) ? props.get(k) : null),
        setProperty: (k, v) => { props.set(k, String(v)); },
      }),
    },
    CacheService: {
      getScriptCache: () => ({
        get: (k) => (cache.has(k) ? cache.get(k) : null),
        put: (k, v, ttl) => {
          cache.set(k, String(v));
          cacheTtls.set(k, ttl);
        },
      }),
    },
    LockService: {
      getScriptLock: () => ({
        tryLock: () => !lockShouldFail,
        releaseLock: () => {},
      }),
    },
    ScriptApp: {
      getService: () => ({ getUrl: () => 'https://script.google.com/macros/s/TEST_DEPLOY/exec' }),
      getProjectTriggers: () => triggers,
      newTrigger: (handler) => ({
        timeBased: () => ({
          everyDays: () => ({
            atHour: () => ({
              create: () => {
                const tr = {
                  _uid: nextId('trig'),
                  getHandlerFunction: () => handler,
                  getUniqueId: () => tr._uid,
                };
                triggers.push(tr);
                return tr;
              },
            }),
          }),
        }),
      }),
    },
    DriveApp: {
      createFolder: (name) => makeFolder(name),
      getFolderById: (id) => {
        if (!foldersById.has(id)) throw new Error('Folder not found: ' + id);
        return foldersById.get(id);
      },
      getFileById: (id) => {
        if (!filesById.has(id)) throw new Error('File not found: ' + id);
        return filesById.get(id);
      },
    },
    SpreadsheetApp: {
      create: (name) => makeSpreadsheet(name),
      openById: (id) => {
        if (!spreadsheetsById.has(id)) throw new Error('Spreadsheet not found: ' + id);
        return spreadsheetsById.get(id);
      },
    },
    Utilities: {
      DigestAlgorithm: { SHA_256: 'SHA_256' },
      base64Decode: (b64) => Array.from(Buffer.from(String(b64), 'base64')),
      newBlob: (bytes, mimeType, name) => ({ _isBlob: true, bytes, mimeType, name }),
      getUuid: () => crypto.randomUUID(),
      computeDigest: (_alg, str) => {
        const buf = crypto.createHash('sha256').update(String(str), 'utf8').digest();
        return Array.from(buf).map((b) => (b > 127 ? b - 256 : b));
      },
    },
    ContentService: {
      MimeType: { JSON: 'application/json' },
      createTextOutput: (text) => {
        let mime = 'text/plain';
        return {
          setMimeType: (m) => { mime = m; return { getContent: () => text, getMimeType: () => mime }; },
          getContent: () => text,
          getMimeType: () => mime,
        };
      },
    },
    HtmlService: {
      createHtmlOutput: (html) => ({
        setTitle: (t) => ({ html, title: t }),
      }),
      createTemplateFromFile: (name) => ({
        name,
        evaluate: () => ({
          setTitle: function () { return this; },
          addMetaTag: function () { return this; },
        }),
      }),
    },
  };

  vm.createContext(sandbox);
  vm.runInContext(CODE_GS_SOURCE, sandbox, { filename: 'Code.gs' });

  return {
    ctx: sandbox,
    props,
    cache,
    cacheTtls,
    triggers,
    logs,
    filesById,
    foldersById,
    spreadsheetsById,
    setEmails: (a, e) => { activeEmail = a; effectiveEmail = e; },
    setFailOnSchemaWrite: (v) => { failOnSchemaWrite = v; },
    setFailOnRevisionWrite: (v) => { failOnRevisionWrite = v; },
    setLockShouldFail: (v) => { lockShouldFail = v; },
  };
}

function setupReadyEnv() {
  const env = makeAppsScriptEnv();
  env.ctx.setupProject();
  env.props.set('ADMIN_TOKEN', 'secret-token-123');
  return env;
}

function parsePost(env, body) {
  const out = env.ctx.doPost({ postData: { contents: JSON.stringify(body) } });
  return JSON.parse(out.getContent());
}

const PDF_B64 = Buffer.from([0x25, 0x50, 0x44, 0x46, 0x2D, 0x31, 0x2E, 0x34]).toString('base64');
const PNG_B64 = Buffer.from([0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A]).toString('base64');
const JPEG_B64 = Buffer.from([0xFF, 0xD8, 0xFF, 0xE0, 0x00, 0x10]).toString('base64');
const EXE_B64 = Buffer.from([0x4D, 0x5A, 0x90, 0x00, 0x03, 0x00]).toString('base64');

function sampleSchema(overrides = {}) {
  return {
    formId: 'fs_test_01',
    title: 'نموذج اختبار',
    description: 'وصف',
    locale: 'ar',
    direction: 'RTL',
    sourceUrl: 'https://docs.google.com/forms/d/e/SECRET/viewform',
    sourceImportReport: { warnings: ['internal'] },
    questions: [
      { id: 'q_name', type: 'SHORT_ANSWER', title: 'الاسم', required: true, validation: { textFormat: 'NONE', minLength: 2, maxLength: 50 } },
      { id: 'q_email', type: 'SHORT_ANSWER', title: 'البريد', required: false, validation: { textFormat: 'EMAIL' } },
      { id: 'q_age', type: 'NUMBER', title: 'العمر', required: false, validation: { minNumber: 1, maxNumber: 120, allowDecimal: false } },
      { id: 'q_choice', type: 'MULTIPLE_CHOICE', title: 'خيار', required: true, allowOtherOption: true, options: [{ id: 'o1', label: 'نعم' }, { id: 'o2', label: 'لا' }] },
      { id: 'q_cb', type: 'CHECKBOXES', title: 'مربعات', required: false, allowOtherOption: true, options: [{ id: 'c1', label: 'أ' }, { id: 'c2', label: 'ب' }], validation: { minChoices: 1, maxChoices: 2 } },
      { id: 'q_scale', type: 'LINEAR_SCALE', title: 'تقييم', required: false, scaleMin: 0, scaleMax: 5 },
      { id: 'q_date', type: 'DATE_TIME', title: 'تاريخ', required: false, dateTimeMode: 'DATE' },
      { id: 'q_file', type: 'FILE_UPLOAD', title: 'مرفق', required: false, filePolicy: { maxFiles: 2, maxFileSizeMb: 5 } },
    ],
    ...overrides,
  };
}

test('NODE-01: Code.gs compiles cleanly in V8 VM and exposes ENGINE_VERSION 3.0.0', () => {
  const env = makeAppsScriptEnv();
  assert.equal(vm.runInContext('ENGINE_VERSION', env.ctx), '3.0.0');
  assert.equal(vm.runInContext('MANIFEST_VERSION', env.ctx), 3);
});

test('NODE-02: setupProject rejects non-owner execution context with FORBIDDEN', () => {
  const env = makeAppsScriptEnv({ activeEmail: 'attacker@example.com', effectiveEmail: 'owner@example.com' });
  assert.throws(() => env.ctx.setupProject(), (err) => err.code === 'FORBIDDEN');
});

test('NODE-03: setupProject is idempotent across repeated invocations', () => {
  const env = setupReadyEnv();
  const root1 = env.props.get('ROOT_FOLDER_ID');
  const reg1 = env.props.get('REGISTRY_SHEET_ID');
  env.ctx.setupProject();
  assert.equal(env.props.get('ROOT_FOLDER_ID'), root1);
  assert.equal(env.props.get('REGISTRY_SHEET_ID'), reg1);
  assert.equal(env.triggers.length, 1);
});

test('NODE-04: doPost rejects missing or wrong ADMIN_TOKEN with AUTH_FAILED', () => {
  const env = setupReadyEnv();
  const res1 = parsePost(env, { action: 'ping' });
  const res2 = parsePost(env, { action: 'ping', adminToken: 'wrong' });
  assert.equal(res1.ok, false);
  assert.equal(res1.code, 'AUTH_FAILED');
  assert.equal(res2.code, 'AUTH_FAILED');
});

test('NODE-05: doPost ping returns expected engineVersion and manifestVersion', () => {
  const env = setupReadyEnv();
  const res = parsePost(env, { action: 'ping', adminToken: 'secret-token-123' });
  assert.equal(res.ok, true);
  assert.equal(res.engineVersion, '3.0.0');
  assert.equal(res.manifestVersion, 3);
});

test('NODE-06: buildPublicSchema_ strips sourceUrl and sourceImportReport', () => {
  const env = setupReadyEnv();
  const pub = env.ctx.buildPublicSchema_(sampleSchema());
  assert.equal('sourceUrl' in pub, false);
  assert.equal('sourceImportReport' in pub, false);
  assert.equal(pub.questions.length, 8);
});

test('NODE-07: cleanId_ strips traversal, Arabic, and special characters', () => {
  const env = setupReadyEnv();
  assert.equal(env.ctx.cleanId_('../../etc/passwd?نموذج'), 'etcpasswd');
  assert.equal(env.ctx.cleanId_('fs_abc-123'), 'fs_abc-123');
});

test('NODE-08: hasDoubleBlockedExtension_ catches .exe.pdf / .php.jpg and uploadAllowedFile blocks .pdf.exe', () => {
  const env = setupReadyEnv();
  parsePost(env, { action: 'publish', adminToken: 'secret-token-123', formId: 'fs_test_01', title: 'T', schema: sampleSchema() });
  assert.equal(env.ctx.hasDoubleBlockedExtension_('report.exe.pdf'), true);
  assert.equal(env.ctx.hasDoubleBlockedExtension_('shell.php.jpg'), true);
  assert.equal(env.ctx.hasDoubleBlockedExtension_('report.v2.pdf'), false);
  // uploadAllowedFile rejects .pdf.exe via final-extension BLOCKED_EXTS check
  const up = env.ctx.uploadAllowedFile({ formId: 'fs_test_01', submissionId: 'sub_exe', questionId: 'q_file', filename: 'report.pdf.exe', base64: PDF_B64 });
  assert.equal(up.ok, false);
  assert.equal(up.code, 'DISALLOWED_EXTENSION');
});

test('NODE-09: verifyMagicMime_ rejects EXE renamed as PDF and accepts real PDF/PNG/JPEG', () => {
  const env = setupReadyEnv();
  assert.equal(env.ctx.verifyMagicMime_(Array.from(Buffer.from(EXE_B64, 'base64')), 'PDF'), null);
  assert.equal(env.ctx.verifyMagicMime_(Array.from(Buffer.from(PDF_B64, 'base64')), 'PDF'), 'application/pdf');
  assert.equal(env.ctx.verifyMagicMime_(Array.from(Buffer.from(PNG_B64, 'base64')), 'PNG'), 'image/png');
  assert.equal(env.ctx.verifyMagicMime_(Array.from(Buffer.from(JPEG_B64, 'base64')), 'JPEG'), 'image/jpeg');
});

test('NODE-10: isValidCalendarDate_ validates leap year Feb 29 and rejects April 31', () => {
  const env = setupReadyEnv();
  assert.equal(env.ctx.isValidCalendarDate_('2024-02-29', 'DATE'), true);
  assert.equal(env.ctx.isValidCalendarDate_('2025-02-29', 'DATE'), false);
  assert.equal(env.ctx.isValidCalendarDate_('2026-04-31', 'DATE'), false);
  assert.equal(env.ctx.isValidCalendarDate_('00:00', 'TIME'), true);
  assert.equal(env.ctx.isValidCalendarDate_('24:00', 'TIME'), false);
});

test('NODE-11: sanitizeCell_ prefixes formula characters to prevent Sheet/CSV injection', () => {
  const env = setupReadyEnv();
  assert.equal(env.ctx.sanitizeCell_('=HYPERLINK("http://x")'), "'=HYPERLINK(\"http://x\")");
  assert.equal(env.ctx.sanitizeCell_('@SUM(1,1)'), "'@SUM(1,1)");
  assert.equal(env.ctx.sanitizeCell_('hello'), 'hello');
});

test('NODE-12: publishForm_ creates folder, sheet, revision v1, and getPublishedForm returns clean schema', () => {
  const env = setupReadyEnv();
  const pub = parsePost(env, { action: 'publish', adminToken: 'secret-token-123', formId: 'fs_test_01', title: 'نموذج اختبار', schema: sampleSchema() });
  assert.equal(pub.ok, true);
  assert.equal(pub.schemaVersion, 1);
  const fetched = env.ctx.getPublishedForm('fs_test_01');
  assert.equal(fetched.ok, true);
  assert.equal('sourceUrl' in fetched.schema, false);
});

test('NODE-13: submitResponse enforces idempotency for repeated submissionId', () => {
  const env = setupReadyEnv();
  parsePost(env, { action: 'publish', adminToken: 'secret-token-123', formId: 'fs_test_01', title: 'نموذج اختبار', schema: sampleSchema() });
  const payload = {
    formId: 'fs_test_01',
    submissionId: 'sub_idem_01',
    formLoadedAt: Date.now() - 5000,
    answers: { q_name: 'أحمد', q_choice: 'نعم' },
  };
  const r1 = env.ctx.submitResponse(payload);
  const r2 = env.ctx.submitResponse(payload);
  assert.equal(r1.ok, true);
  assert.equal(r2.ok, true);
  assert.equal(r2.duplicate, true);
  assert.equal(r1.receiptId, r2.receiptId);
  const stats = parsePost(env, { action: 'stats', adminToken: 'secret-token-123', formId: 'fs_test_01' });
  assert.equal(stats.responseCount, 1);
});

test('NODE-14: submitResponse rejects honeypot, fast fill, and unknown extra field', () => {
  const env = setupReadyEnv();
  parsePost(env, { action: 'publish', adminToken: 'secret-token-123', formId: 'fs_test_01', title: 'T', schema: sampleSchema() });
  const hp = env.ctx.submitResponse({ formId: 'fs_test_01', submissionId: 's1', honeypot: 'bot', answers: { q_name: 'أحمد', q_choice: 'نعم' } });
  assert.equal(hp.code, 'SPAM_REJECTED');
  const fast = env.ctx.submitResponse({ formId: 'fs_test_01', submissionId: 's2', formLoadedAt: Date.now() - 100, answers: { q_name: 'أحمد', q_choice: 'نعم' } });
  assert.equal(fast.code, 'SPAM_REJECTED');
  const extra = env.ctx.submitResponse({ formId: 'fs_test_01', submissionId: 's3', formLoadedAt: Date.now() - 5000, answers: { q_name: 'أحمد', q_choice: 'نعم', evil: 'x' } });
  assert.equal(extra.code, 'VALIDATION_FAILED');
});

test('NODE-15: uploadAllowedFile + submitResponse links valid PDF and blocks cross-submission token', () => {
  const env = setupReadyEnv();
  parsePost(env, { action: 'publish', adminToken: 'secret-token-123', formId: 'fs_test_01', title: 'T', schema: sampleSchema() });
  const up = env.ctx.uploadAllowedFile({ formId: 'fs_test_01', submissionId: 'sub_up_1', questionId: 'q_file', filename: 'واجب 1.pdf', base64: PDF_B64 });
  assert.equal(up.ok, true);
  assert.equal(up.filename, 'واجب 1.pdf');

  // Cross-submission token attempt must be rejected
  const cross = env.ctx.submitResponse({
    formId: 'fs_test_01',
    submissionId: 'sub_OTHER',
    formLoadedAt: Date.now() - 5000,
    answers: { q_name: 'علي', q_choice: 'لا' },
    uploadTokens: [{ fileId: up.file_id, token: up.upload_token, questionId: 'q_file' }],
  });
  assert.equal(cross.ok, false);
  assert.equal(cross.code, 'VALIDATION_FAILED');

  // Legitimate submit links upload and marks LINKED
  const ok = env.ctx.submitResponse({
    formId: 'fs_test_01',
    submissionId: 'sub_up_1',
    formLoadedAt: Date.now() - 5000,
    answers: { q_name: 'علي', q_choice: 'لا' },
    uploadTokens: [{ fileId: up.file_id, token: up.upload_token, questionId: 'q_file' }],
  });
  assert.equal(ok.ok, true);
  const stats = parsePost(env, { action: 'stats', adminToken: 'secret-token-123', formId: 'fs_test_01' });
  assert.equal(stats.uploads[0].upload_status, 'LINKED');
});

test('NODE-16: cleanupPendingUploads rejects unauthorized invocation without valid triggerUid', () => {
  const env = setupReadyEnv();
  const res = env.ctx.cleanupPendingUploads({});
  assert.equal(res.ok, false);
  assert.equal(res.code, 'FORBIDDEN');
});

// ---- BUG-REPRODUCTION PROBES (Document exact verified bugs in current Code.gs) ----

test('PROBE-BUG-01: Default allowedExtensions omits JPEG despite verifyMagicMime_ supporting it (REG-013)', () => {
  const env = setupReadyEnv();
  parsePost(env, { action: 'publish', adminToken: 'secret-token-123', formId: 'fs_test_01', title: 'T', schema: sampleSchema() });
  const up = env.ctx.uploadAllowedFile({ formId: 'fs_test_01', submissionId: 'sub_jpeg', questionId: 'q_file', filename: 'photo.jpeg', base64: JPEG_B64 });
  assert.equal(up.ok, false, 'Confirmed bug: .jpeg rejected by default allowedExtensions');
  assert.equal(up.code, 'DISALLOWED_EXTENSION');
});

test('PROBE-BUG-02: LINEAR_SCALE scaleMin=0 coerced to 1 via || 1 bug (FLD-034)', () => {
  const env = setupReadyEnv();
  parsePost(env, { action: 'publish', adminToken: 'secret-token-123', formId: 'fs_test_01', title: 'T', schema: sampleSchema() });
  const res = env.ctx.submitResponse({
    formId: 'fs_test_01',
    submissionId: 'sub_scale0',
    formLoadedAt: Date.now() - 5000,
    answers: { q_name: 'أحمد', q_choice: 'نعم', q_scale: '0' },
  });
  assert.equal(res.ok, false, 'Confirmed bug: scale value 0 rejected when scaleMin is 0');
  assert.equal(res.code, 'VALIDATION_FAILED');
});

test('PROBE-BUG-03: NUMBER validation accepts 1e309 (Infinity) because isNaN(Infinity) is false (FLD-015)', () => {
  const env = setupReadyEnv();
  const err = env.ctx.validateAnswersAgainstSchema_(
    { questions: [{ id: 'q_num', type: 'NUMBER', required: false, validation: {} }] },
    { q_num: '1e309' }, {}, [], null, 's1'
  );
  assert.equal(err, null, 'Confirmed bug: Infinity accepted as valid NUMBER');
});

test('PROBE-BUG-04: Required MULTIPLE_CHOICE accepts __OTHER__ with empty other text (FLD-022 / REG-014)', () => {
  const env = setupReadyEnv();
  const err = env.ctx.validateAnswersAgainstSchema_(
    { questions: [{ id: 'q_c', type: 'MULTIPLE_CHOICE', required: true, allowOtherOption: true, options: [{ id: 'o1', label: 'A' }] }] },
    { q_c: '__OTHER__' }, { q_c: '   ' }, [], null, 's1'
  );
  assert.equal(err, null, 'Confirmed bug: empty __OTHER__ text passes required check');
});

test('PROBE-BUG-05: 0-byte TXT file passes uploadAllowedFile (FLD-045)', () => {
  const env = setupReadyEnv();
  parsePost(env, { action: 'publish', adminToken: 'secret-token-123', formId: 'fs_test_01', title: 'T', schema: sampleSchema() });
  const up = env.ctx.uploadAllowedFile({ formId: 'fs_test_01', submissionId: 'sub_0b', questionId: 'q_file', filename: 'empty.txt', base64: '   ' });
  assert.equal(up.ok, true, 'Confirmed bug: whitespace base64 decoding to 0 bytes accepted for TXT');
  assert.equal(up.size_bytes, 0);
});

test('PROBE-BUG-06: publishForm_ on PAUSED form silently reactivates it to PUBLISHED (RSP-003 / REG-015)', () => {
  const env = setupReadyEnv();
  parsePost(env, { action: 'publish', adminToken: 'secret-token-123', formId: 'fs_test_01', title: 'T', schema: sampleSchema() });
  parsePost(env, { action: 'setStatus', adminToken: 'secret-token-123', formId: 'fs_test_01', status: 'PAUSED' });
  parsePost(env, { action: 'publish', adminToken: 'secret-token-123', formId: 'fs_test_01', title: 'T2', schema: sampleSchema() });
  const rec = env.ctx.findRegistryRow_('fs_test_01');
  assert.equal(rec.status, 'PUBLISHED', 'Confirmed bug: re-publish overwrites PAUSED status');
});

test('PROBE-BUG-07: rollback to v1 then publish creates duplicate v2.json collision (RSP-004 / REG-010)', () => {
  const env = setupReadyEnv();
  parsePost(env, { action: 'publish', adminToken: 'secret-token-123', formId: 'fs_test_01', title: 'T1', schema: sampleSchema() });
  parsePost(env, { action: 'publish', adminToken: 'secret-token-123', formId: 'fs_test_01', title: 'T2', schema: sampleSchema() });
  parsePost(env, { action: 'publish', adminToken: 'secret-token-123', formId: 'fs_test_01', title: 'T3', schema: sampleSchema() });
  parsePost(env, { action: 'rollback', adminToken: 'secret-token-123', formId: 'fs_test_01', targetVersion: 1 });
  const p4 = parsePost(env, { action: 'publish', adminToken: 'secret-token-123', formId: 'fs_test_01', title: 'T4', schema: sampleSchema() });
  assert.equal(p4.schemaVersion, 2, 'Confirmed bug: version resets to 2 instead of monotonic 4');
});

test('PROBE-BUG-08: Failed first publish leaves orphan Registry row when schema.json write throws (RSP-005 / REG-011)', () => {
  const env = setupReadyEnv();
  env.setFailOnSchemaWrite(true);
  const res = parsePost(env, { action: 'publish', adminToken: 'secret-token-123', formId: 'fs_orphan', title: 'Orphan', schema: sampleSchema({ formId: 'fs_orphan' }) });
  assert.equal(res.ok, false);
  const orphan = env.ctx.findRegistryRow_('fs_orphan');
  assert.notEqual(orphan, null, 'Confirmed bug: Registry row left behind after rolled-back publish');
});

test('PROBE-BUG-09: Duplicate uploadTokens inflate upload_count & checkDailyRateLimit_ TTL is 21600s (6h)', () => {
  const env = setupReadyEnv();
  parsePost(env, { action: 'publish', adminToken: 'secret-token-123', formId: 'fs_test_01', title: 'T', schema: sampleSchema() });
  const up = env.ctx.uploadAllowedFile({ formId: 'fs_test_01', submissionId: 'sub_dup_tk', questionId: 'q_file', filename: 'a.pdf', base64: PDF_B64 });
  const tok = { fileId: up.file_id, token: up.upload_token, questionId: 'q_file' };
  const sub = env.ctx.submitResponse({
    formId: 'fs_test_01',
    submissionId: 'sub_dup_tk',
    formLoadedAt: Date.now() - 5000,
    answers: { q_name: 'أحمد', q_choice: 'نعم' },
    uploadTokens: [tok, tok],
  });
  assert.equal(sub.ok, true);
  const stats = parsePost(env, { action: 'stats', adminToken: 'secret-token-123', formId: 'fs_test_01' });
  assert.equal(stats.responses[0].upload_count, 2, 'Confirmed bug: duplicate token counted twice');
  const dailyTtlEntry = Array.from(env.cacheTtls.entries()).find(([k]) => k.startsWith('sub_d_'));
  assert.equal(dailyTtlEntry?.[1], 21600, 'Confirmed bug: daily rate limit expires after 6h instead of 24h');
});

test('PROBE-BUG-10: DROPDOWN branching ignored in computeReachableQuestionIds_ and negative CSV value gets apostrophe', () => {
  const env = setupReadyEnv();
  const reachable = env.ctx.computeReachableQuestionIds_(
    {
      questions: [
        { id: 'q1', type: 'DROPDOWN', options: [{ label: 'Skip', goToSectionId: 's2' }] },
        { id: 'q_skip', type: 'SHORT_ANSWER' },
        { id: 's2', type: 'SECTION' },
      ],
    },
    { q1: 'Skip' }
  );
  assert.equal(!!reachable.q_skip, true, 'Confirmed bug: DROPDOWN jump ignored so skipped question remains reachable');
  assert.equal(env.ctx.sanitizeCell_('-3.5'), "'-3.5", 'Confirmed trade-off: negative number prefixed with apostrophe in CSV/Sheets');
  assert.equal(env.ctx.sanitizeCell_('+213555000111'), "'+213555000111", 'Confirmed trade-off: +213 phone prefixed with apostrophe in CSV/Sheets');
});
