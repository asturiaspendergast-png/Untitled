# BLOB INDEX PLAN

**Compiled:** 2026-10-25
**Scope:** fact-finding on model weight files ("blobs"), whether they can be read and
compared across frameworks, how to give QAZ Academy and Vera Bishop per-function
specialists at low power, and what will get in the way.
**Status:** research complete; no models downloaded, nothing vendored, no weights committed.

---

## 0. What was actually checked

| Source | Result |
|---|---|
| This workspace | `numpy` 2.5.2 present; `torch`, `safetensors`, `onnx`, `onnxruntime`, `transformers` **absent**; 9.7 GB free; network to `huggingface.co` reachable (HTTP 200) |
| QAZ Academy catalog | 5.2.0 — 4 tracks, 120 modules, 360 lessons, 357.8 learner hours |
| GitHub, authenticated | 9 repositories — see §0.1 |
| Web research | five parallel passes: serialization formats, merge theory, CPU/edge efficiency, per-domain models, multilingual + cognitive architecture |

### 0.1 Repository state (as of this pass)

| Repo | Size | Content |
|---|---|---|
| `Clutter` | **0** | created 2026-10-25 20:54, last push 20:58 — exists, **empty**. Nothing to read yet. |
| `Untitled` | 31.5 MB | mirrors this workspace |
| `TEST1` | 15.7 MB | mirrors this workspace (push-reachability test) |
| `Vera-Bishop` | **0** | public, template flag set, never populated |
| `StitchReaperOS` | **0** | public, never populated |
| `triton` | 804 MB | fork — MIT |
| `konsole` | 218 MB | fork — GPL, no SPDX |
| `terminator` | 36.8 MB | fork — GPL-2.0 |
| `mempalace` | 28.2 MB | fork — MIT |

**Nine repositories, and only three hold anything of ours.** The four forks are other
people's code and stay reference-only: nothing from them is copied, adapted, vendored or
imported, and no claim is made on their licence as permission to reuse their design. Where a
fork is useful it is read for *what problem it solves*, and the solution here is written
independently.

`Clutter` is the intake. When it fills, §10 Phase 0 is the protocol for it.

---

## 1. The unit: what a "blob" actually is

A blob is a **serialized object graph plus an array of bytes**. That sentence is the whole
problem. The bytes are only meaningful together with the container that says how to slice
them, and containers disagree about names, order, dtype and layout.

### 1.1 The formats, and what each one really stores

| Format | Stores | Values preserved? | Executes code on load? |
|---|---|---|---|
| PyTorch `.pt` / `.pth` / `.bin` | ZIP64 of pickled object graph + tensor storages | yes, if a plain `state_dict` | **yes** — pickle. `.bin` is not a format, just a filename |
| **safetensors** | 8-byte LE header length + JSON header (`dtype`, `shape`, `data_offsets`) + packed row-major bytes | **yes, exactly** | **no** |
| **GGUF** | typed metadata key/values, tensor names, dims, tensor types, aligned data | yes when unquantized; **no** when quantized | no |
| GGML (legacy) | pre-GGUF, version-specific header | conditional | no |
| ONNX | protobuf graph: opset, nodes, named initializers | initializers can be exact; exporter may transpose/fuse/cast | no (but it *is* executable) |
| TF SavedModel | a program: graph + signatures + variables | conditional | **yes — assume so** |
| TF `.ckpt` | index + shards; **no architecture** | yes, for the variables | no |
| Keras v3 `.keras` | ZIP: config + weights + optimizer | usually | safe_mode guards it |
| `.h5` (legacy Keras) | HDF5: weights, layer config | usually | not pickle, but config can be unsafe |
| TFLite / LiteRT `.tflite` | FlatBuffer graph | float yes; int8 changes values | no |
| Core ML `.mlmodel` | protobuf spec + weights | conditional; quantization lossy | no |
| OpenVINO IR `.xml`+`.bin` | topology XML + weight blob | conditional, may be FP16-compressed | no |
| PaddlePaddle `.pdparams` | pickled state dict | yes | **yes** (pickle) |
| JAX/Flax msgpack | pytree of arrays | usually | no |
| NumPy `.npy`/`.npz` | dtype, shape, order, bytes | **yes** | only for object arrays |
| joblib / scikit-learn | a whole Python estimator object | n/a — not a tensor table | **yes** (pickle) |
| TensorRT `.engine` | compiled GPU plan | not a tensor map at all | **yes — untrusted native code** |
| ExecuTorch `.pte` | FlatBuffer program | conditional on lowering | no |

Four of these execute arbitrary code when you merely *open* them: PyTorch pickle, TF
SavedModel, PaddlePaddle, and TensorRT engines. That is the first hard rule of the index:
**never load an untrusted blob to find out what it is.** Parse the container; do not
deserialize the object graph.

### 1.2 The same weight, five names

One weight — layer 0 query projection of a Llama-shaped model:

