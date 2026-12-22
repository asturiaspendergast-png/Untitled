// QAZ GEMSTONE Remaster v2.0 — Phase 3 (RV2.03):
// Native Windows 11 ConPTY backend (CreatePseudoConsole / ResizePseudoConsole / ClosePseudoConsole).
// Strictly isolated from POSIX forkpty/libutil. Defaults to PowerShell 7 (pwsh.exe) or CMD.

#if defined(_WIN32)

#include "qaz_pty_core.h"

#include <windows.h>

#include <cstring>
#include <mutex>
#include <string>
#include <vector>

namespace qaz::terminal {

namespace {

std::wstring Utf8ToWide(const std::string& input) {
  if (input.empty()) return std::wstring();
  const int count = MultiByteToWideChar(CP_UTF8, 0, input.c_str(), static_cast<int>(input.size()), nullptr, 0);
  if (count <= 0) return std::wstring();
  std::wstring output(static_cast<std::size_t>(count), L'\0');
  MultiByteToWideChar(CP_UTF8, 0, input.c_str(), static_cast<int>(input.size()), output.data(), count);
  return output;
}

std::string FormatWin32Error(const char* prefix, DWORD code) {
  return std::string(prefix) + " (Win32 error " + std::to_string(code) + ")";
}

}  // namespace

class PtySession::Impl {
 public:
  std::mutex mutex;
  HPCON hpc = nullptr;
  HANDLE pipe_in_write = INVALID_HANDLE_VALUE;
  HANDLE pipe_out_read = INVALID_HANDLE_VALUE;
  HANDLE process_handle = INVALID_HANDLE_VALUE;
  HANDLE thread_handle = INVALID_HANDLE_VALUE;

