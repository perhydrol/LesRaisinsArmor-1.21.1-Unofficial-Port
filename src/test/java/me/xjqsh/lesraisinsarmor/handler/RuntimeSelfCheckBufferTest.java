package me.xjqsh.lesraisinsarmor.handler;

import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RuntimeSelfCheckBufferTest {
    @Test
    void bufferIsReleasedWhenTheActionThrows() {
        AtomicReference<RegistryFriendlyByteBuf> captured = new AtomicReference<>();
        assertThrows(IllegalStateException.class, () -> RuntimeSelfCheck.withNetworkBuffer(
                RegistryAccess.EMPTY, buffer -> {
                    captured.set(buffer);
                    throw new IllegalStateException("injected");
                }));
        assertNotNull(captured.get());
        assertEquals(0, captured.get().refCnt());
    }
}
