package me.xjqsh.lesraisinsarmor.compat.emi;

import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.BasicEmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import me.xjqsh.lesraisinsarmor.LesRaisinsArmor;
import me.xjqsh.lesraisinsarmor.client.profile.ProfileSession;
import me.xjqsh.lesraisinsarmor.client.profile.RenderProfiler;
import me.xjqsh.lesraisinsarmor.compat.viewer.EquipmentCatalog;
import me.xjqsh.lesraisinsarmor.compat.viewer.EquipmentCatalog.AbilityRecord;
import me.xjqsh.lesraisinsarmor.compat.viewer.EquipmentCatalog.PluginCompatibilityRecord;
import me.xjqsh.lesraisinsarmor.compat.viewer.EquipmentCatalog.SuitRuleRecord;
import me.xjqsh.lesraisinsarmor.compat.viewer.ViewerText;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.util.ArrayList;
import java.util.List;

/**
 * EMI adapter. The class is discovered only through {@link EmiEntrypoint}; no common class links
 * against EMI. Category IDs match the JEI adapter so the JEMI bridge can recognize the native
 * categories instead of importing duplicates.
 */
@OnlyIn(Dist.CLIENT)
@EmiEntrypoint
public final class LrEmiPlugin implements EmiPlugin {
    private static final ResourceLocation PLUGIN_COMPATIBILITY_ID = id(EquipmentCatalog.PLUGIN_COMPATIBILITY);
    private static final ResourceLocation SUIT_RULES_ID = id(EquipmentCatalog.SUIT_RULES);
    private static final ResourceLocation ABILITY_SOURCES_ID = id(EquipmentCatalog.ABILITY_SOURCES);

    @Override
    public void register(EmiRegistry registry) {
        EmiRecipeCategory pluginCategory = new EmiRecipeCategory(PLUGIN_COMPATIBILITY_ID,
                icon("reinforced_plate", Items.IRON_CHESTPLATE));
        EmiRecipeCategory suitCategory = new EmiRecipeCategory(SUIT_RULES_ID,
                icon("joker_armed_chestplate", Items.NETHERITE_CHESTPLATE));
        EmiRecipeCategory abilityCategory = new EmiRecipeCategory(ABILITY_SOURCES_ID,
                icon("irs_helmet", Items.COMPASS));
        registry.addCategory(pluginCategory);
        registry.addCategory(suitCategory);
        registry.addCategory(abilityCategory);

        Level level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }
        long start = RenderProfiler.begin(ProfileSession.Probe.VIEWER_CATALOG_BUILD);
        try {
            EquipmentCatalog catalog = EquipmentCatalog.get(level.registryAccess());
            List<PluginCompatibilityRecord> plugins = catalog.pluginCompatibility();
            List<SuitRuleRecord> suits = catalog.suitRules();
            List<AbilityRecord> abilities = catalog.abilities();
            for (PluginCompatibilityRecord record : plugins) {
                registry.addRecipe(new PageRecipe(pluginCategory, record.id(),
                        ViewerText.inputGroups(record), ViewerText.lines(record)));
            }
            for (SuitRuleRecord record : suits) {
                registry.addRecipe(new PageRecipe(suitCategory, record.id(),
                        ViewerText.inputGroups(record), ViewerText.lines(record)));
            }
            for (AbilityRecord record : abilities) {
                registry.addRecipe(new PageRecipe(abilityCategory, record.id(),
                        ViewerText.inputGroups(record), ViewerText.lines(record)));
            }
            LesRaisinsArmor.LOGGER.info("EMI catalog: {} plugin pages, {} suit pages, {} ability pages",
                    plugins.size(), suits.size(), abilities.size());
            RenderProfiler.recordViewerCatalog(plugins.size() + suits.size() + abilities.size(),
                    catalog.pluginPairCount(), catalog.problems().size());
            for (String problem : catalog.problems()) {
                LesRaisinsArmor.LOGGER.warn("EMI catalog: {}", problem);
            }
        } finally {
            RenderProfiler.end(ProfileSession.Probe.VIEWER_CATALOG_BUILD, start);
        }
    }

    private static EmiStack icon(String path, Item fallback) {
        Item item = BuiltInRegistries.ITEM.get(id(path));
        return EmiStack.of(item == Items.AIR ? fallback : item);
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(LesRaisinsArmor.MOD_ID, path);
    }

    private static final class PageRecipe extends BasicEmiRecipe {
        private static final int WIDTH = 116;
        private static final int ROWS = 8;

        private final List<Component> lines;

        private PageRecipe(EmiRecipeCategory category, ResourceLocation id,
                List<List<ResourceLocation>> groups, List<Component> lines) {
            super(category, id, WIDTH, 96);
            this.lines = List.copyOf(lines);
            for (List<ResourceLocation> group : groups) {
                List<EmiStack> stacks = new ArrayList<>(group.size());
                for (ResourceLocation itemId : group) {
                    ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.get(itemId));
                    if (!stack.isEmpty()) {
                        stacks.add(EmiStack.of(stack));
                    }
                }
                if (!stacks.isEmpty()) {
                    this.inputs.add(EmiIngredient.of(stacks));
                }
            }
        }

        @Override
        public boolean supportsRecipeTree() {
            return false;
        }

        @Override
        public void addWidgets(WidgetHolder widgets) {
            for (int i = 0; i < this.inputs.size() && i < 4; i++) {
                widgets.addSlot(this.inputs.get(i), 4 + i * 20, 4);
            }
            var font = Minecraft.getInstance().font;
            int y = 26;
            int rows = 0;
            for (Component line : this.lines) {
                List<FormattedCharSequence> split = font.split(line, WIDTH - 8);
                for (FormattedCharSequence text : split) {
                    if (rows++ >= ROWS) {
                        break;
                    }
                    widgets.addText(text, 4, y, 0x404040, false);
                    y += 10;
                }
                if (rows >= ROWS) {
                    break;
                }
            }
            widgets.addTooltipText(this.lines, 0, 0, WIDTH, 96);
        }
    }
}
