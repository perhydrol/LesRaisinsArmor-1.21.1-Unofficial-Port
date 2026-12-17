package me.xjqsh.lesraisinsarmor.gametest.tests;

import me.xjqsh.lesraisinsarmor.LesRaisinsArmor;
import me.xjqsh.lesraisinsarmor.component.EffectStates;
import me.xjqsh.lesraisinsarmor.component.InstalledPlugin;
import me.xjqsh.lesraisinsarmor.component.InstalledPlugins;
import me.xjqsh.lesraisinsarmor.config.CommonConfig;
import me.xjqsh.lesraisinsarmor.data.ModDataMaps;
import me.xjqsh.lesraisinsarmor.data.PluginDefinition;
import me.xjqsh.lesraisinsarmor.effect.EffectTypes;
import me.xjqsh.lesraisinsarmor.equipment.AbilityCache;
import me.xjqsh.lesraisinsarmor.equipment.EquipmentService;
import me.xjqsh.lesraisinsarmor.gametest.GameTestGroup;
import me.xjqsh.lesraisinsarmor.gametest.ModGameTestHelper;
import me.xjqsh.lesraisinsarmor.handler.EquipmentEventHandler;
import me.xjqsh.lesraisinsarmor.handler.EquipmentLifecycle;
import me.xjqsh.lesraisinsarmor.init.ModDataComponents;
import me.xjqsh.lesraisinsarmor.init.ModItems;
import me.xjqsh.lesraisinsarmor.plugin.PluginService;
import me.xjqsh.lesraisinsarmor.runtime.VisibilityTracker;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.event.entity.living.LivingEquipmentChangeEvent;

import java.util.List;
import java.util.Map;

/**
 * Regression for equipment commits made by PluginService. Test-only plugin definitions are
 * installed into the runtime data map for the duration of each test and restored afterwards; no
 * persistent content or save data changes.
 */
@GameTestGroup(path = "equipment")
public class EquipmentCommitTests {
    private static final String ARMOR_ITEM = "attacker_chestplate";
    private static final String PLUGIN_SLOT = "main";

