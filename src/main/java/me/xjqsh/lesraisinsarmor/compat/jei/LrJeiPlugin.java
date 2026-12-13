package me.xjqsh.lesraisinsarmor.compat.jei;

import me.xjqsh.lesraisinsarmor.LesRaisinsArmor;
import me.xjqsh.lesraisinsarmor.client.compat.ClientViewerRefresh;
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
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.IRecipeManager;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.runtime.IJeiRuntime;

import java.util.ArrayList;
import java.util.List;

/**
 * JEI adapter. Every class in this package is loaded only when JEI itself discovers the plugin, so
 * the base mod never links against JEI. Categories and records are derived from the shared
 * {@link EquipmentCatalog}; no vanilla recipe is copied or re-registered.
 */
@OnlyIn(Dist.CLIENT)
@JeiPlugin
public final class LrJeiPlugin implements IModPlugin {
    public static final ResourceLocation UID = id("jei");
    public static final RecipeType<PluginCompatibilityRecord> PLUGIN_COMPATIBILITY =
            RecipeType.create(LesRaisinsArmor.MOD_ID, EquipmentCatalog.PLUGIN_COMPATIBILITY,
                    PluginCompatibilityRecord.class);
    public static final RecipeType<SuitRuleRecord> SUIT_RULES =
            RecipeType.create(LesRaisinsArmor.MOD_ID, EquipmentCatalog.SUIT_RULES, SuitRuleRecord.class);
    public static final RecipeType<AbilityRecord> ABILITY_SOURCES =
            RecipeType.create(LesRaisinsArmor.MOD_ID, EquipmentCatalog.ABILITY_SOURCES, AbilityRecord.class);

    private IJeiRuntime runtime;
    private CatalogLists published;

    @Override
    public ResourceLocation getPluginUid() {
        return UID;
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        IGuiHelper gui = registration.getJeiHelpers().getGuiHelper();
        registration.addRecipeCategories(
                new Category<>(PLUGIN_COMPATIBILITY,
                        Component.translatable("viewer.lrarmor.plugin_compat"),
                        icon(gui, "reinforced_plate", Items.IRON_CHESTPLATE),
                        new Adapter<>() {
                            @Override
                            public List<List<ResourceLocation>> inputGroups(PluginCompatibilityRecord recipe) {
                                return ViewerText.inputGroups(recipe);
                            }

                            @Override
                            public List<Component> lines(PluginCompatibilityRecord recipe) {
                                return ViewerText.lines(recipe);
                            }

                            @Override
                            public ResourceLocation id(PluginCompatibilityRecord recipe) {
                                return recipe.id();
                            }
                        }),
                new Category<>(SUIT_RULES,
                        Component.translatable("viewer.lrarmor.suit_rules"),
                        icon(gui, "joker_armed_chestplate", Items.NETHERITE_CHESTPLATE),
                        new Adapter<>() {
                            @Override
                            public List<List<ResourceLocation>> inputGroups(SuitRuleRecord recipe) {
                                return ViewerText.inputGroups(recipe);
                            }

                            @Override
                            public List<Component> lines(SuitRuleRecord recipe) {
                                return ViewerText.lines(recipe);
                            }

                            @Override
                            public ResourceLocation id(SuitRuleRecord recipe) {
                                return recipe.id();
                            }
                        }),
                new Category<>(ABILITY_SOURCES,
                        Component.translatable("viewer.lrarmor.ability_sources"),
                        icon(gui, "irs_helmet", Items.COMPASS),
                        new Adapter<>() {
                            @Override
                            public List<List<ResourceLocation>> inputGroups(AbilityRecord recipe) {
                                return ViewerText.inputGroups(recipe);
                            }

                            @Override
                            public List<Component> lines(AbilityRecord recipe) {
                                return ViewerText.lines(recipe);
                            }

                            @Override
                            public ResourceLocation id(AbilityRecord recipe) {
                                return recipe.id();
                            }
                        }));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        Level level = Minecraft.getInstance().level;
        if (level == null) {
            // JEI may call this while the client is between worlds. onRuntimeAvailable and
            // RecipesUpdatedEvent retry once a level and its synchronized registries exist.
            return;
        }
        CatalogLists lists = buildCatalog(level);
        registration.addRecipes(PLUGIN_COMPATIBILITY, lists.plugins());
        registration.addRecipes(SUIT_RULES, lists.suits());
        registration.addRecipes(ABILITY_SOURCES, lists.abilities());
        this.published = lists;
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime jeiRuntime) {
        this.runtime = jeiRuntime;
        refreshRuntime(false);
        ClientViewerRefresh.set(this::refreshIfNeeded,
                () -> refreshRuntime(true), () -> refreshRuntime(true));
    }

    @Override
    public void onRuntimeUnavailable() {
        this.runtime = null;
        this.published = null;
        ClientViewerRefresh.set(null, null, null);
    }

    /** Screen opening is the late fallback when JEI started before the client level existed. */
    private void refreshIfNeeded() {
        if (this.runtime == null || this.published != null
                || Minecraft.getInstance().level == null) {
            return;
        }
        refreshRuntime(false);
    }

