/* QAZ Store — one unified client for the mobile layout and the desktop layout.
   Both layouts render the same app registry, the same window shell and the same
   terminal / games components. Layout only changes placement (rail left vs dock). */
(() => {
  "use strict";

  const state = {
    snapshot: null,
    activeApp: null,
    layout: "auto",
    terminalLog: [],
    rpg: null,
    rpgNotice: "",
    rpgName: "Bladebearer",
    rpgSlot: "1",
    academy: { query: "", results: null, lesson: null, error: "" },
    math: { result: null, error: "", subject: "", difficulty: "easy", count: "5", seed: "" },
    personas: { qaz: [], vera: [] },
    calc: { current: "", result: "", log: [], error: "" },
  };

  const $ = (id) => document.getElementById(id);
  const media = window.matchMedia("(max-width: 800px)");

  // ---- tiny DOM helper (builds nodes; never injects markup) ------------------

  function append(node, kids) {
    for (const kid of kids.flat(Infinity)) {
      if (kid === null || kid === undefined || kid === false) continue;
      node.append(kid instanceof Node ? kid : document.createTextNode(String(kid)));
    }
  }

  function h(tag, props, ...kids) {
    const node = document.createElement(tag);
    for (const [key, value] of Object.entries(props || {})) {
      if (value === null || value === undefined || value === false) continue;
      if (key === "class") node.className = value;
      else if (key === "dataset") Object.assign(node.dataset, value);
      else if (key === "style") Object.assign(node.style, value);
      else if (key.startsWith("on") && typeof value === "function") node.addEventListener(key.slice(2), value);
      else if (key in node && key !== "list" && typeof value !== "object") node[key] = value;
      else node.setAttribute(key, value === true ? "" : String(value));
    }
    append(node, kids);
    return node;
  }

  async function api(path, body) {
    try {
      const options = body === undefined
        ? { headers: { Accept: "application/json" } }
        : { method: "POST", headers: { "Content-Type": "application/json", Accept: "application/json" }, body: JSON.stringify(body) };
      const response = await fetch(path, options);
      const data = await response.json().catch(() => ({ ok: false, error: "Bad response from the local host." }));
      return data && typeof data === "object" ? data : { ok: false, error: "Bad response from the local host." };
    } catch (error) {
      return { ok: false, error: "Cannot reach the local host: " + error.message };
    }
  }

  // ---- layout: auto | desktop | mobile (same DOM, CSS moves the rail) --------

  function effectiveLayout() {
    if (state.layout === "auto") return media.matches ? "mobile" : "desktop";
    return state.layout;
  }

  function applyLayout(mode, persist = true) {
    state.layout = ["auto", "mobile", "desktop"].includes(mode) ? mode : "auto";
    document.body.dataset.layout = state.layout;
    if (persist) {
      try { localStorage.setItem("qaz-layout", state.layout); } catch (_) { /* private mode */ }
    }
    const select = $("layout-select");
    if (select) select.value = state.layout;
    renderStatus();
  }

  function statusItem(text) {
    return h("span", { class: "status-item" }, h("span", { class: "status-dot" }), text);
  }

  function renderStatus() {
    const bar = $("qaz-status");
    if (!bar) return;
    const items = [];
    const effective = effectiveLayout();
    items.push(statusItem(`layout: ${state.layout}${state.layout === "auto" ? ` → ${effective}` : ""}`));
    if (state.snapshot) {
      const snap = state.snapshot;
      const scopes = (snap.personas && snap.personas.scopes) || {};
      const academyStats = (snap.academy && snap.academy.stats) || {};
      items.push(statusItem(`QAZ Store v${snap.version}`));
      items.push(statusItem(`academy ${(snap.academy && snap.academy.version) || "?"} · ${academyStats.lessons ?? "?"} lessons`));
      items.push(statusItem(`personas: ${scopes.qaz || "qaz-persona"} + ${scopes.vera || "vera-bishop"}`));
      items.push(statusItem("one registry · one window"));
    }
    bar.replaceChildren(...items);
  }

  // ---- routing -----------------------------------------------------------------

  function openApp(id) {
    const current = decodeURIComponent((location.hash || "").replace(/^#\/?/, "")).trim().toLowerCase();
    if (current === id) showApp(id);
    else location.hash = id;
  }

  function route() {
    const id = decodeURIComponent((location.hash || "").replace(/^#\/?/, "")).trim().toLowerCase();
    const valid = state.snapshot && state.snapshot.store.apps.some((app) => app.id === id) ? id : null;
    if (valid !== state.activeApp) showApp(valid);
  }

  function showApp(id) {
    state.activeApp = id;
    const home = $("qaz-home");
    const win = $("qaz-window");
    document.querySelectorAll(".rail-app").forEach((button) => {
      button.classList.toggle("active", button.dataset.app === id);
    });
    if (!id) {
      home.hidden = false;
      win.hidden = true;
      renderHome();
      window.scrollTo({ top: 0 });
      return;
    }
    const app = state.snapshot.store.apps.find((item) => item.id === id);
    home.hidden = true;
    win.hidden = false;
    $("window-title").textContent = app.name;
    $("window-sub").textContent = app.tagline;
    $("window-badge").textContent = app.badge;
    renderWindow();
    window.scrollTo({ top: 0 });
  }

  function refreshWindow() {
    if (state.activeApp) renderWindow();
  }

  function renderWindow() {
    const body = $("window-body");
    body.replaceChildren();
    const id = state.activeApp;
    if (id === "terminal") renderTerminal(body);
    else if (id === "rpg") renderRpg(body);
    else if (id === "academy") renderAcademy(body);
    else if (id === "math") renderMath(body);
    else if (id === "qaz-ai") renderPersona(body, "qaz");
    else if (id === "vera-ai") renderPersona(body, "vera");
    else if (id === "calculator") renderCalculator(body);
    else body.append(h("p", { class: "notice" }, "Unknown app."));
  }

  // ---- store home + rail -------------------------------------------------------

  function appCard(app) {
    return h("button", {
      class: "app-card",
      type: "button",
      dataset: { accent: app.accent, app: app.id },
      onclick: () => openApp(app.id),
    },
      h("div", { class: "app-card-top" },
        h("span", { class: "app-badge" }, app.badge),
        h("span", { class: "app-cmd" }, `terminal: ${app.terminal_command}`)),
      h("h3", { class: "app-name" }, app.name),
      h("p", { class: "app-tagline" }, app.tagline),
      h("span", { class: "app-open" }, "Open →"));
  }

  function renderHome() {
    const root = $("qaz-home");
    root.replaceChildren();
    const snap = state.snapshot;
    const personas = snap.personas || {};
    const scopes = personas.scopes || {};
    const academy = snap.academy || {};
    const mathData = snap.math || {};
    const mathSummary = mathData.summary || {};
    const rpg = state.rpg || snap.rpg || {};
    const player = rpg.player || {};
    const chips = [
      h("span", { class: "chip" }, `v${snap.version}`),
      h("span", { class: "chip" }, `Rootless Sword ${rpg.version || "1.00"}`),
      h("span", { class: "chip" }, `academy ${academy.version || "?"} · ${academy.stats ? academy.stats.lessons : "?"} lessons`),
      h("span", { class: "chip" }, `math ${mathSummary.subject_count ?? "?"} subjects`),
      h("span", { class: "chip" }, `scopes ${scopes.qaz || "qaz-persona"} / ${scopes.vera || "vera-bishop"}`),
      h("span", { class: "chip" }, `layout ${effectiveLayout()}`),
    ];
    root.append(h("section", { class: "home-hero" },
      h("p", { class: "hero-kicker" }, "QAZ STORE · UNIFIED SHELL"),
      h("h2", { class: "hero-title" }, "One store. Two layouts. Same apps, same wiring."),
      h("p", { class: "hero-sub" }, "The terminal, Rootless Sword, QAZ Academy, Math Generator and both personas open in the same window. The mobile layout docks the rail at the bottom; the desktop layout keeps it on the left. Both render the same app registry, so the views never clash."),
      h("div", { class: "hero-chips" }, chips),
      h("div", { class: "hero-chips" },
        h("button", { class: "chip", type: "button", onclick: () => openApp("terminal") }, "Open terminal →"),
        h("button", { class: "chip", type: "button", onclick: () => openApp("rpg") }, `Continue Rootless Sword · Lv ${player.level ?? 1} →`),
        h("button", { class: "chip", type: "button", onclick: () => openApp("academy") }, "Open QAZ Academy →"),
        h("button", { class: "chip", type: "button", onclick: () => openApp("math") }, "Open Math Generator →"))));

    const recent = snap.store.recent || [];
    if (recent.length) {
      const row = h("div", { class: "hero-chips" });
      for (const app of recent) {
        row.append(h("button", { class: "chip", type: "button", onclick: () => openApp(app.id) }, `↺ ${app.name}`));
      }
      root.append(h("section", { class: "shelf" },
        h("div", { class: "shelf-head" }, h("h3", { class: "shelf-title" }, "Recent"), h("p", { class: "shelf-note" }, "Opened in this session.")),
        row));
    }

    for (const section of snap.store.sections) {
      const grid = h("div", { class: "app-grid" });
      for (const app of section.apps) grid.append(appCard(app));
      root.append(h("section", { class: "shelf", dataset: { section: section.id } },
        h("div", { class: "shelf-head" },
          h("h3", { class: "shelf-title" }, section.title),
          h("p", { class: "shelf-note" }, section.note)),
        grid));
    }
  }

  function renderRail() {
    const rail = $("qaz-rail");
    rail.replaceChildren();
    for (const section of state.snapshot.store.sections) {
      const group = h("div", { class: "rail-section", dataset: { section: section.id } },
        h("h2", { class: "rail-heading" }, section.title));
      for (const app of section.apps) {
        group.append(h("button", {
          class: "rail-app",
          type: "button",
          dataset: { app: app.id },
          title: `${app.name} — ${app.tagline}`,
          "aria-label": `Open ${app.name}`,
        },
          h("span", { class: "rail-badge" }, app.badge),
          h("span", { class: "rail-name" }, app.name)));
      }
      rail.append(group);
    }
  }

  // ---- terminal ----------------------------------------------------------------

  function renderTerminalLog(out) {
    out.textContent = state.terminalLog.length ? state.terminalLog.join("\n\n") : "QAZ Terminal — type help to list every command.";
    out.scrollTop = out.scrollHeight;
  }

  function renderTerminal(container) {
    const wrap = h("div", { class: "app-terminal" });
    const out = h("pre", { class: "terminal-out", "aria-live": "polite", tabindex: "0" });
    renderTerminalLog(out);

    const chips = h("div", { class: "chips", "aria-label": "Command palette" });
    for (const spec of state.snapshot.terminal_commands || []) {
      const chip = h("button", { class: "chip", type: "button", title: `${spec.summary} — example: ${spec.sample}`, dataset: { command: spec.name } }, spec.name);
      chips.append(chip);
    }

    const input = h("input", {
      type: "text",
      id: "terminal-input",
      placeholder: "Type a command — help, store, open rpg, calc 2+2, qaz …",
      autocomplete: "off",
      spellcheck: "false",
      "aria-label": "Terminal command",
    });
    const form = h("form", { class: "terminal-form" },
      h("span", { class: "prompt", "aria-hidden": "true" }, "qaz>"),
      input,
      h("button", { class: "btn primary", type: "submit" }, "Run"));

    chips.addEventListener("click", (event) => {
      const chip = event.target.closest("button[data-command]");
      if (!chip) return;
      const spec = (state.snapshot.terminal_commands || []).find((item) => item.name === chip.dataset.command);
      if (spec) {
        input.value = spec.sample;
        input.focus();
        input.setSelectionRange(input.value.length, input.value.length);
      }
    });

    form.addEventListener("submit", async (event) => {
      event.preventDefault();
      const command = input.value.trim();
      if (!command) return;
      input.value = "";
      state.terminalLog.push("qaz> " + command);
      const result = await api("/api/terminal", { command });
      if (result.clear) {
        state.terminalLog = [];
      } else if (result.output) {
        state.terminalLog.push(result.output);
      } else if (!result.ok) {
        state.terminalLog.push("error: " + (result.error || "command failed"));
      }
      const data = result.data || {};
      if (data.state) state.rpg = data.state;
      if (data.rpg) state.rpg = data.rpg;
      renderTerminalLog(out);
      input.focus();
      if (result.open_app) {
        state.terminalLog.push(`[window] opened ${result.open_app}`);
        openApp(result.open_app);
      }
    });

    wrap.append(out, chips, form);
    container.append(wrap);
    setTimeout(() => input.focus(), 0);
  }

  // ---- Rootless Sword (QAZ RPG) -------------------------------------------------

  function barRow(label, value, max, fillClass) {
    const pct = max > 0 ? Math.max(0, Math.min(100, (value / max) * 100)) : 0;
    return h("div", { class: "bar-row" },
      h("div", { class: "bar-label" }, h("span", {}, label), h("span", {}, `${value} / ${max}`)),
      h("div", { class: "bar" }, h("div", { class: `bar-fill ${fillClass}`, style: { width: pct + "%" } })));
  }

  async function rpgCall(path, body) {
    state.rpgNotice = "";
    const result = await api(path, body);
    if (result.state) {
      state.rpg = result.state;
    } else if (result.ok) {
      const fresh = await api("/api/rpg/state");
      if (fresh && fresh.state) state.rpg = fresh.state;
    }
    if (!result.ok) {
      state.rpgNotice = result.error || "That action did not work.";
    } else if (result.text) {
      state.rpgNotice = result.text;
    } else if (result.lines && result.lines.length) {
      state.rpgNotice = result.lines[result.lines.length - 1];
    }
    refreshWindow();
  }

  function renderRpg(container) {
    const s = state.rpg || state.snapshot.rpg;
    const player = s.player;
    const panel = h("div", { class: "app-panel" });
    panel.append(h("div", { class: "panel-head" },
      h("h2", { class: "panel-title" }, `${s.game} — ${s.subtitle}`),
      h("p", { class: "panel-sub" }, `v${s.version} · ${s.zone.name} · Rootless Crown ${s.ending ? "cut" : "waiting"}`)));
    if (state.rpgNotice) panel.append(h("p", { class: "notice ok" }, state.rpgNotice));
    if (s.ending) {
      panel.append(h("p", { class: "lesson-focus" }, "The Rootless Crown falls. The Spire lets the morning in. You can keep exploring, or start a new game."));
    }

    const left = h("div", { class: "rpg-col" });
    const right = h("div", { class: "rpg-col" });

    // Bearer card
    const stats = h("div", { class: "stat-grid" },
      h("div", { class: "stat" }, h("span", { class: "stat-label" }, "Level"), h("span", { class: "stat-value" }, player.level)),
      h("div", { class: "stat" }, h("span", { class: "stat-label" }, "Attack"), h("span", { class: "stat-value" }, player.atk)),
      h("div", { class: "stat" }, h("span", { class: "stat-label" }, "Defense"), h("span", { class: "stat-value" }, player.defense)),
      h("div", { class: "stat" }, h("span", { class: "stat-label" }, "Shards"), h("span", { class: "stat-value" }, player.shards)),
      h("div", { class: "stat" }, h("span", { class: "stat-label" }, "Potions"), h("span", { class: "stat-value" }, player.potions)),
      h("div", { class: "stat" }, h("span", { class: "stat-label" }, "Roots"), h("span", { class: "stat-value" }, `${player.roots}/5`)));
    left.append(h("div", { class: "rpg-card" },
      h("h3", {}, `Bearer · ${player.name}`),
      barRow("HP", player.hp, player.max_hp, "hp"),
      barRow("SP", player.sp, player.max_sp, "sp"),
      barRow("XP", player.xp, player.xp_next, ""),
      stats));

    // Zone card
    const zoneActions = h("div", { class: "rpg-actions" },
      h("button", { class: "btn primary", type: "button", disabled: !!s.battle || s.ending, onclick: () => rpgCall("/api/rpg/explore", {}) }, "Explore"),
      h("button", { class: "btn", type: "button", disabled: !!s.battle || s.ending, onclick: () => rpgCall("/api/rpg/boss", {}) }, "Challenge boss"));
    left.append(h("div", { class: "rpg-card" },
      h("h3", {}, `Zone · ${s.zone.name} ${s.zone.cleared ? "· root bound" : "· root open"}`),
      h("p", { class: "panel-sub" }, s.zone.blurb),
      zoneActions));

    // Battle card
    if (s.battle) {
      const battle = s.battle;
      const enemy = battle.enemy;
      const skillButtons = h("div", { class: "rpg-actions" });
      const skillMap = Object.fromEntries(s.skills.map((skill) => [skill.id, skill]));
      for (const id of ["attack", "sever", "root", "cut", "break"]) {
        const skill = skillMap[id];
        if (!skill) continue;
        const label = `${skill.name}${skill.cost ? ` · ${skill.cost} SP` : ""}${skill.unlocked ? "" : ` · Lv ${skill.level}`}`;
        skillButtons.append(h("button", {
          class: "btn small skill",
          type: "button",
          title: skill.detail,
          disabled: !skill.unlocked,
          dataset: { action: id },
          onclick: () => rpgCall("/api/rpg/action", { action: id }),
        }, label));
      }
      skillButtons.append(
        h("button", { class: "btn small", type: "button", title: "Guard: cut incoming damage and gain 2 SP.", dataset: { action: "guard" }, onclick: () => rpgCall("/api/rpg/action", { action: "guard" }) }, "Guard · +2 SP"),
        h("button", { class: "btn small", type: "button", title: "Drink a potion to recover up to 32 HP.", disabled: player.potions <= 0, dataset: { action: "potion" }, onclick: () => rpgCall("/api/rpg/action", { action: "potion" }) }, `Potion (${player.potions})`),
        h("button", { class: "btn small ghost", type: "button", title: "Try to leave a normal battle. Bosses block the way.", dataset: { action: "flee" }, onclick: () => rpgCall("/api/rpg/action", { action: "flee" }) }, "Flee"));
      left.append(h("div", { class: "rpg-card battle-card" },
        h("h3", {}, `Battle · ${enemy.name}${battle.boss ? " · BOSS" : ""} · turn ${battle.turn}`),
        h("p", { class: "panel-sub" }, enemy.line),
        barRow("Enemy HP", battle.enemy_hp, battle.enemy_max_hp, "enemy"),
        skillButtons));
    }

    // Zones card
    const zoneList = h("div", { class: "zone-list" });
    for (const zone of s.zones) {
      const current = zone.id === s.zone.id;
      const stateText = zone.cleared ? "cleared" : zone.unlocked ? "open" : "locked";
      zoneList.append(h("button", {
        class: `zone-btn${current ? " current" : ""}`,
        type: "button",
        disabled: !zone.unlocked || !!s.battle || current,
        title: zone.blurb,
        onclick: () => rpgCall("/api/rpg/travel", { zone: zone.id }),
      },
        h("span", {}, `${zone.name}${current ? " · here" : ""}`, h("br"), h("span", { class: "panel-sub" }, `boss: ${zone.boss_name}`)),
        h("span", { class: "zone-state" }, stateText)));
    }
    right.append(h("div", { class: "rpg-card" }, h("h3", {}, "Zones"), zoneList));

    // Quests
    const questList = h("div", { class: "quest-list" });
    for (const quest of s.quests) {
      questList.append(h("div", { class: `quest${quest.done ? " done" : ""}` },
        `${quest.done ? "✓" : "○"} ${quest.title} — ${quest.detail}`));
    }
    right.append(h("div", { class: "rpg-card" }, h("h3", {}, "Quests"), questList));

    // Saves + new game
    const slotSelect = h("select", { class: "input", "aria-label": "Save slot" },
      ...[1, 2, 3, 4, 5].map((slot) => h("option", { value: String(slot) }, `Slot ${slot}${(s.saves || []).includes(slot) ? " · saved" : ""}`)));
    slotSelect.value = state.rpgSlot;
    slotSelect.addEventListener("change", () => { state.rpgSlot = slotSelect.value; });
    const nameInput = h("input", { class: "input", type: "text", value: state.rpgName, maxlength: "24", placeholder: "Bearer name", "aria-label": "New bearer name" });
    nameInput.addEventListener("input", () => { state.rpgName = nameInput.value; });
    right.append(h("div", { class: "rpg-card" },
      h("h3", {}, "Saves"),
      h("div", { class: "rpg-actions" }, slotSelect,
        h("button", { class: "btn small", type: "button", onclick: () => rpgCall("/api/rpg/save", { slot: state.rpgSlot }) }, "Save"),
        h("button", { class: "btn small", type: "button", disabled: !(s.saves || []).length, onclick: () => rpgCall("/api/rpg/load", { slot: state.rpgSlot }) }, "Load")),
      h("p", { class: "panel-sub" }, (s.saves || []).length ? `Saved slots: ${s.saves.join(", ")}` : "No saved slots yet. Saves live in your local state folder."),
      h("h3", {}, "New game"),
      h("div", { class: "rpg-actions" }, nameInput,
        h("button", { class: "btn small", type: "button", onclick: () => rpgCall("/api/rpg/new", { name: state.rpgName || "Bladebearer" }) }, "New game"))));

    // Log
    right.append(h("div", { class: "rpg-card" },
      h("h3", {}, "Log"),
      h("pre", { class: "rpg-log", "aria-live": "polite" }, (s.log || []).slice(-18).join("\n") || "The Spire is quiet.")));

    panel.append(h("div", { class: "rpg-layout" }, left, right));
    container.append(panel);
  }

  // ---- QAZ Academy ---------------------------------------------------------------

  async function openLesson(id) {
    state.academy.error = "";
    const result = await api("/api/academy/lesson", { lesson_id: id });
    if (result.ok) state.academy.lesson = result.lesson;
    else { state.academy.lesson = null; state.academy.error = result.error || "Lesson not found."; }
    refreshWindow();
  }

  function renderAcademy(container) {
    const ac = state.snapshot.academy || {};
    const data = state.academy;
    const panel = h("div", { class: "app-panel" });
    if (ac.error) {
      panel.append(h("p", { class: "notice" }, ac.error));
      container.append(panel);
      return;
    }
    const stats = ac.stats || {};
    panel.append(h("div", { class: "panel-head" },
      h("h2", { class: "panel-title" }, "QAZ Academy"),
      h("p", { class: "panel-sub" }, `v${ac.version} · ${stats.tracks} tracks · ${stats.modules} modules · ${stats.lessons} lessons · ${stats.hours} hours — read live from qaz_academy`)));

    const trackGrid = h("div", { class: "track-grid" });
    for (const track of ac.tracks || []) {
      trackGrid.append(h("div", { class: "track-card" },
        h("strong", {}, track.title),
        h("span", {}, `${track.id} · ${track.modules} modules · ${track.lessons} lessons`)));
    }
    panel.append(trackGrid);

    const queryInput = h("input", {
      class: "input",
      type: "search",
      value: data.query,
      placeholder: "Search the academy — place value, fractions, worksheet, proof …",
      "aria-label": "Search lessons",
    });
    const form = h("form", { class: "search-form" },
      queryInput,
      h("button", { class: "btn primary", type: "submit" }, "Search"));
    form.addEventListener("submit", async (event) => {
      event.preventDefault();
      const query = queryInput.value.trim();
      if (!query) return;
      data.query = query;
      const result = await api("/api/academy/search", { query, top: 10 });
      if (result.ok) { data.results = result.results; data.error = ""; }
      else { data.results = []; data.error = result.error || "Search failed."; }
      refreshWindow();
    });
    panel.append(form);

    if (data.error) panel.append(h("p", { class: "notice" }, data.error));

    if (data.results) {
      if (!data.results.length) {
        panel.append(h("p", { class: "panel-sub" }, `No lessons matched “${data.query}”.`));
      } else {
        const list = h("div", { class: "result-list" });
        for (const row of data.results) {
          list.append(h("button", {
            class: "result-btn",
            type: "button",
            dataset: { lesson: row.id },
            onclick: () => openLesson(row.id),
          },
            h("strong", {}, row.id),
            h("span", {}, `${row.title} — ${row.track_title} ${row.level} · ${row.minutes} min`)));
        }
        panel.append(h("div", { class: "shelf-head" },
          h("h3", { class: "shelf-title" }, `${data.results.length} result(s) for “${data.query}”`),
          h("p", { class: "shelf-note" }, "Pick a lesson to open the full pack.")), list);
      }
    }

    if (data.lesson) {
      const lesson = data.lesson;
      const card = h("article", { class: "lesson-card" });
      card.append(
        h("h3", {}, lesson.title),
        h("p", { class: "lesson-meta" }, `${lesson.id} · ${lesson.track_title || ""} / ${lesson.module_title || ""} · ${lesson.minutes} min · status ${lesson.status || "authored"} · prereqs ${(lesson.prereqs || lesson.prerequisites || []).length ? (lesson.prereqs || lesson.prerequisites).join(", ") : "none"}`),
        h("p", { class: "lesson-focus" }, lesson.focus || ""),
        h("p", { class: "panel-sub" }, `Task: ${lesson.task || "—"}`),
        h("p", { class: "panel-sub" }, `Evidence: ${lesson.evidence || "—"}`));
      const body = lesson.deep_markdown || (typeof lesson.deep === "string" && lesson.deep.startsWith("#") ? lesson.deep : "");
      if (body) card.append(h("pre", { class: "lesson-body" }, body));
      else if (lesson.deep) card.append(h("p", { class: "panel-sub" }, `Full pack source: ${lesson.deep}`));
      panel.append(card);
    } else if (!data.results) {
      panel.append(h("p", { class: "panel-sub" }, "Search a topic or keyword to find a lesson. Lesson IDs look like MATH-L0-01-01."));
    }
    container.append(panel);
  }

  // ---- Math Generator -------------------------------------------------------------

  async function generateMath(body) {
    const result = await api("/api/math/generate", body);
    if (result.ok) { state.math.result = result; state.math.error = ""; }
    else { state.math.result = null; state.math.error = result.error || "Generation failed."; }
    refreshWindow();
  }

  function renderMath(container) {
    const mathData = state.snapshot.math || {};
    const summary = mathData.summary || {};
    const subjects = mathData.subjects || [];
    const ms = state.math;
    const panel = h("div", { class: "app-panel" });
    if (mathData.error) {
      panel.append(h("p", { class: "notice" }, mathData.error));
      container.append(panel);
      return;
    }
    panel.append(h("div", { class: "panel-head" },
      h("h2", { class: "panel-title" }, "Math Generator"),
      h("p", { class: "panel-sub" }, `v${summary.version} · ${summary.subject_count} subjects (${summary.generated_subjects} with templates, ${summary.template_count} templates) · generator_v3.js · node ${summary.node_available ? "ready" : "missing"}`)));

    const subjectSelect = h("select", { class: "input", "aria-label": "Subject" },
      ...subjects.map((name) => h("option", { value: name }, name)));
    if (!ms.subject || !subjects.includes(ms.subject)) ms.subject = subjects[0] || "";
    subjectSelect.value = ms.subject;

    const difficultySelect = h("select", { class: "input", "aria-label": "Difficulty" },
      h("option", { value: "easy" }, "Easy"),
      h("option", { value: "medium" }, "Medium"),
      h("option", { value: "hard" }, "Hard"),
      h("option", { value: "mixed" }, "Mixed"));
    difficultySelect.value = ms.difficulty;

    const countInput = h("input", { class: "input", type: "number", min: "1", max: "20", value: ms.count, "aria-label": "Problem count", style: { width: "86px" } });
    const seedInput = h("input", { class: "input", type: "number", value: ms.seed, placeholder: "seed (optional)", "aria-label": "Seed (optional)", style: { width: "150px" } });

    const form = h("form", { class: "math-form" },
      subjectSelect, difficultySelect, countInput, seedInput,
      h("button", { class: "btn primary", type: "submit" }, "Generate"));
    form.addEventListener("submit", (event) => {
      event.preventDefault();
      ms.subject = subjectSelect.value;
      ms.difficulty = difficultySelect.value;
      ms.count = countInput.value || "5";
      ms.seed = seedInput.value.trim();
      const body = { subject: ms.subject, difficulty: ms.difficulty, count: Number(ms.count) || 5 };
      if (ms.seed !== "" && Number.isFinite(Number(ms.seed))) body.seed = Math.trunc(Number(ms.seed));
      generateMath(body);
    });
    panel.append(form);
    panel.append(h("p", { class: "panel-sub" }, "Problems come from the real math_engine templates. Set a seed to get the same set again."));

    if (ms.error) panel.append(h("p", { class: "notice" }, ms.error));

    if (ms.result) {
      const result = ms.result;
      panel.append(h("div", { class: "shelf-head" },
        h("h3", { class: "shelf-title" }, `${result.subject} · ${result.difficulty}`),
        h("p", { class: "shelf-note" }, `${(result.problems || []).length} problem(s)${result.requested && result.requested.seed !== null && result.requested.seed !== undefined ? ` · seed ${result.requested.seed}` : ""}`)));
      const list = h("div", { class: "problem-list" });
      (result.problems || []).forEach((problem, index) => {
        list.append(h("article", { class: "problem-card" },
          h("p", { class: "problem-expr" }, `${index + 1}. ${problem.expr}`),
          h("details", { open: index === 0 },
            h("summary", {}, "Steps and answer"),
            h("ol", {}, (problem.steps || []).map((step) => h("li", {}, step))),
            h("p", { class: "problem-answer" }, `Answer: ${typeof problem.answer === "object" ? JSON.stringify(problem.answer) : problem.answer}`))));
      });
      panel.append(list);
    }
    container.append(panel);
  }

  // ---- personas: QAZ AI and Vera Bishop AI -----------------------------------------

  function personaMeta(persona, data) {
    if (persona === "qaz") {
      const parts = [`move ${data.move}`, data.allowed ? "allowed" : "refused", `scope ${data.scope}`];
      if (data.citation) parts.push(`cite ${data.citation}`);
      return parts.join(" · ");
    }
    const parts = [`route ${data.route}`, `status ${data.status}`, `verification ${data.verification}`, `scope ${data.scope}`];
    if (data.citations && data.citations.length) parts.push(`citations ${data.citations.join(", ")}`);
    return parts.join(" · ");
  }

  async function veraTick() {
    const result = await api("/api/vera/tick", { ticks: 1 });
    if (!result.ok) {
      state.personas.vera.push({ who: "system", text: "error: " + (result.error || "tick failed") });
    } else {
      const run = result.result;
      const lines = [`tick ${run.ticks} · mood ${run.mood} · scope ${run.scope}`];
      for (const report of run.reports || []) {
        lines.push(report.summary);
        lines.push("saw: " + (report.attention || []).join(", "));
        lines.push(`did: ${report.action} → ${report.target} (${report.reason})`);
      }
      state.personas.vera.push({ who: "system", text: lines.join("\n") });
    }
    refreshWindow();
  }

  function renderPersona(container, persona) {
    const info = ((state.snapshot.personas || {})[persona]) || {};
    const isQaz = persona === "qaz";
    const panel = h("div", { class: "app-panel" });
    panel.append(h("div", { class: "panel-head" },
      h("h2", { class: "panel-title" }, isQaz ? "QAZ AI" : "Vera Bishop AI"),
      h("p", { class: "panel-sub" }, isQaz ? "Wired to the real qaz_persona session." : "Wired to the real vera_bishop front router, identity and tick loop.")));

    const layout = h("div", { class: "persona-layout" });
    const card = h("div", { class: "persona-card" });
    if (info.error) {
      card.append(h("p", { class: "notice" }, info.error));
      card.append(h("p", { class: "panel-sub" }, "The persona package did not load. The other persona still works."));
    } else if (isQaz) {
      const st = info.state || {};
      card.append(
        h("h3", {}, "QAZ · teaching persona"),
        h("p", {}, `v${info.version} · scope ${info.scope} · student ${info.student || "operator"}`),
        h("p", { class: "persona-quote" }, info.opening || ""),
        h("p", {}, `Turns: ${st.turns ?? 0} · last move: ${st.last_move || "none"}`));
    } else {
      const id = info.identity || {};
      card.append(h("h3", {}, `${id.name || "Vera Bishop"}${id.alias ? " · " + id.alias : ""}`));
      card.append(h("p", {}, `v${info.version} · scope ${info.scope} · ${id.pronouns || ""}${id.role ? " · " + id.role : ""}`));
      if (id.voice) card.append(h("p", {}, `Voice: ${id.voice}`));
      if (id.values && id.values.length) card.append(h("p", {}, `Values: ${id.values.join(", ")}`));
      if (id.self_description) card.append(h("p", { class: "persona-quote" }, id.self_description));
      card.append(h("button", { class: "btn small", type: "button", onclick: veraTick }, "Run Vera tick"));
      card.append(h("p", { class: "panel-sub" }, "The tick runs the real Vera loop in its sandbox world. Each tick is remembered in the vera scope only."));
    }
    layout.append(card);

    const chatCard = h("div", { class: "persona-card" });
    const log = h("div", { class: "chat-log", "aria-live": "polite" });
    for (const message of state.personas[persona]) {
      const bubble = h("div", { class: `msg ${message.who}` }, message.text);
      if (message.meta) bubble.append(h("span", { class: "msg-meta" }, message.meta));
      log.append(bubble);
    }
    const input = h("input", {
      class: "input",
      type: "text",
      placeholder: isQaz ? "Ask QAZ a question…" : "Ask Vera Bishop… (e.g. 12 km/h to m/s)",
      "aria-label": isQaz ? "Message QAZ AI" : "Message Vera Bishop AI",
    });
    const form = h("form", { class: "chat-form" }, input, h("button", { class: "btn primary", type: "submit" }, "Send"));
    form.addEventListener("submit", async (event) => {
      event.preventDefault();
      const message = input.value.trim();
      if (!message) return;
      input.value = "";
      const logList = state.personas[persona];
      logList.push({ who: "user", text: message });
      const result = await api("/api/personas/ask", { persona, message });
      if (result.ok) {
        logList.push({ who: "persona", text: result.text, meta: personaMeta(persona, result.data || {}) });
      } else {
        logList.push({ who: "system", text: "error: " + (result.error || "no reply") });
      }
      refreshWindow();
    });
    chatCard.append(log, form);
    layout.append(chatCard);
    panel.append(layout);
    container.append(panel);
    setTimeout(() => log.scrollTo({ top: log.scrollHeight }), 0);
  }

  // ---- calculator ------------------------------------------------------------------

  function renderCalculator(container) {
    const calc = state.calc;
    const panel = h("div", { class: "app-panel" });
    panel.append(h("div", { class: "panel-head" },
      h("h2", { class: "panel-title" }, "QAZ Calculator"),
      h("p", { class: "panel-sub" }, "Safe allow-list parser. Supports + - * / // % **, ^, parentheses, sqrt, abs, round, floor, ceil, sin, cos, tan, log, ln, log10, exp, pi, e.")));
    const input = h("input", { class: "input", type: "text", value: calc.current, placeholder: "e.g. sqrt(144) + 2^5", "aria-label": "Expression" });
    const form = h("form", { class: "calc-form" }, input, h("button", { class: "btn primary", type: "submit" }, "Evaluate"));
    form.addEventListener("submit", async (event) => {
      event.preventDefault();
      const expression = input.value.trim();
      if (!expression) return;
      calc.current = expression;
      const result = await api("/api/calc", { expression });
      if (result.ok) {
        calc.result = result.output;
        calc.error = "";
        calc.log.unshift(result.output);
        calc.log = calc.log.slice(0, 12);
      } else {
        calc.error = result.error || "Cannot evaluate that expression.";
      }
      refreshWindow();
    });
    panel.append(form);
    panel.append(h("div", { class: "calc-out", "aria-live": "polite" }, calc.result || "—"));
    if (calc.error) panel.append(h("p", { class: "notice" }, calc.error));
    if (calc.log.length) {
      const history = h("div", { class: "calc-history" });
      for (const line of calc.log) history.append(h("div", {}, line));
      panel.append(history);
    }
    container.append(panel);
  }

  // ---- boot ------------------------------------------------------------------------

  async function boot() {
    let saved = "auto";
    try { saved = localStorage.getItem("qaz-layout") || "auto"; } catch (_) { /* ignore */ }
    applyLayout(saved, false);
    $("layout-select").addEventListener("change", (event) => applyLayout(event.target.value));
    media.addEventListener("change", () => { if (state.layout === "auto") renderStatus(); });
    $("back-btn").addEventListener("click", () => { location.hash = ""; });
    $("home-btn").addEventListener("click", () => { location.hash = ""; });
    $("qaz-rail").addEventListener("click", (event) => {
      const button = event.target.closest(".rail-app");
      if (button) openApp(button.dataset.app);
    });
    window.addEventListener("hashchange", route);

    const snapshot = await api("/api/state");
    if (!snapshot || !snapshot.store) {
      $("qaz-home").append(h("p", { class: "notice" }, "Could not load QAZ Store state: " + ((snapshot && snapshot.error) || "no data")));
      return;
    }
    state.snapshot = snapshot;
    state.rpg = snapshot.rpg;
    const personas = snapshot.personas || {};
    state.personas.qaz = [{ who: "persona", text: (personas.qaz && personas.qaz.opening) || "QAZ is ready." }];
    const veraIdentity = (personas.vera && personas.vera.identity) || {};
    state.personas.vera = [{ who: "persona", text: veraIdentity.self_description || "Vera Bishop is ready." }];

    $("brand-sub").textContent = `restructured · v${snapshot.version} · ${snapshot.store.apps.length} apps`;
    document.title = `QAZ Store — v${snapshot.version}`;
    renderRail();
    renderHome();
    renderStatus();
    route();
  }

  if (document.readyState === "loading") document.addEventListener("DOMContentLoaded", boot);
  else boot();
})();
