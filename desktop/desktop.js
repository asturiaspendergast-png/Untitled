/* StitchReaperOS reference desktop.
   Everything shown here is read from /api/state, which the local host builds
   from files in the repository. This shell cannot execute host commands. */

const GLYPH = {
  terminal: '<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M4 7l4 4-4 4"/><path d="M11 16h8"/><path d="M3 4h18v16H3z"/></svg>',
  qaz: '<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M4 5h6v14H4z"/><path d="M14 5h6v14h-6z"/><path d="M4 9h6M14 9h6"/></svg>',
  vera: '<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M12 2l8 7-8 13-8-13z"/><path d="M4 9h16M12 2v20"/></svg>',
  reference: '<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M3 5h18v14H3z"/><path d="M3 15l5-4 4 3 3-2 6 4"/><circle cx="8" cy="9" r="1.4"/></svg>',
  gem: '<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M12 2l9 8-9 12L3 10z"/><path d="M3 10h18M12 2v20M7 7l5 15 5-15"/></svg>'
};

const CTL = {
  min: '<svg viewBox="0 0 12 12" aria-hidden="true"><path d="M2.2 3.4L6 1.2l3.8 2.2v5.2L6 10.8 2.2 8.6z"/></svg>',
  max: '<svg viewBox="0 0 12 12" aria-hidden="true"><path d="M2.6 2.6h6.8v6.8H2.6z"/></svg>',
  close: '<svg viewBox="0 0 12 12" aria-hidden="true"><path d="M6 1.6L10.4 6 6 10.4 1.6 6z"/></svg>'
};

const FALLBACK = {
  title: 'StitchReaperOS',
  version: '0.0.0',
  tagline: 'coding your heart to heart your code',
  boot: { stages: ['firmware', 'kernel', 'vfs', 'session', 'shell'], stage_ms: 420 },
  dock: [
    { id: 'terminal', label: 'StitchRIP' },
    { id: 'qaz', label: 'QAZ Academy' },
    { id: 'vera', label: 'Vera Bishop' },
    { id: 'reference', label: 'Reference' },
    { id: 'gem', label: 'Gem' }
  ]
};

const STATE = { data: null, config: FALLBACK, windows: {}, z: 20, count: 0 };

const $ = (id) => document.getElementById(id);
const el = (tag, cls, text) => {
  const node = document.createElement(tag);
  if (cls) node.className = cls;
  if (text !== undefined) node.textContent = text;
  return node;
};

/* ---- boot ---------------------------------------------------------------- */

function boot() {
  const overlay = $('boot');
  const bar = $('boot-bar');
  const stageEl = $('boot-stage');
  const skip = $('boot-skip');
  if (!overlay) return;

  const stages = STATE.config.boot?.stages || FALLBACK.boot.stages;
  const stepMs = STATE.config.boot?.stage_ms || 420;
  const reduced = window.matchMedia('(prefers-reduced-motion: reduce)').matches;
  let timer = null;
  let index = 0;

  const dismiss = () => {
    if (timer) window.clearTimeout(timer);
    overlay.classList.add('is-done');
    window.setTimeout(() => overlay.remove(), 340);
  };

  if (reduced) { dismiss(); return; }

  const tick = () => {
    index += 1;
    if (index >= stages.length) { dismiss(); return; }
    stageEl.textContent = stages[index];
    timer = window.setTimeout(tick, stepMs);
  };

  stageEl.textContent = stages[0];
  bar.style.width = '8%';
  window.setTimeout(() => { bar.style.width = '100%'; }, 40);
  timer = window.setTimeout(tick, stepMs);

  skip.addEventListener('click', dismiss);
  overlay.addEventListener('click', (event) => { if (event.target === overlay) dismiss(); });
  document.addEventListener('keydown', dismiss, { once: true });
}

/* ---- clock and status ---------------------------------------------------- */

function startClock() {
  const node = $('clock');
  const render = () => {
    node.textContent = new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });
  };
  render();
  window.setInterval(render, 20000);
}

