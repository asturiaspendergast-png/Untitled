// Semantic audit for the eight v3 subjects. For every template, parse the
// printed prompt and recompute the answer independently of the generator's
// own arithmetic. This catches errors the numeric-expression audit cannot see.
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

const N = '(-?\\d+(?:\\.\\d+)?)';
const num = s => Number(String(s).replace(/[−–]/g, '-'));
const gcd = (a, b) => { a = Math.abs(a); b = Math.abs(b); while (b) [a, b] = [b, a % b]; return a || 1; };
const simp = (n, d) => { const g = gcd(n, d); return [n / g, d / g]; };
const near = (a, b) => Math.abs(a - b) < 1e-9;

function fail(tests, key, reason) { (tests[key] ||= []).push(reason); }

const TESTS = {
  'Place Value & Number Sense': {
    easy: [
      (p) => { const m = p.match(/^In ([\d,]+), what is the value of the digit (\d)\?/); if (!m) return null; const digits = m[1].replace(/,/g, ''); const i = digits.indexOf(m[2]); if (i < 0) return null; return num(m[2]) * Math.pow(10, digits.length - 1 - i); },
      (p) => { const m = p.match(/^Write ([\d,]+) in expanded form\. What is the coefficient of 1000\?/); if (!m) return null; return Math.floor(num(m[1].replace(/,/g, '')) / 1000) % 10; },
      (p) => { const m = p.match(/^Which is greater: (\d+) or (\d+)\?/); if (!m) return null; return num(m[1]) > num(m[2]) ? 1 : 2; },
    ],
    medium: [
      (p) => { const m = p.match(/^Round (\d+) to the nearest hundred\./); if (!m) return null; return Math.round(num(m[1]) / 100) * 100; },
      (p) => { const m = p.match(/^Round ([\d.]+) to the nearest tenth\./); if (!m) return null; return Math.round(num(m[1]) * 10) / 10; },
      (p) => { const m = p.match(/^Estimate (\d+) \+ (\d+) by rounding each number to the nearest hundred\./); if (!m) return null; return Math.round(num(m[1]) / 100) * 100 + Math.round(num(m[2]) / 100) * 100; },
    ],
    hard: [
      (p) => { const m = p.match(/^A number has (\d+) thousands, (\d+) hundreds, (\d+) tens and (\d+) ones\./); if (!m) return null; return num(m[1]) * 1000 + num(m[2]) * 100 + num(m[3]) * 10 + num(m[4]); },
      (p) => { const m = p.match(/^In ([\d.]+), what is the value of the tenths digit (\d)\?/); if (!m) return null; return num(m[2]) / 10; },
      (p) => { const m = p.match(/^Estimate (\d+) × 4 by rounding (\d+) to the nearest thousand\./); if (!m) return null; return Math.round(num(m[1]) / 1000) * 1000 * 4; },
    ],
  },
  'Integrals': {
    easy: [
      (p) => { const m = p.match(/^Find ∫ (\d+)x\^(\d+) dx\. What is the coefficient of x\^\d+\?/); if (!m) return null; return num(m[1]) / (num(m[2]) + 1); },
      (p) => { const m = p.match(/^Evaluate ∫ from (\d+) to (\d+) of (\d+) dx\./); if (!m) return null; return num(m[3]) * (num(m[2]) - num(m[1])); },
    ],
    medium: [
      (p) => { const m = p.match(/^Evaluate ∫ from 0 to (\d+) of \((\d+)x \+ (\d+)\) dx\./); if (!m) return null; return num(m[2]) * num(m[1]) ** 2 / 2 + num(m[3]) * num(m[1]); },
      (p) => { const m = p.match(/^Find the area under y = (\d+)x from x = 0 to x = (\d+)\./); if (!m) return null; return num(m[1]) * num(m[2]) ** 2 / 2; },
    ],
    hard: [
      (p) => { const m = p.match(/^Evaluate ∫ from (\d+) to (\d+) of (\d+)x² dx\./); if (!m) return null; return num(m[3]) / 3 * (num(m[2]) ** 3 - num(m[1]) ** 3); },
      (p) => /^Evaluate ∫ from 0 to 1 of \(x² \+ 2x\)/.test(p) ? 4 / 3 : null,
    ],
  },
  'Fractions & Decimals': {
    easy: [
      (p) => { const m = p.match(/^Simplify (\d+)\/(\d+)\./); if (!m) return null; return simp(+m[1], +m[2])[0]; },
      (p) => { const m = p.match(new RegExp(`^${N}\\/${N} \\+ ${N}\\/${N} =`)); if (!m) return null; return simp(num(m[1]) + num(m[3]), num(m[2]))[0]; },
    ],
    medium: [
      (p) => { const m = p.match(new RegExp(`^${N}\\/${N} \\+ ${N}\\/${N} =`)); if (!m) return null; const n = num(m[1]) * num(m[4]) + num(m[3]) * num(m[2]); const d = num(m[2]) * num(m[4]); return simp(n, d)[0]; },
      (p) => { const m = p.match(new RegExp(`^${N}\\/${N} × ${N}\\/${N} =`)); if (!m) return null; return simp(num(m[1]) * num(m[3]), num(m[2]) * num(m[4]))[0]; },
    ],
    hard: [
      (p) => { const m = p.match(new RegExp(`^${N}\\/${N} ÷ ${N}\\/${N} =`)); if (!m) return null; return simp(num(m[1]) * num(m[4]), num(m[2]) * num(m[3]))[1]; },
      (p) => { const m = p.match(/^Write ([0-9.]+) as a fraction/); if (!m) return null; const v = Math.round(parseFloat(m[1]) * 1000); return 1000 / gcd(v, 1000); },
    ],
  },
  'Percents & Ratios': {
    easy: [
      (p) => { const m = p.match(new RegExp(`^Find ${N}% of ${N}\\.`)); if (!m) return null; return num(m[2]) * num(m[1]) / 100; },
      (p) => { const m = p.match(new RegExp(`^${N} \\+ ${N} =`)); if (!m) return null; return Math.round((num(m[1]) + num(m[2])) * 10) / 10; },
    ],
    medium: [
      (p) => { const m = p.match(new RegExp(`^A price rises from ${N} to ${N}\\.`)); if (!m) return null; return (num(m[2]) - num(m[1])) / num(m[1]) * 100; },
      (p) => { const m = p.match(new RegExp(`^Simplify the ratio (\\d+):(\\d+)\\.`)); if (!m) return null; return (+m[1]) / gcd(+m[1], +m[2]); },
    ],
    hard: [
      (p) => { const m = p.match(new RegExp(`^A price starts at 100, rises ${N}%, then falls ${N}%\\.`)); if (!m) return null; return Math.round(100 * (1 + num(m[1]) / 100) * (1 - num(m[2]) / 100) * 100) / 100; },
      (p) => { const m = p.match(new RegExp(`^${N} items cost ${N} units\\.`)); if (!m) return null; return num(m[2]) / num(m[1]); },
    ],
  },
  'Integers & Inequalities': {
    easy: [
      (p) => { const m = p.match(new RegExp(`^\\(${N}\\) \\+ \\(${N}\\) =`)) || p.match(new RegExp(`^\\(${N}\\) − \\(${N}\\) =`)); if (!m) return null; return p.includes(' + ') ? num(m[1]) + num(m[2]) : num(m[1]) - num(m[2]); },
      (p) => { const m = p.match(new RegExp(`^\\|${N}\\| =`)); if (!m) return null; return Math.abs(num(m[1])); },
    ],
    medium: [
      (p) => { const m = p.match(new RegExp(`^Solve (\\d+)x(?: ([+−]) (\\d+))? < (-?\\d+)\\.`)); if (!m) return null; const a = +m[1], b = m[2] === '+' ? +m[3] : m[2] === '−' ? -m[3] : 0, c = +m[4]; return Math.ceil((c - b) / a) - 1; },
      (p) => { const m = p.match(new RegExp(`^\\(${N}\\) × \\(${N}\\) =`)); if (!m) return null; return num(m[1]) * num(m[2]); },
    ],
    hard: [
      (p) => { const m = p.match(new RegExp(`^Solve ${N} − ${N}x < ${N}\\.`)); if (!m) return null; return Math.floor((num(m[1]) - num(m[3])) / num(m[2])) + 1; },
      (p) => { const m = p.match(new RegExp(`^How many integer values of x satisfy \\|x − ${N}\\| < ${N}\\?`)); if (!m) return null; return 2 * num(m[2]) - 1; },
    ],
  },
  'Systems of Linear Equations': {
    easy: [
      (p) => { const m = p.match(new RegExp(`^Solve x \\+ y = ${N} and x − y = ${N}\\.`)); if (!m) return null; return (num(m[1]) + num(m[2])) / 2; },
      (p) => { const m = p.match(new RegExp(`^For y = ${N}x \\+ ${N}, find y when x = ${N}\\.`)); if (!m) return null; return num(m[1]) * num(m[3]) + num(m[2]); },
    ],
    medium: [
      (p) => { const m = p.match(new RegExp(`^Solve 2x \\+ 3y = ${N} and x − y = ${N}\\.`)); if (!m) return null; return (num(m[1]) + 3 * num(m[2])) / 5; },
      (p) => { const m = p.match(new RegExp(`^How many solutions does the system y = ${N}x \\+ ${N} and y = ${N}x \\+ ${N} have\\?`)); if (!m) return null; return (num(m[1]) === num(m[3]) && num(m[2]) !== num(m[4])) ? 0 : NaN; },
    ],
    hard: [
      (p) => { const m = p.match(new RegExp(`^Solve 3x \\+ 2y = ${N} and 5x − 4y = ${N}\\.`)); if (!m) return null; const x = (2 * num(m[1]) + num(m[2])) / 11; return (num(m[1]) - 3 * x) / 2; },
      (p) => { const m = p.match(new RegExp(`^Two numbers have sum ${N} and difference ${N}\\.`)); if (!m) return null; return (num(m[1]) + num(m[2])) / 2; },
    ],
  },
  'Exponents & Logarithms': {
    easy: [
      (p) => { const m = p.match(new RegExp(`^${N}\\^${N} × ${N}\\^${N} = ${N}\\^\\?`)); if (!m) return null; return num(m[2]) + num(m[4]); },
      (p) => { const m = p.match(new RegExp(`^log_${N}\\(${N}\\) = \\?`)); if (!m) return null; return Math.round(Math.log(num(m[2])) / Math.log(num(m[1]))); },
    ],
    medium: [
      (p) => { const m = p.match(new RegExp(`^Solve 2\\^\\(x \\+ ${N}\\) = 2\\^${N}\\.`)); if (!m) return null; return num(m[2]) - num(m[1]); },
      (p) => { const m = p.match(new RegExp(`^log_${N}\\(${N}\\) \\+ log_${N}\\(${N}\\) = log_${N}\\(\\?\\)`)); if (!m) return null; return num(m[2]) * num(m[4]); },
    ],
    hard: [
      (p) => { const m = p.match(new RegExp(`^Solve ${N}\\^\\(x \\+ 1\\) = ${N}\\.`)); if (!m) return null; return Math.round(Math.log(num(m[2])) / Math.log(num(m[1]))) - 1; },
      (p) => { const m = p.match(new RegExp(`^Solve log_${N}\\(N\\) = ${N}\\.`)); if (!m) return null; return Math.pow(num(m[1]), num(m[2])); },
    ],
  },
  'Sequences & Series': {
    easy: [
      (p) => { const m = p.match(new RegExp(`^An arithmetic sequence starts at ${N} with common difference ${N}\\. What is term ${N}\\?`)); if (!m) return null; return num(m[1]) + (num(m[3]) - 1) * num(m[2]); },
      (p) => { const m = p.match(new RegExp(`^A geometric sequence starts at ${N} with ratio ${N}\\. What is term ${N}\\?`)); if (!m) return null; return num(m[1]) * Math.pow(num(m[2]), num(m[3]) - 1); },
    ],
    medium: [
      (p) => { const m = p.match(new RegExp(`^Find the sum of the first ${N} terms of the arithmetic sequence with first term ${N} and difference ${N}\\.`)); if (!m) return null; return num(m[1]) * (2 * num(m[2]) + (num(m[1]) - 1) * num(m[3])) / 2; },
      (p) => { const m = p.match(new RegExp(`^Find the sum of the first ${N} terms of ${N}, ${N}, ${N}, …`)); if (!m) return null; const [n, a1, a2, a3] = [num(m[1]), num(m[2]), num(m[3]), num(m[4])]; const r = a2 / a1; if (!near(a3, a1 * r * r)) return NaN; return a1 * (1 - Math.pow(r, n)) / (1 - r); },
    ],
    hard: [
      (p) => { const m = p.match(new RegExp(`^Find the infinite sum of the geometric series with first term ${N} and ratio 1\\/${N}\\.`)); if (!m) return null; const a = num(m[1]), r = 1 / num(m[2]); return a / (1 - r); },
      (p) => { const m = p.match(new RegExp(`^What is the sum of the first ${N} odd positive integers\\?`)); if (!m) return null; return num(m[1]) ** 2; },
    ],
  },
  'Multivariable Calculus': {
    easy: [
      (p) => { const m = p.match(new RegExp(`^For f\\(x,y\\) = ${N}x² \\+ ${N}y², find ∂f\\/∂x at x = ${N}\\.`)); if (!m) return null; return 2 * num(m[1]) * num(m[3]); },
      (p) => { const m = p.match(new RegExp(`^For f\\(x,y\\) = ${N}xy, find ∂f\\/∂y at x = ${N}\\.`)); if (!m) return null; return num(m[1]) * num(m[2]); },
    ],
    medium: [
      (p) => { const m = p.match(new RegExp(`^Evaluate the double integral of ${N} over the rectangle 0 ≤ x ≤ ${N}, 0 ≤ y ≤ ${N}\\.`)); if (!m) return null; return num(m[1]) * num(m[2]) * num(m[3]); },
      (p) => { const m = p.match(new RegExp(`^For f\\(x,y\\) = x²y, find ∂f\\/∂x at \\(${N}, ${N}\\)\\.`)); if (!m) return null; return 2 * num(m[1]) * num(m[2]); },
    ],
    hard: [
      (p) => { const m = p.match(new RegExp(`^Minimise f\\(x,y\\) = x² \\+ y² subject to x \\+ y = ${N}\\.`)); if (!m) return null; return num(m[1]) ** 2 / 2; },
      (p) => { const m = p.match(new RegExp(`^Evaluate the double integral of x \\+ y over 0 ≤ x ≤ ${N}, 0 ≤ y ≤ ${N}\\.`)); if (!m) return null; return num(m[1]) * num(m[2]) * (num(m[1]) + num(m[2])) / 2; },
    ],
  },
  'Proof & Logic': {
    easy: [
      (p) => { const m = p.match(new RegExp(`^How many rows does a truth table for ${N} propositions have\\?`)); if (!m) return null; return 2 ** num(m[1]); },
      (p) => { const m = p.match(new RegExp(`^How many subsets does a ${N}-element set have`)); if (!m) return null; return 2 ** num(m[1]); },
    ],
    medium: [
      (p) => { const m = p.match(new RegExp(`^How many ways can a committee of ${N} be chosen from ${N} people\\?`)); if (!m) return null; const [r, n] = [num(m[1]), num(m[2])]; let c = 1; for (let i = 0; i < r; i++) c = c * (n - i) / (i + 1); return Math.round(c); },
      (p) => { const m = p.match(new RegExp(`^How many edges does a complete graph on ${N} vertices have\\?`)); if (!m) return null; return num(m[1]) * (num(m[1]) - 1) / 2; },
    ],
    hard: [
      (p) => { const m = p.match(new RegExp(`^In a truth table for ${N} propositions, how many rows have exactly one proposition true\\?`)); if (!m) return null; return num(m[1]) * Math.pow(2, num(m[1]) - 1); },
      (p) => { const m = p.match(new RegExp(`^How many integers from 1 to ${N} are divisible by ${N} or ${N}\\?`)); if (!m) return null; const [n, a, b] = [num(m[1]), num(m[2]), num(m[3])]; return Math.floor(n / a) + Math.floor(n / b) - Math.floor(n / (a * b / gcd(a, b))); },
    ],
  },
};

const findings = [];
let checked = 0;
for (const [subject, byDiff] of Object.entries(TESTS)) {
  for (const [diff, fns] of Object.entries(byDiff)) {
    const templates = SUBJECTS[subject].templates[diff];
    if (fns.length !== templates.length) {
      findings.push(`${subject} ${diff}: ${fns.length} semantic checks for ${templates.length} templates`);
      continue;
    }
    fns.forEach((fn, idx) => {
      for (let k = 0; k < 250; k++) {
        const q = templates[idx]();
        const expected = fn(q.expr);
        if (expected === null || Number.isNaN(expected)) {
          findings.push(`${subject} ${diff} #${idx}: could not parse "${q.expr}"`);
          break;
        }
        checked++;
        if (!near(expected, q.answer)) {
          findings.push(`${subject} ${diff} #${idx}: prompt="${q.expr}" expected=${expected} answer=${q.answer}`);
          break;
        }
      }
    });
  }
}

if (findings.length) {
  console.log('SEMANTIC DEFECTS');
  for (const f of findings) console.log('  - ' + f);
  process.exitCode = 1;
} else {
  console.log(`semantic checks passed: ${checked}`);
}
