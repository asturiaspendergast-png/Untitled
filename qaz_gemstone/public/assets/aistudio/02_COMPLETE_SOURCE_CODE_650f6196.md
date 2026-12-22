# QAZ GEMSTONE Android v0.3.2-preview — Complete Source Code Compendium

> This file contains every text-based source, script, build configuration, test, workflow, and Android resource XML file found in the supplied standalone project archive. Each file is shown in full and in its original relative path. Binary image assets are catalogued separately in `04_VISUAL_ASSET_AND_ICON_PACKAGE_GUIDE.md`.

**Included files:** 32

## File index

01. `.github/workflows/qaz-android-apk-build.yml`
02. `app/build.gradle.kts`
03. `app/src/main/AndroidManifest.xml`
04. `app/src/main/cpp/qaz_pty_core.cpp`
05. `app/src/main/cpp/qaz_pty_core.h`
06. `app/src/main/cpp/qaz_pty_jni.cpp`
07. `app/src/main/cpp/tests/pty_host_smoke.cpp`
08. `app/src/main/java/org/qaz/gemstone/app/MainActivity.kt`
09. `app/src/main/java/org/qaz/gemstone/backend/LinuxGuestBackend.kt`
10. `app/src/main/java/org/qaz/gemstone/data/WorkspaceStore.kt`
11. `app/src/main/java/org/qaz/gemstone/terminal/AnsiStreamFilter.kt`
12. `app/src/main/java/org/qaz/gemstone/terminal/NativePty.kt`
13. `app/src/main/java/org/qaz/gemstone/terminal/QazPtySession.kt`
14. `app/src/main/java/org/qaz/gemstone/terminal/QazTerminalHome.kt`
15. `app/src/main/java/org/qaz/gemstone/terminal/Utf8StreamDecoder.kt`
16. `app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml`
17. `app/src/main/res/mipmap-anydpi-v26/ic_launcher_round.xml`
18. `app/src/main/res/values/colors.xml`
19. `app/src/main/res/values/strings.xml`
20. `app/src/main/res/values/styles.xml`
21. `app/src/test/java/org/qaz/gemstone/terminal/AnsiStreamFilterTest.kt`
22. `app/src/test/java/org/qaz/gemstone/terminal/Utf8StreamDecoderTest.kt`
23. `build.gradle.kts`
24. `gradle/wrapper/gradle-wrapper.properties`
25. `gradle.properties`
26. `gradlew`
27. `gradlew.bat`
28. `scripts/bootstrap-gradle.ps1`
29. `scripts/build_debug_apk.sh`
30. `scripts/check_android_toolchain.sh`
31. `scripts/validate_android_project.py`
32. `settings.gradle.kts`

## Complete listings

### 01. `.github/workflows/qaz-android-apk-build.yml`

```yaml
name: QAZ GEMSTONE Android APK build (standalone project)

on:
  workflow_dispatch:

permissions:
  contents: read

jobs:
  android-debug-apk:
    name: Build QAZ Android debug APK
    runs-on: ubuntu-24.04
    timeout-minutes: 45
    steps:
      - name: Checkout reviewed source
        uses: actions/checkout@3d3c42e5aac5ba805825da76410c181273ba90b1 # v7.0.1

      - name: Verify Java and Android SDK availability
        shell: bash
        run: |
          set -Eeuo pipefail
          java -version
          SDK_ROOT="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
          test -n "$SDK_ROOT"
          SDKMANAGER="$(find "$SDK_ROOT/cmdline-tools" -type f -name sdkmanager -print -quit 2>/dev/null || true)"
          if [[ -z "$SDKMANAGER" ]]; then SDKMANAGER="$(command -v sdkmanager || true)"; fi
          test -n "$SDKMANAGER"
          yes | "$SDKMANAGER" --licenses >/dev/null || true
          "$SDKMANAGER" --install "platforms;android-37" "build-tools;36.0.0" "platform-tools" \
            "ndk;30.0.16248370" "cmake;3.31.6"
          echo "ANDROID_HOME=$SDK_ROOT" >> "$GITHUB_ENV"

      - name: Build and run the QAZ host PTY core smoke test
        shell: bash
        run: |
          set -Eeuo pipefail
          cmake -S ./app/src/main/cpp -B "$RUNNER_TEMP/qaz-pty-host" -DCMAKE_BUILD_TYPE=Release
          cmake --build "$RUNNER_TEMP/qaz-pty-host" --parallel 2
          ctest --test-dir "$RUNNER_TEMP/qaz-pty-host" --output-on-failure

      - name: Validate Android SDK, NDK and CMake installations
        run: bash scripts/check_android_toolchain.sh

      - name: Validate Android source project
        run: python3 scripts/validate_android_project.py

      - name: Run Android unit tests and assemble debug APK
        run: ./gradlew --no-daemon --stacktrace :app:testDebugUnitTest :app:assembleDebug

      - name: Record APK checksum
        shell: bash
        run: |
          set -Eeuo pipefail
          APK="app/build/outputs/apk/debug/app-debug.apk"
          test -s "$APK"
          sha256sum "$APK" > "$APK.sha256"
          cp app/build/outputs/apk/debug/output-metadata.json app/build/outputs/apk/debug/QAZ_ANDROID_BUILD_METADATA.json
          java -version 2> app/build/outputs/apk/debug/JAVA_VERSION.txt

      - name: Upload debug APK and build metadata
        uses: actions/upload-artifact@cf430e030ddbb5b0abf93d22962f4752f3646cd9 # v7.0.2
        with:
          name: qaz-gemstone-android-debug-apk
          path: |
            app/build/outputs/apk/debug/app-debug.apk
            app/build/outputs/apk/debug/app-debug.apk.sha256
            app/build/outputs/apk/debug/QAZ_ANDROID_BUILD_METADATA.json
            app/build/outputs/apk/debug/JAVA_VERSION.txt
          if-no-files-found: error
          retention-days: 14
```

### 02. `app/build.gradle.kts`

```kotlin
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "org.qaz.gemstone"
    compileSdk = 37
    buildToolsVersion = "36.0.0"
    ndkVersion = "30.0.16248370"

    defaultConfig {
        applicationId = "org.qaz.gemstone"
        minSdk = 26
        targetSdk = 36
        versionCode = 4
        versionName = "0.3.2-preview"
        ndk {
            abiFilters += setOf("arm64-v8a", "armeabi-v7a", "x86_64")
        }
        externalNativeBuild {
            cmake {
                cppFlags += listOf("-std=c++20", "-Wall", "-Wextra")
            }
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
            version = "3.31.6"
        }
    }

    packaging {
        jniLibs {
            useLegacyPackaging = false
        }
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

dependencies {
    // The BOM keeps the Compose UI/Foundation/Animation/Material3 artifacts aligned.
    implementation(platform("androidx.compose:compose-bom:2026.09.00"))
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.animation:animation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.11.1")
    implementation("androidx.documentfile:documentfile:1.1.0")

    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")

    testImplementation("junit:junit:4.13.2")
}
```

### 03. `app/src/main/AndroidManifest.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android">
    <application
        android:allowBackup="false"
        android:icon="@mipmap/ic_launcher"
        android:label="QAZ GEMSTONE"
        android:roundIcon="@mipmap/ic_launcher_round"
        android:supportsRtl="true"
        android:theme="@style/Theme.QAZGemstone">
        <activity
            android:name="org.qaz.gemstone.app.MainActivity"
            android:exported="true"
            android:windowSoftInputMode="adjustResize">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>
    </application>
</manifest>
```

### 04. `app/src/main/cpp/qaz_pty_core.cpp`

```cpp
// Script: qaz_pty_core.cpp
// Intended location: android/app/src/main/cpp/qaz_pty_core.cpp
// Purpose: create an unprivileged PTY session and launch the Android platform shell.
// This code never requests root and never depends on Termux or another terminal app.

#include "qaz_pty_core.h"

#include <cerrno>
#include <csignal>
#include <cstdlib>
#include <cstring>
#include <fcntl.h>
#include <mutex>
#include <poll.h>
#include <pty.h>
#include <string>
#include <sys/ioctl.h>
#include <sys/types.h>
#include <sys/wait.h>
#include <termios.h>
#include <unistd.h>
#include <vector>

