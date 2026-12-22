#include "../qaz_pty_core.h"

#include <cstdint>
#include <iostream>
#include <string>
#include <vector>

int main() {
  std::string error;
  auto session = qaz::terminal::PtySession::Spawn(
      "cmd.exe", ".", "", "xterm-256color", 100, 30, &error);
  if (!session) {
    std::cerr << "ConPTY spawn failed: " << error << '\n';
    return 1;
  }

  if (!session->Resize(96, 28)) {
    std::cerr << "ConPTY resize failed.\n";
    return 2;
  }

  constexpr char probe[] = "echo QAZ_CONPTY_NATIVE_SMOKE_OK\r\nexit 0\r\n";
  const int written = session->Write(reinterpret_cast<const std::uint8_t*>(probe), sizeof(probe) - 1);
  if (written != static_cast<int>(sizeof(probe) - 1)) {
    std::cerr << "ConPTY write failed: " << written << '\n';
    return 2;
  }

  std::string transcript;
  std::vector<std::uint8_t> buffer(4096);
  for (int attempt = 0; attempt < 60; ++attempt) {
    const int count = session->Read(buffer.data(), buffer.size(), 100);
    if (count < 0) break;
    if (count > 0) transcript.append(reinterpret_cast<const char*>(buffer.data()), static_cast<std::size_t>(count));
    if (transcript.find("QAZ_CONPTY_NATIVE_SMOKE_OK") != std::string::npos) break;
  }

  const int exit_code = session->Finish();
  if (transcript.find("QAZ_CONPTY_NATIVE_SMOKE_OK") == std::string::npos) {
    std::cerr << "Expected ConPTY output missing. Transcript: " << transcript << '\n';
    return 3;
  }
  if (exit_code != 0) {
    std::cerr << "Child cmd.exe exited unexpectedly: " << exit_code << '\n';
    return 4;
  }
  std::cout << "QAZ_CONPTY_NATIVE_SMOKE_OK exit=" << exit_code << '\n';
  return 0;
}
