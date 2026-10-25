"""Generate the self-contained QAZ Academy offline explorer.

The output is one HTML file with no network dependencies.  It embeds the full
catalog and offers curriculum search, progress tracking, full lesson packs and
editable language-art cards saved to localStorage.
"""

from __future__ import annotations

from pathlib import Path
import json
from typing import Any

from .model import Academy

PACKAGE_ROOT = Path(__file__).resolve().parent
DEFAULT_OUTPUT = PACKAGE_ROOT / "site" / "index.html"


def _json_for_script(value: Any) -> str:
    return json.dumps(value, ensure_ascii=False, separators=(",", ":")).replace("</", "<\\/")


def _source_rows(academy: Academy) -> str:
    rows = []
    for source_id, source in sorted(academy.sources.items()):
        rows.append(
            "<tr>"
            f"<td><code>{source_id}</code></td>"
            f"<td><a href=\"{source['url']}\" rel=\"noreferrer noopener\">{source['title']}</a></td>"
            f"<td>{source['licence']}</td>"
            f"<td>{source['use']}</td>"
            "</tr>"
        )
    return "\n".join(rows)


def _record_rows(academy: Academy) -> str:
    rows = []
    for record in academy.records:
        rows.append(
            "<tr>"
            f"<td><code>{record['id']}</code></td>"
            f"<td>{record['source']}</td>"
            f"<td>{record['title']}</td>"
            f"<td><code>{record['locator']}</code></td>"
            f"<td>{record['use']}</td>"
            "</tr>"
        )
    return "\n".join(rows)


