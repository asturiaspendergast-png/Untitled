// QAZ Mathematics Workbook v3 — additional subjects.
// Injected into the v2 page scope, so ri() is available. Every template returns
// { expr, steps, answer } with a finite numeric answer. Prose answers are not
// allowed here because the audit verifies numeric answers automatically.
const v3gcd = (a, b) => { a = Math.abs(a); b = Math.abs(b); while (b) { const t = a % b; a = b; b = t; } return a || 1; };
const v3lcm = (a, b) => Math.abs(a * b) / v3gcd(a, b);
const v3simp = (n, d) => { const g = v3gcd(n, d); return [n / g, d / g]; };
const v3coprime = (n, start) => { let d = start; while (v3gcd(n, d) !== 1) d++; return d; };
const v3comb = (n, r) => { let out = 1; for (let i = 0; i < r; i++) out = (out * (n - i)) / (i + 1); return Math.round(out); };

const V3_GUIDES = {
  "Place Value & Number Sense": `<p style="margin-top:0">A base-ten numeral is a compact polynomial: 4,078 means 4×1000 + 0×100 + 7×10 + 8×1. The position of a digit sets its place value; zero is a placeholder that keeps the other positions aligned. Comparing numbers means comparing the highest place first.</p><p>Rounding replaces a number with the nearest value at a chosen place; the digit immediately to the right decides whether to round up or keep. Estimation uses rounding to check whether an exact answer is reasonable — it is a reasoning tool, not a guess.</p><p style="margin-bottom:0"><b>Worked example:</b> 4,867 rounded to the nearest hundred: the tens digit is 6, so round up to 4,900.</p>`,
  "Integrals": `<p style="margin-top:0">An indefinite integral reverses differentiation: ∫x^n dx = x^(n+1)/(n+1) + C for n ≠ −1. A definite integral accumulates a rate over an interval; the Fundamental Theorem evaluates it as F(b) − F(a).</p><p>For a constant rate, the integral is rate × width. For a linear function, it is the area of a trapezoid. Substitution reverses the chain rule; integration by parts reverses the product rule. Always include the differential and check by differentiating.</p><p style="margin-bottom:0"><b>Worked example:</b> ∫₀² (3x + 1) dx = [3x²/2 + x]₀² = 6 + 2 = 8.</p>`,
  "Fractions & Decimals": `<p style="margin-top:0">A fraction is a quotient of integers. Multiply numerator and denominator by the same non-zero value to get an equivalent fraction; divide both by their greatest common divisor to simplify. Add/subtract only after rewriting over a common denominator. Multiply straight across; divide by multiplying by the reciprocal.</p><p>A decimal is a base-10 fraction. Line up place values for addition and subtraction; count decimal places for multiplication. A terminating decimal has a denominator whose only prime factors are 2 and 5; otherwise it repeats.</p><p style="margin-bottom:0"><b>Worked example:</b> 2/3 + 3/4 = 8/12 + 9/12 = 17/12 = 1 5/12.</p>`,
  "Percents & Ratios": `<p style="margin-top:0">A percent is a fraction over 100. “Percent of” means multiply: p% of N = (p/100)N. Percent change compares the change to the <i>original</i> amount: (new − old)/old × 100. A ratio compares quantities; simplify by dividing both parts by their GCF. A unit rate normalises the comparison to one unit.</p><p style="margin-bottom:0"><b>Worked example:</b> A price rises from 80 to 92. Change = 12; percent change = 12/80 × 100 = 15%.</p>`,
  "Integers & Inequalities": `<p style="margin-top:0">Integers extend the number line to negatives. Adding a negative moves left; subtracting a negative is adding a positive. Same signs multiply/divide to positive, different signs to negative. Absolute value is distance from zero.</p><p>Solve an inequality like an equation, with one exception: multiplying or dividing by a negative number reverses the sign. The answer is a set, not a single value.</p><p style="margin-bottom:0"><b>Worked example:</b> −2x + 3 < 11 → −2x < 8 → x > −4.</p>`,
  "Systems of Linear Equations": `<p style="margin-top:0">A system is two or more equations that must hold at once. Graphically, the solution is the intersection. Substitution solves one equation for a variable; elimination adds or subtracts multiples to remove one. Parallel lines with different intercepts have no solution; the same line has infinitely many.</p><p style="margin-bottom:0"><b>Worked example:</b> x + y = 7 and 2x − y = 2. Add: 3x = 9, x = 3, y = 4.</p>`,
  "Exponents & Logarithms": `<p style="margin-top:0">For positive bases: a^m × a^n = a^(m+n); a^m ÷ a^n = a^(m−n); (a^m)^n = a^(mn); a^0 = 1; a^(−n) = 1/a^n. A logarithm is the inverse: log_b(x) = y means b^y = x. The domain is x > 0.</p><p style="margin-bottom:0"><b>Worked example:</b> 2^(x+1) = 32 = 2^5, so x + 1 = 5 and x = 4.</p>`,
  "Sequences & Series": `<p style="margin-top:0">Arithmetic: a_n = a₁ + (n−1)d. Geometric: a_n = a₁r^(n−1). Arithmetic sum: S_n = n(a₁ + a_n)/2. Finite geometric sum: S_n = a₁(1 − r^n)/(1 − r), r ≠ 1. Infinite geometric sum converges only for |r| < 1: a₁/(1 − r).</p><p style="margin-bottom:0"><b>Worked example:</b> 3, 7, 11, … has d = 4. a₁₀ = 3 + 9×4 = 39; S₁₀ = 10(3 + 39)/2 = 210.</p>`,
  "Multivariable Calculus": `<p style="margin-top:0">A partial derivative holds the other variables constant. The gradient collects the partials. A double integral accumulates over a region; for a rectangle with constant integrand, area × value. Lagrange multipliers solve constrained optimisation by setting ∇f = λ∇g.</p><p style="margin-bottom:0"><b>Worked example:</b> Minimise x² + y² subject to x + y = 2. ∇f = (2x, 2y) = λ(1, 1), so x = y = 1; minimum = 2.</p>`,
  "Proof & Logic": `<p style="margin-top:0">A truth table for n propositions has 2^n rows. A universal claim is disproved by one counterexample; an existential claim is proved by one witness. Counting: permutations order matters, combinations do not. A proof is a chain of justified inferences from definitions and assumptions.</p><p style="margin-bottom:0"><b>Worked example:</b> The sum of two odd integers is even: a = 2m + 1, b = 2n + 1, so a + b = 2(m + n + 1).</p>`,
};

