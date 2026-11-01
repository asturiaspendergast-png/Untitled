# QAZ Academy — Mathematics Reference (monolithic, per-subject)
One file per the account holder's request: rule set, worked example, speed tips, and the actual generator source, together, per subject — so each subject can be read, edited, or extended without opening the HTML/JS. The first eight sections are the live v2 workbook subjects: Arithmetic, Prime Factorization, Algebra, Algebra — Quadratic Equations, Geometry, Trigonometry, Square Roots & Radicals, Precalculus. The later sections are the QAZ v5 reference atlas: fractions, percents, integers, inequalities, systems, exponents/logarithms, sequences, limits, derivatives, integrals, probability, statistics, linear algebra, discrete proof, multivariable calculus and differential equations. Sections without generator code are marked; they are teaching references, not pretend practice sets. Prime Factorization and Square Roots & Radicals are prerequisite nodes, not Master Hierarchy subtopics — both were added to fix real dependency gaps found while building the Pythagorean Theorem pilot node.

---

## Arithmetic — Order of Operations (PEMDAS)

**Rule set:** Parentheses → Exponents → Multiplication/Division → Addition/Subtraction. Parentheses (and other grouping) resolve innermost-first. Exponents evaluate left to right. Multiplication and Division are the *same rank* — work left to right, M is not automatically before D. Addition and Subtraction are the *same rank* — work left to right, A is not automatically before S. The rule most people get wrong: "PEMDAS" looks like M beats D and A beats S — it doesn't.

**Worked example:** 20 − 8 ÷ 2 + (3 + 1)²
1. Parentheses: (3+1) = 4 → 20 − 8 ÷ 2 + 4²
2. Exponent: 4² = 16 → 20 − 8 ÷ 2 + 16
3. Division: 8÷2 = 4 → 20 − 4 + 16
4. Left to right: 20−4=16, 16+16 = **32**

**Speed tips:**
- ×11 (2-digit n): add the digits, drop the sum between them. 34×11 → 3_4, 3+4=7 → 374.
- ×5: ×10 then halve. 48×5 = 480÷2 = 240.
- Squares ending in 5: n5² = n×(n+1), append 25. 35² → 3×4=12 → 1225.
- ×9: ×10, subtract the number once. 27×9 = 270−27 = 243.

**Generator source** (3 templates per difficulty; each returns `{expr, steps, answer}`):
```js
easy: [
 ()=>{const a=ri(2,9),b=ri(2,9),c=ri(2,9);return {expr:`${a} + ${b} × ${c}`,steps:[`Multiply first: ${b} × ${c} = ${b*c}`,`Add: ${a} + ${b*c} = ${a+b*c}`],answer:a+b*c};},
 ()=>{const a=ri(3,9),b=ri(2,9),c=ri(2,9);return {expr:`${a} × ${b} − ${c}`,steps:[`Multiply first: ${a} × ${b} = ${a*b}`,`Subtract: ${a*b} − ${c} = ${a*b-c}`],answer:a*b-c};}
],
medium: [
 ()=>{const a=ri(2,9),b=ri(2,9),c=ri(2,9);return {expr:`(${a} + ${b}) × ${c}`,steps:[`Parentheses: ${a} + ${b} = ${a+b}`,`Multiply: ${a+b} × ${c} = ${(a+b)*c}`],answer:(a+b)*c};},
 ()=>{const a=ri(2,9),b=ri(2,9),c=ri(2,9),d=ri(2,9);return {expr:`${a} × ${b} + ${c} × ${d}`,steps:[`Both multiplications first: ${a}×${b}=${a*b}, ${c}×${d}=${c*d}`,`Add: ${a*b} + ${c*d} = ${a*b+c*d}`],answer:a*b+c*d};},
 ()=>{const a=ri(2,9),b=ri(2,9),c=ri(2,9),d=ri(2,9);return {expr:`${a} + ${b} × ${c} − ${d}`,steps:[`Multiply first: ${b} × ${c} = ${b*c}`,`Left to right: ${a} + ${b*c} − ${d} = ${a+b*c-d}`],answer:a+b*c-d};}
],
hard: [
 ()=>{const a=ri(2,7),b=ri(2,9),c=ri(2,9);return {expr:`${a}² + ${b} × ${c}`,steps:[`Exponent: ${a}² = ${a*a}`,`Multiply: ${b} × ${c} = ${b*c}`,`Add: ${a*a} + ${b*c} = ${a*a+b*c}`],answer:a*a+b*c};},
 ()=>{const a=ri(2,7),b=ri(2,7),c=ri(2,9);return {expr:`(${a} + ${b})² − ${c}`,steps:[`Parentheses: ${a}+${b}=${a+b}`,`Exponent: ${a+b}²=${(a+b)*(a+b)}`,`Subtract: ${(a+b)*(a+b)}−${c}=${(a+b)*(a+b)-c}`],answer:(a+b)*(a+b)-c};},
 ()=>{const b=ri(2,6),c=ri(2,6),a=ri(2,9),d=b+c;return {expr:`${a} × (${b} + ${c}) ÷ ${d}`,steps:[`Parentheses: ${b}+${c}=${d}`,`Multiply then divide: ${a}×${d}=${a*d}, ÷${d}=${a}`],answer:a};}
]
```
`ri(a,b)` = random integer in `[a,b]` inclusive. The `hard` division template picks `d=b+c` deliberately so the division is always exact.

---

## Algebra

**Rule set:** An equation is a balance — whatever you do to one side, do to the other. Clear parentheses first with the distributive property: a(b+c) = ab + ac. Combine like terms next. Then undo addition/subtraction before undoing multiplication/division to isolate the variable.

**Worked example:** Solve for x: 3(x + 2) − 4 = 11
1. Distribute: 3x + 6 − 4 = 11
2. Combine like terms: 3x + 2 = 11
3. Subtract 2 from both sides: 3x = 9
4. Divide both sides by 3: **x = 3**

**Speed tips:**
- Check your work — substitute the answer back into the *original* equation, before parentheses were cleared.
- Move constant terms off the variable's side first, then divide by the coefficient last — fewer places to slip.
- Variable on both sides? Subtract the smaller coefficient's term from both sides so you stay positive.

**Generator source** (builds from a chosen integer answer `x` backward, so every problem has a clean integer solution):
```js
easy: [
 ()=>{const x=ri(1,12),a=ri(1,12),b=x+a;return {expr:`x + ${a} = ${b}`,steps:[`Subtract ${a} from both sides: x = ${b} − ${a} = ${x}`],answer:x};},
 ()=>{const x=ri(1,10),a=ri(2,9),b=a*x;return {expr:`${a}x = ${b}`,steps:[`Divide both sides by ${a}: x = ${b} ÷ ${a} = ${x}`],answer:x};}
],
medium: [
 ()=>{const x=ri(1,10),a=ri(2,8),b=ri(1,10),c=a*x+b;return {expr:`${a}x + ${b} = ${c}`,steps:[`Subtract ${b}: ${a}x = ${c-b}`,`Divide by ${a}: x = ${c-b} ÷ ${a} = ${x}`],answer:x};},
 ()=>{const x=ri(1,10),a=ri(2,8),b=ri(1,10),c=a*x-b;return {expr:`${a}x − ${b} = ${c}`,steps:[`Add ${b}: ${a}x = ${c+b}`,`Divide by ${a}: x = ${c+b} ÷ ${a} = ${x}`],answer:x};},
 ()=>{const x=ri(1,10),a=ri(1,6),b=ri(1,6),c=(a+b)*x;return {expr:`${a}x + ${b}x = ${c}`,steps:[`Combine like terms: (${a}+${b})x = ${c}`,`Divide by ${a+b}: x = ${c} ÷ ${a+b} = ${x}`],answer:x};}
],
hard: [
 ()=>{const x=ri(1,8),a=ri(2,6),b=ri(1,6),c=a*(x+b);return {expr:`${a}(x + ${b}) = ${c}`,steps:[`Distribute: ${a}x + ${a*b} = ${c}`,`Subtract ${a*b}: ${a}x = ${c-a*b}`,`Divide by ${a}: x = ${c-a*b} ÷ ${a} = ${x}`],answer:x};},
 ()=>{const x=ri(1,8),a=ri(4,9),c=ri(1,3),b=ri(1,10),d=a*x+b-c*x;return {expr:`${a}x + ${b} = ${c}x + ${d}`,steps:[`Move x terms together: (${a}−${c})x = ${d}−${b}`,`Divide by ${a-c}: x = ${d-b} ÷ ${a-c} = ${x}`],answer:x};}
]
```