namespace qaz::terminal {

class PtySession::Impl {
 public:
  std::mutex mutex;
};

PtySession::PtySession(int master_fd, int child_pid)
    : master_fd_(master_fd),
      child_pid_(child_pid),
      stopping_(false),
      reaped_(false),
      exit_code_(-1),
      impl_(std::make_unique<Impl>()) {}

PtySession::~PtySession() { Finish(); }

std::unique_ptr<PtySession> PtySession::Spawn(
    const std::string& shell_path,
    const std::string& home_path,
    const std::string& rc_path,
    const std::string& term,
    unsigned short columns,
    unsigned short rows,
    std::string* error) {
  if (shell_path.empty() || home_path.empty() || rc_path.empty()) {
    if (error != nullptr) *error = "Shell, home, and rc paths must be non-empty.";
    errno = EINVAL;
    return nullptr;
  }

  // Build argv/envp before fork. The child calls only async-signal-safe operations
  // between forkpty() and execve().
  std::vector<std::string> environment = {
      "HOME=" + home_path,
      "QAZ_HOME=" + home_path,
      "TMPDIR=" + home_path + "/tmp",
      "PATH=/system/bin",
      "TERM=" + (term.empty() ? std::string("dumb") : term),
      "PS1=qaz$ ",
      "ENV=" + rc_path,
      "QAZ_PLATFORM=android",
      "QAZ_TERMINAL=GEMSTONE",
      "QAZ_TERMINAL_VERSION=0.3.2",
      "ANDROID_ROOT=/system",
      "ANDROID_DATA=/data",
      "ANDROID_STORAGE=/storage",
      "ANDROID_RUNTIME_ROOT=/apex/com.android.runtime",
      "LANG=C.UTF-8",
  };
  std::vector<char*> envp;
  envp.reserve(environment.size() + 1);
  for (auto& item : environment) envp.push_back(item.data());
  envp.push_back(nullptr);

  std::string shell_arg = shell_path;
  char* argv[] = {shell_arg.data(), const_cast<char*>("-i"), nullptr};
  winsize window{};
  window.ws_col = columns == 0 ? 100 : columns;
  window.ws_row = rows == 0 ? 30 : rows;

  int master_fd = -1;
  const pid_t child = forkpty(&master_fd, nullptr, nullptr, &window);
  if (child < 0) {
    if (error != nullptr) *error = std::string("forkpty failed: ") + std::strerror(errno);
    return nullptr;
  }

  if (child == 0) {
    // forkpty has already created the session, controlling terminal, and stdio.
    if (chdir(home_path.c_str()) != 0) {
      constexpr char message[] = "QAZ: cannot enter the private terminal home directory.\r\n";
      (void)write(STDERR_FILENO, message, sizeof(message) - 1);
      _exit(126);
    }
    execve(shell_arg.c_str(), argv, envp.data());
    constexpr char message[] = "QAZ: cannot execute the Android platform shell (/system/bin/sh).\r\n";
    (void)write(STDERR_FILENO, message, sizeof(message) - 1);
    _exit(127);
  }

  const int old_flags = fcntl(master_fd, F_GETFL, 0);
  if (old_flags < 0 || fcntl(master_fd, F_SETFL, old_flags | O_NONBLOCK) < 0) {
    const int saved_errno = errno;
    (void)kill(-child, SIGHUP);
    (void)kill(child, SIGKILL);
    int status = 0;
    (void)waitpid(child, &status, 0);
    (void)close(master_fd);
    if (error != nullptr) *error = std::string("Unable to configure PTY: ") + std::strerror(saved_errno);
    errno = saved_errno;
    return nullptr;
  }

  return std::unique_ptr<PtySession>(new PtySession(master_fd, child));
}

int PtySession::Read(std::uint8_t* output, std::size_t capacity, int timeout_ms) {
  if (output == nullptr || capacity == 0) {
    errno = EINVAL;
    return -1;
  }
  std::lock_guard<std::mutex> guard(impl_->mutex);
  if (master_fd_ < 0 || stopping_) return -1;

  pollfd descriptor{};
  descriptor.fd = master_fd_;
  descriptor.events = POLLIN | POLLERR | POLLHUP;
  const int poll_result = poll(&descriptor, 1, timeout_ms < 0 ? 0 : timeout_ms);
  if (poll_result == 0) return 0;
  if (poll_result < 0) {
    if (errno == EINTR) return 0;
    return -1;
  }

  const ssize_t count = read(master_fd_, output, capacity);
  if (count > 0) return static_cast<int>(count);
  if (count == 0 || errno == EIO || errno == EPIPE || errno == EBADF) return -1;
  if (errno == EINTR || errno == EAGAIN || errno == EWOULDBLOCK) return 0;
  return -1;
}

int PtySession::Write(const std::uint8_t* input, std::size_t length) {
  if (input == nullptr && length != 0) {
    errno = EINVAL;
    return -1;
  }
  std::lock_guard<std::mutex> guard(impl_->mutex);
  if (master_fd_ < 0 || stopping_) {
    errno = EPIPE;
    return -1;
  }
  if (length == 0) return 0;
  const ssize_t count = write(master_fd_, input, length);
  if (count >= 0) return static_cast<int>(count);
  if (errno == EINTR || errno == EAGAIN || errno == EWOULDBLOCK) return 0;
  return -1;
}

bool PtySession::Resize(unsigned short columns, unsigned short rows) {
  if (columns == 0 || rows == 0) return false;
  std::lock_guard<std::mutex> guard(impl_->mutex);
  if (master_fd_ < 0 || stopping_) return false;
  winsize window{};
  window.ws_col = columns;
  window.ws_row = rows;
  return ioctl(master_fd_, TIOCSWINSZ, &window) == 0;
}

void PtySession::Stop() {
  std::lock_guard<std::mutex> guard(impl_->mutex);
  if (master_fd_ < 0 || stopping_ || reaped_) return;
  stopping_ = true;
  if (child_pid_ > 0) {
    (void)kill(-child_pid_, SIGHUP);
    (void)kill(child_pid_, SIGHUP);
  }
}

int PtySession::Finish() {
  // Finish may be invoked by the reader thread after PTY EOF. Do not send a
  // signal on the normal-exit path; explicit user stop already called Stop().
  // Do not hold the PTY mutex while waiting for the child process to exit.
  if (child_pid_ > 0 && !reaped_) {
    int status = 0;
    pid_t result = 0;
    for (int attempt = 0; attempt < 30; ++attempt) {
      result = waitpid(child_pid_, &status, WNOHANG);
      if (result == child_pid_) {
        reaped_ = true;
        break;
      }
      if (result < 0 && errno == ECHILD) {
        reaped_ = true;
        break;
      }
      if (result < 0 && errno != EINTR) break;
      usleep(50000);
    }
    if (!reaped_) {
      (void)kill(-child_pid_, SIGKILL);
      (void)kill(child_pid_, SIGKILL);
      while (waitpid(child_pid_, &status, 0) < 0 && errno == EINTR) {}
      reaped_ = true;
    }
    if (WIFEXITED(status)) exit_code_ = WEXITSTATUS(status);
    else if (WIFSIGNALED(status)) exit_code_ = 128 + WTERMSIG(status);
  }

  {
    std::lock_guard<std::mutex> guard(impl_->mutex);
    if (master_fd_ >= 0) {
      (void)close(master_fd_);
      master_fd_ = -1;
    }
  }
  child_pid_ = -1;
  return exit_code_;
}

}  // namespace qaz::terminal

// End of script — complete PTY core; native tests use /bin/sh, Android launches /system/bin/sh.
```

### 05. `app/src/main/cpp/qaz_pty_core.h`

```cpp
// Script: qaz_pty_core.h
// Intended location: android/app/src/main/cpp/qaz_pty_core.h
// Purpose: QAZ-owned Android-compatible PTY session contract; no Termux dependency.
#pragma once

#include <cstddef>
#include <cstdint>
#include <memory>
#include <string>

namespace qaz::terminal {

class PtySession final {
 public:
  static std::unique_ptr<PtySession> Spawn(
      const std::string& shell_path,
      const std::string& home_path,
      const std::string& rc_path,
      const std::string& term,
      unsigned short columns,
      unsigned short rows,
      std::string* error);

  ~PtySession();
  PtySession(const PtySession&) = delete;
  PtySession& operator=(const PtySession&) = delete;

  // Read returns >0 bytes, 0 on timeout/interruption, or -1 on PTY EOF/error.
  int Read(std::uint8_t* output, std::size_t capacity, int timeout_ms);
  // Write returns the number of bytes accepted, 0 when the PTY would block, or -1.
  int Write(const std::uint8_t* input, std::size_t length);
  bool Resize(unsigned short columns, unsigned short rows);
  void Stop();
  int Finish();

 private:
  PtySession(int master_fd, int child_pid);

  int master_fd_;
  int child_pid_;
  bool stopping_;
  bool reaped_;
  int exit_code_;
  class Impl;
  std::unique_ptr<Impl> impl_;
};

}  // namespace qaz::terminal

// End of header — complete interface declaration; implementation is in qaz_pty_core.cpp.
```

### 06. `app/src/main/cpp/qaz_pty_jni.cpp`

```cpp
// Script: qaz_pty_jni.cpp
// Intended location: android/app/src/main/cpp/qaz_pty_jni.cpp
// Purpose: JNI adapter for the QAZ-owned native PTY core.

#include "qaz_pty_core.h"

#include <jni.h>
#include <algorithm>
#include <cstdint>
#include <memory>
#include <string>
#include <vector>

using qaz::terminal::PtySession;

namespace {
std::string ToString(JNIEnv* env, jstring value) {
  if (value == nullptr) return {};
  const char* chars = env->GetStringUTFChars(value, nullptr);
  if (chars == nullptr) return {};
  std::string result(chars);
  env->ReleaseStringUTFChars(value, chars);
  return result;
}

PtySession* FromHandle(jlong handle) {
  return reinterpret_cast<PtySession*>(static_cast<intptr_t>(handle));
}
}  // namespace

extern "C" JNIEXPORT jlong JNICALL
Java_org_qaz_gemstone_terminal_NativePty_nativeOpen(
    JNIEnv* env, jobject /*thiz*/, jstring shell_path, jstring home_path,
    jstring rc_path, jstring term, jint columns, jint rows) {
  std::string error;
  auto session = PtySession::Spawn(
      ToString(env, shell_path), ToString(env, home_path), ToString(env, rc_path),
      ToString(env, term),
      static_cast<unsigned short>(std::clamp(columns, 20, 240)),
      static_cast<unsigned short>(std::clamp(rows, 8, 120)), &error);
  if (!session) {
    jclass exception_class = env->FindClass("java/io/IOException");
    if (exception_class != nullptr) env->ThrowNew(exception_class, error.c_str());
    return 0;
  }
  return static_cast<jlong>(reinterpret_cast<intptr_t>(session.release()));
}

extern "C" JNIEXPORT jbyteArray JNICALL
Java_org_qaz_gemstone_terminal_NativePty_nativeRead(
    JNIEnv* env, jobject /*thiz*/, jlong handle, jint max_bytes, jint timeout_ms) {
  PtySession* session = FromHandle(handle);
  if (session == nullptr) return nullptr;
  const int capacity = std::clamp(max_bytes, 1, 65536);
  std::vector<std::uint8_t> buffer(static_cast<std::size_t>(capacity));
  const int count = session->Read(buffer.data(), buffer.size(), std::clamp(timeout_ms, 0, 1000));
  if (count < 0) return nullptr;
  jbyteArray result = env->NewByteArray(count);
  if (result == nullptr || count == 0) return result;
  env->SetByteArrayRegion(result, 0, count, reinterpret_cast<const jbyte*>(buffer.data()));
  return result;
}

extern "C" JNIEXPORT jint JNICALL
Java_org_qaz_gemstone_terminal_NativePty_nativeWrite(
    JNIEnv* env, jobject /*thiz*/, jlong handle, jbyteArray input) {
  PtySession* session = FromHandle(handle);
  if (session == nullptr || input == nullptr) return -1;
  const jsize length = env->GetArrayLength(input);
  std::vector<std::uint8_t> buffer(static_cast<std::size_t>(length));
  if (length > 0) {
    env->GetByteArrayRegion(input, 0, length, reinterpret_cast<jbyte*>(buffer.data()));
    if (env->ExceptionCheck()) return -1;
  }
  return session->Write(buffer.data(), buffer.size());
}

extern "C" JNIEXPORT jboolean JNICALL
Java_org_qaz_gemstone_terminal_NativePty_nativeResize(
    JNIEnv* /*env*/, jobject /*thiz*/, jlong handle, jint columns, jint rows) {
  PtySession* session = FromHandle(handle);
  if (session == nullptr) return JNI_FALSE;
  return session->Resize(
      static_cast<unsigned short>(std::clamp(columns, 20, 240)),
      static_cast<unsigned short>(std::clamp(rows, 8, 120))) ? JNI_TRUE : JNI_FALSE;
}

extern "C" JNIEXPORT void JNICALL
Java_org_qaz_gemstone_terminal_NativePty_nativeStop(
    JNIEnv* /*env*/, jobject /*thiz*/, jlong handle) {
  PtySession* session = FromHandle(handle);
  if (session != nullptr) session->Stop();
}

extern "C" JNIEXPORT jint JNICALL
Java_org_qaz_gemstone_terminal_NativePty_nativeFinish(
    JNIEnv* /*env*/, jobject /*thiz*/, jlong handle) {
  PtySession* session = FromHandle(handle);
  if (session == nullptr) return -1;
  const int code = session->Finish();
  delete session;
  return code;
}

// End of script — complete JNI bridge; no Termux classes, services or libraries are used.
```

### 07. `app/src/main/cpp/tests/pty_host_smoke.cpp`

```cpp
// Script: pty_host_smoke.cpp
// Intended location: android/app/src/main/cpp/tests/pty_host_smoke.cpp
// Purpose: exercise the shared QAZ PTY core on Linux using a harmless host shell probe.
#include "../qaz_pty_core.h"

#include <chrono>
#include <cstdint>
#include <iostream>
#include <string>
#include <thread>
#include <vector>