| Artifact | Key |
|---|---|
| PyTorch state dict | `model.layers.0.self_attn.q_proj.weight` |
| safetensors (from that dict) | `model.layers.0.self_attn.q_proj.weight` |
| GGUF | `blk.0.attn_q.weight` |
| ONNX | exporter's choice — `onnx::MatMul_123`, or the original name |
| TF | `layer_with_weights-0/kernel` (and possibly transposed) |

So: **the "alphanumeric value attribute" is not a universal property of the data — it is a
label issued by whoever wrote the container.** safetensors and PyTorch agree because both
were written by the same tool; GGUF renames everything; ONNX invents names; TF flips
orientations. There is no cross-format ID to match on. Only a *mapping table* can match them.

### 1.3 Do different frameworks hold "the same information"?

Precisely:

- **Same checkpoint, re-serialized** → yes, the same float values, under different names.
  This is a relabelling, and it is recoverable with a name map.
- **Same architecture, trained twice** → **no.** Different init, different data order,
  different trajectory. They are two different functions that happen to have the same shape.
  Their weights are not "reordered" versions of each other.
- **Hidden units are genuinely relabelled between equal models** — but only under a
  *coordinated* permutation: if layer ℓ's units are permuted by `P`, then
  `Wℓ' = P·Wℓ`, `bℓ' = P·bℓ`, and `Wℓ+1' = Wℓ+1·Pᵀ`, and the function is unchanged. Permute
  one tensor alone and you have destroyed the model. This is the real content of Git Re-Basin
  and optimal-transport fusion: *searching for* the permutation that aligns two models, not
  discovering that one was already there.

**Consequence for the goal "compare blobs of the same kind and let the best win":** you can
compare two blobs *exactly* only when they descend from one checkpoint. Beyond that, "best"
is not a property of the bytes — it is a property of behaviour on a task. See §3.

---

## 2. The identity ladder — what the index must record

Any claim that two blobs "are the same" is really one of four claims. They cost very
different amounts and prove very different amounts.

| Level | Claim | How it is established | Cost |
|---|---|---|---|
| **L0 byte** | same file | whole-file `sha256` | free |
| **L1 tensor** | same numbers, same (or mapped) names | parse both containers, canonicalise name/shape/dtype, hash each tensor, compare the set | seconds, no ML deps |
| **L2 function** | same outputs | run both on fixed inputs, compare logits (max abs error, KL, top-1 agreement) | needs the runtime, needs RAM |
| **L3 behaviour** | same competence | run the domain benchmark | needs eval data and time |

Traps at each level:

- L0 collapses on re-compression, re-sharding, metadata edits. Two identical models in
  different shards have different whole-file hashes.
- L1 requires normalising **dtype** (BF16 ≠ FP32 ≠ Q8_0), **axis order** (conv weights flip
  between frameworks), and **fusion** (three separate q/k/v tensors become one `qkv` tensor).
  A quantized blob never matches bit-for-bit; it can only be compared after dequantizing,
  within a tolerance.
- L2 is the only honest test for quantized or compiled artifacts, and it is cheap: a handful
  of fixed prompts, compare logits. This is the recommended "same or not" test for anything
  we did not write ourselves.
- L3 is the only test that answers "which is better". L1 and L2 cannot.

### 2.1 Canonical tensor fingerprint (the index record)

```
blob_id   = sha256(file)                                    # L0, cheap, written once
format    = safetensors | gguf | torch-zip | npz | ...
tensors[] = { canonical_name, shape[], dtype, bytes_sha256, nbytes }
fp        = sha256( sorted(tensors ∥ dtype_policy) )        # L1
```

`canonical_name` comes from a per-architecture mapping table, not from the file. Build the
table once per model family; store it beside the index; version it.

`dtype_policy` is explicit: `exact` (all tensors same dtype) or `quantized:<scheme>` (record
the block types and scales; comparison is then approximate and says so).

### 2.2 When the answer is "not comparable"

Record it. A blob whose key set does not cover the canonical name table is `UNMAPPED`, not
"different". An index that silently drops what it cannot parse is worse than no index.

---

## 3. "Strongest, fastest, most accurate wins" — the honest version

Three properties, usually in conflict, and none of them readable from the weights.

- **Accuracy** is task-specific. A 0.5B model can beat a 7B on grade-school arithmetic with a
  calculator tool, and lose badly on open-ended explanation.
- **Speed** on CPU is dominated by **memory bandwidth during decoding**, not FLOPs. Each
  generated token re-reads every weight. So bytes-per-weight is close to a speed control,
  *provided the kernel for that format exists*.
- **Power** is speed ÷ efficiency at the wall. A fast model on a busy machine can draw more
  joules per useful answer than a slow one that idles. Report joules per *completed task*.

So the selection procedure is not "compare blobs and take the max". It is:

1. Fix the task and a held-out set of real QAZ items.
2. Score each candidate on accuracy **and** joules per correct answer.
3. Reject on licence *before* measuring (see §8) — a disqualified model's benchmark is waste.
4. Only then decide whether to keep one, route between several, or merge.