function renderStatus() {
  const data = STATE.data;
  const set = (id, value) => { const node = $(id); if (node) node.textContent = value; };
  set('st-python', data ? data.host.python : 'offline');
  set('st-catalog', data && data.catalog.available
    ? `${data.catalog.tracks} · ${data.catalog.modules} · ${data.catalog.lessons}`
    : 'unavailable');
  set('st-rig', data ? `${data.vera.runtime_bones} / ${data.vera.detail_bones}` : '—');
  const note = $('st-note');
  if (note && data) {
    note.textContent = data.vera.engine_import
      ? 'engine import verified'
      : 'reference build · engine import not run';
  }
}

/* ---- window manager ------------------------------------------------------ */

const WINDOWS = {
  terminal: {
    title: 'StitchRIP', subtitle: 'terminal', width: 780, height: 460, build: buildTerminal
  },
  qaz: {
    title: 'QAZ Academy', subtitle: 'catalog', width: 620, height: 470, build: buildQaz
  },
  vera: {
    title: 'Vera Bishop', subtitle: 'rig', width: 560, height: 400, build: buildVera
  },
  reference: {
    title: 'Reference', subtitle: 'art direction', width: 720, height: 520, build: buildReference
  },
  gem: {
    title: 'Gem', subtitle: 'scientific calculator', width: 1120, height: 740, build: buildGem
  }
};

function fitWindow(win) {
  if (win.classList.contains('is-max')) return;
  const parent = win.offsetParent;
  const maxWidth = Math.max(320, (parent?.clientWidth || window.innerWidth) - 16);
  const maxHeight = Math.max(220, (parent?.clientHeight || window.innerHeight) - 16);
  const width = Math.min(win.offsetWidth || 320, maxWidth);
  const height = Math.min(win.offsetHeight || 220, maxHeight);
  const left = Math.max(8, Math.min(win.offsetLeft, maxWidth - width - 8));
  const top = Math.max(8, Math.min(win.offsetTop, maxHeight - height - 8));
  win.style.width = `${width}px`;
  win.style.height = `${height}px`;
  win.style.left = `${left}px`;
  win.style.top = `${top}px`;
}

function focusWindow(win) {
  STATE.z += 1;
  win.style.zIndex = String(STATE.z);
  for (const other of document.querySelectorAll('.window')) other.classList.remove('is-focus');
  win.classList.add('is-focus');
  const btn = document.querySelector(`.dock__btn[data-app="${win.dataset.app}"]`);
  if (btn) btn.classList.add('is-open');
}

function openWindow(id) {
  const existing = STATE.windows[id];
  if (existing) {
    existing.classList.remove('is-min');
    focusWindow(existing);
    return;
  }
  const spec = WINDOWS[id];
  if (!spec) return;

  const win = el('section', 'window');
  win.dataset.app = id;
  win.setAttribute('role', 'region');
  win.setAttribute('aria-label', spec.title);
  win.style.width = `${spec.width}px`;
  win.style.height = `${spec.height}px`;
  win.style.left = `${44 + (STATE.count % 5) * 26}px`;
  win.style.top = `${86 + (STATE.count % 4) * 22}px`;
  STATE.count += 1;

  const bar = el('header', 'window__bar');
  const mark = el('span', 'window__mark');
  mark.innerHTML = GLYPH[id] || '';
  const title = el('span', 'window__title', spec.title);
  const sub = el('span', 'window__sub', spec.subtitle);
  const controls = el('span', 'window__controls');
  for (const act of ['min', 'max', 'close']) {
    const button = el('button', 'ctl');
    button.type = 'button';
    button.dataset.act = act;
    button.setAttribute('aria-label', `${act === 'min' ? 'Minimise' : act === 'max' ? 'Maximise' : 'Close'} ${spec.title}`);
    button.innerHTML = CTL[act];
    controls.append(button);
  }
  bar.append(mark, title, sub, controls);

  const body = el('div', 'window__body');
  body.append(spec.build());

  win.append(bar, body);
  $('windows').append(win);
  STATE.windows[id] = win;
  fitWindow(win);

  controls.addEventListener('click', (event) => {
    const button = event.target.closest('button');
    if (!button) return;
    const act = button.dataset.act;
    if (act === 'close') closeWindow(id);
    if (act === 'min') { win.classList.add('is-min'); syncDock(); }
    if (act === 'max') win.classList.toggle('is-max');
  });

  bar.addEventListener('pointerdown', (event) => {
    if (event.target.closest('button')) return;
    focusWindow(win);
    if (win.classList.contains('is-max')) return;
    const rect = win.getBoundingClientRect();
    const dx = event.clientX - rect.left;
    const dy = event.clientY - rect.top;
    bar.setPointerCapture(event.pointerId);
    const move = (moveEvent) => {
      const x = Math.max(0, Math.min(moveEvent.clientX - dx, window.innerWidth - 90));
      const y = Math.max(46, Math.min(moveEvent.clientY - dy, window.innerHeight - 80));
      win.style.left = `${x}px`;
      win.style.top = `${y}px`;
    };
    const stop = () => {
      bar.removeEventListener('pointermove', move);
      bar.removeEventListener('pointerup', stop);
      bar.removeEventListener('pointercancel', stop);
    };
    bar.addEventListener('pointermove', move);
    bar.addEventListener('pointerup', stop);
    bar.addEventListener('pointercancel', stop);
  });

  win.addEventListener('pointerdown', () => focusWindow(win));
  focusWindow(win);
  syncDock();
}

