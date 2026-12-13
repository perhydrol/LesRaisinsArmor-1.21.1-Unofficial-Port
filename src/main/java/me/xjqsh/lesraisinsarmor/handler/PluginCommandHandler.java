package me.xjqsh.lesraisinsarmor.handler;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import io.netty.buffer.Unpooled;
import me.xjqsh.lesraisinsarmor.LesRaisinsArmor;
import me.xjqsh.lesraisinsarmor.armor.ArmorSlots;
import me.xjqsh.lesraisinsarmor.component.EffectStates;
import me.xjqsh.lesraisinsarmor.component.InstalledPlugin;
import me.xjqsh.lesraisinsarmor.component.InstalledPlugins;
import me.xjqsh.lesraisinsarmor.data.ArmorDataMaps;
import me.xjqsh.lesraisinsarmor.data.ArmorDefinition;
import me.xjqsh.lesraisinsarmor.data.ModRegistries;
import me.xjqsh.lesraisinsarmor.data.PluginDefinition;
import me.xjqsh.lesraisinsarmor.effect.EffectTypes;
import me.xjqsh.lesraisinsarmor.init.ModDataComponents;
import me.xjqsh.lesraisinsarmor.init.ModItems;
import me.xjqsh.lesraisinsarmor.item.LrArmorItem;
import me.xjqsh.lesraisinsarmor.plugin.PluginService;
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
import net.neoforged.neoforge.network.connection.ConnectionType;

import java.util.List;

