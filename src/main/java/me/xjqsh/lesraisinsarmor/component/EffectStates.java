package me.xjqsh.lesraisinsarmor.component;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Bounded persistent runtime state carried by the item that owns an effect. The current use is a
 * cooldown deadline in server game time; the deadline keeps counting while the item is unequipped
 * and travels with the item when it is traded.
 */
public record EffectStates(Map<String, Long> cooldowns) {
    public static final int MAX_ENTRIES = 32;
    public static final int MAX_KEY_LENGTH = 64;
    public static final int MAX_COOLDOWN_TICKS = 1_000_000;

    public static final EffectStates EMPTY = new EffectStates(Map.of());

    private static final Codec<EffectStates> INNER_CODEC = Codec.unboundedMap(Codec.STRING, Codec.LONG)
            .flatXmap(EffectStates::create, states -> DataResult.success(states.cooldowns));

    public static final Codec<EffectStates> CODEC = INNER_CODEC;

    private static final StreamCodec<RegistryFriendlyByteBuf, Map<String, Long>> MAP_STREAM_CODEC =
            ByteBufCodecs.map(LinkedHashMap::new, ByteBufCodecs.STRING_UTF8, ByteBufCodecs.VAR_LONG, MAX_ENTRIES);

    public static final StreamCodec<RegistryFriendlyByteBuf, EffectStates> STREAM_CODEC =
            MAP_STREAM_CODEC.map(EffectStates::new, EffectStates::cooldowns);

    public EffectStates {
        if (cooldowns == null || cooldowns.size() > MAX_ENTRIES) {
            throw new IllegalArgumentException("Effect state count exceeds " + MAX_ENTRIES);
        }
        Map<String, Long> copy = new LinkedHashMap<>();
        for (Map.Entry<String, Long> entry : cooldowns.entrySet()) {
            String key = entry.getKey();
            Long end = entry.getValue();
            if (key == null || key.isBlank() || key.length() > MAX_KEY_LENGTH || end == null || end < 0) {
                throw new IllegalArgumentException("Invalid effect state entry: " + entry);
            }
            copy.put(key, end);
        }
        cooldowns = Collections.unmodifiableMap(copy);
    }

    private static DataResult<EffectStates> create(Map<String, Long> cooldowns) {
        try {
            return DataResult.success(new EffectStates(cooldowns));
        } catch (IllegalArgumentException exception) {
            return DataResult.error(exception::getMessage);
        }
    }

    public boolean isOnCooldown(String key, long gameTime) {
        Long end = cooldowns.get(key);
        return end != null && end > gameTime;
    }

    public EffectStates withCooldown(String key, long end) {
        Map<String, Long> copy = new LinkedHashMap<>(cooldowns);
        copy.put(key, end);
        return new EffectStates(copy);
    }

    public EffectStates pruned(long gameTime) {
        Map<String, Long> copy = new LinkedHashMap<>();
        cooldowns.forEach((key, end) -> {
            if (end > gameTime) {
                copy.put(key, end);
            }
        });
        return copy.size() == cooldowns.size() ? this : new EffectStates(copy);
    }

    public boolean isEmpty() {
        return cooldowns.isEmpty();
    }
}
