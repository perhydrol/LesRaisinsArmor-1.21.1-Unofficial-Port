package me.xjqsh.lesraisinsarmor.equipment;

import me.xjqsh.lesraisinsarmor.data.SuitId;
import net.minecraft.resources.ResourceLocation;

import java.util.Set;

public final class GearVolume {
    private static final Set<ResourceLocation> SILENT = Set.of(SuitId.parse("joker"), SuitId.parse("joker_mixed"));
    private static final Set<ResourceLocation> QUIET = Set.of(
            SuitId.parse("joker"), SuitId.parse("joker_armed"), SuitId.parse("sniper"));

    private GearVolume() {
    }

    public static float resolve(EquipmentSnapshot snapshot, WearerAbilities abilities) {
        if (snapshot.pieces().isEmpty() || snapshot.suits().stream()
                .anyMatch(suit -> suit.winner() && SILENT.contains(suit.suitId()))) {
            return 0;
        }
        boolean quiet = abilities.stepSilence() != null || abilities.visibilityNormal() < 1
                || abilities.visibilityStillNormal() < 1
                || snapshot.pieces().stream().anyMatch(piece -> QUIET.contains(piece.suitId()));
        return quiet ? 0.044F : 0.128F;
    }
}
