package me.xjqsh.lesraisinsarmor.equipment;

import com.mojang.datafixers.util.Pair;
import me.xjqsh.lesraisinsarmor.LesRaisinsArmor;
import me.xjqsh.lesraisinsarmor.component.EffectStates;
import me.xjqsh.lesraisinsarmor.component.InstalledPlugin;
import me.xjqsh.lesraisinsarmor.component.InstalledPlugins;
import me.xjqsh.lesraisinsarmor.component.PluginAccess;
import me.xjqsh.lesraisinsarmor.data.ArmorDataMaps;
import me.xjqsh.lesraisinsarmor.data.ArmorDefinition;
import me.xjqsh.lesraisinsarmor.effect.EffectSource;
import me.xjqsh.lesraisinsarmor.init.ModDataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ClientboundSetEquipmentPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;
import java.util.function.UnaryOperator;

/**
 * Reads and writes cooldown-style runtime state on the item that owns the effect. Writes always
 * re-read the live armor stack, verify the source identity and merge into the latest component
 * value, so a stale snapshot can never overwrite a replacement item.
 *
 * <p>The live stack is mutated in place rather than replaced through {@code setItemSlot}. This is
 * required for Touhou Little Maid: replacing the slot fires {@code MaidEquipEvent} on every
 * cooldown write. The equipment packet and the player inventory menu are refreshed explicitly for
 * tracking clients and the owner's UI.</p>
 */
public final class EffectStateService {
    public static final String EXPOSURE_STATE_KEY = "exposure";

    private EffectStateService() {
    }

    public static boolean isOnCooldown(LivingEntity entity, EffectSource source) {
        long now = entity.level().getGameTime();
        return read(entity, source).map(states -> states.isOnCooldown(source.stateKey(), now)).orElse(false);
    }

    public static boolean setCooldown(LivingEntity entity, EffectSource source, int ticks) {
        if (ticks <= 0) {
            return true;
        }
        if (entity.level().isClientSide()) {
            return false;
        }
        long end = entity.level().getGameTime() + Math.min(ticks, EffectStates.MAX_COOLDOWN_TICKS);
        try {
            return update(entity, source, states -> states.withCooldown(source.stateKey(), end));
        } catch (IllegalArgumentException exception) {
            LesRaisinsArmor.LOGGER.warn(
                    "Could not persist effect state for {}: {}", source.stableKey(), exception.getMessage());
            return false;
        }
    }

    /** Extends an exposure deadline without shortening an existing longer deadline. */
    public static boolean setExposure(LivingEntity entity, EffectSource source, int ticks) {
        if (ticks <= 0 || entity.level().isClientSide()) {
            return false;
        }
        long end = entity.level().getGameTime() + Math.min(ticks, EffectStates.MAX_COOLDOWN_TICKS);
        try {
            return update(entity, source, states -> {
                Long previous = states.cooldowns().get(source.stateKey());
                long deadline = previous == null ? end : Math.max(previous, end);
                return states.withCooldown(source.stateKey(), deadline);
            });
        } catch (IllegalArgumentException exception) {
            LesRaisinsArmor.LOGGER.warn(
                    "Could not persist exposure for {}: {}", source.stableKey(), exception.getMessage());
            return false;
        }
    }

    /** Reads the exposure deadline shared by a suit carrier. Zero means not exposed. */
    public static long exposureUntil(LivingEntity entity) {
        long now = entity.level().getGameTime();
        long end = 0L;
        for (EquipmentSlot slot : me.xjqsh.lesraisinsarmor.armor.ArmorSlots.EQUIPMENT) {
            ItemStack stack = entity.getItemBySlot(slot);
            if (stack.isEmpty()) {
                continue;
            }
            EffectStates states = stack.getOrDefault(ModDataComponents.EFFECT_STATES.get(), EffectStates.EMPTY);
            Long value = states.cooldowns().get("suit/" + EXPOSURE_STATE_KEY);
            if (value != null && value > now) {
                end = Math.max(end, value);
            }
        }
        return end;
    }

    public static Optional<EffectStates> read(LivingEntity entity, EffectSource source) {
        return read(entity, source, null);
    }

    /**
     * Read-only state lookup with an optional already-resolved snapshot. The client loadout view
     * passes its cached snapshot so suit ownership checks do not parse equipment again on every
     * HUD tick. Server writes never use a caller-provided snapshot.
     */
    public static Optional<EffectStates> read(LivingEntity entity, EffectSource source,
            @Nullable EquipmentSnapshot snapshot) {
        ItemStack stack = ownerStack(entity, source, snapshot);
        if (stack == null) {
            return Optional.empty();
        }
        return Optional.of(stack.getOrDefault(ModDataComponents.EFFECT_STATES.get(), EffectStates.EMPTY));
    }

    public static boolean update(LivingEntity entity, EffectSource source, UnaryOperator<EffectStates> update) {
        if (entity.level().isClientSide()) {
            return false;
        }
        ItemStack armorStack = entity.getItemBySlot(source.armorSlot().getSlot());
        if (armorStack.isEmpty()) {
            return false;
        }
        return switch (source) {
            case EffectSource.Innate innate -> updateArmorState(entity, innate.armorSlot(), armorStack,
                    innate.armorItem(), update);
            case EffectSource.Suit suit -> updateSuitState(entity, suit, armorStack, update);
            case EffectSource.Plugin plugin -> updatePluginState(entity, plugin, armorStack, update);
        };
    }

