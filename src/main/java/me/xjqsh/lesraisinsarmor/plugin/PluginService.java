package me.xjqsh.lesraisinsarmor.plugin;

import me.xjqsh.lesraisinsarmor.component.InstalledPlugin;
import me.xjqsh.lesraisinsarmor.component.InstalledPlugins;
import me.xjqsh.lesraisinsarmor.component.PluginAccess;
import me.xjqsh.lesraisinsarmor.data.ArmorDataMaps;
import me.xjqsh.lesraisinsarmor.data.ArmorDefinition;
import me.xjqsh.lesraisinsarmor.data.PluginDefinition;
import me.xjqsh.lesraisinsarmor.equipment.EquipmentService;
import me.xjqsh.lesraisinsarmor.equipment.PluginValidation;
import me.xjqsh.lesraisinsarmor.equipment.PluginValidator;
import me.xjqsh.lesraisinsarmor.init.ModDataComponents;
import me.xjqsh.lesraisinsarmor.handler.EquipmentLifecycle;
import me.xjqsh.lesraisinsarmor.item.LrArmorItem;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Server-authoritative install/remove/replace transactions. Validation and item movement happen
 * here; commands only parse arguments and print the result. Every mutation prepares a complete
 * replacement armor stack before consuming or adding an item.
 */
public final class PluginService {
    public record Result(boolean success, String message) {
        public static Result ok(String message) {
            return new Result(true, message);
        }

        public static Result fail(String message) {
            return new Result(false, message);
        }
    }

    public record ListEntry(InstalledPlugin plugin, PluginValidation validation) {
    }

    private PluginService() {
    }

    public static Result install(Player player, ArmorItem.Type armorSlot, String pluginSlot) {
        if (player.level().isClientSide()) {
            return Result.fail("Server-side player only");
        }
        ItemStack armorStack = player.getItemBySlot(armorSlot.getSlot());
        ItemStack held = player.getMainHandItem();
        if (held.isEmpty()) {
            return Result.fail("The main hand is empty");
        }
        InstalledPlugins current = PluginAccess.read(armorStack);
        if (current.has(pluginSlot)) {
            return Result.fail("Plugin slot " + pluginSlot + " is occupied");
        }
        Result validation = validateNewPlugin(player, armorSlot, pluginSlot, armorStack, held);
        if (!validation.success()) {
            return validation;
        }
        ArmorDefinition armor = ArmorDataMaps.armor(armorStack);
        if (current.entries().size() >= armor.pluginCapacity()) {
            return Result.fail("Armor plugin capacity reached");
        }

        InstalledPlugin snapshot = createSnapshot(pluginSlot, held);
        if (snapshot == null) {
            return Result.fail("The held plugin contains an invalid nested plugin component");
        }
        InstalledPlugins updated = current.with(snapshot);
        ItemStack updatedArmor = PluginAccess.withPlugins(armorStack, updated);
        player.setItemSlot(armorSlot.getSlot(), updatedArmor);
        held.shrink(1);
        EquipmentLifecycle.commitEquipmentChange(player);
        return Result.ok("Installed " + pluginSlot + " into " + armorSlot.getName());
    }

    /**
     * Explicit replacement transaction. The previous plugin must fit in the inventory before the
     * new plugin is consumed, keeping the total item count unchanged.
     */
    public static Result replace(Player player, ArmorItem.Type armorSlot, String pluginSlot) {
        if (player.level().isClientSide()) {
            return Result.fail("Server-side player only");
        }
        ItemStack armorStack = player.getItemBySlot(armorSlot.getSlot());
        ItemStack held = player.getMainHandItem();
        if (held.isEmpty()) {
            return Result.fail("The main hand is empty");
        }
        InstalledPlugins current = PluginAccess.read(armorStack);
        InstalledPlugin previous = current.get(pluginSlot).orElse(null);
        if (previous == null) {
            return Result.fail("Plugin slot " + pluginSlot + " is empty");
        }
        Result validation = validateNewPlugin(player, armorSlot, pluginSlot, armorStack, held);
        if (!validation.success()) {
            return validation;
        }
        if (!PluginInventory.canFit(player.getInventory().items, player.getInventory().offhand,
                previous.copyStack())) {
            return Result.fail("Inventory has no room for the replaced plugin");
        }
        InstalledPlugin snapshot = createSnapshot(pluginSlot, held);
        if (snapshot == null) {
            return Result.fail("The held plugin contains an invalid nested plugin component");
        }
        if (!player.getInventory().add(previous.copyStack())) {
            return Result.fail("Inventory rejected the replaced plugin");
        }
        InstalledPlugins updated = current.withReplaced(snapshot);
        ItemStack updatedArmor = PluginAccess.withPlugins(armorStack, updated);
        player.setItemSlot(armorSlot.getSlot(), updatedArmor);
        held.shrink(1);
        EquipmentLifecycle.commitEquipmentChange(player);
        return Result.ok("Replaced " + pluginSlot + " in " + armorSlot.getName());
    }

