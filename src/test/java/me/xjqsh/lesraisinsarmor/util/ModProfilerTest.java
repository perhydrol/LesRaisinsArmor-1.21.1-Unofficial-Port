package me.xjqsh.lesraisinsarmor.util;

import net.minecraft.util.profiling.ProfilerFiller;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ModProfilerTest {
    @Test
    void restoresOuterSectionAfterFailure() {
        List<String> events = new ArrayList<>();
        ProfilerFiller profiler = (ProfilerFiller) Proxy.newProxyInstance(
                ProfilerFiller.class.getClassLoader(), new Class<?>[] {ProfilerFiller.class},
                (proxy, method, args) -> {
                    events.add(args == null ? method.getName() : method.getName() + " " + args[0]);
                    return null;
                });
        var failure = new IllegalStateException();
        ModProfiler.VISIBILITY.run(profiler, events, outer -> {
            assertSame(failure, assertThrows(IllegalStateException.class, () ->
                    ModProfiler.EQUIPMENT_REFRESH.run(profiler, outer, inner -> {
                        inner.add("inner");
                        throw failure;
                    })));
            outer.add("resumed");
        });
        assertEquals(List.of("push lrarmor.visibility", "push lrarmor.equipment_refresh",
                "inner", "pop", "resumed", "pop"), events);
    }
}