CSS = r"""
:root{
  --bg:#070b0d; --panel:#0d1519; --panel2:#111d22; --line:#20343b;
  --ink:#e8f4f3; --muted:#8aa6a8; --dim:#5d797c;
  --accent:#7fe0b0; --accent2:#f0b86e; --accent3:#8bd5ff;
  --danger:#ff7a7a; --radius:14px; --mono:"SFMono-Regular",Consolas,"Liberation Mono",monospace;
  --sans:"Segoe UI",Roboto,Helvetica,Arial,sans-serif;
}
*{box-sizing:border-box}
html{scroll-behavior:smooth}
body{margin:0;background:
  radial-gradient(1100px 500px at 78% -10%,rgba(127,224,176,.10),transparent 62%),
  radial-gradient(800px 400px at 8% 0%,rgba(139,213,255,.08),transparent 55%),var(--bg);
  color:var(--ink);font-family:var(--sans);line-height:1.55}
a{color:var(--accent3)}
button{font:inherit;color:inherit}
code,kbd,pre{font-family:var(--mono)}
code{background:#0a1418;border:1px solid var(--line);border-radius:5px;padding:.08rem .32rem;font-size:.9em}
.wrap{max-width:1460px;margin:0 auto;padding:0 22px 70px}
header.top{position:sticky;top:0;z-index:30;background:rgba(7,11,13,.88);backdrop-filter:blur(16px);border-bottom:1px solid var(--line)}
.top-inner{max-width:1460px;margin:0 auto;padding:13px 22px;display:flex;gap:18px;align-items:center;flex-wrap:wrap}
.wordmark{display:flex;align-items:baseline;gap:10px;font-weight:800;letter-spacing:.16em;font-size:.92rem}
.wordmark b{color:var(--accent);font-size:1.05rem}
.version{font:600 .68rem var(--mono);color:var(--muted);border:1px solid var(--line);border-radius:99px;padding:3px 9px}
nav.tabs{display:flex;gap:4px;margin-left:auto;flex-wrap:wrap}
nav.tabs button{background:transparent;border:1px solid transparent;border-radius:9px;padding:7px 12px;color:var(--muted);cursor:pointer;font-size:.86rem}
nav.tabs button[aria-selected="true"]{color:var(--ink);border-color:var(--line);background:var(--panel2)}
nav.tabs button:hover{color:var(--ink)}
.hero{padding:48px 0 24px;display:grid;grid-template-columns:minmax(0,1.35fr) minmax(280px,.65fr);gap:30px;align-items:end}
.kicker{font:600 .72rem var(--mono);letter-spacing:.18em;text-transform:uppercase;color:var(--accent2);margin-bottom:12px}
h1{font-size:clamp(2.2rem,5vw,4.3rem);line-height:.98;letter-spacing:-.045em;margin:0 0 16px;font-weight:850}
h1 span{color:var(--accent)}
.lede{max-width:72ch;color:#b9cdcc;font-size:1.03rem;margin:0}
.statgrid{display:grid;grid-template-columns:repeat(2,1fr);gap:10px}
.stat{border:1px solid var(--line);border-radius:12px;padding:13px 15px;background:linear-gradient(145deg,var(--panel2),var(--panel))}
.stat b{display:block;font:800 1.45rem var(--mono);color:var(--ink)}
.stat span{font-size:.74rem;color:var(--muted);text-transform:uppercase;letter-spacing:.09em}
.toolbar{display:flex;gap:12px;align-items:center;flex-wrap:wrap;padding:18px 0;border-top:1px solid var(--line);border-bottom:1px solid var(--line);margin:18px 0 28px}
.search{flex:1 1 340px;display:flex;align-items:center;gap:10px;background:var(--panel);border:1px solid var(--line);border-radius:11px;padding:10px 13px}
.search input{flex:1;background:transparent;border:0;outline:0;color:var(--ink);font:inherit}
.search input::placeholder{color:var(--dim)}
.chipbar{display:flex;gap:6px;flex-wrap:wrap}
.chip{border:1px solid var(--line);background:var(--panel);border-radius:99px;padding:6px 11px;font-size:.78rem;color:var(--muted);cursor:pointer}
.chip:hover,.chip[aria-pressed="true"]{border-color:var(--accent);color:var(--accent)}
.layout{display:grid;grid-template-columns:250px minmax(0,1fr);gap:28px;align-items:start}
aside.side{position:sticky;top:88px;border:1px solid var(--line);border-radius:var(--radius);padding:18px;background:rgba(13,21,25,.72)}
.side h3{font:600 .7rem var(--mono);letter-spacing:.13em;text-transform:uppercase;color:var(--muted);margin:0 0 10px}
.side .group{margin-bottom:20px}
.side button.filter{display:flex;justify-content:space-between;gap:8px;width:100%;text-align:left;border:1px solid transparent;background:transparent;border-radius:8px;padding:7px 8px;color:#b9cdcc;cursor:pointer;font-size:.84rem}
.side button.filter:hover{background:var(--panel2);color:var(--ink)}
.side button.filter[aria-pressed="true"]{border-color:var(--line);background:var(--panel2);color:var(--ink)}
.side button.filter small{color:var(--dim);font-family:var(--mono)}
.side .note{font-size:.75rem;color:var(--dim);border-top:1px solid var(--line);padding-top:14px}
.track{margin:0 0 42px;scroll-margin-top:100px}
.track-head{display:flex;gap:16px;align-items:flex-start;margin:0 0 16px;flex-wrap:wrap}
.track-mark{width:12px;height:44px;border-radius:99px;background:var(--track);box-shadow:0 0 22px color-mix(in srgb,var(--track) 55%,transparent)}
.track-head h2{font-size:1.6rem;margin:0;letter-spacing:-.02em}
.track-head p{margin:4px 0 0;color:var(--muted);max-width:90ch;font-size:.9rem}
.track-meta{margin-left:auto;font:600 .72rem var(--mono);color:var(--dim);text-align:right}
.level-block{margin:18px 0 0}
.level-label{font:700 .7rem var(--mono);text-transform:uppercase;letter-spacing:.12em;color:var(--accent2);margin:0 0 9px;display:flex;align-items:center;gap:10px}
.level-label:after{content:"";height:1px;flex:1;background:var(--line)}
details.module{border:1px solid var(--line);border-radius:12px;background:linear-gradient(160deg,var(--panel2),var(--panel));margin:0 0 10px;overflow:hidden}
details.module[open]{box-shadow:0 16px 40px rgba(0,0,0,.18)}
details.module>summary{list-style:none;cursor:pointer;padding:14px 16px;display:flex;gap:14px;align-items:center}
details.module>summary::-webkit-details-marker{display:none}
details.module>summary:hover{background:rgba(255,255,255,.018)}
.mod-id{font:600 .68rem var(--mono);color:var(--dim);white-space:nowrap}
.mod-title{font-weight:700;font-size:.96rem}
.mod-count{margin-left:auto;font:600 .7rem var(--mono);color:var(--muted);white-space:nowrap}
.mod-body{padding:0 16px 16px;border-top:1px solid var(--line)}
.bigidea{margin:14px 0 12px;color:#c2d5d4;font-size:.9rem}
.outcomes{margin:0 0 14px;padding-left:18px;color:#a9c0c0;font-size:.84rem}
.outcomes li{margin:4px 0}
.labbox{display:grid;grid-template-columns:1fr 1fr;gap:10px;margin:0 0 14px}
.labbox div{border:1px solid var(--line);border-radius:9px;padding:10px 12px;background:#0a1418}
.labbox b{display:block;font:600 .66rem var(--mono);letter-spacing:.1em;text-transform:uppercase;color:var(--accent2);margin-bottom:4px}
.labbox p{margin:0;color:#b9cdcc;font-size:.82rem}
.lesson-list{display:grid;gap:6px}
.lesson-row{display:grid;grid-template-columns:auto minmax(0,1fr) auto;gap:11px;align-items:center;border:1px solid transparent;border-radius:9px;padding:9px 10px;background:#0a1418}
.lesson-row:hover{border-color:var(--line);background:#0e1b20}
.lesson-row input{accent-color:var(--accent);width:16px;height:16px}
.lesson-open{text-align:left;background:transparent;border:0;padding:0;cursor:pointer;min-width:0}
.lesson-open b{display:block;font-size:.88rem;color:var(--ink);font-weight:600;overflow:hidden;text-overflow:ellipsis;white-space:nowrap}
.lesson-open span{display:block;color:var(--muted);font-size:.78rem;overflow:hidden;text-overflow:ellipsis;white-space:nowrap}
.lesson-meta{font:600 .68rem var(--mono);color:var(--dim);white-space:nowrap}
.empty{border:1px dashed var(--line);border-radius:12px;padding:30px;text-align:center;color:var(--muted)}
.panel{display:none}
.panel.active{display:block}
.studio-head{display:flex;gap:16px;align-items:flex-end;flex-wrap:wrap;margin:8px 0 20px}
.studio-head h2{font-size:1.7rem;margin:0;letter-spacing:-.02em}
.studio-head p{margin:5px 0 0;color:var(--muted);max-width:80ch}
.btn{border:1px solid var(--line);background:var(--panel2);border-radius:9px;padding:8px 13px;cursor:pointer;font-size:.82rem}
.btn:hover{border-color:var(--accent);color:var(--accent)}
.btn.primary{background:var(--accent);color:#06110c;border-color:var(--accent);font-weight:700}
.btn.primary:hover{color:#06110c;filter:brightness(1.06)}
.art-grid{display:grid;grid-template-columns:repeat(auto-fill,minmax(330px,1fr));gap:16px}
.art-card{border:1px solid var(--line);border-radius:14px;background:linear-gradient(160deg,var(--panel2),var(--panel));overflow:hidden}
.art-card-head{display:flex;gap:9px;justify-content:space-between;align-items:center;padding:12px 14px;border-bottom:1px solid var(--line)}
.art-card-head b{font-size:1rem}
.art-card-head code{font-size:.65rem;color:var(--dim)}
.art-frame{height:170px;margin:14px;border:1px dashed #34545c;border-radius:10px;padding:12px;color:#b9cdcc;font-size:.8rem;
  background:
   linear-gradient(rgba(127,224,176,.045) 1px,transparent 1px),
   linear-gradient(90deg,rgba(127,224,176,.045) 1px,transparent 1px);
  background-size:22px 22px;outline:none;overflow:auto}
.art-frame{white-space:pre-wrap}
.art-frame:focus{border-color:var(--accent);box-shadow:0 0 0 3px rgba(127,224,176,.12)}
.art-fields{padding:0 14px 14px;display:grid;gap:8px}
.art-fields label{font:600 .64rem var(--mono);letter-spacing:.09em;text-transform:uppercase;color:var(--muted)}
.art-fields [contenteditable]{border:1px solid var(--line);border-radius:7px;padding:7px 9px;color:#cfe0df;font-size:.82rem;background:#0a1418;outline:none;white-space:pre-wrap}
.art-fields [contenteditable]:focus{border-color:var(--accent3)}
.art-foot{display:flex;gap:7px;padding:0 14px 14px;flex-wrap:wrap}
.translation{display:flex;gap:6px;flex-wrap:wrap;font-size:.74rem;color:var(--muted);margin-top:6px}
.translation span{border:1px solid var(--line);border-radius:6px;padding:3px 6px}
.table-wrap{overflow:auto;border:1px solid var(--line);border-radius:12px}
table{border-collapse:collapse;width:100%;font-size:.82rem}
th,td{padding:9px 11px;border-bottom:1px solid var(--line);text-align:left;vertical-align:top}
th{font:600 .68rem var(--mono);letter-spacing:.08em;text-transform:uppercase;color:var(--accent2);background:#0a1418;position:sticky;top:0}
tr:last-child td{border-bottom:0}
.about-grid{display:grid;grid-template-columns:1fr 1fr;gap:16px}
.card{border:1px solid var(--line);border-radius:12px;padding:18px;background:var(--panel)}
.card h3{margin:0 0 8px;font-size:1rem}
.card p,.card li{color:#b9cdcc;font-size:.86rem}
.card ul{padding-left:18px}
dialog#lessonDialog{width:min(940px,94vw);max-height:90vh;border:1px solid var(--line);border-radius:16px;background:#0b1317;color:var(--ink);padding:0;box-shadow:0 40px 100px rgba(0,0,0,.6)}
dialog#lessonDialog::backdrop{background:rgba(2,6,7,.78);backdrop-filter:blur(3px)}
.dialog-head{position:sticky;top:0;display:flex;gap:12px;align-items:flex-start;padding:16px 20px;background:#0b1317;border-bottom:1px solid var(--line);z-index:2}
.dialog-head h2{margin:0;font-size:1.2rem;letter-spacing:-.01em}
.dialog-head p{margin:4px 0 0;color:var(--muted);font-size:.78rem}
.dialog-close{margin-left:auto;border:1px solid var(--line);background:var(--panel2);border-radius:8px;padding:6px 10px;cursor:pointer}
.dialog-body{padding:18px 20px 28px}
.dialog-body h3{font-size:.74rem;letter-spacing:.12em;text-transform:uppercase;color:var(--accent2);margin:20px 0 7px}
.dialog-body h3:first-child{margin-top:0}
.dialog-body p,.dialog-body li{color:#c6d8d7;font-size:.89rem}
.dialog-body pre{background:#060d10;border:1px solid var(--line);border-radius:9px;padding:13px;overflow:auto;font-size:.8rem;color:#cde7e2}
.dialog-body blockquote{border-left:3px solid var(--accent2);margin:10px 0;padding:2px 0 2px 13px;color:#b9cdcc}
.pillrow{display:flex;gap:6px;flex-wrap:wrap;margin-top:8px}
.pill{font:600 .66rem var(--mono);border:1px solid var(--line);border-radius:99px;padding:3px 8px;color:var(--muted)}
.pill.good{border-color:#245b46;color:var(--accent)}
.pill.warn{border-color:#5b4a24;color:var(--accent2)}
hr{border:0;border-top:1px solid var(--line);margin:24px 0}
.footer{margin-top:44px;border-top:1px solid var(--line);padding-top:18px;color:var(--dim);font-size:.76rem;display:flex;gap:18px;flex-wrap:wrap;justify-content:space-between}
@media(max-width:980px){.hero{grid-template-columns:1fr}.layout{grid-template-columns:1fr}aside.side{position:static;order:2}.about-grid,.labbox{grid-template-columns:1fr}}
@media(max-width:600px){.wrap{padding:0 13px 50px}.top-inner{padding:10px 13px}.statgrid{grid-template-columns:1fr 1fr}.lesson-row{grid-template-columns:auto minmax(0,1fr)}.lesson-meta{display:none}.dialog-body{padding:14px}}
"""


