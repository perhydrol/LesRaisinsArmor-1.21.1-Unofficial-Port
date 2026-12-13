package me.xjqsh.lesraisinsarmor.equipment;

import me.xjqsh.lesraisinsarmor.LesRaisinsArmor;
import me.xjqsh.lesraisinsarmor.component.EffectStates;
import me.xjqsh.lesraisinsarmor.component.InstalledPlugin;
import me.xjqsh.lesraisinsarmor.component.InstalledPlugins;
import me.xjqsh.lesraisinsarmor.data.ArmorDataMaps;
import me.xjqsh.lesraisinsarmor.data.ArmorDefinition;
import me.xjqsh.lesraisinsarmor.effect.EffectSource;
import me.xjqsh.lesraisinsarmor.init.ModDataComponents;
import me.xjqsh.lesraisinsarmor.component.PluginAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;
import java.util.function.UnaryOperator;

/**
 * Reads and writes cooldown-style runtime state on the item that owns the effect. Writes always
 * re-read the live armor stack, verify the source identity and merge into the latest component
 * value, so a stale snapshot can never overwrite a replacement item.
 */
public final class EffectStateService {
    private EffectStateService() {
    }

    public static boolean isOnCooldown(ServerPlayer player, EffectSource source) {
        long now = player.level().getGameTime();
        return read(player, source).map(states -> states.isOnCooldown(source.stateKey(), now)).orElse(false);
    }

    public static boolean setCooldown(ServerPlayer player, EffectSource source, int ticks) {
        if (ticks <= 0) {
            return true;
        }
        long end = player.level().getGameTime() + Math.min(ticks, EffectStates.MAX_COOLDOWN_TICKS);
        try {
            return update(player, source, states -> states.withCooldown(source.stateKey(), end));
        } catch (IllegalArgumentException exception) {
            LesRaisinsArmor.LOGGER.warn(
                    "Could not persist effect state for {}: {}", source.stableKey(), exception.getMessage());
            return false;
        }
    }

    public static Optional<EffectStates> read(ServerPlayer player, EffectSource source) {
        ItemStack stack = ownerStack(player, source);
        if (stack == null) {
            return Optional.empty();
        }
        return Optional.of(stack.getOrDefault(ModDataComponents.EFFECT_STATES.get(), EffectStates.EMPTY));
    }

    public static boolean update(ServerPlayer player, EffectSource source, UnaryOperator<EffectStates> update) {
        ItemStack armorStack = player.getItemBySlot(source.armorSlot().getSlot());
        if (armorStack.isEmpty()) {
            return false;
        }
        return switch (source) {
            case EffectSource.Innate innate -> updateArmorState(player, innate.armorSlot(), armorStack,
                    innate.armorItem(), update);
            case EffectSource.Suit suit -> updateSuitState(player, suit, armorStack, update);
            case EffectSource.Plugin plugin -> updatePluginState(player, plugin, armorStack, update);
        };
    }

    private static boolean updateArmorState(ServerPlayer player, net.minecraft.world.item.ArmorItem.Type slot,
            ItemStack armorStack, ResourceLocation expectedItem, UnaryOperator<EffectStates> update) {
        if (!expectedItem.equals(BuiltInRegistries.ITEM.getKey(armorStack.getItem()))) {
            return false;
        }
        EffectStates current = armorStack.getOrDefault(ModDataComponents.EFFECT_STATES.get(), EffectStates.EMPTY)
                .pruned(player.level().getGameTime());
        EffectStates next = update.apply(current);
        if (next.equals(current)) {
            return true;
        }
        ItemStack updated = armorStack.copy();
        if (next.isEmpty()) {
            updated.remove(ModDataComponents.EFFECT_STATES.get());
        } else {
            updated.set(ModDataComponents.EFFECT_STATES.get(), next);
        }
        player.setItemSlot(slot.getSlot(), updated);
        return true;
    }

    private static boolean updateSuitState(ServerPlayer player, EffectSource.Suit suit, ItemStack armorStack,
            UnaryOperator<EffectStates> update) {
        ArmorDefinition definition = ArmorDataMaps.armor(armorStack);
        if (definition == null || !definition.suitId().equals(suit.suit())) {
            return false;
        }
        return updateArmorState(player, suit.armorSlot(), armorStack,
                BuiltInRegistries.ITEM.getKey(armorStack.getItem()), update);
    }

    private static boolean updatePluginState(ServerPlayer player, EffectSource.Plugin plugin, ItemStack armorStack,
            UnaryOperator<EffectStates> update) {
        if (!plugin.armorItem().equals(BuiltInRegistries.ITEM.getKey(armorStack.getItem()))) {
            return false;
        }
        InstalledPlugins installed = PluginAccess.read(armorStack);
        InstalledPlugin installedPlugin = installed.get(plugin.pluginSlot()).orElse(null);
        if (installedPlugin == null || !installedPlugin.matchesItem(plugin.pluginItem())) {
            return false;
        }
        EffectStates current = installedPlugin.effectStates().pruned(player.level().getGameTime());
        EffectStates next = update.apply(current);
        if (next.equals(current)) {
            return true;
        }
        InstalledPlugins updatedPlugins = installed.withReplaced(installedPlugin.withEffectStates(next));
        ItemStack updatedArmor = PluginAccess.withPlugins(armorStack, updatedPlugins);
        if (ItemStack.matches(updatedArmor, armorStack)) {
            return true;
        }
        player.setItemSlot(plugin.armorSlot().getSlot(), updatedArmor);
        return true;
    }

    @Nullable
    private static ItemStack ownerStack(ServerPlayer player, EffectSource source) {
        ItemStack armorStack = player.getItemBySlot(source.armorSlot().getSlot());
        if (armorStack.isEmpty()) {
            return null;
        }
        return switch (source) {
            case EffectSource.Innate innate -> innate.armorItem()
                    .equals(BuiltInRegistries.ITEM.getKey(armorStack.getItem())) ? armorStack : null;
            case EffectSource.Suit suit -> {
                ArmorDefinition definition = ArmorDataMaps.armor(armorStack);
                yield definition != null && definition.suitId().equals(suit.suit()) ? armorStack : null;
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
