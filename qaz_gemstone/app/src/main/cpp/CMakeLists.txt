cmake_minimum_required(VERSION 3.22.1)
project(qaz_native LANGUAGES C CXX)

set(CMAKE_CXX_STANDARD 20)
set(CMAKE_CXX_STANDARD_REQUIRED ON)
set(CMAKE_CXX_EXTENSIONS OFF)

# 1. Dedicated QAZ C++20 PTY Target (Strictly Independent of LLM Runtime - Roadmap 049 & RV2.03)
if(ANDROID)
  add_library(qazpty SHARED
    qaz_pty_core.cpp
    qaz_pty_jni.cpp
  )
  target_link_libraries(qazpty PRIVATE log)
elseif(WIN32)
  # Windows 11 native ConPTY backend (CreatePseudoConsole / ResizePseudoConsole) — zero POSIX libutil dependency
  add_library(qaz_conpty_core STATIC
    qaz_conpty_win.cpp
  )
  target_compile_definitions(qaz_conpty_core PRIVATE UNICODE _UNICODE WIN32_LEAN_AND_MEAN)
  target_link_libraries(qaz_conpty_core PRIVATE kernel32)

  enable_testing()
  add_executable(conpty_host_smoke
    tests/conpty_host_smoke.cpp
  )
  target_link_libraries(conpty_host_smoke PRIVATE qaz_conpty_core)
  add_test(NAME conpty_host_smoke COMMAND conpty_host_smoke)

  add_executable(llama_jni_smoke
    tests/llama_jni_smoke.cpp
  )
  add_test(NAME llama_jni_smoke COMMAND llama_jni_smoke)
elseif(UNIX)
  # Linux / POSIX desktop native PTY backend (forkpty / termios / TIOCSWINSZ / SIGWINCH)
  add_library(qaz_pty_core STATIC
    qaz_pty_core.cpp
  )
  if(CMAKE_SYSTEM_NAME STREQUAL "Linux")
    target_link_libraries(qaz_pty_core PRIVATE util)
  endif()
  enable_testing()
  add_executable(pty_host_smoke
    tests/pty_host_smoke.cpp
  )
  target_link_libraries(pty_host_smoke PRIVATE qaz_pty_core)
  add_test(NAME pty_host_smoke COMMAND pty_host_smoke)

  add_executable(llama_jni_smoke
    tests/llama_jni_smoke.cpp
  )
  add_test(NAME llama_jni_smoke COMMAND llama_jni_smoke)
endif()

# 2. Dedicated Embedded llama.cpp JNI Target (Roadmap 047-054)
include("${CMAKE_CURRENT_SOURCE_DIR}/llama_cmake/llama_upstream_pin.cmake")

if(ANDROID AND (QAZ_ENABLE_LLAMA_JNI OR NOT "${QAZ_LLAMA_CPP_DIR}" STREQUAL ""))
  # Build on primary device ABI (arm64-v8a) and optional emulator ABI (x86_64);
  # unsupported ABIs (e.g. 32-bit armeabi-v7a) intentionally omit libqazllama.so
  # so Kotlin runtime checks report UNAVAILABLE accurately (Roadmap 050, 051).
  if(ANDROID_ABI STREQUAL "arm64-v8a" OR ANDROID_ABI STREQUAL "x86_64")
    qaz_configure_llama_portable_defaults()

    if(NOT "${QAZ_LLAMA_CPP_DIR}" STREQUAL "" AND EXISTS "${QAZ_LLAMA_CPP_DIR}/CMakeLists.txt")
      add_subdirectory("${QAZ_LLAMA_CPP_DIR}" "${CMAKE_CURRENT_BINARY_DIR}/llama_cpp_build" EXCLUDE_FROM_ALL)
    elseif(QAZ_FETCH_LLAMA_CPP)
      qaz_assert_pinned_llama_rev("${QAZ_LLAMA_UPSTREAM_REV}")
      include(FetchContent)
      FetchContent_Declare(
        llama_cpp
        GIT_REPOSITORY "${QAZ_LLAMA_UPSTREAM_REPO}"
        GIT_TAG "${QAZ_LLAMA_UPSTREAM_REV}"
        GIT_SHALLOW FALSE
      )
      FetchContent_MakeAvailable(llama_cpp)
    else()
      message(STATUS "qazllama skipped: attach QAZ_LLAMA_CPP_DIR or pass QAZ_FETCH_LLAMA_CPP=ON with pinned SHA.")
    endif()

    if(TARGET llama)
      add_library(qazllama SHARED
        qaz_llama_jni.cpp
      )
      target_link_libraries(qazllama PRIVATE llama log android)
      if(QAZ_ARM_KLEIDIAI AND ANDROID_ABI STREQUAL "arm64-v8a")
        target_compile_definitions(qazllama PRIVATE QAZ_KLEIDIAI_ENABLED=1)
      endif()
    endif()
  else()
    message(STATUS "qazllama omitted for ABI=${ANDROID_ABI}; APK reports unsupported ABI cleanly.")
  endif()
endif()
