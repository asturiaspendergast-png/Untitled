# Source file 05: `app/src/main/cpp/qaz_pty_core.h`

- **Project version:** 0.3.2-preview
- **Original relative path:** `app/src/main/cpp/qaz_pty_core.h`
- **Source type:** `cpp`
- **Integrity note:** Code below is copied from the supplied v0.3.2-preview project archive without functional edits.

## Complete file contents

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

---

**End of source file.** Preserve the original path when restoring this file into the Android project.
