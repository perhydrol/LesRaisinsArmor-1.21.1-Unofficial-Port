package me.xjqsh.lesraisinsarmor.test;

import io.netty.buffer.Unpooled;
import me.xjqsh.lesraisinsarmor.component.EffectStates;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.neoforged.neoforge.network.connection.ConnectionType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EffectStatesTest {
    @Test
    void cooldownUsesAbsoluteGameTime() {
        EffectStates states = EffectStates.EMPTY.withCooldown("rescue", 1000);
        assertTrue(states.isOnCooldown("rescue", 999));
        assertFalse(states.isOnCooldown("rescue", 1000));
        assertFalse(states.isOnCooldown("other", 1));
    }

    @Test
    void mergingPreservesUnrelatedEntries() {
        EffectStates states = EffectStates.EMPTY
                .withCooldown("a", 100)
                .withCooldown("b", 200);
        assertEquals(100L, states.cooldowns().get("a"));
        assertEquals(200L, states.cooldowns().get("b"));
    }

    @Test
    void pruningRemovesOnlyExpiredEntries() {
        EffectStates states = EffectStates.EMPTY
                .withCooldown("expired", 100)
                .withCooldown("active", 200);
        EffectStates pruned = states.pruned(150);
        assertEquals(1, pruned.cooldowns().size());
        assertFalse(pruned.isOnCooldown("expired", 150));
        assertTrue(pruned.isOnCooldown("active", 150));
    }

    @Test
    void boundsAreEnforced() {
        EffectStates full = EffectStates.EMPTY;
        for (int i = 0; i < EffectStates.MAX_ENTRIES; i++) {
            full = full.withCooldown("key" + i, 100 + i);
        }
        EffectStates finalState = full;
        assertThrows(IllegalArgumentException.class,
                () -> finalState.withCooldown("overflow", 999));
    }

    @Test
    void invalidValuesAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new EffectStates(java.util.Map.of("key", -1L)));
    }

    @Test
    void networkRoundTripPreservesCooldowns() {
        EffectStates states = EffectStates.EMPTY
                .withCooldown("suit/rescue", 12345L)
                .withCooldown("innate/rescue", 67890L);
        RegistryFriendlyByteBuf buffer = RegistryFriendlyByteBuf
                .decorator(RegistryAccess.EMPTY, ConnectionType.OTHER).apply(Unpooled.buffer());
        try {
            EffectStates.STREAM_CODEC.encode(buffer, states);
            assertEquals(states, EffectStates.STREAM_CODEC.decode(buffer));
        } finally {
            buffer.release();
        }
    }
}