const V3_TIPS = {
  "Place Value & Number Sense": `<p style="margin-top:0">Nested under Place Value & Number Sense specifically.</p><ul><li>Write the place-value chart before comparing or rounding; the columns prevent off-by-one errors.</li><li>A zero in the middle of a numeral is doing work — say its place aloud.</li><li>Estimate first, compute second, compare third. The comparison is the check.</li></ul>`,
  "Integrals": `<p style="margin-top:0">Nested under Integrals specifically.</p><ul><li>Differentiate your antiderivative to check it before evaluating bounds.</li><li>For a definite integral, substitute the bounds only after finding the antiderivative.</li><li>Sketch the region: area below the axis counts as negative in a signed integral.</li><li>Keep exact fractions until the final decimal request.</li></ul>`,
  "Fractions & Decimals": `<p style="margin-top:0"><b>Simplify before multiplying</b> — cancel common factors across the numerators and denominators.</p><ul><li>Use the least common multiple, not always the product, for unlike denominators.</li><li>0.375 = 375/1000 = 3/8. Read the place value, then simplify.</li><li>Check a fraction answer by estimating: 17/12 is a little more than 1.</li></ul>`,
  "Percents & Ratios": `<p style="margin-top:0"><b>Build percents from 10%, 5% and 1%</b> instead of reaching for a calculator.</p><ul><li>Percent increase: ×(1 + p/100); decrease: ×(1 − p/100).</li><li>Percent change always divides by the <i>old</i> value.</li><li>A ratio a:b simplifies by dividing both parts by gcd(a,b).</li></ul>`,
  "Integers & Inequalities": `<p style="margin-top:0"><b>Rewrite subtraction as adding the opposite</b> to reduce sign errors.</p><ul><li>Count negative signs in a product: odd count → negative.</li><li>Dividing by a negative flips the inequality.</li><li>Test one value from each side of the boundary.</li></ul>`,
  "Systems of Linear Equations": `<p style="margin-top:0"><b>Look at the slopes first.</b> Different slopes → one solution; same slope and same intercept → infinite; same slope and different intercept → none.</p><ul><li>Add equations when coefficients are opposites; subtract when they are equal.</li><li>Substitute when a variable has coefficient 1 or −1.</li><li>Always check in both original equations.</li></ul>`,
  "Exponents & Logarithms": `<p style="margin-top:0"><b>A log is an exponent, not a multiplier.</b> log(2x) ≠ 2 log x.</p><ul><li>Express both sides with the same base before taking logs.</li><li>For a log equation, reject solutions that make an argument ≤ 0.</li><li>Growth/decay: identify whether the rate is per period or continuous.</li></ul>`,
  "Sequences & Series": `<p style="margin-top:0"><b>Classify from the first three terms.</b> Constant difference → arithmetic; constant ratio → geometric.</p><ul><li>For an arithmetic sum, average the first and last terms and multiply by the count.</li><li>Never use the infinite geometric formula when |r| ≥ 1.</li><li>Write the index bounds explicitly in sigma notation.</li></ul>`,
  "Multivariable Calculus": `<p style="margin-top:0"><b>Draw the region before writing bounds.</b></p><ul><li>For a constraint, check the boundary as well as the Lagrange equations.</li><li>The Hessian classifies a critical point only when the gradient is zero.</li><li>Do not forget the Jacobian when changing coordinates.</li></ul>`,
  "Proof & Logic": `<p style="margin-top:0"><b>Write the definitions before the proof.</b> Most gaps are missing definitions.</p><ul><li>For “at least one”, try a constructive witness; for “no”, try contradiction.</li><li>In counting, decide order and repetition before choosing a formula.</li><li>Induction needs a base case and a transition that uses the hypothesis.</li></ul>`,
};