### 3.1 Combining: cost ladder, cheapest first

| Method | What it needs | Gives | Risk |
|---|---|---|---|
| **Route** (pick per request) | a classifier or rules | no weight surgery; keeps each specialist intact | router errors; N models in RAM |
| **Adapter stack** (one base + LoRA per function) | one base, small adapters | one base in RAM, swap a few MB | adapters must share the exact base |
| **Merge** (soup / SLERP / TIES / DARE / task-arithmetic) | **same base lineage** | one model, no extra RAM | silently degrades; needs eval; does **not** work across different trainings |
| **Distill** | teacher outputs + training compute | one small model, real speed-up | expensive, lossy, licensing of outputs |
| **Retrain** | data + compute | full control, clean licence | months |

The trap to avoid: averaging weights from two different lineages. They are not in the same
coordinate system. It compiles, runs, and produces a broken model that still emits fluent
text — the worst possible failure, because it looks like success.

---

## 4. QAZ Academy: a blob per curriculum?

Real numbers from this repo:

- 4 tracks (Languages, Programming, Mathematics, Science)
- 120 modules, 360 lessons
- 4 tracks × 6 levels (L0–L5) = **24 curriculum cells**; 120 modules

Base candidate: **Qwen2.5-0.5B-Instruct** (Apache-2.0, 494M params). Verified by arithmetic
against its own config (h=896, 24 layers, I=4864, vocab 151,936):

| Component | Params | Share |
|---|---|---|
| Embedding (tied with LM head) | 136.1 M | **27.6 %** of the model |
| 24 transformer layers | 357.8 M | 72.4 % |
| **Total** | **494.0 M** | matches the published 0.49 B |
| 4-bit weights (4.89 bits/w) | **≈ 0.30 GB** | fits a phone |

LoRA adapters on that base, rank 16:

| Target | Params | Size | ×120 modules |
|---|---|---|---|
| q + v only | 1.08 M | 2.1 MiB | **0.24 GiB** |
| all linear | 8.80 M | 16.8 MiB | **1.97 GiB** |

So **120 per-module adapters are small enough to ship.** That is the finding that makes the
idea work — not "120 models" (120 × 0.3 GB = 36 GB, unshippable) but "1 model + 120 adapters".

Three architectures, honest costs:

| | A. Adapter per module | B. Adapter per track (4) | C. No training: RAG + tools |
|---|---|---|---|
| Artefacts | 1 base + 120 × 2–17 MiB | 1 base + 4 adapters | 1 base + embedding index + SymPy/sandbox |
| Data needed | 200–1,000 curated items **per module** = 24k–120k | 1,000–5,000 per track | the lesson corpus we already have (360 packs) |
| Training compute | small per adapter, 120 times | 4 runs | none |
| Freshness | adapter goes stale when curriculum changes | same | re-index only |
| Failure mode | 120 mediocre adapters, none clearly better than prompting | coarse, blends unrelated modules | retrieval misses; cannot teach style |
| Licence | Apache base ⇒ clean | clean | clean |

**Recommendation: C first, then B, then A only where B measurably fails.**
A is the exciting idea and it is also the one that produces 120 artefacts nobody can
evaluate. The curriculum already exists as 360 authored packs — that is a retrieval corpus
today and a training set later, and it costs nothing to use as one.

The gate for adding an adapter at all: **it must beat the same base with prompt + retrieval
on a held-out set of real lessons.** If it does not, it is not shipped. "It feels more
specialised" is not evidence.

Option C has since been built and measured against a 30-question gold set — 88 % of
directly-worded questions return the right lesson first, 46 % of paraphrased ones do. The
table and the two rejected mechanisms are in §10 Phase 3.

---

## 5. Vera: five regions, integrated

The framing is right — the lobes are *not* five copies of one organ, they are five different
computations sharing one workspace. But the naive implementation (one LLM per lobe) is a
known failure: each extra model duplicates RAM, adds a handoff where context is lost, and
forces a controller to reconcile disagreements. A catalogue of LLM-agent failure modes found
rates from **41 % to 86.7 %** on the systems it studied, dominated by inter-agent
misalignment and missing verification.

The engineering reading of the metaphor:

| Region | Real function | What implements it (not an LLM) |
|---|---|---|
| **Occipital** (vision) | see | CLIP/SigLIP embeddings, SAM 2 for segmentation, a small detector |
| **Temporal** (language, memory) | name, recall | the base model + the codex store + embeddings |
| **Parietal** (spatial, integration) | combine senses | the lattice / working-memory bus — already exists |
| **Frontal** (executive) | decide, sequence | `branches/action/executive.py` + the trunk loop |
| **Cerebellum** (timing, skill) | do it smoothly | the tool layer: deterministic, fast, no model |

Vera already has most of this skeleton: `trunk/loop.py`, `branches/cognition/lattice.py`,
`branches/memory/working.py`, `bark/contracts.py`, `branches/action/executive.py`. What she
does not have is *specialists that are better than the generalist at something*.

