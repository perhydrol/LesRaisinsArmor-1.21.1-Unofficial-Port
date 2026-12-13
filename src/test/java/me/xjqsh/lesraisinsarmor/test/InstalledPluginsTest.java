package me.xjqsh.lesraisinsarmor.test;

import me.xjqsh.lesraisinsarmor.component.EffectStates;
import me.xjqsh.lesraisinsarmor.component.InstalledPlugin;
import me.xjqsh.lesraisinsarmor.component.InstalledPlugins;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InstalledPluginsTest {
    @Test
    void snapshotCopiesTheStackAndKeepsCustomName() {
        ItemStack original = new ItemStack(Items.STONE);
        original.set(DataComponents.CUSTOM_NAME, Component.literal("named"));
        InstalledPlugin plugin = InstalledPlugin.of("main", original);
        original.set(DataComponents.CUSTOM_NAME, Component.literal("mutated"));

        ItemStack restored = plugin.copyStack();
        assertEquals("named", restored.getHoverName().getString());
        restored.set(DataComponents.CUSTOM_NAME, Component.literal("detached"));
        assertEquals("named", plugin.copyStack().getHoverName().getString());
    }

    @Test
    void occupiedSlotRequiresExplicitReplacement() {
        InstalledPlugins plugins = InstalledPlugins.EMPTY
                .with(InstalledPlugin.of("main", new ItemStack(Items.STONE)));
        assertThrows(IllegalArgumentException.class,
                () -> plugins.with(InstalledPlugin.of("main", new ItemStack(Items.DIRT))));
        InstalledPlugins replaced = plugins.withReplaced(InstalledPlugin.of("main", new ItemStack(Items.DIRT)));
        assertEquals(1, replaced.entries().size());
        assertTrue(replaced.get("main").orElseThrow().matchesItem(TestDefinitions.id("minecraft", "dirt")));
    }

    @Test
    void samePluginCanBeInstalledInTwoDifferentSlots() {
        ItemStack stack = new ItemStack(Items.STONE);
        InstalledPlugins plugins = InstalledPlugins.EMPTY
                .with(InstalledPlugin.of("main", stack))
                .with(InstalledPlugin.of("aux", stack));
        assertEquals(2, plugins.entries().size());
    }

    @Test
    void removingOneSlotPreservesTheOtherEntry() {
        InstalledPlugins plugins = new InstalledPlugins(List.of(
                InstalledPlugin.of("main", new ItemStack(Items.STONE)),
                InstalledPlugin.of("aux", new ItemStack(Items.DIRT))));
        InstalledPlugins remaining = plugins.without("main");
        assertEquals(1, remaining.entries().size());
        assertFalse(remaining.has("main"));
        assertTrue(remaining.has("aux"));
    }

    @Test
    void pluginStateTravelsWithTheSnapshot() {
        InstalledPlugin plugin = InstalledPlugin.of("main", new ItemStack(Items.STONE))
                .withEffectStates(EffectStates.EMPTY.withCooldown("plugin/rescue", 500));
        InstalledPlugin restored = new InstalledPlugin("main", plugin.copyStack());
        assertEquals(plugin, restored);
        assertTrue(restored.effectStates().isOnCooldown("plugin/rescue", 400));
        assertFalse(restored.effectStates().isOnCooldown("plugin/rescue", 500));
    }

    @Test
    void installThenRemoveRestoresTheOriginalSnapshot() {
        ItemStack named = new ItemStack(Items.STONE);
        named.set(DataComponents.CUSTOM_NAME, Component.literal("installed"));
        InstalledPlugin original = InstalledPlugin.of("main", named);
        InstalledPlugins installed = InstalledPlugins.EMPTY.with(original);
        InstalledPlugins removed = installed.without("main");
        assertTrue(removed.isEmpty());
        InstalledPlugins reinstalled = removed.with(installed.entries().get(0));
        assertTrue(original.equals(reinstalled.entries().get(0)));
        assertEquals("installed", reinstalled.entries().get(0).copyStack().getHoverName().getString());
    }
}
