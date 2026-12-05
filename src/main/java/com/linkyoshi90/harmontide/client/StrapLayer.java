package com.linkyoshi90.harmontide.client;

import com.linkyoshi90.harmontide.HarmontideMod;
import com.linkyoshi90.harmontide.entity.Bonded;
import com.linkyoshi90.harmontide.entity.Nsfw;
import com.linkyoshi90.harmontide.entity.girl.AbstractMonsterGirl;
import com.linkyoshi90.harmontide.entity.girl.Minotaur;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.cache.object.GeoQuad;
import software.bernie.geckolib.cache.object.GeoVertex;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

import java.util.IdentityHashMap;
import java.util.Map;

/**
 * A plain shape at the hips, and only while this body is the one behind.
 * A grown girl wears it as a strap, with a belt. A grown bull wears the same shape and no belt.
 * Babies and anyone of childlike height stay without it. It is hidden while nsfw is off, and hidden the rest of the time.
 */
public class StrapLayer extends GeoRenderLayer<AbstractMonsterGirl> {
    private static final RenderType TYPE = RenderType.entityCutoutNoCull(HarmontideMod.id("textures/entity/strap.png"));
    private static final int SKIN = 0, TIP = 1, LEATHER = 2;
    /** Model units per block. */
    private static final float U = 1.0F / 16.0F;

    /** Hip center y, front z, back z, half width. Measured once per shared model. */
    private final Map<GeoBone, float[]> hips = new IdentityHashMap<>();

    public StrapLayer(GirlRenderer renderer) {
        super(renderer);
    }

    @Override
    public void renderForBone(PoseStack pose, AbstractMonsterGirl girl, GeoBone bone, RenderType renderType, MultiBufferSource buffers,
                              VertexConsumer buffer, float partialTick, int light, int overlay) {
        if (!bone.getName().equals("body") || !shown(girl)) return;
        float[] hip = this.hips.computeIfAbsent(bone, StrapLayer::measure);
        if (hip[3] <= 0.0F) return;
        float y = hip[0] - 0.35F;
        float front = hip[1];
        float back = hip[2];
        float half = hip[3];
        VertexConsumer v = buffers.getBuffer(TYPE);
        Boxes b = new Boxes(pose.last(), v, light, overlay);

        float root = front - 1.15F;
        float shaft = front - 5.7F;
        float tip = front - 7.15F;
        b.box(-0.85F, y - 0.75F, root, 0.85F, y + 0.75F, front + 0.15F, SKIN);
        b.box(-0.55F, y - 0.52F, shaft, 0.55F, y + 0.52F, root, SKIN);
        b.box(-0.7F, y - 0.66F, tip, 0.7F, y + 0.66F, shaft + 0.2F, TIP);

        if (girl instanceof Minotaur mino && mino.isMale()) return;
        float y0 = y - 0.28F, y1 = y + 0.28F;
        float f = front + 0.05F;
        b.box(-half - 0.18F, y0, f - 0.22F, half + 0.18F, y1, f, LEATHER);
        b.box(-half - 0.18F, y0, back, half + 0.18F, y1, back + 0.22F, LEATHER);
        b.box(-half - 0.18F, y0, f, -half, y1, back, LEATHER);
        b.box(half, y0, f, half + 0.18F, y1, back, LEATHER);
    }

    /** The one behind, grown, and the option on. Other men stay out. */
    private static boolean shown(AbstractMonsterGirl girl) {
        if (!Nsfw.on() || !Nsfw.mounting(girl)) return false;
        if (girl.isBaby() || girl.getBbHeight() < Bonded.CHILDLIKE_HEIGHT) return false;
        if (girl instanceof Minotaur mino && mino.isMale()) return true;
        return !Nsfw.man(girl);
    }

    /** y, front, back, half. The wide cubes beside the pivot are the hips. The chest sits higher and is left out. */
    private static float[] measure(GeoBone body) {
        float pivot = body.getPivotY();
        float front = Float.POSITIVE_INFINITY, back = Float.NEGATIVE_INFINITY, half = 0.0F, y = 0.0F;
        int n = 0;
        for (GeoCube cube : body.getCubes()) {
            if (cube.size() == null || cube.size().x < 4.0 || cube.quads() == null) continue;
            float minY = Float.POSITIVE_INFINITY, maxY = Float.NEGATIVE_INFINITY;
            float minZ = Float.POSITIVE_INFINITY, maxZ = Float.NEGATIVE_INFINITY, maxAbsX = 0.0F;
            int verts = 0;
            for (GeoQuad quad : cube.quads()) {
                if (quad == null || quad.vertices() == null) continue;
                for (GeoVertex vertex : quad.vertices()) {
                    float x = vertex.position().x() / U;
                    float yy = vertex.position().y() / U;
                    float z = vertex.position().z() / U;
                    minY = Math.min(minY, yy);
                    maxY = Math.max(maxY, yy);
                    minZ = Math.min(minZ, z);
                    maxZ = Math.max(maxZ, z);
                    maxAbsX = Math.max(maxAbsX, Math.abs(x));
                    verts++;
                }
            }
            if (verts == 0 || Math.abs((minY + maxY) * 0.5F - pivot) > 2.6F) continue;
            front = Math.min(front, minZ);
            back = Math.max(back, maxZ);
            half = Math.max(half, maxAbsX);
            y += (minY + maxY) * 0.5F;
            n++;
        }
        if (n == 0) return new float[] { pivot + 0.6F, -2.0F, 1.2F, 2.4F };
        return new float[] { y / n, front, back, half };
    }

    /** Boxes in model units. Each face takes one quarter of the texture. */
    private record Boxes(PoseStack.Pose pose, VertexConsumer v, int light, int overlay) {
        void box(float x0, float y0, float z0, float x1, float y1, float z1, int cell) {
            float u0 = (cell % 2) * 0.5F, v0 = (cell / 2) * 0.5F;
            this.quad(u0, v0, 0, 0, -1, x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0);
            this.quad(u0, v0, 0, 0, 1, x1, y0, z1, x1, y1, z1, x0, y1, z1, x0, y0, z1);
            this.quad(u0, v0, -1, 0, 0, x0, y0, z1, x0, y1, z1, x0, y1, z0, x0, y0, z0);
            this.quad(u0, v0, 1, 0, 0, x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1);
            this.quad(u0, v0, 0, 1, 0, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0);
            this.quad(u0, v0, 0, -1, 0, x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1);
        }

        private void quad(float u, float w, float nx, float ny, float nz, float... c) {
            float[][] uv = {{u, w + 0.5F}, {u, w}, {u + 0.5F, w}, {u + 0.5F, w + 0.5F}};
            for (int i = 0; i < 4; i++) {
                this.v.addVertex(this.pose, c[i * 3] * U, c[i * 3 + 1] * U, c[i * 3 + 2] * U).setColor(-1).setUv(uv[i][0], uv[i][1])
                        .setOverlay(this.overlay).setLight(this.light).setNormal(this.pose, nx, ny, nz);
            }
        }
    }
}
