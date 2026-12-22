#include <algorithm>
#include <atomic>
#include <cassert>
#include <cstdint>
#include <iostream>
#include <string>

namespace {

struct EngineContractState {
    std::atomic<bool> cancel_requested{false};
    int32_t ctx = 2048;
    int32_t threads = 2;
    std::string active_model;
};

int32_t clamp_ctx(int32_t requested) {
    return std::clamp(requested, 512, 8192);
}

int32_t clamp_threads(int32_t requested) {
    return std::clamp(requested, 1, 8);
}

bool switch_resident_model(EngineContractState& state, const std::string& next_model) {
    if (next_model.empty()) return false;
    // Unload previous resident model before binding next (Phase 04 Task 062)
    state.active_model.clear();
    state.cancel_requested.store(false);
    state.active_model = next_model;
    return true;
}

} // namespace

int main() {
    assert(clamp_ctx(128) == 512);
    assert(clamp_ctx(32768) == 8192);
    assert(clamp_threads(0) == 1);
    assert(clamp_threads(64) == 8);

    EngineContractState st;
    assert(switch_resident_model(st, "/data/user/0/qaz/models/smollm2.gguf"));
    assert(st.active_model == "/data/user/0/qaz/models/smollm2.gguf");
    st.cancel_requested.store(true);
    assert(switch_resident_model(st, "/data/user/0/qaz/models/tinyllama.gguf"));
    assert(!st.cancel_requested.load());
    assert(st.active_model == "/data/user/0/qaz/models/tinyllama.gguf");

    std::cout << "qaz_llama_contract_smoke PASS\n";
    return 0;
}
