# QAZ GEMSTONE — Third-Party Software, Model & Typography License Notices

This file records the license and attribution notices for third-party native components, libraries, starter model catalog entries, and bundled typography referenced by **QAZ GEMSTONE**. Renaming QAZ-owned UI labels never removes required third-party notices (`Roadmap 048, 070, 114, 115`).

---

## 1. ggml-org/llama.cpp (`libqazllama.so` embedded GGUF JNI engine)

- **Repository:** `https://github.com/ggml-org/llama.cpp`
- **License:** MIT License
- **Attribution:** `Copyright (c) 2023-2025 The ggml authors`
- **Pinning Policy:** Configured via `app/src/main/cpp/llama_cmake/llama_upstream_pin.cmake`. Never tracks an unpinned `master` or `main` branch; release builds must pin a reviewed immutable 40-character commit SHA (queryable via `https://api.github.com/repos/ggml-org/llama.cpp/commits/<REVIEWED_TAG>`).

```text
MIT License

Copyright (c) 2023-2025 The ggml authors

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.
```

---

## 2. ggml Tensor Library

- **Repository:** `https://github.com/ggml-org/ggml` (vendored within `ggml-org/llama.cpp`)
- **License:** MIT License
- **Attribution:** `Copyright (c) 2023-2025 The ggml authors`

---

## 3. Optional ARM KleidiAI Acceleration Profile (`QAZ_ARM_KLEIDIAI`)

- **Repository:** `https://gitlab.arm.com/kleidi/kleidiai` / `https://github.com/ARM-software/kleidiai`
- **License:** Apache License, Version 2.0
- **Usage Scope:** Optional CMake profile (`-DQAZ_ARM_KLEIDIAI=ON` on `arm64-v8a` only) using runtime CPU feature detection (`GGML_CPU_ALL_VARIANTS=ON`). Never required for correctness on portable ARMv8-A devices.

---

## 4. Starter Model Catalog Metadata Attributions (`qaz_starter_model_catalog.json`)

No model weights are bundled inside the QAZ GEMSTONE APK (`Roadmap 018, 066`). When a user explicitly opts in to download a model via AI Model Foundry, the following upstream repositories and licenses apply:

1. **SmolLM2 360M Instruct (`smollm2-360m-instruct-q8_0.gguf`)**
   - **Repository:** `HuggingFaceTB/SmolLM2-360M-Instruct-GGUF` (base model: `HuggingFaceTB/SmolLM2-360M-Instruct`)
   - **License:** Apache License, Version 2.0 (`Apache-2.0`)
2. **TinyLlama 1.1B Chat v1.0 (`TinyLlama-1.1B-Chat-v1.0-Q3_K_M.gguf`)**
   - **Repository:** `tensorblock/TinyLlama-1.1B-Chat-v1.0-GGUF` (community GGUF quantization by TensorBlock of `TinyLlama/TinyLlama-1.1B-Chat-v1.0`)
   - **License:** Apache License, Version 2.0 (`Apache-2.0`)
3. **Phi-3 Mini 4K Instruct (`Phi-3-mini-4k-instruct-q4.gguf`)**
   - **Repository:** `microsoft/Phi-3-mini-4k-instruct-gguf`
   - **License:** MIT License (`MIT`)

---

## 5. Bundled Local Typography (`app/src/main/res/font/`)

- **`Inter` (`res/font/inter.ttf`)**: Designed by Rasmus Andersson (`https://rsms.me/inter/`), licensed under the SIL Open Font License, Version 1.1 (`OFL-1.1`).
- **`JetBrains Mono` (`res/font/jetbrains_mono.ttf`)**: Designed by JetBrains s.r.o. (`https://www.jetbrains.com/lp/mono/`), licensed under the SIL Open Font License, Version 1.1 (`OFL-1.1`) / Apache-2.0.
- **`Space Grotesk` (`res/font/space_grotesk.ttf`)**: Designed by Florian Karsten (`https://fonts.floriankarsten.com/space-grotesk`), licensed under the SIL Open Font License, Version 1.1 (`OFL-1.1`).

---

## 6. Android Jetpack, Kotlin & Material 3 Libraries

- **Components:** AndroidX Compose, Activity, Lifecycle, Navigation, Room, DataStore, DocumentFile, Kotlin Coroutines.
- **License:** Apache License, Version 2.0 (`Apache-2.0`).

---

## 7. QAZ Native PTY (`libqazpty.so`) & Kotlin Runtime Modules

- **Files:** `app/src/main/cpp/qaz_pty_core.cpp`, `app/src/main/cpp/qaz_pty_jni.cpp`, `app/src/main/cpp/qaz_llama_jni.cpp`
- **License:** QAZ GEMSTONE Standalone Source (Original implementation; zero Termux or tmux code or dependencies).