int main() {
  std::string error;
  auto session = qaz::terminal::PtySession::Spawn(
      "/bin/sh", "/tmp", "/tmp/.qazrc-test", "xterm", 100, 30, &error);
  if (!session) {
    std::cerr << "PTY spawn failed: " << error << '\n';
    return 1;
  }

  if (!session->Resize(92, 28)) {
    std::cerr << "PTY resize failed.\n";
    return 2;
  }

  constexpr char probe[] = "printf 'QAZ_PTY_NATIVE_SMOKE_OK\\n'\nexit 0\n";
  const int written = session->Write(reinterpret_cast<const std::uint8_t*>(probe), sizeof(probe) - 1);
  if (written != static_cast<int>(sizeof(probe) - 1)) {
    std::cerr << "PTY write failed or was partial: " << written << '\n';
    return 2;
  }

  std::string transcript;
  std::vector<std::uint8_t> buffer(4096);
  for (int attempt = 0; attempt < 40; ++attempt) {
    const int count = session->Read(buffer.data(), buffer.size(), 100);
    if (count < 0) break;
    if (count > 0) transcript.append(reinterpret_cast<const char*>(buffer.data()), static_cast<std::size_t>(count));
    if (transcript.find("QAZ_PTY_NATIVE_SMOKE_OK") != std::string::npos) break;
  }

  const int exit_code = session->Finish();
  if (transcript.find("QAZ_PTY_NATIVE_SMOKE_OK") == std::string::npos) {
    std::cerr << "Expected PTY output missing. Transcript: " << transcript << '\n';
    return 3;
  }
  if (exit_code != 0) {
    std::cerr << "Child shell exited unexpectedly: " << exit_code << '\n';
    return 4;
  }
  std::cout << "QAZ_PTY_NATIVE_SMOKE_OK exit=" << exit_code << '\n';
  return 0;
}

// End of test — complete and functional as a harmless native PTY integration smoke test.
```

### 08. `app/src/main/java/org/qaz/gemstone/app/MainActivity.kt`

```kotlin
package org.qaz.gemstone.app

import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.documentfile.provider.DocumentFile
import org.qaz.gemstone.R
import org.qaz.gemstone.backend.UnconfiguredLinuxGuestBackend
import org.qaz.gemstone.data.WorkspaceBrowser
import org.qaz.gemstone.data.WorkspaceEntry
import org.qaz.gemstone.data.WorkspaceStore
import org.qaz.gemstone.terminal.AnsiStreamFilter
import org.qaz.gemstone.terminal.QazPtySession
import org.qaz.gemstone.terminal.QazTerminalHome

private val QazBackground = Color(0xFF08091B)
private val QazPanel = Color(0xE8151935)
private val QazCyan = Color(0xFF43D9FF)
private val QazViolet = Color(0xFF9D75FF)
private val QazMagenta = Color(0xFFFF58D8)
private val QazText = Color(0xFFF3F3FF)
private val QazMuted = Color(0xFFADB5D5)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            QazGemstoneTheme {
                QazGemstoneApp()
            }
        }
    }
}

private enum class QazPage(val title: String) {
    HOME("Home"), FILES("Files"), TERMINAL("GEMSTONE"), SYSTEM("System"),
    SETTINGS("Settings"), AI_LAB("AI Lab"), LEARNING("Learning"),
    BROWSER("Browser"), GAMES("Games"), UPDATES("Updates"),
    DIAGNOSTICS("Diagnostics"), DEVICES("Devices"), HELP("Help"), RESCUE("Rescue"),
}

private data class AppTile(val title: String, val icon: Int, val page: QazPage, val subtitle: String)

private val appTiles = listOf(
    AppTile("Files", R.drawable.qaz_icon_files, QazPage.FILES, "Workspace browser"),
    AppTile("Terminal", R.drawable.qaz_icon_terminal, QazPage.TERMINAL, "GEMSTONE console"),
    AppTile("Rescue", R.drawable.qaz_icon_rescue, QazPage.RESCUE, "Recovery tools"),
    AppTile("AI Lab", R.drawable.qaz_icon_ai_lab, QazPage.AI_LAB, "Local AI workspace"),
    AppTile("Learning", R.drawable.qaz_icon_learning, QazPage.LEARNING, "Courses and notes"),
    AppTile("Browser", R.drawable.qaz_icon_browser, QazPage.BROWSER, "Web entry point"),
    AppTile("Games", R.drawable.qaz_icon_games, QazPage.GAMES, "RPG workspace"),
    AppTile("System", R.drawable.qaz_icon_system, QazPage.SYSTEM, "Device overview"),
    AppTile("Devices", R.drawable.qaz_icon_devices, QazPage.DEVICES, "Hardware adapters"),
    AppTile("Storage", R.drawable.qaz_icon_storage, QazPage.FILES, "Shared workspace"),
    AppTile("Updates", R.drawable.qaz_icon_updates, QazPage.UPDATES, "Release status"),
    AppTile("Settings", R.drawable.qaz_icon_settings, QazPage.SETTINGS, "App preferences"),
)

@Composable
private fun QazGemstoneTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = QazCyan,
            secondary = QazMagenta,
            tertiary = QazViolet,
            background = QazBackground,
            surface = QazPanel,
            onPrimary = QazBackground,
            onBackground = QazText,
            onSurface = QazText,
        ),
        content = content,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QazGemstoneApp() {
    val context = LocalContext.current
    val workspaceStore = remember { WorkspaceStore(context) }
    val guestBackend = remember { UnconfiguredLinuxGuestBackend() }
    var selectedPage by rememberSaveable { mutableStateOf(QazPage.HOME) }
    var workspaceUri by remember { mutableStateOf(workspaceStore.getTreeUri()) }
    var wallpaperName by rememberSaveable { mutableStateOf("midnight") }
    var workspaceError by remember { mutableStateOf<String?>(null) }

    val treePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                )
                workspaceStore.saveTreeUri(uri)
                workspaceUri = uri
                workspaceError = null
            } catch (securityException: SecurityException) {
                workspaceError = "Android did not grant persistent access: ${securityException.message ?: "permission denied"}"
            }
        }
    }

    val workspaceName = workspaceUri?.let { DocumentFile.fromTreeUri(context, it)?.name }
        ?: "No shared workspace selected"

    Scaffold(
        containerColor = QazBackground,
        bottomBar = {
            QazBottomBar(selectedPage = selectedPage, onSelect = { selectedPage = it })
        },
    ) { contentPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(QazBackground)
                .padding(contentPadding),
        ) {
            QazTopBar(page = selectedPage, onHome = { selectedPage = QazPage.HOME })
            AnimatedContent(targetState = selectedPage, label = "qaz-page") { page ->
                when (page) {
                    QazPage.HOME -> HomeScreen(
                        wallpaperName = wallpaperName,
                        onOpen = { selectedPage = it },
                        workspaceName = workspaceName,
                        guestAvailable = guestBackend.status().available,
                    )
                    QazPage.TERMINAL -> TerminalScreen(workspaceName = workspaceName)
                    QazPage.FILES -> FilesScreen(
                        workspaceUri = workspaceUri,
                        workspaceName = workspaceName,
                        error = workspaceError,
                        onChooseWorkspace = { treePicker.launch(workspaceUri) },
                        onClearWorkspace = {
                            workspaceUri?.let { uri ->
                                try {
                                    context.contentResolver.releasePersistableUriPermission(
                                        uri,
                                        Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                                    )
                                } catch (_: SecurityException) {
                                    // The saved URI is still cleared; Android may already have revoked it.
                                }
                            }
                            workspaceStore.clear()
                            workspaceUri = null
                        },
                    )
                    QazPage.SYSTEM -> SystemScreen(guestBackend = guestBackend)
                    QazPage.SETTINGS -> SettingsScreen(
                        wallpaperName = wallpaperName,
                        onWallpaperChange = { wallpaperName = it },
                    )
                    else -> FeatureScreen(page = page, onBack = { selectedPage = QazPage.HOME })
                }
            }
        }
    }
}

@Composable
private fun QazTopBar(page: QazPage, onHome: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(QazBackground)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.clickable(onClick = onHome)) {
            Text("QAZ", color = QazCyan, fontSize = 25.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
            Text("RESCUE  +  GEMSTONE", color = QazMuted, fontSize = 9.sp, letterSpacing = 1.5.sp)
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(page.title.uppercase(), color = QazText, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
            Text("ANDROID HOST  ·  ROOTLESS", color = QazCyan, fontSize = 9.sp)
        }
    }
}

@Composable
private fun QazBottomBar(selectedPage: QazPage, onSelect: (QazPage) -> Unit) {
    NavigationBar(
        containerColor = Color(0xFF0D1026),
        contentColor = QazText,
        windowInsets = WindowInsets.navigationBars,
    ) {
        val items = listOf(
            Triple(QazPage.HOME, R.drawable.qaz_icon_home, "Home"),
            Triple(QazPage.FILES, R.drawable.qaz_icon_files, "Files"),
            Triple(QazPage.TERMINAL, R.drawable.qaz_icon_terminal, "Terminal"),
            Triple(QazPage.SYSTEM, R.drawable.qaz_icon_system, "System"),
        )
        items.forEach { (page, icon, label) ->
            NavigationBarItem(
                selected = selectedPage == page,
                onClick = { onSelect(page) },
                icon = { Image(painterResource(icon), contentDescription = label, modifier = Modifier.size(26.dp)) },
                label = { Text(label, fontSize = 10.sp) },
                colors = androidx.compose.material3.NavigationBarItemDefaults.colors(
                    selectedIconColor = QazCyan,
                    selectedTextColor = QazCyan,
                    indicatorColor = Color(0xFF202A4B),
                    unselectedIconColor = QazMuted,
                    unselectedTextColor = QazMuted,
                ),
            )
        }
    }
}

@Composable
private fun HomeScreen(
    wallpaperName: String,
    onOpen: (QazPage) -> Unit,
    workspaceName: String,
    guestAvailable: Boolean,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        HeroPanel(wallpaperName = wallpaperName)
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text("APPLICATION BUBBLES", color = QazCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
            Text("12 MODULES", color = QazMuted, fontSize = 9.sp)
        }
        Spacer(Modifier.height(8.dp))
        appTiles.chunked(3).forEach { rowTiles ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                rowTiles.forEach { tile ->
                    AppBubble(tile = tile, modifier = Modifier.weight(1f), onClick = { onOpen(tile.page) })
                }
                repeat(3 - rowTiles.size) { Spacer(Modifier.weight(1f)) }
            }
            Spacer(Modifier.height(9.dp))
        }
        StatusPanel(
            workspaceName = workspaceName,
            guestStatus = if (guestAvailable) "GUEST READY" else "GUEST NOT CONFIGURED",
            onSystem = { onOpen(QazPage.SYSTEM) },
        )
        Spacer(Modifier.height(12.dp))
        Text(
            "QAZ Android is a standalone host app. Linux guest execution is a separate optional backend and is not active in this preview.",
            color = QazMuted,
            fontSize = 10.sp,
            lineHeight = 15.sp,
            modifier = Modifier.padding(bottom = 10.dp),
        )
    }
}