So the plan is not "add five blobs". It is:

1. **One base**, quantized, loaded once (§6).
2. **A router** in front of it — rules first, learned later. Rules are debuggable and cost
   nothing; a learned router that silently picks the wrong specialist is undebuggable.
3. **Adapters** only for functions where the base measurably fails: formal proof steps,
   symbolic manipulation narration, her own voice.
4. **Deterministic services** where a model is the wrong tool: SymPy for algebra, a sandbox
   for code, a parser for units. A model doing arithmetic is a model used badly.
5. **One typed workspace** all of them read and write, with provenance — `bark/contracts.py`
   is already the right place for that.

Vision is the exception worth real weight, because a text model genuinely cannot see: five
vision functions are five *different* models, not five adapters (art generation, captioning,
face recognition, object recognition, embedding). Those are separable and cheap at small
sizes, and none of them is an LLM.

**On the "combine the strongest of each" instinct:** within vision, routing is right — the
tasks are disjoint. Within language, merging different lineages is wrong (§3.1). The
distinction is the same in both cases: *can the two artefacts share a coordinate system?*
Vision: they don't need to, they answer different questions. Language: they must, and they
don't.

---

## 6. Low power, high accuracy

The levers, in order of return:

| Lever | Effect | Cost |
|---|---|---|
| **Quantize** to 4-bit (GGUF Q4_K_M) | ≈ 0.61 GB per billion params vs 2 GB at BF16 | small accuracy loss; needs the right kernel |
| **Choose a small base** | 0.5B at 4-bit = 0.30 GB total | capability ceiling |
| **Prune the vocabulary** | embedding is 27.6 % of the 0.5B model | breaks the tokenizer — do not, unless retraining |
| **Shorten context / KV cache** | KV grows with context; often the real RAM cost | loses long-range context |
| **Batch / reuse** | amortises weight reads | latency |
| **Distil** | real speed-up at fixed quality | expensive |

Published anchor points (CPU/edge, from the research pass):

- Raspberry Pi 5, Q4_K_M: **≤1.5B → 5–15 tok/s**, **3B → 2–5 tok/s**; peak draw ~10 W.
- Llama 3.2 3B on Pi 5: **4.51–4.88 tok/s**.
- TinyLlama 1.1B on Orange Pi 5 Pro: **27.51 tok/s** with llamafile on 4 cores.
- Llama 3.1 8B: Q4_K_M = 4.89 bits/w, 4.58 GiB; Q5_K_M = 5.70 bits/w, 5.33 GiB;
  Q8_0 = 8.50 bits/w, 7.95 GiB.

A reported figure of **2.61 J/output token** for Qwen2.5-0.5B on a Pi 4 was seen in secondary
sources but the primary paper could not be read in this pass. **Treat it as a lead, not a
number.** We measure our own.

### 6.1 How we will measure, so the numbers mean something

Fix: checkpoint, quant, runtime + version, prompt set, output length, thread count, governor,
temperature. Warm up, then repeat. Report:

- **joules per completed task** (integral of power over the whole request, prefill included)
- decode tokens/s and time-to-first-token, separately
- peak RSS
- accuracy on the same task

Read energy from `/sys/class/powercap/intel-rapl/*/energy_uj` on Linux, handling counter
wraparound, and state plainly whether the figure is package, chip or whole-wall. Do not
divide tokens/s by *peak* watts and call it tokens/joule — peak is not average. Do not
subtract idle silently.

---

## 7. Languages

### 7.1 Implementation languages (what the tooling can be written in)

| Language | Role | Reality |
|---|---|---|
| **Python** | the index, the harness, Vera, QAZ | every runtime has bindings; this is where the work is |
| **C / C++** | llama.cpp, ggml, ONNX Runtime cores | we consume them as binaries, we don't write them |
| **Rust** | `candle`, `ort`, `llama-cpp` bindings | viable for a fast, dependency-light runner later |
| **TypeScript / JS** | transformers.js, ORT Web, WebGPU | the only route to a zero-install browser demo |
| **Swift** | Core ML | if iOS ever matters |
| **Kotlin / Java** | TFLite, ORT Mobile | if Android is the host — and the Android host *is* in the plan |
| **C#** | ORT, ML.NET | not needed |
| **Julia / R / Go / Dart** | Flux; torch-for-R; bindings; tflite_flutter | not needed; Go in particular has no first-class training story |

Decision: **Python for everything we author.** A second language is justified only by a
deployment target that Python cannot reach — the Android host and the browser are the two
real candidates, and both are consumers of exported artefacts, not authors of them.

### 7.2 Natural languages

The Languages track is 28 modules of *teaching about* languages. Whether the assistant can
*speak* them is a separate question, and the honest answer is that small models vary wildly.

