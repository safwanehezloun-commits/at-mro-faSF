import fs from 'node:fs';
import path from 'node:path';

const BAD = /[\u061C\u200B\u200E\u200F\u202A-\u202E\u2066-\u2069\uFEFF]/;
const dir = process.argv[2];

if (!dir || !fs.existsSync(dir)) {
  console.error(`Directory not found: ${dir}`);
  process.exit(1);
}

let failed = 0;

for (const f of fs.readdirSync(dir)) {
  if (!/\.(gs|json|html)$/.test(f)) continue;
  const s = fs.readFileSync(path.join(dir, f), 'utf8');
  s.split('\n').forEach((l, i) => {
    if (BAD.test(l)) {
      console.error(`${f}:${i + 1} hidden character`);
      failed++;
    }
  });
  if ((f === 'Code.gs' || f === 'appsscript.json') && /[^\x00-\x7F]/.test(s)) {
    console.error(`${f}: non-ASCII text`);
    failed++;
  }
  try {
    if (f.endsWith('.gs')) new Function(s);
    if (f.endsWith('.json')) JSON.parse(s);
    if (f.endsWith('.html')) {
      for (const m of s.matchAll(/<script>([\s\S]*?)<\/script>/g)) {
        new Function(m[1].replace(/<\?!?=?[\s\S]*?\?>/g, '0'));
      }
    }
  } catch (e) {
    console.error(`${f}: ${e.message}`);
    failed++;
  }
}

if (!failed) {
  console.log(`check.mjs OK: ${dir}`);
}

process.exit(failed ? 1 : 0);
