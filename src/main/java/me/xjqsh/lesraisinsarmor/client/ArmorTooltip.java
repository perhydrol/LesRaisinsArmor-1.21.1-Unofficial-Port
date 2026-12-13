package me.xjqsh.lesraisinsarmor.client;

import me.xjqsh.lesraisinsarmor.armor.ArmorSlots;
import me.xjqsh.lesraisinsarmor.data.SuitId;
import me.xjqsh.lesraisinsarmor.equipment.EquipmentResolver;
import me.xjqsh.lesraisinsarmor.equipment.EquipmentSnapshot;
import me.xjqsh.lesraisinsarmor.equipment.MinecraftEquipmentDefinitions;
import me.xjqsh.lesraisinsarmor.equipment.PlayerEquipmentReader;
import me.xjqsh.lesraisinsarmor.item.LrArmorItem;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.util.List;

/**
 * Client-only tooltip body. It consumes the same synchronized definitions as the server resolver
 * and never reads server runtime state.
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
        String suitRaw = item.getSuitIdf();
        ResourceLocation suitId = SuitId.tryParse(suitRaw);
        if (suitId == null) {
            return;
        }
        EquipmentSnapshot snapshot = EquipmentResolver.resolve(
                PlayerEquipmentReader.read(player),
                new MinecraftEquipmentDefinitions(player.level().registryAccess()));
        int count = snapshot.suitPartCount(suitId);
        int required = snapshot.suit(suitId).map(status -> status.requiredCount()).orElse(4);
        Component title = Component.translatable("tooltip.lramrmor.suit",
                Component.translatable("suit.lrarmor." + suitRaw),
                Component.literal(String.format("(%d/%d)", count, required)))
                .withStyle(ChatFormatting.GRAY);
        lines.add(title);

        boolean equipped = stack.equals(player.getItemBySlot(item.getEquipmentSlot()));
        for (ArmorItem.Type slot : ArmorSlots.HUMANOID) {
            MutableComponent part = Component.translatable("item.lrarmor." + suitRaw + "_" + slot.getName());
            boolean sameSuit = snapshot.piece(slot)
                    .map(piece -> piece.suitId().equals(suitId))
                    .orElse(false);
            part.withStyle(equipped && sameSuit ? ChatFormatting.GREEN : ChatFormatting.GRAY);
            lines.add(part);
        }
    }
}
