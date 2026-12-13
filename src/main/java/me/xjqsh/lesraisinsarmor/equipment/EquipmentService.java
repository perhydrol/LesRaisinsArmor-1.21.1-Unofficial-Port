package me.xjqsh.lesraisinsarmor.equipment;

import me.xjqsh.lesraisinsarmor.LesRaisinsArmor;
import me.xjqsh.lesraisinsarmor.effect.EffectTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * The single refresh entry point for equipment-derived effects. Login, respawn, dimension change,
 * command commits, datapack reload and the 10-tick periodic check all call {@link #refresh}.
 */
public final class EquipmentService {
    private static final int MAX_LOGGED_PROBLEMS = 256;
    private static final Set<String> LOGGED_PROBLEMS = new LinkedHashSet<>();

    private EquipmentService() {
    }

    public static EquipmentDefinitions definitions(Level level) {
        return new MinecraftEquipmentDefinitions(level.registryAccess());
    }

    public static EquipmentSnapshot snapshot(Player player) {
        return EquipmentResolver.resolve(PlayerEquipmentReader.read(player), definitions(player.level()));
    }

    public static EffectResolver.Resolution resolve(Player player) {
        EquipmentSnapshot snapshot = snapshot(player);
        logProblems(snapshot.problems());
        EffectResolver.Resolution resolution = EffectResolver.resolve(snapshot, EffectResolver.Options.current());
        logProblems(resolution.problems());
        return resolution;
    }

    public static void refresh(ServerPlayer player) {
        if (player.level().isClientSide()) {
            return;
        }
        EffectResolver.Resolution resolution = resolve(player);
        AttributeEffectManager.apply(player, resolution.contributions());
    }

    public static void clear(Player player) {
        AttributeEffectManager.clear(player);
    }

    public static void clearAll() {
        AttributeEffectManager.clearAll();
        LOGGED_PROBLEMS.clear();
    }

    public static void reloadAll(MinecraftServer server) {
        LOGGED_PROBLEMS.clear();
        EffectTypes.clearCache();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            BaseAttributeSync.repair(player);
            refresh(player);
        }
    }

    private static void logProblems(List<String> problems) {
        for (String problem : problems) {
            if (LOGGED_PROBLEMS.size() >= MAX_LOGGED_PROBLEMS) {
                LOGGED_PROBLEMS.clear();
            }
            if (LOGGED_PROBLEMS.add(problem)) {
                LesRaisinsArmor.LOGGER.warn("Equipment effect: {}", problem);
            }
        }
    }
}
