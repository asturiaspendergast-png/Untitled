
function ri(a,b){return Math.floor(Math.random()*(b-a+1))+a;}

const ARITH_GUIDE = `<p style="margin-top:0"><b>P</b>arentheses → <b>E</b>xponents → <b>M</b>ultiplication/<b>D</b>ivision → <b>A</b>ddition/<b>S</b>ubtraction.</p>
<ul><li><b>Parentheses</b> (and other grouping) — innermost group first.</li><li><b>Exponents</b> — left to right.</li>
<li><b>Multiplication/Division are the same rank</b> — left to right; M is not automatically before D.</li>
<li><b>Addition/Subtraction are the same rank</b> — left to right; A is not automatically before S.</li></ul>
<p><b>Common mistake:</b> "PEMDAS" looks like M beats D and A beats S. It doesn't — work each pair strictly left to right.</p>
<p style="margin-bottom:0"><b>Worked example:</b> 20 − 8 ÷ 2 + (3 + 1)²</p>
<ol><li>Parentheses: (3+1)=4 → 20 − 8 ÷ 2 + 4²</li><li>Exponent: 4²=16 → 20 − 8 ÷ 2 + 16</li><li>Division: 8÷2=4 → 20 − 4 + 16</li><li>Left to right: 20−4=16, 16+16=<b>32</b></li></ol>`;
const ARITH_TIPS = `<p style="margin-top:0">Nested under Arithmetic specifically — each subject gets its own techniques.</p>
<ul><li><b>×11</b> (2-digit n): add the digits, drop the sum between them. 34×11 → 3_4, 3+4=7 → 374.</li>
<li><b>×5</b>: ×10 then halve. 48×5 = 480÷2 = 240.</li>
<li><b>Squares ending in 5</b>: n5² = n×(n+1), append 25. 35² → 3×4=12 → 1225.</li>
<li><b>×9</b>: ×10, subtract the number once. 27×9 = 270−27 = 243.</li></ul>`;

const ALG_GUIDE = `<p style="margin-top:0">An equation is a balance — whatever you do to one side, do to the other. Clear parentheses first with the <b>distributive property</b>: a(b+c) = ab + ac. Combine like terms next. Then undo addition/subtraction before undoing multiplication/division to isolate the variable.</p>
<p style="margin-bottom:0"><b>Worked example:</b> Solve for x: 3(x + 2) − 4 = 11</p>
<ol><li>Distribute: 3x + 6 − 4 = 11</li><li>Combine like terms: 3x + 2 = 11</li><li>Subtract 2 from both sides: 3x = 9</li><li>Divide both sides by 3: <b>x = 3</b></li></ol>`;
const ALG_TIPS = `<p style="margin-top:0">Nested under Algebra specifically.</p>
<ul><li><b>Check your work</b> — substitute the answer back into the <i>original</i> equation, before parentheses were cleared.</li>
<li>Move constant terms off the variable's side <i>first</i>, then divide by the coefficient last — fewer places to slip.</li>
<li>Variable on both sides? Subtract the <i>smaller</i> coefficient's term from both sides so you stay positive.</li></ul>`;

