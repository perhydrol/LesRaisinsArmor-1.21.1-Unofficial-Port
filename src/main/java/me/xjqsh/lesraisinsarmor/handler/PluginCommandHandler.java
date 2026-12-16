package me.xjqsh.lesraisinsarmor.handler;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import me.xjqsh.lesraisinsarmor.LesRaisinsArmor;
import me.xjqsh.lesraisinsarmor.armor.ArmorSlots;
import me.xjqsh.lesraisinsarmor.data.ArmorDataMaps;
import me.xjqsh.lesraisinsarmor.data.ArmorDefinition;
import me.xjqsh.lesraisinsarmor.data.ModRegistries;
import me.xjqsh.lesraisinsarmor.data.PluginDefinition;
import me.xjqsh.lesraisinsarmor.effect.EffectTypes;
import me.xjqsh.lesraisinsarmor.item.LrArmorItem;
import me.xjqsh.lesraisinsarmor.plugin.PluginService;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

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
            RuntimeSelfCheck.SerializationResult result = RuntimeSelfCheck.checkSerialization(
                    context.getSource().getServer().registryAccess());
            context.getSource().sendSuccess(() -> Component.literal(
                    "persist=" + result.persistence()
                            + " network=" + result.networkRoundTrip()
                            + " copy_isolated=" + result.copyIsolated()
                            + " state_roundtrip=" + result.stateRoundTrip()
                            + " nested_rejected=" + result.nestedRejected()
                            + " limit_rejected=" + result.limitRejected()
                            + " armor_stats=" + result.armorStats()
                            + " armor_component_persist=" + result.armorComponentPersisted()
                            + " armor_component_network=" + result.armorComponentNetwork()), false);
            return result.passed() ? 1 : 0;
        } catch (RuntimeException exception) {
            context.getSource().sendFailure(Component.literal(
                    "selftest failed: " + exception));
            return 0;
        }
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