window.addEventListener('resize', () => {
  for (const win of Object.values(STATE.windows)) fitWindow(win);
});

function closeWindow(id) {
  const win = STATE.windows[id];
  if (!win) return;
  win.remove();
  delete STATE.windows[id];
  syncDock();
}

function syncDock() {
  for (const button of document.querySelectorAll('.dock__btn')) {
    button.classList.toggle('is-open', Boolean(STATE.windows[button.dataset.app]));
  }
}

function buildDock() {
  const dock = $('dock');
  dock.innerHTML = '';
  for (const item of STATE.config.dock || FALLBACK.dock) {
    const button = el('button', 'dock__btn');
    button.type = 'button';
    button.dataset.app = item.id;
    button.dataset.label = item.label;
    button.setAttribute('aria-label', `Open ${item.label}`);
    button.innerHTML = GLYPH[item.id] || '';
    button.addEventListener('click', () => openWindow(item.id));
    dock.append(button);
  }
}

function buildGem() {
  const frame = el('iframe', 'gem-frame');
  frame.src = '/desktop/gem.html';
  frame.title = 'Gem scientific calculator';
  frame.loading = 'eager';
  return frame;
}

/* ---- terminal ------------------------------------------------------------ */

function buildTerminal() {
  const root = el('div', 'term');
  const out = el('pre', 'term__out');
  const line = el('form', 'term__line');
  const prompt = el('span', 'term__prompt', 'stitch@reaper-os:~$');
  const input = el('input', 'term__input');
  input.setAttribute('aria-label', 'Terminal input');
  input.autocomplete = 'off';
  input.spellcheck = false;
  line.append(prompt, input);
  root.append(out, line);

  const write = (lines) => {
    out.textContent += `${lines.join('\n')}\n`;
    out.scrollTop = out.scrollHeight;
  };

  write([
    'StitchRIP reference session 0.1.0',
    'This shell reads repository facts. It does not run host commands.',
    "Type 'help' for the commands it does have."
  ]);

  const history = [];
  let cursor = 0;

  const run = (raw) => {
    const command = raw.trim();
    if (!command) return;
    history.push(command);
    cursor = history.length;
    write([`stitch@reaper-os:~$ ${command}`]);
    const result = shell(command);
    if (result === null) { out.textContent = ''; return; }
    write(result);
  };

  function shell(raw) {
    const [name] = raw.split(/\s+/);
    const data = STATE.data;
    switch (name) {
      case 'help':
        return [
          '  help      this list',
          '  ver       desktop and shell version',
          '  status    host, python and package versions',
          '  qaz       academy catalogue counts',
          '  vera      Vera Bishop rig status',
          '  art       art reference provenance',
          '  clear     clear the transcript',
          '',
          'PTY sessions and 46 commands live in `python -m stitchreaperos.terminal`.'
        ];
      case 'ver':
        return [
          `StitchReaperOS reference desktop ${STATE.config.version}`,
          `mode: ${STATE.config.mode || 'reference'} · not the Godot session shell`,
          data ? `host: ${data.host.platform}` : 'host state: unavailable'
        ];
      case 'status':
        if (!data) return ['state endpoint unavailable'];
        return [
          `python       ${data.host.python}`,
          `machine      ${data.host.machine}`,
          `vera_bishop  ${data.packages.vera_bishop || '—'}`,
          `qaz_academy  ${data.packages.qaz_academy || '—'}`,
          `detail glb   ${data.vera.detail_glb ? 'present' : 'absent'}`,
          `engine       ${data.vera.engine_import ? 'import verified' : 'import not run'}`
        ];
      case 'qaz':
        if (!data || !data.catalog.available) return ['catalogue unavailable'];
        return [
          `${data.catalog.title} ${data.catalog.version}`,
          `tracks ${data.catalog.tracks} · modules ${data.catalog.modules} · lessons ${data.catalog.lessons}`,
          'design records only; no learner attempts are read.'
        ];
      case 'vera':
        return [
          'Vera Bishop — rig contract',
          `runtime  ${STATE.data ? STATE.data.vera.runtime_bones : 39} bones (canonical)`,
          `detail   ${STATE.data ? STATE.data.vera.detail_bones : 49} bones (parallel asset)`,
          `detail glb ${STATE.data?.vera.detail_glb ? 'present' : 'absent'}`,
          'engine import: not run — no Godot session here.'
        ];
      case 'art':
        return [
          'art/stitchreaperos — pulled from Google Drive 2026-11-07',
          'concept_board.png   1fC8s5Dg6lI-Li1BFZNOcy7ajZvTaE_JF',
          'ART_DIRECTION.md    1KS_cz4cGnrp4qYIndHABwnugGt-emxpf',
          'Open the Reference window to see the board.'
        ];
      case 'clear':
        return null;
      case 'sudo':
        return ['This is a reference shell. It has no privileges to give.'];
      default:
        return [`${name}: not a shell command here (see 'help')`];
    }
  }

  line.addEventListener('submit', (event) => {
    event.preventDefault();
    const value = input.value;
    input.value = '';
    run(value);
  });

  input.addEventListener('keydown', (event) => {
    if (event.key === 'ArrowUp' && history.length) {
      event.preventDefault();
      cursor = Math.max(0, cursor - 1);
      input.value = history[cursor] || '';
    }
    if (event.key === 'ArrowDown' && history.length) {
      event.preventDefault();
      cursor = Math.min(history.length, cursor + 1);
      input.value = history[cursor] || '';
    }
  });

  window.setTimeout(() => input.focus(), 40);
  return root;
}

