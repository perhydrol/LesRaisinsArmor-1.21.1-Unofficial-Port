package me.xjqsh.lesraisinsarmor.client.equipment;

import me.xjqsh.lesraisinsarmor.component.InstalledPlugin;
import me.xjqsh.lesraisinsarmor.component.InstalledPlugins;
import me.xjqsh.lesraisinsarmor.init.ModDataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ClientEquipmentViewTest {
    private static final List<ItemStack> EMPTY = List.of(
            ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY);

    @Test
    void emptyEquipmentStaysStable() {
        assertEquals(ClientEquipmentView.captureStamps(EMPTY), ClientEquipmentView.captureStamps(EMPTY));
    }

    @Test
    void componentChangeOnTheSameItemChangesTheFingerprint() {
        ItemStack plain = new ItemStack(Items.DIAMOND_HELMET);
        ItemStack withPlugin = new ItemStack(Items.DIAMOND_HELMET);
        InstalledPlugins plugins = InstalledPlugins.EMPTY
                .with(InstalledPlugin.of("main", new ItemStack(Items.STONE)));
        withPlugin.set(ModDataComponents.INSTALLED_PLUGINS.get(), plugins);
        List<ItemStack> before = replaceHelmet(plain);
        List<ItemStack> after = replaceHelmet(withPlugin);

        assertNotEquals(ClientEquipmentView.captureStamps(before), ClientEquipmentView.captureStamps(after));
    }

    @Test
    void emptyingAnOccupiedSlotChangesTheFingerprint() {
        assertNotEquals(ClientEquipmentView.captureStamps(EMPTY),
                ClientEquipmentView.captureStamps(replaceHelmet(new ItemStack(Items.DIAMOND_HELMET))));
    }

    @Test
    void swappingAnItemBackMatchesTheOriginalAndDiffersFromTheIntermediateState() {
        var original = ClientEquipmentView.captureStamps(replaceHelmet(new ItemStack(Items.DIAMOND_HELMET)));
        var intermediate = ClientEquipmentView.captureStamps(replaceHelmet(new ItemStack(Items.IRON_HELMET)));
        var swappedBack = ClientEquipmentView.captureStamps(replaceHelmet(new ItemStack(Items.DIAMOND_HELMET)));

        assertNotEquals(original, intermediate);
        assertNotEquals(intermediate, swappedBack);
        assertEquals(original, swappedBack);
    }

    @Test
    void movingTheSameItemToAnotherSlotChangesTheFingerprint() {
        var helmet = ClientEquipmentView.captureStamps(replaceHelmet(new ItemStack(Items.DIAMOND_HELMET)));
        var chestplate = ClientEquipmentView.captureStamps(List.of(
                ItemStack.EMPTY, new ItemStack(Items.DIAMOND_CHESTPLATE),
                ItemStack.EMPTY, ItemStack.EMPTY));

        assertNotEquals(helmet, chestplate);
    }

    @Test
    void slotCountMustMatchTheHumanoidArmorSlots() {
        assertThrows(IllegalArgumentException.class, () -> ClientEquipmentView.captureStamps(List.of()));
        assertFalse(ClientEquipmentView.captureStamps(EMPTY).isEmpty());
    }

    private static List<ItemStack> replaceHelmet(ItemStack helmet) {
        return List.of(helmet, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY);
    }
}
