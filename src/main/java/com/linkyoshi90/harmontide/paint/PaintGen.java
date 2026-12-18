package com.linkyoshi90.harmontide.paint;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.zip.CRC32;

/**
 * Every Harmontide paint, made from a creature's own texture when the game first needs it (client/PaintBaker), instead of
 * the 90,000 pictures the paints jar used to ship. A line-by-line port of tools/gen_paints.py (PAINTS.md lists the paints):
 * the same rules, Python's own random numbers (PyRandom) and integer rounding, so the result is the picture the script made.
 * Plain Java on ARGB arrays, no Minecraft, so tools can run it too.
 * <p>
 * The faces come from assets/harmontide/paints/faces/&lt;model&gt;.txt (gen_paints.py writes them from the geo file): per face
 * {hair, face, dir, x, y, w, h} in texture pixels, dir indexing DIRS. A model without them paints as one big face.
 */
public final class PaintGen {
    public static final int NORTH = 0, UP = 4, DOWN = 5;

    /** A texture: width, height and ARGB pixels, row by row. */
    public record Img(int w, int h, int[] px) {
        public Img copy() {
            return new Img(this.w, this.h, this.px.clone());
        }

        int at(int x, int y) {
            return this.px[y * this.w + x];
        }
    }

    /** Vanilla textures by name ("obsidian" is block/obsidian, "entity/cow/cow" a path under textures/), or null if missing. */
    public interface Vanilla {
        Img get(String path);
    }

    /** The painted texture and its glow mask (null when nothing on her glows). */
    public record Result(Img texture, Img glow) {}

    public static final List<String> COLOURS = List.of("blue", "red", "green", "yellow", "purple", "black", "inverted");
    static final Map<String, Double> HUES = Map.of("blue", 0.58, "red", 0.0, "green", 0.33, "yellow", 0.14, "purple", 0.77);
    /** The paints with glowing parts of their own (PaintGlowLayer). */
    public static final Set<String> GLOWING = Set.of("glow", "magma", "thunder", "neon", "circuit", "lava_lamp", "sculk", "redstone_lamp",
            "crying_obsidian", "shroomlight", "sea_lantern", "redstone", "glowstone");
    /** treat()'s own paints; every other treat goes through finish(). */
    private static final Set<String> OWN_TREATS = Set.of("chocolate", "icecream", "strawberry", "jello", "milk", "gold", "marble", "galaxy", "ghost", "honey", "rainbow");
    private static final Map<String, String> COPPER_BLOCK = Map.of("copper", "copper_block", "copper_exposed", "exposed_copper",
            "copper_weathered", "weathered_copper", "copper_oxidized", "oxidized_copper");
    private static final String[] PANE_GLASS = {"red", "blue", "yellow", "green", "purple", "orange"};
    private static final int[] COW_HIDE = {22, 5, 20, 20};
    private static final Map<String, String> BLOCKS = new HashMap<>();

    static {
        String[] b = {"lapis", "lapis_block", "bookshelf", "bookshelf", "glazed", "blue_glazed_terracotta", "redstone_lamp", "redstone_lamp_on",
                "netherite", "netherite_block", "purpur", "purpur_block", "crying_obsidian", "crying_obsidian", "shroomlight", "shroomlight",
                "end_stone", "end_stone", "hay_bale", "hay_block_side", "ancient_debris", "ancient_debris_side", "sea_lantern", "sea_lantern",
                "redstone", "redstone_block", "glowstone", "glowstone", "cherry", "cherry_planks", "terracotta", "terracotta", "tnt", "tnt_side",
                "warped", "warped_planks", "dripstone", "dripstone_block", "brain_coral", "brain_coral_block", "crimson", "crimson_planks",
                "bone", "bone_block_side", "bamboo", "bamboo_block", "sponge", "sponge", "soul_sand", "soul_sand", "nether_wart", "nether_wart_block",
                "mycelium", "mycelium_top", "basalt", "basalt_side", "blue_ice", "blue_ice", "chorus", "chorus_plant", "calcite", "calcite",
                "tuff", "tuff", "mud_brick", "mud_bricks", "deepslate", "deepslate", "oak", "oak_planks", "gilded", "gilded_blackstone"};
        for (int i = 0; i < b.length; i += 2) BLOCKS.put(b[i], b[i + 1]);
    }

    private static final Map<String, String> TILED = Map.of("prismarine", "prismarine", "amethyst", "amethyst_block", "sculk", "sculk", "mushroom", "red_mushroom_block");

    private static int[][] hexes(String... h) {
        int[][] out = new int[h.length][];
        for (int i = 0; i < h.length; i++) {
            int v = Integer.parseInt(h[i].substring(1), 16);
            out[i] = new int[]{v >> 16 & 255, v >> 8 & 255, v & 255};
        }
        return out;
    }

    private static final int[][] MILK_CHOC = hexes("#3a2214", "#6a3e22", "#94603a", "#b8845a", "#d8aa80");
    private static final int[][] DARK_CHOC = hexes("#1e0e06", "#3a1e10", "#5a3018", "#7a4826", "#a06a42");
    private static final int[][] PINK_CREAM = hexes("#c86a88", "#e890a8", "#f6b8c8", "#fcd8e2", "#fff2f6");
    private static final int[][] BERRY = hexes("#7a0e18", "#b01e28", "#d8323a", "#ec5a5a", "#f89090");
    private static final int[][] LEAF = hexes("#1e4a1a", "#2e6a26", "#46902e", "#6ab840");
    private static final int[][] MARBLE = hexes("#6a6a6c", "#a6a4a0", "#cac8c2", "#e4e2dc", "#f6f4f0");
    private static final int[][] NIGHT = hexes("#060818", "#141a40", "#2a2a6a", "#4a3a8a", "#7a5ab0");
    private static final int[][] HONEY = hexes("#5a2402", "#8a4206", "#c06a0e", "#e8961e", "#fcc860");
    private static final int[][] SPRINKLES = hexes("#f8e040", "#5ac8f0", "#8ae060", "#f8f8f8", "#b07ae8");
    private static final int[][] PEARL = hexes("#b8b0c0", "#d8d2e0", "#ece8f2", "#f8f6fc", "#ffffff");
    private static final int[][] CHROME = hexes("#1e2024", "#4a4e56", "#8a909a", "#c8ccd4", "#ffffff");
    private static final int[][] AURORA = hexes("#2af08a", "#3ad8c8", "#5aa0f0", "#8a6af0", "#c86ae8");
    private static final int[][] CAMO = hexes("#2e3a1e", "#5a6a32", "#8a7a4a", "#2a2420");
    private static final int[][] BLOSSOM = hexes("#c86a8a", "#e890a8", "#f6b8c8", "#fcd8e2", "#fff2f6");
    private static final int[][] SEPIA = hexes("#2e2014", "#5a4028", "#8a6a44", "#b8966a", "#e2cca4");
    private static final int[][] NIGHTBODY = hexes("#0a0a14", "#14141e", "#20202e", "#2e2e40", "#40405a");
    private static final int[][] SUNSET = hexes("#f8c040", "#f88a3a", "#e8584a", "#b8407a", "#6a3a9a");
    private static final int[][] STORM = hexes("#2a2e3a", "#3e4452", "#5a6070", "#7a8090", "#a0a6b4");
    private static final int[][] NEON_TUBES = {{255, 60, 200}, {60, 230, 255}, {150, 255, 70}, {255, 230, 60}};
    private static final int[][] TERRAZZO = {{214, 96, 70}, {70, 120, 170}, {230, 180, 70}, {90, 150, 110}, {60, 56, 60}};
    private static final int[][] CLOVER = hexes("#1e4a24", "#2a6a30", "#3a8a3a", "#5aaa4a", "#9ad87a");
    private static final int[][] POLKA = {{232, 70, 90}, {60, 120, 210}, {250, 200, 60}, {70, 170, 120}, {160, 90, 200}};
    private static final int[][] GIRAFFE = {{150, 86, 34}, {176, 104, 44}, {128, 70, 28}};
    private static final int[][] TILES = {{40, 90, 170}, {230, 190, 60}, {190, 60, 50}, {60, 150, 120}, {240, 240, 230}};
    private static final int[][] LEOPARD = hexes("#8a5a24", "#c8903a", "#e8b860", "#f8e0a0");
    private static final int[][] AUTUMN = {{200, 70, 30}, {230, 140, 40}, {240, 190, 60}, {150, 50, 30}, {120, 90, 40}};
    private static final int[][] TARTAN = {{160, 30, 40}, {30, 60, 40}, {240, 210, 90}};
    private static final int[][] WASH = {{120, 180, 230}, {240, 150, 170}, {160, 210, 140}, {250, 210, 120}, {190, 160, 230}};
    private static final int[][] DENIM = hexes("#1e2e5a", "#2e4a82", "#4a6aa8", "#7a96c8");
    private static final int[][] PASTEL = {{240, 150, 186}, {140, 196, 240}, {244, 214, 110}, {150, 214, 150}, {196, 160, 236}};
    private static final int[][] DOUGH = hexes("#7a4a24", "#b07838", "#d6a460", "#ecca8c");
    private static final int[][] ROSE = hexes("#b02a54", "#e0607e", "#f39ab0", "#ffd2de");
    private static final int[][] VINE = hexes("#1e3a14", "#2e5a1e", "#467a2a", "#62a03a");
    private static final int[][] PATCH = {{200, 90, 80}, {90, 140, 190}, {230, 196, 110}, {120, 170, 110}, {190, 130, 180}, {236, 226, 206}};
    private static final int[][] FIREWORK = {{248, 80, 120}, {90, 220, 250}, {250, 214, 70}};
    private static final int[][] HEART = {{0, 1}, {0, 3}, {1, 0}, {1, 1}, {1, 2}, {1, 3}, {1, 4}, {2, 1}, {2, 2}, {2, 3}, {3, 2}};
    private static final int[][] CLOVER_LEAF = {{3, 1}, {2, 2}, {4, 2}, {3, 3}, {3, 4}};

