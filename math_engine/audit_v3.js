// Audit every v3 generator template.
// v3 subjects are required to return a finite numeric answer, because the page's
// test mode compares a single number. This harness checks structure, numeric
// cleanliness, and (when the prompt is a bare arithmetic expression) recomputes
// the answer independently. It also prints samples for prose problems, whose
// answers are verified by the table-driven checks in audit_v3_semantics.js.
const fs = require('fs');
const path = require('path');

const src = fs.readFileSync(path.join(__dirname, 'src', 'generator_v3.js'), 'utf8');
const start = src.indexOf('function ri(');
const end = src.indexOf('const subjSel');
if (start < 0 || end < 0) throw new Error('generator markers not found');
const body = src.slice(start, end);

const sandbox = {};
new Function('exports', body + '\n;exports.SUBJECTS = SUBJECTS;')(sandbox);
const SUBJECTS = sandbox.SUBJECTS;

const RUNS = 300;
const findings = new Map();
const missing = [];
function flag(subject, diff, idx, kind, example) {
  const key = `${subject} :: ${diff} :: template ${idx} :: ${kind}`;
  const rec = findings.get(key) || { count: 0, example };
  rec.count++;
  findings.set(key, rec);
}

function evalNumeric(expr) {
  let s = expr.replace(/×/g, '*').replace(/÷/g, '/').replace(/−/g, '-');
  s = s.replace(/(\d+)²/g, '($1**2)');
  if (!/^[-+*/().\d\s]+$/.test(s)) return null;
  try {
    const v = new Function('return (' + s + ')')();
    return Number.isFinite(v) ? v : null;
  } catch { return null; }
}

let templates = 0, runs = 0, checkedArithmetic = 0;

for (const [subject, cfg] of Object.entries(SUBJECTS)) {
  if (!cfg.templates) { missing.push(subject); continue; }
  if (!cfg.guide) flag(subject, '-', '-', 'NO-GUIDE', 'missing guide');
  if (!cfg.tips) flag(subject, '-', '-', 'NO-TIPS', 'missing tips');
  for (const [diff, list] of Object.entries(cfg.templates)) {
    if (!Array.isArray(list) || list.length < 2) {
      flag(subject, diff, '-', 'TOO-FEW-TEMPLATES', `found ${list.length}`);
    }
    list.forEach((fn, idx) => {
      templates++;
      for (let n = 0; n < RUNS; n++) {
        runs++;
        let q;
        try { q = fn(); } catch (e) {
          flag(subject, diff, idx, 'THROWS', e.message); continue;
        }
        if (!q || typeof q !== 'object') { flag(subject, diff, idx, 'NO-OBJECT', String(q)); continue; }
        if (typeof q.expr !== 'string' || !q.expr.trim()) flag(subject, diff, idx, 'EMPTY-EXPR', q.expr);
        if (!Array.isArray(q.steps) || !q.steps.length) flag(subject, diff, idx, 'NO-STEPS', String(q.steps));
        if (typeof q.answer !== 'number' || !Number.isFinite(q.answer)) {
          flag(subject, diff, idx, 'BAD-ANSWER', JSON.stringify(q.answer)); continue;
        }
        const text = `${q.expr} ${(q.steps || []).join(' ')} ${q.answer}`;
        if (/\bNaN\b|\bundefined\b|\bInfinity\b|\[object Object\]/.test(text)) {
          flag(subject, diff, idx, 'BAD-TEXT', text.slice(0, 160));
        }
        const numeric = evalNumeric(q.expr);
        if (numeric !== null) {
          checkedArithmetic++;
          if (Math.abs(numeric - q.answer) > 1e-9) {
            flag(subject, diff, idx, 'WRONG-ANSWER',
              `${q.expr} = ${numeric}, but answer says ${q.answer}`);
          }
        }
      }
    });
  }
}

console.log(`subjects=${Object.keys(SUBJECTS).length} templates=${templates} runs=${runs} arithmetic_checks=${checkedArithmetic}`);
console.log(`subjects with NO generators: ${missing.length}`);
for (const m of missing) console.log(`  - ${m}`);
console.log();

const grouped = {};
for (const [key, rec] of findings) {
  const kind = key.split(' :: ')[3];
  (grouped[kind] ||= []).push([key, rec]);
}
for (const [kind, list] of Object.entries(grouped)) {
  console.log(`### ${kind} (${list.length})`);
  for (const [key, rec] of list) {
    console.log(`  - ${key.replace(' :: ' + kind, '')}  x${rec.count}`);
    console.log(`    e.g. ${String(rec.example).slice(0, 200)}`);
  }
  console.log();
}
if (!findings.size) console.log('no structural defects found\n');
process.exitCode = findings.size ? 1 : 0;
