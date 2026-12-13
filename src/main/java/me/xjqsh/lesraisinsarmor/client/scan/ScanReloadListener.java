package me.xjqsh.lesraisinsarmor.client.scan;

import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;

/** Clears scan geometry when resource packs reload; world positions are never authoritative. */
public final class ScanReloadListener extends SimplePreparableReloadListener<Void> {
    @Override
    protected Void prepare(ResourceManager resourceManager, ProfilerFiller profiler) {
        return null;
    }

    @Override
    protected void apply(Void value, ResourceManager resourceManager, ProfilerFiller profiler) {
        ScanClientState.reload();
        me.xjqsh.lesraisinsarmor.client.equipment.ClientEquipmentView.invalidate();
        OreColorService.onResourceReload();
    }
}