const GEO_GUIDE = `<p style="margin-top:0"><b>Draw, label, then choose the formula.</b> Sketch the figure, mark what's given, and write the formula before substituting. Keep <b>units</b> on every number — lengths in cm, areas in cm², volumes in cm³.</p>
<ul><li><b>Rectangle:</b> A = l·w, P = 2(l+w)</li><li><b>Triangle:</b> A = ½·b·h; angles sum to 180°</li><li><b>Trapezoid:</b> A = ½(b₁+b₂)·h</li><li><b>Circle:</b> C = 2πr, A = πr² (keep π symbolic until the end)</li><li><b>Right triangle:</b> a² + b² = c², c the hypotenuse</li><li><b>Polygon:</b> interior angles sum to (n−2)·180°</li><li><b>Cylinder:</b> V = πr²h</li></ul>
<p><b>Common mistake:</b> using the slanted side instead of the perpendicular height in an area formula.</p>
<p style="margin-bottom:0"><b>Worked example:</b> A right triangle has legs 6 and 8. Find the hypotenuse.</p>
<ol><li>Formula: a² + b² = c²</li><li>Substitute: 6² + 8² = 36 + 64 = 100 = c²</li><li>c = √100 = <b>10</b></li><li><b>Estimate check:</b> 10 is longer than each leg but shorter than 6 + 8 = 14 ✓</li></ol>`;
const GEO_TIPS = `<p style="margin-top:0">Nested under Geometry specifically.</p>
<ul><li><b>Know the Pythagorean triples:</b> 3-4-5, 5-12-13, 8-15-17, 7-24-25 and their multiples — spot one and skip the squaring.</li>
<li><b>Triangle and trapezoid areas:</b> halve the <i>even</i> number first to keep the arithmetic small.</li>
<li><b>Keep π symbolic:</b> write 49π, and only estimate with 3.14 if a decimal is asked for.</li>
<li><b>Regular polygons:</b> each interior angle = (n−2)·180 ÷ n; each exterior angle = 360 ÷ n.</li></ul>`;
const TRI=[[3,4,5],[5,12,13],[8,15,17],[7,24,25]];
const tri=()=>{const t=TRI[ri(0,3)],k=t[2]>10?1:ri(1,3);return t.map(v=>v*k);};

const TRIG_GUIDE = `<p style="margin-top:0">Trigonometry connects a right triangle's angles to ratios of its sides: <b>sin</b>(angle) = opposite/hypotenuse, <b>cos</b>(angle) = adjacent/hypotenuse, <b>tan</b>(angle) = opposite/adjacent — <b>SOH-CAH-TOA</b>. "Opposite" and "adjacent" are always relative to whichever angle you're using, not fixed sides.</p>
<p>Two triangles give exact ratios without a calculator: <b>30-60-90</b> (sides 1 : √3 : 2) and <b>45-45-90</b> (sides 1 : 1 : √2). Inverse functions (arcsin, arccos, arctan) go the other way — ratio in, angle out.</p>
<p style="margin-bottom:0"><b>Worked example:</b> A right triangle has a 60° angle and hypotenuse 12. Find both legs.</p>
<ol><li>Side opposite 30° (adjacent to 60°): 12 × sin(30°) = 12 × ½ = 6</li><li>Side opposite 60°: 12 × sin(60°) = 12 × (√3/2) = 6√3</li><li>Legs: <b>6 and 6√3</b></li></ol>`;
const TRIG_TIPS = `<p style="margin-top:0">Nested under Trigonometry specifically.</p>
<ul><li>Memorize 30-60-90 (1:√3:2) and 45-45-90 (1:1:√2) cold — most early trig problems are one of these two triangles in disguise.</li>
<li>SOH-CAH-TOA — write it down every time until it's automatic.</li>
<li>Word problems (elevation/depression/ramps): draw the triangle first, label opposite/adjacent/hypotenuse relative to the <i>known</i> angle, before writing any ratio.</li>
<li>Leave answers as exact values (5√3) rather than decimals unless a decimal is specifically asked for.</li></ul>`;

