// Create an unprivileged PTY session and launch the Android platform shell.
// This code never requests root and never depends on Termux or tmux.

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

  std::vector<std::string> environment = {
      "HOME=" + home_path,
      "QAZ_HOME=" + home_path,
      "TMPDIR=" + home_path + "/tmp",
#if defined(__ANDROID__)
      "PATH=/system/bin",
      "QAZ_PLATFORM=android",
      "ANDROID_ROOT=/system",
      "ANDROID_DATA=/data",
      "ANDROID_STORAGE=/storage",
      "ANDROID_RUNTIME_ROOT=/apex/com.android.runtime",
#else
      "PATH=/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin",
      "QAZ_PLATFORM=linux",
#endif
      "TERM=" + (term.empty() ? std::string("xterm-256color") : term),
      "PS1=qaz$ ",
      "ENV=" + rc_path,
      "QAZ_TERMINAL=GEMSTONE",
      "QAZ_TERMINAL_VERSION=2.0.3",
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
