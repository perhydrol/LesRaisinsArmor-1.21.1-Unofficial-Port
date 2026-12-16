package me.xjqsh.lesraisinsarmor.client;

import me.xjqsh.lesraisinsarmor.LesRaisinsArmor;
import me.xjqsh.lesraisinsarmor.config.ClientConfig;
import me.xjqsh.lesraisinsarmor.runtime.StepSilenceRules;
import me.xjqsh.lesraisinsarmor.equipment.AbilityCache;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.LivingEntity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.WeakHashMap;

public final class GearSteps {
    private static final Map<LivingEntity, GearSteps> WEARERS = new WeakHashMap<>();
    private static final List<SoundEvent> SOUNDS = new ArrayList<>();
    static {
        for (int i = 1; i <= 24; i++) {
            SOUNDS.add(SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(
                    LesRaisinsArmor.MOD_ID, String.format(Locale.ROOT, "gear_%02d", i))));
        }
    }

    private final List<SoundEvent> bag = new ArrayList<>(SOUNDS);
    private final Random random = new Random();
    private int cursor;
    private long lastTick = Long.MIN_VALUE;

    GearSteps() {
        Collections.shuffle(bag, random);
    }

    public static void play(LivingEntity entity) {
        if (!entity.level().isClientSide || !entity.onGround() || entity.isSilent() || entity.isSpectator()
                || entity.isInWater() || entity.isPassenger() || StepSilenceRules.shouldSilence(entity)) {
            return;
        }
        float volume = scaledVolume(AbilityCache.entry(entity).gearVolume(), ClientConfig.gearVolumePercent.get());
        if (volume <= 0) {
            return;
        }
        GearSteps steps = WEARERS.computeIfAbsent(entity, ignored -> new GearSteps());
        long now = entity.level().getGameTime();
        if (steps.lastTick == now) {
            return;
        }
        steps.lastTick = now;
        entity.level().playLocalSound(entity.getX(), entity.getY(), entity.getZ(), steps.next(),
                entity.getSoundSource(), volume * steps.random.nextFloat(0.9F, 1.1F),
                steps.random.nextFloat(0.95F, 1.05F), false);
    }

    static float scaledVolume(float base, int percent) {
        return base * percent / 100F;
    }

    SoundEvent next() {
        if (cursor == bag.size()) {
            SoundEvent last = bag.getLast();
            Collections.shuffle(bag, random);
            if (last == bag.getFirst()) {
                Collections.swap(bag, 0, random.nextInt(1, bag.size()));
            }
            cursor = 0;
        }
        return bag.get(cursor++);
    }
}