JS = r"""
const DATA = window.QAZ_DATA;
const byId = new Map();
DATA.tracks.forEach(track => track.modules.forEach(module => module.lessons.forEach(lesson => {
  byId.set(lesson.id, {lesson, module, track});
})));
const state = {track:null, level:null, query:"", tab:"curriculum"};
const progressKey = "qaz.progress.v5";
const artKey = "qaz.art.v5";

function getProgress(){
  try { return JSON.parse(localStorage.getItem(progressKey) || "{}"); } catch(e){ return {}; }
}
function setProgress(p){
  try { localStorage.setItem(progressKey, JSON.stringify(p)); } catch(e){}
}
function esc(value){
  return String(value ?? "").replace(/[&<>"']/g, c => ({"&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;","'":"&#39;"}[c]));
}
function slug(value){ return String(value).toLowerCase().replace(/[^a-z0-9]+/g,"-").replace(/^-|-$/g,""); }

function filterTrack(id){
  state.track = state.track === id ? null : id;
  renderFilters();
  renderCurriculum();
}
function filterLevel(id){
  state.level = state.level === id ? null : id;
  renderFilters();
  renderCurriculum();
}
function resetFilters(){
  state.track = null; state.level = null; state.query = "";
  document.getElementById("searchInput").value = "";
  renderFilters(); renderCurriculum();
}
function renderFilters(){
  document.querySelectorAll(".side button.filter").forEach(button => {
    const kind = button.dataset.kind, id = button.dataset.id;
    const active = (kind === "track" && state.track === id) || (kind === "level" && state.level === id);
    button.setAttribute("aria-pressed", active ? "true" : "false");
  });
}

function lessonMatches(lesson, module, track, query){
  if(state.track && track.id !== state.track) return false;
  if(state.level && module.level !== state.level) return false;
  if(!query) return true;
  const hay = [lesson.title, lesson.focus, lesson.task, lesson.evidence, module.title, module.strand, track.title, (lesson.tags||[]).join(" ")].join(" ").toLowerCase();
  return query.split(/\s+/).filter(Boolean).every(term => hay.includes(term));
}

function renderCurriculum(){
  const root = document.getElementById("curriculum");
  const query = state.query.trim().toLowerCase();
  const progress = getProgress();
  let totals = {modules:0, lessons:0, found:0};
  const parts = [];

  DATA.tracks.forEach(track => {
    const trackModules = track.modules.filter(module => {
      if(state.track && track.id !== state.track) return false;
      if(state.level && module.level !== state.level) return false;
      return module.lessons.some(lesson => lessonMatches(lesson, module, track, query));
    });
    if(!trackModules.length) return;
    totals.modules += trackModules.length;

    const levels = [...new Set(trackModules.map(m => m.level))].sort();
    let levelHtml = "";
    levels.forEach(level => {
      const modules = trackModules.filter(m => m.level === level);
      levelHtml += `<div class="level-block"><div class="level-label">${esc(level)} · ${esc(DATA.levels[level] || "")}</div>`;
      modules.forEach(module => {
        const visible = module.lessons.filter(lesson => lessonMatches(lesson, module, track, query));
        if(!visible.length) return;
        totals.lessons += visible.length;
        totals.found += visible.length;
        const done = visible.filter(lesson => progress[lesson.id]).length;
        const open = query || visible.length !== module.lessons.length;
        levelHtml += `<details class="module" ${open ? "open" : ""}>
          <summary>
            <span class="mod-id">${esc(module.id)}</span>
            <span class="mod-title">${esc(module.title)}</span>
            <span class="mod-count">${done}/${visible.length} · ${visible.reduce((a,l)=>a+l.minutes,0)}m</span>
          </summary>
          <div class="mod-body">
            <p class="bigidea">${esc(module.big_idea)}</p>
            <ul class="outcomes">${module.outcomes.map(o => `<li>${esc(o)}</li>`).join("")}</ul>
            <div class="labbox">
              <div><b>Laboratory</b><p>${esc(module.lab)}</p></div>
              <div><b>Acceptance task</b><p>${esc(module.assessment)}</p></div>
            </div>
            <div class="lesson-list">${visible.map(lesson => lessonRow(lesson, module, track, progress)).join("")}</div>
          </div>
        </details>`;
      });
      levelHtml += `</div>`;
    });

    parts.push(`<section class="track" id="track-${esc(track.id)}" style="--track:${esc(track.colour)}">
      <div class="track-head">
        <div class="track-mark"></div>
        <div><h2>${esc(track.title)}</h2><p>${esc(track.description)}</p></div>
        <div class="track-meta">${trackModules.length} modules<br>${trackModules.reduce((a,m)=>a+m.lessons.length,0)} lessons</div>
      </div>
      ${levelHtml}
    </section>`);
  });

  if(!parts.length){
    root.innerHTML = `<div class="empty">No lesson matches <b>${esc(query)}</b>. <button class="btn" onclick="resetFilters()">Clear filters</button></div>`;
  } else {
    root.innerHTML = parts.join("");
  }
  document.getElementById("resultCount").textContent = `${totals.found} lesson${totals.found === 1 ? "" : "s"}`;
  bindLessonButtons();
}

function lessonRow(lesson, module, track, progress){
  const checked = progress[lesson.id] ? "checked" : "";
  const deep = lesson.deep_markdown ? `<span class="pill good">full pack</span>` : "";
  const code = lesson.code ? `<span class="pill">code</span>` : "";
  return `<div class="lesson-row">
    <input type="checkbox" ${checked} aria-label="Mark ${esc(lesson.title)} complete" onchange="toggleProgress('${esc(lesson.id)}', this.checked)">
    <button class="lesson-open" onclick="openLesson('${esc(lesson.id)}')">
      <b>${esc(lesson.title)}</b><span>${esc(lesson.focus)}</span>
    </button>
    <span class="lesson-meta">${esc(module.level)} · ${lesson.minutes}m ${deep}${code}</span>
  </div>`;
}

function bindLessonButtons(){}
function toggleProgress(id, checked){
  const progress = getProgress();
  if(checked) progress[id] = true; else delete progress[id];
  setProgress(progress);
  renderCurriculum();
  renderStats();
}

function mdToHtml(markdown){
  let text = String(markdown || "").replace(/\r\n/g, "\n");
  const fences = [];
  text = text.replace(/```([\w+-]*)\n([\s\S]*?)```/g, (m, lang, code) => {
    fences.push(`<pre><code>${esc(code)}</code></pre>`);
    return `\u0000FENCE${fences.length - 1}\u0000`;
  });
  text = esc(text);
  text = text.replace(/^### (.+)$/gm, "<h4>$1</h4>")
             .replace(/^## (.+)$/gm, "<h3>$1</h3>")
             .replace(/^# (.+)$/gm, "<h2>$1</h2>")
             .replace(/^> (.+)$/gm, "<blockquote>$1</blockquote>")
             .replace(/\*\*([^*]+)\*\*/g, "<b>$1</b>")
             .replace(/\*([^*]+)\*/g, "<i>$1</i>")
             .replace(/`([^`]+)`/g, "<code>$1</code>");
  text = text.replace(/(?:^|\n)((?:[-*] .+\n?)+)/g, (m, block) => {
    const items = block.trim().split("\n").map(line => `<li>${line.replace(/^[-*]\s+/, "")}</li>`).join("");
    return `<ul>${items}</ul>`;
  });
  text = text.replace(/(?:^|\n)((?:\d+\. .+\n?)+)/g, (m, block) => {
    const items = block.trim().split("\n").map(line => `<li>${line.replace(/^\d+\.\s+/, "")}</li>`).join("");
    return `<ol>${items}</ol>`;
  });
  text = text.split(/\n{2,}/).map(block => {
    if(/^\s*<(h\d|ul|ol|pre|blockquote)/.test(block)) return block;
    return `<p>${block.replace(/\n/g, "<br>")}</p>`;
  }).join("\n");
  fences.forEach((fence, index) => { text = text.replace(`\u0000FENCE${index}\u0000`, fence); });
  return text;
}

function openLesson(id){
  const entry = byId.get(id);
  if(!entry) return;
  const {lesson, module, track} = entry;
  const deep = lesson.deep_markdown ? `<h3>Full QAZ lesson pack</h3>${mdToHtml(lesson.deep_markdown)}` : "";
  const code = lesson.code ? `<h3>Worked code</h3><pre><code>${esc(lesson.code)}</code></pre>` : "";
  const prereqs = (lesson.prereqs || []).map(p => {
    const e = byId.get(p);
    return `<span class="pill">${esc(e ? e.lesson.title : p)}</span>`;
  }).join("");
  document.getElementById("dialogTitle").textContent = lesson.title;
  document.getElementById("dialogMeta").textContent = `${track.title} · ${module.level} · ${module.title} · ${lesson.minutes} minutes`;
  document.getElementById("dialogBody").innerHTML = `
    <h3>What</h3><p>${esc(lesson.focus)}</p>
    <h3>Do</h3><p>${esc(lesson.task)}</p>
    <h3>Evidence</h3><p>${esc(lesson.evidence)}</p>
    <h3>Prerequisites</h3><div class="pillrow">${prereqs || '<span class="pill">Entry point</span>'}</div>
    <h3>Module laboratory</h3><p>${esc(module.lab)}</p>
    <h3>Acceptance task</h3><p>${esc(module.assessment)}</p>
    ${code}
    ${deep}
  `;
  const dialog = document.getElementById("lessonDialog");
  if(typeof dialog.showModal === "function") dialog.showModal(); else dialog.setAttribute("open","");
}
function closeLesson(){
  const dialog = document.getElementById("lessonDialog");
  if(typeof dialog.close === "function") dialog.close(); else dialog.removeAttribute("open");
}

function renderStats(){
  const progress = getProgress();
  const total = DATA.tracks.reduce((a,t)=>a+t.modules.reduce((b,m)=>b+m.lessons.length,0),0);
  const done = Object.keys(progress).filter(id => byId.has(id)).length;
  const el = document.getElementById("progressStat");
  if(el) el.textContent = `${done}/${total}`;
}

function renderStudio(){
  const root = document.getElementById("studioGrid");
  const saved = (() => { try { return JSON.parse(localStorage.getItem(artKey) || "{}"); } catch(e){ return {}; } })();
  root.innerHTML = DATA.language_art.map(card => {
    const record = saved[card.id] || {};
    const translations = Object.entries(card.translations || {}).map(([lang, form]) => `<span><b>${esc(lang)}</b> ${esc(form)}</span>`).join("");
    return `<article class="art-card" data-card="${esc(card.id)}">
      <div class="art-card-head"><b>${esc(card.headword)}</b><code>${esc(card.id)}</code></div>
      <div class="art-frame" contenteditable="true" role="textbox" aria-multiline="true" data-field="art" data-placeholder="Draw or describe the image here. This block is editable and never auto-generated.">${esc(record.art || card.art_note)}</div>
      <div class="art-fields">
        <label>Definition</label>
        <div contenteditable="true" data-field="definition">${esc(record.definition || card.definition)}</div>
        <label>Your example or observation</label>
        <div contenteditable="true" data-field="example">${esc(record.example || "")}</div>
        <label>Translation note</label>
        <div contenteditable="true" data-field="note">${esc(record.note || "")}</div>
        <div class="translation">${translations}</div>
      </div>
      <div class="art-foot">
        <button class="btn primary" onclick="saveArt('${esc(card.id)}')">Save card</button>
        <button class="btn" onclick="resetArt('${esc(card.id)}')">Reset</button>
        <span class="pill">${esc(card.review_status)}</span>
      </div>
    </article>`;
  }).join("");
  const total = document.getElementById("studioCount");
  if(total) total.textContent = `${DATA.language_art.length} editable cards`;
}
function saveArt(id){
  const card = document.querySelector(`.art-card[data-card="${CSS.escape(id)}"]`);
  if(!card) return;
  const record = {};
  card.querySelectorAll("[contenteditable]").forEach(field => { record[field.dataset.field] = field.innerText; });
  let all = {};
  try { all = JSON.parse(localStorage.getItem(artKey) || "{}"); } catch(e){}
  all[id] = record;
  localStorage.setItem(artKey, JSON.stringify(all));
  const button = card.querySelector(".btn.primary");
  if(button){ button.textContent = "Saved"; setTimeout(()=>button.textContent="Save card", 1200); }
}
function resetArt(id){
  const card = document.querySelector(`.art-card[data-card="${CSS.escape(id)}"]`);
  if(!card) return;
  let all = {};
  try { all = JSON.parse(localStorage.getItem(artKey) || "{}"); } catch(e){}
  delete all[id];
  localStorage.setItem(artKey, JSON.stringify(all));
  renderStudio();
}
function exportArt(){
  let all = {};
  try { all = JSON.parse(localStorage.getItem(artKey) || "{}"); } catch(e){}
  const blob = new Blob([JSON.stringify({version:"5.0.0", exported:new Date().toISOString(), cards:all}, null, 2)], {type:"application/json"});
  const link = document.createElement("a");
  link.href = URL.createObjectURL(blob);
  link.download = "qaz-language-art.json";
  document.body.appendChild(link); link.click(); link.remove();
  setTimeout(()=>URL.revokeObjectURL(link.href), 1000);
}

function switchTab(tab){
  state.tab = tab;
  document.querySelectorAll("nav.tabs button").forEach(button => {
    button.setAttribute("aria-selected", button.dataset.tab === tab ? "true" : "false");
  });
  document.querySelectorAll(".panel").forEach(panel => panel.classList.toggle("active", panel.id === `panel-${tab}`));
  if(tab === "studio") renderStudio();
  window.scrollTo({top:0, behavior:"smooth"});
}

document.addEventListener("DOMContentLoaded", () => {
  document.getElementById("searchInput").addEventListener("input", event => {
    state.query = event.target.value;
    renderCurriculum();
  });
  document.querySelectorAll("nav.tabs button").forEach(button => button.addEventListener("click", () => switchTab(button.dataset.tab)));
  document.querySelectorAll(".side button.filter").forEach(button => button.addEventListener("click", () => {
    if(button.dataset.kind === "track") filterTrack(button.dataset.id);
    if(button.dataset.kind === "level") filterLevel(button.dataset.id);
  }));
  document.getElementById("resetFilters").addEventListener("click", resetFilters);
  document.getElementById("lessonDialog").addEventListener("click", event => {
    if(event.target.id === "lessonDialog") closeLesson();
  });
  document.addEventListener("keydown", event => { if(event.key === "Escape") closeLesson(); });
  renderFilters(); renderCurriculum(); renderStats();
  document.getElementById("versionLine").textContent = `QAZ Academy ${DATA.version} · released ${DATA.released}`;
});
"""


