package me.xjqsh.lesraisinsarmor.client.equipment;

import me.xjqsh.lesraisinsarmor.armor.ArmorSlots;
import me.xjqsh.lesraisinsarmor.client.profile.ProfileSession;
import me.xjqsh.lesraisinsarmor.component.EffectStates;
import me.xjqsh.lesraisinsarmor.client.profile.RenderProfiler;
import me.xjqsh.lesraisinsarmor.config.CommonConfig;
import me.xjqsh.lesraisinsarmor.effect.EffectContribution;
import me.xjqsh.lesraisinsarmor.effect.EffectSource;
import me.xjqsh.lesraisinsarmor.equipment.EffectResolver;
import me.xjqsh.lesraisinsarmor.equipment.EffectStateService;
import me.xjqsh.lesraisinsarmor.equipment.EquipmentService;
import me.xjqsh.lesraisinsarmor.equipment.EquipmentSnapshot;
import me.xjqsh.lesraisinsarmor.equipment.ScanAbility;
import me.xjqsh.lesraisinsarmor.network.AbilityConfigPayload;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.UUID;

/**
 * Read-only client loadout view shared by the ability HUD and dynamic tooltips. It reads the
 * equipment on a 10-tick fingerprint comparison and refreshes early when data, recipe or session
 * events mark it dirty. Client equipment-change events do not reach this side, so a loadout change
 * is detected by the periodic check. Render frames only consume the published immutable values.
 *
 * <p>The cache compares full component patches, not ItemStack references. A same-model replacement
 * or a nested plugin change therefore invalidates it. The stored snapshot contains no ItemStacks,
 * and no player-authoritative state is written back.</p>
 */
public final class ClientEquipmentView {
    private static final int CHECK_INTERVAL_TICKS = 10;

    private static EquipmentSnapshot snapshot = emptySnapshot();
    private static EffectResolver.Resolution resolution =
            new EffectResolver.Resolution(List.of(), List.of());
    @Nullable
    private static ScanAbility scanAbility;
    private static List<StackStamp> stamps = List.of();
    @Nullable
    private static UUID owner;
    @Nullable
    private static ResourceKey<Level> dimension;
    private static long lastCheck = Long.MIN_VALUE;
    private static boolean dirty = true;
    @Nullable
    private static AbilityConfigPayload serverRules;

    private ClientEquipmentView() {
    }

    public static void tick(LocalPlayer player) {
        if (player == null) {
            clear();
            return;
        }
        ResourceKey<Level> currentDimension = player.level().dimension();
        UUID currentOwner = player.getUUID();
        if (!currentOwner.equals(owner) || !currentDimension.equals(dimension)) {
            resetValues();
            owner = currentOwner;
            dimension = currentDimension;
            dirty = true;
        }
        long now = player.level().getGameTime();
        if (!dirty && now >= lastCheck && now - lastCheck < CHECK_INTERVAL_TICKS) {
            return;
        }
        refresh(player, now);
    }

    private static void refresh(LocalPlayer player, long now) {
        List<StackStamp> current = currentStamps(player);
        if (!dirty && current.equals(stamps)) {
            lastCheck = now;
            RenderProfiler.recordEquipmentView(false);
            return;
        }
        long start = RenderProfiler.begin(ProfileSession.Probe.EQUIPMENT_VIEW_REBUILD);
        try {
            snapshot = EquipmentService.snapshot(player);
            resolution = EffectResolver.resolve(snapshot, options());
            scanAbility = ScanAbility.first(resolution.contributions());
            stamps = current;
            dirty = false;
        } finally {
            lastCheck = now;
            RenderProfiler.end(ProfileSession.Probe.EQUIPMENT_VIEW_REBUILD, start);
            RenderProfiler.recordEquipmentView(true);
        }
    }

    /** Called by client data, recipe and session events; the next tick merges the refresh. */
    public static void invalidate() {
        dirty = true;
    }

    public static void acceptServerRules(AbilityConfigPayload payload) {
        if (payload == null || payload.equals(serverRules)) {
            return;
        }
        serverRules = payload;
        dirty = true;
    }

