package me.xjqsh.lesraisinsarmor.network;

import me.xjqsh.lesraisinsarmor.LesRaisinsArmor;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.Optional;

/**
 * Structured feedback for one scan request. The existing empty request and result payloads remain
 * unchanged; this optional client-bound message carries the accepted session, a bounded denial
 * reason or a terminal cancellation. A started message and the result use the same session number,
 * but a duplicate result never extends the display lifetime.
 */
public record ScanFeedbackPayload(Kind kind, int session, Reason reason,
        Optional<ResourceLocation> dimension, int waitTicks) implements CustomPacketPayload {
    public static final int MAX_WAIT_TICKS = 600;
    public static final Type<ScanFeedbackPayload> TYPE = new Type<>(id("scan_feedback"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ScanFeedbackPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.idMapper(index -> Kind.values()[index], Kind::ordinal),
                    ScanFeedbackPayload::kind,
                    ByteBufCodecs.VAR_INT, ScanFeedbackPayload::session,
                    ByteBufCodecs.idMapper(index -> Reason.values()[index], Reason::ordinal),
                    ScanFeedbackPayload::reason,
                    ByteBufCodecs.optional(ResourceLocation.STREAM_CODEC),
                    ScanFeedbackPayload::dimension,
                    ByteBufCodecs.VAR_INT, ScanFeedbackPayload::waitTicks,
                    ScanFeedbackPayload::new);

    public ScanFeedbackPayload {
        if (kind == null || reason == null || dimension == null) {
            throw new IllegalArgumentException("Scan feedback fields are required");
        }
        if (session < 0) {
            throw new IllegalArgumentException("Negative scan feedback session");
        }
        if (waitTicks < 0 || waitTicks > MAX_WAIT_TICKS) {
            throw new IllegalArgumentException("Invalid scan feedback wait time");
        }
        switch (kind) {
            case STARTED -> {
                if (session < 1 || dimension.isEmpty() || waitTicks < 1 || reason != Reason.NONE) {
                    throw new IllegalArgumentException("Invalid started feedback");
                }
            }
            case DENIED -> {
                if (reason == Reason.NONE || dimension.isPresent() || waitTicks != 0) {
                    throw new IllegalArgumentException("Invalid denied feedback");
                }
            }
            case CANCELLED -> {
                if (session < 1 || reason == Reason.NONE || dimension.isPresent() || waitTicks != 0) {
                    throw new IllegalArgumentException("Invalid cancelled feedback");
                }
            }
        }
    }

    public static ScanFeedbackPayload started(int session, ResourceLocation dimension, int waitTicks) {
        return new ScanFeedbackPayload(Kind.STARTED, session, Reason.NONE,
                Optional.of(dimension), waitTicks);
    }

    public static ScanFeedbackPayload denied(Reason reason) {
        return new ScanFeedbackPayload(Kind.DENIED, 0, reason, Optional.empty(), 0);
    }

    public static ScanFeedbackPayload cancelled(int session, Reason reason) {
        return new ScanFeedbackPayload(Kind.CANCELLED, session, reason, Optional.empty(), 0);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public enum Kind {
        STARTED,
        DENIED,
        CANCELLED
    }

    public enum Reason {
        NONE(""),
        DISABLED("lrarmor.scan.disabled"),
        BUSY("lrarmor.scan.busy"),
        NO_ABILITY("lrarmor.scan.no_ability"),
        COOLDOWN("lrarmor.scan.cooldown"),
        DURABILITY("lrarmor.scan.durability"),
        INVALIDATED("lrarmor.scan.invalidated"),
        TIMEOUT("lrarmor.scan.timeout"),
        CANCELLED("lrarmor.scan.cancelled"),
        STATE_FAILED("lrarmor.scan.state_failed"),
        DIMENSION("lrarmor.scan.dimension"),
        DEATH("lrarmor.scan.death"),
        EQUIPMENT_CHANGED("lrarmor.scan.equipment_changed"),
        INCOMPATIBLE("lrarmor.scan.incompatible");

        private final String translationKey;

        Reason(String translationKey) {
            this.translationKey = translationKey;
        }

        public String translationKey() {
            return this.translationKey;
        }
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(LesRaisinsArmor.MOD_ID, path);
    }
}