| Model | Declared coverage | Reality |
|---|---|---|
| Qwen2.5 0.5B / 1.5B | 29+ | best general multilingual bet at this size; Apache-2.0 |
| EuroLLM-1.7B | 35 (24 EU + 11) | Apache-2.0; FLORES-200 86.89 on the instruct build |
| Llama 3.2 1B | 8 official | community licence; Meta says non-English is weaker |
| SmolLM2 | **English** | excellent English, not a multilingual choice |
| Gemma 2 "2B" | not claimed | 2.615B params, 256k vocab, 590M of it embeddings; Gemma terms |
| NLLB-200 distilled 600M | 200, translation only | **CC-BY-NC** — non-commercial |
| mT5-small | 101 | a pretrained encoder-decoder, not an assistant |

**Tokenizer fertility is a cost, not a detail.** A script the tokenizer handles badly becomes
more tokens per word, which is more decode steps, which is more joules. Vocabulary size does
not predict this; the only reliable test is to tokenize our own text. Qwen's own docs give
1.5–1.8 characters/token for Chinese as a rough guide.

---

## 8. Licensing and originality — the hard constraints

The principle is right and it is also the practical one: use other people's work as
reference, never as a shortcut. Here is what that means concretely, because a licence can
disqualify a model *before* any benchmark is run.

**Cannot be shipped in a product as-is:**

| Thing | Why |
|---|---|
| Ultralytics YOLO | **AGPL-3.0** — network use triggers source release; commercial use needs their enterprise licence |
| Galactica | **CC-BY-NC-4.0** |
| NLLB-200 | **CC-BY-NC-4.0** |
| MobileLLM | FAIR **non-commercial research** licence |
| FLUX.1-**dev** | non-commercial, non-production (FLUX.1-**schnell** is Apache-2.0 — different model) |
| Stable Diffusion 3.5 | Stability Community Licence; free only under $1M revenue |
| ImageNet | access terms limit it to **non-commercial research and education** — so ImageNet-pretrained checkpoints carry that shadow |
| Llama / Gemma weights | custom community terms — usable, but with notice, naming and acceptable-use obligations, and they propagate to derivatives (including adapters) |
| StarCoder2 | OpenRAIL-M — free including commercial, but **not OSI open source**; use restrictions apply |
| DeepSeek-Math / DeepSeek-Coder | custom model licence (repo *code* is MIT; the weights are not) |
| SeaLLMs | custom agreement, includes a no-distillation clause |

**Clean to use and redistribute (Apache-2.0 / MIT, subject to checking the exact checkpoint):**
Qwen2.5 0.5B/1.5B and Qwen2.5-Math 1.5B/7B and Qwen2.5-Coder 7B (the 3B and 72B are
exceptions — always read the card), Mathstral-7B, EuroLLM-1.7B, SciBERT, BioGPT (MIT),
CodeT5+ (BSD-3), Whisper (MIT), SAM 2, DETR, SigLIP, CLIP (MIT code), Jina v2, and every
fork we hold (`triton`, `mempalace` MIT).

Unverified in this pass and therefore **blocked until read**: BGE, E5, gte licences; SciFive;
Parakeet checkpoint; several benchmark datasets (GSM8K, MATH, MMLU, ARC, OpenBookQA,
HumanEval, MBPP) — a benchmark being downloadable, or its *code* being MIT, does not license
its contents.

**Our own rule, written down so it survives us:** a blob is admitted to the index only with
`{source_url, licence_spdx, retrieved_at, sha256}`. No licence field, no entry. This is the
same discipline the archive passes already use — nothing is invented, absent facts are
`UNKNOWN`.

---

## 9. What will get in the way, and the workaround

| # | Blocker | Why it bites | Workaround |
|---|---|---|---|
| 1 | Pickle / SavedModel / Paddle / TensorRT execute code on load | auditing a folder of unknown blobs is itself the attack | parse containers only; `blob_index.py` never unpickles. Anything that requires loading runs in a throwaway container with no network |
| 2 | 9.7 GB free disk | one 7B FP16 blob is 14 GB | never download a base to inspect it: read the safetensors **header** over HTTP range requests, or use GGUF metadata (a few hundred KB) |
| 3 | No torch / transformers here | cannot run L2 comparison yet | L1 (tensor fingerprint) needs nothing; add a runner only when a model is actually chosen |
| 4 | Quantized blobs never match bit-for-bit | "same model?" has no yes/no answer at L1 | compare after dequantize within tolerance, or use L2 logits on fixed prompts |
| 5 | ONNX names are exporter-generated | no stable key to match against | name map per exporter, plus shape+order fallback matching |
| 6 | Merging different lineages silently breaks models | the output still reads fluently | refuse to merge across different bases; require a common-base pointer in the index |
| 7 | 120 adapters = 120 evaluations nobody will run | the project drowns in artefacts | per-track adapters first; add per-module only on a measured failure |
| 8 | ImageNet and several benchmarks are non-commercial | a product built on them is encumbered | evaluate on QAZ's own authored items; use public benchmarks for comparison only, never as a shipped dependency |
| 9 | Non-commercial models look like the best options | Galactica, NLLB, MobileLLM all win on some axis | licence filter runs **first**, before scoring |
| 10 | CPU speed claims don't transfer | a Pi 5 number is not a laptop number | measure on the target; publish the exact config with every number |
| 11 | Small models hallucinate confidently on facts | worst possible property for a tutor | retrieval + citation + constrained output + a solver for anything checkable |
| 12 | The index rots | files move, models re-upload | the index is regenerated, never hand-edited; it is a build artefact |