    @GameTest(template = "platform", timeoutTicks = ModGameTestHelper.TEN_SECONDS)
    public static void installReplaceAndRemoveUpdateDerivedAbilitiesImmediately(ModGameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        Map<ResourceKey<Item>, PluginDefinition> plugins = pluginDataMap();
        ResourceKey<Item> pluginKey = itemKey(ModItems.TEST_PLUGIN.get());
        ResourceKey<Item> stickKey = itemKey(Items.STICK);
        PluginDefinition previousPlugin = plugins.get(pluginKey);
        PluginDefinition previousStick = plugins.get(stickKey);
        try {
            plugins.put(pluginKey, visibilityPlugin("0.5", "20", "0.2"));
            plugins.put(stickKey, attributePlugin("minecraft:generic.max_health", "4.0"));
            player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(item(ARMOR_ITEM)));
            helper.assertTrue(AbilityCache.get(player).visibilityNormal() == 1.0D,
                    "plain armor should have neutral visibility");

            player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.TEST_PLUGIN.get(), 2));
            PluginService.Result installed = PluginService.install(player, ArmorItem.Type.CHESTPLATE, PLUGIN_SLOT);
            helper.assertTrue(installed.success(), "install failed: " + installed.message());
            helper.assertTrue(player.getMainHandItem().getCount() == 1, "install should consume one plugin");
            helper.assertTrue(AbilityCache.get(player).visibilityNormal() == 0.5D,
                    "installed plugin should change derived abilities immediately");

            player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.STICK));
            PluginService.Result replaced = PluginService.replace(player, ArmorItem.Type.CHESTPLATE, PLUGIN_SLOT);
            helper.assertTrue(replaced.success(), "replace failed: " + replaced.message());
            helper.assertTrue(player.getMainHandItem().isEmpty(), "replace should consume the held plugin");
            helper.assertTrue(countItem(player, ModItems.TEST_PLUGIN.get()) == 1,
                    "replace should return the previous plugin");
            helper.assertTrue(AbilityCache.get(player).visibilityNormal() == 1.0D,
                    "replaced plugin should restore derived abilities immediately");
            AttributeInstance maxHealth = player.getAttribute(Attributes.MAX_HEALTH);
            helper.assertTrue(maxHealth.getValue() == 26.0D,
                    "replaced attribute plugin should apply its modifier immediately");
            int modifierCount = maxHealth.getModifiers().size();
            EquipmentEventHandler.onEquipmentChange(new LivingEquipmentChangeEvent(player,
                    EquipmentSlot.CHEST, ItemStack.EMPTY, player.getItemBySlot(EquipmentSlot.CHEST)));
            EquipmentService.refresh(player);
            EquipmentService.refresh(player);
            helper.assertTrue(maxHealth.getValue() == 26.0D,
                    "repeated refreshes must not duplicate the plugin attribute");
            helper.assertTrue(maxHealth.getModifiers().size() == modifierCount,
                    "repeated refreshes must not duplicate the plugin attribute");

            PluginService.Result removed = PluginService.remove(player, ArmorItem.Type.CHESTPLATE, PLUGIN_SLOT);
            helper.assertTrue(removed.success(), "remove failed: " + removed.message());
            helper.assertTrue(countItem(player, Items.STICK) == 1, "remove should return the plugin");
            helper.assertTrue(AbilityCache.get(player).visibilityNormal() == 1.0D,
                    "removing the plugin should restore derived abilities immediately");
            helper.assertTrue(maxHealth.getValue() == 22.0D,
                    "removing the attribute plugin should remove its modifier immediately");
        } finally {
            restorePlugin(plugins, pluginKey, previousPlugin);
            restorePlugin(plugins, stickKey, previousStick);
        }
        helper.succeed();
    }

    @GameTest(template = "platform", timeoutTicks = ModGameTestHelper.TEN_SECONDS)
    public static void commitDoesNotResetStillnessAndTheEventReanchorsOnce(ModGameTestHelper helper) {
            Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        Map<ResourceKey<Item>, PluginDefinition> plugins = pluginDataMap();
        ResourceKey<Item> pluginKey = itemKey(ModItems.TEST_PLUGIN.get());
        PluginDefinition previousPlugin = plugins.get(pluginKey);
        try {
            plugins.put(pluginKey, visibilityPlugin("0.5", "20", "0.2"));
            player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(item(ARMOR_ITEM)));
            player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.TEST_PLUGIN.get()));
            PluginService.Result installed = PluginService.install(player, ArmorItem.Type.CHESTPLATE, PLUGIN_SLOT);
            helper.assertTrue(installed.success(), "install failed: " + installed.message());

            player.tickCount = 100;
            VisibilityTracker.tick(player);
            player.tickCount = 120;
            EquipmentLifecycle.commitEquipmentChange(player);
            helper.assertTrue(VisibilityTracker.stillTicks(player) == 20,
                    "commit must not reset the stillness timer");
            player.tickCount = 121;
            EquipmentEventHandler.onEquipmentChange(new LivingEquipmentChangeEvent(player,
                    EquipmentSlot.CHEST, ItemStack.EMPTY, player.getItemBySlot(EquipmentSlot.CHEST)));
            VisibilityTracker.tick(player);
            player.tickCount = 141;
            VisibilityTracker.tick(player);
            helper.assertTrue(VisibilityTracker.stillTicks(player) == 20,
                    "the equipment event should re-anchor stillness once");
        } finally {
            restorePlugin(plugins, pluginKey, previousPlugin);
        }
        helper.succeed();
    }

    @GameTest(template = "platform", timeoutTicks = ModGameTestHelper.TEN_SECONDS)
    public static void ruleSwitchRepairsNonWearerBaseAttributes(ModGameTestHelper helper) {
        boolean original = CommonConfig.enableArmorAttribute.get();
        Zombie zombie = null;
        try {
            CommonConfig.enableArmorAttribute.set(true);
            zombie = new Zombie(helper.getLevel());
            BlockPos pos = helper.absolutePos(BlockPos.ZERO);
            zombie.setPos(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D);
            helper.getLevel().addFreshEntity(zombie);
            zombie.tick();
            AttributeInstance armor = zombie.getAttribute(Attributes.ARMOR);
            helper.assertTrue(armor != null, "zombie should have an armor attribute");
            double baseline = armor.getValue();

            zombie.setItemSlot(EquipmentSlot.CHEST, new ItemStack(item(ARMOR_ITEM)));
            zombie.tick();
            double equipped = armor.getValue();
            helper.assertTrue(equipped > baseline, "mod armor should raise base armor value");

            CommonConfig.enableArmorAttribute.set(false);
            EquipmentLifecycle.refreshAfterRuleChange(helper.getLevel().getServer(), true);
            helper.assertTrue(armor.getValue() == baseline,
                    "non-wearer armor attributes should be removed on config off");

            CommonConfig.enableArmorAttribute.set(true);
            EquipmentLifecycle.refreshAfterRuleChange(helper.getLevel().getServer(), true);
            helper.assertTrue(armor.getValue() == equipped,
                    "non-wearer armor attributes should be restored on config on");
        } finally {
            CommonConfig.enableArmorAttribute.set(original);
            if (zombie != null) {
                zombie.discard();
            }
            EquipmentLifecycle.refreshAfterRuleChange(helper.getLevel().getServer(), true);
        }
        helper.succeed();
    }

    @GameTest(template = "platform", timeoutTicks = ModGameTestHelper.TEN_SECONDS)
    public static void failedTransactionsKeepEquipmentAttributesCooldownAndStillness(ModGameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        Map<ResourceKey<Item>, PluginDefinition> plugins = pluginDataMap();
        ResourceKey<Item> pluginKey = itemKey(ModItems.TEST_PLUGIN.get());
        ResourceKey<Item> stickKey = itemKey(Items.STICK);
        PluginDefinition previousPlugin = plugins.get(pluginKey);
        PluginDefinition previousStick = plugins.get(stickKey);
        try {
            plugins.put(pluginKey, visibilityPlugin("0.5", "20", "0.2"));
            plugins.put(stickKey, attributePlugin("minecraft:generic.max_health", "4.0"));
            ItemStack armor = new ItemStack(item(ARMOR_ITEM));
            armor.set(ModDataComponents.INSTALLED_PLUGINS.get(), InstalledPlugins.EMPTY
                    .with(InstalledPlugin.of(PLUGIN_SLOT, new ItemStack(ModItems.TEST_PLUGIN.get()))));
            EffectStates states = EffectStates.EMPTY.withCooldown("main", 1234L);
            armor.set(ModDataComponents.EFFECT_STATES.get(), states);
            player.setItemSlot(EquipmentSlot.CHEST, armor);
            player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.TEST_PLUGIN.get()));

            EquipmentService.refresh(player);
            AbilityCache.get(player);
            player.tickCount = 50;
            VisibilityTracker.tick(player);
            player.tickCount = 90;
            int stillnessBefore = VisibilityTracker.stillTicks(player);
            helper.assertTrue(stillnessBefore == 40, "expected 40 stillness ticks before the failed install");
            AttributeInstance maxHealth = player.getAttribute(Attributes.MAX_HEALTH);
            double healthBefore = maxHealth.getValue();
            int modifiersBefore = maxHealth.getModifiers().size();
            ItemStack armorBefore = player.getItemBySlot(EquipmentSlot.CHEST).copy();

            PluginService.Result occupied = PluginService.install(player, ArmorItem.Type.CHESTPLATE, PLUGIN_SLOT);
            helper.assertTrue(!occupied.success(), "installing into an occupied slot must fail");
            helper.assertTrue(player.getMainHandItem().getCount() == 1, "failed install must not consume the plugin");
            helper.assertTrue(ItemStack.isSameItemSameComponents(armorBefore,
                    player.getItemBySlot(EquipmentSlot.CHEST)), "failed install must keep the armor stack");
            helper.assertTrue(AbilityCache.get(player).visibilityNormal() == 0.5D,
                    "failed install must keep derived abilities");
            helper.assertTrue(VisibilityTracker.stillTicks(player) == stillnessBefore,
                    "failed install must not reset stillness");
            helper.assertTrue(maxHealth.getValue() == healthBefore,
                    "failed install must not change attributes");
            helper.assertTrue(maxHealth.getModifiers().size() == modifiersBefore,
                    "failed install must not add attribute modifiers");

            ItemStack heldStick = new ItemStack(Items.STICK);
            player.setItemSlot(EquipmentSlot.MAINHAND, heldStick);
            fillInventory(player, heldStick);
            PluginService.Result noRoom = PluginService.replace(player, ArmorItem.Type.CHESTPLATE, PLUGIN_SLOT);
            helper.assertTrue(!noRoom.success(), "replace without inventory room must fail");
            helper.assertTrue(player.getMainHandItem().getCount() == 1, "failed replace must not consume the plugin");
            helper.assertTrue(ItemStack.isSameItemSameComponents(armorBefore,
                    player.getItemBySlot(EquipmentSlot.CHEST)), "failed replace must keep the armor stack");
            helper.assertTrue(AbilityCache.get(player).visibilityNormal() == 0.5D,
                    "failed replace must keep derived abilities");
            helper.assertTrue(VisibilityTracker.stillTicks(player) == stillnessBefore,
                    "failed replace must not reset stillness");

            EquipmentService.refresh(player);
            EquipmentEventHandler.onEquipmentChange(new LivingEquipmentChangeEvent(player,
                    EquipmentSlot.CHEST, ItemStack.EMPTY, player.getItemBySlot(EquipmentSlot.CHEST)));
            EquipmentService.refresh(player);
            helper.assertTrue(AbilityCache.get(player).visibilityNormal() == 0.5D,
                    "repeated events and refreshes must keep the current abilities");
            helper.assertTrue(maxHealth.getValue() == healthBefore,
                    "repeated refreshes must not duplicate attribute modifiers");
            helper.assertTrue(maxHealth.getModifiers().size() == modifiersBefore,
                    "repeated refreshes must not duplicate attribute modifiers");
        } finally {
            restorePlugin(plugins, pluginKey, previousPlugin);
            restorePlugin(plugins, stickKey, previousStick);
        }
        helper.succeed();
    }

    private static PluginDefinition visibilityPlugin(String multiplier, String stillTicks,
            String stillMultiplier) {
        return new PluginDefinition(EffectTypes.VISIBILITY, Map.of(
                "multiplier", multiplier, "still_ticks", stillTicks, "still_multiplier", stillMultiplier),
                List.of(PLUGIN_SLOT), List.of(), List.of());
    }

    private static PluginDefinition attributePlugin(String attribute, String amount) {
        return new PluginDefinition(EffectTypes.ATTRIBUTE, Map.of(
                "attribute", attribute, "amount", amount, "operation", "add_value"),
                List.of(PLUGIN_SLOT), List.of(), List.of());
    }

    private static Map<ResourceKey<Item>, PluginDefinition> pluginDataMap() {
        return BuiltInRegistries.ITEM.getDataMap(ModDataMaps.PLUGIN);
    }

    private static ResourceKey<Item> itemKey(Item item) {
        return BuiltInRegistries.ITEM.wrapAsHolder(item).unwrapKey().orElseThrow();
    }

    private static Item item(String path) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(LesRaisinsArmor.MOD_ID, path));
    }

    private static void restorePlugin(Map<ResourceKey<Item>, PluginDefinition> plugins,
            ResourceKey<Item> key, PluginDefinition previous) {
        if (previous == null) {
            plugins.remove(key);
        } else {
            plugins.put(key, previous);
        }
    }

    private static int countItem(Player player, Item item) {
        int count = 0;
        for (ItemStack stack : player.getInventory().items) {
            if (stack.is(item)) {
                count += stack.getCount();
            }
        }
        return count;
    }

    private static void fillInventory(Player player, ItemStack held) {
        for (int i = 0; i < player.getInventory().items.size(); i++) {
            player.getInventory().items.set(i, new ItemStack(Items.STONE, 64));
        }
        player.getInventory().items.set(player.getInventory().selected, held);
    }
}
