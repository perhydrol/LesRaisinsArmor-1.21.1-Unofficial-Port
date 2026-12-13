package me.xjqsh.lesraisinsarmor.config;

import me.xjqsh.lesraisinsarmor.client.scan.ScanRenderMode;
import net.neoforged.neoforge.common.ModConfigSpec;

/** Client-only presentation options. Kept separate from gameplay common config. */
public final class ClientConfig {
    public static ModConfigSpec.EnumValue<ScanRenderMode> scanRenderMode;

    private ClientConfig() {
    }

    public static ModConfigSpec init() {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        builder.push("scan");
        scanRenderMode = builder.comment(
                        "Ore scan presentation. AUTO: outline only while an Iris shader pack is active, "
                                + "full otherwise. FULL: always draw textured surfaces after the world "
                                + "composite. OUTLINE_ONLY: colored outlines only.")
                .defineEnum("renderMode", ScanRenderMode.AUTO);
        builder.pop();
        return builder.build();
    }
}
