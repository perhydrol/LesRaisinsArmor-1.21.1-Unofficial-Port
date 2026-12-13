package me.xjqsh.lesraisinsarmor.handler;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import io.netty.buffer.Unpooled;
import me.xjqsh.lesraisinsarmor.LesRaisinsArmor;
import me.xjqsh.lesraisinsarmor.armor.ArmorSlots;
import me.xjqsh.lesraisinsarmor.component.InstalledPlugin;
import me.xjqsh.lesraisinsarmor.component.InstalledPlugins;
import me.xjqsh.lesraisinsarmor.data.ArmorDataMaps;
import me.xjqsh.lesraisinsarmor.data.ArmorDefinition;
import me.xjqsh.lesraisinsarmor.data.PluginDefinition;
import me.xjqsh.lesraisinsarmor.init.ModDataComponents;
import me.xjqsh.lesraisinsarmor.init.ModItems;
import me.xjqsh.lesraisinsarmor.item.LrArmorItem;
import me.xjqsh.lesraisinsarmor.plugin.PluginBehaviors;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.List;

/**
 * Server-authoritative install/remove commands. They validate the menu-free equivalent of the
 * future container operation: armor identity, slot, compatibility, occupancy and inventory space.
 * Client-side code never supplies item copies or computed values.
 */
@EventBusSubscriber(modid = LesRaisinsArmor.MOD_ID)
public final class PluginCommandHandler {
    private static final List<String> ARMOR_SLOT_NAMES = ArmorSlots.HUMANOID.stream()
            .map(ArmorItem.Type::getName)
            .toList();