/* ---- QAZ ----------------------------------------------------------------- */

function buildQaz() {
  const root = el('div', 'panel');
  const data = STATE.data?.catalog;
  const head = el('div', 'panel__head');
  head.append(
    el('h2', 'panel__title', 'QAZ Academy'),
    el('span', 'panel__note', data ? `catalog ${data.version}` : 'offline')
  );
  root.append(head);

  if (!data || !data.available) {
    root.append(el('p', 'term__hint', 'Catalogue unavailable: qaz_academy/data/academy.json was not found.'));
    return root;
  }

  const stats = el('div', 'stats');
  for (const [value, label] of [[data.tracks, 'tracks'], [data.modules, 'modules'], [data.lessons, 'lessons']]) {
    const stat = el('div', 'stat');
    stat.append(el('span', 'stat__value', String(value)), el('span', 'stat__label', label));
    stats.append(stat);
  }
  root.append(stats);

  const list = el('div', 'rows');
  for (const track of data.track_list) {
    const row = el('div', 'track');
    row.append(
      el('span', 'track__title', track.title || track.id),
      el('span', 'track__count', `${track.modules} modules · ${track.lessons} lessons`)
    );
    list.append(row);
  }
  root.append(list);
  root.append(el('p', 'term__hint', 'Read-only: counts come from the catalog file, not from a learner ledger.'));
  return root;
}

/* ---- Vera ---------------------------------------------------------------- */

