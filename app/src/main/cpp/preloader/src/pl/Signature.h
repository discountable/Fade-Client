#pragma once
#include <cstdint>

namespace pl::signature {
    uintptr_t pl_resolve_signature(const char* signature, const char* module_name);
}