const SQFREE=[2,3,5,6,7,10,11,13];
const SQRT_GUIDE = `<p style="margin-top:0">A square root <b>undoes squaring</b>: √x = y means y × y = x. The symbol √ always means the non-negative ("principal") root.</p>
<ul><li><b>Perfect squares</b> (4, 9, 16, 25...) have whole-number roots.</li><li><b>Simplifying a radical</b>: pull out the largest perfect-square factor. √12 = √(4×3) = 2√3.</li><li><b>Combining radicals</b>: only add/subtract when the part under the root matches — 2√5 + 3√5 = 5√5, but 2√5 + 3√7 doesn't simplify further.</li><li><b>Estimating</b>: √40 isn't a perfect square, but 6²=36 and 7²=49, so √40 is between 6 and 7.</li></ul>
<p><b>Common mistake:</b> √(a+b) is <i>not</i> √a + √b — don't split across a plus sign.</p>
<p style="margin-bottom:0"><b>Worked example:</b> Simplify √50.</p>
<ol><li>Find the largest perfect-square factor: 50 = 25 × 2</li><li>√50 = √25 × √2</li><li>√25 = 5, so √50 = <b>5√2</b></li></ol>`;
const SQRT_TIPS = `<p style="margin-top:0">Nested under Square Roots & Radicals specifically.</p>
<ul><li>Memorize perfect squares 1-15² cold — spotting them inside a bigger number is the whole skill.</li>
<li>To simplify, keep dividing by the smallest perfect square (4, then 9, then 25...) that divides evenly, rather than guessing the biggest factor directly.</li>
<li>Radicals combine exactly like variables with like terms — if the radical part doesn't match, they don't combine.</li>
<li>This node directly unblocks the Pythagorean Theorem and Trigonometry "k√3"/"k√2" answers already built — it's the missing link, not a side topic.</li></ul>`;

const FUNC_GUIDE = `<p style="margin-top:0">A <b>function</b> is a rule that assigns exactly one output to each input. <b>f(x)</b> means "the output of function f when the input is x" — it's notation, not f times x.</p>
<ul><li><b>Evaluating</b>: to find f(5), substitute x=5 everywhere x appears, then simplify with order of operations.</li><li><b>Solving backward</b>: if you're given f(x) = some value, set the expression equal to that value and solve for x — this is exactly the equation-solving skill already built, just wearing function notation.</li><li><b>Composition</b>: f(f(x)) means apply f, then apply f again to that result — work inside-out.</li></ul>
<p><b>Common mistake:</b> reading f(x+2) as f(x)+2 — the whole input changes, not just the output.</p>
<p style="margin-bottom:0"><b>Worked example:</b> If f(x) = 3x² − 4, find f(2).</p>
<ol><li>Substitute x=2: f(2) = 3×2² − 4</li><li>Exponent first: 2²=4, so 3×4 − 4</li><li>= 12 − 4 = <b>8</b></li></ol>`;
const FUNC_TIPS = `<p style="margin-top:0">Nested under Precalculus specifically.</p>
<ul><li>Rewrite the whole function with the input substituted before simplifying — don't try to track it in your head.</li>
<li>"Find x given f(x)=N" is a Solving Linear Equations problem wearing a different notation — use that skill directly.</li>
<li>f(x)=x² problems asking for x use Square Roots & Radicals — recognize the connection rather than re-deriving it.</li>
<li>For composition f(f(x)), always work the innermost f first and finish before starting the outer one.</li></ul>`;

const QUAD_GUIDE = `<p style="margin-top:0">A <b>pure quadratic</b> has no x-term — just ax² + c = 0. Isolate x² the same way you'd isolate x in a linear equation (undo addition/subtraction, then undo multiplication/division), then take the square root of both sides.</p>
<ul><li><b>Two solutions:</b> √16 = 4, but x² = 16 has <i>two</i> solutions, x = 4 and x = −4, since both square to 16. This generator always asks for the positive one, but both are real solutions.</li><li><b>Negative right-hand side:</b> x² = −9 has no real solution — a real number squared can never be negative.</li><li>If the result isn't a perfect square, simplify the radical the same way as in Square Roots & Radicals.</li></ul>
<p style="margin-bottom:0"><b>Worked example:</b> Solve 3x² − 2 = 46.</p>
<ol><li>Add 2: 3x² = 48</li><li>Divide by 3: x² = 16</li><li>x = ±√16 = ±4. Positive solution: <b>x = 4</b></li></ol>`;
const QUAD_TIPS = `<p style="margin-top:0">Nested under Algebra specifically — this node, not a separate "Quadratics" bucket.</p>
<ul><li>Treat x² as a single unit while isolating it — don't try to deal with the exponent until it's alone.</li>
<li>Always check: does the isolated x² come out negative? If so, say "no real solution" rather than forcing an answer.</li>
<li>This is deliberately the no-x-term case (ax² + c = 0) — the general ax² + bx + c = 0 case (quadratic formula) is separate, later content.</li></ul>`;

