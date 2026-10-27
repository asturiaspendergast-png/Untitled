
(function(root,factory){if(typeof module==='object'&&module.exports){module.exports=factory()}else{root.MG=factory()}})(typeof self!=='undefined'?self:this,function(){
'use strict';
const MINUS='\u2212';
function mulberry32(a){return function(){a|=0;a=a+0x6D2B79F5|0;let t=Math.imul(a^a>>>15,1|a);t=t+Math.imul(t^t>>>7,61|t)^t;return((t^t>>>14)>>>0)/4294967296}}
function hashStr(s){let h=2166136261>>>0;s=String(s);for(let i=0;i<s.length;i++){h^=s.charCodeAt(i);h=Math.imul(h,16777619)>>>0}return h>>>0}
function RNG(seed){const f=mulberry32(seed>>>0);const g={f,
 int(a,b){return a+Math.floor(f()*(b-a+1))},
 pick(a){return a[Math.floor(f()*a.length)]},
 chance(p){return f()<p},
 sign(){return f()<.5?-1:1},
 nz(a,b){let x;do{x=g.int(a,b)}while(x===0);return x},
 shuffle(a){a=a.slice();for(let i=a.length-1;i>0;i--){const j=Math.floor(f()*(i+1));const t=a[i];a[i]=a[j];a[j]=t}return a},
 sample(a,n){return g.shuffle(a).slice(0,n)}};return g}
const gcd=(a,b)=>{a=Math.abs(a);b=Math.abs(b);while(b){const t=a%b;a=b;b=t}return a};
const lcm=(a,b)=>a/gcd(a,b)*b;
const fr=(n,d=1)=>{if(d<0){n=-n;d=-d}const g=gcd(n,d)||1;return[n/g,d/g]};
const fadd=(a,b)=>fr(a[0]*b[1]+b[0]*a[1],a[1]*b[1]);
const fsub=(a,b)=>fr(a[0]*b[1]-b[0]*a[1],a[1]*b[1]);
const fmul=(a,b)=>fr(a[0]*b[0],a[1]*b[1]);
const fdiv=(a,b)=>fr(a[0]*b[1],a[1]*b[0]);
const fcmp=(a,b)=>a[0]*b[1]-b[0]*a[1];
const N=n=>{const a=Math.abs(n);const s=a>=10000?a.toLocaleString('en-US'):String(a);return(n<0?MINUS:'')+s};
const NP=n=>n<0?'('+N(n)+')':N(n);
const F=(n,d)=>`<span class="fr"><span>${n}</span><span>${d}</span></span>`;
const FX=a=>a[1]===1?N(a[0]):(a[0]<0?MINUS:'')+F(Math.abs(a[0]),a[1]);
const sup=x=>`<sup>${x}</sup>`;
const sub=x=>`<sub>${x}</sub>`;
const V=v=>`<i>${v}</i>`;
const RAD=(x,i)=>`<span class="rad">${i?`<sup class="ri">${i}</sup>`:''}\u221A<span class="rr">${x}</span></span>`;
const MXN=(w,r,q)=>`<span class="mn">${w}${F(r,q)}</span>`;
const MAT=(rows,det)=>`<span class="mx${det?' det':''}" style="--c:${rows[0].length}">${rows.map(r=>r.map(c=>`<span>${c}</span>`).join('')).join('')}</span>`;
const VEC=a=>'\u27E8'+a.map(N).join(', ')+'\u27E9';
const W=(a,tag)=>({a,tag});
function P(q,a,o){o=o||{};return{q,a,n:o.n,dp:o.dp||0,w:o.w||[],chk:o.chk}}
const plain=h=>String(h).replace(/<span class="fr"><span>([^<]*)<\/span><span>([^<]*)<\/span><\/span>/g,'($1/$2)').replace(/<\/span><span>/g,',').replace(/<[^>]+>/g,'').replace(/&lt;/g,'<').replace(/&gt;/g,'>').replace(/&nbsp;|\u00a0|\u2009/g,' ').replace(/\s+/g,' ').trim();
function decStr(v,dp,trim){if(trim===undefined)trim=true;const neg=v<0;let s=String(Math.abs(v));if(dp>0){s=s.padStart(dp+1,'0');s=s.slice(0,-dp)+'.'+s.slice(-dp);if(trim)s=s.replace(/\.?0+$/,'')}return(neg?MINUS:'')+s}
function term(c,p,v,first){if(!c)return'';const a=Math.abs(c);let b;if(p===0)b=String(a);else b=(a===1?'':String(a))+V(v||'x')+(p===1?'':sup(p));return first?(c<0?MINUS:'')+b:(c<0?' '+MINUS+' ':' + ')+b}
function poly(cs,v){let s='';const n=cs.length-1;cs.forEach((c,i)=>{s+=term(c,n-i,v,s==='')});return s||'0'}
const pev=(cs,x)=>cs.reduce((a,c)=>a*x+c,0);
function pmul(A,B){const r=new Array(A.length+B.length-1).fill(0);A.forEach((a,i)=>B.forEach((b,j)=>{r[i+j]+=a*b}));return r}
const bin=(p,v)=>'('+poly([1,p],v)+')';
const linX=(a,b)=>poly([a,b]);
function simpRad(n){for(let k=Math.floor(Math.sqrt(n));k>=1;k--){if(n%(k*k)===0)return[k,n/(k*k)]}return[1,n]}
function radHtml(o,i,idx){if(i===1)return N(o);return(o===1?'':N(o))+RAD(i,idx)}
const ev=s=>Function('"use strict";return ('+s.replace(/\u00d7/g,'*').replace(/\u00f7/g,'/').replace(/\u2212/g,'-').replace(/\^/g,'**')+')')();
const dispE=s=>s.replace(/\^(\d+)/g,(m,e)=>sup(e));
const tpl=(t,vals)=>t.replace(/\{(\w)\}/g,(m,k)=>NP(vals[k]));
function numCands(n,g,dp){const s=dp?Math.pow(10,dp):1;const base=[n+1,n-1,n+2,n-2,n+10,n-10,-n,n*2,n*10];if(dp)base.push(n+s,n-s);if(n%2===0&&n!==0)base.push(n/2);if(n%10===0&&n!==0)base.push(n/10);if(Math.abs(n)>=10&&Number.isInteger(n)){const t=String(Math.abs(n)).split('');const x=t[0];t[0]=t[t.length-1];t[t.length-1]=x;const v=+t.join('');base.push(n<0?-v:v)}return g.shuffle(base).filter(v=>Number.isFinite(v)&&Number.isInteger(v)&&v!==n)}
const fmtN=(v,dp)=>dp?decStr(v,dp):N(v);
function mcOptions(p,g,want){want=want||4;const seen=new Set([plain(p.a)]);const wr=[];const add=(a,tag)=>{const k=plain(a);if(seen.has(k))return;seen.add(k);wr.push({a,k,tag:tag||''})};
 for(const w of p.w)add(w.a!==undefined?w.a:w,w.tag);
 if(p.n!==undefined&&wr.length<want+1)for(const v of numCands(p.n,g,p.dp)){if(wr.length>=want+1)break;add(fmtN(v,p.dp),'slip')}
 if(wr.length<2)return null;
 return g.shuffle([{a:p.a,k:plain(p.a),tag:'',ok:true}].concat(g.shuffle(wr).slice(0,want-1)))}
const BANDS=[];const G={};
function band(id,n,core){BANDS.push({id,n,core:core!==false,skills:[]});return BANDS.length-1}
function def(id,b,name,gen,pl){G[id]={id,band:b,name,gen,pl:pl!==false};BANDS[b].skills.push(id)}
const b0=band('A1','Whole-number facts'),b1=band('A2','Multi-digit arithmetic'),b2=band('A3','Fractions'),b3=band('A4','Decimals, percents & ratios'),b4=band('B1','Integers & pre-algebra'),b5=band('C1','Geometry I: measurement & angles'),b6=band('B2','Linear equations & inequalities'),b7=band('B3','Systems & polynomials'),b8=band('C2','Geometry II: Pythagoras & coordinates'),b9=band('B4','Quadratics, radicals & functions'),b10=band('B5','Advanced algebra: logs, sequences, complex numbers'),b11=band('C4','Trigonometry'),b12=band('D1','Calculus I: limits & derivatives'),b13=band('D2','Calculus II: integrals'),b14=band('D3','Linear algebra'),b15=band('E','Statistics & probability',false),b16=band('F','Discrete math & logic',false);

// ================= distractor helpers =================
function fracW(n,d,g,want){want=want||4;const raw=[[d,n],[n+1,d],[n>1?n-1:n+2,d],[n,d+1],[n,d>1?d-1:d+2],[n+d,d],[n,d+n]];const seen=new Set([`${n}/${d}`]);const out=[];for(const [a,b] of g.shuffle(raw)){if(b<=0)continue;const [ra,rb]=fr(a,b);const k=`${ra}/${rb}`;if(seen.has(k))continue;seen.add(k);out.push({a:rb===1?N(ra):F(ra,rb)});if(out.length>=want)break}return out}
function listW(correct,pool,g,fmt,want){want=want||4;fmt=fmt||(x=>String(x));const seen=new Set([String(correct)]);const out=[];for(const v of g.shuffle(pool)){const k=String(v);if(seen.has(k))continue;seen.add(k);out.push({a:fmt(v)});if(out.length>=want)break}return out}
function strW(correct,cands){const seen=new Set([correct]);const out=[];for(const c of cands){if(seen.has(c))continue;seen.add(c);out.push({a:c})}return out}

// ================= A1 : Whole-number facts =================
def('a1_add',b0,'Addition facts',function(g){const a=g.int(2,20),b=g.int(2,20),s=a+b;return P(`${N(a)} + ${N(b)} = ?`,N(s),{n:s})});
def('a1_sub',b0,'Subtraction facts',function(g){const a=g.int(6,30),b=g.int(2,a-1),d=a-b;return P(`${N(a)} ${MINUS} ${N(b)} = ?`,N(d),{n:d})});
def('a1_mul',b0,'Multiplication facts',function(g){const a=g.int(2,12),b=g.int(2,12),p=a*b;return P(`${N(a)} \u00D7 ${N(b)} = ?`,N(p),{n:p})});
def('a1_div',b0,'Division facts',function(g){const d=g.int(2,12),q=g.int(2,12),n=d*q;return P(`${N(n)} \u00F7 ${N(d)} = ?`,N(q),{n:q})});

// ================= A2 : Multi-digit arithmetic =================
def('a2_addcol',b1,'Column addition',function(g){const a=g.int(120,895),b=g.int(120,895),s=a+b;return P(`${N(a)} + ${N(b)} = ?`,N(s),{n:s})});
def('a2_subcol',b1,'Column subtraction (borrowing)',function(g){const a=g.int(1000,9899),b=g.int(150,a-100),d=a-b;return P(`${N(a)} ${MINUS} ${N(b)} = ?`,N(d),{n:d})});
def('a2_mul2',b1,'2-digit \u00D7 1-digit multiplication',function(g){const a=g.int(12,89),b=g.int(3,9),p=a*b;return P(`${N(a)} \u00D7 ${N(b)} = ?`,N(p),{n:p})});
def('a2_div1',b1,'Division (exact, multi-digit)',function(g){const d=g.int(3,9),q=g.int(12,99),n=d*q;return P(`${N(n)} \u00F7 ${N(d)} = ?`,N(q),{n:q})});

// ================= A3 : Fractions =================
def('a3_simplify',b2,'Simplify a fraction',function(g){let n0=g.int(2,8),d0=g.int(n0+1,12);[n0,d0]=fr(n0,d0);const k=g.int(2,6);return P(`Write in lowest terms: ${F(n0*k,d0*k)}`,F(n0,d0),{w:fracW(n0,d0,g)})});
def('a3_addlike',b2,'Add fractions (same denominator)',function(g){const d=g.int(5,12),n1=g.int(1,d-1),n2=g.int(1,d-1),[rn,rd]=fr(n1+n2,d);return P(`${F(n1,d)} + ${F(n2,d)} = ?`,FX([rn,rd]),{w:fracW(rn,rd,g)})});
def('a3_addunlike',b2,'Add fractions (different denominators)',function(g){const d1=g.pick([2,3,4,5,6]),d2=g.pick([2,3,4,5,6].filter(x=>x!==d1)),n1=g.int(1,d1-1),n2=g.int(1,d2-1),[rn,rd]=fr(n1*d2+n2*d1,d1*d2);return P(`${F(n1,d1)} + ${F(n2,d2)} = ?`,FX([rn,rd]),{w:fracW(rn,rd,g)})});
def('a3_mul',b2,'Multiply fractions',function(g){const n1=g.int(1,7),d1=g.int(n1+1,9),n2=g.int(1,7),d2=g.int(n2+1,9),[rn,rd]=fmul(fr(n1,d1),fr(n2,d2));return P(`${F(n1,d1)} \u00D7 ${F(n2,d2)} = ?`,FX([rn,rd]),{w:fracW(rn,rd,g)})});
def('a3_mixed',b2,'Improper fraction to mixed number',function(g){const whole=g.int(1,6),d=g.int(2,9);let r=g.int(1,d-1);const n=whole*d+r;const[rr,rd]=fr(r,d);const mk=(w,rn,rdn)=>MXN(w,rn,rdn);const correct=mk(whole,rr,rd);const cands=[mk(whole+1,rr,rd),mk(whole>1?whole-1:whole+2,rr,rd),mk(whole,rr,rd+1)];if(rd>2)cands.push(mk(whole,rr+1>=rd?1:rr+1,rd));return P(`Write as a mixed number: ${F(n,d)}`,correct,{w:g.shuffle(cands)})});

// ================= A4 : Decimals, percents & ratios =================
def('a4_decadd',b3,'Add decimals',function(g){const v1=g.int(10,899),v2=g.int(10,899),s=v1+v2;return P(`${decStr(v1,1)} + ${decStr(v2,1)} = ?`,decStr(s,1),{n:s,dp:1})});
def('a4_decsub',b3,'Subtract decimals',function(g){const v1=g.int(200,999),v2=g.int(10,v1-10),d=v1-v2;return P(`${decStr(v1,1)} ${MINUS} ${decStr(v2,1)} = ?`,decStr(d,1),{n:d,dp:1})});
def('a4_percentof',b3,'Percent of a number',function(g){const p=g.pick([1,2,4,5,10,20,25,50]),factor=100/p,m=g.int(2,9),base=factor*m;return P(`Find ${p}% of ${N(base)}.`,N(m),{n:m})});
def('a4_percentwhat',b3,'What percent is it',function(g){const p=g.pick([1,2,4,5,10,20,25,50]),factor=100/p,m=g.int(2,9),base=factor*m,part=m;const others=g.shuffle([1,2,4,5,10,20,25,50,75].filter(x=>x!==p)).slice(0,4).map(x=>({a:`${x}%`}));return P(`${N(part)} is what percent of ${N(base)}?`,`${p}%`,{w:others})});
def('a4_ratio',b3,'Simplify a ratio',function(g){let a=g.int(2,10),b=g.int(a+1,15);const[ra,rb]=fr(a,b);const k=g.int(2,5);const fmt=([x,y])=>`${N(x)}:${N(y)}`;return P(`Simplify the ratio ${N(ra*k)}:${N(rb*k)}`,fmt([ra,rb]),{w:listW(`${ra}:${rb}`,[[rb,ra],[ra+1,rb],[ra,rb+1],[ra+1,rb+1]],g,fmt)})});

// ================= B1 : Integers & pre-algebra =================
def('b1_intaddsub',b4,'Signed integer add/subtract',function(g){const a=g.int(-20,20),b=g.int(-20,20),op=g.pick(['+','-']),s=op==='+'?a+b:a-b;return P(`${NP(a)} ${op==='+'?'+':MINUS} ${NP(b)} = ?`,N(s),{n:s})});
def('b1_intmul',b4,'Signed integer multiply',function(g){const a=g.nz(-12,12),b=g.nz(-12,12),p=a*b;return P(`${NP(a)} \u00D7 ${NP(b)} = ?`,N(p),{n:p})});
def('b1_orderops',b4,'Order of operations',function(g){const a=g.int(2,9),b=g.int(2,9),c=g.int(2,9),paren=g.chance(.5);const val=paren?(a+b)*c:a+b*c;const q=paren?`(${a} + ${b}) \u00D7 ${c} = ?`:`${a} + ${b} \u00D7 ${c} = ?`;return P(q,N(val),{n:val})});
def('b1_evaluate',b4,'Evaluate an expression',function(g){const m=g.nz(-9,9),k=g.int(-9,9),x=g.nz(-6,6),val=m*x+k;return P(`Evaluate ${term(m,1,'x',true)}${term(k,0,'x',false)} when ${V('x')} = ${NP(x)}.`,N(val),{n:val})});
def('b1_onestep',b4,'One-step equation',function(g){const isAdd=g.chance(.5);const fmtX=v=>`${V('x')} = ${N(v)}`;if(isAdd){const x=g.int(-15,15),k=g.int(-15,15),rhs=x+k;const pool=[x+1,x-1,x+2,x-2,-x,rhs].filter(v=>v!==x);return P(`Solve for ${V('x')}: ${V('x')}${term(k,0,'x',false)} = ${N(rhs)}`,fmtX(x),{w:listW(x,pool,g,fmtX)})}else{const m=g.nz(-9,9),x=g.nz(-8,8),rhs=m*x;const pool=[x+1,x-1,x+2,-x,rhs].filter(v=>v!==x);return P(`Solve for ${V('x')}: ${N(m)}${V('x')} = ${N(rhs)}`,fmtX(x),{w:listW(x,pool,g,fmtX)})}});

// ================= C1 : Geometry I =================
def('c1_rectperim',b5,'Perimeter of a rectangle',function(g){const l=g.int(4,20),w=g.int(3,15),p=2*(l+w);return P(`A rectangle has length ${N(l)} and width ${N(w)}. Find its perimeter.`,N(p),{n:p})});
def('c1_rectarea',b5,'Area of a rectangle',function(g){const l=g.int(4,20),w=g.int(3,15),a=l*w;return P(`A rectangle has length ${N(l)} and width ${N(w)}. Find its area.`,N(a),{n:a})});
def('c1_triarea',b5,'Area of a triangle',function(g){const base=g.pick([4,6,8,10,12,14,16,18,20]),h=g.pick([3,5,7,9,11]),a=(base*h)/2;return P(`A triangle has base ${N(base)} and height ${N(h)}. Find its area.`,N(a),{n:a})});
def('c1_triangle_angle',b5,'Triangle angle sum',function(g){const a=g.int(30,110),b=g.int(30,180-a-30),c=180-a-b;const fmt=v=>`${N(v)}\u00B0`;const pool=[c+5,c-5,c+10,c-10,a,b].filter(v=>v!==c&&v>0&&v<180);return P(`Two angles of a triangle measure ${N(a)}\u00B0 and ${N(b)}\u00B0. Find the third angle.`,fmt(c),{w:listW(c,pool,g,fmt)})});

// ================= B2 : Linear equations & inequalities =================
def('b2_twostep',b6,'Two-step equation',function(g){const m=g.nz(-9,9),x=g.int(-10,10),k=g.int(-15,15),rhs=m*x+k;const fmt=v=>`${V('x')} = ${N(v)}`;const pool=[x+1,x-1,x+2,x-2,-x].filter(v=>v!==x);return P(`Solve for ${V('x')}: ${N(m)}${V('x')}${term(k,0,'x',false)} = ${N(rhs)}`,fmt(x),{w:listW(x,pool,g,fmt)})});
def('b2_bothsides',b6,'Variable on both sides',function(g){let m1=g.nz(-8,8),m2=g.nz(-8,8);while(m2===m1)m2=g.nz(-8,8);const x=g.int(-9,9),k1=g.int(-12,12),k2=k1+(m1-m2)*x;const fmt=v=>`${V('x')} = ${N(v)}`;const pool=[x+1,x-1,x+2,x-2,-x].filter(v=>v!==x);return P(`Solve for ${V('x')}: ${N(m1)}${V('x')}${term(k1,0,'x',false)} = ${N(m2)}${V('x')}${term(k2,0,'x',false)}`,fmt(x),{w:listW(x,pool,g,fmt)})});
def('b2_inequality',b6,'One-step inequality',function(g){const m=g.nz(-9,9),b0=g.int(-9,9),k=g.int(-10,10),T=m*b0+k,op=g.pick(['<','>']),shownOp=m<0?(op==='<'?'>':'<'):op;const fmt=v=>`${V('x')} ${shownOp} ${N(v)}`;const pool=[b0+1,b0-1,b0+2,-b0].filter(v=>v!==b0);return P(`Solve for ${V('x')}: ${N(m)}${V('x')}${term(k,0,'x',false)} ${op} ${N(T)}`,fmt(b0),{w:listW(b0,pool,g,fmt)})});
def('b2_distprop',b6,'Distributive property equation',function(g){const a=g.nz(-8,8),x=g.int(-9,9),k=g.int(-9,9),m=g.nz(-6,6),rhs=m*(x+0)+0;const inner=g.int(-9,9);const total=a*(x+inner);const fmt=v=>`${V('x')} = ${N(v)}`;const pool=[x+1,x-1,x+2,-x,x+inner].filter(v=>v!==x);return P(`Solve for ${V('x')}: ${N(a)}(${V('x')}${term(inner,0,'x',false)}) = ${N(total)}`,fmt(x),{w:listW(x,pool,g,fmt)})});

// ================= B3 : Systems & polynomials =================
def('b3_polyaddsub',b7,'Add/subtract polynomials',function(g){const a1=g.nz(-9,9),a0=g.int(-9,9),c1=g.nz(-9,9),c0=g.int(-9,9),op=g.pick(['+','-']);const r1=op==='+'?a1+c1:a1-c1,r0=op==='+'?a0+c0:a0-c0;const correct=poly([r1,r0],'x');const cands=g.shuffle([poly([r1+2,r0],'x'),poly([r1-2,r0],'x'),poly([r1,r0+2],'x'),poly([a1,a0],'x'),poly([c1,c0],'x')]);return P(`(${poly([a1,a0],'x')}) ${op} (${poly([c1,c0],'x')})`,correct,{w:strW(correct,cands)})});
def('b3_foil',b7,'Multiply binomials',function(g){let p=g.nz(-9,9),q=g.nz(-9,9);while(q===p)q=g.nz(-9,9);const prod=pmul([1,p],[1,q]);const correct=poly(prod,'x');const cands=g.shuffle([poly([1,p+q,p*q+2],'x'),poly([1,p*q,p+q],'x'),poly([1,p-q,p*q],'x'),poly([1,p+q,p*q-2],'x')]);return P(`Multiply: ${bin(p,'x')}${bin(q,'x')}`,correct,{w:strW(correct,cands)})});
def('b3_factor',b7,'Factor a trinomial',function(g){let p=g.nz(-9,9),q=g.nz(-9,9);while(q===p)q=g.nz(-9,9);const lo=Math.min(p,q),hi=Math.max(p,q),prod=pmul([1,lo],[1,hi]);const correct=`${bin(lo,'x')}${bin(hi,'x')}`;const wrong=[`${bin(hi,'x')}${bin(-lo,'x')}`,`${bin(-lo,'x')}${bin(-hi,'x')}`,`${bin(lo+1,'x')}${bin(hi,'x')}`];return P(`Factor: ${poly(prod,'x')}`,correct,{w:strW(correct,g.shuffle(wrong))})});
def('b3_system',b7,'Solve a system of equations',function(g){const x=g.int(-6,6),y=g.int(-6,6);let a1=g.nz(-5,5),b1c=g.nz(-5,5),a2=g.nz(-5,5),b2c=g.nz(-5,5),tries=0;while(a1*b2c-a2*b1c===0&&tries<20){a2=g.nz(-5,5);b2c=g.nz(-5,5);tries++}const c1=a1*x+b1c*y,c2=a2*x+b2c*y;const fmt=(px,py)=>`(${N(px)}, ${N(py)})`;const correct=fmt(x,y);const cands=g.shuffle([fmt(x+1,y),fmt(x,y+1),fmt(y,x),fmt(-x,y)]);const eq1=`${N(a1)}${V('x')}${term(b1c,1,'y',false)} = ${N(c1)}`,eq2=`${N(a2)}${V('x')}${term(b2c,1,'y',false)} = ${N(c2)}`;return P(`Solve the system:<br>${eq1}<br>${eq2}`,correct,{w:strW(correct,cands)})});

// ================= C2 : Geometry II =================
const PYTH_TRIPS=[[3,4,5],[6,8,10],[5,12,13],[8,15,17],[7,24,25],[9,12,15],[10,24,26],[12,16,20],[20,21,29],[9,40,41]];
def('c2_pyth_hyp',b8,'Pythagorean theorem (hypotenuse)',function(g){const[a,b,c]=g.pick(PYTH_TRIPS);return P(`A right triangle has legs ${N(a)} and ${N(b)}. Find the hypotenuse.`,N(c),{n:c})});
def('c2_pyth_leg',b8,'Pythagorean theorem (leg)',function(g){const[a,b,c]=g.pick(PYTH_TRIPS),knownIsA=g.chance(.5),known=knownIsA?a:b,find=knownIsA?b:a;return P(`A right triangle has hypotenuse ${N(c)} and one leg ${N(known)}. Find the other leg.`,N(find),{n:find})});
def('c2_distance',b8,'Distance formula',function(g){const[dx,dy,d]=g.pick(PYTH_TRIPS.slice(0,5)),x1=g.int(-6,6),y1=g.int(-6,6),sx=g.sign(),sy=g.sign(),x2=x1+sx*dx,y2=y1+sy*dy;return P(`Find the distance between (${N(x1)}, ${N(y1)}) and (${N(x2)}, ${N(y2)}).`,N(d),{n:d})});
def('c2_slope',b8,'Slope from two points',function(g){let x1=g.int(-8,8),x2=g.int(-8,8);while(x2===x1)x2=g.int(-8,8);const y1=g.int(-8,8),run=x2-x1,rise=g.nz(-6,6),y2=y1+rise;const[rn,rd]=fr(rise,run);const fmtFrac=(n,d)=>d===1?N(n):(n<0?MINUS:'')+F(Math.abs(n),d);const correct=fmtFrac(rn,rd);let w;if(rd===1){const pool=[rn+1,rn-1,rn+2,-rn].filter(v=>v!==rn);w=listW(rn,pool,g,v=>fmtFrac(v,1));}else{w=fracW(rn,rd,g);}return P(`Find the slope of the line through (${N(x1)}, ${N(y1)}) and (${N(x2)}, ${N(y2)}).`,correct,{w})});

// ================= shared small helpers for upper bands =================
function nthSuffix(n){const j=n%10,k=n%100;if(j===1&&k!==11)return'st';if(j===2&&k!==12)return'nd';if(j===3&&k!==13)return'rd';return'th'}
function piFrac(n,d){const pi='\u03C0';if(d===1)return n===1?pi:`${N(n)}${pi}`;const numHtml=n===1?pi:`${N(n)}${pi}`;return F(numHtml,d)}
const TRIG={sin:{0:'0',30:F(1,2),45:F(RAD(2),2),60:F(RAD(3),2),90:'1'},cos:{0:'1',30:F(RAD(3),2),45:F(RAD(2),2),60:F(1,2),90:'0'},tan:{0:'0',30:F(RAD(3),3),45:'1',60:RAD(3),90:'undefined'}};

// ================= B4 : Quadratics, radicals & functions =================
def('b4_radical',b9,'Simplify a radical',function(g){const out0=g.int(1,4),core=g.pick([2,3,5,6,7,10,11]),n=out0*out0*core;const[so,sc]=simpRad(n);const correct=radHtml(so,sc);const cands=g.shuffle([radHtml(so+1,sc),radHtml(so,sc+1),N(n),radHtml(so>1?so-1:so+2,sc)]);return P(`Simplify: ${RAD(n)}`,correct,{w:strW(correct,cands)})});
def('b4_quadratic',b9,'Solve a quadratic (factoring)',function(g){let r1=g.nz(-8,8),r2=g.nz(-8,8);while(r2===r1)r2=g.nz(-8,8);const bb=-(r1+r2),cc=r1*r2,lo=Math.min(r1,r2),hi=Math.max(r1,r2);const fmt=(x,y)=>`${V('x')} = ${N(x)}, ${N(y)}`;const correct=fmt(lo,hi);const cands=g.shuffle([fmt(lo+1,hi),fmt(lo,hi+1),fmt(-lo,-hi),fmt(hi,lo+1)]);return P(`Solve: ${poly([1,bb,cc],'x')} = 0`,correct,{w:strW(correct,cands)})});
def('b4_function',b9,'Evaluate a function',function(g){const a=g.nz(-4,4),c=g.int(-9,9),x=g.nz(-5,5),val=a*x*x+c;return P(`If ${V('f')}(${V('x')}) = ${N(a)}${V('x')}${sup(2)}${term(c,0,'x',false)}, find ${V('f')}(${NP(x)}).`,N(val),{n:val})});

// ================= B5 : Logs, sequences, complex numbers =================
def('b5_log',b10,'Evaluate a logarithm',function(g){const base=g.pick([2,3,4,5,10]),exp=g.int(1,4),val=Math.pow(base,exp);return P(`Evaluate: log${sub(base)}(${N(val)})`,N(exp),{n:exp})});
def('b5_sequence',b10,'Arithmetic sequence nth term',function(g){const a1=g.int(-9,9),d=g.nz(-6,6),n=g.int(5,12),termN=a1+(n-1)*d;return P(`An arithmetic sequence starts at ${N(a1)} with common difference ${N(d)}. Find the ${n}${nthSuffix(n)} term.`,N(termN),{n:termN})});

// ================= C4 : Trigonometry =================
def('c4_trigval',b11,'Evaluate a trig ratio',function(g){const fn=g.pick(['sin','cos','tan']);let angle=g.pick([0,30,45,60,90]);if(fn==='tan'&&angle===90)angle=45;const correct=TRIG[fn][angle];const otherAngles=[0,30,45,60,90].filter(a=>a!==angle&&!(fn==='tan'&&a===90));const cands=g.shuffle(otherAngles).slice(0,4).map(a=>TRIG[fn][a]);return P(`Evaluate: ${fn}(${N(angle)}\u00B0)`,correct,{w:strW(correct,cands)})});
def('c4_trigratio',b11,'Trig ratio from a right triangle',function(g){const[opp,adj,hyp]=g.pick(PYTH_TRIPS);const fn=g.pick(['sin','cos','tan']);let num,den;if(fn==='sin'){num=opp;den=hyp}else if(fn==='cos'){num=adj;den=hyp}else{num=opp;den=adj}const[rn,rd]=fr(num,den);const correct=FX([rn,rd]);return P(`In a right triangle, the side opposite angle ${V('\u03B8')} is ${N(opp)}, the adjacent side is ${N(adj)}, and the hypotenuse is ${N(hyp)}. Find ${fn}(${V('\u03B8')}).`,correct,{w:fracW(rn,rd,g)})});
def('c4_radians',b11,'Degrees to radians',function(g){const degs=[30,45,60,90,120,150,180,240,270,300,360];const deg=g.pick(degs);const[n,d]=fr(deg,180);const correct=piFrac(n,d);const cands=g.shuffle(degs.filter(x=>x!==deg)).slice(0,4).map(x=>{const[nn,dd]=fr(x,180);return piFrac(nn,dd)});return P(`Convert ${N(deg)}\u00B0 to radians.`,correct,{w:strW(correct,cands)})});

// ================= D1 : Calculus I =================
def('d1_derivative',b12,'Derivative (power rule)',function(g){const a=g.nz(-6,6),n=g.int(2,5),k=g.int(-6,6),dCoeff=a*n,dPow=n-1;const orig=`${term(a,n,'x',true)}${term(k,0,'x',false)}`;const correct=term(dCoeff,dPow,'x',true);const cands=g.shuffle([term(a,n,'x',true),term(dCoeff,n,'x',true),term(a*n,dPow+1,'x',true),term(dCoeff+1,dPow,'x',true)]);return P(`Find the derivative of ${V('f')}(${V('x')}) = ${orig}.`,correct,{w:strW(correct,cands)})});
def('d1_limit',b12,'Evaluate a limit (direct substitution)',function(g){const m=g.nz(-6,6),k=g.int(-9,9),x0=g.int(-5,5),val=m*x0+k;return P(`Find lim as ${V('x')} \u2192 ${N(x0)} of ${term(m,1,'x',true)}${term(k,0,'x',false)}.`,N(val),{n:val})});

// ================= D2 : Calculus II =================
def('d2_indefinite',b13,'Indefinite integral (power rule)',function(g){const a=g.nz(-5,5),n=g.int(2,5),givenCoeff=a*n,givenPow=n-1,given=term(givenCoeff,givenPow,'x',true);const correct=`${term(a,n,'x',true)} + C`;const cands=g.shuffle([`${term(givenCoeff,n,'x',true)} + C`,`${term(a,n-1,'x',true)} + C`,`${term(a,n+1,'x',true)} + C`,`${term(a+1,n,'x',true)} + C`]);return P(`Find \u222B ${given} d${V('x')}.`,correct,{w:strW(correct,cands)})});
def('d2_definite',b13,'Definite integral (polynomial)',function(g){const a=g.nz(-4,4),n=g.int(1,3),hi=g.int(1,4),coeff=a*(n+1),val=a*Math.pow(hi,n+1),given=term(coeff,n,'x',true);return P(`Evaluate \u222B ${given} d${V('x')} from ${V('x')} = 0 to ${V('x')} = ${N(hi)}.`,N(val),{n:val})});

// ================= D3 : Linear algebra =================
def('d3_matadd',b14,'Add matrices',function(g){const a=[[g.int(-9,9),g.int(-9,9)],[g.int(-9,9),g.int(-9,9)]],b2=[[g.int(-9,9),g.int(-9,9)],[g.int(-9,9),g.int(-9,9)]];const r=[[a[0][0]+b2[0][0],a[0][1]+b2[0][1]],[a[1][0]+b2[1][0],a[1][1]+b2[1][1]]];const fmt=m=>MAT(m.map(row=>row.map(N)));const correct=fmt(r);const wrongR=[[r[0][0]+1,r[0][1]],[r[1][0],r[1][1]]],wrongR2=[[a[0][0]-b2[0][0],a[0][1]-b2[0][1]],[a[1][0]-b2[1][0],a[1][1]-b2[1][1]]],wrongR3=a;const cands=g.shuffle([fmt(wrongR),fmt(wrongR2),fmt(wrongR3)]);return P(`Add: ${fmt(a)} + ${fmt(b2)}`,correct,{w:strW(correct,cands)})});
def('d3_det2',b14,'Determinant of a 2\u00D72 matrix',function(g){const a=g.nz(-9,9),b2=g.int(-9,9),c=g.int(-9,9),d=g.nz(-9,9),det=a*d-b2*c,m=MAT([[N(a),N(b2)],[N(c),N(d)]],true);const pool=[det+1,det-1,det+2,a*d+b2*c,-det].filter(v=>v!==det);return P(`Find the determinant: ${m}`,N(det),{w:listW(det,pool,g,N)})});

// ================= E : Statistics & probability =================
def('e_mean',b15,'Mean of a data set',function(g){const n=4,targetMean=g.int(15,25),devs=[g.int(-4,4),g.int(-4,4),g.int(-4,4)],vals=devs.map(d=>targetMean+d);const last=targetMean*n-vals.reduce((a,b)=>a+b,0);vals.push(last);const shown=g.shuffle(vals);return P(`Find the mean of this data set: ${shown.map(N).join(', ')}`,N(targetMean),{n:targetMean})});
def('e_prob',b15,'Simple probability',function(g){const total=g.pick([10,12,15,20,25,30]),fav=g.int(2,total-2),[rn,rd]=fr(fav,total),correct=FX([rn,rd]);return P(`A bag has ${N(total)} marbles, ${N(fav)} of which are red. Find the probability of drawing a red marble, in lowest terms.`,correct,{w:fracW(rn,rd,g)})});

// ================= F : Discrete math & logic =================
def('f_gcflcm',b16,'GCF and LCM',function(g){const a=g.int(4,40),b2=g.int(4,40),which=g.pick(['GCF','LCM']),val=which==='GCF'?gcd(a,b2):lcm(a,b2);const pool=[val+1,val-1,val*2,Math.max(1,val-2),a*b2].filter(v=>v!==val&&v>0);return P(`Find the ${which} of ${N(a)} and ${N(b2)}.`,N(val),{w:listW(val,pool,g,N)})});
def('f_combo',b16,'Combinations and permutations',function(g){const n=g.int(4,8),r=g.int(2,n-1),which=g.pick(['nCr','nPr']);function fact(k){let res=1;for(let i=2;i<=k;i++)res*=i;return res}const val=which==='nCr'?fact(n)/(fact(r)*fact(n-r)):fact(n)/fact(n-r);const label=which==='nCr'?`C(${n},${r})`:`P(${n},${r})`;const pool=[val+1,val-1,val*2,Math.round(val/2)].filter(v=>v!==val&&v>0);return P(`Evaluate ${label}.`,N(val),{w:listW(val,pool,g,N)})});

return {RNG,hashStr,P,W,mcOptions,plain,G,BANDS,N,NP,F,FX,sup,sub,V,RAD,MXN,MAT,VEC,decStr,term,poly,pev,pmul,bin,linX,simpRad,radHtml,ev,dispE,tpl,fr,fadd,fsub,fmul,fdiv,fcmp,gcd,lcm,numCands,fmtN,MINUS,fracW,listW,strW,nthSuffix,piFrac};
});