    private static boolean updateArmorState(LivingEntity entity, net.minecraft.world.item.ArmorItem.Type slot,
            ItemStack armorStack, ResourceLocation expectedItem, UnaryOperator<EffectStates> update) {
        if (!expectedItem.equals(BuiltInRegistries.ITEM.getKey(armorStack.getItem()))) {
            return false;
        }
        EffectStates current = armorStack.getOrDefault(ModDataComponents.EFFECT_STATES.get(), EffectStates.EMPTY)
                .pruned(entity.level().getGameTime());
        EffectStates next = update.apply(current);
        if (next.equals(current)) {
            return true;
        }
        writeStates(entity, slot.getSlot(), armorStack, next);
        return true;
    }

    private static boolean updateSuitState(LivingEntity entity, EffectSource.Suit suit, ItemStack armorStack,
            UnaryOperator<EffectStates> update) {
        EquipmentSnapshot snapshot = EquipmentService.snapshot(entity);
        EquipmentSnapshot.SuitStatus status = snapshot.suit(suit.suit()).orElse(null);
        if (status == null || !status.contributes() || status.carrierSlot() != suit.armorSlot()) {
            return false;
        }
        ArmorDefinition definition = ArmorDataMaps.armor(armorStack);
        if (definition == null || !status.definition().accepts(status.suitId(), suit.armorSlot(),
                definition.suitId())) {
            return false;
        }
        return updateArmorState(entity, suit.armorSlot(), armorStack,
                BuiltInRegistries.ITEM.getKey(armorStack.getItem()), update);
    }

    private static boolean updatePluginState(LivingEntity entity, EffectSource.Plugin plugin, ItemStack armorStack,
            UnaryOperator<EffectStates> update) {
        if (!plugin.armorItem().equals(BuiltInRegistries.ITEM.getKey(armorStack.getItem()))) {
            return false;
        }
        InstalledPlugins installed = PluginAccess.read(armorStack);
        InstalledPlugin installedPlugin = installed.get(plugin.pluginSlot()).orElse(null);
        if (installedPlugin == null || !installedPlugin.matchesItem(plugin.pluginItem())) {
            return false;
        }
        EffectStates current = installedPlugin.effectStates().pruned(entity.level().getGameTime());
        EffectStates next = update.apply(current);
        if (next.equals(current)) {
            return true;
        }
        InstalledPlugins updatedPlugins = installed.withReplaced(installedPlugin.withEffectStates(next));
        PluginAccess.writeInPlace(armorStack, updatedPlugins);
        syncStack(entity, plugin.armorSlot().getSlot(), armorStack);
        return true;
    }

    private static void writeStates(LivingEntity entity, EquipmentSlot slot, ItemStack stack, EffectStates next) {
        if (next.isEmpty()) {
            stack.remove(ModDataComponents.EFFECT_STATES.get());
        } else {
            stack.set(ModDataComponents.EFFECT_STATES.get(), next);
        }
        syncStack(entity, slot, stack);
    }

    /**
     * Sends the changed stack to tracking clients and lets the owner's inventory menu detect the
     * slot change. It intentionally does not call {@code setItemSlot}, so no equip event is fired.
     */
    private static void syncStack(LivingEntity entity, EquipmentSlot slot, ItemStack stack) {
        if (!(entity.level() instanceof ServerLevel level)) {
            return;
        }
        level.getChunkSource().broadcast(entity,
                new ClientboundSetEquipmentPacket(entity.getId(), List.of(Pair.of(slot, stack.copy()))));
        if (entity instanceof ServerPlayer player) {
            player.inventoryMenu.broadcastChanges();
            if (player.containerMenu != player.inventoryMenu) {
                player.containerMenu.broadcastChanges();
            }
        }
    }

    @Nullable
    private static ItemStack ownerStack(LivingEntity entity, EffectSource source,
            @Nullable EquipmentSnapshot snapshot) {
        ItemStack armorStack = entity.getItemBySlot(source.armorSlot().getSlot());
        if (armorStack.isEmpty()) {
            return null;
        }
        return switch (source) {
            case EffectSource.Innate innate -> innate.armorItem()
                    .equals(BuiltInRegistries.ITEM.getKey(armorStack.getItem())) ? armorStack : null;
            case EffectSource.Suit suit -> {
                ArmorDefinition definition = ArmorDataMaps.armor(armorStack);
                EquipmentSnapshot current = snapshot != null ? snapshot : EquipmentService.snapshot(entity);
                EquipmentSnapshot.SuitStatus status = current.suit(suit.suit()).orElse(null);
                yield definition != null && status != null && status.contributes()
                        && status.carrierSlot() == suit.armorSlot()
                        && status.definition().accepts(status.suitId(), suit.armorSlot(), definition.suitId())
                        ? armorStack : null;
            }
            case EffectSource.Plugin plugin -> {
                if (!plugin.armorItem().equals(BuiltInRegistries.ITEM.getKey(armorStack.getItem()))) {
                    yield null;
                }
                InstalledPlugins installed = PluginAccess.read(armorStack);
                InstalledPlugin installedPlugin = installed.get(plugin.pluginSlot()).orElse(null);
                yield installedPlugin != null && installedPlugin.matchesItem(plugin.pluginItem())
                        ? installedPlugin.copyStack() : null;
            }
        };
    }
}