const PF_GUIDE = `<p style="margin-top:0">A <b>prime number</b> has exactly two factors: 1 and itself (2, 3, 5, 7, 11, 13...). Every whole number greater than 1 is either prime or breaks down into a <i>unique</i> product of primes — its prime factorization. Divide repeatedly by the smallest prime that fits until only primes remain.</p>
<ul><li><b>GCF</b> (greatest common factor): multiply each <i>shared</i> prime at its <b>smaller</b> exponent.</li><li><b>LCM</b> (least common multiple): multiply <i>every</i> prime that appears, at its <b>larger</b> exponent.</li><li><b>Perfect square test:</b> a number is a perfect square exactly when every exponent in its prime factorization is even — this is the real reason Square Roots & Radicals' "pull out the largest perfect-square factor" trick works.</li></ul>
<p style="margin-bottom:0"><b>Worked example:</b> Find the prime factorization of 72, and determine whether 72 is a perfect square.</p>
<ol><li>72 = 8 × 9 = (2×2×2) × (3×3) = 2³ × 3²</li><li>Exponents: 3 (odd) and 2 (even) — not all even</li><li>72 is <b>not</b> a perfect square</li></ol>`;
const PF_TIPS = `<p style="margin-top:0">Nested under Arithmetic specifically.</p>
<ul><li>Divide by 2 repeatedly first (easiest to spot), then 3, then 5, then 7...</li>
<li>You only need to test primes up to √N — if nothing up to there divides N, N is prime.</li>
<li>GCF uses the <i>smaller</i> shared exponent; LCM uses the <i>larger</i> exponent of every prime involved — easy to mix up, so write both factorizations side by side before deciding.</li>
<li>This node directly backs Square Roots & Radicals' simplification method and the Pythagorean Theorem/Trigonometry content that leans on it.</li></ul>`;