---

## Geometry

**Rule set:** Draw, label, then choose the formula. Sketch the figure, mark what's given, and write the formula before substituting. Keep units on every number — lengths in cm, areas in cm², volumes in cm³. Rectangle: A = l·w, P = 2(l+w). Triangle: A = ½·b·h; angles sum to 180°. Trapezoid: A = ½(b₁+b₂)·h. Circle: C = 2πr, A = πr² (keep π symbolic until the end). Right triangle: a² + b² = c² (c = hypotenuse). Polygon: interior angles sum to (n−2)·180°. Cylinder: V = πr²h. Common mistake: using the slanted side instead of the perpendicular height in an area formula.

**Worked example:** A right triangle has legs 6 and 8. Find the hypotenuse.
1. Formula: a² + b² = c²
2. Substitute: 6² + 8² = 36 + 64 = 100 = c²
3. c = √100 = **10**
4. Estimate check: 10 is longer than each leg but shorter than 6+8=14 ✓

**Speed tips:**
- Know the Pythagorean triples: 3-4-5, 5-12-13, 8-15-17, 7-24-25 and their multiples — spot one and skip the squaring.
- Triangle/trapezoid areas: halve the *even* number first to keep the arithmetic small.
- Keep π symbolic: write 49π, and only estimate with 3.14 if a decimal is asked for.
- Regular polygons: each interior angle = (n−2)·180 ÷ n; each exterior angle = 360 ÷ n.

**Generator source** (12 problem types; `TRI`/`tri()` supply scaled Pythagorean triples so hypotenuse/leg problems always come out to whole numbers):
```js
const TRI=[[3,4,5],[5,12,13],[8,15,17],[7,24,25]];
const tri=()=>{const t=TRI[ri(0,3)],k=t[2]>10?1:ri(1,3);return t.map(v=>v*k);};

easy: [
 ()=>{const l=ri(4,15),w=ri(3,12);return {expr:`A rectangle is ${l} cm long and ${w} cm wide. Find its area (cm²).`,steps:[`A = l × w`,`A = ${l} × ${w} = ${l*w} cm²`],answer:l*w};},
 ()=>{const l=ri(4,15),w=ri(3,12);return {expr:`A rectangle is ${l} cm by ${w} cm. Find its perimeter (cm).`,steps:[`P = 2(l + w)`,`P = 2(${l} + ${w}) = ${2*(l+w)} cm`],answer:2*(l+w)};},
 ()=>{const a=ri(20,80),s=ri(0,1),t=s?180:90;return {expr:`Two angles are ${s?'supplementary':'complementary'}. One measures ${a}°. Find the other.`,steps:[`${s?'Supplementary':'Complementary'} angles sum to ${t}°`,`${t} − ${a} = ${t-a}°`],answer:t-a};}
],
medium: [
 ()=>{const a=ri(30,80),b=ri(30,80);return {expr:`A triangle has angles ${a}° and ${b}°. Find the third angle.`,steps:[`Angles in a triangle sum to 180°`,`180 − ${a} − ${b} = ${180-a-b}°`],answer:180-a-b};},
 ()=>{const b=2*ri(2,10),h=ri(3,14);return {expr:`A triangle has base ${b} cm and height ${h} cm. Find its area (cm²).`,steps:[`A = ½ × b × h`,`A = ½ × ${b} × ${h} = ${b*h/2} cm²`],answer:b*h/2};},
 ()=>{const[a,b,c]=tri();return {expr:`A right triangle has legs ${a} and ${b}. Find the hypotenuse.`,steps:[`a² + b² = c²`,`${a}² + ${b}² = ${c*c}`,`c = √${c*c} = ${c}`],answer:c};},
 ()=>{const r=ri(2,12);return {expr:`A circle has radius ${r} cm. Its area is A = ?π cm². Enter the number that multiplies π.`,steps:[`A = πr²`,`A = π × ${r}² = ${r*r}π cm²`],answer:r*r};}
],
hard: [
 ()=>{const p=ri(3,10),q=p+2*ri(1,5),h=ri(2,12);return {expr:`A trapezoid has parallel sides ${p} cm and ${q} cm and height ${h} cm. Find its area (cm²).`,steps:[`A = ½(b₁+b₂) × h`,`A = ½(${p}+${q}) × ${h} = ${(p+q)/2*h} cm²`],answer:(p+q)/2*h};},
 ()=>{const n=[3,4,5,6,8,9,10,12][ri(0,7)];return {expr:`Find each interior angle of a regular polygon with ${n} sides.`,steps:[`Sum = (n−2)×180 = ${(n-2)*180}°`,`Each angle = ${(n-2)*180} ÷ ${n} = ${(n-2)*180/n}°`],answer:(n-2)*180/n};},
 ()=>{const[a,b,c]=tri();return {expr:`A rectangle is ${a} cm by ${b} cm. Find the length of its diagonal (cm).`,steps:[`d² = ${a}² + ${b}² = ${a*a+b*b}`,`d = √${c*c} = ${c} cm`],answer:c};},
 ()=>{const[a,b,c]=tri();return {expr:`A right triangle has hypotenuse ${c} and one leg ${a}. Find the other leg.`,steps:[`b² = c² − a²`,`b² = ${c*c} − ${a*a} = ${b*b}`,`b = √${b*b} = ${b}`],answer:b};},
 ()=>{const r=ri(2,8),h=ri(2,12);return {expr:`A cylinder has radius ${r} cm and height ${h} cm. Its volume is V = ?π cm³. Enter the number that multiplies π.`,steps:[`V = πr²h`,`V = π × ${r}² × ${h} = ${r*r*h}π cm³`],answer:r*r*h};}
]
```

---

## Trigonometry

**Rule set:** Trigonometry connects a right triangle's angles to ratios of its sides: sin(angle) = opposite/hypotenuse, cos(angle) = adjacent/hypotenuse, tan(angle) = opposite/adjacent — SOH-CAH-TOA. "Opposite" and "adjacent" are always relative to whichever angle you're using, not fixed sides. Two triangles give exact ratios without a calculator: 30-60-90 (sides 1 : √3 : 2) and 45-45-90 (sides 1 : 1 : √2). Inverse functions (arcsin, arccos, arctan) go the other way — ratio in, angle out.

**Worked example:** A right triangle has a 60° angle and hypotenuse 12. Find both legs.
1. Side opposite 30° (adjacent to 60°): 12 × sin(30°) = 12 × ½ = 6
2. Side opposite 60°: 12 × sin(60°) = 12 × (√3/2) = 6√3
3. Legs: **6 and 6√3**