(function(root, factory){
  if (typeof module === 'object' && module.exports) { module.exports = factory(require('./e0.js')); }
  else { root.WB = factory(root.MG); }
})(typeof self !== 'undefined' ? self : this, function(MG){
'use strict';

function coreBandIdxs(){ return MG.BANDS.map((b,i)=>i).filter(i=>MG.BANDS[i].core); }

function bandSkillCycle(bandIdx, g){
  const skills = MG.BANDS[bandIdx].skills.slice();
  let order = g.shuffle(skills), i = 0;
  return function next(){
    if(i >= order.length){ order = g.shuffle(skills); i = 0; }
    return order[i++];
  };
}

// ---------- Placement test: 2 items per core band, in band order ----------
function buildPlacementTest(seedBase){
  const items = [];
  coreBandIdxs().forEach(bandIdx=>{
    const cyc = bandSkillCycle(bandIdx, MG.RNG((seedBase + bandIdx*97 + 1) >>> 0));
    for(let k=0;k<2;k++){
      const skillId = cyc();
      const g = MG.RNG((seedBase + bandIdx*10007 + k*131 + MG.hashStr(skillId)) >>> 0);
      const p = MG.G[skillId].gen(g);
      const opts = MG.mcOptions(p, g, 4);
      items.push({ bandIdx, bandId: MG.BANDS[bandIdx].id, bandName: MG.BANDS[bandIdx].n, skillId, p, opts });
    }
  });
  return items;
}

function scorePlacement(items, answerKeys){
  const byBand = {};
  items.forEach((it,i)=>{
    const rec = byBand[it.bandIdx] || (byBand[it.bandIdx] = {bandId: it.bandId, bandName: it.bandName, correct:0, total:0});
    rec.total++;
    const picked = answerKeys[i];
    const correctOpt = it.opts.find(o=>o.ok);
    if(picked != null && correctOpt && picked === correctOpt.k) rec.correct++;
  });
  return byBand;
}

function recommendBand(byBand){
  const order = coreBandIdxs();
  for(const idx of order){
    const s = byBand[idx];
    if(!s || s.correct < s.total) return idx;
  }
  return order[order.length-1];
}

// ---------- Workbook generation ----------
function buildMix(perPage, startBandIdx, reviewIdx, nextIdx, g){
  const nReview = reviewIdx != null ? Math.max(1, Math.round(perPage*0.15)) : 0;
  const nNext   = nextIdx   != null ? Math.max(1, Math.round(perPage*0.15)) : 0;
  const nStart  = Math.max(1, perPage - nReview - nNext);
  const mix = [];
  for(let i=0;i<nStart;i++) mix.push(startBandIdx);
  for(let i=0;i<nReview;i++) mix.push(reviewIdx);
  for(let i=0;i<nNext;i++) mix.push(nextIdx);
  while(mix.length < perPage) mix.push(startBandIdx);
  return g.shuffle(mix.slice(0, perPage));
}

function buildWorkbook(opts){
  const { startBandIdx, pageCount, perPage, seedBase } = opts;
  const order = coreBandIdxs();
  const pos = order.indexOf(startBandIdx);
  const reviewIdx = pos > 0 ? order[pos-1] : null;
  const nextIdx = pos >= 0 && pos < order.length-1 ? order[pos+1] : null;

  const cyclers = {};
  [startBandIdx, reviewIdx, nextIdx].forEach(idx=>{
    if(idx != null && !cyclers[idx]) cyclers[idx] = bandSkillCycle(idx, MG.RNG((seedBase + idx*911 + 5) >>> 0));
  });

  const pages = [];
  let counter = 0;
  for(let pg=0; pg<pageCount; pg++){
    const mixG = MG.RNG((seedBase*7 + pg*131 + 9) >>> 0);
    const mix = buildMix(perPage, startBandIdx, reviewIdx, nextIdx, mixG);
    const probs = mix.map(bandIdx=>{
      const skillId = cyclers[bandIdx]();
      const pgen = MG.RNG((seedBase + (counter++)*7919 + MG.hashStr(skillId)) >>> 0);
      const p = MG.G[skillId].gen(pgen);
      return { n: 0, bandIdx, bandId: MG.BANDS[bandIdx].id, skillId, skillName: MG.G[skillId].name, p };
    });
    pages.push(probs);
  }
  let n = 1;
  pages.forEach(page => page.forEach(item => item.n = n++));
  return { pages, startBandIdx, reviewIdx, nextIdx, perPage, pageCount };
}

return { coreBandIdxs, bandSkillCycle, buildPlacementTest, scorePlacement, recommendBand, buildWorkbook };
});