    private PluginCommandHandler() {
    }

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("lrarmor")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("install")
                        .then(Commands.argument("armor_slot", StringArgumentType.word())
                                .suggests((context, builder) -> SharedSuggestionProvider.suggest(ARMOR_SLOT_NAMES, builder))
                                .then(Commands.argument("plugin_slot", StringArgumentType.word())
                                        .executes(PluginCommandHandler::install))))
                .then(Commands.literal("remove")
                        .then(Commands.argument("armor_slot", StringArgumentType.word())
                                .suggests((context, builder) -> SharedSuggestionProvider.suggest(ARMOR_SLOT_NAMES, builder))
                                .then(Commands.argument("plugin_slot", StringArgumentType.word())
                                        .executes(PluginCommandHandler::remove))))
                .then(Commands.literal("list")
                        .then(Commands.argument("armor_slot", StringArgumentType.word())
                                .suggests((context, builder) -> SharedSuggestionProvider.suggest(ARMOR_SLOT_NAMES, builder))
                                .executes(PluginCommandHandler::list)))
                .then(Commands.literal("info")
                        .then(Commands.argument("armor_slot", StringArgumentType.word())
                                .suggests((context, builder) -> SharedSuggestionProvider.suggest(ARMOR_SLOT_NAMES, builder))
                                .executes(PluginCommandHandler::info)))
                .then(Commands.literal("plugininfo")
                        .executes(PluginCommandHandler::pluginInfo))
                .then(Commands.literal("dump")
                        .executes(PluginCommandHandler::dump))
                .then(Commands.literal("selftest")
                        .executes(PluginCommandHandler::selfTest)));
    }

    private static int install(CommandContext<CommandSourceStack> context) {
        ServerPlayer player = context.getSource().getPlayer();
        if (player == null) {
            return fail(context, "Player command only");
        }
        ArmorItem.Type armorSlot = armorSlot(context);
        String pluginSlot = StringArgumentType.getString(context, "plugin_slot");
        if (armorSlot == null) {
            return fail(context, "Unknown armor slot");
        }

        ItemStack armorStack = player.getItemBySlot(armorSlot.getSlot());
        if (!(armorStack.getItem() instanceof LrArmorItem)) {
            return fail(context, "No mod armor in " + armorSlot.getName());
        }
        ArmorDefinition armorDefinition = ArmorDataMaps.armor(armorStack);
        if (armorDefinition == null) {
            return fail(context, "Armor definition is not loaded");
        }
        if (!armorDefinition.pluginSlots().contains(pluginSlot)) {
            return fail(context, "Armor has no plugin slot " + pluginSlot);
        }

        ItemStack held = player.getMainHandItem();
        PluginDefinition pluginDefinition = ArmorDataMaps.plugin(held);
        if (pluginDefinition == null) {
            return fail(context, "The main hand item is not a plugin");
        }
        if (!pluginDefinition.appliesTo(armorDefinition, pluginSlot)) {
            return fail(context, "Plugin is not compatible with this armor");
        }
        if (!PluginBehaviors.supports(pluginDefinition.behavior())) {
            return fail(context, "Unsupported plugin behavior " + pluginDefinition.behavior());
        }

        InstalledPlugins current = armorStack.getOrDefault(
                ModDataComponents.INSTALLED_PLUGINS.get(), InstalledPlugins.EMPTY);
        if (current.has(pluginSlot)) {
            return fail(context, "Plugin slot " + pluginSlot + " is occupied");
        }
        if (current.entries().size() >= InstalledPlugins.MAX_ENTRIES) {
            return fail(context, "Installed plugin limit reached");
        }

        InstalledPlugins updated = current.with(InstalledPlugin.of(pluginSlot, held));
        ItemStack updatedArmor = armorStack.copy();
        updatedArmor.set(ModDataComponents.INSTALLED_PLUGINS.get(), updated);
        player.setItemSlot(armorSlot.getSlot(), updatedArmor);
        held.shrink(1);
        ArmorAttributeHandler.refresh(player);
        context.getSource().sendSuccess(() -> Component.literal(
                "Installed " + pluginSlot + " into " + armorSlot.getName()), true);
        return 1;
    }

    private static int remove(CommandContext<CommandSourceStack> context) {
        ServerPlayer player = context.getSource().getPlayer();
        if (player == null) {
            return fail(context, "Player command only");
        }
        ArmorItem.Type armorSlot = armorSlot(context);
        String pluginSlot = StringArgumentType.getString(context, "plugin_slot");
        if (armorSlot == null) {
            return fail(context, "Unknown armor slot");
        }

        ItemStack armorStack = player.getItemBySlot(armorSlot.getSlot());
        if (!(armorStack.getItem() instanceof LrArmorItem)) {
            return fail(context, "No mod armor in " + armorSlot.getName());
        }
        InstalledPlugins current = armorStack.getOrDefault(
                ModDataComponents.INSTALLED_PLUGINS.get(), InstalledPlugins.EMPTY);
        InstalledPlugin installed = current.get(pluginSlot).orElse(null);
        if (installed == null) {
            return fail(context, "Plugin slot " + pluginSlot + " is empty");
        }
        if (!canFit(player, installed.stack())) {
            return fail(context, "Inventory has no room for the plugin");
        }

        if (!player.getInventory().add(installed.stack().copy())) {
            return fail(context, "Inventory rejected the plugin");
        }
        InstalledPlugins updated = current.without(pluginSlot);
        ItemStack updatedArmor = armorStack.copy();
        if (updated.entries().isEmpty()) {
            updatedArmor.remove(ModDataComponents.INSTALLED_PLUGINS.get());
        } else {
            updatedArmor.set(ModDataComponents.INSTALLED_PLUGINS.get(), updated);
        }
        player.setItemSlot(armorSlot.getSlot(), updatedArmor);
        ArmorAttributeHandler.refresh(player);
        context.getSource().sendSuccess(() -> Component.literal(
                "Removed " + pluginSlot + " from " + armorSlot.getName()), true);
        return 1;
    }

    private static int list(CommandContext<CommandSourceStack> context) {
        ServerPlayer player = context.getSource().getPlayer();
        if (player == null) {
            return fail(context, "Player command only");
        }
        ArmorItem.Type armorSlot = armorSlot(context);
        if (armorSlot == null) {
            return fail(context, "Unknown armor slot");
        }
        ItemStack armorStack = player.getItemBySlot(armorSlot.getSlot());
        InstalledPlugins current = armorStack.getOrDefault(
                ModDataComponents.INSTALLED_PLUGINS.get(), InstalledPlugins.EMPTY);
        if (current.entries().isEmpty()) {
            context.getSource().sendSuccess(() -> Component.literal(
                    armorSlot.getName() + " has no installed plugins"), false);
            return 1;
        }
        for (InstalledPlugin installed : current.entries()) {
            context.getSource().sendSuccess(() -> Component.literal(
                    installed.slot() + ": " + installed.stack().getHoverName().getString()), false);
        }
        return 1;
    }

    private static int info(CommandContext<CommandSourceStack> context) {
        ServerPlayer player = context.getSource().getPlayer();
        if (player == null) {
            return fail(context, "Player command only");
        }
        ArmorItem.Type armorSlot = armorSlot(context);
        if (armorSlot == null) {
            return fail(context, "Unknown armor slot");
        }
        ItemStack armorStack = player.getItemBySlot(armorSlot.getSlot());
        ArmorDefinition definition = ArmorDataMaps.armor(armorStack);
        if (definition == null) {
            return fail(context, "No armor definition loaded for "
                    + BuiltInRegistries.ITEM.getKey(armorStack.getItem()));
        }
        String sound = definition.equipSound().unwrapKey()
                .map(key -> key.location().toString()).orElse("unknown");
        context.getSource().sendSuccess(() -> Component.literal(
                "suit=" + definition.suit()
                        + " slot=" + definition.slot().getName()
                        + " defense=" + definition.defense()
                        + " toughness=" + definition.toughness()
                        + " knockback=" + definition.knockbackResistance()
                        + " enchant=" + definition.enchantmentValue()
                        + " durability=" + definition.maxDurability()
                        + " sound=" + sound
                        + " plugin_slots=" + definition.pluginSlots()), false);
        return list(context);
    }

    private static int pluginInfo(CommandContext<CommandSourceStack> context) {
        ServerPlayer player = context.getSource().getPlayer();
        if (player == null) {
            return fail(context, "Player command only");
        }
        ItemStack held = player.getMainHandItem();
        PluginDefinition definition = ArmorDataMaps.plugin(held);
        if (definition == null) {
            return fail(context, "The main hand item is not a plugin");
        }
        context.getSource().sendSuccess(() -> Component.literal(
                "behavior=" + definition.behavior()
                        + " params=" + definition.params()
                        + " slots=" + definition.compatibleSlots()
                        + " suits=" + definition.compatibleSuits()
                        + " parts=" + definition.compatibleParts()), false);
        return 1;
    }

    private static int dump(CommandContext<CommandSourceStack> context) {
        int armorItems = 0;
        int armorDefinitions = 0;
        int missing = 0;
        for (Item item : BuiltInRegistries.ITEM) {
            if (item instanceof LrArmorItem armor) {
                armorItems++;
                if (ArmorDataMaps.armor(armor) != null) {
                    armorDefinitions++;
                } else {
                    missing++;
                }
            }
        }
        int pluginDefinitions = 0;
        for (Item item : BuiltInRegistries.ITEM) {
            if (ArmorDataMaps.plugin(item) != null) {
                pluginDefinitions++;
            }
        }
        int finalArmorItems = armorItems;
        int finalArmorDefinitions = armorDefinitions;
        int finalPluginDefinitions = pluginDefinitions;
        int finalMissing = missing;
        context.getSource().sendSuccess(() -> Component.literal(
                "armor_items=" + finalArmorItems
                        + " armor_definitions=" + finalArmorDefinitions
                        + " plugin_definitions=" + finalPluginDefinitions
                        + " missing=" + finalMissing), false);
        return missing == 0 ? 1 : 0;
    }

    private static int selfTest(CommandContext<CommandSourceStack> context) {
        try {
            ItemStack pluginStack = new ItemStack(ModItems.TEST_PLUGIN.get());
            InstalledPlugins value = new InstalledPlugins(List.of(InstalledPlugin.of("main", pluginStack)));

            var ops = context.getSource().getServer().registryAccess()
                    .createSerializationContext(NbtOps.INSTANCE);
            Tag encoded = InstalledPlugins.CODEC.encodeStart(ops, value).getOrThrow();
            InstalledPlugins persisted = InstalledPlugins.CODEC.parse(ops, encoded).getOrThrow();

            RegistryFriendlyByteBuf buffer = RegistryFriendlyByteBuf
                    .decorator(context.getSource().getServer().registryAccess())
                    .apply(Unpooled.buffer());
            InstalledPlugins.STREAM_CODEC.encode(buffer, value);
            InstalledPlugins network = InstalledPlugins.STREAM_CODEC.decode(buffer);
            buffer.release();

            boolean nestedRejected;
            try {
                ItemStack nestedStack = pluginStack.copy();
                nestedStack.set(ModDataComponents.INSTALLED_PLUGINS.get(), value);
                new InstalledPlugin("main", nestedStack);
                nestedRejected = false;
            } catch (IllegalArgumentException exception) {
                nestedRejected = true;
            }

            boolean limitRejected;
            try {
                List<InstalledPlugin> tooMany = new java.util.ArrayList<>();
                for (int i = 0; i <= InstalledPlugins.MAX_ENTRIES; i++) {
                    tooMany.add(InstalledPlugin.of("slot" + i, pluginStack));
                }
                new InstalledPlugins(tooMany);
                limitRejected = false;
            } catch (IllegalArgumentException exception) {
                limitRejected = true;
            }

            boolean persistence = same(value, persisted);
            boolean networkRoundTrip = same(value, network);

            Item medical = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(
                    LesRaisinsArmor.MOD_ID, "medical_chestplate"));
            ItemStack armorStack = new ItemStack(medical);
            boolean armorStats = armorStack.getMaxDamage() == 192
                    && armorStack.getEnchantmentValue() == 16
                    && armorStack.isDamageableItem()
                    && ArmorDataMaps.armor(armorStack) != null;
            armorStack.set(ModDataComponents.INSTALLED_PLUGINS.get(), value);
            Tag armorTag = ItemStack.CODEC.encodeStart(ops, armorStack).getOrThrow();
            ItemStack armorPersisted = ItemStack.CODEC.parse(ops, armorTag).getOrThrow();
            boolean armorComponentPersisted = same(value,
                    armorPersisted.getOrDefault(ModDataComponents.INSTALLED_PLUGINS.get(), InstalledPlugins.EMPTY));

            RegistryFriendlyByteBuf armorBuffer = RegistryFriendlyByteBuf
                    .decorator(context.getSource().getServer().registryAccess())
                    .apply(Unpooled.buffer());
            ItemStack.STREAM_CODEC.encode(armorBuffer, armorStack);
            ItemStack armorNetwork = ItemStack.STREAM_CODEC.decode(armorBuffer);
            armorBuffer.release();
            boolean armorComponentNetwork = same(value,
                    armorNetwork.getOrDefault(ModDataComponents.INSTALLED_PLUGINS.get(), InstalledPlugins.EMPTY));

            boolean passed = persistence && networkRoundTrip && nestedRejected && limitRejected
                    && armorStats && armorComponentPersisted && armorComponentNetwork;
            boolean finalNestedRejected = nestedRejected;
            boolean finalLimitRejected = limitRejected;
            context.getSource().sendSuccess(() -> Component.literal(
                    "persist=" + persistence
                            + " network=" + networkRoundTrip
                            + " nested_rejected=" + finalNestedRejected
                            + " limit_rejected=" + finalLimitRejected
                            + " armor_stats=" + armorStats
                            + " armor_component_persist=" + armorComponentPersisted
                            + " armor_component_network=" + armorComponentNetwork), false);
            return passed ? 1 : 0;
        } catch (RuntimeException exception) {
            context.getSource().sendFailure(Component.literal(
                    "selftest failed: " + exception));
            return 0;
        }
    }

    private static boolean same(InstalledPlugins left, InstalledPlugins right) {
        if (left.entries().size() != right.entries().size()) {
            return false;
        }
        for (int i = 0; i < left.entries().size(); i++) {
            InstalledPlugin a = left.entries().get(i);
            InstalledPlugin b = right.entries().get(i);
            if (!a.slot().equals(b.slot())
                    || !ItemStack.isSameItemSameComponents(a.stack(), b.stack())) {
                return false;
            }
        }
        return true;
    }

    private static ArmorItem.Type armorSlot(CommandContext<CommandSourceStack> context) {
        return ArmorSlots.byName(StringArgumentType.getString(context, "armor_slot")).orElse(null);
    }

    private static int fail(CommandContext<CommandSourceStack> context, String message) {
        context.getSource().sendFailure(Component.literal(message));
        return 0;
    }

    private static boolean canFit(ServerPlayer player, ItemStack stack) {
        for (ItemStack slot : player.getInventory().items) {
            if (slot.isEmpty()) {
                return true;
            }
            if (ItemStack.isSameItemSameComponents(slot, stack)
                    && slot.getCount() + stack.getCount() <= slot.getMaxStackSize()) {
                return true;
            }
        }
        for (ItemStack slot : player.getInventory().offhand) {
            if (slot.isEmpty()) {
                return true;
            }
            if (ItemStack.isSameItemSameComponents(slot, stack)
                    && slot.getCount() + stack.getCount() <= slot.getMaxStackSize()) {
                return true;
            }
        }
        return false;
    }
}