const SUBJECTS = {
 "Arithmetic — Order of Operations": { guide: ARITH_GUIDE, tips: ARITH_TIPS, templates: {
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
 }},
 "Prime Factorization": { guide: PF_GUIDE, tips: PF_TIPS, templates: {
    easy: [
      ()=>{
        const PRIMES=[2,3,5,7,11,13];
        const p1=PRIMES[ri(0,2)], p2=PRIMES[ri(3,5)];
        const N=p1*p2, small=Math.min(p1,p2), big=Math.max(p1,p2);
        return {expr:`Find the smallest prime factor of ${N}.`, steps:[`${N} = ${small} × ${big}`,`Smallest prime factor: ${small}`], answer:small};
      },
      ()=>{
        const PRIMES=[2,3,5,7,11,13];
        const p=PRIMES[ri(0,2)];
        const e=ri(2,4);
        const N=Math.pow(p,e);
        return {expr:`${N} is a power of a single prime number. How many prime factors does it have, counting repeats?`, steps:[`${N} = ${p}^${e} = ${Array(e).fill(p).join(' × ')}`,`Counting repeats: ${e} factors`], answer:e};
      }
    ],
    medium: [
      ()=>{
        const PRIMES=[2,3,5,7,11,13];
        const p1=PRIMES[ri(0,2)], p2=PRIMES[ri(3,5)];
        const a1=ri(1,3), a2=ri(1,3);
        const N=Math.pow(p1,a1)*Math.pow(p2,a2);
        const askFirst=ri(0,1);
        const askPrime=askFirst?p1:p2, askAns=askFirst?a1:a2;
        return {expr:`In the prime factorization of ${N}, what is the exponent of ${askPrime}?`, steps:[`${N} = ${p1}^${a1} × ${p2}^${a2}`,`Exponent of ${askPrime}: ${askAns}`], answer:askAns};
      },
      ()=>{
        const PRIMES=[2,3,5,7,11,13];
        const shared=PRIMES[ri(0,1)], onlyA=PRIMES[ri(2,3)], onlyB=PRIMES[ri(4,5)];
        const ea=ri(1,2), eb=ri(1,2);
        const A=Math.pow(shared,ea)*onlyA, B=Math.pow(shared,eb)*onlyB;
        const gcf=Math.pow(shared,Math.min(ea,eb));
        return {expr:`Using prime factorization, find the GCF of ${A} and ${B}.`, steps:[`${A} = ${shared}^${ea} × ${onlyA}`,`${B} = ${shared}^${eb} × ${onlyB}`,`Shared prime ${shared}, smaller exponent ${Math.min(ea,eb)}`,`GCF = ${shared}^${Math.min(ea,eb)} = ${gcf}`], answer:gcf};
      },
      ()=>{
        const PRIMES=[2,3,5,7,11,13];
        const shared=PRIMES[ri(0,1)], onlyA=PRIMES[ri(2,3)], onlyB=PRIMES[ri(4,5)];
        const ea=ri(1,2), eb=ri(1,2);
        const A=Math.pow(shared,ea)*onlyA, B=Math.pow(shared,eb)*onlyB;
        const lcm=Math.pow(shared,Math.max(ea,eb))*onlyA*onlyB;
        return {expr:`Using prime factorization, find the LCM of ${A} and ${B}.`, steps:[`${A} = ${shared}^${ea} × ${onlyA}`,`${B} = ${shared}^${eb} × ${onlyB}`,`LCM uses the highest power of each prime present: ${shared}^${Math.max(ea,eb)} × ${onlyA} × ${onlyB}`,`LCM = ${lcm}`], answer:lcm};
      }
    ],
    hard: [
      ()=>{
        const PRIMES=[2,3,5,7,11,13];
        const p1=PRIMES[ri(0,2)], p2=PRIMES[ri(3,5)];
        const a1=ri(1,3)*2, a2=ri(1,3)*2;
        const root=Math.pow(p1,a1/2)*Math.pow(p2,a2/2);
        return {expr:`A number's prime factorization is ${p1}^${a1} × ${p2}^${a2}. This is a perfect square — find its square root.`, steps:[`All exponents are even, confirming it's a perfect square`,`√(${p1}^${a1} × ${p2}^${a2}) = ${p1}^${a1/2} × ${p2}^${a2/2}`,`= ${root}`], answer:root};
      },
      ()=>{
        const PRIMES=[2,3,5,7,11,13];
        const p1=PRIMES[ri(0,2)], p2=PRIMES[ri(3,5)];
        const a1even=ri(1,3)*2;
        const a2odd=ri(1,3)*2-1;
        return {expr:`A number's prime factorization is ${p1}^${a1even} × ${p2}^${a2odd}. How many more factors of ${p2} must be multiplied in to make it a perfect square?`, steps:[`${p1}'s exponent (${a1even}) is already even — fine`,`${p2}'s exponent (${a2odd}) is odd — needs one more to become even`,`Answer: 1`], answer:1};
      },
      ()=>{
        const PRIMES=[2,3,5,7,11,13];
        const shared=PRIMES[ri(0,1)], onlyA=PRIMES[ri(2,3)], onlyB=PRIMES[ri(4,5)];
        const ea=ri(1,2), eb=ri(1,2);
        const A=Math.pow(shared,ea)*onlyA, B=Math.pow(shared,eb)*onlyB;
        const gcf=Math.pow(shared,Math.min(ea,eb));
        const lcmViaIdentity=(A*B)/gcf;
        return {expr:`GCF(${A}, ${B}) = ${gcf}. Using the identity GCF × LCM = product of the two numbers, find LCM(${A}, ${B}).`, steps:[`GCF × LCM = ${A} × ${B} = ${A*B}`,`LCM = ${A*B} ÷ ${gcf} = ${lcmViaIdentity}`], answer:lcmViaIdentity};
      }
    ]
  }},
 "Algebra — Quadratic Equations": { guide: QUAD_GUIDE, tips: QUAD_TIPS, templates: {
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
  }},
 "Algebra": { guide: ALG_GUIDE, tips: ALG_TIPS, templates: {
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
 }},
 "Geometry": { guide: GEO_GUIDE, tips: GEO_TIPS, templates: {
 easy: [
 ()=>{const l=ri(4,15),w=ri(3,12);return {expr:`A rectangle is ${l} cm long and ${w} cm wide. Find its area (cm²).`,steps:[`A = l × w`,`A = ${l} × ${w} = ${l*w} cm²`],answer:l*w};},
 ()=>{const l=ri(4,15),w=ri(3,12);return {expr:`A rectangle is ${l} cm by ${w} cm. Find its perimeter (cm).`,steps:[`P = 2(l + w)`,`P = 2(${l} + ${w}) = 2 × ${l+w} = ${2*(l+w)} cm`],answer:2*(l+w)};},
 ()=>{const a=ri(20,80),s=ri(0,1),t=s?180:90;return {expr:`Two angles are ${s?'supplementary':'complementary'}. One measures ${a}°. Find the other (degrees).`,steps:[`${s?'Supplementary':'Complementary'} angles sum to ${t}°`,`${t} − ${a} = ${t-a}°`],answer:t-a};}
 ],
 medium: [
 ()=>{const a=ri(30,80),b=ri(30,80);return {expr:`A triangle has angles ${a}° and ${b}°. Find the third angle (degrees).`,steps:[`Angles in a triangle sum to 180°`,`180 − ${a} − ${b} = ${180-a-b}°`],answer:180-a-b};},
 ()=>{const b=2*ri(2,10),h=ri(3,14);return {expr:`A triangle has base ${b} cm and height ${h} cm. Find its area (cm²).`,steps:[`A = ½ × b × h`,`A = ½ × ${b} × ${h} = ${b/2} × ${h} = ${b*h/2} cm²`],answer:b*h/2};},
 ()=>{const[a,b,c]=tri();return {expr:`A right triangle has legs ${a} and ${b}. Find the hypotenuse.`,steps:[`a² + b² = c²`,`${a}² + ${b}² = ${a*a} + ${b*b} = ${c*c}`,`c = √${c*c} = ${c}`],answer:c};},
 ()=>{const r=ri(2,12);return {expr:`A circle has radius ${r} cm. Its area is A = ?π cm². Enter the number that multiplies π.`,steps:[`A = πr²`,`A = π × ${r}² = ${r*r}π cm²`],answer:r*r};}
 ],
 hard: [
 ()=>{const p=ri(3,10),q=p+2*ri(1,5),h=ri(2,12);return {expr:`A trapezoid has parallel sides ${p} cm and ${q} cm and height ${h} cm. Find its area (cm²).`,steps:[`A = ½(b₁ + b₂) × h`,`A = ½(${p} + ${q}) × ${h} = ${(p+q)/2} × ${h} = ${(p+q)/2*h} cm²`],answer:(p+q)/2*h};},
 ()=>{const n=[3,4,5,6,8,9,10,12][ri(0,7)];return {expr:`Find each interior angle of a regular polygon with ${n} sides (degrees).`,steps:[`Sum = (n − 2) × 180 = ${(n-2)*180}°`,`Each angle = ${(n-2)*180} ÷ ${n} = ${(n-2)*180/n}°`],answer:(n-2)*180/n};},
 ()=>{const[a,b,c]=tri();return {expr:`A rectangle is ${a} cm by ${b} cm. Find the length of its diagonal (cm).`,steps:[`The diagonal splits the rectangle into two right triangles`,`d² = ${a}² + ${b}² = ${a*a+b*b}`,`d = √${c*c} = ${c} cm`],answer:c};},
 ()=>{const[a,b,c]=tri();return {expr:`A right triangle has hypotenuse ${c} and one leg ${a}. Find the other leg.`,steps:[`b² = c² − a²`,`b² = ${c*c} − ${a*a} = ${b*b}`,`b = √${b*b} = ${b}`],answer:b};},
 ()=>{const r=ri(2,8),h=ri(2,12);return {expr:`A cylinder has radius ${r} cm and height ${h} cm. Its volume is V = ?π cm³. Enter the number that multiplies π.`,steps:[`V = πr²h`,`V = π × ${r}² × ${h} = ${r*r*h}π cm³`],answer:r*r*h};}
 ]
 }},
 "Trigonometry": { guide: TRIG_GUIDE, tips: TRIG_TIPS, templates: {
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
 }},
 "Square Roots & Radicals": { guide: SQRT_GUIDE, tips: SQRT_TIPS, templates: {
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
 }},
 "Precalculus": { guide: FUNC_GUIDE, tips: FUNC_TIPS, templates: {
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
 }},
};
["Calculus","Linear algebra","Discrete mathematics","Probability","Statistics","Number theory","Abstract algebra","Real analysis","Complex analysis","Differential equations","Numerical mathematics","Mathematical logic","Optimization","Applied mathematics","Mathematical research"].forEach(s=>SUBJECTS[s]={guide:null,tips:null,templates:null});

