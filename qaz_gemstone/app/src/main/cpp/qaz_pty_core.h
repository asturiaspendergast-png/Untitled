// QAZ-owned Android-compatible PTY session contract; no Termux or tmux dependency.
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

  int Read(std::uint8_t* output, std::size_t capacity, int timeout_ms);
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