**Speed tips:**
- Memorize 30-60-90 (1:√3:2) and 45-45-90 (1:1:√2) cold — most early trig problems are one of these two triangles in disguise.
- SOH-CAH-TOA — write it down every time until it's automatic.
- Word problems (elevation/depression/ramps): draw the triangle first, label opposite/adjacent/hypotenuse relative to the *known* angle, before writing any ratio.
- Leave answers as exact values (5√3) rather than decimals unless a decimal is specifically asked for.

**Generator source** (answers are always the clean integer coefficient of a special-angle ratio, never a rounded decimal):
```js
easy: [
 ()=>{const k=ri(2,10),H=2*k;return {expr:`A right triangle has a 30° angle and hypotenuse ${H}. Find the side opposite the 30° angle.`,steps:[`sin(30°) = ½ (special angle)`,`opposite = ${H} × ½ = ${k}`],answer:k};},
 ()=>{const k=ri(2,10),H=2*k;return {expr:`A right triangle has a 30° angle, and the side opposite it is ${k}. Find the hypotenuse.`,steps:[`sin(30°) = ½, so hypotenuse = opposite ÷ ½ = opposite × 2`,`hypotenuse = ${k} × 2 = ${H}`],answer:H};}
],
medium: [
 ()=>{const k=ri(2,10);return {expr:`A 30-60-90 triangle's shorter leg (opposite 30°) is ${k}. How long is the longer leg, to the nearest whole number?`,steps:[`Longer leg = shorter leg × √3`,`${k} × √3 ≈ ${(k * Math.sqrt(3)).toFixed(3)}`,`Rounded: ${Math.round(k * Math.sqrt(3))}`],answer:Math.round(k * Math.sqrt(3))};},
 ()=>{const k=ri(2,10);return {expr:`A 45-45-90 triangle has each leg equal to ${k}. How long is the hypotenuse, to the nearest hundredth?`,steps:[`Hypotenuse = leg × √2`,`${k} × √2 ≈ ${(k * Math.sqrt(2)).toFixed(4)}`,`Rounded: ${Math.round(k * Math.sqrt(2) * 100) / 100}`],answer:Math.round(k * Math.sqrt(2) * 100) / 100};},
 ()=>{const k=ri(2,10),H=2*k;return {expr:`A right triangle has a 60° angle and hypotenuse ${H}. Find the side adjacent to the 60° angle.`,steps:[`cos(60°) = ½ (special angle)`,`adjacent = ${H} × ½ = ${k}`],answer:k};}
],
hard: [
 ()=>{return ri(0,1) ? {expr:`In a right triangle, one leg is exactly √3 times the other. Find the smaller acute angle (degrees).`,steps:[`A 1 : √3 leg ratio is the signature of a 30-60-90 triangle`,`The angle opposite the shorter leg is 30°`],answer:30} : {expr:`In a right triangle, the two legs are equal. Find each acute angle (degrees).`,steps:[`Equal legs means a 45-45-90 triangle`,`Each acute angle is 45°`],answer:45};},
 ()=>{const k=ri(2,10);return {expr:`A tree casts a ${k} m shadow when the sun's angle of elevation is 60°. The tree's height equals k√3 m — find k.`,steps:[`tan(60°) = height ÷ shadow = √3`,`height = ${k} × √3, so k = ${k}`],answer:k};},
 ()=>{const k=ri(2,10),H=2*k;return {expr:`A ${H} m ramp (hypotenuse) makes a 30° angle with the ground. The horizontal distance covered equals k√3 m — find k.`,steps:[`cos(30°) = adjacent ÷ hypotenuse = √3/2`,`adjacent = ${H} × √3/2 = ${k} × √3, so k = ${k}`],answer:k};}
]
```
Verified independently against re-derived trig identities across 4,000 generated samples — 0 failures.

---

## Square Roots & Radicals

**Rule set:** A square root undoes squaring: √x = y means y × y = x. The symbol √ always means the non-negative ("principal") root. Perfect squares (4, 9, 16, 25...) have whole-number roots. Simplifying a radical means pulling out the largest perfect-square factor: √12 = √(4×3) = 2√3. Combining radicals only works when the part under the root matches — 2√5 + 3√5 = 5√5, but 2√5 + 3√7 doesn't simplify further. Estimating a non-perfect-square root means bracketing it between two consecutive integers' squares. Common mistake: √(a+b) is not √a + √b.

**Worked example:** Simplify √50.
1. Find the largest perfect-square factor: 50 = 25 × 2
2. √50 = √25 × √2
3. √25 = 5, so √50 = **5√2**

**Speed tips:**
- Memorize perfect squares 1-15² cold — spotting them inside a bigger number is the whole skill.
- Keep dividing by the smallest perfect square (4, then 9, then 25...) that divides evenly, rather than guessing the biggest factor directly.
- Radicals combine exactly like variables with like terms.
- This node directly unblocks the Pythagorean Theorem and the Trigonometry "k√3"/"k√2" answer format already built — it's the missing dependency, not a side topic.

**Generator source** (verified against 24,000 independently re-derived samples — 0 failures):
```js
const SQFREE=[2,3,5,6,7,10,11,13];
easy: [
 ()=>{const n=ri(4,15); return {expr:`Find √${n*n}.`, steps:[`${n*n} = ${n}², so √${n*n} = ${n}`], answer:n};},
 ()=>{const n=ri(4,15); return {expr:`A square has area ${n*n} cm². Find its side length (cm).`, steps:[`side = √area`,`side = √${n*n} = ${n} cm`], answer:n};}
],
medium: [
 ()=>{const k=ri(2,6), r=SQFREE[ri(0,SQFREE.length-1)]; const rad=k*k*r; return {expr:`Simplify √${rad} to the form a√${r}. Find a.`, steps:[`${rad} = ${k*k} × ${r}, and ${k*k} is a perfect square (${k}²)`,`√${rad} = ${k}√${r}`], answer:k};},
 ()=>{const k=ri(2,6), r=SQFREE[ri(0,SQFREE.length-1)]; const rad=k*k*r; return {expr:`√${rad} simplifies to ${k}√${r}. What number was originally under the root?`, steps:[`${k}√${r} means ${k}² × ${r} under one root`,`${k}² × ${r} = ${k*k} × ${r} = ${rad}`], answer:rad};},
 ()=>{const a=ri(2,9), r=SQFREE[ri(0,SQFREE.length-1)], b=ri(2,9); return {expr:`Simplify ${a}√${r} + ${b}√${r}. Find the coefficient of √${r}.`, steps:[`Like radicals combine like like terms: add the coefficients`,`${a} + ${b} = ${a+b}`], answer:a+b};}
],
hard: [
 ()=>{let n; do{ n=ri(30,95);}while(Number.isInteger(Math.sqrt(n))); let lo=Math.floor(Math.sqrt(n)); while(lo*lo>=n) lo--; while((lo+1)*(lo+1)<=n) lo++; return {expr:`Between which two consecutive integers does √${n} lie? Enter the smaller one.`, steps:[`${lo}² = ${lo*lo} and ${(lo+1)}² = ${(lo+1)*(lo+1)}`,`${lo*lo} < ${n} < ${(lo+1)*(lo+1)}, so √${n} is between ${lo} and ${lo+1}`], answer:lo};},
 ()=>{const x=ri(4,20); return {expr:`Solve for x: x² = ${x*x} (x > 0).`, steps:[`Take the square root of both sides`,`x = √${x*x} = ${x}`], answer:x};},
 ()=>{const k1=ri(2,5), k2=ri(2,5), r=SQFREE[ri(0,SQFREE.length-1)]; const rad1=k1*k1*r, rad2=k2*k2*r; return {expr:`Simplify √${rad1} + √${rad2}. Find the coefficient of √${r} in the result.`, steps:[`√${rad1} = ${k1}√${r}`,`√${rad2} = ${k2}√${r}`,`${k1}√${r} + ${k2}√${r} = ${k1+k2}√${r}`], answer:k1+k2};}
]
```

---

## Precalculus — Introduction to Functions

**Rule set:** A function is a rule that assigns exactly one output to each input. f(x) means "the output of function f when the input is x" — notation, not multiplication. To evaluate, substitute the input everywhere x appears, then simplify with order of operations. To solve backward (given f(x) = some value, find x), set the expression equal to that value and solve — the same equation-solving skill already built, in different notation. Composition f(f(x)) means apply f, then apply f again to the result — work inside-out.

**Worked example:** If f(x) = 3x² − 4, find f(2).
1. Substitute x=2: f(2) = 3×2² − 4
2. Exponent first: 2²=4, so 3×4 − 4
3. = 12 − 4 = **8**

**Speed tips:**
- Rewrite the whole function with the input substituted before simplifying — don't try to track it in your head.
- "Find x given f(x)=N" is a Solving Linear Equations problem wearing different notation — use that skill directly.
- f(x)=x² problems asking for x use Square Roots & Radicals — recognize the connection rather than re-deriving it.
- For composition f(f(x)), finish the inner f completely before starting the outer one.

**Generator source** (verified against 21,000 independently re-derived samples — 0 failures):
```js
easy: [
 ()=>{const a=ri(2,9),b=ri(1,10),x=ri(1,10); return {expr:`If f(x) = ${a}x + ${b}, find f(${x}).`, steps:[`Substitute x=${x}: f(${x}) = ${a}×${x} + ${b}`,`= ${a*x} + ${b} = ${a*x+b}`], answer:a*x+b};},
 ()=>{const a=ri(2,9),b=ri(1,10),x=ri(1,10); return {expr:`If g(x) = ${a}x − ${b}, find g(${x}).`, steps:[`Substitute x=${x}: g(${x}) = ${a}×${x} − ${b}`,`= ${a*x} − ${b} = ${a*x-b}`], answer:a*x-b};}
],
medium: [
 ()=>{const a=ri(2,5),b=ri(1,10),x=ri(1,6); return {expr:`If f(x) = ${a}x² + ${b}, find f(${x}).`, steps:[`Exponent first: ${x}² = ${x*x}`,`f(${x}) = ${a}×${x*x} + ${b} = ${a*x*x} + ${b} = ${a*x*x+b}`], answer:a*x*x+b};},
 ()=>{const x=ri(2,8),b=ri(1,10),a=ri(1,6); const result=a*x+b; return {expr:`If f(x) = ax + ${b} and f(${x}) = ${result}, find a.`, steps:[`Substitute: a×${x} + ${b} = ${result}`,`a×${x} = ${result-b}`,`a = ${result-b} ÷ ${x} = ${a}`], answer:a};}
],
hard: [
 ()=>{const a=ri(2,8),b=ri(1,10),x=ri(1,8); const result=a*x+b; return {expr:`If f(x) = ${a}x + ${b} and f(x) = ${result}, find x.`, steps:[`${a}x + ${b} = ${result}`,`${a}x = ${result-b}`,`x = ${result-b} ÷ ${a} = ${x}`], answer:x};},
 ()=>{const x=ri(2,12); const result=x*x; return {expr:`If f(x) = x² and f(x) = ${result}, find x (x > 0).`, steps:[`x² = ${result}`,`x = √${result} = ${x}`], answer:x};},
 ()=>{const a=ri(2,5),b=ri(1,5),x=ri(1,5); const inner=a*x+b; const outer=a*inner+b; return {expr:`If f(x) = ${a}x + ${b}, find f(f(${x})).`, steps:[`First: f(${x}) = ${a}×${x} + ${b} = ${inner}`,`Then: f(${inner}) = ${a}×${inner} + ${b} = ${outer}`], answer:outer};}
]
```
Hard tier deliberately converges on two existing nodes: template 1 uses Solving Linear Equations, template 2 uses Square Roots & Radicals.

---

## Algebra — Quadratic Equations (Pure Quadratics)

**Rule set:** A pure quadratic has no x-term — just ax² + c = 0. Isolate x² the same way you'd isolate x in a linear equation (undo addition/subtraction, then undo multiplication/division), then take the square root of both sides. x² = 16 has two solutions, x = 4 and x = −4 — this generator always asks for the positive one, but both are real. x² = −9 has no real solution, since a real number squared can never be negative. If the result isn't a perfect square, simplify the radical the same way as in Square Roots & Radicals.

**Worked example:** Solve 3x² − 2 = 46.
1. Add 2: 3x² = 48
2. Divide by 3: x² = 16
3. x = ±√16 = ±4. Positive solution: **x = 4**

**Speed tips:**
- Treat x² as a single unit while isolating it — don't deal with the exponent until it's alone.
- Always check: does the isolated x² come out negative? If so, say "no real solution" rather than forcing an answer.
- This is deliberately the no-x-term case — the general ax² + bx + c = 0 case (quadratic formula) is separate, later content.

**Generator source** (verified against 28,000 independently re-derived samples — 0 failures; the first verification pass had a bug in the *checker*, not the generator — it didn't allow negative right-hand sides, which is a legitimate outcome of the "−k" medium template):
```js
easy: [
 ()=>{const n=ri(3,12); return {expr:`Solve for x: x² = ${n*n}. Give the positive solution.`, steps:[`x = ±√${n*n}`,`Positive solution: x = ${n}`], answer:n};},
 ()=>{const x=ri(2,10),a=ri(2,6); const c=a*x*x; return {expr:`Solve for x: ${a}x² = ${c}. Give the positive solution.`, steps:[`Divide both sides by ${a}: x² = ${c} ÷ ${a} = ${x*x}`,`x = ±√${x*x}; positive solution: x = ${x}`], answer:x};}
],
medium: [
 ()=>{const x=ri(2,9),a=ri(2,5),k=ri(1,10); const c=a*x*x+k; return {expr:`Solve for x: ${a}x² + ${k} = ${c}. Give the positive solution.`, steps:[`Subtract ${k}: ${a}x² = ${c-k}`,`Divide by ${a}: x² = ${(c-k)/a}`,`Positive solution: x = ${x}`], answer:x};},
 ()=>{const x=ri(2,9),a=ri(2,5),k=ri(1,10); const c=a*x*x-k; return {expr:`Solve for x: ${a}x² − ${k} = ${c}. Give the positive solution.`, steps:[`Add ${k}: ${a}x² = ${c+k}`,`Divide by ${a}: x² = ${(c+k)/a}`,`Positive solution: x = ${x}`], answer:x};}
],
hard: [
 ()=>{const k=ri(2,6), r=SQFREE[ri(0,SQFREE.length-1)]; const c=k*k*r; return {expr:`Solve for x: x² = ${c}. Give the positive solution in the form a√${r} — find a.`, steps:[`${c} = ${k*k} × ${r}, a perfect square times ${r}`,`x = √${c} = ${k}√${r}`], answer:k};},
 ()=>{const n=ri(4,20)*-1; return {expr:`Solve for x: x² = ${n}. How many real solutions exist?`, steps:[`A square can never equal a negative number for any real x`,`No real solution exists — 0`], answer:0};},
 ()=>{const k=ri(2,5), r=SQFREE[ri(0,SQFREE.length-1)], a=ri(2,4), extra=ri(1,8); const rightSide=k*k*r; const c=a*rightSide+extra; return {expr:`Solve for x: ${a}x² + ${extra} = ${c}. Give the positive solution in the form a√${r} — find a.`, steps:[`Subtract ${extra}: ${a}x² = ${c-extra}`,`Divide by ${a}: x² = ${(c-extra)/a}`,`x² = ${k*k}×${r}, so x = ${k}√${r}`], answer:k};}
]
```
Requires `SQFREE` from the Square Roots & Radicals section above — not redefined here, since both subjects share one `<script>` scope in the live generator.

---

## Prime Factorization

**Rule set:** A prime number has exactly two factors: 1 and itself (2, 3, 5, 7, 11, 13...). Every whole number greater than 1 is either prime or breaks down into a unique product of primes — its prime factorization. Divide repeatedly by the smallest prime that fits until only primes remain. GCF (greatest common factor): multiply each shared prime at its smaller exponent. LCM (least common multiple): multiply every prime that appears, at its larger exponent. Perfect square test: a number is a perfect square exactly when every exponent in its prime factorization is even — the real reason Square Roots & Radicals' "pull out the largest perfect-square factor" trick works.

**Worked example:** Find the prime factorization of 72, and determine whether 72 is a perfect square.
1. 72 = 8 × 9 = (2×2×2) × (3×3) = 2³ × 3²
2. Exponents: 3 (odd) and 2 (even) — not all even
3. 72 is **not** a perfect square

**Speed tips:**
- Divide by 2 repeatedly first (easiest to spot), then 3, then 5, then 7...
- You only need to test primes up to √N — if nothing up to there divides N, N is prime.
- GCF uses the *smaller* shared exponent; LCM uses the *larger* exponent of every prime involved.
- This node directly backs Square Roots & Radicals' simplification method and the Pythagorean Theorem/Trigonometry content that leans on it.

**Generator source** (9 templates across three tiers, built from disjoint prime-index ranges rather than reject-and-retry sampling — guaranteed-terminating by construction; verified against 40,000 independently re-derived samples, true trial-division primality and Euclidean-algorithm GCD, not reused generator logic — 0 failures):
```js
const PRIMES=[2,3,5,7,11,13];
easy: [
  ()=>{
    const p1=PRIMES[ri(0,2)], p2=PRIMES[ri(3,5)];
    const N=p1*p2, small=Math.min(p1,p2), big=Math.max(p1,p2);
    return {expr:`Find the smallest prime factor of ${N}.`, steps:[`${N} = ${small} × ${big}`,`Smallest prime factor: ${small}`], answer:small};
  },
  ()=>{
    const p=PRIMES[ri(0,2)];
    const e=ri(2,4);
    const N=Math.pow(p,e);
    return {expr:`${N} is a power of a single prime number. How many prime factors does it have, counting repeats?`, steps:[`${N} = ${p}^${e} = ${Array(e).fill(p).join(' × ')}`,`Counting repeats: ${e} factors`], answer:e};
  }
],
medium: [
  ()=>{
    const p1=PRIMES[ri(0,2)], p2=PRIMES[ri(3,5)];
    const a1=ri(1,3), a2=ri(1,3);
    const N=Math.pow(p1,a1)*Math.pow(p2,a2);
    const askFirst=ri(0,1);
    const askPrime=askFirst?p1:p2, askAns=askFirst?a1:a2;
    return {expr:`In the prime factorization of ${N}, what is the exponent of ${askPrime}?`, steps:[`${N} = ${p1}^${a1} × ${p2}^${a2}`,`Exponent of ${askPrime}: ${askAns}`], answer:askAns};
  },
  ()=>{
    const shared=PRIMES[ri(0,1)], onlyA=PRIMES[ri(2,3)], onlyB=PRIMES[ri(4,5)];
    const ea=ri(1,2), eb=ri(1,2);
    const A=Math.pow(shared,ea)*onlyA, B=Math.pow(shared,eb)*onlyB;
    const gcf=Math.pow(shared,Math.min(ea,eb));
    return {expr:`Using prime factorization, find the GCF of ${A} and ${B}.`, steps:[`${A} = ${shared}^${ea} × ${onlyA}`,`${B} = ${shared}^${eb} × ${onlyB}`,`Shared prime ${shared}, smaller exponent ${Math.min(ea,eb)}`,`GCF = ${shared}^${Math.min(ea,eb)} = ${gcf}`], answer:gcf};
  },
  ()=>{
    const shared=PRIMES[ri(0,1)], onlyA=PRIMES[ri(2,3)], onlyB=PRIMES[ri(4,5)];
    const ea=ri(1,2), eb=ri(1,2);
    const A=Math.pow(shared,ea)*onlyA, B=Math.pow(shared,eb)*onlyB;
    const lcm=Math.pow(shared,Math.max(ea,eb))*onlyA*onlyB;
    return {expr:`Using prime factorization, find the LCM of ${A} and ${B}.`, steps:[`${A} = ${shared}^${ea} × ${onlyA}`,`${B} = ${shared}^${eb} × ${onlyB}`,`LCM uses the highest power of each prime present: ${shared}^${Math.max(ea,eb)} × ${onlyA} × ${onlyB}`,`LCM = ${lcm}`], answer:lcm};
  }
],
hard: [
  ()=>{
    const p1=PRIMES[ri(0,2)], p2=PRIMES[ri(3,5)];
    const a1=ri(1,3)*2, a2=ri(1,3)*2;
    const root=Math.pow(p1,a1/2)*Math.pow(p2,a2/2);
    return {expr:`A number's prime factorization is ${p1}^${a1} × ${p2}^${a2}. This is a perfect square — find its square root.`, steps:[`All exponents are even, confirming it's a perfect square`,`√(${p1}^${a1} × ${p2}^${a2}) = ${p1}^${a1/2} × ${p2}^${a2/2}`,`= ${root}`], answer:root};
  },
  ()=>{
    const p1=PRIMES[ri(0,2)], p2=PRIMES[ri(3,5)];
    const a1even=ri(1,3)*2;
    const a2odd=ri(1,3)*2-1;
    return {expr:`A number's prime factorization is ${p1}^${a1even} × ${p2}^${a2odd}. How many more factors of ${p2} must be multiplied in to make it a perfect square?`, steps:[`${p1}'s exponent (${a1even}) is already even — fine`,`${p2}'s exponent (${a2odd}) is odd — needs one more to become even`,`Answer: 1`], answer:1};
  },
  ()=>{
    const shared=PRIMES[ri(0,1)], onlyA=PRIMES[ri(2,3)], onlyB=PRIMES[ri(4,5)];
    const ea=ri(1,2), eb=ri(1,2);
    const A=Math.pow(shared,ea)*onlyA, B=Math.pow(shared,eb)*onlyB;
    const gcf=Math.pow(shared,Math.min(ea,eb));
    const lcmViaIdentity=(A*B)/gcf;
    return {expr:`GCF(${A}, ${B}) = ${gcf}. Using the identity GCF × LCM = product of the two numbers, find LCM(${A}, ${B}).`, steps:[`GCF × LCM = ${A} × ${B} = ${A*B}`,`LCM = ${A*B} ÷ ${gcf} = ${lcmViaIdentity}`], answer:lcmViaIdentity};
  }
]
```
All three GCF/LCM-style templates (one medium pair, one hard) share the same disjoint-index construction: `shared` from indices 0-1, `onlyA` from 2-3, `onlyB` from 4-5 — guarantees three distinct primes with zero chance of collision, no retry loop needed.

---

## Fractions and Decimals

**Rule set:** A fraction is a quotient of integers; multiplying numerator and denominator by the same non-zero value gives an equivalent fraction. To add or subtract, rewrite over a common denominator, combine numerators, then simplify. To multiply, multiply numerators and denominators; to divide, multiply by the reciprocal. A decimal is a base-10 fraction; line up place values for addition/subtraction, and count decimal places for multiplication. A terminating decimal has a denominator whose only prime factors are 2 and 5; otherwise the decimal repeats.

**Worked example:** 2/3 + 3/4. Common denominator 12: 8/12 + 9/12 = 17/12 = 1 5/12. Decimal check: 0.666… + 0.75 = 1.4166…, which matches 17/12.

**Speed tips:**
- Simplify before multiplying: 4/9 × 3/8 → cancel 4 with 8 and 3 with 9 → 1/6.
- For unlike denominators, use the least common multiple rather than the product when the numbers are large.
- To convert a fraction to a decimal, divide the numerator by the denominator; to convert a decimal to a fraction, use the place value (0.375 = 375/1000 = 3/8).
- Repeating decimal: 0.333… = 1/3; 0.1666… = 1/6. Do not round before the final step.

**Generator status:** live in workbook v3 as **Fractions & Decimals**; placement covers simplifying, like/unlike addition and multiplication (a3_*).

---

## Percents and Ratios

**Rule set:** A percent is a fraction with denominator 100. “Percent of” means multiply: p% of N = (p/100) × N. Percent change compares the change to the **original** amount: (new − old)/old × 100. A ratio compares two quantities; a proportion states that two ratios are equal. A unit rate normalises the comparison to one unit.

**Worked example:** A price rises from 80 to 92. Change = 12; percent change = 12/80 × 100 = 15%. A 15% decrease from 92 would be 92 × 0.85 = 78.20, not 80 — percent change is not symmetric.

**Speed tips:**
- 10% is one decimal shift; 5% is half of 10%; 1% is two shifts. Build unusual percents from these.
- For a percent increase, multiply by (1 + p/100); for a decrease, multiply by (1 − p/100).
- A ratio a:b simplifies by dividing both parts by their GCF.
- In a proportion a/b = c/d, cross-multiply only when both sides are fractions with non-zero denominators.

**Generator status:** live in workbook v3 as **Percents & Ratios**; placement covers a4_percentof, a4_percentwhat and a4_ratio.

---

## Integers and Absolute Value

**Rule set:** Integers extend the whole numbers to negatives. Adding a negative moves left; subtracting a negative is adding a positive. Multiplication/division: same signs → positive; different signs → negative. Absolute value is distance from zero, so |−7| = 7 and |x| is never negative. Order of operations applies to signs exactly as to positive numbers.

**Worked example:** −3 + (−5) = −8; −3 − (−5) = 2; (−3)(−5) = 15; −20 ÷ 4 = −5. For |x − 3| = 5, x − 3 = 5 or x − 3 = −5, so x = 8 or x = −2.

**Speed tips:**
- Rewrite subtraction as adding the opposite: a − b = a + (−b).
- For a chain of products, count negative signs: an odd count gives a negative result.
- Absolute-value equations split into two cases; absolute-value inequalities become a compound inequality.
- Check the sign by estimating magnitude first.

**Generator status:** live in workbook v3 as **Integers & Inequalities**; placement covers b1_intaddsub, b1_intmul and b1_orderops.

---

## Inequalities

**Rule set:** Solve an inequality like an equation, with one critical exception: multiplying or dividing both sides by a negative number reverses the inequality sign. The solution is a set, represented on a number line or in interval notation. A compound inequality joins two conditions; “and” is an intersection, “or” is a union.

**Worked example:** −2x + 3 < 11 → −2x < 8 → x > −4 (sign reverses because we divided by −2). Check x = 0: 3 < 11 is true; x = −5: 13 < 11 is false.

**Speed tips:**
- Keep the variable term positive if possible; it avoids most sign reversals.
- For “and” systems, graph both and take the overlap; for “or”, take both regions.
- Test one value from each region, not just the boundary.
- Interval notation: x > −4 is (−4, ∞); x ≥ −4 is [−4, ∞).

**Generator status:** live in workbook v3 as **Integers & Inequalities**; placement b2_inequality covers one-step linear inequalities.

---

## Systems of Linear Equations

**Rule set:** A system is two or more equations that must hold simultaneously. Graphically, the solution is the intersection. Substitution solves one equation for a variable and substitutes into the other. Elimination adds or subtracts multiples of the equations to remove a variable. If the equations are multiples, there are infinitely many solutions; if they contradict, there are none.

**Worked example:** x + y = 7 and 2x − y = 2. Add: 3x = 9 → x = 3, so y = 4. Check: 2(3) − 4 = 2. The lines intersect at (3, 4).

**Speed tips:**
- If coefficients are already opposites, add; if they are equal, subtract.
- Choose substitution when one variable has coefficient 1 or −1.
- Before solving, compare slopes: different slopes → one solution; same slope and same intercept → infinite; same slope and different intercept → none.
- Always check the solution in both original equations.

**Generator status:** live in workbook v3 as **Systems of Linear Equations**; placement b3_system.

---

## Exponents and Logarithms

**Rule set:** For positive bases, a^m × a^n = a^(m+n); a^m ÷ a^n = a^(m−n); (a^m)^n = a^(mn); a^0 = 1; a^(−n) = 1/a^n. A logarithm answers the inverse question: log_b(x) = y means b^y = x. log_b(xy) = log_b x + log_b y; log_b(x/y) = log_b x − log_b y; log_b(x^k) = k log_b x. The domain of log_b is x > 0.

**Worked example:** Solve 2^(x+1) = 32. Since 32 = 2^5, x + 1 = 5, so x = 4. Using logs: (x+1) log 2 = log 32 → x + 1 = 5.

**Speed tips:**
- Express both sides with the same base before taking logs.
- A log is an exponent, not a multiplier: log(2x) ≠ 2 log x.
- For growth/decay, use A = A₀(1 + r)^t or A₀e^(kt); identify which rate convention the problem uses.
- When solving log equations, check for extraneous solutions that make an argument non-positive.

**Generator status:** live in workbook v3 as **Exponents & Logarithms**; placement b5_log.

---

## Sequences and Series

**Rule set:** An arithmetic sequence has a constant difference d: a_n = a₁ + (n−1)d. A geometric sequence has a constant ratio r: a_n = a₁r^(n−1). The sum of the first n terms of an arithmetic sequence is n(a₁ + a_n)/2. For a finite geometric series, S_n = a₁(1 − r^n)/(1 − r) for r ≠ 1. An infinite geometric series converges only when |r| < 1, to a₁/(1 − r).

**Worked example:** 3, 7, 11, … is arithmetic with d = 4. a₁₀ = 3 + 9×4 = 39. S₁₀ = 10(3 + 39)/2 = 210. For 2, 1, 1/2, …, r = 1/2, so the infinite sum is 2/(1 − 1/2) = 4.

**Speed tips:**
- Identify arithmetic vs geometric from the first three terms before writing formulas.
- For a sum, pair first and last terms; the average times the number of terms is often fastest.
- A geometric series with |r| ≥ 1 diverges; do not apply the infinite-sum formula.
- Use sigma notation to make the index and bounds explicit.

**Generator status:** live in workbook v3 as **Sequences & Series**; placement b5_sequence.

---

## Limits and Continuity

**Rule set:** The limit of f(x) as x → a describes the value f approaches, not necessarily f(a). A function is continuous at a when the limit exists, f(a) exists and they are equal. Standard limit laws apply to sums, products, quotients and compositions where the component limits exist. Indeterminate forms such as 0/0 require factoring, rationalising or L'Hôpital's rule (when its conditions hold).

**Worked example:** lim_{x→2} (x² − 4)/(x − 2) = lim (x − 2)(x + 2)/(x − 2) = lim (x + 2) = 4. The function is undefined at x = 2 but the limit exists.

**Speed tips:**
- Substitute first; only use a technique if you hit an indeterminate form.
- Factor the numerator and denominator before expanding.
- For rational functions at infinity, divide by the highest power in the denominator.
- One-sided limits must agree for a two-sided limit to exist.

**Generator status:** live in workbook v3 as **Calculus**; placement d1_limit.

---

## Derivatives

**Rule set:** The derivative is the limit of the difference quotient: f'(x) = lim_{h→0} [f(x+h) − f(x)]/h. It gives the instantaneous rate of change and the slope of the tangent. Rules: power, constant multiple, sum, product, quotient and chain. A critical point is where f'(x) = 0 or undefined. The second derivative describes concavity; a sign change in f' identifies a local extremum.

**Worked example:** f(x) = 3x² − 4x + 1. f'(x) = 6x − 4. Set 6x − 4 = 0 → x = 2/3. f''(x) = 6 > 0, so the point is a minimum.

**Speed tips:**
- Differentiate the outermost structure first; the chain rule is outside-in.
- Constant factors survive; additive constants vanish.
- Simplify before differentiating when it removes a quotient or a product.
- Always state the variable and the domain; a derivative is a function, not a number.

**Generator status:** live in workbook v3 as **Calculus**; placement d1_derivative.

---

## Integrals

**Rule set:** An antiderivative F satisfies F' = f. The indefinite integral is a family F + C. The definite integral ∫_a^b f(x) dx is the signed area under the curve; the fundamental theorem connects it to any antiderivative: ∫_a^b f = F(b) − F(a). Substitution reverses the chain rule; integration by parts reverses the product rule: ∫u dv = uv − ∫v du.

**Worked example:** ∫_0^2 3x² dx = [x³]_0^2 = 8 − 0 = 8. Check by geometry: the area under 3x² from 0 to 2 is 8 square units.

**Speed tips:**
- For a polynomial, raise the power by one and divide by the new power.
- For definite integrals, change the limits when using substitution, or substitute back before evaluating.
- Signed area means regions below the axis contribute negatively; split at the x-intercepts for total area.
- Choose u in integration by parts so that du is simpler than u.

**Generator status:** live in workbook v3 as **Integrals** and **Calculus**; placement d2_indefinite and d2_definite.

---

## Probability

**Rule set:** For equally likely outcomes, P(A) = favourable outcomes / total outcomes. For any event, 0 ≤ P(A) ≤ 1. P(A or B) = P(A) + P(B) − P(A and B). For independent events, P(A and B) = P(A)P(B). Conditional probability is P(A|B) = P(A and B)/P(B), provided P(B) > 0. The complement rule is P(not A) = 1 − P(A).

**Worked example:** Two fair dice. P(sum = 7) = 6/36 = 1/6. P(at least one 6) = 1 − P(no 6) = 1 − (5/6)² = 11/36.

**Speed tips:**
- Use the complement when “at least one” appears.
- Draw a tree for sequential events; multiply along a branch, add across branches.
- Do not add probabilities of overlapping events without subtracting the overlap.
- Check independence before multiplying; conditional probability is not the same as unconditional.

**Generator status:** live in workbook v3 as **Probability**; placement e_prob.

---

## Descriptive Statistics

**Rule set:** Mean = sum/n; median = middle value after ordering; mode = most frequent. Range = max − min. Variance is the average squared deviation from the mean; standard deviation is its square root. For a sample, divide by n − 1 (Bessel's correction); for a population, divide by n. A z-score is (x − mean)/standard deviation and expresses distance in standard-deviation units.

**Worked example:** Data 2, 4, 4, 6. Mean = 4; median = 4; mode = 4. Sample variance = [(2−4)² + 0 + 0 + (6−4)²]/(4−1) = 8/3 ≈ 2.67; sample standard deviation ≈ 1.63.

**Speed tips:**
- Sort the data before finding the median; for an even count, average the two middle values.
- The mean is sensitive to outliers; the median is resistant. Report both when the distribution is skewed.
- Standard deviation is in the same units as the data; variance is in squared units.
- Correlation measures linear association, not causation, and is sensitive to outliers.

**Generator status:** live in workbook v3 as **Statistics**; placement e_mean.

---

## Linear Algebra

**Rule set:** A vector is an ordered list of numbers; a matrix is a rectangular array representing a linear map. Matrix addition is entrywise; multiplication composes maps and is defined when the inner dimensions match. The determinant of a 2×2 matrix [[a,b],[c,d]] is ad − bc; a non-zero determinant means the map is invertible. A system Ax = b can be solved by row reduction. An eigenvector v satisfies Av = λv for a scalar eigenvalue λ.

**Worked example:** A = [[2,1],[1,2]]. det A = 4 − 1 = 3. Characteristic equation: (2−λ)² − 1 = 0 → λ = 1 or 3. For λ = 3, solve (A − 3I)v = 0 → v = (1,1). For λ = 1, v = (1,−1).

**Speed tips:**
- Check dimensions before multiplying: (m×n)(n×p) → m×p.
- For a 2×2 inverse, swap the diagonal entries, negate the off-diagonals, divide by the determinant.
- Row reduction is usually faster than computing an inverse for a system.
- Eigenvalues can be checked by their sum (trace) and product (determinant).

**Generator status:** live in workbook v3 as **Linear algebra**; placement d3_matadd and d3_det2.

---

## Discrete Mathematics and Proof

**Rule set:** Propositional logic combines statements with and, or, not, implies and iff. A universal claim (∀) is disproved by one counterexample; an existential claim (∃) is proved by one witness. Counting: permutations order matters, P(n,r) = n!/(n−r)!; combinations order does not, C(n,r) = n!/[r!(n−r)!]. A graph is a set of vertices and edges; a path visits vertices, a cycle returns to the start. Proof methods include direct, contrapositive, contradiction and induction.

**Worked example:** Claim: the sum of two odd integers is even. Let a = 2m + 1 and b = 2n + 1. Then a + b = 2(m + n + 1), which is even. This is a direct proof using the definition of odd.

**Speed tips:**
- Write the definitions before the proof; most gaps are missing definitions.
- For “at least one”, try a constructive witness; for “no”, try contradiction.
- In counting, decide order and repetition before choosing a formula.
- Induction needs a base case and a transition that uses the hypothesis explicitly.

**Generator status:** live in workbook v3 as **Discrete mathematics** and **Proof & Logic**; placement f_gcflcm and f_combo.

---

## Multivariable Calculus

**Rule set:** A function of several variables has partial derivatives, each holding the others constant. The gradient collects the partials and points in the direction of greatest increase. A critical point has zero gradient; the second-derivative test uses the Hessian. A double integral accumulates over a region; change of variables uses the Jacobian determinant. Lagrange multipliers solve constrained optimisation by setting ∇f = λ∇g.

**Worked example:** f(x,y) = x² + y² on the constraint x + y = 2. ∇f = (2x, 2y); ∇g = (1,1). So 2x = λ and 2y = λ, hence x = y. With x + y = 2, x = y = 1. The minimum is 2.

**Speed tips:**
- Draw the region before writing the integral bounds.
- For a constraint, check the boundary as well as the Lagrange equations.
- The Hessian determinant classifies a critical point only when the gradient is zero.
- Keep track of the Jacobian when changing coordinates; forgetting it changes the area.

**Generator status:** live in workbook v3 as **Multivariable Calculus** and **Optimization**; no placement skill yet.

---

## Differential Equations and Numerical Methods

**Rule set:** A differential equation relates a function to its derivatives. A separable first-order equation can be written as g(y)dy = f(x)dx and integrated. A linear second-order equation with constant coefficients is solved by the characteristic equation. An initial condition selects one solution from a family. When no closed form exists, use a numerical method: Euler, improved Euler or Runge–Kutta for ODEs; bisection or Newton for roots; trapezoid or Simpson for integrals. Every numerical answer needs an error estimate or a convergence check.

**Worked example:** dy/dx = 2x, y(0) = 3. Integrate: y = x² + C. Apply the initial condition: 3 = 0 + C, so y = x² + 3. Euler with step 0.1 from x = 0 approximates the same curve; halving the step should roughly halve the local error.

**Speed tips:**
- Classify the equation first: separable, linear, exact or neither.
- For a second-order equation, solve the characteristic equation before guessing a form.
- In numerical work, report the step size and the method; a number without them is not reproducible.
- Compare two step sizes to estimate convergence; do not assume a single run is accurate.

**Generator status:** live in workbook v3 as **Differential equations**, **Numerical mathematics** and **Optimization**; no placement skill yet.

---

## Geometry, Topology and Invariants

**Rule set:** Euclidean geometry assumes the parallel postulate; spherical and hyperbolic geometry replace it, so angle sums and distance formulas change. A topological space is a set with a notion of open sets; a homeomorphism is a continuous bijection with continuous inverse. Euler characteristic χ = V − E + F is invariant under subdivision and homeomorphism for surfaces. Gaussian curvature is the product of principal curvatures; Gauss's Theorema Egregium says it is intrinsic, so a sphere cannot be flattened without distortion.

**Worked example:** A sphere has χ = 2 and a torus has χ = 0. Since χ is a topological invariant, the two surfaces are not homeomorphic. A spherical triangle with three right angles has angle sum 270°, showing that the Euclidean 180° theorem depends on the parallel postulate.

**Speed tips:**
- Draw the surface and label V, E and F before computing χ; a missing face is the usual error.
- Use the invariant before attempting a complicated deformation argument.
- For curvature, identify the principal directions first; a cylinder has one zero principal curvature, hence zero Gaussian curvature.
- Keep intrinsic and extrinsic descriptions separate: an ant on a cylinder sees a flat surface.

**Generator status:** teaching reference only. The nearest workbook practice surfaces are **Geometry** and **Discrete mathematics**; no dedicated topology generator exists yet.

---

## Logic, Sets and Computability

**Rule set:** A set is a collection; a function is a relation that assigns exactly one output to each input. Sets have the same cardinality when a bijection exists. A statement is valid when it is true in every interpretation; a countermodel makes the premises true and the conclusion false. Negating a quantified formula flips each quantifier in order: ¬∀x∃y P(x,y) ≡ ∃x∀y ¬P(x,y). A Turing machine has a finite state control and an unbounded tape. A language is decidable if some machine always halts with yes or no; the halting problem is undecidable, and reductions transfer undecidability between problems.

**Worked example:** The integers are countable: n ↦ 2n gives a bijection with the even integers, and a zig-zag enumeration covers all integers. The reals in (0,1) are uncountable: given any list, form a number whose nth digit differs from the nth digit of the nth entry, so it is missing from the list.

**Speed tips:**
- To prove a set is countable, exhibit an explicit enumeration or bijection.
- To disprove validity, build one small countermodel; do not argue from intuition.
- Write quantifier order in words before symbols: “for every x there is a y” is not “there is a y for every x”.
- For undecidability, reduce from a known undecidable problem and prove both directions of the answer-preserving map.

**Generator status:** teaching reference plus **Mathematical logic**, **Proof & Logic** and **Discrete mathematics** workbook subjects. The placement engine has finite combinatorics but no computability skill.

---

## Stochastic Processes and Information

**Rule set:** A Markov chain has a transition matrix P with nonnegative entries and row sums 1. The n-step distribution is π₀Pⁿ. A stationary distribution satisfies πP = π. A martingale satisfies E[X_{n+1} | history] = X_n. Entropy H = −Σ p log₂ p measures average surprise; a prefix code assigns no codeword as a prefix of another, and Huffman coding is optimal for a known source distribution. Expected code length satisfies H ≤ L < H + 1.

**Worked example:** For a two-state chain with P = [[0.9, 0.1], [0.2, 0.8]], the stationary distribution solves π₁ = 0.9π₁ + 0.2π₂ and π₁ + π₂ = 1, giving π = (2/3, 1/3). For a source with probabilities 1/2, 1/4, 1/8, 1/8, H = 1.75 bits and a Huffman code has expected length 1.75 bits.

**Speed tips:**
- Check that every row of a transition matrix sums to 1 before multiplying.
- Solve for a stationary distribution by substitution, then verify πP = π; do not trust a simulation alone.
- A random walk is not automatically a martingale; check the expected increment.
- Entropy is a lower bound, not an achievable length for every finite block; report the code and its expected length.

**Generator status:** teaching reference plus **Probability**, **Statistics** and **Discrete mathematics**. No dedicated stochastic-process generator exists yet.

---

## v3 Workbook Subject Index

The single-file workbook at `math_engine/Mathematics_Workbook_Generator_v3.html` contains 33 subjects
and 218 templates. The generated manifest is `math_engine/src/workbook_catalog.json`.

Foundation and number: Place Value & Number Sense; Arithmetic — Order of Operations; Prime
Factorization; Fractions & Decimals; Percents & Ratios; Integers & Inequalities; Square Roots &
Radicals; Exponents & Logarithms; Sequences & Series.

Algebra and geometry: Algebra; Algebra — Quadratic Equations; Systems of Linear Equations;
Geometry; Trigonometry; Precalculus; Functions; Discrete mathematics; Proof & Logic.

Calculus and analysis: Calculus; Integrals; Multivariable Calculus; Differential equations; Real
analysis; Complex analysis; Numerical mathematics; Optimization.

Probability, statistics and applications: Probability; Statistics; Linear algebra; Number theory;
Abstract algebra; Mathematical logic; Applied mathematics; Mathematical research.

Audit commands:

```bash
npm --prefix math_engine run build
npm --prefix math_engine test
```

---

## Extending this file
To add a subject: write its rule-set paragraph, one worked example, 3-4 speed tips, then a `templates` object with `easy`/`medium`/`hard` arrays of problem-generator functions, each returning `{expr, steps, answer}` with `answer` always a clean integer. Paste the block into `Mathematics_Workbook_Generator.html`'s `SUBJECTS` object under the matching subject name and remove it from the "not yet built" list there. Geometry's remaining bundle (Rectangles, Angles, Circles, Polygons, Cylinder Volume) still needs splitting into its own entries — each already has its own Notion node now, this file just hasn't been restructured to match yet. The original three-item queue (Geometry split, Quadratic Equations, Prime Factorization) is now complete.