const V3_TEMPLATES = {
  "Fractions & Decimals": {
    easy: [
      () => { const n = ri(1, 5), d = v3coprime(n, n + ri(2, 6)), k = ri(2, 5); const [sn, sd] = v3simp(n * k, d * k); return { expr: `Simplify ${n * k}/${d * k}. What is the numerator of the simplified fraction?`, steps: [`Divide numerator and denominator by ${v3gcd(n * k, d * k)}`, `${n * k} ÷ ${v3gcd(n * k, d * k)} = ${sn}`, `Simplified: ${sn}/${sd}`], answer: sn }; },
      () => { const d = ri(5, 12), a = ri(1, d - 1), b = ri(1, d - 1); const [sn, sd] = v3simp(a + b, d); return { expr: `${a}/${d} + ${b}/${d} = ? What is the numerator of the simplified sum?`, steps: [`Same denominator: (${a} + ${b})/${d} = ${a + b}/${d}`, `Simplify: ${a + b}/${d} = ${sn}/${sd}`], answer: sn }; },
    ],
    medium: [
      () => { const d1 = ri(2, 6); let d2 = ri(2, 6); if (d2 === d1) d2 = (d1 % 6) + 1; const a = ri(1, d1 - 1), b = ri(1, d2 - 1); const num = a * d2 + b * d1, den = d1 * d2; const [sn, sd] = v3simp(num, den); return { expr: `${a}/${d1} + ${b}/${d2} = ? What is the numerator of the simplified sum?`, steps: [`Common denominator ${den}: ${a * d2}/${den} + ${b * d1}/${den}`, `= ${num}/${den} = ${sn}/${sd}`], answer: sn }; },
      () => { const a = ri(1, 6), b = ri(a + 1, 9), c = ri(1, 6), d = ri(c + 1, 9); const [sn, sd] = v3simp(a * c, b * d); return { expr: `${a}/${b} × ${c}/${d} = ? What is the numerator of the simplified product?`, steps: [`Multiply numerators and denominators: ${a * c}/${b * d}`, `Simplify: ${sn}/${sd}`], answer: sn }; },
    ],
    hard: [
      () => { const a = ri(1, 5), b = ri(a + 1, 8), c = ri(1, 5), d = ri(c + 1, 8); const [sn, sd] = v3simp(a * d, b * c); return { expr: `${a}/${b} ÷ ${c}/${d} = ? What is the denominator of the simplified quotient?`, steps: [`Multiply by the reciprocal: ${a}/${b} × ${d}/${c} = ${a * d}/${b * c}`, `Simplify: ${sn}/${sd}`], answer: sd }; },
      () => { const decimals = [[0.125, 8], [0.375, 8], [0.625, 8], [0.875, 8], [0.25, 4], [0.75, 4], [0.2, 5], [0.4, 5]]; const [value, den] = decimals[ri(0, decimals.length - 1)]; return { expr: `Write ${value} as a fraction in lowest terms. What is the denominator?`, steps: [`Use the place value: ${value} = ${Math.round(value * 1000)}/1000`, `Simplify by the greatest common divisor`, `Denominator = ${den}`], answer: den }; },
    ],
  },

  "Percents & Ratios": {
    easy: [
      () => { const p = [10, 20, 25, 50][ri(0, 3)], factor = 100 / p, m = ri(2, 12); const base = factor * m; return { expr: `Find ${p}% of ${base}.`, steps: [`${p}% = ${p}/100`, `${p}/100 × ${base} = ${m}`], answer: m }; },
      () => { const a = ri(10, 89), b = ri(10, 89); return { expr: `${(a / 10).toFixed(1)} + ${(b / 10).toFixed(1)} = ?`, steps: [`Line up tenths: ${a} tenths + ${b} tenths = ${a + b} tenths`, `= ${((a + b) / 10).toFixed(1)}`], answer: (a + b) / 10 }; },
    ],
    medium: [
      () => { const p = ri(1, 5) * 10, old = ri(2, 10) * 20, change = (old * p) / 100, now = old + change; return { expr: `A price rises from ${old} to ${now}. What is the percent increase?`, steps: [`Change = ${now} − ${old} = ${change}`, `Percent change = ${change}/${old} × 100 = ${p}%`], answer: p }; },
      () => { const a = ri(2, 9), b = ri(10, 20); const [ra, rb] = v3simp(a, b); const k = ri(2, 5); return { expr: `Simplify the ratio ${ra * k}:${rb * k}. What is the first term?`, steps: [`Divide both parts by ${v3gcd(ra * k, rb * k)}`, `${ra * k}:${rb * k} = ${ra}:${rb}`], answer: ra }; },
    ],
    hard: [
      () => { const p1 = ri(1, 4) * 10, p2 = ri(1, 4) * 10; const value = 100 * (1 + p1 / 100) * (1 - p2 / 100); return { expr: `A price starts at 100, rises ${p1}%, then falls ${p2}%. What is the final price?`, steps: [`After the rise: 100 × ${1 + p1 / 100} = ${100 * (1 + p1 / 100)}`, `After the fall: × ${1 - p2 / 100} = ${value.toFixed(2)}`], answer: Math.round(value * 100) / 100 }; },
      () => { const q = ri(2, 8), rate = ri(2, 9), total = q * rate; return { expr: `${q} items cost ${total} units. What is the unit rate?`, steps: [`Unit rate = total ÷ quantity`, `${total} ÷ ${q} = ${rate}`], answer: rate }; },
    ],
  },

  "Integers & Inequalities": {
    easy: [
      () => { const a = ri(-15, 15), b = ri(-15, 15); const op = ri(0, 1) ? "+" : "−"; const ans = op === "+" ? a + b : a - b; return { expr: `(${a}) ${op === "+" ? "+" : "−"} (${b}) = ?`, steps: [`${op === "+" ? "Add the signed values" : "Subtract: add the opposite"}`, `Answer: ${ans}`], answer: ans }; },
      () => { const a = ri(-20, 20); return { expr: `|${a}| = ?`, steps: [`Absolute value is distance from zero`, `Distance = ${Math.abs(a)}`], answer: Math.abs(a) }; },
    ],
    medium: [
      () => { const a = ri(2, 5), k = ri(1, 6), b = ri(-5, 5), c = b + a * k; const term = b === 0 ? `${a}x` : b < 0 ? `${a}x − ${Math.abs(b)}` : `${a}x + ${b}`; const undo = b === 0 ? 'The constant term is zero' : b < 0 ? `Add ${Math.abs(b)}` : `Subtract ${b}`; return { expr: `Solve ${term} < ${c}. What is the largest integer value of x?`, steps: [undo + `: ${a}x < ${c - b}`, `Divide by ${a}: x < ${k}`, `Largest integer is ${k - 1}`], answer: k - 1 }; },
      () => { const a = ri(-9, -2), b = ri(-9, -2); return { expr: `(${a}) × (${b}) = ?`, steps: [`Same signs multiply to positive`, `${Math.abs(a)} × ${Math.abs(b)} = ${a * b}`], answer: a * b }; },
    ],
    hard: [
      () => { const a = ri(2, 5), k = ri(-6, 6), b = ri(-5, 5), c = b - a * k; const undo = b === 0 ? 'The constant term is zero' : b < 0 ? `Add ${Math.abs(b)}` : `Subtract ${b}`; return { expr: `Solve ${b} − ${a}x < ${c}. What is the smallest integer value of x?`, steps: [undo + `: −${a}x < ${c - b}`, `Divide by −${a} and flip: x > ${(b - c) / a}`, `Smallest integer is ${(b - c) / a + 1}`], answer: (b - c) / a + 1 }; },
      () => { const a = ri(-5, 5), b = ri(2, 6); return { expr: `How many integer values of x satisfy |x − ${a}| < ${b}?`, steps: [`The interval is ${a - b} < x < ${a + b}`, `Integers from ${a - b + 1} to ${a + b - 1}: ${2 * b - 1} values`], answer: 2 * b - 1 }; },
    ],
  },

  "Systems of Linear Equations": {
    easy: [
      () => { const x = ri(1, 9), y = ri(1, 9), s = x + y, d = x - y; return { expr: `Solve x + y = ${s} and x − y = ${d}. What is x?`, steps: [`Add the equations: 2x = ${s + d}`, `x = ${x}`], answer: x }; },
      () => { const m = ri(2, 5), b = ri(-5, 5), x = ri(1, 6), y = m * x + b; return { expr: `For y = ${m}x + ${b}, find y when x = ${x}.`, steps: [`Substitute: y = ${m}×${x} + ${b}`, `y = ${y}`], answer: y }; },
    ],
    medium: [
      () => { const x = ri(1, 8), y = ri(1, 8), c1 = 2 * x + 3 * y, c2 = x - y; return { expr: `Solve 2x + 3y = ${c1} and x − y = ${c2}. What is x?`, steps: [`From the second equation: x = y + ${c2}`, `Substitute: 2(y + ${c2}) + 3y = ${c1}`, `5y = ${c1 - 2 * c2}, y = ${y}; x = ${x}`], answer: x }; },
      () => { const m = ri(2, 5), b = ri(1, 4), b2 = b + ri(2, 5); return { expr: `How many solutions does the system y = ${m}x + ${b} and y = ${m}x + ${b2} have?`, steps: [`The lines have the same slope ${m}`, `The intercepts differ, so the lines are parallel and never meet`, `Number of solutions: 0`], answer: 0 }; },
    ],
    hard: [
      () => { const x = ri(1, 6), y = ri(1, 6), c1 = 3 * x + 2 * y, c2 = 5 * x - 4 * y; return { expr: `Solve 3x + 2y = ${c1} and 5x − 4y = ${c2}. What is y?`, steps: [`Multiply the first equation by 2: 6x + 4y = ${2 * c1}`, `Add the second: 11x = ${2 * c1 + c2}, x = ${x}`, `Substitute: 3(${x}) + 2y = ${c1}, so y = ${y}`], answer: y }; },
      () => { const x = ri(10, 40), y = ri(1, 9), s = x + y, d = x - y; return { expr: `Two numbers have sum ${s} and difference ${d}. What is the larger number?`, steps: [`Add: 2 × larger = ${s + d}`, `Larger = ${x}`], answer: x }; },
    ],
  },

  "Exponents & Logarithms": {
    easy: [
      () => { const a = ri(2, 5), m = ri(2, 5), n = ri(2, 5); return { expr: `${a}^${m} × ${a}^${n} = ${a}^? What is the missing exponent?`, steps: [`Add exponents when multiplying like bases`, `${m} + ${n} = ${m + n}`], answer: m + n }; },
      () => { const b = ri(2, 5), k = ri(1, 4); return { expr: `log_${b}(${Math.pow(b, k)}) = ?`, steps: [`${Math.pow(b, k)} = ${b}^${k}`, `log_${b}(${b}^${k}) = ${k}`], answer: k }; },
    ],
    medium: [
      () => { const a = ri(1, 4), b = ri(a + 2, a + 6); return { expr: `Solve 2^(x + ${a}) = 2^${b}. What is x?`, steps: [`Same base, so equate exponents: x + ${a} = ${b}`, `x = ${b - a}`], answer: b - a }; },
      () => { const b = ri(2, 4), x = ri(2, 5), y = ri(2, 5); return { expr: `log_${b}(${x}) + log_${b}(${y}) = log_${b}(?). What is the missing argument?`, steps: [`Add logs → multiply arguments`, `${x} × ${y} = ${x * y}`], answer: x * y }; },
    ],
    hard: [
      () => { const b = ri(2, 4), k = ri(2, 4); return { expr: `Solve ${b}^(x + 1) = ${Math.pow(b, k)}. What is x?`, steps: [`Write the right side as ${b}^${k}`, `x + 1 = ${k}, so x = ${k - 1}`], answer: k - 1 }; },
      () => { const x = ri(2, 4), k = ri(2, 4); return { expr: `Solve log_${x}(N) = ${k}. What is N?`, steps: [`Rewrite: N = ${x}^${k}`, `N = ${Math.pow(x, k)}`], answer: Math.pow(x, k) }; },
    ],
  },

  "Sequences & Series": {
    easy: [
      () => { const a1 = ri(1, 9), d = ri(2, 6), n = ri(4, 12); return { expr: `An arithmetic sequence starts at ${a1} with common difference ${d}. What is term ${n}?`, steps: [`a_n = a₁ + (n−1)d`, `${a1} + ${n - 1}×${d} = ${a1 + (n - 1) * d}`], answer: a1 + (n - 1) * d }; },
      () => { const a1 = ri(1, 4), r = ri(2, 3), n = ri(2, 5); return { expr: `A geometric sequence starts at ${a1} with ratio ${r}. What is term ${n}?`, steps: [`a_n = a₁r^(n−1)`, `${a1} × ${r}^${n - 1} = ${a1 * Math.pow(r, n - 1)}`], answer: a1 * Math.pow(r, n - 1) }; },
    ],
    medium: [
      () => { const a1 = ri(1, 5), d = ri(2, 5), n = ri(4, 10); const sum = (n * (2 * a1 + (n - 1) * d)) / 2; return { expr: `Find the sum of the first ${n} terms of the arithmetic sequence with first term ${a1} and difference ${d}.`, steps: [`S_n = n/2 × (2a₁ + (n−1)d)`, `${n}/2 × (${2 * a1} + ${(n - 1) * d}) = ${sum}`], answer: sum }; },
      () => { const a1 = ri(1, 4), r = ri(2, 3), n = ri(2, 5); const sum = (a1 * (1 - Math.pow(r, n))) / (1 - r); return { expr: `Find the sum of the first ${n} terms of ${a1}, ${a1 * r}, ${a1 * r * r}, …`, steps: [`S_n = a₁(1 − r^n)/(1 − r)`, `${a1}(1 − ${r}^${n})/(1 − ${r}) = ${sum}`], answer: sum }; },
    ],
    hard: [
      () => { const r = [2, 3, 4][ri(0, 2)], k = ri(1, 5), a1 = k * (r - 1); return { expr: `Find the infinite sum of the geometric series with first term ${a1} and ratio 1/${r}.`, steps: [`S = a₁/(1 − r)`, `${a1}/(1 − 1/${r}) = ${a1} × ${r}/${r - 1} = ${a1 * r / (r - 1)}`], answer: a1 * r / (r - 1) }; },
      () => { const n = ri(3, 9); return { expr: `What is the sum of the first ${n} odd positive integers?`, steps: [`The sum of the first n odd numbers is n²`, `${n}² = ${n * n}`], answer: n * n }; },
    ],
  },

  "Multivariable Calculus": {
    easy: [
      () => { const a = ri(1, 5), b = ri(1, 5), x = ri(1, 4); return { expr: `For f(x,y) = ${a}x² + ${b}y², find ∂f/∂x at x = ${x}.`, steps: [`∂f/∂x = ${2 * a}x`, `At x = ${x}: ${2 * a} × ${x} = ${2 * a * x}`], answer: 2 * a * x }; },
      () => { const a = ri(2, 6), x = ri(1, 4); return { expr: `For f(x,y) = ${a}xy, find ∂f/∂y at x = ${x}.`, steps: [`∂f/∂y = ${a}x`, `At x = ${x}: ${a} × ${x} = ${a * x}`], answer: a * x }; },
    ],
    medium: [
      () => { const a = ri(2, 5), b = ri(2, 5), c = ri(1, 4); return { expr: `Evaluate the double integral of ${c} over the rectangle 0 ≤ x ≤ ${a}, 0 ≤ y ≤ ${b}.`, steps: [`Area = ${a} × ${b} = ${a * b}`, `Integral = ${c} × area = ${a * b * c}`], answer: a * b * c }; },
      () => { const a = ri(1, 4), x = ri(1, 3), y = ri(1, 3); return { expr: `For f(x,y) = x²y, find ∂f/∂x at (${x}, ${y}).`, steps: [`∂f/∂x = 2xy`, `2 × ${x} × ${y} = ${2 * x * y}`], answer: 2 * x * y }; },
    ],
    hard: [
      () => { const s = ri(3, 8); return { expr: `Minimise f(x,y) = x² + y² subject to x + y = ${s}. What is the minimum value?`, steps: [`Lagrange: 2x = λ, 2y = λ, so x = y`, `2x = ${s}, x = ${s / 2}; f = 2(${s / 2})² = ${s * s / 2}`], answer: (s * s) / 2 }; },
      () => { const a = ri(1, 4), b = ri(1, 4); return { expr: `Evaluate the double integral of x + y over 0 ≤ x ≤ ${a}, 0 ≤ y ≤ ${b}.`, steps: [`Inner integral in y: xy + y²/2 from 0 to ${b} = ${b}x + ${b * b}/2`, `Outer integral in x: ${b}x²/2 + ${b * b}x/2 from 0 to ${a}`, `= ${b * a * a}/2 + ${a * b * b}/2 = ${a * b * (a + b) / 2}`], answer: a * b * (a + b) / 2 }; },
    ],
  },

  "Place Value & Number Sense": {
    easy: [
      () => { const digits = [4, 0, 7, 8], place = [1000, 100, 10, 1]; const i = ri(0, 3); const value = digits[i] * place[i]; return { expr: `In 4,078, what is the value of the digit ${digits[i]}?`, steps: [`${digits[i]} sits in the ${place[i] === 1000 ? 'thousands' : place[i] === 100 ? 'hundreds' : place[i] === 10 ? 'tens' : 'ones'} place`, `${digits[i]} × ${place[i]} = ${value}`], answer: value }; },
      () => { const n = ri(2, 9), rest = ri(100, 999); return { expr: `Write ${n * 1000 + rest} in expanded form. What is the coefficient of 1000?`, steps: [`The thousands digit is ${n}`, `Coefficient of 1000 = ${n}`], answer: n }; },
      () => { const a = ri(1000, 9999), b = ri(1000, 9999); return { expr: `Which is greater: ${a} or ${b}? Answer 1 for the first, 2 for the second.`, steps: [`Compare thousands first, then hundreds, tens and ones`, `${Math.max(a, b)} is larger`], answer: a > b ? 1 : 2 }; },
    ],
    medium: [
      () => { const n = ri(1000, 9999); const rounded = Math.round(n / 100) * 100; return { expr: `Round ${n} to the nearest hundred.`, steps: [`Look at the tens digit`, `${n} rounds to ${rounded}`], answer: rounded }; },
      () => { const n = ri(1, 9), d = ri(10, 99); const value = n + d / 100; const rounded = Math.round(value * 10) / 10; return { expr: `Round ${value.toFixed(2)} to the nearest tenth.`, steps: [`Look at the hundredths digit`, `${value.toFixed(2)} rounds to ${rounded.toFixed(1)}`], answer: rounded }; },
      () => { const a = ri(2, 8) * 100 + ri(0, 49), b = ri(2, 8) * 100 + ri(50, 99); return { expr: `Estimate ${a} + ${b} by rounding each number to the nearest hundred.`, steps: [`${a} ≈ ${Math.round(a / 100) * 100}`, `${b} ≈ ${Math.round(b / 100) * 100}`, `Sum ≈ ${Math.round(a / 100) * 100 + Math.round(b / 100) * 100}`], answer: Math.round(a / 100) * 100 + Math.round(b / 100) * 100 }; },
    ],
    hard: [
      () => { const t = ri(1, 9), h = ri(0, 9), te = ri(0, 9), o = ri(0, 9); const n = t * 1000 + h * 100 + te * 10 + o; return { expr: `A number has ${t} thousands, ${h} hundreds, ${te} tens and ${o} ones. What is the number?`, steps: [`${t}×1000 + ${h}×100 + ${te}×10 + ${o}`, `= ${n}`], answer: n }; },
      () => { const a = ri(1, 9), b = ri(0, 9), c = ri(0, 9); const value = a + b / 10 + c / 100; return { expr: `In ${value.toFixed(2)}, what is the value of the tenths digit ${b}?`, steps: [`${b} is in the tenths place`, `Value = ${b} × 0.1 = ${(b / 10).toFixed(1)}`], answer: b / 10 }; },
      () => { const n = ri(2, 9) * 1000 + ri(0, 999); const rounded = Math.round(n / 1000) * 1000; return { expr: `Estimate ${n} × 4 by rounding ${n} to the nearest thousand.`, steps: [`${n} ≈ ${rounded}`, `${rounded} × 4 = ${rounded * 4}`], answer: rounded * 4 }; },
    ],
  },

  "Integrals": {
    easy: [
      () => { const a = ri(2, 9), n = ri(2, 4); return { expr: `Find ∫ ${a * (n + 1)}x^${n} dx. What is the coefficient of x^${n + 1}?`, steps: [`∫ kx^n dx = k/(n+1) x^(n+1)`, `${a * (n + 1)}/${n + 1} = ${a}`], answer: a }; },
      () => { const a = ri(1, 8), b = ri(1, 6), c = ri(2, 6); return { expr: `Evaluate ∫ from ${a} to ${b} of ${c} dx.`, steps: [`∫ ${c} dx = ${c}x`, `${c}(${b} − ${a}) = ${c * (b - a)}`], answer: c * (b - a) }; },
    ],
    medium: [
      () => { const a = ri(1, 5), b = ri(1, 6), c = ri(0, 4); const value = (a * b * b) / 2 + c * b; return { expr: `Evaluate ∫ from 0 to ${b} of (${a}x + ${c}) dx.`, steps: [`Antiderivative: ${a}x²/2 + ${c}x`, `At ${b}: ${a}×${b * b}/2 + ${c}×${b} = ${value}`], answer: value }; },
      () => { const k = ri(1, 5), b = ri(2, 6); return { expr: `Find the area under y = ${k}x from x = 0 to x = ${b}.`, steps: [`∫ ${k}x dx = ${k}x²/2`, `Area = ${k}×${b * b}/2 = ${k * b * b / 2}`], answer: k * b * b / 2 }; },
    ],
    hard: [
      () => { const a = ri(1, 4), b = ri(2, 5), c = ri(1, 4); return { expr: `Evaluate ∫ from ${a} to ${b} of ${3 * c}x² dx.`, steps: [`Antiderivative: ${c}x³`, `${c}(${b ** 3} − ${a ** 3}) = ${c * (b ** 3 - a ** 3)}`], answer: c * (b ** 3 - a ** 3) }; },
      () => { return { expr: `Evaluate ∫ from 0 to 1 of (x² + 2x) dx. Give the exact value as a decimal.`, steps: [`Antiderivative: x³/3 + x²`, `At 1: 1/3 + 1 = 4/3`, `4/3 ≈ 1.3333`], answer: 4 / 3 }; },
    ],
  },

  "Proof & Logic": {
    easy: [
      () => { const n = ri(2, 5); return { expr: `How many rows does a truth table for ${n} propositions have?`, steps: [`Each proposition has 2 truth values`, `2^${n} = ${Math.pow(2, n)}`], answer: Math.pow(2, n) }; },
      () => { const n = ri(2, 6); return { expr: `How many subsets does a ${n}-element set have, including the empty set and the whole set?`, steps: [`Each element is in or out: 2 choices`, `2^${n} = ${Math.pow(2, n)}`], answer: Math.pow(2, n) }; },
    ],
    medium: [
      () => { const n = ri(4, 9), r = ri(2, 3); return { expr: `How many ways can a committee of ${r} be chosen from ${n} people?`, steps: [`Order does not matter: C(${n},${r})`, `C(${n},${r}) = ${v3comb(n, r)}`], answer: v3comb(n, r) }; },
      () => { const n = ri(3, 8); return { expr: `How many edges does a complete graph on ${n} vertices have?`, steps: [`Each pair of vertices is one edge`, `C(${n},2) = ${(n * (n - 1)) / 2}`], answer: (n * (n - 1)) / 2 }; },
    ],
    hard: [
      () => { const n = ri(3, 6); return { expr: `In a truth table for ${n} propositions, how many rows have exactly one proposition true?`, steps: [`Choose which proposition is true: ${n} choices`, `Every other proposition is false: 2^${n - 1} = ${Math.pow(2, n - 1)} rows for each choice`, `Total: ${n} × ${Math.pow(2, n - 1)} = ${n * Math.pow(2, n - 1)}`], answer: n * Math.pow(2, n - 1) }; },
      () => { const n = ri(10, 30), a = ri(2, 4), b = ri(3, 5); const count = Math.floor(n / a) + Math.floor(n / b) - Math.floor(n / v3lcm(a, b)); return { expr: `How many integers from 1 to ${n} are divisible by ${a} or ${b}?`, steps: [`Multiples of ${a}: ${Math.floor(n / a)}`, `Multiples of ${b}: ${Math.floor(n / b)}`, `Subtract overlap (multiples of ${v3lcm(a, b)}): ${Math.floor(n / v3lcm(a, b))}`, `Total: ${count}`], answer: count }; },
    ],
  },
};

