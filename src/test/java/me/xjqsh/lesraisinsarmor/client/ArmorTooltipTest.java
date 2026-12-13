package me.xjqsh.lesraisinsarmor.client;

import me.xjqsh.lesraisinsarmor.armor.ArmorSlots;
import me.xjqsh.lesraisinsarmor.data.SuitDefinition;
import me.xjqsh.lesraisinsarmor.equipment.EquipmentResolver;
import me.xjqsh.lesraisinsarmor.equipment.EquipmentSnapshot;
import me.xjqsh.lesraisinsarmor.equipment.LivingEquipmentReader;
import me.xjqsh.lesraisinsarmor.equipment.RawArmor;
import me.xjqsh.lesraisinsarmor.test.TestDefinitions;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.items.SlotItemHandler;
import net.neoforged.neoforge.items.wrapper.EntityArmorInvWrapper;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

class ArmorTooltipTest {
    private final ItemStack boots = new ItemStack(Items.IRON_BOOTS);
    private final ItemStack[] pieces = {boots, new ItemStack(Items.IRON_LEGGINGS),
            new ItemStack(Items.IRON_CHESTPLATE), new ItemStack(Items.IRON_HELMET)};
    private final EntityArmorInvWrapper armor = new EntityArmorInvWrapper(null) {
        @Override
        public ItemStack getStackInSlot(int index) {
            return pieces[index];
        }
    };
    private final Slot maidSlot = new SlotItemHandler(armor, 0, 0, 0);
    private final EquipmentSnapshot player = new EquipmentSnapshot(List.of(), List.of(), List.of());
    private final EquipmentSnapshot maid = new EquipmentSnapshot(List.of(), List.of(), List.of());

    @Test
    void removingMaidHelmetOverridesEvenACompletePlayerSuit() {
        TestDefinitions definitions = new TestDefinitions().suit("iron",
                SuitDefinition.simple(ArmorSlots.HUMANOID, ArmorItem.Type.CHESTPLATE, List.of()));
        for (ArmorItem.Type type : ArmorSlots.HUMANOID) {
            definitions.armor("iron_" + type.getName(), "iron", type, List.of(), List.of());
        }
        var suit = TestDefinitions.id("iron");
        EquipmentSnapshot full = ArmorTooltip.hoveredSnapshot(maidSlot, ItemStack.EMPTY, boots, player,
                source -> resolveIron(source, definitions));
        assertTrue(full.suit(suit).orElseThrow().contributes());
        pieces[3] = ItemStack.EMPTY;
        EquipmentSnapshot partial = ArmorTooltip.hoveredSnapshot(maidSlot, ItemStack.EMPTY, boots, full,
                source -> resolveIron(source, definitions));
        assertEquals(3, partial.suitPartCount(suit));
        assertFalse(partial.suit(suit).orElseThrow().contributes());
    }

    private static EquipmentSnapshot resolveIron(EntityArmorInvWrapper source, TestDefinitions definitions) {
        var raw = LivingEquipmentReader.readSlots(part -> source.getStackInSlot(part.getIndex()));
        // TestDefinitions registers fixtures in the mod namespace.
        return EquipmentResolver.resolve(raw.stream().map(piece -> new RawArmor(piece.slot(),
                TestDefinitions.id(piece.itemId().getPath()), piece.plugins())).toList(), definitions);
    }

    @Test
    void maidSlotAlwaysUsesItsOwnWrapperEvenWithMatchingPlayerItem() {
        assertSame(maid, ArmorTooltip.hoveredSnapshot(maidSlot, ItemStack.EMPTY, boots.copy(), player, source -> {
            assertSame(armor, source);
            return maid;
        }));
        assertSame(maid, ArmorTooltip.hoveredSnapshot(maidSlot, ItemStack.EMPTY, boots, null, source -> maid));
    }

    @Test
    void playerInventoryAndCarriedCopiesRemainPlayerOwned() {
        Slot inventory = new Slot(new SimpleContainer(boots.copy()), 0, 0, 0);
        assertSame(player, ArmorTooltip.hoveredSnapshot(inventory, ItemStack.EMPTY, boots, player, source -> fail()));
        ItemStack carried = boots.copy();
        assertSame(player, ArmorTooltip.hoveredSnapshot(maidSlot, carried, carried, player, source -> fail()));
    }

    @Test
    void unrelatedRequestsHaveNoProgress() {
        assertNull(ArmorTooltip.hoveredSnapshot(maidSlot, ItemStack.EMPTY, new ItemStack(Items.GOLDEN_BOOTS),
                player, source -> fail()));
    }
}
