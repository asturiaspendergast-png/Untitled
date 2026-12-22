// JNI adapter for the QAZ-owned native PTY core.
#include "qaz_pty_core.h"

#include <jni.h>
#include <algorithm>
#include <cstdint>
#include <memory>
#include <sstream>
#include <string>
#include <sys/utsname.h>
#include <thread>
#include <unistd.h>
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

const char* DetectAbi() {
#if defined(__aarch64__)
  return "arm64-v8a";
#elif defined(__arm__)
  return "armeabi-v7a";
#elif defined(__x86_64__)
  return "x86_64";
#elif defined(__i386__)
  return "x86";
#else
  return "unknown";
#endif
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

extern "C" JNIEXPORT jstring JNICALL
Java_org_qaz_gemstone_terminal_NativePty_nativeGetDiagnostics(
    JNIEnv* env, jobject /*thiz*/) {
  struct utsname uts {};
  const bool has_uts = (uname(&uts) == 0);
  const long page_size = sysconf(_SC_PAGESIZE);
  const unsigned int hw_threads = std::thread::hardware_concurrency();
  std::ostringstream oss;
  oss << "cpp_std=" << __cplusplus
      << ";abi=" << DetectAbi()
      << ";ptr_bits=" << (sizeof(void*) * 8)
      << ";page_size=" << page_size
      << ";cores=" << hw_threads
      << ";kernel=" << (has_uts ? uts.release : "unknown")
      << ";machine=" << (has_uts ? uts.machine : "unknown");
  return env->NewStringUTF(oss.str().c_str());
}