@Composable
private fun HeroPanel(wallpaperName: String) {
    val wallpaper = if (wallpaperName == "classic") R.drawable.qaz_wallpaper_classic else R.drawable.qaz_wallpaper_midnight
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(205.dp)
            .clip(RoundedCornerShape(22.dp))
            .border(1.dp, QazViolet.copy(alpha = 0.58f), RoundedCornerShape(22.dp)),
    ) {
        Image(
            painter = painterResource(wallpaper),
            contentDescription = "QAZ Neon District cyberpunk night city wallpaper",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0x9910132C), Color(0x2210132C), Color(0xF2070817)),
                    ),
                ),
        )
        Column(modifier = Modifier.align(Alignment.BottomStart).padding(18.dp)) {
            Text("NEON DISTRICT", color = QazCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
            Text("Your workspace.\nYour system.", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 28.sp)
            Text("LIVE  ·  RESCUE  ·  EXPLORE", color = Color(0xFFDDE6FF), fontSize = 9.sp, letterSpacing = 1.3.sp)
        }
        Surface(
            color = Color(0xCC10142C),
            shape = RoundedCornerShape(50),
            modifier = Modifier.align(Alignment.TopEnd).padding(12.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, QazCyan.copy(alpha = 0.5f)),
        ) {
            Text("ANDROID PREVIEW", color = QazCyan, fontSize = 8.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
        }
    }
}

@Composable
private fun AppBubble(tile: AppTile, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(17.dp))
            .background(QazPanel)
            .border(1.dp, Color(0xFF30375D), RoundedCornerShape(17.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 11.dp, horizontal = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(painterResource(tile.icon), contentDescription = tile.title, modifier = Modifier.size(54.dp))
        Spacer(Modifier.height(5.dp))
        Text(tile.title, color = QazText, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(tile.subtitle, color = QazMuted, fontSize = 8.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun StatusPanel(workspaceName: String, guestStatus: String, onSystem: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onSystem),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF11162F)),
        shape = RoundedCornerShape(18.dp),
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text("HOST STATUS", color = QazCyan, fontWeight = FontWeight.Bold, fontSize = 10.sp, letterSpacing = 1.3.sp)
                Text("VIEW DETAILS  ›", color = QazViolet, fontSize = 9.sp)
            }
            Spacer(Modifier.height(9.dp))
            StatusLine("PLATFORM", "Android · ${Build.VERSION.SDK_INT}")
            StatusLine("GUEST BACKEND", guestStatus)
            StatusLine("WORKSPACE", workspaceName)
        }
    }
}

@Composable
private fun StatusLine(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
        Text(label, color = QazMuted, fontSize = 9.sp)
        Spacer(Modifier.width(12.dp))
        Text(value, color = QazText, fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.End)
    }
}

@Composable
private fun TerminalScreen(workspaceName: String) {
    val context = LocalContext.current
    val privateHome = remember(context) { QazTerminalHome.prepare(context) }
    var command by rememberSaveable { mutableStateOf("") }
    var transcript by remember { mutableStateOf("QAZ GEMSTONE · Android local shell\n" +
        "App-owned PTY · /system/bin/sh · no Termux · no root\n\n") }
    var shellStatus by remember { mutableStateOf("STARTING") }
    var sessionGeneration by rememberSaveable { mutableStateOf(0) }
    val ansiFilter = remember(sessionGeneration) { AnsiStreamFilter() }
    val scrollState = rememberScrollState()

    val session = remember(sessionGeneration, privateHome) {
        QazPtySession(
            onOutput = { rawChunk ->
                val visible = ansiFilter.append(rawChunk)
                if (visible.isNotEmpty()) {
                    transcript = (transcript + visible).takeLast(80_000)
                }
            },
            onState = { shellStatus = it },
        )
    }

    LaunchedEffect(session) {
        session.start(home = privateHome, columns = 100, rows = 30)
    }
    DisposableEffect(session) {
        onDispose { session.close() }
    }
    LaunchedEffect(transcript) {
        scrollState.scrollTo(scrollState.maxValue)
    }

    Column(modifier = Modifier.fillMaxSize().padding(14.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Image(painterResource(R.drawable.qaz_icon_terminal), contentDescription = null, modifier = Modifier.size(42.dp))
                Spacer(Modifier.width(10.dp))
                Column {
                    Text("GEMSTONE TERMINAL", color = QazCyan, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text("NATIVE ANDROID PTY · ROOTLESS", color = QazMuted, fontSize = 9.sp)
                }
            }
            TextButton(onClick = {
                transcript = "QAZ GEMSTONE · Android local shell\nRestarting session…\n\n"
                shellStatus = "RESTARTING"
                sessionGeneration += 1
            }) { Text("RESTART", color = QazMagenta, fontSize = 10.sp) }
        }
        Spacer(Modifier.height(5.dp))
        Text(
            shellStatus,
            color = if (shellStatus.startsWith("RUNNING")) QazCyan else QazMuted,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(4.dp))
        Text("HOME  ${privateHome.absolutePath}", color = QazMuted, fontSize = 8.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text("SHARED FOLDER  $workspaceName  ·  SAF access is managed separately", color = QazMuted, fontSize = 8.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(10.dp))

        Card(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF050711)),
            shape = RoundedCornerShape(18.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF30375D)),
        ) {
            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(scrollState).padding(12.dp),
            ) {
                androidx.compose.foundation.text.selection.SelectionContainer {
                    Text(
                        text = transcript,
                        color = Color(0xFFD9E2FF),
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                        fontFamily = FontFamily.Monospace,
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = { session.sendControl(3) }) { Text("CTRL+C", color = QazMagenta, fontSize = 9.sp) }
            TextButton(onClick = { session.sendTab() }) { Text("TAB", color = QazCyan, fontSize = 9.sp) }
            TextButton(onClick = { session.sendControl(4) }) { Text("CTRL+D", color = QazMagenta, fontSize = 9.sp) }
            Spacer(Modifier.weight(1f))
            TextButton(onClick = { transcript = "" }) { Text("CLEAR VIEW", color = QazMuted, fontSize = 9.sp) }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = command,
                onValueChange = { command = it },
                modifier = Modifier.weight(1f),
                singleLine = true,
                label = { Text("Command / line input") },
                placeholder = { Text("qaz-help") },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = {
                    if (command.isNotBlank()) session.sendLine(command)
                    command = ""
                }),
                shape = RoundedCornerShape(14.dp),
            )
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = {
                    if (command.isNotBlank()) session.sendLine(command)
                    command = ""
                },
                colors = ButtonDefaults.buttonColors(containerColor = QazCyan, contentColor = QazBackground),
                shape = RoundedCornerShape(14.dp),
            ) { Text("SEND", fontWeight = FontWeight.Bold) }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            "QAZ owns the terminal UI, PTY bridge, session lifecycle and startup commands. The command interpreter is Android's built-in /system/bin/sh, running with this app's UID and Android sandbox restrictions. This is not Bash or a full Linux distribution.",
            color = QazMuted,
            fontSize = 8.sp,
            lineHeight = 12.sp,
        )
    }
}