    public static Result remove(Player player, ArmorItem.Type armorSlot, String pluginSlot) {
        if (player.level().isClientSide()) {
            return Result.fail("Server-side player only");
        }
        ItemStack armorStack = player.getItemBySlot(armorSlot.getSlot());
        InstalledPlugins current = PluginAccess.read(armorStack);
        InstalledPlugin installed = current.get(pluginSlot).orElse(null);
        if (installed == null) {
            return Result.fail("Plugin slot " + pluginSlot + " is empty");
        }
        ItemStack plugin = installed.copyStack();
        if (!PluginInventory.canFit(player.getInventory().items, player.getInventory().offhand, plugin)) {
            return Result.fail("Inventory has no room for the plugin");
        }
        if (!player.getInventory().add(plugin)) {
            return Result.fail("Inventory rejected the plugin");
        }
        InstalledPlugins updated = current.without(pluginSlot);
        ItemStack updatedArmor = PluginAccess.withPlugins(armorStack, updated);
        player.setItemSlot(armorSlot.getSlot(), updatedArmor);
        EquipmentLifecycle.commitEquipmentChange(player);
        return Result.ok("Removed " + pluginSlot + " from " + armorSlot.getName());
    }

    public static List<ListEntry> list(Player player, ArmorItem.Type armorSlot) {
        ItemStack armorStack = player.getItemBySlot(armorSlot.getSlot());
        ArmorDefinition armor = ArmorDataMaps.armor(armorStack);
        InstalledPlugins installed = PluginAccess.read(armorStack);
        List<ListEntry> result = new ArrayList<>(installed.entries().size());
        var definitions = EquipmentService.definitions(player.level());
        for (InstalledPlugin plugin : installed.entries()) {
            PluginDefinition definition = BuiltInRegistries.ITEM.getHolder(plugin.itemId())
                    .map(item -> ArmorDataMaps.plugin(item)).orElse(null);
            PluginValidation validation = PluginValidator.validate(armor, plugin.slot(), definition,
                    plugin.itemId(), definitions);
            result.add(new ListEntry(plugin, validation));
        }
        return result;
    }

    private static Result validateNewPlugin(Player player, ArmorItem.Type armorSlot, String pluginSlot,
            ItemStack armorStack, ItemStack held) {
        if (!(armorStack.getItem() instanceof LrArmorItem)) {
            return Result.fail("No mod armor in " + armorSlot.getName());
        }
        ArmorDefinition armor = ArmorDataMaps.armor(armorStack);
        PluginDefinition definition = ArmorDataMaps.plugin(held);
        PluginValidation validation = PluginValidator.validate(armor, pluginSlot, definition,
                BuiltInRegistries.ITEM.getKey(held.getItem()), EquipmentService.definitions(player.level()));
        if (!validation.ok()) {
            return Result.fail(validation.display());
        }
        if (held.has(ModDataComponents.INSTALLED_PLUGINS.get())) {
            return Result.fail("A plugin cannot contain installed plugins");
        }
        return Result.ok("");
    }

    private static InstalledPlugin createSnapshot(String pluginSlot, ItemStack held) {
        try {
            return InstalledPlugin.of(pluginSlot, held);
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }
}