// Guide and tip sets for the pre-existing advanced subjects. Their templates
// arrived in v2; these close the missing-instruction gap the audit found.
const V3_MORE_GUIDES = {
  "Calculus": `<p style="margin-top:0">A limit describes the value a function approaches, not necessarily the value it takes. A derivative is the limit of a difference quotient: the instantaneous rate of change and the slope of the tangent line. An integral accumulates infinitely many infinitesimal pieces.</p><p>The Fundamental Theorem of Calculus links the two: differentiating an accumulation function returns the original rate. Master the power, product, quotient and chain rules, then use the first derivative for monotonicity and the second for concavity.</p><p style="margin-bottom:0"><b>Worked example:</b> d/dx (x³ − 3x) = 3x² − 3; setting it to zero gives critical points x = ±1.</p>`,
  "Linear algebra": `<p style="margin-top:0">A matrix is a linear map between vector spaces, not just a grid of numbers. Row reduction exposes rank, pivot columns, null space and consistency. A system Ax = b has a solution exactly when b lies in the column space of A.</p><p>Determinants measure signed volume scaling. Eigenvalues solve det(A − λI) = 0; eigenvectors are the directions the map only stretches. Orthogonality, projections and least squares turn geometry into computation.</p><p style="margin-bottom:0"><b>Worked example:</b> For A = [[2,1],[1,2]], det(A − λI) = (2−λ)² − 1 = 0 gives λ = 1, 3.</p>`,
  "Discrete mathematics": `<p style="margin-top:0">Discrete mathematics studies structures with separated, countable pieces: sets, relations, graphs, trees, integers and logical formulas. Induction proves a statement for all natural numbers from a base case and a transition step.</p><p>Graph vocabulary matters: vertices, edges, degree, path, cycle, connectivity, Euler and Hamiltonian circuits. Counting often reduces to deciding whether order and repetition matter, then applying permutations or combinations.</p><p style="margin-bottom:0"><b>Worked example:</b> A complete graph on n vertices has C(n,2) edges because every pair defines exactly one edge.</p>`,
  "Probability": `<p style="margin-top:0">A probability model has a sample space and a rule assigning each event a number in [0,1]. P(A) = |A|/|Ω| only when outcomes are equally likely. Conditional probability restricts the sample space: P(A|B) = P(A∩B)/P(B).</p><p>Independence means P(A∩B) = P(A)P(B). Bayes' theorem reverses a conditional, updating a prior with a likelihood. Expectation is a weighted average; variance measures spread around it.</p><p style="margin-bottom:0"><b>Worked example:</b> Two fair dice: P(sum = 7) = 6/36 = 1/6, because six ordered pairs give 7.</p>`,
  "Statistics": `<p style="margin-top:0">Statistics separates describing data from inferring beyond it. Describe with shape, centre and spread; the mean is sensitive to outliers, the median is not. A sampling distribution describes how a statistic varies across repeated samples.</p><p>Confidence intervals quantify estimation uncertainty; hypothesis tests quantify evidence against a null model. A p-value is P(data at least this extreme | H₀), not the probability that H₀ is true. Correlation is not causation, and regression needs residual checks.</p><p style="margin-bottom:0"><b>Worked example:</b> A 95% confidence interval does not mean “95% chance the parameter is inside”; it means 95% of intervals built this way would capture it.</p>`,
  "Number theory": `<p style="margin-top:0">Number theory studies the integers: divisibility, primes, congruences and Diophantine equations. Every integer greater than 1 has a unique prime factorization. The division algorithm writes a = bq + r with 0 ≤ r < b.</p><p>Modular arithmetic works with remainders; inverses exist modulo n exactly when gcd(a,n) = 1. Fermat's little theorem, Euler's theorem and the Chinese remainder theorem are the workhorses of computation and cryptography.</p><p style="margin-bottom:0"><b>Worked example:</b> 7 ≡ 1 (mod 3), so 7² ≡ 1² = 1 (mod 3).</p>`,
  "Abstract algebra": `<p style="margin-top:0">Abstract algebra isolates structure: a group is a set with an associative operation, an identity and inverses. A ring adds a second operation with distributivity; a field makes every non-zero element invertible.</p><p>Homomorphisms preserve structure, kernels measure what is collapsed, and quotient structures identify elements that become equivalent. Examples are essential: symmetries form groups, integers modulo n form rings, and finite fields underlie coding and cryptography.</p><p style="margin-bottom:0"><b>Worked example:</b> The integers under addition form a group; the non-zero integers under multiplication do not, because 2 has no integer inverse.</p>`,
  "Real analysis": `<p style="margin-top:0">Real analysis makes calculus rigorous. The completeness of the reals — every non-empty bounded-above set has a least upper bound — separates ℝ from ℚ. Convergence of sequences and series is defined with ε and N, continuity with ε and δ.</p><p>Compactness, uniform continuity, uniform convergence and the interchange of limits are the central technical issues. A pointwise limit of continuous functions need not be continuous; uniform convergence repairs that.</p><p style="margin-bottom:0"><b>Worked example:</b> The sequence 1, 1/2, 1/3, … converges to 0: given ε > 0, choose N > 1/ε.</p>`,
  "Complex analysis": `<p style="margin-top:0">Complex numbers add a two-dimensional geometry: z = x + iy, with |z| the distance from the origin and arg z the angle. Complex differentiability is much stronger than real differentiability; it forces the Cauchy–Riemann equations.</p><p>Analytic functions are locally power series, and contour integrals compute residues: ∮ f(z) dz = 2πi Σ Res. Cauchy's theorem, Cauchy's integral formula and the residue theorem turn hard real integrals into bookkeeping.</p><p style="margin-bottom:0"><b>Worked example:</b> Res(e^z/z, 0) = e⁰ = 1, so the integral around a small circle is 2πi.</p>`,
  "Differential equations": `<p style="margin-top:0">A differential equation relates a function to its derivatives and encodes a rate law. Order is the highest derivative; linear equations superposition, and initial conditions select a particular solution.</p><p>Separable equations integrate after separation. First-order linear equations use an integrating factor. Constant-coefficient second-order equations use the characteristic equation; repeated and complex roots change the form of the solution. Systems and phase portraits describe coupled behaviour.</p><p style="margin-bottom:0"><b>Worked example:</b> y′ = ky has y = Ce^{kt}; the sign of k decides growth or decay.</p>`,
  "Numerical mathematics": `<p style="margin-top:0">Numerical mathematics approximates continuous problems with finitely many operations, then asks how error and cost scale. Floating point has finite precision: cancellation, overflow, underflow and conditioning all matter.</p><p>Root finding uses bisection, Newton or secant methods with different convergence guarantees. Quadrature approximates integrals; interpolation and least squares approximate functions and data. A method is useful only when it is stable and its error is controlled.</p><p style="margin-bottom:0"><b>Worked example:</b> Bisection halves the bracket each step: after n steps the error is at most (b−a)/2ⁿ.</p>`,
  "Mathematical logic": `<p style="margin-top:0">Logic separates syntax (well-formed formulas) from semantics (truth in a structure). Connectives are defined by truth tables; quantifiers range over a domain. An argument is valid when every interpretation making the premises true makes the conclusion true.</p><p>Proof systems generate theorems from axioms and inference rules. Soundness says everything provable is true; completeness says everything true is provable. First-order logic is complete, but Gödel's incompleteness theorems limit any sufficiently expressive consistent system.</p><p style="margin-bottom:0"><b>Worked example:</b> P → Q is false only in the row where P is true and Q is false.</p>`,
  "Optimization": `<p style="margin-top:0">Optimization chooses the best point from a feasible set. A linear program has a linear objective and linear constraints; the optimum, if it exists, occurs at a vertex. Convex problems have no local minima that are not global.</p><p>For equality constraints, Lagrange multipliers align gradients. For inequalities, Karush–Kuhn–Tucker conditions add complementary slackness. Duality gives lower bounds and certificates of optimality.</p><p style="margin-bottom:0"><b>Worked example:</b> Minimise x² + y² subject to x + y = 2: symmetry gives x = y = 1 and minimum 2.</p>`,
  "Applied mathematics": `<p style="margin-top:0">Applied mathematics turns a real question into a model, solves or simulates it, then checks whether the answer survives contact with the world. A model is a deliberate simplification, so state its assumptions and domain of validity.</p><p>Dimensional analysis catches impossible equations before computation. Scaling identifies dominant terms. Sensitivity analysis asks which parameters the conclusion depends on, and validation compares predictions with independent data.</p><p style="margin-bottom:0"><b>Worked example:</b> A pendulum's period is dimensionally T = √(L/g) times a dimensionless function of amplitude; for small angles that function is about 2π.</p>`,
  "Mathematical research": `<p style="margin-top:0">Research mathematics starts with a precise question, a survey of what is already known, and a conjecture sharp enough to be tested. Definitions are chosen because they make theorems possible; examples and counterexamples discipline the intuition.</p><p>A proof is an argument a careful reader can verify, not a narrative of discovery. Write the claim, the assumptions, the strategy and the dependency chain. Reproducibility, citation and honest reporting of partial results are part of the method.</p><p style="margin-bottom:0"><b>Worked example:</b> Before proving a general claim, test the smallest cases and look for the first counterexample; that failure often reveals the missing hypothesis.</p>`,
};