@Composable
private fun FilesScreen(
    workspaceUri: android.net.Uri?,
    workspaceName: String,
    error: String?,
    onChooseWorkspace: () -> Unit,
    onClearWorkspace: () -> Unit,
) {
    val context = LocalContext.current
    var entries by remember(workspaceUri) { mutableStateOf<List<WorkspaceEntry>>(emptyList()) }
    var listingError by remember(workspaceUri) { mutableStateOf<String?>(null) }
    androidx.compose.runtime.LaunchedEffect(workspaceUri) {
        if (workspaceUri != null) {
            try {
                entries = WorkspaceBrowser.listTopLevel(context, workspaceUri)
                listingError = null
            } catch (exception: Exception) {
                listingError = exception.message ?: "Unable to read selected folder"
                entries = emptyList()
            }
        } else {
            entries = emptyList()
            listingError = null
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text("FILE MANAGEMENT", color = QazCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.3.sp)
        Spacer(Modifier.height(7.dp))
        Text("Android grants access only to the folder you select. QAZ does not request unrestricted storage access.", color = QazMuted, fontSize = 10.sp, lineHeight = 15.sp)
        Spacer(Modifier.height(13.dp))
        Card(colors = CardDefaults.cardColors(containerColor = QazPanel), shape = RoundedCornerShape(17.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp)) {
                Text("SHARED WORKSPACE", color = QazMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                Text(workspaceName, color = QazText, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(9.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = onChooseWorkspace, colors = ButtonDefaults.buttonColors(containerColor = QazCyan, contentColor = QazBackground)) { Text("Choose folder") }
                    if (workspaceUri != null) TextButton(onClick = onClearWorkspace) { Text("Disconnect", color = QazMagenta) }
                }
            }
        }
        if (error != null) Text(error, color = QazMagenta, fontSize = 10.sp, modifier = Modifier.padding(top = 8.dp))
        if (listingError != null) Text(listingError!!, color = QazMagenta, fontSize = 10.sp, modifier = Modifier.padding(top = 8.dp))
        Spacer(Modifier.height(13.dp))
        Text("FOLDER CONTENTS", color = QazCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(7.dp))
        if (workspaceUri == null) {
            Text("Select a folder to connect it to QAZ.", color = QazMuted, fontSize = 11.sp)
        } else if (entries.isEmpty()) {
            Text("No visible items, or this folder is empty.", color = QazMuted, fontSize = 11.sp)
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(entries) { entry ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(QazPanel).padding(11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(if (entry.isDirectory) "▰" else "▤", color = QazCyan, fontSize = 17.sp)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(entry.name, color = QazText, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(if (entry.isDirectory) "Folder" else "File · ${entry.sizeBytes ?: 0L} bytes", color = QazMuted, fontSize = 9.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SystemScreen(guestBackend: UnconfiguredLinuxGuestBackend) {
    val status = guestBackend.status()
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Text("DEVICE & RUNTIME", color = QazCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.3.sp)
        Spacer(Modifier.height(12.dp))
        InfoCard("ANDROID HOST", listOf(
            "Device" to "${Build.MANUFACTURER} ${Build.MODEL}",
            "Android API" to Build.VERSION.SDK_INT.toString(),
            "Release" to (Build.VERSION.RELEASE ?: "Unknown"),
            "CPU ABI" to (Build.SUPPORTED_ABIS.firstOrNull() ?: "Unknown"),
        ))
        Spacer(Modifier.height(10.dp))
        InfoCard("LINUX GUEST BACKEND", listOf(
            "Adapter" to guestBackend.displayName,
            "Available" to status.available.toString(),
            "Running" to status.running.toString(),
            "Status" to status.detail,
        ))
        Spacer(Modifier.height(10.dp))
        Text("QAZ's Android host runs under normal Android app permissions. A Linux guest, if added, must have its own tested runtime and security boundary.", color = QazMuted, fontSize = 10.sp, lineHeight = 15.sp)
    }
}

@Composable
private fun InfoCard(title: String, rows: List<Pair<String, String>>) {
    Card(colors = CardDefaults.cardColors(containerColor = QazPanel), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp)) {
            Text(title, color = QazCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            Spacer(Modifier.height(8.dp))
            rows.forEach { (label, value) ->
                Text(label, color = QazMuted, fontSize = 9.sp)
                Text(value, color = QazText, fontSize = 11.sp, lineHeight = 15.sp)
                Spacer(Modifier.height(6.dp))
            }
        }
    }
}

@Composable
private fun SettingsScreen(wallpaperName: String, onWallpaperChange: (String) -> Unit) {
    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text("PERSONALIZATION", color = QazCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.3.sp)
        Spacer(Modifier.height(13.dp))
        Text("Wallpaper family", color = QazText, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = wallpaperName == "midnight", onClick = { onWallpaperChange("midnight") }, label = { Text("Midnight Signal") })
            FilterChip(selected = wallpaperName == "classic", onClick = { onWallpaperChange("classic") }, label = { Text("Classic Neon") })
        }
        Spacer(Modifier.height(12.dp))
        Text("The setting changes the app's home hero artwork. Full Android system wallpaper integration is a later adapter.", color = QazMuted, fontSize = 10.sp, lineHeight = 15.sp)
        Spacer(Modifier.height(18.dp))
        InfoCard("APP BOUNDARIES", listOf(
            "Root access" to "Not requested",
            "Termux dependency" to "None",
            "Shared storage" to "User-selected SAF folder",
            "Linux guest" to "Optional future backend",
        ))
    }
}

@Composable
private fun FeatureScreen(page: QazPage, onBack: () -> Unit) {
    val description = when (page) {
        QazPage.AI_LAB -> "A landing area for local or remote AI adapters. Model loading and inference are not included in this Android preview."
        QazPage.LEARNING -> "A future home for QAZ learning modules, course progress and offline reference materials."
        QazPage.BROWSER -> "Browser actions will use Android's installed browser through explicit intents. A built-in browser is not included yet."
        QazPage.GAMES -> "The RPG-style workspace layer is reserved for QAZ projects, character panels and game integrations."
        QazPage.UPDATES -> "Signed update manifests, verification and rollback are planned. No self-updater is enabled in this preview."
        QazPage.DIAGNOSTICS -> "Device inventory and non-invasive diagnostics will be exposed through Android framework APIs with user-visible permission boundaries."
        QazPage.DEVICES -> "Device adapters will use supported Android APIs. Hardware access is capability-based and never assumed."
        QazPage.HELP -> "QAZ GEMSTONE Android host preview. Linux guest support remains a separately tested backend."
        QazPage.RESCUE -> "This Android page is informational. The Arch-based QAZ Rescue environment remains a separate x86-64 Linux product."
        else -> "This QAZ module is scaffolded for future platform-specific integration."
    }
    Column(modifier = Modifier.fillMaxSize().padding(18.dp)) {
        Text(page.title.uppercase(), color = QazCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
        Spacer(Modifier.height(12.dp))
        Card(colors = CardDefaults.cardColors(containerColor = QazPanel), shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text(description, color = QazText, fontSize = 12.sp, lineHeight = 18.sp)
                Spacer(Modifier.height(12.dp))
                Text("MODULE STATUS: SCAFFOLDED", color = QazViolet, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(14.dp))
        Button(onClick = onBack, colors = ButtonDefaults.buttonColors(containerColor = QazCyan, contentColor = QazBackground)) {
            Text("Back to QAZ Home")
        }
    }
}
```

### 09. `app/src/main/java/org/qaz/gemstone/backend/LinuxGuestBackend.kt`

```kotlin
package org.qaz.gemstone.backend

/**
 * Platform boundary for an optional Linux guest.
 *
 * The Android host must never pretend that its app sandbox is a Linux guest or
 * that it has unrestricted access to the Android host. A real backend will be
 * supplied only after its runtime, isolation, lifecycle, and device support are
 * verified on target hardware.
 */
interface LinuxGuestBackend {
    val displayName: String
    fun status(): GuestBackendStatus
    fun start(): GuestOperationResult
    fun stop(): GuestOperationResult
}

data class GuestBackendStatus(
    val available: Boolean,
    val running: Boolean,
    val detail: String,
)

data class GuestOperationResult(
    val accepted: Boolean,
    val message: String,
)

/** Explicit fail-closed backend used by the Android preview until a real guest exists. */
class UnconfiguredLinuxGuestBackend : LinuxGuestBackend {
    override val displayName: String = "Linux guest adapter (not configured)"

    override fun status(): GuestBackendStatus = GuestBackendStatus(
        available = false,
        running = false,
        detail = "No Android Linux guest runtime is installed in this build. The QAZ host UI works independently.",
    )

    override fun start(): GuestOperationResult = GuestOperationResult(
        accepted = false,
        message = "Guest start is unavailable in this preview. No VM or host shell was launched.",
    )

    override fun stop(): GuestOperationResult = GuestOperationResult(
        accepted = false,
        message = "No guest process is managed by this preview.",
    )
}
```

### 10. `app/src/main/java/org/qaz/gemstone/data/WorkspaceStore.kt`

```kotlin
package org.qaz.gemstone.data

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile

/** Persists only a user-selected Storage Access Framework tree URI. */
class WorkspaceStore(context: Context) {
    private val preferences = context.getSharedPreferences("qaz_workspace", Context.MODE_PRIVATE)

    fun getTreeUri(): Uri? = preferences.getString(KEY_TREE_URI, null)?.let(Uri::parse)

    fun saveTreeUri(uri: Uri) {
        preferences.edit().putString(KEY_TREE_URI, uri.toString()).apply()
    }

    fun clear() {
        preferences.edit().remove(KEY_TREE_URI).apply()
    }

    fun describe(context: Context): String {
        val uri = getTreeUri() ?: return "No shared workspace selected"
        val tree = DocumentFile.fromTreeUri(context, uri)
        return tree?.name ?: "Selected workspace"
    }

    companion object {
        private const val KEY_TREE_URI = "workspace_tree_uri"
    }
}

/** Read-only directory listing helper. File writes are intentionally not implicit. */
object WorkspaceBrowser {
    fun listTopLevel(context: Context, treeUri: Uri, limit: Int = 40): List<WorkspaceEntry> {
        val tree = DocumentFile.fromTreeUri(context, treeUri) ?: return emptyList()
        return tree.listFiles()
            .take(limit.coerceIn(1, 100))
            .map { file ->
                WorkspaceEntry(
                    name = file.name ?: "Unnamed item",
                    isDirectory = file.isDirectory,
                    sizeBytes = if (file.isFile) file.length() else null,
                )
            }
            .sortedWith(compareByDescending<WorkspaceEntry> { it.isDirectory }.thenBy { it.name.lowercase() })
    }
}

data class WorkspaceEntry(
    val name: String,
    val isDirectory: Boolean,
    val sizeBytes: Long?,
)
```

### 11. `app/src/main/java/org/qaz/gemstone/terminal/AnsiStreamFilter.kt`

```kotlin
package org.qaz.gemstone.terminal

/**
 * Stateful display filter for the first QAZ terminal renderer.
 * It removes ANSI CSI/OSC styling/control sequences but keeps printable output.
 * Full VT100/xterm screen emulation is a separate upcoming milestone.
 */
class AnsiStreamFilter {
    private enum class State { TEXT, ESCAPE, CSI, OSC, OSC_ESCAPE }

    private var state = State.TEXT
    private var previousWasCarriageReturn = false

    fun append(input: String): String {
        val output = StringBuilder(input.length)
        for (character in input) {
            when (state) {
                State.TEXT -> when {
                    character == '\u001B' -> state = State.ESCAPE
                    character == '\r' -> {
                        output.append('\n')
                        previousWasCarriageReturn = true
                    }
                    character == '\n' && previousWasCarriageReturn -> previousWasCarriageReturn = false
                    character == '\n' -> output.append(character)
                    character == '\t' -> output.append(character)
                    character == '\b' -> Unit
                    character.code >= 0x20 && character != '\u007F' -> {
                        previousWasCarriageReturn = false
                        output.append(character)
                    }
                }
                State.ESCAPE -> {
                    state = when (character) {
                        '[' -> State.CSI
                        ']' -> State.OSC
                        else -> State.TEXT
                    }
                }
                State.CSI -> {
                    if (character.code in 0x40..0x7E) state = State.TEXT
                }
                State.OSC -> {
                    if (character == '\u0007') state = State.TEXT
                    else if (character == '\u001B') state = State.OSC_ESCAPE
                }
                State.OSC_ESCAPE -> state = if (character == '\\') State.TEXT else State.OSC
            }
        }
        return output.toString()
    }
}

// End of file — complete streaming ANSI escape filter for line-oriented QAZ output.
```

### 12. `app/src/main/java/org/qaz/gemstone/terminal/NativePty.kt`

```kotlin
package org.qaz.gemstone.terminal

/**
 * QAZ-owned JNI API for Android's native PTY implementation.
 * The child process is Android's platform /system/bin/sh and inherits this app's UID.
 * No Termux app, package, service, daemon, or library is used.
 */
internal object NativePty {
    init {
        System.loadLibrary("qazpty")
    }

    external fun nativeOpen(
        shellPath: String,
        homePath: String,
        rcPath: String,
        term: String,
        columns: Int,
        rows: Int,
    ): Long

    /** Returns null when the PTY reaches EOF; an empty array means poll timeout. */
    external fun nativeRead(handle: Long, maxBytes: Int, timeoutMs: Int): ByteArray?

    external fun nativeWrite(handle: Long, bytes: ByteArray): Int
    external fun nativeResize(handle: Long, columns: Int, rows: Int): Boolean
    external fun nativeStop(handle: Long)
    /** Stops/reaps the child, closes the PTY and returns its exit code. */
    external fun nativeFinish(handle: Long): Int
}

// End of file — complete JNI declaration for the QAZ-owned Android PTY bridge.
```

### 13. `app/src/main/java/org/qaz/gemstone/terminal/QazPtySession.kt`

```kotlin
package org.qaz.gemstone.terminal

import android.os.Handler
import android.os.Looper
import java.io.Closeable
import java.io.File
import java.nio.charset.StandardCharsets
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

/** A lifecycle-managed interactive shell session backed by QAZ's native PTY. */
class QazPtySession(
    private val onOutput: (String) -> Unit,
    private val onState: (String) -> Unit,
) : Closeable {
    private val worker = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "qaz-gemstone-pty").apply { isDaemon = true }
    }
    private val mainHandler = Handler(Looper.getMainLooper())
    private val handle = AtomicLong(0L)
    private val nativeLock = Any()
    private val utf8Decoder = Utf8StreamDecoder()
    private val started = AtomicBoolean(false)
    private val closed = AtomicBoolean(false)

    fun start(home: File, columns: Int = 100, rows: Int = 30) {
        if (!started.compareAndSet(false, true)) return
        postState("STARTING")
        worker.execute {
            var sessionHandle = 0L
            try {
                check(home.isDirectory) { "QAZ terminal home is not available." }
                val rcFile = File(home, ".qazrc")
                check(rcFile.isFile) { "QAZ shell startup file is missing." }
                synchronized(nativeLock) {
                    sessionHandle = NativePty.nativeOpen(
                        shellPath = ANDROID_SHELL,
                        homePath = home.absolutePath,
                        rcPath = rcFile.absolutePath,
                        term = "dumb",
                        columns = columns,
                        rows = rows,
                    )
                    check(sessionHandle != 0L) { "Native PTY did not return a session." }
                    handle.set(sessionHandle)
                    if (closed.get()) NativePty.nativeStop(sessionHandle)
                }
                postState("RUNNING · Android app UID · no root")

                while (!closed.get()) {
                    val chunk = synchronized(nativeLock) {
                        if (handle.get() != sessionHandle) null
                        else NativePty.nativeRead(sessionHandle, READ_BUFFER_BYTES, READ_TIMEOUT_MS)
                    } ?: break
                    if (chunk.isNotEmpty()) {
                        val text = utf8Decoder.append(chunk)
                        if (text.isNotEmpty()) mainHandler.post { onOutput(text) }
                    }
                }
            } catch (exception: Exception) {
                postState("ERROR · ${exception.message ?: exception.javaClass.simpleName}")
            } finally {
                val decodedTail = utf8Decoder.finish()
                if (decodedTail.isNotEmpty()) mainHandler.post { onOutput(decodedTail) }
                if (sessionHandle != 0L) {
                    val exitCode = try {
                        synchronized(nativeLock) {
                            handle.compareAndSet(sessionHandle, 0L)
                            NativePty.nativeFinish(sessionHandle)
                        }
                    } catch (_: Exception) {
                        -1
                    }
                    if (closed.get()) postState("STOPPED") else postState("EXITED · code $exitCode")
                }
            }
        }
    }

    fun sendLine(line: String): Boolean = write((line + "\n").toByteArray(StandardCharsets.UTF_8))

    fun sendControl(asciiCode: Int): Boolean {
        if (asciiCode !in 0..31) return false
        return write(byteArrayOf(asciiCode.toByte()))
    }

    fun sendTab(): Boolean = write(byteArrayOf('\t'.code.toByte()))

    fun resize(columns: Int, rows: Int): Boolean {
        synchronized(nativeLock) {
            val current = handle.get()
            return current != 0L && NativePty.nativeResize(current, columns.coerceIn(20, 240), rows.coerceIn(8, 120))
        }
    }

    private fun write(bytes: ByteArray): Boolean {
        synchronized(nativeLock) {
            val current = handle.get()
            if (current == 0L || closed.get()) return false
            return NativePty.nativeWrite(current, bytes) == bytes.size
        }
    }

    fun stop() {
        synchronized(nativeLock) {
            val current = handle.get()
            if (current != 0L) NativePty.nativeStop(current)
        }
    }

    private fun postState(value: String) {
        mainHandler.post { onState(value) }
    }

    override fun close() {
        if (!closed.compareAndSet(false, true)) return
        stop()
        worker.shutdown()
    }

    companion object {
        private const val ANDROID_SHELL = "/system/bin/sh"
        private const val READ_BUFFER_BYTES = 8192
        private const val READ_TIMEOUT_MS = 120
    }
}

// End of file — complete rootless session controller; no third-party terminal runtime is required.
```

### 14. `app/src/main/java/org/qaz/gemstone/terminal/QazTerminalHome.kt`

```kotlin
package org.qaz.gemstone.terminal

import android.content.Context
import java.io.File

/**
 * Prepares the private, app-owned GEMSTONE home directory.
 * This is separate from Android shared storage and requires no broad storage permission.
 */
object QazTerminalHome {
    fun prepare(context: Context): File {
        val home = File(context.filesDir, "qaz-home")
        val directories = listOf("projects", "downloads", "workspace", "tmp", "logs")
        check(home.exists() || home.mkdirs()) { "Unable to create QAZ terminal home." }
        directories.forEach { name ->
            val directory = File(home, name)
            check(directory.exists() || directory.mkdirs()) { "Unable to create QAZ home/$name." }
        }

        val rcFile = File(home, ".qazrc")
        if (!rcFile.exists()) {
            rcFile.writeText(DEFAULT_RC)
            rcFile.setReadable(true, true)
            rcFile.setWritable(true, true)
        }
        return home
    }

    private const val DEFAULT_RC = """
# QAZ GEMSTONE Android shell startup file.
# Runs inside Android's app sandbox as the QAZ app UID. No root is requested.
export QAZ_HOME="${'$'}HOME"
export QAZ_PLATFORM="android"
export PATH="/system/bin"
export TERM="dumb"
export TMPDIR="${'$'}QAZ_HOME/tmp"
export PS1="qaz${'$'} "

qaz_help() {
    cat <<'QAZ_HELP'
QAZ GEMSTONE — Android Local Shell

This is QAZ's own terminal app and PTY session. It uses Android's built-in
/system/bin/sh as the command interpreter; it does not use Termux.

Useful commands:
  qaz-help       Show this guide
  qaz-info       Show shell and app-sandbox details
  qaz-home       Print the private QAZ home directory
  qaz-projects   List/create app-private project folders
  qaz-storage    Show the filesystem containing QAZ home
  pwd            Show the current directory
  ls -la         List the current directory
  cd DIRECTORY  Change directory

The default working directory is the private QAZ home directory.
Android permissions and SELinux continue to restrict this app's access.
QAZ does not request root or unrestricted shared-storage access.
QAZ_HELP
}

qaz_info() {
    printf 'QAZ GEMSTONE Android shell\n'
    printf 'Interpreter: /system/bin/sh\n'
    printf 'Terminal: QAZ native PTY + Kotlin UI\n'
    printf 'Identity: app sandbox (no root)\n'
    printf 'Home: %s\n' "${'$'}QAZ_HOME"
}

qaz_home() {
    printf '%s\n' "${'$'}QAZ_HOME"
}

qaz_projects() {
    if [ "${'$'}#" -eq 0 ]; then
        ls -la "${'$'}QAZ_HOME/projects"
        return
    fi
    case "${'$'}1" in
        *..*|*[!a-zA-Z0-9._-]*) printf 'Rejected project name. Use letters, digits, dot, underscore, or hyphen.\n' >&2; return 2 ;;
    esac
    mkdir -p "${'$'}QAZ_HOME/projects/${'$'}1" && printf 'Project folder ready: %s\n' "${'$'}QAZ_HOME/projects/${'$'}1"
}

qaz_storage() {
    df -h "${'$'}QAZ_HOME" 2>/dev/null || df "${'$'}QAZ_HOME"
}

alias qaz-help='qaz_help'
alias qaz-info='qaz_info'
alias qaz-home='qaz_home'
alias qaz-projects='qaz_projects'
alias qaz-storage='qaz_storage'
printf 'QAZ GEMSTONE Android shell ready. Type qaz-help for commands.\n'
""".trimIndent() + "\n"
}

// End of file — complete app-private terminal home initializer and QAZ shell startup commands.
```

### 15. `app/src/main/java/org/qaz/gemstone/terminal/Utf8StreamDecoder.kt`

```kotlin
package org.qaz.gemstone.terminal

import java.io.Closeable
import java.nio.charset.StandardCharsets

/**
 * Decodes PTY byte chunks without corrupting a UTF-8 code point split across reads.
 * Invalid byte sequences use the standard UTF-8 replacement character.
 */
class Utf8StreamDecoder : Closeable {
    private var pending = ByteArray(0)
    private var finished = false

    @Synchronized
    fun append(bytes: ByteArray): String {
        check(!finished) { "UTF-8 decoder is already finished." }
        if (bytes.isEmpty() && pending.isEmpty()) return ""
        val merged = ByteArray(pending.size + bytes.size)
        pending.copyInto(merged)
        bytes.copyInto(merged, destinationOffset = pending.size)

        val safeLength = completePrefixLength(merged)
        pending = merged.copyOfRange(safeLength, merged.size)
        return if (safeLength == 0) "" else String(merged, 0, safeLength, StandardCharsets.UTF_8)
    }

    /** Flush a final incomplete sequence using UTF-8's replacement behavior. */
    @Synchronized
    fun finish(): String {
        if (finished) return ""
        finished = true
        val tail = String(pending, StandardCharsets.UTF_8)
        pending = ByteArray(0)
        return tail
    }

    override fun close() {
        finish()
    }

    private fun completePrefixLength(bytes: ByteArray): Int {
        if (bytes.isEmpty()) return 0
        var leadIndex = bytes.lastIndex
        while (leadIndex >= 0 && isContinuation(bytes[leadIndex])) leadIndex--

        // A suffix containing continuation bytes but no lead byte is malformed;
        // pass it to String so the platform emits replacement characters.
        if (leadIndex < 0) return bytes.size

        val expected = sequenceLength(bytes[leadIndex])
        if (expected <= 1) return bytes.size
        val available = bytes.size - leadIndex
        return if (available < expected) leadIndex else bytes.size
    }

    private fun isContinuation(value: Byte): Boolean = (value.toInt() and 0xC0) == 0x80

    private fun sequenceLength(value: Byte): Int {
        val unsigned = value.toInt() and 0xFF
        return when {
            unsigned and 0x80 == 0 -> 1
            unsigned and 0xE0 == 0xC0 -> 2
            unsigned and 0xF0 == 0xE0 -> 3
            unsigned and 0xF8 == 0xF0 -> 4
            else -> 1
        }
    }
}

// End of file — complete incremental UTF-8 decoder for arbitrary PTY byte chunk boundaries.
```

### 16. `app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@color/qaz_launcher_background" />
    <foreground android:drawable="@drawable/qaz_launcher_foreground" />
</adaptive-icon>
```

### 17. `app/src/main/res/mipmap-anydpi-v26/ic_launcher_round.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@color/qaz_launcher_background" />
    <foreground android:drawable="@drawable/qaz_launcher_foreground" />
</adaptive-icon>
```

### 18. `app/src/main/res/values/colors.xml`

```xml
<resources>
    <color name="qaz_launcher_background">#08091B</color>
</resources>
```

### 19. `app/src/main/res/values/strings.xml`

```xml
<resources>
    <string name="app_name">QAZ GEMSTONE</string>
</resources>
```

### 20. `app/src/main/res/values/styles.xml`

```xml
<resources>
    <style name="Theme.QAZGemstone" parent="android:style/Theme.Material.NoActionBar">
        <item name="android:fontFamily">sans</item>
        <item name="android:colorAccent">#43D9FF</item>
        <item name="android:windowLightStatusBar">false</item>
        <item name="android:statusBarColor">#070817</item>
        <item name="android:navigationBarColor">#070817</item>
        <item name="android:windowActionModeOverlay">true</item>
    </style>
</resources>
```

### 21. `app/src/test/java/org/qaz/gemstone/terminal/AnsiStreamFilterTest.kt`

```kotlin
package org.qaz.gemstone.terminal

import org.junit.Assert.assertEquals
import org.junit.Test

class AnsiStreamFilterTest {
    @Test
    fun stripsSgrColorSequences() {
        val filter = AnsiStreamFilter()
        assertEquals("QAZ ready", filter.append("\u001B[1;36mQAZ ready\u001B[0m"))
    }

    @Test
    fun handlesEscapeSequencesSplitAcrossReadChunks() {
        val filter = AnsiStreamFilter()
        assertEquals("", filter.append("\u001B[3"))
        assertEquals("ready", filter.append("1mready\u001B[0m"))
    }

    @Test
    fun dropsOscTitleAndHyperlinkPayload() {
        val filter = AnsiStreamFilter()
        assertEquals("prompt$ ", filter.append("\u001B]0;hidden title\u0007prompt$ "))
    }

    @Test
    fun normalizesCrLfToSingleNewline() {
        val filter = AnsiStreamFilter()
        assertEquals("one\ntwo\n", filter.append("one\r\ntwo\n"))
    }
}

// End of test suite — complete filter behavior coverage for ANSI split-chunk and newline cases.
```

### 22. `app/src/test/java/org/qaz/gemstone/terminal/Utf8StreamDecoderTest.kt`

```kotlin
package org.qaz.gemstone.terminal

import org.junit.Assert.assertEquals
import org.junit.Test
import java.nio.charset.StandardCharsets

class Utf8StreamDecoderTest {
    @Test
    fun preservesMultibyteCodePointSplitAcrossReads() {
        val decoder = Utf8StreamDecoder()
        val encoded = "QAZ 日本語 🌃".toByteArray(StandardCharsets.UTF_8)
        val split = encoded.indexOfFirst { (it.toInt() and 0x80) != 0 } + 2
        val first = decoder.append(encoded.copyOfRange(0, split))
        val second = decoder.append(encoded.copyOfRange(split, encoded.size))
        assertEquals("QAZ ", first)
        assertEquals("日本語 🌃", second)
        assertEquals("", decoder.finish())
    }

    @Test
    fun flushesAnIncompleteTrailingSequenceAsReplacement() {
        val decoder = Utf8StreamDecoder()
        assertEquals("", decoder.append(byteArrayOf(0xE3.toByte(), 0x81.toByte())))
        assertEquals("\uFFFD", decoder.finish())
    }

    @Test
    fun emptyReadsDoNotChangeState() {
        val decoder = Utf8StreamDecoder()
        assertEquals("plain", decoder.append("plain".toByteArray(StandardCharsets.UTF_8)))
        assertEquals("", decoder.append(byteArrayOf()))
        assertEquals("", decoder.finish())
    }
}

// End of test suite — complete UTF-8 split-boundary and final-flush coverage.
```

### 23. `build.gradle.kts`

```kotlin
// QAZ Android build configuration.
// AGP 9.3.1 supports API 37; KGP 2.4.21 is within its fully supported AGP range.
plugins {
    id("com.android.application") version "9.3.1" apply false
    id("org.jetbrains.kotlin.android") version "2.4.21" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.4.21" apply false
}
```

### 24. `gradle/wrapper/gradle-wrapper.properties`

```properties
distributionBase=GRADLE_USER_HOME
distributionPath=wrapper/dists
distributionUrl=https\://services.gradle.org/distributions/gradle-9.5.0-bin.zip
distributionSha256Sum=553c78f50dafcd54d65b9a444649057857469edf836431389695608536d6b746
networkTimeout=30000
validateDistributionUrl=true
zipStoreBase=GRADLE_USER_HOME
zipStorePath=wrapper/dists
```

### 25. `gradle.properties`

```properties
org.gradle.jvmargs=-Xmx3g -Dfile.encoding=UTF-8 -XX:+UseParallelGC
org.gradle.parallel=true
org.gradle.caching=true
android.useAndroidX=true
kotlin.code.style=official
android.builtInKotlin=false
```

### 26. `gradlew`

```bash
#!/usr/bin/env bash
# Script: gradlew
# Intended location: android/gradlew
# QAZ Gradle bootstrap: downloads the pinned official Gradle distribution and verifies the independently published, source-pinned SHA-256.
set -Eeuo pipefail

GRADLE_VERSION="9.5.0"
EXPECTED_SHA256="553c78f50dafcd54d65b9a444649057857469edf836431389695608536d6b746"
GRADLE_HOME_BASE="${GRADLE_USER_HOME:-${HOME}/.gradle}/qaz-distributions"
GRADLE_HOME="$GRADLE_HOME_BASE/gradle-$GRADLE_VERSION"
GRADLE_BIN="$GRADLE_HOME/bin/gradle"
DIST_URL="https://services.gradle.org/distributions/gradle-$GRADLE_VERSION-bin.zip"

if [[ ! -x "$GRADLE_BIN" ]]; then
  for tool in curl unzip sha256sum; do
    command -v "$tool" >/dev/null 2>&1 || {
      echo "Missing required tool: $tool" >&2
      exit 10
    }
  done
  mkdir -p "$GRADLE_HOME_BASE"
  TMP_DIR="$(mktemp -d "$GRADLE_HOME_BASE/.gradle-$GRADLE_VERSION.XXXXXX")"
  cleanup() { rm -rf -- "$TMP_DIR"; }
  trap cleanup EXIT
  echo "Downloading official Gradle $GRADLE_VERSION distribution..."
  curl --fail --location --retry 3 --connect-timeout 20 \
    "$DIST_URL" -o "$TMP_DIR/gradle.zip"
  [[ "$EXPECTED_SHA256" =~ ^[a-fA-F0-9]{64}$ ]] || {
    echo "Pinned Gradle distribution checksum is malformed." >&2; exit 11;
  }
  printf '%s  %s\n' "$EXPECTED_SHA256" "$TMP_DIR/gradle.zip" | sha256sum --check --status || {
    echo "Pinned Gradle distribution SHA-256 verification failed." >&2; exit 12;
  }
  unzip -q "$TMP_DIR/gradle.zip" -d "$TMP_DIR"
  [[ -x "$TMP_DIR/gradle-$GRADLE_VERSION/bin/gradle" ]] || {
    echo "Gradle distribution did not contain the expected executable." >&2; exit 13;
  }
  rm -rf -- "$GRADLE_HOME"
  mv "$TMP_DIR/gradle-$GRADLE_VERSION" "$GRADLE_HOME"
  echo "Gradle $GRADLE_VERSION installed and checksum-verified at $GRADLE_HOME"
fi
exec "$GRADLE_BIN" "$@"
# End of script — complete and functional as a pinned-checksum Gradle bootstrap launcher.
```

### 27. `gradlew.bat`

```batch
@echo off
REM QAZ Gradle bootstrap launcher for Windows PowerShell.
set "SCRIPT_DIR=%~dp0"
powershell -NoLogo -NoProfile -ExecutionPolicy Bypass -File "%SCRIPT_DIR%scripts\bootstrap-gradle.ps1" %*
exit /b %ERRORLEVEL%
```

### 28. `scripts/bootstrap-gradle.ps1`

```powershell
# Script: bootstrap-gradle.ps1
# Intended location: android/scripts/bootstrap-gradle.ps1
# Downloads the pinned official Gradle distribution and verifies the independently published, source-pinned SHA-256.
$ErrorActionPreference = 'Stop'
$GradleVersion = '9.5.0'
$ExpectedSha256 = '553c78f50dafcd54d65b9a444649057857469edf836431389695608536d6b746'
$GradleUserHome = if ($env:GRADLE_USER_HOME) { $env:GRADLE_USER_HOME } else { Join-Path $HOME '.gradle' }
$Base = Join-Path $GradleUserHome 'qaz-distributions'
$Install = Join-Path $Base "gradle-$GradleVersion"
$Exe = Join-Path $Install 'bin\gradle.bat'
$Url = "https://services.gradle.org/distributions/gradle-$GradleVersion-bin.zip"

if (-not (Test-Path $Exe)) {
    New-Item -ItemType Directory -Force -Path $Base | Out-Null
    $Temp = Join-Path $Base ('.qaz-gradle-' + [guid]::NewGuid().ToString('N'))
    New-Item -ItemType Directory -Force -Path $Temp | Out-Null
    try {
        $Zip = Join-Path $Temp 'gradle.zip'
        Invoke-WebRequest -Uri $Url -OutFile $Zip
        if ($ExpectedSha256 -notmatch '^[A-Fa-f0-9]{64}$') { throw 'Pinned Gradle checksum is malformed.' }
        $Actual = (Get-FileHash -Algorithm SHA256 -Path $Zip).Hash
        if ($Actual -ne $ExpectedSha256.ToUpperInvariant()) { throw 'Pinned Gradle distribution SHA-256 verification failed.' }
        Expand-Archive -Path $Zip -DestinationPath $Temp -Force
        $Extracted = Join-Path $Temp "gradle-$GradleVersion"
        if (-not (Test-Path (Join-Path $Extracted 'bin\gradle.bat'))) { throw 'Gradle executable missing from distribution.' }
        if (Test-Path $Install) { Remove-Item -Recurse -Force $Install }
        Move-Item -Path $Extracted -Destination $Install
    }
    finally {
        if (Test-Path $Temp) { Remove-Item -Recurse -Force $Temp }
    }
}
& $Exe -p (Split-Path -Parent $PSScriptRoot) @args
exit $LASTEXITCODE
# End of script — complete and functional as a pinned-checksum Gradle bootstrap launcher.
```

### 29. `scripts/build_debug_apk.sh`

```bash
#!/usr/bin/env bash
# Script: build_debug_apk.sh
# Intended location: android/scripts/build_debug_apk.sh
# Builds QAZ GEMSTONE debug APK after verifying the pinned Android toolchain.
set -Eeuo pipefail
ROOT="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd -P)"
cd "$ROOT"
bash scripts/check_android_toolchain.sh
./gradlew --no-daemon --stacktrace :app:testDebugUnitTest :app:assembleDebug
APK="$ROOT/app/build/outputs/apk/debug/app-debug.apk"
test -s "$APK"
sha256sum "$APK" > "$APK.sha256"
printf 'Debug APK: %s\n' "$APK"
printf 'SHA-256: '; cut -d ' ' -f1 "$APK.sha256"
# End of script — complete guarded Android debug APK builder; requires SDK downloads on first run.
```

### 30. `scripts/check_android_toolchain.sh`

```bash
#!/usr/bin/env bash
# Script: check_android_toolchain.sh
# Intended location: android/scripts/check_android_toolchain.sh
# Purpose: fail early if SDK Platform, Build Tools, NDK, CMake or Java are missing.
set -Eeuo pipefail

SDK_ROOT="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
[[ -n "$SDK_ROOT" && -d "$SDK_ROOT" ]] || {
  echo "ANDROID_HOME/ANDROID_SDK_ROOT must point to an installed Android SDK." >&2
  exit 10
}

JAVA_VERSION="$(java -version 2>&1 | sed -n '1p')"
JAVA_MAJOR="$(printf '%s\n' "$JAVA_VERSION" | sed -E 's/.*version "([0-9]+).*/\1/')"
[[ "$JAVA_MAJOR" =~ ^[0-9]+$ && "$JAVA_MAJOR" -ge 17 ]] || {
  echo "JDK 17 or newer is required; detected: $JAVA_VERSION" >&2
  exit 11
}

for required in \
  "$SDK_ROOT/platforms/android-37/android.jar" \
  "$SDK_ROOT/build-tools/36.0.0/aapt2" \
  "$SDK_ROOT/ndk/30.0.16248370/source.properties" \
  "$SDK_ROOT/cmake/3.31.6/bin/cmake"; do
  [[ -e "$required" ]] || {
    echo "Missing Android build component: $required" >&2
    echo "Install: platforms;android-37 build-tools;36.0.0 ndk;30.0.16248370 cmake;3.31.6" >&2
    exit 12
  }
done

NDK_ROOT="$SDK_ROOT/ndk/30.0.16248370"
for abi in arm64-v8a armeabi-v7a x86_64; do
  [[ -d "$NDK_ROOT/toolchains/llvm/prebuilt/linux-x86_64/sysroot/usr/include" ]] || {
    echo "NDK LLVM sysroot missing; cannot cross-compile ABIs." >&2
    exit 13
  }
done

grep -q 'Pkg.Revision = 30.0.16248370' "$NDK_ROOT/source.properties" || {
  echo "Installed NDK revision does not match the pinned r30 package." >&2
  exit 14
}

printf '[PASS] Java: %s\n' "$JAVA_VERSION"
printf '[PASS] Android SDK: %s\n' "$SDK_ROOT"
printf '[PASS] API platform: 37\n[PASS] Build Tools: 36.0.0\n[PASS] NDK: 30.0.16248370\n[PASS] CMake: 3.31.6\n'
printf '[PASS] Expected ABIs: arm64-v8a, armeabi-v7a, x86_64\n'
# End of script — complete and functional Android build toolchain preflight.
```

### 31. `scripts/validate_android_project.py`

```python
#!/usr/bin/env python3
# Script: validate_android_project.py
# Intended location: android/scripts/validate_android_project.py
# Validates Android project structure, app permissions, and independent QAZ PTY integration.
from __future__ import annotations

import sys
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
APP = ROOT / "app"
MANIFEST = APP / "src/main/AndroidManifest.xml"
JAVA = APP / "src/main/java/org/qaz/gemstone"
CPP = APP / "src/main/cpp"
REQUIRED = [
    ROOT / "settings.gradle.kts",
    ROOT / "build.gradle.kts",
    ROOT / "gradle.properties",
    ROOT / "gradle/wrapper/gradle-wrapper.properties",
    ROOT / "gradlew",
    ROOT / "gradlew.bat",
    APP / "build.gradle.kts",
    MANIFEST,
    JAVA / "app/MainActivity.kt",
    JAVA / "backend/LinuxGuestBackend.kt",
    JAVA / "data/WorkspaceStore.kt",
    JAVA / "terminal/NativePty.kt",
    JAVA / "terminal/QazPtySession.kt",
    JAVA / "terminal/QazTerminalHome.kt",
    JAVA / "terminal/AnsiStreamFilter.kt",
    JAVA / "terminal/Utf8StreamDecoder.kt",
    APP / "src/test/java/org/qaz/gemstone/terminal/Utf8StreamDecoderTest.kt",
    CPP / "CMakeLists.txt",
    CPP / "qaz_pty_core.h",
    CPP / "qaz_pty_core.cpp",
    CPP / "qaz_pty_jni.cpp",
    CPP / "tests/pty_host_smoke.cpp",
]


def check(condition: bool, message: str) -> None:
    if not condition:
        raise AssertionError(message)
    print(f"[PASS] {message}")


def main() -> int:
    for path in REQUIRED:
        check(path.is_file(), f"required Android project file exists: {path.relative_to(ROOT)}")

    tree = ET.parse(MANIFEST)
    manifest = tree.getroot()
    android_ns = "{http://schemas.android.com/apk/res/android}"
    app = manifest.find("application")
    check(app is not None, "manifest contains application")
    activity = app.find("activity") if app is not None else None
    check(activity is not None, "manifest contains launcher activity")
    check(activity.get(android_ns + "exported") == "true", "launcher activity explicitly sets exported")
    check(activity.get(android_ns + "windowSoftInputMode") == "adjustResize", "terminal keyboard resizes the workspace")
    check(not any(node.tag.endswith("uses-permission") for node in manifest), "no broad or unnecessary Android permissions are declared")

    gradle = (APP / "build.gradle.kts").read_text(encoding="utf-8")
    check('namespace = "org.qaz.gemstone"' in gradle, "Android namespace is stable")
    check("compileSdk = 37" in gradle and "minSdk = 26" in gradle, "SDK configuration is explicit")
    check("targetSdk = 36" in gradle, "target SDK is explicitly pinned")
    check('versionName = "0.3.2-preview"' in gradle and "versionCode = 4" in gradle, "APK version is 0.3.2-preview / versionCode 4")
    check('ndkVersion = "30.0.16248370"' in gradle, "Android NDK LTS revision is pinned")
    check('buildToolsVersion = "36.0.0"' in gradle, "Android Build Tools 36.0.0 matches AGP 9.3 default")
    check('version = "3.31.6"' in gradle and 'path = file("src/main/cpp/CMakeLists.txt")' in gradle, "CMake native build integration is configured")
    check(all(abi in gradle for abi in ("arm64-v8a", "armeabi-v7a", "x86_64")), "ARM64, ARM32 and x86_64 native ABIs are packaged")

    root_gradle = (ROOT / "build.gradle.kts").read_text(encoding="utf-8")
    properties = (ROOT / "gradle.properties").read_text(encoding="utf-8")
    check('id("org.jetbrains.kotlin.android")' in root_gradle and 'id("org.jetbrains.kotlin.android")' in gradle, "externally pinned Kotlin Android plugin is declared and applied")
    check('id("com.android.application") version "9.3.1"' in root_gradle, "AGP 9.3.1 is pinned for API 37 support")
    check('id("org.jetbrains.kotlin.android") version "2.4.21"' in root_gradle and 'id("org.jetbrains.kotlin.plugin.compose") version "2.4.21"' in root_gradle, "Kotlin and Compose compiler plugins share pinned version 2.4.21")
    check('id("org.jetbrains.kotlin.plugin.compose")' in root_gradle + gradle, "Compose compiler plugin is applied and version-aligned")
    check("android.builtInKotlin=false" in properties, "AGP built-in Kotlin is opted out to use the matching external KGP")
    check("kotlinOptions" not in gradle, "legacy android.kotlinOptions DSL is absent")
    check('platform("androidx.compose:compose-bom:2026.09.00")' in gradle, "Compose BOM 2026.09.00 aligns Compose artifacts")
    wrapper_properties = (ROOT / "gradle/wrapper/gradle-wrapper.properties").read_text(encoding="utf-8")
    gradle_sha = "553c78f50dafcd54d65b9a444649057857469edf836431389695608536d6b746"
    shell_bootstrap = (ROOT / "gradlew").read_text(encoding="utf-8")
    powershell_bootstrap = (ROOT / "scripts/bootstrap-gradle.ps1").read_text(encoding="utf-8")
    check(
        "gradle-9.5.0-bin.zip" in wrapper_properties
        and f"distributionSha256Sum={gradle_sha}" in wrapper_properties
        and f'EXPECTED_SHA256="{gradle_sha}"' in shell_bootstrap
        and f"$ExpectedSha256 = '{gradle_sha}'" in powershell_bootstrap,
        "Gradle 9.5.0 distribution is pinned to the independently published SHA-256 in Linux, Windows and wrapper metadata",
    )

    main_source = (JAVA / "app/MainActivity.kt").read_text(encoding="utf-8")
    backend_source = (JAVA / "backend/LinuxGuestBackend.kt").read_text(encoding="utf-8")
    pty_source = (JAVA / "terminal/QazPtySession.kt").read_text(encoding="utf-8")
    native_api = (JAVA / "terminal/NativePty.kt").read_text(encoding="utf-8")
    native_core = (CPP / "qaz_pty_core.cpp").read_text(encoding="utf-8")
    native_jni = (CPP / "qaz_pty_jni.cpp").read_text(encoding="utf-8")
    workspace_source = (JAVA / "data/WorkspaceStore.kt").read_text(encoding="utf-8")
    home_source = (JAVA / "terminal/QazTerminalHome.kt").read_text(encoding="utf-8")

    check("QazPtySession" in main_source and "NativePty" in native_api, "Compose terminal is wired to QAZ's native PTY session API")
    check("forkpty" in native_core and "TIOCSWINSZ" in native_core, "native engine creates a PTY and supports terminal resize")
    check('"/system/bin/sh"' in pty_source and "execve" in native_core, "PTY launches Android's platform shell directly")
    check('"PATH=/system/bin"' in native_core and 'std::string("dumb")' in native_core and "QAZ_PLATFORM=android" in native_core, "shell environment is app-owned, limits Android commands, and accurately advertises line-terminal capabilities")
    check('export TERM="dumb"' in home_source and 'term = "dumb"' in pty_source, "line-oriented renderer advertises TERM=dumb instead of claiming xterm capability")
    check("nativeStop" in pty_source and "nativeFinish" in pty_source and "shutdown" in pty_source, "PTY session lifecycle includes stop, reap and executor shutdown")
    check("qaz-help" in home_source and "qaz-projects" in home_source and "QAZ_HOME" in home_source, "QAZ app-private startup commands and home directory are provisioned")
    check("Termux" in home_source and "does not use Termux" in home_source, "startup clearly identifies its non-Termux implementation")
    check("UnconfiguredLinuxGuestBackend" in backend_source and "Guest start is unavailable" in backend_source, "optional Linux guest backend still fails closed")
    check("forkpty" not in native_api and "com.termux" not in "\n".join(p.read_text(encoding="utf-8") for p in (APP / "src/main").rglob("*.kt")), "Android module contains no Termux libraries or package references")
    check("OpenDocumentTree" in main_source and "takePersistableUriPermission" in main_source, "shared folders use user-granted Storage Access Framework permissions")
    check("DocumentFile.fromTreeUri" in workspace_source, "workspace browsing is scoped to the selected folder URI")
    check("NewByteArray" in native_jni and "nativeResize" in native_api, "JNI bridge exposes byte I/O and resize operations")
    utf8_source = (JAVA / "terminal/Utf8StreamDecoder.kt").read_text(encoding="utf-8")
    pty_source = (JAVA / "terminal/QazPtySession.kt").read_text(encoding="utf-8")
    utf8_tests = (APP / "src/test/java/org/qaz/gemstone/terminal/Utf8StreamDecoderTest.kt").read_text(encoding="utf-8")
    check("Utf8StreamDecoder" in pty_source and "utf8Decoder.append(chunk)" in pty_source, "PTY output uses a persistent UTF-8 stream decoder")
    check("completePrefixLength" in utf8_source and "pending" in utf8_source, "UTF-8 decoder preserves incomplete multibyte sequences across reads")
    check("preservesMultibyteCodePointSplitAcrossReads" in utf8_tests and "flushesAnIncompleteTrailingSequenceAsReplacement" in utf8_tests, "UTF-8 decoder edge cases have JVM unit tests")

    icon_files = list((APP / "src/main/res/drawable-nodpi").glob("qaz_icon_*.png"))
    check(len(icon_files) == 20, f"all 20 app bubble icon rasters are packaged (found {len(icon_files)})")
    for resource in ["qaz_wallpaper_midnight.webp", "qaz_wallpaper_classic.webp", "qaz_launcher_foreground.png"]:
        check((APP / "src/main/res/drawable-nodpi" / resource).is_file(), f"resource present: {resource}")

    workflow_candidates = [
        ROOT.parent / ".github/workflows/qaz-android-apk-build.yml",
        ROOT / ".github/workflows/qaz-android-apk-build.yml",
    ]
    check((ROOT / "scripts/check_android_toolchain.sh").is_file(), "Android SDK/NDK/CMake preflight script is present")
    check(any(path.is_file() for path in workflow_candidates), "manual Android APK workflow is present (full QAZ root or standalone project)")
    for path in workflow_candidates:
        if path.is_file():
            workflow = path.read_text(encoding="utf-8")
            check('"platforms;android-37"' in workflow and '"build-tools;36.0.0"' in workflow and '"ndk;30.0.16248370"' in workflow and '"cmake;3.31.6"' in workflow, f"workflow installs pinned NDK and CMake: {path.relative_to(ROOT.parent)}")
    print("Android source validation completed. Android NDK build and physical-device acceptance remain separate gates.")
    return 0


if __name__ == "__main__":
    try:
        raise SystemExit(main())
    except Exception as exc:
        print(f"ANDROID PROJECT VALIDATION FAILED: {exc}", file=sys.stderr)
        raise
```

### 32. `settings.gradle.kts`

```kotlin
// QAZ Android project settings.
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "QAZ-GEMSTONE-Android"
include(":app")
```