---

## 10. Phased plan, with a gate per phase

**Phase 0 — Intake `Clutter` (no compute).**
When the repo fills: clone shallow, hash every file, dedupe, classify by extension and magic
bytes, emit `catalog/clutter_index.json`. Anything that is a model blob gets a container
parse, not a load. Gate: every file has a row; zero files unclassified; nothing executed.

**Phase 1 — Build the index (this repo can do it now).**
`scripts/blob_index.py` reads safetensors / GGUF / torch-zip / npz **without deserializing**,
emits per-tensor fingerprints, and reports `UNMAPPED` rather than guessing. Gate: two
serializations of the same weights produce the same `fp`; a quantized copy produces a
different `fp` and is labelled as such.

**Phase 2 — One base, on the target device.**
Qwen2.5-0.5B-Instruct, Q4_K_M, llama.cpp. Measure tok/s, peak RSS, joules/task on the actual
machine. Gate: numbers recorded with the exact config, reproducible twice.

**Phase 3 — Retrieval over the 360 lesson packs.** *(built and measured 2026-10-25)*
Passage retrieval over authored content, with citations. Built as `qaz_academy/retrieval.py`
(BM25F over 4,680 H2 sections, line-accurate citations) and measured with
`scripts/qaz_retrieval_eval.py` on a 30-question gold set split 20 dev / 10 test.
Gate: on 30 real QAZ questions, retrieval-augmented answers beat the base alone on a blind
teacher review. If not, stop and fix retrieval before adding any adapter.

Measured retrieval, before any model is involved:

| | R@1 | R@5 | R@10 | MRR |
|---|---|---|---|---|
| all 30 | 70 % | 77 % | 87 % | 0.737 |
| dev (20) | 70 % | 75 % | 90 % | 0.745 |
| test (10) | 70 % | 80 % | 80 % | 0.720 |
| direct wording (17) | **88 %** | 88 % | **100 %** | 0.897 |
| paraphrase (13) | **46 %** | 62 % | 69 % | 0.526 |

The split is stable, so this is not a fitted number. The gap is not a ranking bug: it is
vocabulary. The corpus says *regrouping*; the learner says *borrowing*, and only 4 of 360
packs contain the word at all. Where wording matches, retrieval is essentially solved.

Two things were tried and one was removed rather than shipped:

- **coverage weighting** (score × share of the query's information matched) — kept. It is
  what stops a passage winning on one common word; the right passage for "regrouping
  exchange one unit for ten" scores 24.1 against 7.6 for second place.
- **score-threshold abstention** ("say I don't know when unsure") — built, measured, deleted.
  Hits scored 5.23–23.67 and misses 5.40–11.77; coverage 38–100 % vs 39–61 %; margin z 2.06–9.27
  vs 4.02–6.47. The bands overlap, so any cut-off would reject good answers as often as bad
  ones while *looking* like a safety guarantee. It also let "how do I change a car tyre"
  through at 7.4. Recorded, not papered over.

Consequence for the architecture: the next move is **not** an embedding model by default.
Recall is 100 % on direct wording, so a dense retriever buys the paraphrase half only —
worth it if 46 % is unacceptable, and the honest test is to add one and re-measure this table.
The cheaper alternative is a reviewed synonym layer for the vocabulary the curriculum already
standardises (borrow → regroup, carry → regroup), which costs no download and stays auditable.

The model-facing half of the gate is `scripts/qaz_retrieval_ab.py`: it asks the same question
with and without retrieved context, shuffles the two answers, and writes a blind sheet plus a
separate key. It needs an OpenAI-compatible local server and refuses to invent answers without
one, so **the gate stays UNEVALUATED until that run happens** — recall is not a substitute for
a teacher's judgement.

**Phase 4 — Track adapters, if earned.**
Four adapters, only for tracks where Phase 3 left a measurable gap. Gate: adapter beats
prompt+RAG on the held-out set, and its joules/task are not worse.

**Phase 5 — Vera's router and services.** *(built and verified 2026-10-25)*
Rules-based router, deterministic tools, one typed workspace. Gate: a task that needs math
produces a *verified* answer, and the router's decisions are logged and readable.

Built: `branches/action/router.py` (ordered rules, each recording why it fired),
`branches/action/front.py` (router → tool → workspace), `bark/workspace.py` (typed,
append-only, provenance mandatory), and `limbs/tools/{arithmetic,algebra,units,curriculum}.py`.
The existing retriever is reused rather than forked: `tools/curriculum.py` calls
`qaz_academy.retrieval` and nothing else indexes lessons.

What "verified" means per tool, which is the only claim worth making:

| Tool | The check, and what would fail it |
|---|---|
| arithmetic | exact `Fraction` arithmetic vs a 50-digit `Decimal` path (tolerance 1e-30 relative), plus the inverse operation returning the original operand. An implementation error in either path, or wrong algebra, fails. |
| units | identical dimension vectors, plus a forward-and-back round-trip within 1e-12. A mistyped factor or a division where a multiplication belonged fails. |
| units (temperature) | the same round-trip **plus** six published fixed points (0 °C = 32 °F, 100 °C = 212 °F, −40 °C = −40 °F, 0 °C = 273.15 K, 32 °F = 0 °C, 273.15 K = 0 °C). A round-trip alone cannot catch an offset that is consistently wrong, because both formulas would share it; the fixed points are facts about the world rather than about this code. |
| algebra | every solution substituted back into the original equation must leave residue exactly 0. A dropped or spurious root fails. SymPy is optional; without it this route reports `unavailable`. |
| curriculum | nothing — citations resolve to real lines (Phase 3 tests), but relevance is a reader's judgement, so it is reported `unverified`, not verified. |

Gate status, both halves:

- **verified math answer** — met. `python -m unittest vera_bishop.tests.test_services.TestFrontGate`
  asserts that `what is 7/8 + 3/8` reaches the workspace as `1.25` with verification
  `VERIFIED` and a named check. `python -m vera_bishop.leaves.ask "what is 7/8 + 3/8"`
  shows it.
- **readable decisions** — met. `python -m vera_bishop.leaves.ask "12 km/h to m/s"` prints
  the route, the rule, the reason, the confidence, the check and the citation. Every decision
  is also written into the workspace, so it survives the terminal.

Reproduce the whole phase:

```bash
python -m unittest discover -s vera_bishop/tests -t .          # 226 tests, 5 skipped
python -m unittest vera_bishop.tests.test_services.TestFrontGate -v
python -m vera_bishop.leaves.ask "12 km/h to m/s"
python -m vera_bishop.leaves.ask "2 kg to m"                   # refused: M^1 vs L^1
python -m vera_bishop.leaves.ask "20 c to f"                   # refused: affine units
```

The 5 skips are the SymPy-dependent algebra tests. They run when SymPy is importable
(`pip install sympy`, then the same command reports 1 skip), and they are skipped rather than
faked when it is not — the other three tools are standard library only.

**Not built, and not pretended:** the sandbox. `Route.CODE` returns `unavailable` because this
environment has no isolation boundary worth trusting (no containers, ~3 GB RAM), and a
half-sandbox that people might rely on is worse than an honest refusal. `Route.DIRECT` also
returns `unavailable`: there is no model loaded here, so nothing is invented to fill the gap.

**Follow-up completed 2026-10-25 — affine temperature.** The first version refused °C and °F
outright, on the argument that an offset cannot be expressed as a factor. That refusal was
correct but incomplete, so the path now exists: `base = value·factor + offset` with base
kelvin, Kelvin at offset 0, Celsius at 273.15 and Fahrenheit at 45967/180 − 32·5/9, all as
exact rationals. It needed a *different* check, which is the interesting part: a round-trip
only proves the forward and inverse formulas are inverses, and a consistently wrong offset
would satisfy it forever. So temperature conversions also assert six published fixed points.
The anchor table immediately earned its keep — the first run failed every temperature
conversion because `k` had never been registered as an alias for kelvin, which a round-trip
check would have reported as a perfectly healthy 0 °C → 273.15 K.

**Routing accuracy, measured.** The rules are surface-form, which the module docstring admits;
that admission now has a number and a command:

```bash
python3 vera_bishop/tools/router_eval.py --show-known-hard
# core 20/20 (100%) · known-hard 0/4 · every rule fires at least once
```

The four known-hard cases are kept in `vera_bishop/tests/data/routing_gold.json`, each with the
reason it is expected to fail. All four misroute to **curriculum**, which is the structural
weakness: that rule claims anything phrased as a question, so it is both the most useful rule
and the sink for every misroute. Number words ("seven plus five"), percent-of phrasing and
off-topic questions ("what's the weather like") all land there. Fixing that needs either a
number-word front end or a topic boundary, and neither is written.

**Negative result worth keeping:** the first version validated arithmetic with `ast.walk`,
which also yields the *operator* nodes (`ast.Add`), so every expression containing an operator
was rejected as "not arithmetic". `what is 7/8 + 3/8` was silently routed to the curriculum
tool and answered with lesson citations. It was found by asking the CLI a real question rather
than by asking the tool whether it worked, which is the argument for end-to-end checks over
unit checks of the happy path.

**Phase 6 — Vision, separately.**
CLIP/SigLIP embeddings + SAM 2 + captioning, each licence-checked before download. Gate: the
pipelines run offline and their outputs enter the workspace with provenance.

Only after Phase 6 does "merge the strongest of each" become a sensible question — and by
then the answer will be measurable rather than assumed.

---

## 11. Sources

Formats: [PyTorch serialization](https://docs.pytorch.org/docs/2.14/notes/serialization.html) ·
[safetensors spec](https://github.com/safetensors/safetensors) ·
[GGUF spec](https://github.com/ggml-org/ggml/blob/master/docs/gguf.md) ·
[llama.cpp quantize](https://github.com/ggml-org/llama.cpp/blob/master/tools/quantize/README.md) ·
[ONNX IR](https://onnx.ai/onnx/repo-docs/IR.html) ·
[TF security](https://github.com/tensorflow/tensorflow/blob/master/SECURITY.md) ·
[Keras saving](https://keras.io/guides/serialization_and_saving/) ·
[LiteRT metadata](https://developers.google.com/edge/litert/conversion/tensorflow/metadata) ·
[Core ML spec](https://apple.github.io/coremltools/docs-guides/source/mlmodel.html) ·
[OpenVINO IR](https://docs.openvino.ai/2025/documentation/openvino-ir-format.html) ·
[NumPy format](https://numpy.org/doc/stable/reference/generated/numpy.lib.format.html) ·
[scikit-learn persistence](https://scikit-learn.org/stable/model_persistence.html) ·
[TensorRT](https://docs.nvidia.com/deeplearning/tensorrt/latest/architecture/how-trt-works.html) ·
[ExecuTorch PTE](https://docs.pytorch.org/executorch/stable/pte-file-format.html)

Merging: [Git Re-Basin](https://arxiv.org/html/2209.04836v6) ·
[OT Fusion](https://arxiv.org/abs/1910.05653) ·
[Model soups](https://arxiv.org/abs/2203.05482) ·
[TIES](https://arxiv.org/html/2306.01708v2) ·
[DARE](https://arxiv.org/abs/2311.03099) ·
[Task arithmetic](https://arxiv.org/abs/2212.04089) ·
[mergekit](https://github.com/arcee-ai/mergekit) ·
[CKA](https://arxiv.org/abs/1905.00414)

Efficiency: [GPTQ](https://arxiv.org/abs/2210.17323) · [AWQ](https://arxiv.org/abs/2306.00978) ·
[bitsandbytes](https://huggingface.co/docs/transformers/en/quantization/bitsandbytes) ·
[ORT quantization](https://onnxruntime.ai/docs/performance/model-optimizations/quantization.html) ·
[OpenVINO weight compression](https://docs.openvino.ai/2025/openvino-workflow/model-optimization-guide/weight-compression.html) ·
[RAPL](https://docs.kernel.org/power/powercap/powercap.html) ·
[MLPerf Power](https://arxiv.org/html/2410.12032v1) ·
[SBC benchmark study](https://arxiv.org/html/2511.07425v1) ·
[Pi 5 record](https://github.com/geerlingguy/ai-benchmarks/issues/7)

Models: [Qwen2.5](https://qwenlm.github.io/blog/qwen2.5/) ·
[EuroLLM](https://huggingface.co/utter-project/EuroLLM-1.7B-Instruct) ·
[Gemma terms](https://ai.google.dev/gemma/terms) ·
[Llama 3.2 licence](https://github.com/meta-llama/llama-models/blob/main/models/llama3_2/LICENSE) ·
[Qwen tokenizer](https://qwen.readthedocs.io/en/v2.5/getting_started/concepts.html) ·
[Ultralytics licence](https://www.ultralytics.com/license) ·
[Stability licence](https://stability.ai/license) ·
[BFL dev terms](https://bfl.ai/legal/non-commercial-license-terms) ·
[ImageNet terms](https://www.image-net.org/download.php) ·
[BigCode OpenRAIL](https://www.bigcode-project.org/docs/pages/bigcode-openrail/)

Architecture: [LIDA / Global Workspace](https://aaai.org/papers/0011-fs07-01-011-%EF%80%A0lida-a-computational-model-of-global-workspace-theory-and-developmental-learning/) ·
[Common Model of Cognition](https://ojs.aaai.org/aimagazine/index.php/aimagazine/article/view/2744) ·
[Switch Transformers](https://arxiv.org/abs/2101.03961) ·
[MAST agent-failure study](https://arxiv.org/html/2503.13657)

Adaptation: [PEFT LoRA](https://huggingface.co/docs/peft/package_reference/lora) ·
[QLoRA](https://arxiv.org/abs/2305.14314) ·
[vLLM multi-LoRA](https://docs.vllm.ai/en/latest/features/lora/) ·
[llama.cpp server](https://github.com/ggml-org/llama.cpp/blob/master/tools/server/README.md) ·
[RAG](https://arxiv.org/abs/2005.11401) ·
[SymPy](https://docs.sympy.org/latest/guides/solving/index.html) ·
[LIMA](https://arxiv.org/abs/2305.11206)
