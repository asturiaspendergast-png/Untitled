// Build Mathematics_Workbook_Generator v2:
//   - fixes the 4 trigonometry templates that stated their own answer
//   - installs generators for the 15 subjects that had none
// Outputs: Mathematics_Workbook_Generator_v2.html and src/generator_v2.js
const fs = require('fs');
const path = require('path');

const HERE = __dirname;
const html = fs.readFileSync(path.join(HERE, 'src', 'generator_v1.html'), 'utf8');
const js = fs.readFileSync(path.join(HERE, 'src', 'generator_v1.js'), 'utf8');
const extra = fs.readFileSync(path.join(HERE, 'generators_v2.js'), 'utf8');

// --- replacement trigonometry templates (answer no longer stated in the prompt)
const leakFixes = `
const LEAK_FIXES = {
  "Trigonometry": {
    medium: {
      0: () => { const k = ri(2, 10); return { expr: \`A 30-60-90 triangle's shorter leg (opposite 30°) is \${k}. How long is the longer leg, to the nearest whole number?\`, steps: [\`Longer leg = shorter leg × √3\`, \`\${k} × √3 ≈ \${(k * Math.sqrt(3)).toFixed(3)}\`, \`Rounded: \${Math.round(k * Math.sqrt(3))}\`], answer: Math.round(k * Math.sqrt(3)) }; },
      1: () => { const k = ri(2, 10); return { expr: \`A 45-45-90 triangle has each leg equal to \${k}. How long is the hypotenuse, to the nearest hundredth?\`, steps: [\`Hypotenuse = leg × √2\`, \`\${k} × √2 ≈ \${(k * Math.sqrt(2)).toFixed(4)}\`, \`Rounded: \${Math.round(k * Math.sqrt(2) * 100) / 100}\`], answer: Math.round(k * Math.sqrt(2) * 100) / 100 }; },
    },
    hard: {
      1: () => { const k = ri(2, 10); return { expr: \`A tree casts a \${k} m shadow when the sun's angle of elevation is 60°. How tall is the tree, to the nearest whole metre?\`, steps: [\`tan(60°) = height ÷ shadow = √3\`, \`height = \${k} × √3 ≈ \${(k * Math.sqrt(3)).toFixed(3)}\`, \`Rounded: \${Math.round(k * Math.sqrt(3))}\`], answer: Math.round(k * Math.sqrt(3)) }; },
      2: () => { const k = ri(2, 10), H = 2 * k; return { expr: \`A \${H} m ramp makes a 30° angle with the ground. How far does it reach horizontally, to the nearest whole metre?\`, steps: [\`cos(30°) = adjacent ÷ hypotenuse = √3/2\`, \`adjacent = \${H} × √3/2 ≈ \${(H * Math.sqrt(3) / 2).toFixed(3)}\`, \`Rounded: \${Math.round(H * Math.sqrt(3) / 2)}\`], answer: Math.round(H * Math.sqrt(3) / 2) }; },
    },
  },
};
for (const [subj, spec] of Object.entries(LEAK_FIXES)) {
  if (!SUBJECTS[subj]) continue;
  for (const [diff, idxMap] of Object.entries(spec)) {
    for (const [i, fn] of Object.entries(idxMap)) {
      SUBJECTS[subj].templates[diff][Number(i)] = fn;
    }
  }
}
`;

const merge = `
for (const [subj, tpl] of Object.entries(EXTRA_TEMPLATES)) {
  if (SUBJECTS[subj]) SUBJECTS[subj].templates = tpl;
}
`;

const block =
  '\n/* ===== v2: leak fixes + missing subject generator packs ===== */\n' +
  extra +
  '\n' +
  merge +
  leakFixes +
  '\n/* ===== end v2 additions ===== */\n\n';

function inject(source, label) {
  if (!source.includes('const subjSel')) throw new Error(`${label}: marker not found`);
  return source.replace('const subjSel', block + 'const subjSel');
}

fs.writeFileSync(
  path.join(HERE, 'Mathematics_Workbook_Generator_v2.html'),
  inject(html, 'html')
);
fs.writeFileSync(path.join(HERE, 'src', 'generator_v2.js'), inject(js, 'js'));

console.log('wrote Mathematics_Workbook_Generator_v2.html');
console.log('wrote src/generator_v2.js');
