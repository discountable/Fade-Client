#pragma once

namespace pl::hook {
    enum class Priority {
        Highest = 0,
        High    = 100,
        Normal  = 200,
        Low     = 300,
        Lowest  = 400
    };

    int pl_hook(void* target, void* detour, void** original, Priority priority);
    bool pl_unhook(void* target, void* detour);
}
