package me.xjqsh.lesraisinsarmor.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import me.xjqsh.lesraisinsarmor.client.CreativeSearchResults;
import me.xjqsh.lesraisinsarmor.item.LrArmorItem;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;

@Mixin(CreativeModeInventoryScreen.class)
public abstract class CreativeSearchMixin {
    @ModifyExpressionValue(
            method = "refreshSearchResults",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/searchtree/SearchTree;search(Ljava/lang/String;)Ljava/util/List;"))
    private List<ItemStack> lrarmor$uniqueArmorHits(List<ItemStack> hits) {
        return CreativeSearchResults.uniqueReferences(hits, stack -> stack.getItem() instanceof LrArmorItem);
    }
}
