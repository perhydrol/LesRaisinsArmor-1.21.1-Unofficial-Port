package me.xjqsh.lesraisinsarmor.util;

import net.minecraft.util.profiling.ProfilerFiller;

import java.util.function.Consumer;

/** Fixed names keep vanilla profiler paths bounded across entities and worlds. */
public enum ModProfiler {
    VISIBILITY("lrarmor.visibility"),
    EQUIPMENT_REFRESH("lrarmor.equipment_refresh"),
    SCAN_QUEUE("lrarmor.scan_queue");

    private final String section;

    ModProfiler(String section) {
        this.section = section;
    }

    public <T> void run(ProfilerFiller profiler, T target, Consumer<T> action) {
        profiler.push(section);
        try {
            action.accept(target);
        } finally {
            profiler.pop();
        }
    }
}
