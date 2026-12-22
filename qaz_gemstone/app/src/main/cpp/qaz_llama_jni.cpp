#include <jni.h>
#include <android/log.h>

#include <algorithm>
#include <atomic>
#include <cstdint>
#include <cstring>
#include <memory>
#include <mutex>
#include <sstream>
#include <string>
#include <unordered_map>
#include <vector>

#include "llama.h"

#define QAZ_LLAMA_TAG "QazLlamaJni"
#define QAZ_LOGI(...) __android_log_print(ANDROID_LOG_INFO, QAZ_LLAMA_TAG, __VA_ARGS__)
#define QAZ_LOGE(...) __android_log_print(ANDROID_LOG_ERROR, QAZ_LLAMA_TAG, __VA_ARGS__)

namespace {

constexpr int32_t kMinCtx = 512;
constexpr int32_t kMaxCtx = 8192;
constexpr int32_t kMinThreads = 1;
constexpr int32_t kMaxThreads = 8;

struct QazLlamaEngine {
    std::mutex lifecycle_mutex;
    std::atomic<bool> cancel_requested{false};
    std::atomic<bool> generating{false};
    llama_model* model = nullptr;
    llama_context* ctx = nullptr;
    int32_t n_ctx = 2048;
    int32_t n_threads = 2;
    std::string loaded_path;
};

std::mutex g_registry_mutex;
std::unordered_map<jlong, std::shared_ptr<QazLlamaEngine>> g_engines;
std::atomic<jlong> g_next_handle{100};
std::once_flag g_backend_once;

void ensure_llama_backend() {
    std::call_once(g_backend_once, []() {
        llama_backend_init();
        QAZ_LOGI("llama_backend_init completed (ABI compiled)");
    });
}

std::shared_ptr<QazLlamaEngine> find_engine(jlong handle) {
    if (handle <= 0) return nullptr;
    std::lock_guard<std::mutex> lock(g_registry_mutex);
    auto it = g_engines.find(handle);
    if (it == g_engines.end()) return nullptr;
    return it->second;
}

void free_engine_resources_locked(QazLlamaEngine& eng) {
    if (eng.ctx != nullptr) {
        llama_free(eng.ctx);
        eng.ctx = nullptr;
    }
    if (eng.model != nullptr) {
        llama_model_free(eng.model);
        eng.model = nullptr;
    }
    eng.loaded_path.clear();
}

std::string jstring_to_utf8(JNIEnv* env, jstring jstr) {
    if (jstr == nullptr) return {};
    const char* raw = env->GetStringUTFChars(jstr, nullptr);
    if (raw == nullptr) return {};
    std::string out(raw);
    env->ReleaseStringUTFChars(jstr, raw);
    return out;
}

bool emit_bytes_callback(JNIEnv* env, jobject callback, jmethodID method, const std::string& bytes) {
    if (bytes.empty() || callback == nullptr || method == nullptr) return true;
    jbyteArray arr = env->NewByteArray(static_cast<jsize>(bytes.size()));
    if (arr == nullptr) return false;
    env->SetByteArrayRegion(arr, 0, static_cast<jsize>(bytes.size()), reinterpret_cast<const jbyte*>(bytes.data()));
    jboolean keep_going = env->CallBooleanMethod(callback, method, arr);
    env->DeleteLocalRef(arr);
    if (env->ExceptionCheck()) {
        env->ExceptionClear();
        return false;
    }
    return keep_going == JNI_TRUE;
}

std::vector<std::string> jstring_array_to_vec(JNIEnv* env, jobjectArray arr) {
    std::vector<std::string> out;
    if (arr == nullptr) return out;
    jsize len = env->GetArrayLength(arr);
    for (jsize i = 0; i < len; ++i) {
        auto* elem = static_cast<jstring>(env->GetObjectArrayElement(arr, i));
        std::string val = jstring_to_utf8(env, elem);
        if (elem != nullptr) env->DeleteLocalRef(elem);
        if (!val.empty()) out.push_back(std::move(val));
    }
    return out;
}

} // namespace