/**
 * Command adapter. Parsing and messages live here; compatibility, item movement and refresh are
 * delegated to {@link PluginService} and {@link me.xjqsh.lesraisinsarmor.equipment.EquipmentService}.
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
                .then(Commands.literal("replace")
                        .then(Commands.argument("armor_slot", StringArgumentType.word())
                                .suggests((context, builder) -> SharedSuggestionProvider.suggest(ARMOR_SLOT_NAMES, builder))
                                .then(Commands.argument("plugin_slot", StringArgumentType.word())
                                        .executes(PluginCommandHandler::replace))))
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
        ArmorItem.Type armorSlot = armorSlot(context);
        if (player == null || armorSlot == null) {
            return fail(context, "Player command with a known armor slot only");
        }
        return report(context, PluginService.install(player, armorSlot,
                StringArgumentType.getString(context, "plugin_slot")));
    }

    private static int replace(CommandContext<CommandSourceStack> context) {
        ServerPlayer player = context.getSource().getPlayer();
        ArmorItem.Type armorSlot = armorSlot(context);
        if (player == null || armorSlot == null) {
            return fail(context, "Player command with a known armor slot only");
        }
        return report(context, PluginService.replace(player, armorSlot,
                StringArgumentType.getString(context, "plugin_slot")));
    }

    private static int remove(CommandContext<CommandSourceStack> context) {
        ServerPlayer player = context.getSource().getPlayer();
        ArmorItem.Type armorSlot = armorSlot(context);
        if (player == null || armorSlot == null) {
            return fail(context, "Player command with a known armor slot only");
        }
        return report(context, PluginService.remove(player, armorSlot,
                StringArgumentType.getString(context, "plugin_slot")));
    }

    private static int list(CommandContext<CommandSourceStack> context) {
        ServerPlayer player = context.getSource().getPlayer();
        ArmorItem.Type armorSlot = armorSlot(context);
        if (player == null || armorSlot == null) {
            return fail(context, "Player command with a known armor slot only");
        }
        List<PluginService.ListEntry> entries = PluginService.list(player, armorSlot);
        if (entries.isEmpty()) {
            context.getSource().sendSuccess(() -> Component.literal(
                    armorSlot.getName() + " has no installed plugins"), false);
            return 1;
        }
        for (PluginService.ListEntry entry : entries) {
            String status = entry.validation().ok() ? "" : " [" + entry.validation().display() + "]";
            context.getSource().sendSuccess(() -> Component.literal(
                    entry.plugin().slot() + ": " + entry.plugin().copyStack().getHoverName().getString() + status),
                    false);
        }
        return 1;
    }

    private static int info(CommandContext<CommandSourceStack> context) {
        ServerPlayer player = context.getSource().getPlayer();
        ArmorItem.Type armorSlot = armorSlot(context);
        if (player == null || armorSlot == null) {
            return fail(context, "Player command with a known armor slot only");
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
                        + " plugin_slots=" + definition.pluginSlots()
                        + " effects=" + definition.effects()
                        + " plugin_whitelist=" + definition.pluginWhitelist()
                        .map(list -> list.toString()).orElse("all")), false);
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
        var resolved = EffectTypes.resolve(definition.effect());
        String effect = resolved.result().map(Object::toString)
                .orElseGet(() -> "invalid: " + resolved.error().map(error -> error.message()).orElse("unknown"));
        context.getSource().sendSuccess(() -> Component.literal(
                "behavior=" + definition.behavior()
                        + " params=" + definition.params()
                        + " slots=" + definition.compatibleSlots()
                        + " suits=" + definition.compatibleSuits()
                        + " parts=" + definition.compatibleParts()
                        + " effect=" + effect), false);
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
        int suitDefinitions = context.getSource().getServer().registryAccess()
                .registryOrThrow(ModRegistries.SUIT).size();
        int finalArmorItems = armorItems;
        int finalArmorDefinitions = armorDefinitions;
        int finalPluginDefinitions = pluginDefinitions;
        int finalMissing = missing;
        int finalSuitDefinitions = suitDefinitions;
        context.getSource().sendSuccess(() -> Component.literal(
                "armor_items=" + finalArmorItems
                        + " armor_definitions=" + finalArmorDefinitions
                        + " plugin_definitions=" + finalPluginDefinitions
                        + " suit_definitions=" + finalSuitDefinitions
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
                    .decorator(context.getSource().getServer().registryAccess(), ConnectionType.OTHER)
                    .apply(Unpooled.buffer());
            InstalledPlugins.STREAM_CODEC.encode(buffer, value);
            InstalledPlugins network = InstalledPlugins.STREAM_CODEC.decode(buffer);
            buffer.release();

            InstalledPlugin first = value.entries().get(0);
            ItemStack detached = first.copyStack();
            detached.set(ModDataComponents.EFFECT_STATES.get(), EffectStates.EMPTY);
            boolean isolated = !ItemStack.isSameItemSameComponents(first.copyStack(), detached);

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

            EffectStates states = EffectStates.EMPTY.withCooldown("rescue", 1234L);
            Tag stateTag = EffectStates.CODEC.encodeStart(ops, states).getOrThrow();
            EffectStates decodedStates = EffectStates.CODEC.parse(ops, stateTag).getOrThrow();
            boolean stateRoundTrip = decodedStates.equals(states)
                    && decodedStates.isOnCooldown("rescue", 1000L)
                    && !decodedStates.isOnCooldown("rescue", 1234L);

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
            armorStack.set(ModDataComponents.EFFECT_STATES.get(), states);
            Tag armorTag = ItemStack.CODEC.encodeStart(ops, armorStack).getOrThrow();
            ItemStack armorPersisted = ItemStack.CODEC.parse(ops, armorTag).getOrThrow();
            boolean armorComponentPersisted = same(value,
                    armorPersisted.getOrDefault(ModDataComponents.INSTALLED_PLUGINS.get(), InstalledPlugins.EMPTY))
                    && states.equals(armorPersisted.getOrDefault(ModDataComponents.EFFECT_STATES.get(),
                            EffectStates.EMPTY));

            RegistryFriendlyByteBuf armorBuffer = RegistryFriendlyByteBuf
                    .decorator(context.getSource().getServer().registryAccess(), ConnectionType.OTHER)
                    .apply(Unpooled.buffer());
            ItemStack.STREAM_CODEC.encode(armorBuffer, armorStack);
            ItemStack armorNetwork = ItemStack.STREAM_CODEC.decode(armorBuffer);
            armorBuffer.release();
            boolean armorComponentNetwork = same(value,
                    armorNetwork.getOrDefault(ModDataComponents.INSTALLED_PLUGINS.get(), InstalledPlugins.EMPTY))
                    && states.equals(armorNetwork.getOrDefault(ModDataComponents.EFFECT_STATES.get(),
                            EffectStates.EMPTY));

            boolean passed = persistence && networkRoundTrip && isolated && nestedRejected && limitRejected
                    && stateRoundTrip && armorStats && armorComponentPersisted && armorComponentNetwork;
            boolean finalNestedRejected = nestedRejected;
            boolean finalLimitRejected = limitRejected;
            context.getSource().sendSuccess(() -> Component.literal(
                    "persist=" + persistence
                            + " network=" + networkRoundTrip
                            + " copy_isolated=" + isolated
                            + " state_roundtrip=" + stateRoundTrip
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
            if (!a.equals(b)) {
                return false;
            }
        }
        return true;
    }

    private static ArmorItem.Type armorSlot(CommandContext<CommandSourceStack> context) {
        return ArmorSlots.byName(StringArgumentType.getString(context, "armor_slot")).orElse(null);
    }

    private static int report(CommandContext<CommandSourceStack> context, PluginService.Result result) {
        if (result.success()) {
            context.getSource().sendSuccess(() -> Component.literal(result.message()), true);
            return 1;
        }
        context.getSource().sendFailure(Component.literal(result.message()));
        return 0;
    }

    private static int fail(CommandContext<CommandSourceStack> context, String message) {
        context.getSource().sendFailure(Component.literal(message));
        return 0;
    }
}
