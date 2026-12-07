/* Gem — scientific calculator and QAZ workbook bridge.
   The expression parser is deliberately small and explicit: no eval(), no
   Function constructor, and finite-number checks at the boundary. The workbook
   panel drives the existing Mathematics_Workbook_Generator_v3.html page in a
   same-origin iframe, so Gem reuses all 33 engine subjects and its PDF path. */

(() => {
  "use strict";

  const $ = (id) => document.getElementById(id);
  const DEG = Math.PI / 180;
  const deadzone = (value) => (Math.abs(value) < 0.18 ? 0 : value);

  const state = {
    expression: "",
    angle: "deg",
    history: [],
    subjects: [],
    math: null,
    subject: "",
    engineReady: false,
    busy: false,
    justEvaluated: false,
    lastAnswer: 0,
    hasAnswer: false,
    memory: 0,
    memorySet: false,
    copyTimer: 0,
    rotate: { x: -12, y: 24 },
    drag: { active: false, x: 0, y: 0 },
    invertY: false,
    view: "calc",
    nib: { active: false, x: 0, y: 0 },
    inputFrame: 0
  };

  const dom = {
    expression: $("expression"),
    result: $("result"),
    history: $("history"),
    clearHistory: $("clear-history"),
    angleDeg: $("angle-deg"),
    angleRad: $("angle-rad"),
    angleReadout: $("angle-readout"),
    keypad: $("keypad"),
    memoryPad: $("memory-pad"),
    memoryChip: $("memory-chip"),
    copyResult: $("copy-result"),
    statusLabel: $("status-label"),
    statusPct: $("status-pct"),
    statusFill: $("status-fill"),
    statusTrack: $("status-track"),
    statusDetail: $("status-detail"),
    footStatus: $("foot-status"),
    calcPanel: $("calc-panel"),
    stagePanel: $("stage-panel"),
    topologyToggle: $("topology-toggle"),
    calculatorToggle: $("calculator-toggle"),
    settings: $("settings"),
    settingsToggle: $("settings-toggle"),
    settingsMenu: $("settings-menu"),
    settingInvert: $("setting-invert"),
    settingReduceMotion: $("setting-reduce-motion"),
    settingResetTopology: $("setting-reset-topology"),
    gemStage: $("gem-stage"),
    gemRotor: $("gem-rotor"),
    rotationReadout: $("rotation-readout"),
    rotationNib: $("rotation-nib"),
    rotationStick: $("rotation-stick"),
    resetView: $("reset-view"),
    engineBadge: $("engine-badge"),
    engineStats: $("engine-stats"),
    subjectSelect: $("subject-select"),
    difficultySelect: $("difficulty-select"),
    countSelect: $("count-select"),
    subjectList: $("subject-list"),
    generateBtn: $("generate-btn"),
    stitchgemsBtn: $("stitchgems-btn"),
    problemLabel: $("problem-label"),
    problemCount: $("problem-count"),
    problemList: $("problem-list"),
    frame: $("math-engine-frame"),
    footNote: $("foot-note")
  };

  /* ---- local persistence -------------------------------------------------- */

  const STORAGE = { history: "gem.history.v1", memory: "gem.memory.v1" };

  function readStored(key) {
    try {
      return window.localStorage.getItem(key);
    } catch (error) {
      return null; // private mode or a blocked storage partition
    }
  }

  function writeStored(key, value) {
    try {
      if (value === null) window.localStorage.removeItem(key);
      else window.localStorage.setItem(key, value);
    } catch (error) {
      /* the instrument still works without persistence */
    }
  }

  /* ---- status hybrid ------------------------------------------------------ */

  function setStatus(label, percent, detail) {
    const pct = Math.max(0, Math.min(100, Math.round(percent)));
    dom.statusLabel.textContent = label;
    dom.statusPct.textContent = `${pct}%`;
    dom.statusFill.style.width = `${pct}%`;
    dom.statusTrack.setAttribute("aria-valuenow", String(pct));
    dom.statusDetail.textContent = detail;
    dom.footStatus.textContent = label;
  }

  function setErrorStatus(detail) {
    setStatus("check the instrument", 65, detail);
    dom.footStatus.textContent = "attention";
  }

  /* ---- safe calculator ---------------------------------------------------- */

  class CalcError extends Error {}

  function tokenize(source) {
    const text = source
      .replace(/\s+/g, "")
      .replace(/×/g, "*")
      .replace(/÷/g, "/")
      .replace(/−/g, "-")
      .replace(/π/g, "pi")
      .replace(/√/g, "sqrt");
    const tokens = [];
    let index = 0;

    while (index < text.length) {
      const ch = text[index];
      if (/\d/.test(ch) || (ch === "." && /\d/.test(text[index + 1] || ""))) {
        const start = index;
        while (index < text.length && /[\d.]/.test(text[index])) index += 1;
        if (text[index] === "e" || text[index] === "E") {
          const exponentStart = index;
          index += 1;
          if (text[index] === "+" || text[index] === "-") index += 1;
          const digitStart = index;
          while (index < text.length && /\d/.test(text[index])) index += 1;
          if (digitStart === index) index = exponentStart;
        }
        const raw = text.slice(start, index);
        const value = Number(raw);
        if (!Number.isFinite(value)) throw new CalcError(`invalid number: ${raw}`);
        tokens.push({ type: "number", value });
        continue;
      }

      if (/[A-Za-z_]/.test(ch)) {
        const start = index;
        while (index < text.length && /[A-Za-z0-9_]/.test(text[index])) index += 1;
        tokens.push({ type: "name", value: text.slice(start, index).toLowerCase() });
        continue;
      }

      if ("+-*/^%!()".includes(ch)) {
        tokens.push({ type: "op", value: ch });
        index += 1;
        continue;
      }

      throw new CalcError(`unexpected character: ${ch}`);
    }

    tokens.push({ type: "eof", value: "" });
    return tokens;
  }

  function factorial(value) {
    if (!Number.isInteger(value) || value < 0 || value > 170) {
      throw new CalcError("factorial needs an integer from 0 to 170");
    }
    let result = 1;
    for (let n = 2; n <= value; n += 1) result *= n;
    return result;
  }

  const FUNCTIONS = {
    sin: (x) => Math.sin(state.angle === "deg" ? x * DEG : x),
    cos: (x) => Math.cos(state.angle === "deg" ? x * DEG : x),
    tan: (x) => Math.tan(state.angle === "deg" ? x * DEG : x),
    asin: (x) => (state.angle === "deg" ? Math.asin(x) / DEG : Math.asin(x)),
    acos: (x) => (state.angle === "deg" ? Math.acos(x) / DEG : Math.acos(x)),
    atan: (x) => (state.angle === "deg" ? Math.atan(x) / DEG : Math.atan(x)),
    log: (x) => Math.log10(x),
    ln: (x) => Math.log(x),
    sqrt: (x) => Math.sqrt(x),
    abs: (x) => Math.abs(x),
    exp: (x) => Math.exp(x),
    floor: (x) => Math.floor(x),
    ceil: (x) => Math.ceil(x),
    round: (x) => Math.round(x)
  };

  const CONSTANTS = { pi: Math.PI, e: Math.E, tau: Math.PI * 2 };

  class Parser {
    constructor(source) {
      this.tokens = tokenize(source);
      this.index = 0;
    }

    peek() {
      return this.tokens[this.index];
    }

    take(type, value) {
      const token = this.peek();
      if (token.type !== type || (value !== undefined && token.value !== value)) return null;
      this.index += 1;
      return token;
    }

    expect(type, value) {
      const token = this.take(type, value);
      if (!token) {
        const got = this.peek();
        throw new CalcError(`expected ${value || type}, got ${got.value || got.type}`);
      }
      return token;
    }

    startsPrimary(token) {
      return token.type === "number" || token.type === "name" || (token.type === "op" && token.value === "(");
    }

    parse() {
      const value = this.additive();
      if (this.peek().type !== "eof") {
        throw new CalcError(`unexpected token: ${this.peek().value}`);
      }
      return value;
    }

    // A term parses to { value, percent }: `10%` is worth 0.1 but still
    // remembers the literal 10, so `200 + 10%` means 220 the way a desk
    // calculator does. Only a lone trailing `%` marks the term; `10% * 2` is 0.2.
    additive() {
      let value = this.multiplicative().value;
      while (this.peek().type === "op" && (this.peek().value === "+" || this.peek().value === "-")) {
        const operator = this.take("op").value;
        const right = this.multiplicative();
        const amount = right.percent === null ? right.value : (value * right.percent) / 100;
        value = operator === "+" ? value + amount : value - amount;
      }
      return value;
    }

    multiplicative() {
      let { value, percent } = this.unary();
      while (true) {
        const token = this.peek();
        if (token.type === "op" && (token.value === "*" || token.value === "/")) {
          const operator = this.take("op").value;
          const right = this.unary();
          value = operator === "*" ? value * right.value : value / right.value;
          percent = null;
        } else if (this.startsPrimary(token)) {
          // Implicit multiplication: 2pi, 3(4+1), 2sin(30).
          value *= this.unary().value;
          percent = null;
        } else {
          break;
        }
      }
      return { value, percent };
    }

    unary() {
      const token = this.peek();
      if (token.type === "op" && (token.value === "+" || token.value === "-")) {
        const sign = this.take("op").value;
        const inner = this.unary();
        return {
          value: (sign === "-" ? -1 : 1) * inner.value,
          percent: sign === "-" && inner.percent !== null ? -inner.percent : inner.percent
        };
      }
      return this.power();
    }

    power() {
      const base = this.postfix();
      if (this.peek().type === "op" && this.peek().value === "^") {
        this.take("op");
        return { value: Math.pow(base.value, this.unary().value), percent: null };
      }
      return base;
    }

    postfix() {
      let value = this.primary();
      let percent = null;
      while (this.peek().type === "op" && (this.peek().value === "!" || this.peek().value === "%")) {
        const operator = this.take("op").value;
        if (operator === "!") {
          value = factorial(value);
          percent = null;
        } else {
          percent = value;
          value /= 100;
        }
      }
      return { value, percent };
    }

    primary() {
      const number = this.take("number");
      if (number) return number.value;

      const name = this.take("name");
      if (name) {
        if (Object.hasOwn(CONSTANTS, name.value)) return CONSTANTS[name.value];
        const fn = FUNCTIONS[name.value];
        if (!fn) throw new CalcError(`unknown name: ${name.value}`);
        let argument;
        if (this.peek().type === "op" && this.peek().value === "(") {
          this.take("op");
          argument = this.additive();
          this.expect("op", ")");
        } else {
          argument = this.unary();
        }
        return fn(argument);
      }

      if (this.take("op", "(")) {
        const grouped = this.additive();
        this.expect("op", ")");
        return grouped;
      }

      throw new CalcError("expected a number, function or parenthesis");
    }
  }

  function evaluate(source) {
    const value = new Parser(source).parse();
    if (!Number.isFinite(value)) {
      throw new CalcError("the result is not a finite number (check division by zero or the domain)");
    }
    return value;
  }

  function formatNumber(value) {
    if (!Number.isFinite(value)) throw new CalcError("the result is not a finite number");
    if (Object.is(value, -0) || Math.abs(value) < 1e-12) value = 0;
    if (Number.isInteger(value) && Math.abs(value) < 1e15) return String(value);
    if (Math.abs(value) >= 1e12 || Math.abs(value) < 1e-7) {
      return value.toExponential(8).replace(/\.?0+e/, "e");
    }
    return String(Number(value.toPrecision(12)));
  }

  /* ---- memory register ----------------------------------------------------- */

  function renderMemory() {
    dom.memoryChip.hidden = !state.memorySet;
    dom.memoryChip.textContent = state.memorySet ? `M ${formatNumber(state.memory)}` : "M 0";
  }

  function persistMemory() {
    writeStored(STORAGE.memory, state.memorySet ? JSON.stringify({ value: state.memory }) : null);
  }

  function restoreMemory() {
    const raw = readStored(STORAGE.memory);
    if (!raw) return;
    let value;
    try {
      value = Number(JSON.parse(raw)?.value);
    } catch (error) {
      writeStored(STORAGE.memory, null);
      return;
    }
    if (Number.isFinite(value) && value !== 0) {
      state.memory = value;
      state.memorySet = true;
    }
  }

  function updateExpression() {
    dom.expression.textContent = state.expression || "0";
    dom.expression.scrollLeft = dom.expression.scrollWidth;
  }

  function setResult(text, isError = false) {
    dom.result.textContent = text;
    dom.result.classList.toggle("is-error", isError);
    dom.result.scrollLeft = dom.result.scrollWidth;
  }

  function insert(text) {
    if (state.justEvaluated) {
      if (/^[+\-*/^%!)]/.test(text) || ["×", "÷", "−"].includes(text)) {
        state.expression = formatNumber(state.lastAnswer);
      } else {
        state.expression = "";
      }
      state.justEvaluated = false;
    }
    state.expression += text;
    updateExpression();
  }

  function clearAll() {
    state.expression = "";
    state.justEvaluated = false;
    updateExpression();
    setResult("0");
  }

  function backspace() {
    if (state.justEvaluated) {
      clearAll();
      return;
    }
    state.expression = state.expression.slice(0, -1);
    updateExpression();
  }

  function negate() {
    if (!state.expression) {
      insert("-");
      return;
    }
    if (state.expression.startsWith("-(") && state.expression.endsWith(")")) {
      state.expression = state.expression.slice(2, -1);
    } else if (state.expression.startsWith("-")) {
      state.expression = state.expression.slice(1);
    } else {
      state.expression = `-(${state.expression})`;
    }
    updateExpression();
  }

  function addHistory(expression, result, value) {
    state.history.unshift({ expression, result, value });
    state.history = state.history.slice(0, 24);
    renderHistory();
    persistHistory();
  }

  function persistHistory() {
    writeStored(STORAGE.history, JSON.stringify(state.history));
  }

  function restoreHistory() {
    const raw = readStored(STORAGE.history);
    if (!raw) return;
    let rows;
    try {
      rows = JSON.parse(raw);
    } catch (error) {
      writeStored(STORAGE.history, null);
      return;
    }
    if (!Array.isArray(rows)) return;
    state.history = rows
      .filter((row) => row && typeof row.expression === "string" && typeof row.result === "string")
      .slice(0, 24)
      .map((row) => ({
        expression: row.expression,
        result: row.result,
        value: Number.isFinite(Number(row.value)) ? Number(row.value) : Number(row.result)
      }));
    renderHistory();
  }

  function renderHistory() {
    dom.history.innerHTML = "";
    if (!state.history.length) {
      const item = document.createElement("li");
      item.className = "history-empty";
      item.textContent = "No calculations yet.";
      dom.history.append(item);
      return;
    }
    for (const entry of state.history) {
      const item = document.createElement("li");
      const button = document.createElement("button");
      button.type = "button";
      button.textContent = `${entry.expression} = ${entry.result}`;
      button.title = "Reuse this expression";
      button.addEventListener("click", () => {
        state.expression = entry.expression;
        state.justEvaluated = true;
        if (Number.isFinite(entry.value)) {
          state.lastAnswer = entry.value;
          state.hasAnswer = true;
        }
        updateExpression();
        setResult(entry.result);
        setStatus("history recalled", 100, `${entry.expression} = ${entry.result}`);
      });
      item.append(button);
      dom.history.append(item);
    }
  }

  function autoCloseParentheses(source) {
    let open = 0;
    for (const character of source) {
      if (character === "(") open += 1;
      if (character === ")") open -= 1;
      if (open < 0) throw new CalcError("a closing parenthesis has no opening parenthesis");
    }
    return source + ")".repeat(open);
  }

  function calculate() {
    const source = state.expression.trim();
    if (!source) return;
    try {
      const value = evaluate(autoCloseParentheses(source));
      const formatted = formatNumber(value);
      state.lastAnswer = value;
      state.hasAnswer = true;
      state.justEvaluated = true;
      setResult(formatted);
      addHistory(source, formatted, value);
      setStatus("result ready", 100, `${source} = ${formatted}`);
    } catch (error) {
      setResult(error instanceof CalcError ? error.message : "could not evaluate this expression", true);
      setErrorStatus(error instanceof CalcError ? error.message : "unexpected calculator error");
    }
  }

  /* ---- memory, answer and clipboard ---------------------------------------- */

  function currentValue() {
    if (state.justEvaluated) return state.lastAnswer;
    const source = state.expression.trim();
    if (!source) return 0;
    return evaluate(autoCloseParentheses(source));
  }

  function setMemory(value, label) {
    if (!Number.isFinite(value)) throw new CalcError("memory needs a finite number");
    state.memory = value;
    state.memorySet = value !== 0;
    renderMemory();
    persistMemory();
    setStatus(label, 100, `memory ${formatNumber(value)}`);
  }

  function addToMemory(sign) {
    try {
      setMemory(state.memory + sign * currentValue(), sign > 0 ? "memory add" : "memory subtract");
    } catch (error) {
      setErrorStatus(error instanceof CalcError ? error.message : "the memory update failed");
    }
  }

  function recallMemory() {
    insert(formatNumber(state.memory));
    setStatus("memory recalled", 100, `memory ${formatNumber(state.memory)}`);
  }

  function clearMemory() {
    state.memory = 0;
    state.memorySet = false;
    renderMemory();
    persistMemory();
    setStatus("memory cleared", 100, "the memory register is empty");
  }

  function recallAnswer() {
    if (!state.hasAnswer) {
      setErrorStatus("there is no answer yet; press = once");
      return;
    }
    insert(formatNumber(state.lastAnswer));
    setStatus("answer recalled", 100, `ans ${formatNumber(state.lastAnswer)}`);
  }

  function flashCopy(label) {
    window.clearTimeout(state.copyTimer);
    dom.copyResult.textContent = label;
    dom.copyResult.classList.add("is-flash");
    state.copyTimer = window.setTimeout(() => {
      dom.copyResult.textContent = "copy";
      dom.copyResult.classList.remove("is-flash");
    }, 1200);
  }

  async function copyResult() {
    const text = dom.result.textContent.trim();
    if (!text || dom.result.classList.contains("is-error")) {
      setErrorStatus("there is no result to copy yet");
      return;
    }
    let copied = false;
    try {
      await navigator.clipboard.writeText(text);
      copied = true;
    } catch (error) {
      // A denied permission or a non-secure origin still gets the fallback path.
      const helper = document.createElement("textarea");
      helper.value = text;
      helper.setAttribute("readonly", "");
      helper.style.position = "fixed";
      helper.style.top = "-1000px";
      document.body.append(helper);
      helper.select();
      copied = Boolean(document.execCommand && document.execCommand("copy"));
      helper.remove();
    }
    if (copied) {
      flashCopy("copied");
      setStatus("result copied", 100, text);
    } else {
      setErrorStatus("the browser blocked the clipboard");
    }
  }

  function setAngle(mode) {
    state.angle = mode;
    dom.angleDeg.classList.toggle("is-on", mode === "deg");
    dom.angleRad.classList.toggle("is-on", mode === "rad");
    dom.angleReadout.textContent = mode.toUpperCase();
    setStatus("angle mode", 100, mode === "deg" ? "degrees" : "radians");
  }

  /* ---- gem rotation and topology view ------------------------------------ */

  function clampPitch(value) {
    return Math.max(-85, Math.min(85, value));
  }

  function applyRotation() {
    dom.gemRotor.style.setProperty("--rx", `${state.rotate.x.toFixed(1)}deg`);
    dom.gemRotor.style.setProperty("--ry", `${state.rotate.y.toFixed(1)}deg`);
    const yaw = ((state.rotate.y % 360) + 360) % 360;
    dom.rotationReadout.textContent = `x ${state.rotate.x.toFixed(0)}° · y ${yaw.toFixed(0)}°`;
  }

  function rotateBy(yaw, pitch) {
    if (!yaw && !pitch) return;
    state.rotate.y += yaw;
    state.rotate.x = clampPitch(state.rotate.x + (state.invertY ? pitch : -pitch));
    applyRotation();
  }

  function stopNibMotion() {
    state.nib.active = false;
    state.nib.x = 0;
    state.nib.y = 0;
    dom.rotationStick.style.transform = "translate(-50%, -50%)";
  }

  function setInputLoop(active) {
    cancelAnimationFrame(state.inputFrame);
    state.inputFrame = active ? requestAnimationFrame(tickInput) : 0;
  }

  function tickInput() {
    let yaw = 0;
    let pitch = 0;
    const pads = navigator.getGamepads ? navigator.getGamepads() : [];
    const pad = Array.from(pads).find((item) => item && item.connected);
    if (pad) {
      yaw += deadzone(pad.axes[0] || 0) * 1.6;
      pitch += deadzone(pad.axes[1] || 0) * 1.2;
    }
    if (state.nib.active) {
      yaw += state.nib.x * 1.8;
      pitch += state.nib.y * 1.4;
    }
    rotateBy(yaw, pitch);
    state.inputFrame = requestAnimationFrame(tickInput);
  }

  function showView(view) {
    const topology = view === "topology";
    state.view = topology ? "topology" : "calc";
    dom.calcPanel.hidden = topology;
    dom.stagePanel.hidden = !topology;
    dom.topologyToggle.setAttribute("aria-pressed", String(topology));
    const toggleLabel = topology ? "Show calculator" : "Show topology";
    dom.topologyToggle.setAttribute("aria-label", toggleLabel);
    dom.topologyToggle.title = toggleLabel;
    setInputLoop(topology);
    if (!topology) stopNibMotion();
    setStatus(
      topology ? "topology ready" : "calculator ready",
      100,
      topology ? "drag, touch, nib, arrows or gamepad to rotate" : "safe parser · topology available from the gem button"
    );
  }

  function resetTopology() {
    state.rotate = { x: -12, y: 24 };
    stopNibMotion();
    applyRotation();
  }

  function releasePointer(element, pointerId) {
    if (element.hasPointerCapture?.(pointerId)) element.releasePointerCapture(pointerId);
  }

  function startDrag(event) {
    event.preventDefault();
    state.drag.active = true;
    state.drag.x = event.clientX;
    state.drag.y = event.clientY;
    dom.gemStage.classList.add("is-dragging");
    dom.gemStage.setPointerCapture?.(event.pointerId);
  }

  function moveDrag(event) {
    if (!state.drag.active) return;
    event.preventDefault();
    const dx = event.clientX - state.drag.x;
    const dy = event.clientY - state.drag.y;
    state.drag.x = event.clientX;
    state.drag.y = event.clientY;
    rotateBy(dx * 0.55, dy * 0.45);
  }

  function stopDrag(event) {
    if (!state.drag.active) return;
    state.drag.active = false;
    dom.gemStage.classList.remove("is-dragging");
    releasePointer(dom.gemStage, event.pointerId);
  }

  function setNibPosition(clientX, clientY) {
    const rect = dom.rotationNib.getBoundingClientRect();
    const radius = Math.max(12, rect.width * 0.29);
    let x = clientX - (rect.left + rect.width / 2);
    let y = clientY - (rect.top + rect.height / 2);
    const length = Math.hypot(x, y);
    const scale = length > radius ? radius / length : 1;
    x *= scale;
    y *= scale;
    state.nib.x = x / radius;
    state.nib.y = y / radius;
    dom.rotationStick.style.transform = `translate(calc(-50% + ${x}px), calc(-50% + ${y}px))`;
  }

  function startNib(event) {
    event.preventDefault();
    state.nib.active = true;
    dom.rotationNib.setPointerCapture?.(event.pointerId);
    setNibPosition(event.clientX, event.clientY);
    setInputLoop(true);
  }

  function moveNib(event) {
    if (!state.nib.active) return;
    event.preventDefault();
    setNibPosition(event.clientX, event.clientY);
  }

  function stopNib(event) {
    if (!state.nib.active) return;
    stopNibMotion();
    releasePointer(dom.rotationNib, event.pointerId);
  }

  function showSettings(open) {
    dom.settingsMenu.hidden = !open;
    dom.settingsToggle.setAttribute("aria-expanded", String(open));
  }

  /* ---- math engine bridge ------------------------------------------------- */

  function frameDocument() {
    try {
      return dom.frame.contentDocument || dom.frame.contentWindow?.document || null;
    } catch (error) {
      return null;
    }
  }

  function syncEngineSelection() {
    const doc = frameDocument();
    if (!doc || !state.subject) return false;
    const subject = doc.getElementById("subject");
    const difficulty = doc.getElementById("diff");
    const count = doc.getElementById("count");
    if (!subject) return false;
    if (subject.value !== state.subject) {
      subject.value = state.subject;
      subject.dispatchEvent(new Event("change", { bubbles: true }));
    }
    if (difficulty) difficulty.value = dom.difficultySelect.value;
    if (count) count.value = dom.countSelect.value;
    return true;
  }

  function syncProblemCopy() {
    const doc = frameDocument();
    if (!doc) throw new Error("workbook frame is not available");
    const source = doc.getElementById("probList");
    if (!source) throw new Error("workbook problem list is not available");
    const count = source.querySelectorAll(".prob").length;
    dom.problemList.innerHTML = source.innerHTML;
    dom.problemCount.textContent = `${count} problem${count === 1 ? "" : "s"}`;
    dom.problemLabel.textContent = `${state.subject} · ${dom.difficultySelect.value}`;
    return count;
  }

  async function generateSet() {
    if (state.busy) return;
    if (!state.engineReady) {
      setErrorStatus("the workbook engine is still loading; the calculator is ready");
      return;
    }
    state.busy = true;
    dom.generateBtn.disabled = true;
    setStatus("generating set", 55, `${state.subject} · ${dom.difficultySelect.value} · ${dom.countSelect.value} questions`);
    try {
      if (!syncEngineSelection()) throw new Error("could not select the workbook subject");
      dom.frame.contentWindow.generate();
      await new Promise((resolve) => requestAnimationFrame(resolve));
      const count = syncProblemCopy();
      setStatus("set ready", 100, `${count} problems generated by the QAZ math engine`);
    } catch (error) {
      setErrorStatus(error instanceof Error ? error.message : "the workbook generator failed");
      dom.problemList.innerHTML = '<p class="empty">Could not generate a set. Check the workbook engine console.</p>';
    } finally {
      state.busy = false;
      dom.generateBtn.disabled = false;
    }
  }

  function escapeHtml(value) {
    return String(value).replace(/[&<>"']/g, (character) => ({
      "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;"
    })[character]);
  }

  function printFallback() {
    const printWindow = window.open("", "_blank");
    if (!printWindow) throw new Error("the browser blocked the print window");
    const title = `StitchGems — ${state.subject}`;
    printWindow.document.write(`<!doctype html><html><head><meta charset="utf-8"><title>${escapeHtml(title)}</title>
      <style>body{font-family:Georgia,serif;margin:36px;color:#111}h1{font-size:22px}small{color:#555}
      .prob{margin:0 0 18px;padding-bottom:12px;border-bottom:1px solid #ddd}.expr{font-size:15px}
      details{margin-top:6px;color:#444}summary{cursor:pointer}li{margin:4px 0}</style></head>
      <body><h1>${escapeHtml(title)}</h1><p><small>QAZ Academy · StitchGems print fallback · ${new Date().toLocaleString()}</small></p>
      ${dom.problemList.innerHTML}</body></html>`);
    printWindow.document.close();
    printWindow.focus();
    window.setTimeout(() => printWindow.print(), 250);
  }

  async function exportStitchGems() {
    if (state.busy) return;
    if (!state.engineReady) {
      setErrorStatus("the workbook engine is still loading");
      return;
    }
    if (!dom.problemList.querySelector(".prob")) await generateSet();
    if (!dom.problemList.querySelector(".prob")) return;

    state.busy = true;
    dom.stitchgemsBtn.disabled = true;
    try {
      if (!syncEngineSelection()) throw new Error("could not select the workbook subject");
      const engine = dom.frame.contentWindow;
      setStatus("stitchgems", 25, "preparing the generated set and answer key");
      if (engine?.jspdf?.jsPDF) {
        setStatus("stitchgems", 70, "rendering PDF with the workbook engine");
        await engine.exportPdf("practice");
        setStatus("stitchgems", 100, "PDF handed to the browser download");
      } else {
        setStatus("stitchgems", 60, "PDF library not loaded; opening a print-ready copy");
        printFallback();
        setStatus("stitchgems", 100, "print dialog opened for the StitchGems copy");
      }
    } catch (error) {
      setErrorStatus(error instanceof Error ? error.message : "StitchGems export failed");
    } finally {
      state.busy = false;
      dom.stitchgemsBtn.disabled = false;
    }
  }

  function renderSubjects() {
    dom.subjectSelect.innerHTML = "";
    dom.subjectList.innerHTML = "";
    for (const subject of state.subjects) {
      const option = document.createElement("option");
      option.value = subject.name;
      option.textContent = subject.name;
      dom.subjectSelect.append(option);

      const button = document.createElement("button");
      button.type = "button";
      button.title = `${subject.name} — ${subject.lessons} QAZ lessons, ${subject.total_templates} templates`;
      const name = document.createElement("span");
      name.textContent = subject.name;
      const lessons = document.createElement("b");
      lessons.textContent = subject.lessons || "0";
      button.append(name, lessons);
      button.classList.toggle("is-on", subject.name === state.subject);
      button.addEventListener("click", () => selectSubject(subject.name));
      dom.subjectList.append(button);
    }
  }

  function selectSubject(name) {
    state.subject = name;
    dom.subjectSelect.value = name;
    renderSubjects();
    if (syncEngineSelection()) {
      const subject = state.subjects.find((item) => item.name === name);
      setStatus("subject selected", 45, `${name} · ${subject ? subject.lessons : 0} QAZ lessons · press generate`);
    }
  }

  async function loadCatalogue() {
    try {
      const response = await fetch("/api/gem", { cache: "no-store" });
      if (!response.ok) throw new Error(`catalogue returned ${response.status}`);
      const data = await response.json();
      state.math = data.math;
      state.subjects = Array.isArray(data.subjects) ? data.subjects : [];
      if (!state.subjects.length) throw new Error("catalogue has no workbook subjects");

      const math = state.math || {};
      dom.engineStats.innerHTML = "";
      for (const [value, label] of [
        [math.lessons ?? "—", "lessons"],
        [math.workbook_subjects ?? state.subjects.length, "subjects"],
        [math.reviewed ?? "—", "reviewed"]
      ]) {
        const span = document.createElement("span");
        const strong = document.createElement("b");
        strong.textContent = value;
        span.append(strong, ` ${label}`);
        dom.engineStats.append(span);
      }
      dom.footNote.textContent = `${math.lessons || "—"} lessons · ${math.modules || "—"} modules · ${math.hours || "—"} learner hours · ${math.reviewed || 0} specialist-reviewed`;
      state.subject = state.subjects[0].name;
      renderSubjects();
      dom.subjectSelect.value = state.subject;
      setStatus("catalogue ready", 82, `${state.subjects.length} workbook subjects mapped from the QAZ math engine`);
      if (state.engineReady) {
        syncEngineSelection();
        setStatus("instrument ready", 100, `${math.lessons || "—"} lessons · ${state.subjects.length} workbook subjects · engine connected`);
      }
    } catch (error) {
      dom.engineBadge.textContent = "offline";
      dom.engineStats.innerHTML = "<span><b>—</b> lessons</span><span><b>—</b> subjects</span><span><b>—</b> reviewed</span>";
      setStatus("catalogue offline", 35, "calculator is available; workbook bridge could not load");
      dom.problemList.innerHTML = `<p class="empty">The workbook catalogue could not load: ${escapeHtml(error instanceof Error ? error.message : "unknown error")}. The calculator still works.</p>`;
    }
  }

  /* ---- wiring ------------------------------------------------------------- */

  function keypadClick(event) {
    const button = event.target.closest("button");
    if (!button) return;
    if (button.dataset.insert) insert(button.dataset.insert);
    const action = button.dataset.action;
    if (action === "clear") clearAll();
    if (action === "backspace") backspace();
    if (action === "negate") negate();
    if (action === "evaluate") calculate();
    if (action === "memory-clear") clearMemory();
    if (action === "memory-recall") recallMemory();
    if (action === "memory-add") addToMemory(1);
    if (action === "memory-subtract") addToMemory(-1);
    if (action === "answer") recallAnswer();
  }

  dom.keypad.addEventListener("click", keypadClick);
  dom.memoryPad.addEventListener("click", keypadClick);
  dom.copyResult.addEventListener("click", copyResult);

  dom.angleDeg.addEventListener("click", () => setAngle("deg"));
  dom.angleRad.addEventListener("click", () => setAngle("rad"));
  dom.clearHistory.addEventListener("click", () => {
    state.history = [];
    renderHistory();
    persistHistory();
    setStatus("history cleared", 100, "ready for a new calculation");
  });

  document.addEventListener("keydown", (event) => {
    const target = event.target;
    if (target && ["INPUT", "SELECT", "TEXTAREA"].includes(target.tagName)) return;
    if (event.ctrlKey || event.metaKey || event.altKey) return;
    if (event.key === "Escape" && !dom.settingsMenu.hidden) { event.preventDefault(); showSettings(false); return; }
    if (event.key === "Escape" && state.view === "topology") { event.preventDefault(); showView("calc"); return; }
    if (state.view === "topology" && event.key.startsWith("Arrow")) {
      event.preventDefault();
      const step = event.shiftKey ? 12 : 4;
      if (event.key === "ArrowLeft") rotateBy(-step, 0);
      if (event.key === "ArrowRight") rotateBy(step, 0);
      if (event.key === "ArrowUp") rotateBy(0, -step);
      if (event.key === "ArrowDown") rotateBy(0, step);
      return;
    }
    if (event.key === "Enter" || event.key === "=") { event.preventDefault(); calculate(); return; }
    if (event.key === "Escape") { event.preventDefault(); clearAll(); return; }
    if (event.key === "Backspace") { event.preventDefault(); backspace(); return; }
    if (/^[0-9.+\-*/^%!()]$/.test(event.key)) {
      event.preventDefault();
      insert(event.key === "*" ? "×" : event.key === "/" ? "÷" : event.key === "-" ? "−" : event.key);
      return;
    }
    if (/^[A-Za-z]$/.test(event.key)) {
      // Function and constant names can be typed: sqrt(16), 2pi, ln(e).
      event.preventDefault();
      insert(event.key.toLowerCase());
    }
  });

  dom.topologyToggle.addEventListener("click", () => showView("topology"));
  dom.calculatorToggle.addEventListener("click", () => showView("calc"));
  dom.settingsToggle.addEventListener("click", () => showSettings(dom.settingsMenu.hidden));
  dom.settingInvert.addEventListener("change", () => { state.invertY = dom.settingInvert.checked; });
  dom.settingReduceMotion.addEventListener("change", () => {
    document.body.classList.toggle("reduce-motion", dom.settingReduceMotion.checked);
  });
  dom.settingResetTopology.addEventListener("click", resetTopology);
  document.addEventListener("pointerdown", (event) => {
    if (!dom.settingsMenu.hidden && !dom.settings.contains(event.target)) showSettings(false);
  });

  dom.gemStage.addEventListener("pointerdown", startDrag);
  dom.gemStage.addEventListener("pointermove", moveDrag);
  dom.gemStage.addEventListener("pointerup", stopDrag);
  dom.gemStage.addEventListener("pointercancel", stopDrag);
  dom.gemStage.addEventListener("lostpointercapture", stopDrag);
  dom.rotationNib.addEventListener("pointerdown", startNib);
  dom.rotationNib.addEventListener("pointermove", moveNib);
  dom.rotationNib.addEventListener("pointerup", stopNib);
  dom.rotationNib.addEventListener("pointercancel", stopNib);
  dom.rotationNib.addEventListener("lostpointercapture", stopNib);
  dom.resetView.addEventListener("click", resetTopology);

  dom.subjectSelect.addEventListener("change", () => selectSubject(dom.subjectSelect.value));
  dom.difficultySelect.addEventListener("change", () => {
    setStatus("difficulty set", 40, `${dom.difficultySelect.value} · press generate to refresh the set`);
  });
  dom.countSelect.addEventListener("change", () => {
    setStatus("set size", 40, `${dom.countSelect.value} questions · press generate to refresh the set`);
  });
  dom.generateBtn.addEventListener("click", generateSet);
  dom.stitchgemsBtn.addEventListener("click", exportStitchGems);

  dom.frame.addEventListener("load", () => {
    state.engineReady = true;
    dom.engineBadge.textContent = "connected";
    syncEngineSelection();
    if (state.subjects.length) {
      setStatus("instrument ready", 100, `${state.math?.lessons || "—"} lessons · ${state.subjects.length} workbook subjects · engine connected`);
    } else {
      setStatus("engine connected", 90, "waiting for the QAZ workbook catalogue");
    }
  });

  applyRotation();
  restoreHistory();
  restoreMemory();
  renderHistory();
  renderMemory();
  updateExpression();

  // The parser stays reachable for the shell and for scripted checks; it is pure,
  // so exposing it adds no state and no write path.
  window.GemCalc = { evaluate, formatNumber };

  setStatus("initialising instrument", 8, "loading the safe parser and math engine catalogue");
  loadCatalogue();
})();
