package me.xjqsh.lesraisinsarmor.handler;

import me.xjqsh.lesraisinsarmor.LesRaisinsArmor;
import me.xjqsh.lesraisinsarmor.armor.ArmorSlots;
import me.xjqsh.lesraisinsarmor.component.InstalledPlugin;
import me.xjqsh.lesraisinsarmor.component.InstalledPlugins;
import me.xjqsh.lesraisinsarmor.config.CommonConfig;
import me.xjqsh.lesraisinsarmor.data.ArmorDataMaps;
import me.xjqsh.lesraisinsarmor.data.ArmorDefinition;
import me.xjqsh.lesraisinsarmor.data.PluginDefinition;
import me.xjqsh.lesraisinsarmor.init.ModDataComponents;
import me.xjqsh.lesraisinsarmor.item.LrArmorItem;
import me.xjqsh.lesraisinsarmor.plugin.PluginBehaviors;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingEquipmentChangeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.registries.datamaps.DataMapsUpdatedEvent;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Applies and re-applies the dynamic attribute contributions of armor and installed plugins.
 * The desired set is rebuilt from the current definitions and compared with the applied set, so
 * repeated refreshes do not remove and re-add unchanged modifiers (important for max-health
 * modifiers) and a changed definition replaces exactly the old contribution.
 */
@EventBusSubscriber(modid = LesRaisinsArmor.MOD_ID)
public final class ArmorAttributeHandler {
    private static final Map<Player, Map<ResourceLocation, Contribution>> APPLIED = new WeakHashMap<>();

    private ArmorAttributeHandler() {
    }

    @SubscribeEvent
    public static void onEquipmentChange(LivingEquipmentChangeEvent event) {
        if (event.getEntity() instanceof Player player && !player.level().isClientSide()) {
            refresh(player);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (!player.level().isClientSide() && player.tickCount % 20 == 0) {
            refresh(player);
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!event.getEntity().level().isClientSide()) {
            refresh(event.getEntity());
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        APPLIED.remove(event.getEntity());
    }

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        APPLIED.remove(event.getOriginal());
        if (!event.getEntity().level().isClientSide()) {
            refresh(event.getEntity());
        }
    }

    @SubscribeEvent
    public static void onDataMapsUpdated(DataMapsUpdatedEvent event) {
        if (event.getCause() != DataMapsUpdatedEvent.UpdateCause.SERVER_RELOAD
                || !event.getRegistryKey().equals(Registries.ITEM)) {
            return;
        }
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) {
            return;
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            refresh(player);
        }
    }

    public static void refresh(Player player) {
        if (player.level().isClientSide()) {
            return;
        }
        Map<ResourceLocation, Contribution> desired = collectDesired(player);
        Map<ResourceLocation, Contribution> previous = APPLIED.getOrDefault(player, Map.of());

        previous.forEach((id, contribution) -> {
            if (!contribution.equals(desired.get(id))) {
                removeModifier(player, contribution.attribute(), id);
            }
        });
        desired.forEach((id, contribution) -> {
            if (!contribution.equals(previous.get(id))) {
                addModifier(player, contribution.attribute(), contribution.modifier());
            }
        });

        if (desired.isEmpty()) {
            APPLIED.remove(player);
        } else {
            APPLIED.put(player, desired);
        }
    }

    private static Map<ResourceLocation, Contribution> collectDesired(Player player) {
        Map<ResourceLocation, Contribution> desired = new HashMap<>();
        if (!CommonConfig.enableArmorAttribute.get()) {
            return desired;
        }
        for (EquipmentSlot slot : ArmorSlots.EQUIPMENT) {
            ItemStack stack = player.getItemBySlot(slot);
            if (!(stack.getItem() instanceof LrArmorItem armor)) {
                continue;
            }
            ItemAttributeModifiers modifiers = armor.getDefaultAttributeModifiers(stack);
            modifiers.forEach(slot, (attribute, modifier) ->
                    desired.put(modifier.id(), new Contribution(attribute, modifier)));
            collectPlugins(armor, stack, desired);
        }
        return desired;
    }

    private static void collectPlugins(LrArmorItem armor, ItemStack stack,
            Map<ResourceLocation, Contribution> desired) {
        ArmorDefinition armorDefinition = ArmorDataMaps.armor(stack);
        if (armorDefinition == null) {
            return;
        }
        InstalledPlugins installedPlugins = stack.getOrDefault(
                ModDataComponents.INSTALLED_PLUGINS.get(), InstalledPlugins.EMPTY);
        for (InstalledPlugin installed : installedPlugins.entries()) {
            if (!armorDefinition.pluginSlots().contains(installed.slot())) {
                continue;
            }
            PluginDefinition pluginDefinition = ArmorDataMaps.plugin(installed.stack());
            if (pluginDefinition == null
                    || !pluginDefinition.appliesTo(armorDefinition, installed.slot())) {
                continue;
            }
            for (PluginBehaviors.AttributeContribution contribution : PluginBehaviors.attributeModifiers(
                    installed, pluginDefinition, armorDefinition, armor)) {
                desired.put(contribution.modifier().id(),
                        new Contribution(contribution.attribute(), contribution.modifier()));
            }
        }
    }

    private static void addModifier(Player player, Holder<Attribute> attribute, AttributeModifier modifier) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance != null) {
            instance.addTransientModifier(modifier);
        }
    }

    private static void removeModifier(Player player, Holder<Attribute> attribute, ResourceLocation id) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance != null) {
            instance.removeModifier(id);
        }
    }

    private record Contribution(Holder<Attribute> attribute, AttributeModifier modifier) {
    }
}