function buildVera() {
  const root = el('div', 'panel');
  const data = STATE.data?.vera;
  const head = el('div', 'panel__head');
  head.append(el('h2', 'panel__title', 'Vera Bishop'), el('span', 'panel__note', 'rig contract'));
  root.append(head);

  const rows = el('div', 'rows');
  const add = (label, value, note) => {
    const row = el('div', 'row');
    row.append(el('b', '', label));
    const right = el('span', '', value);
    if (note) right.append(el('small', '', ` ${note}`));
    row.append(right);
    rows.append(row);
  };

  add('Runtime', `${data ? data.runtime_bones : 39} bones`, 'canonical');
  add('Detail', `${data ? data.detail_bones : 49} bones`, 'parallel asset');
  add('Detail GLB', data?.detail_glb ? 'present' : 'absent', data?.detail_glb_bytes ? `${(data.detail_glb_bytes / 1048576).toFixed(1)} MB` : '');
  add('Godot import', data?.engine_import ? 'verified' : 'not run', '');
  add('Visual review', 'not run', '');
  root.append(rows);

  root.append(el('p', data?.engine_import ? 'callout callout--ok' : 'callout',
    data?.engine_import
      ? 'The detail asset has been imported and checked in an engine.'
      : 'The 49-bone asset passes rest-pose and weight verification only. It has not been imported into Godot, skinned, or reviewed.'));
  return root;
}

/* ---- reference ----------------------------------------------------------- */

function buildReference() {
  const root = el('div', 'panel');
  const head = el('div', 'panel__head');
  head.append(el('h2', 'panel__title', 'Reference board'), el('span', 'panel__note', 'from Drive'));
  root.append(head);

  const figure = el('figure', 'figure');
  const img = document.createElement('img');
  img.src = '/art/stitchreaperos/concept_board.png';
  img.alt = 'StitchReaperOS UEFI, desktop, terminal and hardware concept mockups';
  img.loading = 'lazy';
  const caption = el('figcaption', 'figure');
  caption.textContent = 'StitchReaper_OS_concept_board.png · Drive 2026-10-28 · 1536 × 1024';
  figure.append(img, caption);
  root.append(figure);

  const swatches = el('div', 'swatches');
  for (const [name, value] of [
    ['void', '#020507'], ['panel', '#070f18'], ['cyan', '#4de6e0'], ['ice', '#a4f7ff'],
    ['gold', '#d9b673'], ['silver', '#cfe1e6'], ['muted', '#6f8d97'], ['violet', '#8f7bd6']
  ]) {
    const swatch = el('div', 'swatch');
    const chip = el('span', 'swatch__chip');
    chip.style.background = value;
    swatch.append(chip, el('span', 'swatch__name', name));
    swatches.append(swatch);
  }
  root.append(swatches);

  const link = document.createElement('a');
  link.className = 'link';
  link.href = '/art/stitchreaperos/ART_DIRECTION.md';
  link.target = '_blank';
  link.rel = 'noreferrer';
  link.textContent = 'Open the locked art direction';
  root.append(el('p', 'term__hint', 'Window bodies stay flat; the prismatic treatment belongs to the boot plate and the control glyphs.'));
  root.append(link);
  return root;
}

/* ---- start --------------------------------------------------------------- */

async function loadState() {
  try {
    const response = await fetch('/api/state', { cache: 'no-store' });
    if (!response.ok) throw new Error(`HTTP ${response.status}`);
    STATE.data = await response.json();
  } catch (error) {
    STATE.data = null;
    const note = $('st-note');
    if (note) note.textContent = 'state endpoint offline';
  }
  renderStatus();
}

async function loadConfig() {
  try {
    const response = await fetch('/desktop/desktop.json', { cache: 'no-store' });
    if (!response.ok) throw new Error(`HTTP ${response.status}`);
    STATE.config = { ...FALLBACK, ...(await response.json()) };
  } catch (error) {
    STATE.config = FALLBACK;
  }
}

async function start() {
  await Promise.all([loadConfig(), loadState()]);
  buildDock();
  startClock();
  boot();
  openWindow('terminal');
}

start();
