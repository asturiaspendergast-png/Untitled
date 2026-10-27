// Harness: exercise every generator template and report defects.
// Checks, in order of rigour:
//   1. template throws / returns a malformed object
//   2. answer is not a finite number
//   3. NaN / undefined / Infinity leaking into prompt or steps
//   4. ARITHMETIC MISMATCH: for purely numeric prompts, evaluate the printed
//      expression independently and compare it with the stated answer
//   5. STATED-ANSWER: the prompt already gives away the quantity it asks for
const fs = require('fs');
const path = require('path');

const src = fs.readFileSync(path.join(__dirname, 'src', 'generator_v1.js'), 'utf8');
const start = src.indexOf('function ri(');
const end = src.indexOf('const subjSel');
const body = src.slice(start, end);

const sandbox = {};
new Function('exports', body + '\n;exports.SUBJECTS = SUBJECTS;')(sandbox);
const SUBJECTS = sandbox.SUBJECTS;

const RUNS = 400;
const findings = new Map();
const missing = [];
function flag(subject, diff, idx, kind, example) {
  const key = `${subject} :: ${diff} :: template ${idx} :: ${kind}`;
  const rec = findings.get(key) || { count: 0, example };
  rec.count++;
  findings.set(key, rec);
}

// Evaluate a purely numeric expression such as "3 + 4 × 5" or "(2 + 3)² − 4".
function evalNumeric(expr) {
  let s = expr.replace(/×/g, '*').replace(/÷/g, '/').replace(/−/g, '-');
  s = s.replace(/(\d+)²/g, '($1**2)');
  if (!/^[-+*/().\d\s]+$/.test(s)) return null; // prose problem, not checkable
  try {
    const v = new Function('return (' + s + ')')();
    return Number.isFinite(v) ? v : null;
  } catch {
    return null;
  }
}

let templates = 0, runs = 0, checkedArithmetic = 0;

for (const [subject, cfg] of Object.entries(SUBJECTS)) {
  if (!cfg.templates) { missing.push(subject); continue; }
  for (const [diff, list] of Object.entries(cfg.templates)) {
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
        const text = `${q.expr} ${(q.steps || []).join(' ')}`;
        if (/\bNaN\b|\bundefined\b|\bInfinity\b/.test(text)) {
          flag(subject, diff, idx, 'NAN-OR-UNDEF', q.expr);
        }

        // 4. arithmetic verification
        const numeric = evalNumeric(q.expr);
        if (numeric !== null) {
          checkedArithmetic++;
          if (Math.abs(numeric - q.answer) > 1e-9) {
            flag(subject, diff, idx, 'WRONG-ANSWER',
              `${q.expr} = ${numeric}, but answer says ${q.answer}`);
          }
        }

        // 5. stated-answer: prompts of the form "... equals k√3 — find k"
        if (/\bfind k\b/i.test(q.expr)) {
          const m = q.expr.match(/(?:is|equals)\s+(\d+)\b/);
          if (m && Number(m[1]) === q.answer) {
            flag(subject, diff, idx, 'STATED-ANSWER',
              `${q.expr} (answer ${q.answer} is already given)`);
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
    console.log(`    e.g. ${String(rec.example).slice(0, 160)}`);
  }
  console.log();
}
if (!findings.size) console.log('no defects found\n');
process.exitCode = findings.size ? 1 : 0;