    private PaintGen() {}

    // --- the little helpers, as Python has them ------------------------------------------------------------------------

    static int r(int p) { return p >> 16 & 255; }
    static int g(int p) { return p >> 8 & 255; }
    static int b(int p) { return p & 255; }
    static int a(int p) { return p >>> 24; }

    static int argb(int r, int g, int b, int a) {
        return (a & 255) << 24 | (r & 255) << 16 | (g & 255) << 8 | (b & 255);
    }

    static int argb(int[] c, int a) {
        return argb(c[0], c[1], c[2], a);
    }

    static double lum(int r, int g, int b) {
        return (0.299 * r + 0.587 * g + 0.114 * b) / 255.0;
    }

    /** Python's float %: the sign of the divisor. */
    static double pmod(double x, double m) {
        double r = x % m;
        return r != 0 && (r < 0) != (m < 0) ? r + m : r;
    }

    static int[] rampPick(int[][] ramp, double t) {
        t = Math.max(0.0, Math.min(0.999, t));
        double i = t * (ramp.length - 1);
        int[] a = ramp[(int) i], b = ramp[(int) i + 1];
        double f = i - (int) i;
        return new int[]{(int) (a[0] + (b[0] - a[0]) * f), (int) (a[1] + (b[1] - a[1]) * f), (int) (a[2] + (b[2] - a[2]) * f)};
    }

    /** harpy_lib.noise. */
    static double noise(long x, long y, long seed) {
        long h = (x * 374761393L + y * 668265263L + seed * 2147483647L) & 0xFFFFFFFFL;
        h = ((h ^ (h >> 13)) * 1274126177L) & 0xFFFFFFFFL;
        return ((h ^ (h >> 16)) & 0xFFFF) / 65535.0;
    }

    /** girl_lib.blob: soft round blobs on a jittered grid. */
    static double blob(int x, int y, int seed, int cell, double rmin, double rmax) {
        cell = Math.max(2, cell);
        double best = 0.0;
        int c0x = Math.floorDiv(x, cell), c0y = Math.floorDiv(y, cell);
        for (int gy = -1; gy <= 1; gy++) for (int gx = -1; gx <= 1; gx++) {
            int ix = c0x + gx, iy = c0y + gy;
            if (noise(ix, iy, seed) < 0.35) continue;
            double px = (ix + 0.2 + 0.6 * noise(ix, iy, seed + 1)) * cell;
            double py = (iy + 0.2 + 0.6 * noise(ix, iy, seed + 2)) * cell;
            double rad = rmin + (rmax - rmin) * noise(ix, iy, seed + 3);
            double d = Math.hypot(x + 0.5 - px, y + 0.5 - py);
            if (d < rad) best = Math.max(best, 1 - d / rad);
        }
        return best;
    }

    /** colorsys.rgb_to_hsv on 0..1 floats. */
    static double[] rgbToHsv(double r, double g, double b) {
        double maxc = Math.max(r, Math.max(g, b)), minc = Math.min(r, Math.min(g, b));
        double v = maxc;
        if (minc == maxc) return new double[]{0.0, 0.0, v};
        double s = (maxc - minc) / maxc;
        double rc = (maxc - r) / (maxc - minc), gc = (maxc - g) / (maxc - minc), bc = (maxc - b) / (maxc - minc);
        double h;
        if (r == maxc) h = bc - gc;
        else if (g == maxc) h = 2.0 + rc - bc;
        else h = 4.0 + gc - rc;
        return new double[]{pmod(h / 6.0, 1.0), s, v};
    }

    static double[] hsvToRgb(double h, double s, double v) {
        if (s == 0.0) return new double[]{v, v, v};
        int i = (int) (h * 6.0);
        double f = h * 6.0 - i;
        double p = v * (1.0 - s), q = v * (1.0 - s * f), t = v * (1.0 - s * (1.0 - f));
        return switch (Math.floorMod(i, 6)) {
            case 0 -> new double[]{v, t, p};
            case 1 -> new double[]{q, v, p};
            case 2 -> new double[]{p, v, t};
            case 3 -> new double[]{p, q, v};
            case 4 -> new double[]{t, p, v};
            default -> new double[]{v, p, q};
        };
    }

    static int[] scale(int[] c, double k) {
        return new int[]{(int) (c[0] * k), (int) (c[1] * k), (int) (c[2] * k)};
    }

    static int[] rgb(int r, int g, int b) {
        return new int[]{r, g, b};
    }

    /** vanilla(): rows of a 16x16 texture, square (an animated strip's first frame). */
    private static final class Tex {
        final int[] px;
        final int w, h;

        Tex(Img img) {
            this.w = img.w();
            this.h = Math.min(img.h(), img.w());
            this.px = img.px();
        }

        int at(int x, int y) {
            return this.px[y * this.w + x];
        }
    }

    private final static class Ctx {
        final Vanilla vanilla;
        final Map<String, Tex> cache = new HashMap<>();

        Ctx(Vanilla vanilla) {
            this.vanilla = vanilla;
        }

        Tex tex(String block) {
            return this.cache.computeIfAbsent(block, k -> {
                Img img = this.vanilla.get(k.contains("/") ? k : "block/" + k);
                return img == null ? new Tex(new Img(1, 1, new int[]{0xFFFF00FF})) : new Tex(img);
            });
        }

        /** vtile(): the texture tiled over a face, each face shifted by its index, darkened by k. Returns ARGB (its own alpha). */
        int vtile(String block, int xx, int yy, int i, double k, int sx, int sy, int[] region) {
            Tex t = this.tex(block);
            int x0 = 0, y0 = 0, w = t.w, h = t.h;
            if (region != null) {
                x0 = region[0];
                y0 = region[1];
                w = region[2];
                h = region[3];
            }
            int p = t.at(x0 + Math.floorMod(xx + sx * i, w), y0 + Math.floorMod(yy + sy * i, h));
            return argb(Math.min(255, (int) (r(p) * k)), Math.min(255, (int) (g(p) * k)), Math.min(255, (int) (b(p) * k)), a(p));
        }

