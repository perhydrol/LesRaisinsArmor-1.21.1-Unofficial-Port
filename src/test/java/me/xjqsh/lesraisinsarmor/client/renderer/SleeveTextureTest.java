package me.xjqsh.lesraisinsarmor.client.renderer;

import com.mojang.blaze3d.platform.NativeImage;
import org.junit.jupiter.api.Test;
import software.bernie.geckolib.loading.json.raw.Model;
import software.bernie.geckolib.loading.json.typeadapter.KeyFramesAdapter;
import software.bernie.geckolib.loading.object.BakedModelFactory;
import software.bernie.geckolib.loading.object.GeometryTree;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

class SleeveTextureTest {
    @Test
    void projectsBothSleevesForEveryBundledSuit() throws Exception {
        Path assets = Path.of(getClass().getResource("/assets/lrarmor").toURI());
        try (var paths = Files.list(assets.resolve("geo/item/armor"))) {
            var models = paths.filter(p -> p.toString().endsWith(".geo.json")).toList();
            assertTrue(models.size() > 0);
            for (Path path : models) {
                Model raw = KeyFramesAdapter.GEO_GSON.fromJson(Files.readString(path), Model.class);
                var model = new BakedModelFactory.Builtin().constructGeoModel(GeometryTree.fromModel(raw));
                String name = path.getFileName().toString().replace(".geo.json", ".png");
                try (var input = Files.newInputStream(assets.resolve("textures/item/armor").resolve(name));
                        var source = NativeImage.read(input)) {
                    for (int width : new int[]{3, 4}) {
                        for (String side : new String[]{"Left", "Right"}) {
                            var bone = model.getBone("armor" + side + "Arm").orElseThrow();
                            try (var target = new NativeImage(256, 256, true)) {
                                int u = side.equals("Left") ? 48 : 40;
                                int v = side.equals("Left") ? 48 : 32;
                                SleeveTexture.project(bone, source, target, u, v, width);
                                int count = 0;
                                for (int y = 16; y < 64; y++) {
                                    for (int x = 0; x < (8 + width * 2) * 4; x++) {
                                        if ((target.getPixelRGBA(u * 4 + x, v * 4 + y) >>> 24) != 0) {
                                            count++;
                                        }
                                    }
                                }
                                // Short sleeves deliberately leave the forearm transparent.
                                int area = (8 + width * 2) * 4 * 48;
                                assertTrue(count > area / 5, name + " " + side + " pixels=" + count);
                            }
                        }
                    }
                }
            }
        }
    }
}
