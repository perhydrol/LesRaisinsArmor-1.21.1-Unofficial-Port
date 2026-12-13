package me.xjqsh.lesraisinsarmor.test;

import me.xjqsh.lesraisinsarmor.plugin.PluginInventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PluginInventoryTest {
    @Test
    void emptySlotAcceptsThePlugin() {
        assertTrue(PluginInventory.canFit(List.of(ItemStack.EMPTY), List.of(), new ItemStack(Items.STONE)));
    }

    @Test
    void matchingStackWithRoomAcceptsThePlugin() {
        ItemStack existing = new ItemStack(Items.STONE, 63);
        assertTrue(PluginInventory.canFit(List.of(existing), List.of(), new ItemStack(Items.STONE)));
    }

    @Test
    void fullInventoryRejectsThePlugin() {
        ItemStack full = new ItemStack(Items.STONE, 64);
        assertFalse(PluginInventory.canFit(List.of(full), List.of(full), new ItemStack(Items.STONE)));
    }

    @Test
    void offhandSpaceCounts() {
        ItemStack full = new ItemStack(Items.STONE, 64);
        assertTrue(PluginInventory.canFit(List.of(full), List.of(ItemStack.EMPTY), new ItemStack(Items.STONE)));
    }
}