        int vtile(String block, int xx, int yy, int i, double k) {
            return this.vtile(block, xx, yy, i, k, 7, 5, null);
        }

        /** vanilla(block)[row][col], 16x16. */
        int vanilla(String block, int row, int col) {
            Tex t = this.tex(block);
            return t.at(Math.floorMod(col, Math.min(16, t.w)), Math.floorMod(row, Math.min(16, t.h)));
        }
    }

    static int[] rgbOf(int p) {
        return new int[]{r(p), g(p), b(p)};
    }

    // --- the paints ------------------------------------------------------------------------------------------------------

    /**
     * Her texture in this paint, and its glow mask: the paint's own glowing parts over her species' (speciesGlow, may be null),
     * or her species' mask alone, or null.
     */
    public static Result bake(Img img, String paint, String model, int[][] faces, Img speciesGlow, Vanilla vanilla) {
        Ctx ctx = new Ctx(vanilla);
        if (GLOWING.contains(paint)) {
            Img[] tm = finish(img, paint, model, faces, ctx);
            Img mask = tm[1];
            if (speciesGlow != null && speciesGlow.w() == mask.w() && speciesGlow.h() == mask.h()) {
                for (int i = 0; i < mask.px().length; i++) if (a(mask.px()[i]) == 0) mask.px()[i] = speciesGlow.px()[i];
            }
            return new Result(tm[0], mask);
        }
        Img tex = COLOURS.contains(paint) ? colour(img, paint) : treat(img, paint, model, faces, ctx);
        return new Result(tex, speciesGlow == null ? null : speciesGlow.copy());
    }

    static boolean skinish(double h, double s, double v) {
        return 0.0 <= h && h <= 0.12 && 0.12 < s && s < 0.65 && v > 0.45;
    }

    /** The most common hue among her saturated, non-skin pixels (Counter.most_common: ties go to the first seen). */
    static double dominantHue(Img img) {
        int[] count = new int[36];
        int[] first = new int[36];
        java.util.Arrays.fill(first, Integer.MAX_VALUE);
        int order = 0;
        boolean any = false;
        for (int p : img.px()) {
            if (a(p) == 0) continue;
            double[] hsv = rgbToHsv(r(p) / 255.0, g(p) / 255.0, b(p) / 255.0);
            if (hsv[1] > 0.25 && hsv[2] > 0.2 && !skinish(hsv[0], hsv[1], hsv[2])) {
                int k = Math.floorMod((int) Math.rint(hsv[0] * 36), 36);
                if (count[k]++ == 0) first[k] = order++;
                any = true;
            }
        }
        if (!any) return 0.08;
        int best = -1;
        for (int k = 0; k < 36; k++) {
            if (count[k] == 0) continue;
            if (best < 0 || count[k] > count[best] || count[k] == count[best] && first[k] < first[best]) best = k;
        }
        return best / 36.0;
    }

    /** paint(): the seven colour paints. */
    static Img colour(Img img, String name) {
        Img out = img.copy();
        int[] px = out.px();
        if (name.equals("inverted")) {
            for (int i = 0; i < px.length; i++) {
                int p = px[i];
                if (a(p) != 0) px[i] = argb(255 - r(p), 255 - g(p), 255 - b(p), a(p));
            }
            return out;
        }
        if (name.equals("black")) {
            for (int i = 0; i < px.length; i++) {
                int p = px[i];
                int l = (int) ((0.299 * r(p) + 0.587 * g(p) + 0.114 * b(p)) * 0.72);
                px[i] = argb(l, l, l < 245 ? (int) (l * 1.04) : l, a(p));
            }
            return out;
        }
        double target = HUES.get(name);
        double dom = dominantHue(img);
        double shift = target - dom;
        for (int i = 0; i < px.length; i++) {
            int p = px[i];
            if (a(p) == 0) continue;
            double[] hsv = rgbToHsv(r(p) / 255.0, g(p) / 255.0, b(p) / 255.0);
            double h = hsv[0], s = hsv[1], v = hsv[2];
            if (s < 0.12) continue;
            if (skinish(h, s, v) || Math.abs(pmod(h - dom + 0.5, 1.0) - 0.5) < 0.08) {
                h = target;
                s = Math.max(s, 0.38);
            } else {
                h = pmod(h + shift, 1.0);
            }
            double[] c = hsvToRgb(h, Math.min(1.0, s), v);
            px[i] = argb((int) (c[0] * 255), (int) (c[1] * 255), (int) (c[2] * 255), a(p));
        }
        return out;
    }

    static int dripLen(int seed, int col, int h, double longer) {
        PyRandom rnd = new PyRandom((long) seed * 7919 + Math.floorDiv(col, 2));
        double base = 0.2 + 0.35 * (0.5 + 0.5 * Math.sin(col * 0.9 + seed));
        if (rnd.random() < 0.18) base += 0.45;
        return Math.max(1, (int) (h * Math.min(0.95, base * longer)));
    }

