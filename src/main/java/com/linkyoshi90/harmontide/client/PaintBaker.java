package com.linkyoshi90.harmontide.client;

import com.linkyoshi90.harmontide.HarmontideMod;
import com.linkyoshi90.harmontide.paint.PaintGen;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import software.bernie.geckolib.cache.texture.GeoAbstractTexture;

import javax.annotation.Nullable;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Bakes a painted texture the first time a creature in that paint is drawn (paint.PaintGen, from her own texture, her model's face
 * list and Minecraft's block textures), on a worker thread, and registers it under the name the paints jar used to ship it as
 * (textures/entity/&lt;texture&gt;_paint_&lt;paint&gt;.png). Until it's ready she is drawn unpainted, a frame or a few.
 * <p>
 * Every baked paint also gets its glow mask registered beside it, the way GeckoLib's glow layer would make one from a file: the
 * glowing pixels move from the texture to the mask. Without one GeckoLib would look for the file and crash.
 */
public final class PaintBaker {
    private static final org.slf4j.Logger LOGGER = com.mojang.logging.LogUtils.getLogger();
    private static final Map<ResourceLocation, Baked> BAKED = new ConcurrentHashMap<>();
    private static final Baked PENDING = new Baked(null);

    /** The painted pixels as baked, glow and all (Topless copies them), or null while baking or if it failed. */
    private record Baked(@Nullable PaintGen.Img full) {}

    private PaintBaker() {}

    /** The painted texture if it's ready; otherwise starts baking it (once) and gives the unpainted one. */
    public static ResourceLocation get(ResourceLocation base, String paint, ResourceLocation painted) {
        Baked b = BAKED.get(painted);
        if (b != null) return b.full() != null ? painted : base;
        if (BAKED.putIfAbsent(painted, PENDING) == null) {
            Minecraft mc = Minecraft.getInstance();
            ResourceManager resources = mc.getResourceManager();
            Util.backgroundExecutor().execute(() -> {
                PaintGen.Result result;
                try {
                    result = bake(resources, base, paint);
                } catch (Exception e) {
                    LOGGER.warn("Could not paint {} in {}", base, paint, e);
                    return;                                                     // stays pending: drawn unpainted, not retried
                }
                mc.execute(() -> register(painted, result));
            });
        }
        return base;
    }

    /** A painted texture's full pixels as ARGB (before the glow is cut out), or null if it isn't one that's baked. */
    @Nullable
    public static PaintGen.Img pixels(ResourceLocation painted) {
        Baked b = BAKED.get(painted);
        return b == null ? null : b.full();
    }

    /** After a resource reload (another pack's textures, say): bake again as they're next drawn. */
    public static void clear() {
        BAKED.clear();
    }

    private static PaintGen.Result bake(ResourceManager resources, ResourceLocation base, String paint) throws IOException {
        PaintGen.Img img = read(resources, base);
        if (img == null) throw new IOException("no texture " + base);
        String path = base.getPath();
        String model = path.substring(path.lastIndexOf('/') + 1, path.length() - ".png".length());
        int[][] faces = new int[0][];
        Optional<Resource> list = resources.getResource(HarmontideMod.id("paints/faces/" + model + ".txt"));
        if (list.isPresent()) {
            try (InputStream in = list.get().open()) {
                faces = PaintGen.parseFaces(new String(in.readAllBytes(), StandardCharsets.US_ASCII), img.w());
            }
        }
        PaintGen.Img glow = read(resources, base.withPath(path.replace(".png", "_glowmask.png")));
        return PaintGen.bake(img, paint, model, faces, glow, p -> {
            try {
                return read(resources, ResourceLocation.withDefaultNamespace("textures/" + p + ".png"));
            } catch (IOException e) {
                return null;
            }
        });
    }

    @Nullable
    private static PaintGen.Img read(ResourceManager resources, ResourceLocation id) throws IOException {
        Optional<Resource> res = resources.getResource(id);
        if (res.isEmpty()) return null;
        try (InputStream in = res.get().open(); NativeImage image = NativeImage.read(in)) {
            int w = image.getWidth(), h = image.getHeight();
            int[] px = new int[w * h];
            for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) px[y * w + x] = abgrToArgb(image.getPixelRGBA(x, y));
            return new PaintGen.Img(w, h, px);
        }
    }

    private static int abgrToArgb(int p) {
        return p & 0xFF00FF00 | (p & 0xFF) << 16 | (p >> 16) & 0xFF;
    }

    private static NativeImage image(PaintGen.Img img) {
        NativeImage out = new NativeImage(img.w(), img.h(), false);
        for (int y = 0; y < img.h(); y++) for (int x = 0; x < img.w(); x++) out.setPixelRGBA(x, y, abgrToArgb(img.px()[y * img.w() + x]));   // the swap is its own inverse
        return out;
    }

    /** On the render thread: the texture, and its glow mask cut out of it as GeckoLib does (GeoGlowingTextureMeta.createImageMask). */
    private static void register(ResourceLocation painted, PaintGen.Result result) {
        PaintGen.Img full = result.texture();
        PaintGen.Img drawn = full.copy();
        PaintGen.Img glow = new PaintGen.Img(full.w(), full.h(), new int[full.px().length]);
        if (result.glow() != null && result.glow().w() == full.w() && result.glow().h() == full.h()) {
            for (int i = 0; i < full.px().length; i++) {
                int m = result.glow().px()[i];
                if (m == 0) continue;
                int c = drawn.px()[i];
                glow.px()[i] = (m >>> 24) > 0 ? (m & 0xFF000000) | (c & 0x00FFFFFF) : c;
                drawn.px()[i] = 0;
            }
        }
        var textures = Minecraft.getInstance().getTextureManager();
        textures.register(painted, new DynamicTexture(image(drawn)));
        textures.register(GeoAbstractTexture.appendToPath(painted, "_glowmask"), new GlowMask(glow));
        BAKED.put(painted, new Baked(full));
    }

    /** A baked glow mask. A GeckoLib texture, so its glow layer takes it as made and doesn't look for a file. */
    private static final class GlowMask extends GeoAbstractTexture {
        private final PaintGen.Img pixels;

        GlowMask(PaintGen.Img pixels) {
            this.pixels = pixels;
        }

        @Override
        protected com.mojang.blaze3d.pipeline.RenderCall loadTexture(ResourceManager resourceManager, Minecraft mc) {
            return () -> uploadSimple(this.getId(), image(this.pixels), false, false);   // the upload closes the image: a new one each time
        }
    }
}
