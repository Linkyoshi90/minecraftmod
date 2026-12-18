package com.linkyoshi90.harmontide.client;

import net.minecraft.resources.ResourceLocation;

import javax.annotation.Nullable;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * A texture in a Harmontide paint: textures/entity/&lt;name&gt;_paint_&lt;paint&gt;.png, baked in the game the first time it is drawn
 * (PaintBaker, from paint.PaintGen). Until then, a moment, she is drawn unpainted.
 */
final class Paints {
    private static final Map<String, ResourceLocation> CACHE = new ConcurrentHashMap<>();

    private Paints() {}

    /** The paint to draw: hers (once the paints jar was optional, null without it). */
    @Nullable
    static String shown(@Nullable String paint) {
        return paint;
    }

    /** Jello, ghost and stained glass are see-through: drawn translucent. */
    static boolean translucent(@Nullable String paint) {
        return "jello".equals(paint) || "ghost".equals(paint) || "stained_glass".equals(paint) || "gummy".equals(paint) || "hologram".equals(paint);
    }

    /** Her texture in the paint, or the texture itself while the paint is still baking (or for no paint). */
    static ResourceLocation of(ResourceLocation texture, @Nullable String paint) {
        if (paint == null) return texture;
        ResourceLocation painted = CACHE.computeIfAbsent(texture.getPath() + "#" + paint, k -> texture.withPath(texture.getPath().replace(".png", "_paint_" + paint + ".png")));
        return PaintBaker.get(texture, paint, painted);
    }
}