extern "C" {

JNIEXPORT jlong JNICALL
Java_com_example_qaz_companion_NativeLlamaBridge_nativeCreateEngine(JNIEnv* /*env*/, jobject /*thiz*/) {
    ensure_llama_backend();
    auto eng = std::make_shared<QazLlamaEngine>();
    const jlong handle = g_next_handle.fetch_add(1);
    {
        std::lock_guard<std::mutex> lock(g_registry_mutex);
        g_engines.emplace(handle, std::move(eng));
    }
    return handle;
}

JNIEXPORT jboolean JNICALL
Java_com_example_qaz_companion_NativeLlamaBridge_nativeLoadModel(
    JNIEnv* env,
    jobject /*thiz*/,
    jlong handle,
    jstring canonicalPath,
    jint contextLength,
    jint threads,
    jboolean useMmap
) {
    auto eng = find_engine(handle);
    if (!eng) return JNI_FALSE;
    std::string path = jstring_to_utf8(env, canonicalPath);
    if (path.empty()) return JNI_FALSE;

    std::lock_guard<std::mutex> lock(eng->lifecycle_mutex);
    if (eng->generating.load()) {
        eng->cancel_requested.store(true);
        return JNI_FALSE;
    }
    // Enforce single resident neural model: free prior model before opening another (Roadmap 062)
    free_engine_resources_locked(*eng);

    llama_model_params mparams = llama_model_default_params();
    mparams.use_mmap = (useMmap == JNI_TRUE);
    mparams.n_gpu_layers = 0; // CPU-first deterministic Android baseline

    llama_model* model = llama_model_load_from_file(path.c_str(), mparams);
    if (model == nullptr) {
        QAZ_LOGE("llama_model_load_from_file failed for %s", path.c_str());
        return JNI_FALSE;
    }

    const int32_t clamped_ctx = std::clamp(static_cast<int32_t>(contextLength), kMinCtx, kMaxCtx);
    const int32_t clamped_threads = std::clamp(static_cast<int32_t>(threads), kMinThreads, kMaxThreads);

    llama_context_params cparams = llama_context_default_params();
    cparams.n_ctx = static_cast<uint32_t>(clamped_ctx);
    cparams.n_batch = static_cast<uint32_t>(std::min(clamped_ctx, 512));
    cparams.n_threads = clamped_threads;
    cparams.n_threads_batch = clamped_threads;

    llama_context* ctx = llama_init_from_model(model, cparams);
    if (ctx == nullptr) {
        QAZ_LOGE("llama_init_from_model failed (ctx=%d)", clamped_ctx);
        llama_model_free(model);
        return JNI_FALSE;
    }

    eng->model = model;
    eng->ctx = ctx;
    eng->n_ctx = clamped_ctx;
    eng->n_threads = clamped_threads;
    eng->loaded_path = std::move(path);
    eng->cancel_requested.store(false);
    QAZ_LOGI("Loaded GGUF model (%s), ctx=%d, threads=%d", eng->loaded_path.c_str(), clamped_ctx, clamped_threads);
    return JNI_TRUE;
}

JNIEXPORT jint JNICALL
Java_com_example_qaz_companion_NativeLlamaBridge_nativeGenerateStream(
    JNIEnv* env,
    jobject /*thiz*/,
    jlong handle,
    jstring formattedPrompt,
    jint maxTokens,
    jfloat temperature,
    jfloat topP,
    jfloat repeatPenalty,
    jint threads,
    jobjectArray stopSequences,
    jobject callback
) {
    auto eng = find_engine(handle);
    if (!eng || formattedPrompt == nullptr || callback == nullptr) return -1;

    jclass cb_cls = env->GetObjectClass(callback);
    jmethodID on_token_mid = env->GetMethodID(cb_cls, "onTokenBytes", "([B)Z");
    env->DeleteLocalRef(cb_cls);
    if (on_token_mid == nullptr) return -1;

    const std::string prompt = jstring_to_utf8(env, formattedPrompt);
    const std::vector<std::string> stops = jstring_array_to_vec(env, stopSequences);
    if (prompt.empty()) return -2;

    std::lock_guard<std::mutex> lock(eng->lifecycle_mutex);
    if (eng->model == nullptr || eng->ctx == nullptr) return -3;

    eng->cancel_requested.store(false);
    eng->generating.store(true);

    const int32_t clamped_threads = std::clamp(static_cast<int32_t>(threads), kMinThreads, kMaxThreads);
    llama_set_n_threads(eng->ctx, clamped_threads, clamped_threads);
    llama_kv_cache_clear(eng->ctx);

    const llama_vocab* vocab = llama_model_get_vocab(eng->model);
    const int n_prompt_tokens = -llama_tokenize(
        vocab,
        prompt.c_str(),
        static_cast<int32_t>(prompt.size()),
        nullptr,
        0,
        true,
        true
    );
    if (n_prompt_tokens <= 0 || n_prompt_tokens >= eng->n_ctx) {
        eng->generating.store(false);
        return -4;
    }

    std::vector<llama_token> prompt_tokens(static_cast<size_t>(n_prompt_tokens));
    if (llama_tokenize(
            vocab,
            prompt.c_str(),
            static_cast<int32_t>(prompt.size()),
            prompt_tokens.data(),
            static_cast<int32_t>(prompt_tokens.size()),
            true,
            true) < 0) {
        eng->generating.store(false);
        return -4;
    }

    llama_batch batch = llama_batch_get_one(prompt_tokens.data(), static_cast<int32_t>(prompt_tokens.size()));
    if (llama_decode(eng->ctx, batch) != 0) {
        eng->generating.store(false);
        return -5;
    }

    auto sparams = llama_sampler_chain_default_params();
    llama_sampler* sampler = llama_sampler_chain_init(sparams);
    llama_sampler_chain_add(sampler, llama_sampler_init_penalties(64, std::clamp(repeatPenalty, 1.0f, 1.5f), 0.0f, 0.0f));
    llama_sampler_chain_add(sampler, llama_sampler_init_top_p(std::clamp(topP, 0.1f, 1.0f), 1));
    llama_sampler_chain_add(sampler, llama_sampler_init_temp(std::clamp(temperature, 0.0f, 1.5f)));
    llama_sampler_chain_add(sampler, llama_sampler_init_dist(LLAMA_DEFAULT_SEED));

    const int32_t tok_limit = std::clamp(static_cast<int32_t>(maxTokens), 8, 2048);
    int32_t generated = 0;
    std::string tail_window;
    char piece_buf[256];

    for (int32_t step = 0; step < tok_limit; ++step) {
        if (eng->cancel_requested.load()) {
            break;
        }
        const llama_token next_tok = llama_sampler_sample(sampler, eng->ctx, -1);
        if (llama_vocab_is_eog(vocab, next_tok)) {
            break;
        }
        const int32_t piece_len = llama_token_to_piece(vocab, next_tok, piece_buf, sizeof(piece_buf), 0, true);
        if (piece_len > 0) {
            std::string piece(piece_buf, static_cast<size_t>(piece_len));
            tail_window += piece;
            if (tail_window.size() > 256) {
                tail_window.erase(0, tail_window.size() - 256);
            }
            bool stop_hit = false;
            for (const auto& s : stops) {
                if (!s.empty() && tail_window.find(s) != std::string::npos) {
                    stop_hit = true;
                    break;
                }
            }
            if (!emit_bytes_callback(env, callback, on_token_mid, piece) || stop_hit) {
                if (!stop_hit) eng->cancel_requested.store(true);
                ++generated;
                break;
            }
            ++generated;
        }

        if (n_prompt_tokens + generated >= eng->n_ctx) {
            break;
        }
        llama_token tok_arr[1] = {next_tok};
        llama_batch next_batch = llama_batch_get_one(tok_arr, 1);
        if (llama_decode(eng->ctx, next_batch) != 0) {
            break;
        }
    }

    llama_sampler_free(sampler);
    eng->generating.store(false);
    return generated;
}

JNIEXPORT jboolean JNICALL
Java_com_example_qaz_companion_NativeLlamaBridge_nativeCancel(JNIEnv* /*env*/, jobject /*thiz*/, jlong handle) {
    auto eng = find_engine(handle);
    if (!eng) return JNI_FALSE;
    eng->cancel_requested.store(true);
    return JNI_TRUE;
}

JNIEXPORT void JNICALL
Java_com_example_qaz_companion_NativeLlamaBridge_nativeUnloadModel(JNIEnv* /*env*/, jobject /*thiz*/, jlong handle) {
    auto eng = find_engine(handle);
    if (!eng) return;
    eng->cancel_requested.store(true);
    std::lock_guard<std::mutex> lock(eng->lifecycle_mutex);
    free_engine_resources_locked(*eng);
}

JNIEXPORT void JNICALL
Java_com_example_qaz_companion_NativeLlamaBridge_nativeDestroyEngine(JNIEnv* /*env*/, jobject /*thiz*/, jlong handle) {
    std::shared_ptr<QazLlamaEngine> eng;
    {
        std::lock_guard<std::mutex> lock(g_registry_mutex);
        auto it = g_engines.find(handle);
        if (it == g_engines.end()) return;
        eng = std::move(it->second);
        g_engines.erase(it);
    }
    if (eng) {
        eng->cancel_requested.store(true);
        std::lock_guard<std::mutex> lock(eng->lifecycle_mutex);
        free_engine_resources_locked(*eng);
    }
}

JNIEXPORT jstring JNICALL
Java_com_example_qaz_companion_NativeLlamaBridge_nativeGetRuntimeInfo(JNIEnv* env, jobject /*thiz*/) {
    std::ostringstream oss;
    oss << "engine=llama.cpp;cpp=" << __cplusplus << ";";
#if defined(__aarch64__)
    oss << "abi=arm64-v8a;";
#elif defined(__x86_64__)
    oss << "abi=x86_64;";
#else
    oss << "abi=other;";
#endif
#ifdef QAZ_KLEIDIAI_ENABLED
    oss << "kleidiai=on;";
#else
    oss << "kleidiai=off;";
#endif
    oss << "sysinfo=" << llama_print_system_info();
    return env->NewStringUTF(oss.str().c_str());
}

JNIEXPORT jstring JNICALL
Java_com_example_qaz_companion_NativeLlamaBridge_nativeSupportedAbis(JNIEnv* env, jobject /*thiz*/) {
#if defined(__aarch64__)
    return env->NewStringUTF("arm64-v8a");
#elif defined(__x86_64__)
    return env->NewStringUTF("x86_64");
#else
    return env->NewStringUTF("unsupported");
#endif
}

} // extern "C"
