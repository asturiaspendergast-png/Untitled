#include "../qaz_pty_core.h"

#include <cstdint>
#include <iostream>
#include <string>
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