const V3_MORE_TIPS = {
  "Calculus": `<p style="margin-top:0">Nested under Calculus specifically.</p><ul><li>Write the derivative rule you are using before differentiating; most errors are dropped chain-rule factors.</li><li>For optimization, build a sign chart for the derivative rather than testing arbitrary points.</li><li>Check an integral by differentiating the result.</li></ul>`,
  "Linear algebra": `<p style="margin-top:0">Nested under Linear algebra specifically.</p><ul><li>Row reduce before computing a determinant or an inverse; it exposes the structure.</li><li>“No solution” and “infinitely many” are geometric statements about column space and null space.</li><li>Check an eigenvector by multiplying A v and comparing with λ v.</li></ul>`,
  "Discrete mathematics": `<p style="margin-top:0">Nested under Discrete mathematics specifically.</p><ul><li>Draw the graph or the small cases before counting.</li><li>For induction, write the statement P(n) explicitly, including the range of n.</li><li>Decide order and repetition before choosing a counting formula.</li></ul>`,
  "Probability": `<p style="margin-top:0">Nested under Probability specifically.</p><ul><li>Write the sample space and the event before computing a ratio.</li><li>Conditional probability changes the denominator; do not reuse the original sample space.</li><li>Check that probabilities sum to 1 and that an expectation is inside the support's range.</li></ul>`,
  "Statistics": `<p style="margin-top:0">Nested under Statistics specifically.</p><ul><li>Plot the data before choosing a summary; outliers and skew change which centre is meaningful.</li><li>A p-value is not the probability that the null hypothesis is true.</li><li>Report effect size and uncertainty, not just significance.</li></ul>`,
  "Number theory": `<p style="margin-top:0">Nested under Number theory specifically.</p><ul><li>Reduce modulo n early; large numbers are rarely needed.</li><li>Use the Euclidean algorithm for gcd, not prime factorization of large numbers.</li><li>Check whether a modular inverse exists before dividing in a congruence.</li></ul>`,
  "Abstract algebra": `<p style="margin-top:0">Nested under Abstract algebra specifically.</p><ul><li>Verify closure, associativity, identity and inverses in that order.</li><li>Keep one concrete example and one non-example for every definition.</li><li>A homomorphism's kernel is a subgroup (or ideal) — use that structure.</li></ul>`,
  "Real analysis": `<p style="margin-top:0">Nested under Real analysis specifically.</p><ul><li>Write the ε–N or ε–δ definition before trying to prove a limit.</li><li>Distinguish pointwise from uniform: the bound may not depend on the point.</li><li>Use the completeness axiom when a supremum or infimum is needed.</li></ul>`,
  "Complex analysis": `<p style="margin-top:0">Nested under Complex analysis specifically.</p><ul><li>Check the Cauchy–Riemann equations before claiming analyticity.</li><li>Locate the poles and their orders before choosing a contour.</li><li>Close the contour in the half-plane where the integrand decays.</li></ul>`,
  "Differential equations": `<p style="margin-top:0">Nested under Differential equations specifically.</p><ul><li>Classify the equation before choosing a method: separable, linear, exact, constant-coefficient.</li><li>Apply initial conditions only after finding the general solution.</li><li>Check a solution by substituting it back into the original equation.</li></ul>`,
  "Numerical mathematics": `<p style="margin-top:0">Nested under Numerical mathematics specifically.</p><ul><li>Estimate the answer before computing; a wildly different result signals a bug.</li><li>Report error and stopping criterion, not just the final iterate.</li><li>Prefer a stable algorithm over a mathematically elegant but ill-conditioned one.</li></ul>`,
  "Mathematical logic": `<p style="margin-top:0">Nested under Mathematical logic specifically.</p><ul><li>Separate the object language from the metalanguage when discussing truth.</li><li>Build a countermodel to disprove validity; a truth table is often enough.</li><li>Distinguish “not provable” from “false”.</li></ul>`,
  "Optimization": `<p style="margin-top:0">Nested under Optimization specifically.</p><ul><li>Check convexity before trusting a local optimum.</li><li>Write the KKT conditions, including complementary slackness.</li><li>Verify feasibility of every candidate, including boundary points.</li></ul>`,
  "Applied mathematics": `<p style="margin-top:0">Nested under Applied mathematics specifically.</p><ul><li>Carry units through every equation; they expose dimensional errors.</li><li>State the assumptions and the regime in which the model is valid.</li><li>Test sensitivity to the parameters you estimated least confidently.</li></ul>`,
  "Mathematical research": `<p style="margin-top:0">Nested under Mathematical research specifically.</p><ul><li>Write the precise claim before the proof; ambiguity hides gaps.</li><li>Search for the smallest counterexample before generalizing.</li><li>Keep a dependency list of lemmas so a failed step can be isolated.</li></ul>`,
};

for (const [subject, templates] of Object.entries(V3_TEMPLATES)) {
  SUBJECTS[subject] = {
    guide: V3_GUIDES[subject] || V3_MORE_GUIDES[subject],
    tips: V3_TIPS[subject] || V3_MORE_TIPS[subject],
    templates,
  };
}

// Fill instruction gaps on subjects whose templates shipped in v2. Do not
// overwrite a guide that already exists.
for (const [subject, cfg] of Object.entries(SUBJECTS)) {
  if (!cfg.guide && V3_MORE_GUIDES[subject]) cfg.guide = V3_MORE_GUIDES[subject];
  if (!cfg.tips && V3_MORE_TIPS[subject]) cfg.tips = V3_MORE_TIPS[subject];
}