    public static void clear() {
        resetValues();
        owner = null;
        dimension = null;
        serverRules = null;
        lastCheck = Long.MIN_VALUE;
    }

    private static void resetValues() {
        snapshot = emptySnapshot();
        resolution = new EffectResolver.Resolution(List.of(), List.of());
        scanAbility = null;
        stamps = List.of();
        dirty = true;
        lastCheck = Long.MIN_VALUE;
    }

    public static EquipmentSnapshot snapshot() {
        return snapshot;
    }

    public static List<EffectContribution> contributions() {
        return resolution.contributions();
    }

    @Nullable
    public static ScanAbility scanAbility() {
        return scanAbility;
    }

    public static boolean hasScanAbility() {
        return scanAbility != null;
    }

    public static boolean isFor(LocalPlayer player) {
        return player != null && player.getUUID().equals(owner)
                && player.level().dimension().equals(dimension);
    }

    public static boolean serverScanEnabled() {
        return serverRules == null || serverRules.activeScan();
    }

    /**
     * Reads the cooldown deadline with the cached snapshot. Empty means the carrier disappeared or
     * the source no longer matches; an empty cooldown map means no active cooldown.
     */
    public static OptionalLong cooldownEnd(LocalPlayer player, ScanAbility ability) {
        if (player == null || ability == null || !isFor(player)) {
            return OptionalLong.empty();
        }
        Optional<EffectStates> states = EffectStateService.read(player, ability.source(), snapshot);
        return states.map(value -> OptionalLong.of(
                        value.cooldowns().getOrDefault(ability.source().stateKey(), 0L)))
                .orElseGet(OptionalLong::empty);
    }

    public static ItemStack sourceStack(LocalPlayer player, EffectSource source) {
        if (player == null || source == null) {
            return ItemStack.EMPTY;
        }
        return player.getItemBySlot(source.armorSlot().getSlot());
    }

    private static EffectResolver.Options options() {
        AbilityConfigPayload rules = serverRules;
        return rules == null
                ? new EffectResolver.Options(CommonConfig.enableArmorAttribute.get(),
                        CommonConfig.enableArmorSetEffect.get())
                : new EffectResolver.Options(rules.attributeEffects(), rules.suitEffects());
    }

    private static List<StackStamp> currentStamps(LocalPlayer player) {
        List<ItemStack> stacks = new ArrayList<>(ArmorSlots.HUMANOID.size());
        for (ArmorItem.Type type : ArmorSlots.HUMANOID) {
            stacks.add(player.getItemBySlot(type.getSlot()));
        }
        return captureStamps(stacks);
    }

    /**
     * Builds the change fingerprint for the four humanoid armor slots in
     * {@link ArmorSlots#HUMANOID} order. Two snapshots differ whenever the item, the empty
     * state or any component patch differs; swapping an item back produces a change against
     * the intermediate state and matches the original one again.
     */
    static List<StackStamp> captureStamps(List<ItemStack> stacks) {
        if (stacks.size() != ArmorSlots.HUMANOID.size()) {
            throw new IllegalArgumentException("Expected " + ArmorSlots.HUMANOID.size()
                    + " armor stacks but got " + stacks.size());
        }
        List<StackStamp> result = new ArrayList<>(stacks.size());
        for (int i = 0; i < stacks.size(); i++) {
            ArmorItem.Type type = ArmorSlots.HUMANOID.get(i);
            ItemStack stack = stacks.get(i);
            if (stack.isEmpty()) {
                result.add(new StackStamp(type, null, DataComponentPatch.EMPTY));
                continue;
            }
            result.add(new StackStamp(type, BuiltInRegistries.ITEM.getKey(stack.getItem()),
                    stack.getComponentsPatch()));
        }
        return List.copyOf(result);
    }

    private static EquipmentSnapshot emptySnapshot() {
        return new EquipmentSnapshot(List.of(), List.of(), List.of());
    }

    private record StackStamp(ArmorItem.Type slot, @Nullable ResourceLocation item,
            DataComponentPatch components) {
    }
}
