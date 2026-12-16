package me.xjqsh.lesraisinsarmor.handler;

import io.netty.buffer.Unpooled;
import me.xjqsh.lesraisinsarmor.LesRaisinsArmor;
import me.xjqsh.lesraisinsarmor.component.EffectStates;
import me.xjqsh.lesraisinsarmor.component.InstalledPlugin;
import me.xjqsh.lesraisinsarmor.component.InstalledPlugins;
import me.xjqsh.lesraisinsarmor.data.ArmorDataMaps;
import me.xjqsh.lesraisinsarmor.init.ModDataComponents;
import me.xjqsh.lesraisinsarmor.init.ModItems;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.connection.ConnectionType;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * Side-effect-free runtime checks shared by the {@code /lrarmor selftest} command and the GameTest
 * regression suite. Nothing here touches a player, inventory or world state; callers only need a
 * registry access. Network buffers are always released, including when encoding or decoding throws.
 */
public final class RuntimeSelfCheck {
    private static final int EXPECTED_MEDICAL_CHESTPLATE_DURABILITY = 192;
    private static final int EXPECTED_MEDICAL_CHESTPLATE_ENCHANTMENT = 16;

    private RuntimeSelfCheck() {
    }

    public record SerializationResult(boolean persistence, boolean networkRoundTrip, boolean copyIsolated,
            boolean stateRoundTrip, boolean nestedRejected, boolean limitRejected, boolean armorStats,
            boolean armorComponentPersisted, boolean armorComponentNetwork) {
        /** Everything the command reports, including the content balance check. */
        public boolean passed() {
            return codecPassed() && armorStats;
        }

        /** Codec, copy isolation and validation results without balance-sensitive content values. */
        public boolean codecPassed() {
            return persistence && networkRoundTrip && copyIsolated && stateRoundTrip
                    && nestedRejected && limitRejected
                    && armorComponentPersisted && armorComponentNetwork;
        }
    }

    public static SerializationResult checkSerialization(RegistryAccess registryAccess) {
        ItemStack pluginStack = new ItemStack(ModItems.TEST_PLUGIN.get());
        InstalledPlugins value = new InstalledPlugins(List.of(InstalledPlugin.of("main", pluginStack)));

        var ops = registryAccess.createSerializationContext(NbtOps.INSTANCE);
        Tag encoded = InstalledPlugins.CODEC.encodeStart(ops, value).getOrThrow();
        InstalledPlugins persisted = InstalledPlugins.CODEC.parse(ops, encoded).getOrThrow();

        InstalledPlugins network = withNetworkBuffer(registryAccess, buffer -> {
            InstalledPlugins.STREAM_CODEC.encode(buffer, value);
            return InstalledPlugins.STREAM_CODEC.decode(buffer);
        });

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
            List<InstalledPlugin> tooMany = new ArrayList<>();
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

        ItemStack armorStack = selfTestArmorStack();
        armorStack.set(ModDataComponents.INSTALLED_PLUGINS.get(), value);
        armorStack.set(ModDataComponents.EFFECT_STATES.get(), states);
        Tag armorTag = ItemStack.CODEC.encodeStart(ops, armorStack).getOrThrow();
        ItemStack armorPersisted = ItemStack.CODEC.parse(ops, armorTag).getOrThrow();
        boolean armorComponentPersisted = sameComponents(value, states, armorPersisted);

        ItemStack armorNetwork = withNetworkBuffer(registryAccess, buffer -> {
            ItemStack.STREAM_CODEC.encode(buffer, armorStack);
            return ItemStack.STREAM_CODEC.decode(buffer);
        });
        boolean armorComponentNetwork = sameComponents(value, states, armorNetwork);

        return new SerializationResult(persistence, networkRoundTrip, isolated, stateRoundTrip,
                nestedRejected, limitRejected, armorStats(armorStack), armorComponentPersisted,
                armorComponentNetwork);
    }

    /**
     * Content regression for the self-test armor piece. Balance changes are expected to update this
     * check and the separate content test instead of surfacing as codec failures.
     */
    public static boolean checkArmorContent() {
        return armorStats(selfTestArmorStack());
    }

    private static boolean armorStats(ItemStack armorStack) {
        return armorStack.getMaxDamage() == EXPECTED_MEDICAL_CHESTPLATE_DURABILITY
                && armorStack.getEnchantmentValue() == EXPECTED_MEDICAL_CHESTPLATE_ENCHANTMENT
                && armorStack.isDamageableItem()
                && ArmorDataMaps.armor(armorStack) != null;
    }

    private static ItemStack selfTestArmorStack() {
        Item medical = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(
                LesRaisinsArmor.MOD_ID, "medical_chestplate"));
        return new ItemStack(medical);
    }

    private static boolean sameComponents(InstalledPlugins plugins, EffectStates states, ItemStack stack) {
        return same(plugins, stack.getOrDefault(ModDataComponents.INSTALLED_PLUGINS.get(),
                InstalledPlugins.EMPTY))
                && states.equals(stack.getOrDefault(ModDataComponents.EFFECT_STATES.get(),
                        EffectStates.EMPTY));
    }

    private static boolean same(InstalledPlugins left, InstalledPlugins right) {
        if (left.entries().size() != right.entries().size()) {
            return false;
        }
        for (int i = 0; i < left.entries().size(); i++) {
            if (!left.entries().get(i).equals(right.entries().get(i))) {
                return false;
            }
        }
        return true;
    }

    /**
     * Allocates a registry-aware buffer, runs the action and releases the buffer even when the
     * action throws. Package-private so the release path can be covered by a unit test.
     */
    static <T> T withNetworkBuffer(RegistryAccess registryAccess,
            Function<RegistryFriendlyByteBuf, T> action) {
        RegistryFriendlyByteBuf buffer = RegistryFriendlyByteBuf
                .decorator(registryAccess, ConnectionType.OTHER)
                .apply(Unpooled.buffer());
        try {
            return action.apply(buffer);
        } finally {
            buffer.release();
        }
    }
}