(function(){
'use strict';
const $ = s => document.querySelector(s);
const seedBase = (Date.now() ^ Math.floor(Math.random()*1e9)) >>> 0;
let placementItems = null;
let lastByBand = null;

function esc(s){ return String(s).replace(/&/g,'&amp;').replace(/"/g,'&quot;').replace(/</g,'&lt;'); }

function show(el){ el.classList.remove('hidden'); }
function hide(el){ el.classList.add('hidden'); }

$('#goTest').addEventListener('click', startTest);
$('#goSkip').addEventListener('click', ()=>{ hide($('#intro')); openGenerator(null); });

function startTest(){
  hide($('#intro'));
  placementItems = WB.buildPlacementTest(seedBase);
  const panel = $('#testPanel');
  panel.innerHTML = '';
  let curBand = null, bandWrap = null;
  placementItems.forEach((it,i)=>{
    if(it.bandId !== curBand){
      curBand = it.bandId;
      bandWrap = document.createElement('div');
      bandWrap.className = 'band';
      bandWrap.innerHTML = `<div class="band-head"><span class="band-code">${esc(it.bandId)}</span><span class="band-name">${esc(it.bandName)}</span></div>`;
      panel.appendChild(bandWrap);
    }
    const q = document.createElement('div');
    q.className = 'q';
    const optsHtml = it.opts.map((o,oi)=>`
      <span class="opt">
        <input type="radio" name="q${i}" id="q${i}o${oi}" value="${esc(o.k)}">
        <label for="q${i}o${oi}">${o.a}</label>
      </span>`).join('');
    q.innerHTML = `<div class="qtext">${it.p.q}</div><div class="opts">${optsHtml}</div>`;
    bandWrap.appendChild(q);
  });
  const submitRow = document.createElement('div');
  submitRow.style.marginTop = '22px';
  submitRow.innerHTML = `<button class="btn primary" id="submitTest">See my results</button>`;
  panel.appendChild(submitRow);
  show(panel);
  panel.scrollIntoView({behavior:'smooth', block:'start'});
  $('#submitTest').addEventListener('click', submitTest);
}

function submitTest(){
  const keys = placementItems.map((it,i)=>{
    const checked = document.querySelector(`input[name="q${i}"]:checked`);
    return checked ? checked.value : null;
  });
  lastByBand = WB.scorePlacement(placementItems, keys);
  const recIdx = WB.recommendBand(lastByBand);
  renderResults(lastByBand, recIdx);
}

function renderResults(byBand, recIdx){
  hide($('#testPanel'));
  const panel = $('#resultsPanel');
  const order = WB.coreBandIdxs();
  const chips = order.map(idx=>{
    const s = byBand[idx] || {correct:0,total:2};
    const cls = s.correct===s.total ? 'pass' : (s.correct===0 ? 'miss' : 'mid');
    return `<span class="chip ${cls}"><span class="dot"></span>${esc(MG.BANDS[idx].id)} ${s.correct}/${s.total}</span>`;
  }).join('');
  panel.innerHTML = `
    <h2 style="font-size:16px">Results</h2>
    <div class="band-chips">${chips}</div>
    <div class="rec">Recommended starting point: <b>${esc(MG.BANDS[recIdx].id)} — ${esc(MG.BANDS[recIdx].n)}</b>. This is the first topic where you missed a question — a workbook here reviews just before it and previews just after, so nothing appears out of nowhere.</div>`;
  show(panel);
  panel.scrollIntoView({behavior:'smooth', block:'start'});
  openGenerator(recIdx);
}

function openGenerator(prefillIdx){
  const sel = $('#bandSelect');
  sel.innerHTML = '';
  MG.BANDS.forEach((b,idx)=>{
    const opt = document.createElement('option');
    opt.value = idx;
    opt.textContent = `${b.id} — ${b.n}${b.core ? '' : '  (bonus)'}`;
    sel.appendChild(opt);
  });
  sel.value = prefillIdx != null ? prefillIdx : WB.coreBandIdxs()[0];
  $('#genNote').textContent = prefillIdx != null
    ? 'Pre-filled from your results — change it if you\'d rather practice something else.'
    : 'Pick any topic. Bonus topics (statistics, discrete math) stand alone rather than building on the ladder above them.';
  show($('#genPanel'));
  $('#genPanel').scrollIntoView({behavior:'smooth', block:'start'});
}

$('#genBtn').addEventListener('click', ()=>{
  const startIdx = parseInt($('#bandSelect').value, 10);
  const pageCount = Math.max(1, Math.min(100, parseInt($('#pageCount').value,10) || 10));
  const perPage = Math.max(6, Math.min(20, parseInt($('#perPage').value,10) || 12));
  const wbSeed = (seedBase ^ (Date.now() + Math.floor(Math.random()*1e6))) >>> 0;
  const wb = WB.buildWorkbook({startBandIdx:startIdx, pageCount, perPage, seedBase:wbSeed});
  renderWorkbook(wb);
});

function renderWorkbook(wb){
  const out = $('#wbOutput');
  out.innerHTML = '';
  const today = new Date();
  const dateStr = today.toLocaleDateString(undefined,{year:'numeric',month:'short',day:'numeric'});
  const bandLabel = `${MG.BANDS[wb.startBandIdx].id} — ${MG.BANDS[wb.startBandIdx].n}`;

  wb.pages.forEach((page, pi)=>{
    const pageEl = document.createElement('div');
    pageEl.className = 'wb-page';
    const itemsHtml = page.map(it => `
      <div class="wb-item"><span class="wb-num">${it.n}.</span><span class="wb-q">${it.p.q}</span><div class="wb-space"></div></div>
    `).join('');
    pageEl.innerHTML = `
      <div class="wb-head"><span class="t">QAZ Academy — ${esc(bandLabel)}</span><span class="p">Page ${pi+1} of ${wb.pageCount}</span></div>
      <div class="wb-meta"><span>Name: ___________________</span><span>Date: ${esc(dateStr)}</span></div>
      <div class="wb-grid">${itemsHtml}</div>`;
    out.appendChild(pageEl);
  });

  const keyEl = document.createElement('div');
  keyEl.className = 'wb-page';
  let groups = '';
  wb.pages.forEach((page, pi)=>{
    const items = page.map(it => `<span class="ak-item"><b>${it.n}.</b> ${it.p.a}</span>`).join('&nbsp;&nbsp; ');
    groups += `<div class="ak-page"><h4>Page ${pi+1}</h4>${items}</div>`;
  });
  keyEl.innerHTML = `
    <div class="wb-head"><span class="t">Answer Key</span><span class="p">${esc(bandLabel)}</span></div>
    <div class="wb-answers">${groups}</div>`;
  out.appendChild(keyEl);

  show($('#floatbar'));
  out.scrollIntoView({behavior:'smooth', block:'start'});
}

$('#printBtn').addEventListener('click', ()=>window.print());
$('#restartBtn').addEventListener('click', ()=>{
  hide($('#floatbar'));
  $('#wbOutput').innerHTML = '';
  hide($('#resultsPanel')); hide($('#testPanel')); hide($('#genPanel'));
  show($('#intro'));
  window.scrollTo({top:0,behavior:'smooth'});
});
})();
