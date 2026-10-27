// Generator packs for the 15 subjects that shipped with guide text but no
// problem templates. Injected into the page scope, so ri() is available.
// Every template returns { expr, steps, answer } with a finite numeric answer,
// so the audit can verify it arithmetically.
const EXTRA_TEMPLATES = {
  "Calculus": {
    easy: [
      () => { const a = ri(2, 9), n = ri(2, 5); return { expr: `Differentiate f(x) = ${a}x^${n}. What is the coefficient of x^${n - 1}?`, steps: [`Power rule: d/dx ax^n = a·n·x^(n−1)`, `coefficient = ${a} × ${n} = ${a * n}`], answer: a * n }; },
      () => { const a = ri(2, 12), n = ri(1, 4); return { expr: `Evaluate the limit as x → ${a} of x^${n}.`, steps: [`x^${n} is a polynomial, so substitute directly`, `${a}^${n} = ${Math.pow(a, n)}`], answer: Math.pow(a, n) }; },
    ],
    medium: [
      () => { const a = ri(2, 9), n = ri(2, 4), x = ri(1, 5); return { expr: `For f(x) = ${a}x^${n}, find f′(${x}).`, steps: [`f′(x) = ${a * n}x^(${n - 1})`, `f′(${x}) = ${a * n} × ${x}^${n - 1} = ${a * n * Math.pow(x, n - 1)}`], answer: a * n * Math.pow(x, n - 1) }; },
      () => { const n = ri(2, 5), a = ri(1, 9); return { expr: `Evaluate ∫ from 0 to ${a} of ${n}x dx.`, steps: [`Antiderivative: (${n}/2)x²`, `At ${a}: ${n / 2} × ${a * a} = ${(n * a * a) / 2}`, `At 0: 0`], answer: (n * a * a) / 2 }; },
    ],
    hard: [
      () => { const a = ri(2, 8), n = ri(2, 4); const x = 2, val = a * n * Math.pow(x, n - 1); return { expr: `For f(x) = ${a}x^${n}, find f′(${x}).`, steps: [`f′(x) = ${a * n}x^${n - 1}`, `f′(${x}) = ${a * n} × ${x}^${n - 1} = ${val}`], answer: val }; },
      () => { const a = ri(2, 6), b = ri(1, 9); return { expr: `Evaluate ∫ from 1 to ${a} of ${b} dx.`, steps: [`∫ ${b} dx = ${b}x`, `${b} × ${a} − ${b} × 1 = ${b * a - b}`], answer: b * a - b }; },
    ],
  },
  "Linear algebra": {
    easy: [
      () => { const a = ri(1, 9), b = ri(1, 9), c = ri(1, 9), d = ri(1, 9); return { expr: `Find the determinant of [[${a}, ${b}], [${c}, ${d}]].`, steps: [`det = ad − bc`, `= ${a}×${d} − ${b}×${c} = ${a * d - b * c}`], answer: a * d - b * c }; },
      () => { const a = ri(1, 6), b = ri(1, 6), c = ri(1, 6); return { expr: `Find the dot product of (${a}, ${b}) and (${c}, ${c}).`, steps: [`a·b = a₁b₁ + a₂b₂`, `= ${a}×${c} + ${b}×${c} = ${a * c + b * c}`], answer: a * c + b * c }; },
    ],
    medium: [
      () => { const a = ri(2, 7), b = ri(1, 5); return { expr: `Matrix A = [[${a}, 0], [0, ${b}]] acts on (1, 1). What is the sum of the resulting components?`, steps: [`A(1,1) = (${a}, ${b})`, `sum = ${a} + ${b}`], answer: a + b }; },
      () => { const a = ri(2, 6), n = ri(2, 4); return { expr: `For the ${n}×${n} identity matrix, what is the trace?`, steps: [`The trace is the sum of diagonal entries`, `Each diagonal entry is 1, and there are ${n} of them`], answer: n }; },
    ],
    hard: [
      () => { const a = ri(2, 5), b = ri(1, 4), c = ri(1, 4), d = ri(2, 5); return { expr: `Find the trace of the product of [[${a}, ${b}], [${c}, ${d}]] with [[1, 0], [0, 1]].`, steps: [`Multiplying by the identity leaves the matrix unchanged`, `trace = ${a} + ${d}`], answer: a + d }; },
      () => { const n = ri(2, 4), k = ri(1, 3); return { expr: `A diagonal matrix has every diagonal entry equal to ${k}. Its dimension is ${n}. Find its determinant.`, steps: [`det of a diagonal matrix = product of the diagonal`, `${k}^${n} = ${Math.pow(k, n)}`], answer: Math.pow(k, n) }; },
    ],
  },
  "Discrete mathematics": {
    easy: [
      () => { const n = ri(4, 12); return { expr: `How many 2-element subsets does a ${n}-element set have?`, steps: [`C(n,2) = n(n−1)/2`, `${n}×${n - 1}/2 = ${(n * (n - 1)) / 2}`], answer: (n * (n - 1)) / 2 }; },
      () => { const n = ri(3, 8); return { expr: `How many edges does a complete graph on ${n} vertices have?`, steps: [`Each pair of vertices is one edge`, `C(${n},2) = ${(n * (n - 1)) / 2}`], answer: (n * (n - 1)) / 2 }; },
    ],
    medium: [
      () => { const n = ri(3, 6); return { expr: `How many ways can ${n} distinct items be arranged in a row?`, steps: [`That is ${n}!`, `${n}! = ${Array.from({ length: n }, (_, i) => i + 1).reduce((a, b) => a * b, 1)}`], answer: Array.from({ length: n }, (_, i) => i + 1).reduce((a, b) => a * b, 1) }; },
      () => { const n = ri(2, 6); return { expr: `A set has ${n} elements. How many subsets does it have in total (including empty and full)?`, steps: [`Each element is in or out: 2 choices each`, `2^${n} = ${Math.pow(2, n)}`], answer: Math.pow(2, n) }; },
    ],
    hard: [
      () => { const n = ri(3, 7); return { expr: `A tree has ${n} vertices. How many edges does it have?`, steps: [`Every tree on n vertices has exactly n − 1 edges`, `${n} − 1 = ${n - 1}`], answer: n - 1 }; },
      () => { const n = ri(3, 6); return { expr: `A connected planar graph is drawn with ${n} vertices. What is the maximum number of faces (including the outer face) if every face is a triangle?`, steps: [`For a triangulation, F = 2n − 4`, `2×${n} − 4 = ${2 * n - 4}`], answer: 2 * n - 4 }; },
    ],
  },
  "Probability": {
    easy: [
      () => { const n = ri(2, 6); return { expr: `A fair die is rolled. What is the probability of rolling a ${n}? Give the numerator over 6.`, steps: [`One favourable face out of six`, `P = 1/6`], answer: 1 }; },
      () => { const n = ri(2, 5); return { expr: `A bag has ${n} red and ${n} blue marbles. What is the probability of drawing red, as a fraction over ${2 * n}?`, steps: [`Favourable = ${n}, total = ${2 * n}`, `P = ${n}/${2 * n}`], answer: n }; },
    ],
    medium: [
      () => { const h = ri(1, 4); return { expr: `A fair coin is flipped ${h} times. How many possible outcome sequences are there?`, steps: [`Each flip doubles the count`, `2^${h} = ${Math.pow(2, h)}`], answer: Math.pow(2, h) }; },
      () => { const a = ri(2, 6); return { expr: `Two independent events have probabilities 1/${a} and 1/${a}. What is the probability both occur, as a fraction over ${a * a}?`, steps: [`Multiply independent probabilities`, `(1/${a}) × (1/${a}) = 1/${a * a}`], answer: 1 }; },
    ],
    hard: [
      () => { const n = ri(2, 4), k = ri(1, 3); return { expr: `A fair die is rolled ${n} times. How many sequences show exactly ${k} sixes and the rest non-sixes? Count only the arrangements, not the probability.`, steps: [`Choose which ${k} of the ${n} rolls are sixes`, `C(${n},${k}) = ${(() => { let r = 1; for (let i = 0; i < k; i++) r = (r * (n - i)) / (i + 1); return Math.round(r); })()}`], answer: (() => { let r = 1; for (let i = 0; i < k; i++) r = (r * (n - i)) / (i + 1); return Math.round(r); })() }; },
      () => { const n = ri(4, 10); return { expr: `A bag has ${n} marbles, one of which is gold. What is the probability of NOT drawing gold, as a fraction over ${n}?`, steps: [`Complement: 1 − 1/${n}`, `= ${n - 1}/${n}`], answer: n - 1 }; },
    ],
  },
  "Statistics": {
    easy: [
      () => { const a = ri(1, 9), b = ri(1, 9), c = ri(1, 9); const s = a + b + c; return { expr: `Find the mean of ${a}, ${b}, ${c}.`, steps: [`Sum = ${a} + ${b} + ${c} = ${s}`, `Mean = ${s} ÷ 3 = ${(s / 3).toFixed(2)}`], answer: s / 3 }; },
      () => { const a = ri(1, 5), b = ri(6, 9); return { expr: `Find the range of the data set {${a}, ${a + 2}, ${b}}.`, steps: [`Range = maximum − minimum`, `${b} − ${a} = ${b - a}`], answer: b - a }; },
    ],
    medium: [
      () => { const a = ri(1, 5), b = ri(6, 9), c = ri(10, 15); return { expr: `Find the median of ${a}, ${c}, ${b}.`, steps: [`Order them: ${a}, ${b}, ${c}`, `The middle value is ${b}`], answer: b }; },
      () => { const m = ri(2, 6), n = ri(2, 6); return { expr: `A data set of ${m} values has mean ${n * m}. What is the sum of the values?`, steps: [`Sum = mean × count`, `${n * m} × ${m} = ${n * m * m}`], answer: n * m * m }; },
    ],
    hard: [
      () => { const a = ri(1, 5), b = ri(6, 9); const mu = (a + b) / 2; return { expr: `Two values ${a} and ${b}. What is the population variance, using mean ${mu}?`, steps: [`Deviations: ${a - mu} and ${b - mu}`, `Squares: ${(a - mu) ** 2} each`, `Mean of squares = ${((a - mu) ** 2 + (b - mu) ** 2) / 2}`], answer: ((a - mu) ** 2 + (b - mu) ** 2) / 2 }; },
      () => { const n = ri(4, 10), k = ri(2, 4); return { expr: `A sample of ${n} has ${k} successes. What is the sample proportion as a decimal?`, steps: [`proportion = successes ÷ n`, `${k} ÷ ${n} = ${(k / n).toFixed(3)}`], answer: k / n }; },
    ],
  },
  "Number theory": {
    easy: [
      () => { const a = ri(10, 40), m = ri(3, 9); return { expr: `Find ${a} mod ${m}.`, steps: [`${m} × ${Math.floor(a / m)} = ${m * Math.floor(a / m)}`, `${a} − ${m * Math.floor(a / m)} = ${a % m}`], answer: a % m }; },
      () => { const a = ri(12, 60), b = ri(4, 12); const g = (x, y) => (y ? g(y, x % y) : x); return { expr: `Find the greatest common divisor of ${a * b} and ${b}.`, steps: [`${b} divides ${a * b}`, `gcd = ${g(a * b, b)}`], answer: g(a * b, b) }; },
    ],
    medium: [
      () => { const n = ri(2, 5); return { expr: `How many positive divisors does ${Math.pow(2, n)} have?`, steps: [`${Math.pow(2, n)} = 2^${n}`, `divisor count = ${n} + 1 = ${n + 1}`], answer: n + 1 }; },
      () => { const a = ri(2, 6), m = ri(5, 11); return { expr: `Find the multiplicative inverse of ${a} modulo ${m} if it exists; answer the inverse, or 0 if none exists.`, steps: [`Test k·${a} ≡ 1 (mod ${m})`, `Answer found by checking k from 1 to ${m - 1}`], answer: (() => { for (let k = 1; k < m; k++) if ((a * k) % m === 1) return k; return 0; })() }; },
    ],
    hard: [
      () => { const p = [5, 7, 11, 13, 17, 19][ri(0, 5)]; return { expr: `By Fermat's little theorem, for a prime p and a not divisible by p, a^(p−1) ≡ 1 mod p. Using p = ${p}, find 3^${p - 1} mod ${p}.`, steps: [`3 is not divisible by ${p}`, `Fermat gives 3^${p - 1} ≡ 1 (mod ${p})`], answer: 1 }; },
      () => { const n = ri(2, 5); return { expr: `Find Euler's totient φ for ${Math.pow(2, n)}.`, steps: [`φ(2^k) = 2^k − 2^(k−1)`, `= ${Math.pow(2, n)} − ${Math.pow(2, n - 1)}`], answer: Math.pow(2, n) - Math.pow(2, n - 1) }; },
    ],
  },
  "Abstract algebra": {
    easy: [
      () => { const n = ri(4, 12); return { expr: `In the additive group Z_${n}, what is the order of the element 1?`, steps: [`The order of 1 is the smallest k with k·1 ≡ 0 mod ${n}`, `That is ${n}`], answer: n }; },
      () => { const n = ri(2, 12); return { expr: `How many elements does the additive group Z_${n} have?`, steps: [`Z_${n} has one element per residue class mod ${n}`], answer: n }; },
    ],
    medium: [
      () => { const n = [3, 5, 7, 9, 11][ri(0, 4)]; return { expr: `In Z_${n}, what is the additive order of the element 2?`, steps: [`The order is the smallest k with 2k ≡ 0 (mod ${n})`, `Because gcd(2, ${n}) = 1, that is k = ${n}`], answer: n }; },
      () => { const n = ri(3, 5); return { expr: `How many elements does the symmetric group S_${n} have?`, steps: [`|S_n| = n!`, `${n}! = ${Array.from({ length: n }, (_, i) => i + 1).reduce((a, b) => a * b, 1)}`], answer: Array.from({ length: n }, (_, i) => i + 1).reduce((a, b) => a * b, 1) }; },
    ],
    hard: [
      () => { const k = ri(2, 5); return { expr: `How many elements of order exactly 2 does the group Z_2 × Z_2 × ... (${k} copies) have?`, steps: [`Every non-identity element has order 2`, `2^${k} − 1 = ${Math.pow(2, k) - 1}`], answer: Math.pow(2, k) - 1 }; },
      () => { const p = [2, 3, 5, 7][ri(0, 3)]; return { expr: `A group has order ${p}. How many proper non-trivial subgroups can it have?`, steps: [`Groups of prime order are cyclic with no proper non-trivial subgroups`], answer: 0 }; },
    ],
  },
  "Real analysis": {
    easy: [
      () => { const n = ri(2, 10); return { expr: `What is the limit of 1/n as n → ∞?`, steps: [`As n grows without bound the numerator stays 1`, `1/n approaches 0`], answer: 0 }; },
      () => { const a = ri(1, 5), b = ri(6, 9); return { expr: `What is the supremum of the open interval (${a}, ${b})?`, steps: [`The supremum is the least upper bound`, `The interval approaches ${b} without including it`], answer: b }; },
    ],
    medium: [
      () => { const a = ri(2, 9); return { expr: `For the sequence ${a}/n, what is its limit as n → ∞?`, steps: [`A constant divided by n tends to 0`], answer: 0 }; },
      () => { const a = ri(2, 6); return { expr: `Find the infimum of the set {${a}/n : n a positive integer}.`, steps: [`The terms decrease toward 0 but never reach it`], answer: 0 }; },
    ],
    hard: [
      () => { const e = 1 / Math.pow(10, ri(2, 4)); return { expr: `Given ε = ${e}, find the smallest integer N such that 1/n < ε for all n > N.`, steps: [`Need n > 1/ε = ${1 / e}`, `So N = ${Math.ceil(1 / e)}`], answer: Math.ceil(1 / e) }; },
      () => { const n = ri(2, 6); return { expr: `Consider the series 1/2^k summed from k = 1 to ∞. What is its sum?`, steps: [`Geometric series with ratio 1/2 and first term 1/2`, `sum = (1/2)/(1 − 1/2) = 1`], answer: 1 }; },
    ],
  },
  "Complex analysis": {
    easy: [
      () => { const a = ri(3, 5), b = ri(4, 12); return { expr: `Find the modulus of ${a} + ${b}i.`, steps: [`|a+bi| = √(a² + b²)`, `= √(${a * a} + ${b * b}) = √${a * a + b * b}`], answer: Math.sqrt(a * a + b * b) }; },
      () => { const n = ri(2, 9); return { expr: `What is the real part of i^${n}?`, steps: [`Powers of i cycle: i^0 = 1, i^1 = i, i^2 = −1, i^3 = −i`, `${n} mod 4 = ${n % 4}, so the real part is ${[1, 0, -1, 0][n % 4]}`], answer: [1, 0, -1, 0][n % 4] }; },
    ],
    medium: [
      () => { const a = ri(1, 6), b = ri(1, 6); return { expr: `Multiply (${a} + ${b}i) by its conjugate. What is the real result?`, steps: [`(a+bi)(a−bi) = a² + b²`, `= ${a * a} + ${b * b} = ${a * a + b * b}`], answer: a * a + b * b }; },
      () => { const a = ri(2, 6), b = ri(2, 6); return { expr: `Find the real part of (${a} + ${b}i) + (${b} − ${a}i).`, steps: [`Add real parts: ${a} + ${b}`, `= ${a + b}`], answer: a + b }; },
    ],
    hard: [
      () => { const n = ri(2, 5); return { expr: `The complex number z has |z| = ${n}. What is |z²|?`, steps: [`|z^n| = |z|^n`, `${n}² = ${n * n}`], answer: n * n }; },
      () => { const a = ri(2, 6), b = ri(2, 6); return { expr: `For z = ${a} + ${b}i, what is z + z̄ (the sum with its conjugate)?`, steps: [`z̄ = ${a} − ${b}i`, `sum = ${2 * a}`], answer: 2 * a }; },
    ],
  },
  "Differential equations": {
    easy: [
      () => { const k = ri(2, 9); return { expr: `For y′ = ${k}y with y(0) = 1, use one Euler step of size 1. What is the estimate y(1)?`, steps: [`Euler: y₁ = y₀ + h·f(t₀, y₀)`, `y₁ = 1 + 1 × ${k} × 1 = ${1 + k}`], answer: 1 + k }; },
      () => { const k = ri(2, 8); return { expr: `What is the order of the differential equation y″ + ${k}y′ + y = 0?`, steps: [`Order is the highest derivative present`, `The highest derivative is y″`], answer: 2 }; },
    ],
    medium: [
      () => { const k = ri(2, 5), t = ri(1, 3); return { expr: `For y′ = ${k}y with y(0) = 1, the solution is y = e^(${k}t). What is the exponent at t = ${t}?`, steps: [`Exponent = ${k} × t`, `${k} × ${t} = ${k * t}`], answer: k * t }; },
      () => { const a = ri(2, 6); return { expr: `The equation y′ = ${a} is separable. Integrating once gives y = ${a}x + C. If y(0) = 0, what is C?`, steps: [`Substitute x = 0, y = 0`, `0 = 0 + C`], answer: 0 }; },
    ],
    hard: [
      () => { const k = ri(2, 5); return { expr: `For y″ + ${k * k}y = 0, the general solution uses sin(${k}x) and cos(${k}x). What is the angular frequency?`, steps: [`Characteristic roots are ±${k}i`, `frequency = ${k}`], answer: k }; },
      () => { const a = ri(2, 4), b = ri(2, 4); return { expr: `A first-order linear ODE has characteristic root ${-a}. If the solution is y = Ce^(${-a}t) + ${b}, what is the steady-state value?`, steps: [`As t → ∞, e^(${-a}t) → 0`, `Remaining constant is ${b}`], answer: b }; },
    ],
  },
  "Numerical mathematics": {
    easy: [
      () => { const x = ri(2, 9), a = ri(1, 4); return { expr: `Newton's method: x₀ = ${x}, f(x) = x² − ${a * a}. One step gives x₁ = (x₀ + ${a * a}/x₀)/2. Compute x₁.`, steps: [`x₀ + ${a * a}/${x} = ${x + a * a / x}`, `÷ 2 = ${(x + a * a / x) / 2}`], answer: (x + a * a / x) / 2 }; },
      () => { const n = ri(2, 6); return { expr: `Starting from an interval of width 1, how many bisection steps to reach width 1/${Math.pow(2, n)}?`, steps: [`Each step halves the width`, `1 → 1/2 → ... after ${n} steps width is 1/${Math.pow(2, n)}`], answer: n }; },
    ],
    medium: [
      () => { const a = ri(2, 5), b = ri(6, 9); return { expr: `Apply one trapezoid step to f(x) = 1 on [${a}, ${b}]. What is the area estimate?`, steps: [`Trapezoid area = width × average height`, `(${b} − ${a}) × 1 = ${b - a}`], answer: b - a }; },
      () => { const a = ri(1, 3), b = ri(4, 6); return { expr: `Using the midpoint rule on [${a}, ${b}] with a single interval for f(x) = 2, what is the estimate?`, steps: [`width × f(midpoint)`, `(${b} − ${a}) × 2 = ${2 * (b - a)}`], answer: 2 * (b - a) }; },
    ],
    hard: [
      () => { const a = ri(2, 4), n = ri(2, 3); return { expr: `Euler's method on y′ = ${a} with y(0) = 0, step h = 1, ${n} steps. What is y after ${n} steps?`, steps: [`Each step adds h·${a} = ${a}`, `${n} × ${a} = ${n * a}`], answer: n * a }; },
      () => { const n = ri(2, 5); return { expr: `What is the condition number of the identity matrix of size ${n}?`, steps: [`All singular values equal 1`, `condition number = 1/1`], answer: 1 }; },
    ],
  },
  "Mathematical logic": {
    easy: [
      () => { const n = ri(2, 5); return { expr: `A truth table for ${n} propositional variables has how many rows?`, steps: [`Each variable doubles the rows`, `2^${n} = ${Math.pow(2, n)}`], answer: Math.pow(2, n) }; },
      () => { return { expr: `How many rows of a two-variable truth table make (P AND Q) true?`, steps: [`Both must be true`, `Only the TT row`], answer: 1 }; },
    ],
    medium: [
      () => { const n = ri(2, 4); return { expr: `For ${n} variables, how many distinct truth assignments make at most one variable true?`, steps: [`Either none true, or exactly one of ${n}`, `1 + ${n} = ${n + 1}`], answer: n + 1 }; },
      () => { return { expr: `By De Morgan, NOT(P AND Q) equals (NOT P) OR (NOT Q). How many rows make NOT(P AND Q) true out of 4?`, steps: [`False only when both P and Q are true`, `4 − 1 = 3`], answer: 3 }; },
    ],
    hard: [
      () => { const n = ri(2, 3); return { expr: `How many binary boolean functions of ${n} variables exist?`, steps: [`Truth table has 2^${n} = ${Math.pow(2, n)} rows`, `Each row is 0 or 1: 2^${Math.pow(2, n)}`], answer: Math.pow(2, Math.pow(2, n)) }; },
      () => { return { expr: `How many rows of a three-variable truth table satisfy P → Q being false?`, steps: [`An implication is false only when P is true and Q is false`, `The third variable is free: 2 rows`], answer: 2 }; },
    ],
  },
  "Optimization": {
    easy: [
      () => { const a = ri(1, 4), b = ri(2, 8); return { expr: `The parabola y = ${a}x² − ${b}x has its vertex at x = b/(2a). Compute that x.`, steps: [`x = ${b} / (2×${a})`, `= ${b / (2 * a)}`], answer: b / (2 * a) }; },
      () => { const c = ri(3, 12), a = ri(1, 4); return { expr: `Find the maximum value of ${-a}x² + ${c}.`, steps: [`The square term is ≤ 0, so the max is at x = 0`, `max = ${c}`], answer: c }; },
    ],
    medium: [
      () => { const a = ri(2, 6), b = ri(2, 8); return { expr: `Minimize f(x) = ${a}x² + ${b} over the reals. What is the minimum value?`, steps: [`${a}x² ≥ 0 with equality at x = 0`, `min = ${b}`], answer: b }; },
      () => { const m = ri(2, 6), c = ri(1, 9); return { expr: `Maximize ${m}x subject to x ≤ ${c} and x ≥ 0. What is the optimum value?`, steps: [`The objective increases with x`, `x = ${c} gives ${m * c}`], answer: m * c }; },
    ],
    hard: [
      () => { const a = ri(2, 5), b = ri(4, 10); return { expr: `For f(x) = x² − ${b}x + ${a}, at what x is the minimum attained?`, steps: [`x = −b/(2a) with a = 1`, `x = ${b}/2 = ${b / 2}`], answer: b / 2 }; },
      () => { const a = ri(2, 5), b = ri(2, 6), c = ri(10, 20); return { expr: `Maximize ${a}x + ${b}y subject to x + y ≤ ${c}, x,y ≥ 0. What is the maximum?`, steps: [`Put all of the budget into the larger coefficient`, `max = ${Math.max(a, b)} × ${c} = ${Math.max(a, b) * c}`], answer: Math.max(a, b) * c }; },
    ],
  },
  "Applied mathematics": {
    easy: [
      () => { const p = ri(2, 9), r = ri(2, 5); return { expr: `A quantity grows by a factor of ${r} each year starting at ${p}. What is it after 2 years?`, steps: [`${p} × ${r} × ${r}`, `= ${p * r * r}`], answer: p * r * r }; },
      () => { const km = ri(2, 9); return { expr: `Convert ${km} km to metres.`, steps: [`1 km = 1000 m`, `${km} × 1000 = ${km * 1000}`], answer: km * 1000 }; },
    ],
    medium: [
      () => { const p = ri(100, 900), r = ri(2, 8); return { expr: `Invest ${p} at ${r}% simple interest for 2 years. What is the total interest?`, steps: [`I = P × r × t`, `${p} × 0.0${r} × 2 = ${2 * p * r / 100}`], answer: (p * r * 2) / 100 }; },
      () => { const v = ri(2, 9), t = ri(2, 6); return { expr: `An object travels at ${v} m/s for ${t} s. How far does it travel, in metres?`, steps: [`d = v × t`, `${v} × ${t} = ${v * t}`], answer: v * t }; },
    ],
    hard: [
      () => { const p = ri(100, 500), r = ri(2, 6); return { expr: `Invest ${p} at ${r}% compounded annually for 2 years. What is the final amount rounded to the nearest whole number?`, steps: [`A = P(1 + r)²`, `${p} × (1.0${r})² = ${(p * Math.pow(1 + r / 100, 2)).toFixed(2)}`], answer: Math.round(p * Math.pow(1 + r / 100, 2)) }; },
      () => { const n = ri(2, 5), k = ri(2, 4); return { expr: `A population doubles every ${k} years starting at ${n * 1000}. What is the multiplier after ${2 * k} years?`, steps: [`${2 * k} years is ${2} doubling periods`, `multiplier = 2² = 4`], answer: 4 }; },
    ],
  },
  "Mathematical research": {
    easy: [
      () => { const n = ri(1, 4); return { expr: `A study reports p = 0.0${n}. At α = 0.05, is it significant? Answer 1 for yes, 0 for no.`, steps: [`Compare p with α = 0.05`, `0.0${n} < 0.05`], answer: 1 }; },
      () => { const n = ri(3, 9); return { expr: `A paper cites ${n} sources and 1 is a duplicate. How many distinct sources remain?`, steps: [`Remove the duplicate`, `${n} − 1 = ${n - 1}`], answer: n - 1 }; },
    ],
    medium: [
      () => { const h = ri(2, 5); return { expr: `An author has ${h} papers each cited at least ${h} times. What is the h-index?`, steps: [`h papers with at least h citations gives h-index h`, `h = ${h}`], answer: h }; },
      () => { const n = ri(2, 5); return { expr: `A replication study repeats ${n} experiments and 1 fails. How many replicate successfully?`, steps: [`${n} − 1`], answer: n - 1 }; },
    ],
    hard: [
      () => { const n = ri(2, 4); return { expr: `For a two-sided test at α = 0.05 with ${n} independent comparisons, using the Bonferroni correction what is α divided by ${n} as a decimal?`, steps: [`α/n = 0.05/${n}`, `= ${0.05 / n}`], answer: 0.05 / n }; },
      () => { const n = ri(2, 5); return { expr: `A meta-analysis pools ${n} studies each with weight 1/${n}. What is the sum of the weights?`, steps: [`${n} × (1/${n}) = 1`], answer: 1 }; },
    ],
  },
};
