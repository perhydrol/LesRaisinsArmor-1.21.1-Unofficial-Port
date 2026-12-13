package me.xjqsh.lesraisinsarmor.equipment;

import me.xjqsh.lesraisinsarmor.effect.EffectContribution;
import me.xjqsh.lesraisinsarmor.effect.EffectSource;
import me.xjqsh.lesraisinsarmor.effect.ResolvedEffect;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * The single scan-source selection rule shared by the server transaction, the derived ability
 * cache and the client HUD. Contributions are already ordered by their stable key; the first scan
 * wins, matching the server's historical request and commit behavior. Never infer a source from the
 * largest radius.
 */
public record ScanAbility(EffectSource source, ResolvedEffect.Scan effect) {
    @Nullable
    public static ScanAbility first(List<EffectContribution> contributions) {
        if (contributions == null) {
            return null;
        }
        for (EffectContribution contribution : contributions) {
            if (contribution != null && contribution.effect() instanceof ResolvedEffect.Scan scan) {
                return new ScanAbility(contribution.source(), scan);
            }
        }
        return null;
    }

    public String stableKey() {
        return this.source.stableKey();
    }

    /**
     * Mirrors the server durability gate. A stack with exactly the cost left is not usable because
     * the commit would damage it to its maximum. Creative and unbreakable stacks are exempt.
     */
    public static boolean hasDurability(LivingEntity entity, ItemStack stack, int cost) {
        if (stack.isEmpty()) {
            return false;
        }
        boolean free = entity instanceof Player player && player.getAbilities().instabuild
                || stack.has(DataComponents.UNBREAKABLE);
        return hasDurability(stack.getMaxDamage(), stack.getDamageValue(), cost, free);
    }

    /** Pure durability rule used by the server commit and the HUD. */
    public static boolean hasDurability(int maxDamage, int damageValue, int cost, boolean free) {
        if (cost < 0) {
            return false;
        }
        if (free) {
            return true;
        }
        return maxDamage > 0 && maxDamage - damageValue > cost;
    }
}
