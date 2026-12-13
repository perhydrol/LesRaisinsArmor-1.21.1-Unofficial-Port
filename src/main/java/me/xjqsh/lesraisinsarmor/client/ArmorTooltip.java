package me.xjqsh.lesraisinsarmor.client;

import me.xjqsh.lesraisinsarmor.armor.ArmorSlots;
import me.xjqsh.lesraisinsarmor.item.LrArmorItem;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.util.List;

/**
 * Client-only tooltip body. Keeping it here prevents the common item class from linking against
 * client-only Minecraft types on a dedicated server.
 */
@OnlyIn(Dist.CLIENT)
public final class ArmorTooltip {
    private ArmorTooltip() {
    }

    public static void append(LrArmorItem item, ItemStack stack, List<Component> lines) {
        Player player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        Component title = Component.translatable("tooltip.lramrmor.suit",
                Component.translatable("suit.lrarmor." + item.getSuitIdf()),
                Component.literal(String.format("(%d/4)", item.getSuitCount(player, stack))))
                .withStyle(ChatFormatting.GRAY);
        lines.add(title);

        boolean equipped = stack.equals(player.getItemBySlot(item.getEquipmentSlot()));
        for (ArmorItem.Type slot : ArmorSlots.HUMANOID) {
            MutableComponent part = Component.translatable(
                    "item.lrarmor." + item.getSuitIdf() + "_" + slot.getName());
            part.withStyle(equipped && item.isPartEquipped(player, slot)
                    ? ChatFormatting.GREEN
                    : ChatFormatting.GRAY);
            lines.add(part);
        }
    }
}