def render(academy: Academy) -> str:
    stats = academy.stats()
    track_buttons = []
    for track in academy.tracks:
        count = sum(len(module.lessons) for module in track.modules)
        track_buttons.append(
            f'<button class="filter" data-kind="track" data-id="{track.id}" aria-pressed="false">'
            f"<span>{track.title}</span><small>{count}</small></button>"
        )
    level_buttons = []
    for level, name in academy.levels.items():
        count = sum(
            len(module.lessons)
            for track in academy.tracks
            for module in track.modules
            if module.level == level
        )
        label = name.split(" (")[0]
        level_buttons.append(
            f'<button class="filter" data-kind="level" data-id="{level}" aria-pressed="false">'
            f"<span>{level} · {label}</span><small>{count}</small></button>"
        )

    track_cards = "\n".join(
        f'<div class="card"><h3 style="color:{track.colour}">{track.title}</h3>'
        f"<p>{track.description}</p>"
        f"<p><b>{len(track.modules)}</b> modules · <b>{sum(len(m.lessons) for m in track.modules)}</b> lessons</p></div>"
        for track in academy.tracks
    )

    data = {
        "id": academy.id,
        "title": academy.title,
        "version": academy.version,
        "released": academy.released,
        "levels": academy.levels,
        "tracks": [track.to_dict() for track in academy.tracks],
        "language_art": academy.language_art,
        "policies": academy.policies,
    }

    return f"""<!doctype html>
<html lang="en">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<meta name="color-scheme" content="dark">
<title>{academy.title} {academy.version} — offline explorer</title>
<style>{CSS}</style>
</head>
<body>
<header class="top">
  <div class="top-inner">
    <div class="wordmark"><b>QAZ</b> ACADEMY <span class="version">v{academy.version}</span></div>
    <nav class="tabs" aria-label="Academy sections">
      <button data-tab="curriculum" aria-selected="true">Curriculum</button>
      <button data-tab="studio" aria-selected="false">Language Art Studio</button>
      <button data-tab="sources" aria-selected="false">Sources &amp; Records</button>
      <button data-tab="about" aria-selected="false">About v5</button>
    </nav>
  </div>
</header>

<main class="wrap">
  <section class="hero">
    <div>
      <div class="kicker">One academy · four tracks · one prerequisite graph</div>
      <h1>Knowledge with a <span>paper trail.</span></h1>
      <p class="lede">{academy.description}</p>
    </div>
    <div class="statgrid">
      <div class="stat"><b>{stats['tracks']}</b><span>tracks</span></div>
      <div class="stat"><b>{stats['modules']}</b><span>modules</span></div>
      <div class="stat"><b>{stats['lessons']}</b><span>lessons</span></div>
      <div class="stat"><b>{stats['hours']}</b><span>learner hours</span></div>
      <div class="stat"><b>{stats['deep_lessons']}</b><span>full packs</span></div>
      <div class="stat"><b id="progressStat">0/{stats['lessons']}</b><span>your progress</span></div>
    </div>
  </section>

  <div class="toolbar">
    <div class="search"><span aria-hidden="true">⌕</span><input id="searchInput" type="search" placeholder="Search a topic, skill, lesson or engine tag…" aria-label="Search curriculum"></div>
    <div class="chipbar"><span class="pill" id="resultCount">{stats['lessons']} lessons</span><button class="btn" id="resetFilters">Reset</button></div>
  </div>

  <div class="layout">
    <aside class="side">
      <div class="group"><h3>Tracks</h3>{''.join(track_buttons)}</div>
      <div class="group"><h3>Levels</h3>{''.join(level_buttons)}</div>
      <div class="note">Progress and art cards are stored only in this browser's localStorage. Export the art cards before clearing site data.</div>
    </aside>

    <div>
      <section class="panel active" id="panel-curriculum"><div id="curriculum"></div></section>

      <section class="panel" id="panel-studio">
        <div class="studio-head">
          <div><div class="kicker">Editable by the learner</div><h2>Language Art Studio</h2>
          <p>These are not generated images. Each card is a blank, editable language-art block: draw in the frame, type a definition, add an example and save it locally. Transliterations are source-checked candidates, not native-speaker verification.</p></div>
          <div class="chipbar"><span class="pill" id="studioCount"></span><button class="btn primary" onclick="exportArt()">Export all cards</button></div>
        </div>
        <div class="art-grid" id="studioGrid"></div>
      </section>

      <section class="panel" id="panel-sources">
        <div class="studio-head"><div><div class="kicker">Provenance</div><h2>Sources &amp; source records</h2>
        <p>Every module cites a source id. These are the free or public reference bases used to shape the ladder; they are not claim-level verification of every sentence.</p></div></div>
        <div class="table-wrap"><table><thead><tr><th>ID</th><th>Source</th><th>Licence / access</th><th>Use</th></tr></thead><tbody>{_source_rows(academy)}</tbody></table></div>
        <h2 style="margin-top:34px">Drive and Notion records</h2>
        <p style="color:var(--muted);max-width:90ch">The catalog was reconciled against these records. Locators are retained so a reviewer can return to the original without treating this repository as a replacement for it.</p>
        <div class="table-wrap"><table><thead><tr><th>ID</th><th>System</th><th>Record</th><th>Locator</th><th>Use</th></tr></thead><tbody>{_record_rows(academy)}</tbody></table></div>
      </section>

      <section class="panel" id="panel-about">
        <div class="studio-head"><div><div class="kicker">Release notes</div><h2>What v5 is, and what it is not</h2>
        <p>{academy.description}</p></div></div>
        <div class="about-grid">{track_cards}</div>
        <hr>
        <div class="about-grid">
          <div class="card"><h3>What is complete</h3><ul>
            <li>A single validated catalog with four tracks, six levels and a prerequisite graph.</li>
            <li>{stats['lessons']} lesson specifications, {stats['deep_lessons']} full QAZ-standard packs, {stats['modules']} module laboratories.</li>
            <li>A separate natural-language track and programming track; the CI-03 ambiguity is resolved.</li>
            <li>A science ladder that reaches quantum mechanics, relativity, statistical physics, materials, genomics, neuroscience, cosmology and climate.</li>
            <li>An offline explorer and editable language-art studio.</li>
          </ul></div>
          <div class="card"><h3>What remains a review gate</h3><ul>
            <li>Subject-specialist review of every claim and code example.</li>
            <li>Native-speaker review of bilingual forms; audio is deliberately out of scope.</li>
            <li>Learner pilots and rubric calibration; no claim of proven learning gains.</li>
            <li>Subject-specialist review of generated packs and the remaining frontier claims.</li>
            <li>Drive and Notion are treated as source records, not overwritten by this release.</li>
          </ul></div>
        </div>
        <hr>
        <div class="card"><h3>QAZ standard</h3><p>The academy keeps the 13-part lesson standard: identity, what, why, how, worked example, terminology, laboratory, assignment, acceptance test, troubleshooting, mentor log, bibliography and archive. Every lesson now carries the full 13-part pack; the lesson specification remains the auditable contract behind it.</p></div>
      </section>

      <div class="footer"><span id="versionLine">QAZ Academy {academy.version} · released {academy.released}</span><span>Offline · no external scripts · no tracking</span></div>
    </div>
  </div>
</main>

<dialog id="lessonDialog" aria-labelledby="dialogTitle">
  <div class="dialog-head">
    <div><h2 id="dialogTitle">Lesson</h2><p id="dialogMeta"></p></div>
    <button class="dialog-close" onclick="closeLesson()">Close</button>
  </div>
  <div class="dialog-body" id="dialogBody"></div>
</dialog>

<script>
window.QAZ_DATA = {_json_for_script(data)};
{JS}
</script>
</body>
</html>
"""


def build(academy: Academy, output: Path | str | None = None) -> Path:
    destination = Path(output) if output else DEFAULT_OUTPUT
    destination.parent.mkdir(parents=True, exist_ok=True)
    destination.write_text(render(academy), encoding="utf-8")
    return destination


if __name__ == "__main__":
    from .catalog import load_catalog

    print(build(load_catalog()))