    static Img treat(Img img, String name, String model, int[][] fs, Ctx ctx) {
        if (!OWN_TREATS.contains(name)) return finish(img, name, model, fs, ctx)[0];
        int W = img.w(), H = img.h();
        Img out = img.copy();
        int[] o = out.px();
        if (name.equals("gold") || name.equals("marble") || name.equals("galaxy") || name.equals("ghost")) {
            PyRandom rnd = new PyRandom(model + name);
            for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) {
                int p = o[y * W + x];
                int r = r(p), g = g(p), b = b(p), a = a(p);
                if (a == 0) continue;
                double l = lum(r, g, b);
                if (name.equals("ghost")) {
                    o[y * W + x] = l < 0.22 ? argb(r, g, b, 235) : argb((int) (200 + 50 * l), (int) (228 + 27 * l), 255, 140);
                    continue;
                }
                if (l < 0.22) continue;
                int[] c;
                if (name.equals("gold")) {
                    c = rnd.random() < 0.01 ? rgb(255, 252, 220) : rgbOf(ctx.vtile("gold_block", x, y, 0, 0.7 + 0.45 * l));
                } else if (name.equals("marble")) {
                    c = rampPick(MARBLE, 0.3 + 0.6 * l);
                } else {
                    double n = 0.5 + 0.5 * Math.sin(x * 0.21 + Math.sin(y * 0.13) * 2.5);
                    c = rnd.random() < 0.015 ? rgb(255, 250, 220) : rampPick(NIGHT, 0.2 + 0.5 * l + 0.3 * n);
                }
                o[y * W + x] = argb(c, a);
            }
            if (name.equals("marble")) {
                for (int i = 0; i < fs.length; i++) {
                    int[] f = fs[i];
                    int x0 = f[3], y0 = f[4], fw = f[5], fh = f[6];
                    if (f[1] != 0 || fh < 3) continue;
                    double[][] veins = {{0.35, 0.45}, {0.25, 0.8}};
                    for (int v = 0; v < 2; v++) {
                        double amp = veins[v][0], freq = veins[v][1];
                        for (int xx = 0; xx < fw; xx++) {
                            int y = y0 + (int) (fh * (0.3 + 0.4 * v + amp * Math.sin(xx * freq + i * 1.7 + v * 2.1)));
                            int x = x0 + xx;
                            if (y < H && x < W && y >= 0 && a(o[y * W + x]) != 0) {
                                int q = img.at(x, y);
                                if (lum(r(q), g(q), b(q)) >= 0.22) o[y * W + x] = argb(96, 94, 92, a(o[y * W + x]));
                            }
                        }
                    }
                }
            }
            return out;
        }
        if (name.equals("rainbow")) {
            for (int i = 0; i < fs.length; i++) {
                int[] f = fs[i];
                if (f[1] != 0) continue;
                int x0 = f[3], y0 = f[4], fw = f[5], fh = f[6];
                for (int yy = 0; yy < fh; yy++) {
                    double hue = pmod((i / 6) * 0.11 + (double) yy / Math.max(1, fh) * 0.12, 1.0);
                    for (int xx = 0; xx < fw; xx++) {
                        int x = x0 + xx, y = y0 + yy;
                        if (y >= H || x >= W || a(img.at(x, y)) == 0) continue;
                        int q = img.at(x, y);
                        double l = lum(r(q), g(q), b(q));
                        if (l < 0.22) continue;
                        double[] c = hsvToRgb(hue, 0.6, 0.55 + 0.45 * l);
                        o[y * W + x] = argb((int) (c[0] * 255), (int) (c[1] * 255), (int) (c[2] * 255), a(q));
                    }
                }
            }
            return out;
        }
        if (name.equals("jello") || name.equals("milk")) {
            PyRandom rnd = new PyRandom(model);
            for (int i = 0; i < o.length; i++) {
                int p = o[i];
                int r = r(p), g = g(p), b = b(p), a = a(p);
                if (a == 0) continue;
                double l = lum(r, g, b);
                if (name.equals("milk")) {
                    if (l < 0.22) continue;
                    double t = 0.82 + 0.18 * l;
                    o[i] = argb((int) (252 * t), (int) (247 * t), (int) (236 * t), a);
                } else {
                    int r2 = Math.min(255, (int) (r * 1.08 + 12)), g2 = Math.min(255, (int) (g * 1.08 + 12)), b2 = Math.min(255, (int) (b * 1.08 + 12));
                    boolean sparkle = rnd.random() < 0.012;
                    o[i] = sparkle ? argb(255, 255, 255, 235) : argb(r2, g2, b2, Math.min(a, l > 0.18 ? 175 : 230));
                }
            }
            return out;
        }
        if (name.equals("chocolate")) {
            for (int i = 0; i < o.length; i++) {
                int p = o[i];
                if (a(p) != 0) o[i] = argb(rampPick(MILK_CHOC, lum(r(p), g(p), b(p)) * 1.1), a(p));
            }
        }
        for (int i = 0; i < fs.length; i++) {
            int[] f = fs[i];
            boolean hair = f[0] != 0, face = f[1] != 0;
            int dir = f[2], x0 = f[3], y0 = f[4], fw = f[5], fh = f[6];
            int[][] coat;
            double longer;
            boolean where;
            switch (name) {
                case "chocolate" -> { coat = DARK_CHOC; longer = 1.0; where = true; }
                case "icecream" -> { coat = PINK_CREAM; longer = 0.7; where = hair; }
                case "honey" -> { coat = HONEY; longer = 1.0; where = hair || dir == UP; }
                default -> { coat = BERRY; longer = 0.0; where = hair; }
            }
            if (!where) continue;
            PyRandom rnd = new PyRandom((long) i * 31 + model.length());
            for (int xx = 0; xx < fw; xx++) {
                int x = x0 + xx;
                int length;
                if (dir == UP) length = fh;
                else if (dir == DOWN) length = 0;
                else if (face) length = Math.min(2, fh);
                else if (name.equals("strawberry")) length = fh;
                else length = dripLen(i, xx, fh, longer);
                for (int yy = 0; yy < length; yy++) {
                    int y = y0 + yy;
                    if (y >= H || x >= W || a(o[y * W + x]) == 0) continue;
                    int q = img.at(x, y);
                    int[] c;
                    if (name.equals("strawberry")) {
                        if (dir == UP && (xx + yy) % 2 == 0) c = rampPick(LEAF, 0.4 + 0.4 * rnd.random());
                        else if (yy % 4 == 1 && xx % 4 == (yy / 4 % 2) * 2) c = rgb(248, 224, 96);
                        else c = rampPick(coat, 0.35 + 0.6 * lum(r(q), g(q), b(q)));
                    } else {
                        double t = 0.45 + 0.3 * lum(r(q), g(q), b(q));
                        if (yy == length - 1 && dir != UP) t -= 0.15;
                        if (xx % 5 == 1 && yy < length - 1) t += 0.25;
                        c = rampPick(coat, t);
                        if (name.equals("honey")) c = rgbOf(ctx.vtile("honey_block_side", xx, yy, i, 0.55 + 0.7 * t));
                        if (name.equals("icecream") && rnd.random() < 0.05) c = SPRINKLES[rnd.randrange(SPRINKLES.length)];
                    }
                    o[y * W + x] = argb(c, 255);
                }
            }
        }
        return out;
    }

    /** finish(): the paints since 2026-10-25. {texture, glow mask or null}. */
    static Img[] finish(Img img, String name, String model, int[][] fs, Ctx ctx) {
        int W = img.w(), Hh = img.h();
        Img out = img.copy();
        int[] o = out.px();
        Img maskImg = GLOWING.contains(name) ? new Img(W, Hh, new int[W * Hh]) : null;
        int[] mask = maskImg == null ? null : maskImg.px();
        int[] fm = new int[W * Hh];
        java.util.Arrays.fill(fm, -1);
        for (int i = 0; i < fs.length; i++) {
            int[] f = fs[i];
            for (int yy = 0; yy < f[6]; yy++) for (int xx = 0; xx < f[5]; xx++) {
                int x = f[3] + xx, y = f[4] + yy;
                if (x < W && y < Hh && x >= 0 && y >= 0) fm[y * W + x] = i;
            }
        }
        long gummyHue = 0;
        if (name.equals("gummy")) {
            CRC32 crc = new CRC32();
            crc.update(model.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            gummyHue = crc.getValue() % 360;
        }
        for (int y = 0; y < Hh; y++) for (int x = 0; x < W; x++) {
            int p = o[y * W + x];
            int r = r(p), g = g(p), b = b(p), a = a(p);
            if (a == 0) continue;
            double l = lum(r, g, b);
            int fi = fm[y * W + x];
            int xx, yy, fw, fh, i;
            boolean hair, face;
            if (fi >= 0) {
                int[] f = fs[fi];
                xx = x - f[3];
                yy = y - f[4];
                fw = f[5];
                fh = f[6];
                hair = f[0] != 0;
                face = f[1] != 0;
                i = fi;
            } else {
                xx = x;
                yy = y;
                fw = 8;
                fh = 8;
                hair = false;
                face = false;
                i = 0;
            }
            boolean edge = xx == 0 || xx == fw - 1 || yy == 0 || yy == fh - 1;
            boolean darkFace = l < 0.22 && face;
            int[] c;
            if (name.startsWith("copper")) {
                if (l < 0.22) continue;
                c = rgbOf(ctx.vtile(COPPER_BLOCK.get(name), xx, yy, i, 0.7 + 0.45 * l));
            } else if (name.equals("glow")) {
                if (darkFace) continue;
                boolean neon = edge || (!hair && (xx + 2 * yy) % 11 == 0 && fw > 3);
                c = neon ? rampPick(NEON_TUBES, 0.6 + 0.3 * l) : rampPick(NIGHTBODY, 0.2 + 0.6 * l);
                if (neon) mask[y * W + x] = argb(c, 255);
            } else if (name.equals("magma")) {
                if (darkFace) continue;
                int[] v = rgbOf(ctx.vtile("magma", xx, yy, i, 1.0));
                boolean crack = v[0] > 200 && v[1] > 90;
                c = crack ? v : scale(v, 0.75 + 0.4 * l);
                if (crack) mask[y * W + x] = argb(c, 255);
            } else if (name.equals("ink")) {
                if (l < 0.35 || edge) c = rgb(24, 22, 26);
                else if (l < 0.6 && (xx + yy) % 3 == 0) c = rgb(120, 118, 124);
                else c = rgb((int) (232 + 20 * l), (int) (230 + 20 * l), (int) (226 + 20 * l));
            } else if (name.equals("pumpkin")) {
                if (darkFace) continue;
                c = hair ? rampPick(VINE, 0.3 + 0.5 * l) : rgbOf(ctx.vtile("pumpkin_side", xx, yy, i, 0.7 + 0.45 * l));
            } else if (name.equals("frost")) {
                if (darkFace) continue;
                boolean frosted = yy < 2 || fi < 0 || (xx * 7 + yy * 3) % 29 == 0;
                c = frosted ? rgb(244, 250, 255) : rgbOf(ctx.vtile("packed_ice", xx, yy, i, 0.75 + 0.4 * l));
            } else if (name.equals("sakura")) {
                if (darkFace) continue;
                int v = ctx.vtile("cherry_leaves", xx, yy, i, 0.75 + 0.4 * l);
                c = a(v) > 128 ? rgbOf(v) : rampPick(BLOSSOM, 0.3 + 0.6 * l);
                int s = xx * 5 + yy * 3 + i;
                if (hair && (s % 17 == 0 || s % 17 == 1 && yy % 2 == 0)) c = (xx + yy) % 2 != 0 ? rgb(255, 248, 250) : rgb(240, 120, 160);
            } else if (name.equals("stained_glass")) {
                if (darkFace) continue;
                String glass = PANE_GLASS[Math.floorMod(Math.floorDiv(xx, 16) + Math.floorDiv(yy, 16) * 2 + i * 3, PANE_GLASS.length)] + "_stained_glass";
                int v = ctx.vtile(glass, xx, yy, 0, 0.8 + 0.4 * l, 0, 0, null);
                o[y * W + x] = argb(r(v), g(v), b(v), Math.max(170, a(v)));
                continue;
            } else if (name.equals("sepia")) {
                c = rampPick(SEPIA, 0.08 + 0.85 * l - 0.04 * (noise(x, y, 5) > 0.7 ? 1 : 0));
            } else if (name.equals("opal")) {
                if (darkFace) continue;
                int[] pr = rampPick(PEARL, 0.3 + 0.65 * l);
                double[] hc = hsvToRgb(pmod(xx * 0.035 + yy * 0.025 + i * 0.13 + noise(Math.floorDiv(x, 4), Math.floorDiv(y, 4), 31) * 0.4, 1.0), 0.55, 1.0);
                c = rgb((int) (pr[0] * 0.72 + hc[0] * 255 * 0.28), (int) (pr[1] * 0.72 + hc[1] * 255 * 0.28), (int) (pr[2] * 0.72 + hc[2] * 255 * 0.28));
            } else if (name.equals("chrome")) {
                if (darkFace) continue;
                boolean band = Math.abs(yy - fh * 0.35) < Math.max(0.6, fh * 0.08);
                double t = 0.1 + 0.8 * (l * l * (3 - 2 * l)) + (band ? 0.35 : 0) - 0.15 * (yy > fh * 0.75 ? 1 : 0);
                c = rampPick(CHROME, Math.min(1.0, t));
            } else if (name.equals("aurora")) {
                if (darkFace) continue;
                double wave = fh * (0.45 + 0.2 * Math.sin(xx * 0.18 + i * 1.3)) - yy;
                if (Math.abs(wave) < Math.max(0.7, fh * 0.1) && fh > 2) {
                    c = rampPick(AURORA, pmod((double) yy / Math.max(1, fh - 1) + 0.15 * Math.sin(i), 1.0));
                    c = scale(c, 0.6 + 0.4 * l);
                } else {
                    c = rampPick(NIGHTBODY, 0.2 + 0.6 * l);
                }
            } else if (name.equals("plush")) {
                if (darkFace) continue;
                c = rgb((int) (r + (255 - r) * 0.4), (int) (g + (255 - g) * 0.4), (int) (b + (255 - b) * 0.4));
                double k = 0.94 + 0.08 * noise(x, y, 67);
                c = rgb(clamp((int) (c[0] * k)), clamp((int) (c[1] * k)), clamp((int) (c[2] * k)));
                if (edge && (xx + yy) % 2 == 0) c = scale(c, 0.6);
            } else if (name.equals("pixel")) {
                if (darkFace) continue;
                int sx = x - xx % 2, sy = y - yy % 2;
                int q = 0 <= sy && sy < Hh && 0 <= sx && sx < W && a(img.at(sx, sy)) != 0 ? img.at(sx, sy) : p;
                c = rgb(Math.min(255, (int) (Math.rint(r(q) / 48.0) * 48)), Math.min(255, (int) (Math.rint(g(q) / 48.0) * 48)), Math.min(255, (int) (Math.rint(b(q) / 48.0) * 48)));
            } else if (name.equals("origami")) {
                if (darkFace) continue;
                double[] hsv = rgbToHsv(r / 255.0, g / 255.0, b / 255.0);
                double[] base = hsvToRgb(hsv[0], hsv[1] * 0.45, 0.88);
                boolean fold = (xx * fh - yy * fw) > 0;
                double k = fold ? 1.0 : 0.8;
                c = rgb((int) (base[0] * 255 * k), (int) (base[1] * 255 * k), (int) (base[2] * 255 * k));
                if (Math.abs(xx * fh - yy * fw) < Math.max(fw, fh) * 0.6) c = scale(c, 0.85);
            } else if (name.equals("gummy")) {
                if (darkFace) continue;
                double[] hsv = rgbToHsv(r / 255.0, g / 255.0, b / 255.0);
                double hh = hsv[0], ss = hsv[1], vv = hsv[2];
                if (ss < 0.3) hh = gummyHue / 360.0;
                double[] cc = hsvToRgb(hh, Math.min(1.0, Math.max(ss, 0.3) * 1.4 + 0.25), Math.min(1.0, 0.55 + 0.45 * vv));
                c = rgb((int) (cc[0] * 255), (int) (cc[1] * 255), (int) (cc[2] * 255));
                if ((xx < 2 && yy < 3) || (xx == yy && xx < 4)) c = rgb((int) (c[0] + (255 - c[0]) * 0.7), (int) (c[1] + (255 - c[1]) * 0.7), (int) (c[2] + (255 - c[2]) * 0.7));
                o[y * W + x] = argb(c, 205);
                continue;
            } else if (name.equals("camo")) {
                if (darkFace) continue;
                int k = (int) (noise(Math.floorDiv(x, 4), Math.floorDiv(y, 4), 37) * 4) % 4;
                c = scale(CAMO[k], 0.65 + 0.5 * l);
            } else if (name.equals("synthwave")) {
                if (darkFace) continue;
                if (fh > 5 && fw > 5 && (xx % 7 == 3 || yy % 5 == 4) && yy > fh * 0.6) c = rgb(60, 230, 255);
                else {
                    double t = Math.min(1.0, (double) yy / Math.max(1, fh - 1));
                    double k = 0.55 + 0.45 * l;
                    c = rgb((int) ((255 * (1 - t) + 70 * t) * k), (int) ((90 * (1 - t) + 30 * t) * k), (int) ((190 * (1 - t) + 120 * t) * k));
                }
            } else if (name.equals("cookie")) {
                if (darkFace) continue;
                c = rampPick(DOUGH, 0.3 + 0.6 * l);
                if (edge) c = scale(c, 0.78);
                if (!face && fw > 2 && fh > 2 && noise(Math.floorDiv(x, 2), Math.floorDiv(y, 2), 71) > 0.9) c = rgb(62, 36, 24);
            } else if (name.equals("cloud")) {
                if (darkFace) continue;
                double shade = Math.min(1.0, (double) yy / Math.max(1, fh - 1)) * 0.5 + (0.25 - 0.25 * noise(Math.floorDiv(x, 3), Math.floorDiv(y, 3), 73));
                c = rgb((int) (252 * (1 - shade) + 168 * shade), (int) (252 * (1 - shade) + 196 * shade), (int) (255 * (1 - shade) + 232 * shade));
            } else if (name.equals("valentine")) {
                if (darkFace) continue;
                c = rampPick(ROSE, 0.3 + 0.6 * l);
                int hx = Math.floorMod(xx + 3 * i, 12), hy = Math.floorMod(yy + 2 * i, 10);
                if (fw > 4 && fh > 4 && in(HEART, hy, hx)) c = !hair ? rgb(200, 20, 60) : rgb(255, 240, 246);
            } else if (name.equals("porcelain")) {
                if (darkFace) continue;
                double k = 0.86 + 0.14 * l;
                c = rgb((int) (242 * k), (int) (246 * k), (int) (252 * k));
                if (fw > 3 && fh > 3 && (edge || (xx * 3 + yy * 2 + i) % 9 == 0 || (yy == fh - 2 && xx % 2 == 0))) c = rgb(44, 76, 168);
            } else if (name.equals("denim")) {
                if (darkFace) continue;
                c = rampPick(DENIM, 0.25 + 0.6 * l - 0.08 * ((xx + yy) % 3 == 0 ? 1 : 0));
                if (edge && fw > 2 && fh > 2 && (xx + yy) % 2 == 0) c = rgb(222, 150, 62);
            } else if (name.equals("moss")) {
                if (darkFace) continue;
                boolean mossy = yy < 2 || noise(Math.floorDiv(x, 3), Math.floorDiv(y, 3), 91) > 0.55;
                c = rgbOf(ctx.vtile(mossy ? "moss_block" : "stone", xx, yy, i, 0.75 + 0.4 * l));
            } else if (name.equals("easter")) {
                if (darkFace) continue;
                int wav = yy + Math.abs(Math.floorMod(xx, 4) - 2);
                int band = Math.floorDiv(wav, 5);
                if (Math.floorMod(wav, 5) == 0) c = rgb(250, 250, 246);
                else {
                    int[] pc = PASTEL[Math.floorMod(band + i, PASTEL.length)];
                    double k = 0.85 + 0.15 * l;
                    c = rgb((int) (pc[0] * k), (int) (pc[1] * k), (int) (pc[2] * k));
                }
            } else if (name.equals("tartan")) {
                if (darkFace) continue;
                int[] base = TARTAN[0];
                if ((xx / 4) % 3 == 0) base = rgb((base[0] + TARTAN[1][0]) / 2, (base[1] + TARTAN[1][1]) / 2, (base[2] + TARTAN[1][2]) / 2);
                if ((yy / 4) % 3 == 0) base = rgb((base[0] + TARTAN[1][0]) / 2, (base[1] + TARTAN[1][1]) / 2, (base[2] + TARTAN[1][2]) / 2);
                if (xx % 12 == 8 || yy % 12 == 8) base = TARTAN[2];
                if ((xx + yy) % 2 == 0) base = scale(base, 0.88);
                c = scale(base, 0.7 + 0.35 * l);
            } else if (name.equals("watercolour")) {
                if (darkFace) continue;
                int[] wash = WASH[Math.floorMod((int) (noise(Math.floorDiv(x, 9) + i * 3L, Math.floorDiv(y, 9), 113) * WASH.length), WASH.length)];
                double k = 0.55 + 0.35 * noise(Math.floorDiv(x, 2), Math.floorDiv(y, 2), 117);
                c = rgb((int) (255 - (255 - wash[0]) * k), (int) (255 - (255 - wash[1]) * k), (int) (255 - (255 - wash[2]) * k));
                if (edge) c = scale(c, 0.85);
            } else if (name.equals("hologram")) {
                if (darkFace) continue;
                boolean scan = yy % 3 == 0;
                c = !scan ? rgb((int) (60 + 120 * l), (int) (200 + 50 * l), 255) : rgb((int) (140 + 100 * l), 255, 255);
                o[y * W + x] = argb(c, !scan ? 150 : 200);
                continue;
            } else if (name.equals("fireworks")) {
                if (darkFace) continue;
                c = rampPick(NIGHTBODY, 0.2 + 0.5 * l);
                double[][] bursts = {{fw * 0.35, fh * 0.35, i % 3}, {fw * 0.7, fh * 0.75, (i + 1) % 3}};
                int nb = fh < 16 ? 1 : 2;
                for (int k = 0; k < nb; k++) {
                    double dx = xx + 0.5 - bursts[k][0], dy = yy + 0.5 - bursts[k][1];
                    double r2 = dx * dx + dy * dy;
                    if (fw > 7 && fh > 7 && 3.0 < r2 && r2 < 16.0 && Math.floorMod((int) (StrictMath.atan2(dy, dx) * 8 / Math.PI), 2) == 0) c = FIREWORK[(int) bursts[k][2]];
                    else if (fw > 7 && fh > 7 && r2 < 1.2) c = rgb(255, 255, 230);
                }
            } else if (name.equals("mosaic")) {
                if (darkFace) continue;
                if (xx % 4 == 3 || yy % 4 == 3) c = rgb(196, 190, 178);
                else c = scale(TILES[(int) (noise(Math.floorDiv(x, 4), Math.floorDiv(y, 4), 131) * TILES.length) % TILES.length], 0.75 + 0.3 * l);
            } else if (name.equals("chalk")) {
                if (darkFace) continue;
                c = rgb(40, 52, 46);
                if (edge || (l > 0.62 && (xx + yy) % 3 == 0) || ((xx * 5 + yy * 7) % 23 == 0)) c = noise(x, y, 137) > 0.25 ? rgb(236, 236, 228) : rgb(200, 204, 196);
            } else if (name.equals("leopard")) {
                if (darkFace) continue;
                c = rampPick(LEOPARD, 0.3 + 0.6 * l);
                double n = noise(Math.floorDiv(x, 2), Math.floorDiv(y, 2), 139);
                if (0.62 < n && n < 0.72) c = rgb(40, 28, 18);
                else if (0.72 <= n && n < 0.78) c = rgb(150, 96, 40);
            } else if (name.equals("autumn")) {
                if (darkFace) continue;
                int[] leaf = AUTUMN[(int) (noise(Math.floorDiv(x, 4) + i, Math.floorDiv(y, 4), 141) * AUTUMN.length) % AUTUMN.length];
                c = scale(leaf, 0.65 + 0.4 * l);
                if (fw > 3 && fh > 3 && (xx + 2 * yy + i) % 9 == 0) c = scale(leaf, 0.6);
            } else if (name.equals("checkered")) {
                if (darkFace) continue;
                boolean dark = (xx / 4 + yy / 4) % 2 == 0;
                int v = dark ? (int) (34 + 40 * l) : (int) (220 + 35 * l);
                c = rgb(v, v, v);
            } else if (name.equals("sunset")) {
                if (darkFace) continue;
                double t = 0.75 * (1 - l) + 0.25 * (yy + 0.5) / Math.max(1, fh);
                c = rampPick(SUNSET, 0.05 + 0.9 * Math.min(1.0, t));
            } else if (name.equals("thunder")) {
                if (darkFace) continue;
                c = rampPick(STORM, 0.2 + 0.6 * l + (noise(Math.floorDiv(x, 3), Math.floorDiv(y, 3), 151) - 0.5) * 0.25);
                int bx = (int) (fw * 0.45) + new int[]{0, 1, 2, 1}[yy % 4] - 1;
                if (fw > 4 && fh > 7 && i % 5 == 0 && xx == bx && fh * 0.15 <= yy && yy <= fh * 0.8) {
                    c = rgb(250, 246, 170);
                    mask[y * W + x] = argb(c, 255);
                }
            } else if (name.equals("burlap")) {
                if (darkFace) continue;
                double n = (noise(x, y, 157) - 0.5) * 0.12;
                boolean weft = (xx + yy) % 2 == 0;
                double k = 0.7 + 0.35 * l + n - 0.08 * (weft ? 1 : 0);
                c = rgb((int) (190 * k), (int) (156 * k), (int) (108 * k));
                if (edge && (xx + yy) % 3 == 0 && fw > 3 && fh > 3) c = rgb(92, 64, 40);
            } else if (name.equals("neon")) {
                if (darkFace) continue;
                int[] tube = NEON_TUBES[i % NEON_TUBES.length];
                if (edge && fw > 1 && fh > 1) {
                    c = tube;
                    mask[y * W + x] = argb(c, 255);
                } else c = scale(rgb(34, 30, 52), 0.25 + 0.5 * l);
            } else if (name.equals("zebra")) {
                if (darkFace) continue;
                boolean band = Math.floorMod((long) Math.floor((yy + 2.2 * Math.sin(xx * 0.55 + i * 1.7)) / 3), 2L) == 0;
                int v = band ? (int) (22 + 30 * l) : (int) (214 + 41 * l);
                c = rgb(v, v, v);
            } else if (name.equals("terrazzo")) {
                if (darkFace) continue;
                double n = noise(Math.floorDiv(x, 2), Math.floorDiv(y, 2), 163);
                if (n > 0.8) c = scale(TERRAZZO[(int) (noise(Math.floorDiv(x, 2), Math.floorDiv(y, 2), 167) * TERRAZZO.length) % TERRAZZO.length], 0.75 + 0.3 * l);
                else c = scale(rgb(238, 230, 214), 0.72 + 0.3 * l);
            } else if (name.equals("clover")) {
                if (darkFace) continue;
                c = rampPick(CLOVER, 0.2 + 0.65 * l);
                int cx = Math.floorMod(xx + 3 * i, 7), cy = Math.floorMod(yy + i, 7);
                if (in(CLOVER_LEAF, cx, cy)) c = rampPick(CLOVER, 0.95);
                else if (cx == 5 && cy == 5 && noise(x, y, 169) > 0.6) c = rgb(240, 204, 90);
            } else if (name.equals("polka")) {
                if (darkFace) continue;
                c = scale(POLKA[i % POLKA.length], 0.7 + 0.35 * l);
                int ox = (yy / 6) % 2 != 0 ? 3 : 0;
                double dx = (xx + ox) % 6 - 2.5, dy = yy % 6 - 2.5;
                if (dx * dx + dy * dy < 3.2) c = rgb((int) (236 + 19 * l), (int) (234 + 19 * l), (int) (228 + 19 * l));
            } else if (name.equals("circuit")) {
                if (darkFace) continue;
                c = scale(rgb(24, 84, 52), 0.55 + 0.45 * l);
                double run = noise(Math.floorDiv(x, 6), Math.floorDiv(y, 6), 171);
                boolean trace = (yy % 6 == 2 && run > 0.4) || (xx % 6 == 4 && run < 0.6);
                boolean pad = xx % 6 == 4 && yy % 6 == 2;
                if (pad && fw > 2 && fh > 2) c = rgb(232, 196, 90);
                else if (trace && fw > 2 && fh > 2) {
                    c = rgb(110, 250, 170);
                    mask[y * W + x] = argb(c, 255);
                }
            } else if (name.equals("giraffe")) {
                if (darkFace) continue;
                int jx = (int) (1.5 * Math.sin(yy * 0.7 + i)), jy = (int) (1.5 * Math.sin(xx * 0.6 + i * 2));
                boolean line = Math.floorMod(xx + jx, 6) == 0 || Math.floorMod(yy + jy, 6) == 0;
                if (line) c = scale(rgb(240, 222, 184), 0.75 + 0.3 * l);
                else c = scale(GIRAFFE[(int) (noise(Math.floorDiv(xx + jx, 6) + 7L * i, Math.floorDiv(yy + jy, 6), 173) * GIRAFFE.length) % GIRAFFE.length], 0.7 + 0.4 * l);
            } else if (name.equals("watermelon")) {
                if (darkFace) continue;
                double t = (yy + 0.5) / Math.max(1, fh);
                if (fh > 4 && t > 0.82) c = rgbOf(ctx.vtile("melon_side", xx, yy, i, 1.0));
                else if (fh > 4 && t > 0.72) c = rgb(240, 236, 210);
                else {
                    c = rgb((int) (200 + 40 * l), (int) (50 + 40 * l), (int) (64 + 30 * l));
                    if (noise(x, y, 179) > 0.94 && (xx + yy) % 2 == 0 && fw > 2) c = rgb(30, 24, 24);
                }
            } else if (name.equals("cow")) {
                if (darkFace) continue;
                c = rgbOf(ctx.vtile("entity/cow/cow", xx, yy, i, 0.8 + 0.4 * l, 7, 5, COW_HIDE));
            } else if (name.equals("rust")) {
                if (darkFace) continue;
                c = scale(rgb(128, 134, 142), 0.6 + 0.45 * l);
                double rr = noise(Math.floorDiv(x, 3), Math.floorDiv(y, 3), 183) * 0.7 + noise(x, y, 184) * 0.3;
                if (rr > 0.62) c = scale(rr > 0.78 ? rgb(150, 60, 20) : rgb(196, 98, 40), 0.65 + 0.4 * l);
                else if (rr > 0.56) c = scale(rgb(100, 78, 60), 0.7 + 0.3 * l);
                if (xx % 8 == 1 && yy % 8 == 1 && fw > 3 && fh > 3) c = rgb(70, 72, 78);
            } else if (name.equals("lava_lamp")) {
                if (darkFace) continue;
                c = scale(rgb(70, 30, 110), 0.55 + 0.45 * l);
                double bl = blob(xx + 5 * i, yy + 3 * i, 187, 10, 2.4, 4.5);
                if (bl > 0.1) {
                    c = bl > 0.5 ? rgb(255, (int) (140 + 70 * l), (int) (40 + 40 * l)) : rgb(250, (int) (96 + 60 * l), 50);
                    mask[y * W + x] = argb(c, 255);
                }
            } else if (name.equals("comic")) {
                if (darkFace) continue;
                double k = l < 0.35 ? 0.45 : l < 0.62 ? 0.75 : 1.0;
                int add = k == 1.0 ? 40 : 0;
                c = rgb(Math.min(255, (int) (r * k + add)), Math.min(255, (int) (g * k + add)), Math.min(255, (int) (b * k + add)));
                if (l < 0.62 && (xx + yy) % 3 == 0 && yy % 3 == 0) c = scale(c, 0.55);
                if (edge && fw > 2 && fh > 2) c = rgb(20, 18, 24);
            } else if (name.equals("blueprint")) {
                if (darkFace) continue;
                c = scale(rgb(30, 74, 150), 0.75 + 0.3 * l);
                if (xx % 4 == 0 || yy % 4 == 0) c = scale(rgb(60, 110, 190), 0.75 + 0.3 * l);
                if (edge && fw > 2 && fh > 2) c = rgb(230, 240, 255);
                else if ((xx * 3 + yy * 7 + i) % 23 == 0 && fw > 4) c = rgb(200, 216, 240);
            } else if (name.equals("koi")) {
                if (darkFace) continue;
                c = rgb((int) (232 + 22 * l), (int) (230 + 22 * l), (int) (226 + 22 * l));
                if (blob(xx + 9 * i, yy + 2 * i, 191, 12, 3.0, 5.5) > 0.12) c = rgb((int) (214 + 30 * l), (int) (70 + 40 * l), (int) (30 + 20 * l));
                else if (noise(x, y, 192) > 0.97) c = rgb(24, 22, 26);
            } else if (name.equals("tie_dye")) {
                if (darkFace) continue;
                double dx = xx + 0.5 - fw / 2.0, dy = yy + 0.5 - fh / 2.0;
                double ang = StrictMath.atan2(dy, dx) / (2 * Math.PI);
                double hue = pmod(ang + Math.sqrt(dx * dx + dy * dy) * 0.08 + i * 0.13, 1.0);
                double[] cc = hsvToRgb(hue, 0.55, Math.min(1.0, 0.78 + 0.25 * l));
                c = rgb((int) (cc[0] * 255), (int) (cc[1] * 255), (int) (cc[2] * 255));
                if ((xx + 2 * yy + i) % 9 == 0 && noise(x, y, 194) > 0.4) c = rgb(246, 244, 250);
            } else if (name.equals("jade")) {
                if (darkFace) continue;
                double k = 0.55 + 0.45 * l + (noise(Math.floorDiv(x, 2), Math.floorDiv(y, 2), 195) - 0.5) * 0.18;
                c = rgb((int) (60 * k), (int) (168 * k), (int) (110 * k));
                if (noise(x, y, 196) > 0.86) c = rgb((int) (170 + 40 * l), (int) (226 + 20 * l), (int) (190 + 30 * l));
                if (edge && fw > 2 && fh > 2) c = scale(c, 0.72);
            } else if (name.equals("lace")) {
                if (darkFace) continue;
                c = rgb((int) (232 + 18 * l), (int) (226 + 20 * l), (int) (212 + 24 * l));
                double cx = Math.floorMod(xx + i, 6) - 2.5, cy = Math.floorMod(yy + 2 * i, 6) - 2.5;
                double d2 = cx * cx + cy * cy;
                if (d2 < 1.0 || 3.0 < d2 && d2 < 4.6 && ((int) (cx + 3) + (int) (cy + 3)) % 2 == 0) c = rgb((int) (120 + 60 * l), (int) (104 + 56 * l), (int) (98 + 52 * l));
            } else if (name.equals("bluebell")) {
                if (darkFace) continue;
                c = rgb((int) (196 + 30 * l), (int) (204 + 30 * l), (int) (236 + 18 * l));
                int tx = Math.floorMod(xx + 3 * i, 7), ty = Math.floorMod(yy + 5 * i, 9);
                if (tx == 3 && ty >= 3) c = rgb(86, 150, 70);
                else if ((ty == 3 || ty == 4 || ty == 6 || ty == 7) && (tx == 1 || tx == 2 || tx == 4 || tx == 5) && (tx < 3) == (ty < 5)) c = rgb((int) (70 + 30 * l), (int) (90 + 30 * l), (int) (200 + 30 * l));
            } else if (name.equals("obsidian")) {
                if (darkFace) continue;
                double k = 0.8 + 0.35 * l;
                int v = ctx.vanilla("obsidian", yy + 5 * i, xx + 7 * i);
                c = rgb(Math.min(255, (int) (r(v) * k)), Math.min(255, (int) (g(v) * k)), Math.min(255, (int) (b(v) * k)));
            } else if (name.equals("patchwork")) {
                if (darkFace) continue;
                int px_ = Math.floorDiv(xx + 2 * i, 5), py_ = Math.floorDiv(yy + i, 5);
                c = scale(PATCH[Math.floorMod(px_ * 3 + py_ * 5 + i, PATCH.length)], 0.72 + 0.32 * l);
                if ((px_ + py_) % 2 == 0 && (xx + yy) % 2 == 0) c = rgb(Math.min(255, (int) (c[0] * 1.08)), Math.min(255, (int) (c[1] * 1.08)), Math.min(255, (int) (c[2] * 1.08)));
                if ((xx + 2 * i) % 5 == 0 && yy % 2 == 0 || (yy + i) % 5 == 0 && xx % 2 == 0) c = rgb((int) (70 + 30 * l), (int) (54 + 24 * l), (int) (40 + 20 * l));
            } else if (name.equals("sandstone")) {
                if (darkFace) continue;
                double k = 0.8 + 0.3 * l;
                int v = ctx.vanilla("sandstone", yy + 3 * i, xx + 7 * i);
                c = rgb(Math.min(255, (int) (r(v) * k)), Math.min(255, (int) (g(v) * k)), Math.min(255, (int) (b(v) * k)));
            } else if (BLOCKS.containsKey(name)) {
                if (darkFace) continue;
                boolean glazed = name.equals("glazed");
                int vp = ctx.vtile(BLOCKS.get(name), xx, yy, i, 1.0, glazed ? 0 : 7, glazed ? 0 : 5, null);
                int[] v = rgbOf(vp);
                double k = 0.8 + 0.35 * l;
                c = rgb(Math.min(255, (int) (v[0] * k)), Math.min(255, (int) (v[1] * k)), Math.min(255, (int) (v[2] * k)));
                if (name.equals("redstone_lamp") && v[0] > 200 && v[1] > 150 || name.equals("crying_obsidian") && v[2] > 140 && v[0] > 60
                        || name.equals("shroomlight") && v[0] > 225 && v[1] > 150 || name.equals("sea_lantern") && v[1] > 190
                        || name.equals("redstone") && v[0] > 200 || name.equals("glowstone") && v[0] > 190 && v[1] > 140) {
                    c = v;
                    mask[y * W + x] = argb(c, 255);
                }
            } else if (TILED.containsKey(name)) {
                if (darkFace) continue;
                int[] v = rgbOf(ctx.vanilla(TILED.get(name), yy + 5 * i, xx + 7 * i));
                double k = 0.8 + 0.35 * l;
                c = rgb(Math.min(255, (int) (v[0] * k)), Math.min(255, (int) (v[1] * k)), Math.min(255, (int) (v[2] * k)));
                if (name.equals("sculk") && v[1] >= 60) {
                    c = v;
                    mask[y * W + x] = argb(c, 255);
                }
            } else if (name.equals("acorn")) {
                if (darkFace) continue;
                c = rgb((int) (150 + 40 * l), (int) (96 + 30 * l), (int) (56 + 20 * l));
                int tx = Math.floorMod(xx + 3 * i, 6), ty = Math.floorMod(yy + 4 * i, 7);
                if ((ty == 1 || ty == 2) && 1 <= tx && tx <= 4 || ty == 0 && (tx == 2 || tx == 3)) c = rgb((int) (96 + 30 * l), (int) (70 + 20 * l), (int) (40 + 16 * l));
                else if ((ty == 3 || ty == 4) && 1 <= tx && tx <= 4 || ty == 5 && (tx == 2 || tx == 3)) c = rgb((int) (220 + 30 * l), (int) (170 + 30 * l), (int) (80 + 20 * l));
            } else if (name.equals("lemonade")) {
                if (darkFace) continue;
                c = rgb((int) (246 + 9 * l), (int) (236 + 14 * l), (int) (160 + 40 * l));
                int cx = Math.floorMod(xx + 3 * i, 8) - 4, cy = Math.floorMod(yy + 5 * i, 8) - 4;
                int d2 = cx * cx + cy * cy;
                if (d2 <= 10) {
                    if (d2 >= 8) c = rgb(236, 200, 30);
                    else if (cx == 0 || cy == 0 || Math.abs(cx) == Math.abs(cy)) c = rgb(252, 248, 220);
                    else c = rgb(250, (int) (220 + 20 * l), 70);
                } else if (noise(x, y, 193) > 0.96) c = rgb(255, 255, 255);
            } else if (name.equals("sunflower")) {
                if (darkFace) continue;
                int v = ctx.vtile("sunflower_front", xx + 4, yy + 4, i, 0.85 + 0.3 * l, 5, 3, null);
                c = a(v) > 128 ? rgbOf(v) : scale(rgb(70, 130, 60), 0.65 + 0.4 * l);
            } else {                                                            // candy cane
                if (darkFace) continue;
                boolean red = Math.floorMod(Math.floorDiv(xx + yy, 5), 2) == 0 && !face;
                c = red ? rgb((int) (200 + 40 * l), (int) (30 + 30 * l), (int) (40 + 30 * l)) : rgb((int) (236 + 19 * l), (int) (232 + 19 * l), (int) (232 + 19 * l));
            }
            o[y * W + x] = argb(clamp(c[0]), clamp(c[1]), clamp(c[2]), a);
        }
        return new Img[]{out, maskImg};
    }

    private static boolean in(int[][] set, int a, int b) {
        for (int[] e : set) if (e[0] == a && e[1] == b) return true;
        return false;
    }

    static int clamp(int v) {
        return Math.max(0, Math.min(255, v));
    }

    /** Reads a face list (gen_paints.py export_faces): the width it was made for on the first line, then a face per line. */
    public static int[][] parseFaces(String text, int textureWidth) {
        String[] lines = text.split("\n");
        int made = Integer.parseInt(lines[0].trim());
        java.util.List<int[]> out = new java.util.ArrayList<>(lines.length);
        double k = (double) textureWidth / made;
        for (int n = 1; n < lines.length; n++) {
            String line = lines[n].trim();
            if (line.isEmpty()) continue;
            String[] p = line.split(" ");
            int[] f = new int[7];
            for (int j = 0; j < 7; j++) f[j] = Integer.parseInt(p[j]);
            if (made != textureWidth) for (int j = 3; j < 7; j++) f[j] = (int) Math.round(f[j] * k);   // a resource pack's other size
            out.add(f);
        }
        return out.toArray(new int[0][]);
    }
}
