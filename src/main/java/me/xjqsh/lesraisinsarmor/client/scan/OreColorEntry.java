package me.xjqsh.lesraisinsarmor.client.scan;

import java.util.List;

/**
 * Serializable colour cache entry. It contains block IDs, fingerprints and one ARGB colour only;
 * never world coordinates, images, sprite objects or absolute paths.
 */
public record OreColorEntry(String blockId, int algorithm, String modelHash,
        List<SpriteDigest> sprites, String backgroundId, String backgroundHash,
        int argb, float confidence, String reason) {
    public OreColorEntry {
        if (blockId == null || blockId.isBlank() || modelHash == null || backgroundId == null
                || backgroundHash == null || reason == null || sprites == null || sprites.size() > 8) {
            throw new IllegalArgumentException("Invalid ore colour entry");
        }
        sprites = List.copyOf(sprites);
        confidence = Math.max(0.0F, Math.min(1.0F, confidence));
    }

    public record SpriteDigest(String name, int width, int height, int frames, String contentHash) {
        public SpriteDigest {
            if (name == null || contentHash == null || width <= 0 || height <= 0 || frames <= 0) {
                throw new IllegalArgumentException("Invalid sprite digest");
            }
        }
    }
}
