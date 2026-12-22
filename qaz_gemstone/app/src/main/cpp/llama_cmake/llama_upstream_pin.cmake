# ==============================================================================
# QAZ GEMSTONE — Pinned Upstream ggml-org/llama.cpp Source & Build Profile
# Roadmap Phase 04 (Tasks 047, 050, 051, 052, 053)
#
# Attribution / License:
#   ggml-org/llama.cpp & ggml -> MIT License (see /THIRD_PARTY_NOTICES.md)
#   Optional ARM KleidiAI profile -> Apache-2.0 License
# ==============================================================================

set(QAZ_LLAMA_UPSTREAM_REPO "https://github.com/ggml-org/llama.cpp.git"
    CACHE STRING "Upstream ggml-org/llama.cpp git repository URL")

# Never silently track 'master' or 'main'. Operators or CI must supply an audited
# immutable 40-character commit SHA (or set QAZ_LLAMA_CPP_DIR to a verified checkout).
set(QAZ_LLAMA_UPSTREAM_REV "PIN_REQUIRED_FULL_40_CHAR_COMMIT_SHA"
    CACHE STRING "Pinned immutable 40-char commit SHA of ggml-org/llama.cpp")

set(QAZ_LLAMA_UPSTREAM_TAG "PIN_REQUIRED_REVIEWED_RELEASE_TAG"
    CACHE STRING "Reviewed release tag label corresponding to QAZ_LLAMA_UPSTREAM_REV")

option(QAZ_ENABLE_LLAMA_JNI "Build embedded native llama.cpp JNI shared library (libqazllama.so)" OFF)
option(QAZ_FETCH_LLAMA_CPP "Fetch pinned ggml-org/llama.cpp commit via FetchContent during CMake configure" OFF)
option(QAZ_ARM_KLEIDIAI "Enable optional ARM64 KleidiAI kernels (never required for correctness)" OFF)
set(QAZ_LLAMA_CPP_DIR "" CACHE PATH "Path to pre-checked-out reviewed ggml-org/llama.cpp source tree")

function(qaz_assert_pinned_llama_rev REV_VALUE)
  string(STRIP "${REV_VALUE}" _clean_rev)
  string(TOLOWER "${_clean_rev}" _lower_rev)
  if(_lower_rev STREQUAL "master" OR _lower_rev STREQUAL "main" OR _lower_rev STREQUAL "head")
    message(FATAL_ERROR "[QAZ Security Policy] Unpinned branch '${REV_VALUE}' is forbidden for llama.cpp builds. Pin a reviewed 40-character commit SHA.")
  endif()
  if(NOT _clean_rev MATCHES "^[0-9a-fA-F]{40}$")
    message(FATAL_ERROR "[QAZ Security Policy] QAZ_LLAMA_UPSTREAM_REV ('${REV_VALUE}') is not a pinned 40-character hex commit SHA. Set a verified commit SHA or attach QAZ_LLAMA_CPP_DIR.")
  endif()
endfunction()

function(qaz_configure_llama_portable_defaults)
  # Static link upstream llama/ggml libraries directly into libqazllama.so so only one
  # APK-packaged JNI library is exposed cleanly for QAZ.
  set(BUILD_SHARED_LIBS OFF CACHE BOOL "" FORCE)
  set(LLAMA_BUILD_TESTS OFF CACHE BOOL "" FORCE)
  set(LLAMA_BUILD_EXAMPLES OFF CACHE BOOL "" FORCE)
  set(LLAMA_BUILD_SERVER OFF CACHE BOOL "" FORCE)
  set(LLAMA_BUILD_TOOLS OFF CACHE BOOL "" FORCE)
  set(LLAMA_CURL OFF CACHE BOOL "" FORCE)

  # Keep CPU baseline strictly portable: use runtime CPU feature detection without
  # global -march=... flags that break older ARMv8-A devices (Roadmap 052).
  set(GGML_NATIVE OFF CACHE BOOL "" FORCE)
  set(GGML_OPENMP OFF CACHE BOOL "" FORCE)
  set(GGML_LLAMAFILE OFF CACHE BOOL "" FORCE)

  if(ANDROID AND ANDROID_ABI STREQUAL "arm64-v8a")
    set(GGML_CPU_ALL_VARIANTS ON CACHE BOOL "" FORCE)
    if(QAZ_ARM_KLEIDIAI)
      set(GGML_CPU_KLEIDIAI ON CACHE BOOL "" FORCE)
    else()
      set(GGML_CPU_KLEIDIAI OFF CACHE BOOL "" FORCE)
    endif()
  else()
    set(GGML_CPU_KLEIDIAI OFF CACHE BOOL "" FORCE)
  endif()
endfunction()