    /**
     * Rebuilds the runtime pages after a data reload. JEI stores recipe objects, not registry ids,
     * so every old object is hidden before the replacement objects are added. Records that did not
     * change keep their stable id and therefore their bookmarks.
     */
    private void refreshRuntime(boolean invalidateCatalog) {
        IJeiRuntime current = this.runtime;
        if (current == null) {
            return;
        }
        Level level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }
        if (invalidateCatalog) {
            EquipmentCatalog.invalidate();
        }
        CatalogLists lists = buildCatalog(level);
        CatalogLists old = this.published;
        if (old != null) {
            if (old.equals(lists)) {
                return;
            }
            hide(current.getRecipeManager(), PLUGIN_COMPATIBILITY, old.plugins());
            hide(current.getRecipeManager(), SUIT_RULES, old.suits());
            hide(current.getRecipeManager(), ABILITY_SOURCES, old.abilities());
        }
        current.getRecipeManager().addRecipes(PLUGIN_COMPATIBILITY, lists.plugins());
        current.getRecipeManager().addRecipes(SUIT_RULES, lists.suits());
        current.getRecipeManager().addRecipes(ABILITY_SOURCES, lists.abilities());
        this.published = lists;
    }

    private static <T> void hide(IRecipeManager manager, RecipeType<T> type, List<T> recipes) {
        if (!recipes.isEmpty()) {
            manager.hideRecipes(type, recipes);
        }
    }

    private static CatalogLists buildCatalog(Level level) {
        long start = RenderProfiler.begin(ProfileSession.Probe.VIEWER_CATALOG_BUILD);
        try {
            EquipmentCatalog catalog = EquipmentCatalog.get(level.registryAccess());
            List<PluginCompatibilityRecord> pluginRecords = catalog.pluginCompatibility();
            List<SuitRuleRecord> suitRecords = catalog.suitRules();
            List<AbilityRecord> abilityRecords = catalog.abilities();
            LesRaisinsArmor.LOGGER.info("JEI catalog: {} plugin pages, {} suit pages, {} ability pages",
                    pluginRecords.size(), suitRecords.size(), abilityRecords.size());
            RenderProfiler.recordViewerCatalog(
                    pluginRecords.size() + suitRecords.size() + abilityRecords.size(),
                    catalog.pluginPairCount(), catalog.problems().size());
            for (String problem : catalog.problems()) {
                LesRaisinsArmor.LOGGER.warn("JEI catalog: {}", problem);
            }
            return new CatalogLists(pluginRecords, suitRecords, abilityRecords);
        } finally {
            RenderProfiler.end(ProfileSession.Probe.VIEWER_CATALOG_BUILD, start);
        }
    }

    private record CatalogLists(List<PluginCompatibilityRecord> plugins,
            List<SuitRuleRecord> suits, List<AbilityRecord> abilities) {
    }

    private static IDrawable icon(IGuiHelper gui, String path, Item fallback) {
        Item item = BuiltInRegistries.ITEM.get(id(path));
        return gui.createDrawableItemStack(new ItemStack(item == Items.AIR ? fallback : item));
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(LesRaisinsArmor.MOD_ID, path);
    }

    private interface Adapter<T> {
        List<List<ResourceLocation>> inputGroups(T recipe);

        List<Component> lines(T recipe);

        ResourceLocation id(T recipe);
    }

    private static final class Category<T> extends AbstractRecipeCategory<T> {
        private static final int WIDTH = 116;
        private static final int HEIGHT = 96;
        private final Adapter<T> adapter;

        private Category(RecipeType<T> type, Component title, IDrawable icon, Adapter<T> adapter) {
            super(type, title, icon, WIDTH, HEIGHT);
            this.adapter = adapter;
        }

        @Override
        public void setRecipe(IRecipeLayoutBuilder builder, T recipe, IFocusGroup focuses) {
            List<List<ResourceLocation>> groups = this.adapter.inputGroups(recipe);
            for (int i = 0; i < groups.size() && i < 4; i++) {
                List<ItemStack> stacks = stacks(groups.get(i));
                if (!stacks.isEmpty()) {
                    builder.addInputSlot(4 + i * 20, 4).addItemStacks(stacks);
                }
            }
        }

        @Override
        public void createRecipeExtras(IRecipeExtrasBuilder builder, T recipe, IFocusGroup focuses) {
            List<Component> lines = this.adapter.lines(recipe);
            int count = Math.min(5, lines.size());
            for (int i = 0; i < count; i++) {
                builder.addText(lines.get(i), 4, 26 + i * 10);
            }
        }

        @Override
        public void getTooltip(ITooltipBuilder tooltip, T recipe, IRecipeSlotsView slots,
                double mouseX, double mouseY) {
            tooltip.addAll(this.adapter.lines(recipe));
        }

        @Override
        public ResourceLocation getRegistryName(T recipe) {
            return this.adapter.id(recipe);
        }

        private static List<ItemStack> stacks(List<ResourceLocation> ids) {
            List<ItemStack> result = new ArrayList<>(ids.size());
            for (ResourceLocation id : ids) {
                ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.get(id));
                if (!stack.isEmpty()) {
                    result.add(stack);
                }
            }
            return result;
        }
    }
}