const subjSel = document.getElementById('subject');
Object.keys(SUBJECTS).forEach(s=>{const o=document.createElement('option');o.textContent=s;subjSel.appendChild(o);});

function refreshSubject(){
 const s = subjSel.value, info = SUBJECTS[s];
 document.getElementById('subjLabel').textContent = s;
 document.getElementById('guideCard').innerHTML = info.guide || `<p style="margin:0">Rule set for ${s} isn't written yet — Arithmetic, Prime Factorization, Algebra, Algebra — Quadratic Equations, Geometry, Trigonometry, Square Roots & Radicals and Precalculus are live so far.</p>`;
 document.getElementById('tipsCard').innerHTML = info.tips || `<p style="margin:0">Speed techniques for ${s} land here once its generator is built.</p>`;
 document.getElementById('subjectNotice').classList.toggle('hidden', !!info.templates);
}
subjSel.addEventListener('change', refreshSubject);

function pick(diff){
 const info = SUBJECTS[subjSel.value];
 if(!info.templates) return null;
 if(diff==='mixed'){const pool=['easy','medium','hard'];diff=pool[ri(0,2)];}
 const arr=info.templates[diff];return arr[ri(0,arr.length-1)]();
}
function setMode(m){
 document.getElementById('genPanel').classList.toggle('hidden', m!=='gen');
 document.getElementById('testPanel').classList.toggle('hidden', m!=='test');
 document.getElementById('tabGen').setAttribute('aria-selected', m==='gen');
 document.getElementById('tabTest').setAttribute('aria-selected', m==='test');
}
let lastSet=[];
function generate(){
 if(!SUBJECTS[subjSel.value].templates){ document.getElementById('probList').innerHTML=''; return; }
 const diff=document.getElementById('diff').value, n=+document.getElementById('count').value;
 lastSet=Array.from({length:n},()=>pick(diff));
 const list=document.getElementById('probList'); list.innerHTML='';
 lastSet.forEach((p,i)=>{
 const div=document.createElement('div'); div.className='prob';
 div.innerHTML=`<div class="expr">${i+1}. ${p.expr}</div><details><summary>Show steps & answer</summary><ol>${p.steps.map(s=>`<li>${s}</li>`).join('')}</ol><p><b>Answer: ${p.answer}</b></p></details>`;
 list.appendChild(div);
 });
}
document.getElementById('timerOn').addEventListener('change',e=>{document.getElementById('timerMin').disabled=!e.target.checked;});
let testSet=[], testAnswers=[], timerId=null, timeLeft=0;
function startTest(){
 const info = SUBJECTS[subjSel.value];
 if(!info.templates){ alert("This subject's generator is not built yet."); return; }
 const sub=a=>[...a].sort(()=>Math.random()-.5).slice(0,3).map(f=>f());
 testSet=[...sub(info.templates.easy),...sub(info.templates.medium),...sub(info.templates.hard)];
 testAnswers=new Array(testSet.length).fill('');
 const list=document.getElementById('testList'); list.innerHTML='';
 testSet.forEach((p,i)=>{
 const div=document.createElement('div'); div.className='prob';
 div.innerHTML=`<div class="expr">${i+1}. ${p.expr} → <input type="number" style="width:80px" oninput="testAnswers[${i}]=this.value"></div>`;
 list.appendChild(div);
 });
 document.getElementById('submitTest').classList.remove('hidden');
 document.getElementById('result').innerHTML='';
 if(document.getElementById('timerOn').checked){
 timeLeft=(+document.getElementById('timerMin').value)*60;
 clearInterval(timerId);
 timerId=setInterval(()=>{
 timeLeft--; const m=Math.floor(timeLeft/60),s=timeLeft%60;
 document.getElementById('clock').textContent=`${m}:${String(s).padStart(2,'0')}`;
 if(timeLeft<=0){clearInterval(timerId);finishTest();}
 },1000);
 } else document.getElementById('clock').textContent='';
}
function finishTest(){
 clearInterval(timerId);
 let correct=0;
 testSet.forEach((p,i)=>{ if(+testAnswers[i]===p.answer) correct++; });
 const pct=Math.round(100*correct/testSet.length);
 let rec = pct>=85 ? 'Hard' : pct>=55 ? 'Medium' : 'Easy';
 document.getElementById('result').innerHTML=`<div class="card"><b>${correct} / ${testSet.length} correct (${pct}%)</b><br>Recommended starting difficulty: <b>${rec}</b></div>`;
}
let dl=null;
if (typeof claude !== 'undefined' && claude && typeof claude.use === 'function') {
 claude.use('downloads').then(d=>{ dl=d; }).catch(()=>{ dl=null; });
}
async function exportPdf(kind){
 const set = kind==='practice' ? lastSet : testSet;
 if(!set.length){ alert('Generate a set first.'); return; }
 if(!window.jspdf || typeof window.jspdf.jsPDF !== 'function'){
  alert('PDF engine is unavailable. Check the jsPDF CDN and try again.');
  return;
 }
 const { jsPDF } = window.jspdf;
 const doc = new jsPDF();
 const cl=t=>String(t).replace(/−/g,'-').replace(/→/g,'->').replace(/π/g,'pi').replace(/√/g,'sqrt').replace(/₁/g,'1').replace(/₂/g,'2');
 let y=15;
 const put=(t,sz)=>{doc.setFontSize(sz);doc.splitTextToSize(cl(t),180).forEach(l=>{if(y>278){doc.addPage();y=15;}doc.text(l,14,y);y+=sz*0.45+2;});};
 put(`Mathematics Workbook — ${subjSel.value}`,14); y+=3;
 set.forEach((p,i)=>put(`${i+1}. ${p.expr}`,11));
 doc.addPage(); y=15; put('Answer key',13); y+=2;
 set.forEach((p,i)=>{ put(`${i+1}. ${p.expr} -> ${p.answer}`,10); p.steps.forEach(t=>put(' '+t,10)); });
 const blob = doc.output('blob');
 if(dl){ try{ await dl.save({filename:'math-workbook.pdf', data:blob}); }catch(e){ doc.save('math-workbook.pdf'); } }
 else doc.save('math-workbook.pdf');
}
refreshSubject();
generate();
