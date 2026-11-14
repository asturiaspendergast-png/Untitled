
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
 ()=>{const k=ri(2,10);return {expr:`A 30-60-90 triangle's shorter leg (opposite 30°) is ${k}. Its longer leg (opposite 60°) equals k√3 — find k.`,steps:[`Longer leg = shorter leg × √3`,`longer = ${k} × √3, so k = ${k}`],answer:k};},
 ()=>{const k=ri(2,10);return {expr:`A 45-45-90 triangle has each leg equal to ${k}. Its hypotenuse equals k√2 — find k.`,steps:[`Hypotenuse = leg × √2`,`hypotenuse = ${k} × √2, so k = ${k}`],answer:k};},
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


/* ===== v2: leak fixes + missing subject generator packs ===== */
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


for (const [subj, tpl] of Object.entries(EXTRA_TEMPLATES)) {
  if (SUBJECTS[subj]) SUBJECTS[subj].templates = tpl;
}

const LEAK_FIXES = {
  "Trigonometry": {
    medium: {
      0: () => { const k = ri(2, 10); return { expr: `A 30-60-90 triangle's shorter leg (opposite 30°) is ${k}. How long is the longer leg, to the nearest whole number?`, steps: [`Longer leg = shorter leg × √3`, `${k} × √3 ≈ ${(k * Math.sqrt(3)).toFixed(3)}`, `Rounded: ${Math.round(k * Math.sqrt(3))}`], answer: Math.round(k * Math.sqrt(3)) }; },
      1: () => { const k = ri(2, 10); return { expr: `A 45-45-90 triangle has each leg equal to ${k}. How long is the hypotenuse, to the nearest hundredth?`, steps: [`Hypotenuse = leg × √2`, `${k} × √2 ≈ ${(k * Math.sqrt(2)).toFixed(4)}`, `Rounded: ${Math.round(k * Math.sqrt(2) * 100) / 100}`], answer: Math.round(k * Math.sqrt(2) * 100) / 100 }; },
    },
    hard: {
      1: () => { const k = ri(2, 10); return { expr: `A tree casts a ${k} m shadow when the sun's angle of elevation is 60°. How tall is the tree, to the nearest whole metre?`, steps: [`tan(60°) = height ÷ shadow = √3`, `height = ${k} × √3 ≈ ${(k * Math.sqrt(3)).toFixed(3)}`, `Rounded: ${Math.round(k * Math.sqrt(3))}`], answer: Math.round(k * Math.sqrt(3)) }; },
      2: () => { const k = ri(2, 10), H = 2 * k; return { expr: `A ${H} m ramp makes a 30° angle with the ground. How far does it reach horizontally, to the nearest whole metre?`, steps: [`cos(30°) = adjacent ÷ hypotenuse = √3/2`, `adjacent = ${H} × √3/2 ≈ ${(H * Math.sqrt(3) / 2).toFixed(3)}`, `Rounded: ${Math.round(H * Math.sqrt(3) / 2)}`], answer: Math.round(H * Math.sqrt(3) / 2) }; },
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

/* ===== end v2 additions ===== */


/* ===== v3: additional subjects ===== */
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

/* ===== end v3 additions ===== */

const subjSel = document.getElementById('subject');
Object.keys(SUBJECTS).forEach(s=>{const o=document.createElement('option');o.textContent=s;subjSel.appendChild(o);});

function refreshSubject(){
 const s = subjSel.value, info = SUBJECTS[s];
 document.getElementById('subjLabel').textContent = s;
 document.getElementById('guideCard').innerHTML = info.guide || `<p style="margin:0">Rule set for ${s} is not available.</p>`;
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
 if(!info.templates){ alert("This subject has no generator."); return; }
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
