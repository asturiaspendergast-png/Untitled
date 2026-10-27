// Build Mathematics_Workbook_Generator_v3.html and src/generator_v3.js.
// v3 keeps every v2 subject and appends eight new subjects with numeric,
// audit-friendly generators. The v1/v2 files are not modified by this script.
const fs = require('fs');
const path = require('path');

const HERE = __dirname;
const html = fs.readFileSync(path.join(HERE, 'src', 'generator_v2.js'), 'utf8');
const htmlPage = fs.readFileSync(path.join(HERE, 'Mathematics_Workbook_Generator_v2.html'), 'utf8');
const extra = fs.readFileSync(path.join(HERE, 'generators_v3.js'), 'utf8');

const block =
  '\n/* ===== v3: additional subjects ===== */\n' +
  extra +
  '\n/* ===== end v3 additions ===== */\n\n';

function inject(source, label) {
  if (!source.includes('const subjSel')) throw new Error(`${label}: marker not found`);
  return source.replace('const subjSel', block + 'const subjSel');
}

function updateFallback(source) {
  return source
    .replace(/This subject's generator isn't built yet — Arithmetic, Prime Factorization, Algebra, Algebra — Quadratic Equations, Geometry, Trigonometry, Square Roots &(?:amp;)? Radicals and Precalculus are live so far; the rest slot into this same page as they're built\./g,
      'Every subject in this selector has a generator. Answers are checked by the audit harness.')
    .replace(/Rule set for \$\{s\} isn't written yet — Arithmetic, Prime Factorization, Algebra, Algebra — Quadratic Equations, Geometry, Trigonometry, Square Roots &(?:amp;)? Radicals and Precalculus are live so far\./g,
      'Rule set for ${s} is not available.')
    .replace(/This subject's generator is not built yet\./g, 'This subject has no generator.')
    .replace(/This subject's generator isn't built yet\./g, 'This subject has no generator.');
}

const jsOut = updateFallback(inject(html, 'js'));
const htmlOut = updateFallback(inject(htmlPage, 'html'));

fs.writeFileSync(path.join(HERE, 'src', 'generator_v3.js'), jsOut);
fs.writeFileSync(path.join(HERE, 'Mathematics_Workbook_Generator_v3.html'), htmlOut);

// A small machine-readable manifest lets the QAZ bridge and tests verify that
// every workbook subject named in the catalog actually exists.
const start = jsOut.indexOf('function ri(');
const end = jsOut.indexOf('const subjSel');
if (start < 0 || end < 0) throw new Error('catalog markers not found');
const sandbox = {};
new Function('exports', jsOut.slice(start, end) + '\n;exports.SUBJECTS = SUBJECTS;')(sandbox);
const subjects = Object.entries(sandbox.SUBJECTS).map(([name, cfg]) => ({
  name,
  guide: Boolean(cfg.guide),
  tips: Boolean(cfg.tips),
  templates: Object.fromEntries(
    Object.entries(cfg.templates || {}).map(([difficulty, list]) => [difficulty, list.length])
  ),
}));
fs.writeFileSync(
  path.join(HERE, 'src', 'workbook_catalog.json'),
  JSON.stringify(
    {
      version: '3.0.0',
      page: 'Mathematics_Workbook_Generator_v3.html',
      source: 'src/generator_v3.js',
      subjects,
    },
    null,
    2
  ) + '\n'
);
console.log('wrote src/generator_v3.js');
console.log('wrote Mathematics_Workbook_Generator_v3.html');
console.log(`wrote src/workbook_catalog.json (${subjects.length} subjects)`);