  void CloseHandles() {
    if (hpc != nullptr) {
      ClosePseudoConsole(hpc);
      hpc = nullptr;
    }
    if (pipe_in_write != INVALID_HANDLE_VALUE) {
      CloseHandle(pipe_in_write);
      pipe_in_write = INVALID_HANDLE_VALUE;
    }
    if (pipe_out_read != INVALID_HANDLE_VALUE) {
      CloseHandle(pipe_out_read);
      pipe_out_read = INVALID_HANDLE_VALUE;
    }
    if (thread_handle != INVALID_HANDLE_VALUE) {
      CloseHandle(thread_handle);
      thread_handle = INVALID_HANDLE_VALUE;
    }
    if (process_handle != INVALID_HANDLE_VALUE) {
      CloseHandle(process_handle);
      process_handle = INVALID_HANDLE_VALUE;
    }
  }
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
    const std::string& /*rc_path*/,
    const std::string& /*term*/,
    unsigned short columns,
    unsigned short rows,
    std::string* error) {
  if (shell_path.empty() || home_path.empty()) {
    if (error != nullptr) *error = "Shell path and working directory must be non-empty.";
    return nullptr;
  }

  HANDLE pty_in_read = INVALID_HANDLE_VALUE;
  HANDLE pty_in_write = INVALID_HANDLE_VALUE;
  HANDLE pty_out_read = INVALID_HANDLE_VALUE;
  HANDLE pty_out_write = INVALID_HANDLE_VALUE;

  if (!CreatePipe(&pty_in_read, &pty_in_write, nullptr, 0) ||
      !CreatePipe(&pty_out_read, &pty_out_write, nullptr, 0)) {
    if (error != nullptr) *error = FormatWin32Error("CreatePipe failed", GetLastError());
    if (pty_in_read != INVALID_HANDLE_VALUE) CloseHandle(pty_in_read);
    if (pty_in_write != INVALID_HANDLE_VALUE) CloseHandle(pty_in_write);
    if (pty_out_read != INVALID_HANDLE_VALUE) CloseHandle(pty_out_read);
    if (pty_out_write != INVALID_HANDLE_VALUE) CloseHandle(pty_out_write);
    return nullptr;
  }

  COORD size{};
  size.X = static_cast<SHORT>(columns == 0 ? 100 : columns);
  size.Y = static_cast<SHORT>(rows == 0 ? 30 : rows);

  HPCON hpc = nullptr;
  const HRESULT hr = CreatePseudoConsole(size, pty_in_read, pty_out_write, 0, &hpc);
  CloseHandle(pty_in_read);
  CloseHandle(pty_out_write);
  if (FAILED(hr)) {
    CloseHandle(pty_in_write);
    CloseHandle(pty_out_read);
    if (error != nullptr) *error = "CreatePseudoConsole failed (HRESULT=" + std::to_string(hr) + ")";
    return nullptr;
  }

  SIZE_T attr_size = 0;
  InitializeProcThreadAttributeList(nullptr, 1, 0, &attr_size);
  std::vector<std::uint8_t> attr_buffer(attr_size);
  STARTUPINFOEXW startup{};
  startup.StartupInfo.cb = sizeof(STARTUPINFOEXW);
  startup.lpAttributeList = reinterpret_cast<LPPROC_THREAD_ATTRIBUTE_LIST>(attr_buffer.data());

  if (!InitializeProcThreadAttributeList(startup.lpAttributeList, 1, 0, &attr_size) ||
      !UpdateProcThreadAttribute(
          startup.lpAttributeList,
          0,
          PROC_THREAD_ATTRIBUTE_PSEUDOCONSOLE,
          hpc,
          sizeof(hpc),
          nullptr,
          nullptr)) {
    ClosePseudoConsole(hpc);
    CloseHandle(pty_in_write);
    CloseHandle(pty_out_read);
    if (error != nullptr) *error = FormatWin32Error("UpdateProcThreadAttribute(ConPTY) failed", GetLastError());
    return nullptr;
  }

  std::wstring cmd_line = Utf8ToWide(shell_path);
  std::wstring work_dir = Utf8ToWide(home_path);
  PROCESS_INFORMATION proc_info{};

  const BOOL created = CreateProcessW(
      nullptr,
      cmd_line.data(),
      nullptr,
      nullptr,
      FALSE,
      EXTENDED_STARTUPINFO_PRESENT,
      nullptr,
      work_dir.empty() ? nullptr : work_dir.c_str(),
      &startup.StartupInfo,
      &proc_info);

  DeleteProcThreadAttributeList(startup.lpAttributeList);
  if (!created) {
    const DWORD err = GetLastError();
    ClosePseudoConsole(hpc);
    CloseHandle(pty_in_write);
    CloseHandle(pty_out_read);
    if (error != nullptr) *error = FormatWin32Error("CreateProcessW(ConPTY) failed", err);
    return nullptr;
  }

  auto session = std::unique_ptr<PtySession>(new PtySession(1, static_cast<int>(proc_info.dwProcessId)));
  session->impl_->hpc = hpc;
  session->impl_->pipe_in_write = pty_in_write;
  session->impl_->pipe_out_read = pty_out_read;
  session->impl_->process_handle = proc_info.hProcess;
  session->impl_->thread_handle = proc_info.hThread;
  return session;
}

int PtySession::Read(std::uint8_t* output, std::size_t capacity, int timeout_ms) {
  if (output == nullptr || capacity == 0) return -1;
  std::lock_guard<std::mutex> guard(impl_->mutex);
  if (impl_->pipe_out_read == INVALID_HANDLE_VALUE || stopping_) return -1;

  DWORD available = 0;
  if (!PeekNamedPipe(impl_->pipe_out_read, nullptr, 0, nullptr, &available, nullptr)) {
    return -1;
  }
  if (available == 0) {
    if (timeout_ms > 0) Sleep(static_cast<DWORD>(timeout_ms < 25 ? timeout_ms : 25));
    return 0;
  }

  DWORD read_bytes = 0;
  const DWORD to_read = static_cast<DWORD>(available < capacity ? available : capacity);
  if (!ReadFile(impl_->pipe_out_read, output, to_read, &read_bytes, nullptr)) {
    return -1;
  }
  return static_cast<int>(read_bytes);
}

int PtySession::Write(const std::uint8_t* input, std::size_t length) {
  if (input == nullptr && length != 0) return -1;
  std::lock_guard<std::mutex> guard(impl_->mutex);
  if (impl_->pipe_in_write == INVALID_HANDLE_VALUE || stopping_) return -1;
  if (length == 0) return 0;

  DWORD written = 0;
  if (!WriteFile(impl_->pipe_in_write, input, static_cast<DWORD>(length), &written, nullptr)) {
    return -1;
  }
  return static_cast<int>(written);
}

bool PtySession::Resize(unsigned short columns, unsigned short rows) {
  if (columns == 0 || rows == 0) return false;
  std::lock_guard<std::mutex> guard(impl_->mutex);
  if (impl_->hpc == nullptr || stopping_) return false;
  COORD size{};
  size.X = static_cast<SHORT>(columns);
  size.Y = static_cast<SHORT>(rows);
  return SUCCEEDED(ResizePseudoConsole(impl_->hpc, size));
}

void PtySession::Stop() {
  std::lock_guard<std::mutex> guard(impl_->mutex);
  if (stopping_ || reaped_) return;
  stopping_ = true;
  if (impl_->process_handle != INVALID_HANDLE_VALUE) {
    TerminateProcess(impl_->process_handle, 1);
  }
}

int PtySession::Finish() {
  std::lock_guard<std::mutex> guard(impl_->mutex);
  if (!reaped_ && impl_->process_handle != INVALID_HANDLE_VALUE) {
    WaitForSingleObject(impl_->process_handle, 1500);
    DWORD code = 0;
    if (GetExitCodeProcess(impl_->process_handle, &code)) {
      if (code == STILL_ACTIVE) {
        TerminateProcess(impl_->process_handle, 1);
        WaitForSingleObject(impl_->process_handle, 500);
        exit_code_ = 1;
      } else {
        exit_code_ = static_cast<int>(code);
      }
    }
    reaped_ = true;
  }
  impl_->CloseHandles();
  master_fd_ = -1;
  child_pid_ = -1;
  return exit_code_;
}

}  // namespace qaz::terminal

#endif  // defined(_WIN32)
