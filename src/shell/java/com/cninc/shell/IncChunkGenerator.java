package com.cninc.shell;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.class_1923;
import net.minecraft.class_1966;
import net.minecraft.class_2248;
import net.minecraft.class_2338;
import net.minecraft.class_2680;
import net.minecraft.class_2791;
import net.minecraft.class_2794;
import net.minecraft.class_2893;
import net.minecraft.class_2902;
import net.minecraft.class_2960;
import net.minecraft.class_3233;
import net.minecraft.class_4543;
import net.minecraft.class_4966;
import net.minecraft.class_5138;
import net.minecraft.class_5539;
import net.minecraft.class_6748;
import net.minecraft.class_7138;
import net.minecraft.class_7923;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

/**
 * Custom "增量世界" ChunkGenerator:
 * - Gentle rolling surface terrain (Y ~ 61..68) with zero water, zero lava, zero caves.
 * - Strictly depth-stratified hardness & ore tiers from top (grass/dirt) down to obsidian,
 *   ancient debris, reinforced deepslate, netherite blocks, and bedrock!
 * - Places a welcome Crafting Table near spawn (2, surface+1, 2) for instant upgrading.
 */
public final class IncChunkGenerator extends class_2794 {
    public static final Codec<IncChunkGenerator> CODEC = RecordCodecBuilder.create(instance ->
            instance.group(
                    class_1966.field_24713.fieldOf("biome_source").forGetter(g -> g.field_12761)
            ).apply(instance, IncChunkGenerator::new)
    );

    private class_2680 sGrass, sDirt, sStone, sCoal, sDeepslate, sIron, sCopper;
    private class_2680 sGold, sRedstone, sLapis, sDiamond, sEmerald;
    private class_2680 sObsidian, sCryingObs, sDebris, sReinforced, sNetherite, sBedrock, sCraftTable;
    private boolean blocksResolved = false;

    public IncChunkGenerator(class_1966 biomeSource) {
        super(biomeSource);
    }

    private void ensureBlocks() {
        if (blocksResolved) return;
        sGrass       = block("grass_block");
        sDirt        = block("dirt");
        sStone       = block("stone");
        sCoal        = block("coal_ore");
        sDeepslate   = block("deepslate");
        sIron        = block("iron_ore");
        sCopper      = block("copper_ore");
        sGold        = block("gold_ore");
        sRedstone    = block("redstone_ore");
        sLapis       = block("lapis_ore");
        sDiamond     = block("deepslate_diamond_ore");
        sEmerald     = block("emerald_ore");
        sObsidian    = block("obsidian");
        sCryingObs   = block("crying_obsidian");
        sDebris      = block("ancient_debris");
        sReinforced  = block("reinforced_deepslate");
        sNetherite   = block("netherite_block");
        sBedrock     = block("bedrock");
        sCraftTable  = block("crafting_table");
        blocksResolved = true;
    }

    private static class_2680 block(String name) {
        class_2248 b = class_7923.field_41175.method_10223(new class_2960("minecraft", name));
        return b.method_9564();
    }

    /**
     * Smooth, gentle rolling hills around Y = 64 (±3.5 blocks), no steep cliffs, zero water.
     */
    public static int computeSurfaceY(int wx, int wz) {
        double h1 = Math.sin(wx * 0.038) * Math.cos(wz * 0.038) * 2.4;
        double h2 = Math.sin((wx * 0.075) + (wz * 0.062)) * 1.1;
        double h3 = Math.cos((wx * 0.019) - (wz * 0.025)) * 0.9;
        return 64 + (int) Math.round(h1 + h2 + h3);
    }

    private static int hash3(int x, int y, int z) {
        int h = x * 374761393 + y * 668265263 + z * 2147483647;
        h = (h ^ (h >>> 13)) * 1274126177;
        return (h ^ (h >>> 16)) & 0x7FFFFFFF;
    }

    private class_2680 stateAt(int wx, int y, int wz, int surfaceY) {
        if (y <= -62) return sBedrock;
        if (y > surfaceY) {
            // Welcome upgrade Crafting Table near spawn!
            if (wx == 2 && wz == 2 && y == surfaceY + 1) {
                return sCraftTable;
            }
            return null; // air
        }
        if (y == surfaceY) return sGrass;
        if (y >= surfaceY - 3) return sDirt;

        int r = hash3(wx, y, wz) % 100;

        // Tier 2: Stone & Coal (Y = 48 .. surfaceY - 4)
        if (y >= 48) {
            return (r < 14) ? sCoal : sStone;
        }
        // Tier 3: Deepslate, Iron & Copper (Y = 34 .. 47)
        if (y >= 34) {
            if (r < 14) return sIron;
            if (r < 22) return sCopper;
            return sDeepslate;
        }
        // Tier 4: Gold, Redstone & Lapis (Y = 18 .. 33)
        if (y >= 18) {
            if (r < 12) return sGold;
            if (r < 20) return sRedstone;
            if (r < 26) return sLapis;
            return sDeepslate;
        }
        // Tier 5: Diamond & Emerald (Y = 2 .. 17)
        if (y >= 2) {
            if (r < 20) return sDiamond;
            if (r < 28) return sEmerald;
            return sDeepslate;
        }
        // Tier 6: Obsidian, Crying Obsidian & Ancient Debris (Y = -20 .. 1)
        if (y >= -20) {
            if (r < 12) return sDebris;
            if (r < 24) return sCryingObs;
            return sObsidian;
        }
        // Tier 7: Reinforced Deepslate, Netherite Block & Bedrock Veins (Y = -61 .. -21)
        if (r < 14) return sNetherite;
        if (r < 28) return sBedrock;
        return sReinforced;
    }

    @Override
    protected Codec<? extends class_2794> method_28506() {
        return CODEC;
    }

    @Override
    public void method_12108(class_3233 chunkRegion, long seed, class_7138 noiseConfig,
                             class_4543 biomeAccess, class_5138 structureAccessor,
                             class_2791 chunk, class_2893.class_2894 carverStep) {
        // No caves / carvers -> solid stratified incremental world!
    }

    @Override
    public void method_12110(class_3233 region, class_5138 structures, class_7138 noiseConfig, class_2791 chunk) {
        // Surface already placed in populateNoise
    }

    @Override
    public void method_12107(class_3233 region) {
        // No extra mob spawns
    }

    @Override
    public CompletableFuture<class_2791> method_12088(Executor executor, class_6748 blender,
                                                      class_7138 noiseConfig, class_5138 structureAccessor,
                                                      class_2791 chunk) {
        ensureBlocks();
        class_1923 cpos = chunk.method_12004();
        int baseX = cpos.method_8326();
        int baseZ = cpos.method_8328();
        int minY = chunk.method_31607();
        class_2338.class_2339 mutable = new class_2338.class_2339();

        for (int lx = 0; lx < 16; lx++) {
            int wx = baseX + lx;
            for (int lz = 0; lz < 16; lz++) {
                int wz = baseZ + lz;
                int surfaceY = computeSurfaceY(wx, wz);
                int topY = (wx == 2 && wz == 2) ? (surfaceY + 1) : surfaceY;
                for (int y = minY; y <= topY; y++) {
                    class_2680 st = stateAt(wx, y, wz, surfaceY);
                    if (st != null) {
                        mutable.method_10103(lx, y, lz);
                        chunk.method_12010(mutable, st, false);
                    }
                }
            }
        }
        return CompletableFuture.completedFuture(chunk);
    }

    @Override
    public int method_12104() {
        return 384; // worldHeight (-64 .. 320)
    }

    @Override
    public int method_16398() {
        return -64; // seaLevel (disabled water!)
    }

    @Override
    public int method_33730() {
        return -64; // minimumY
    }

    @Override
    public int method_16397(int x, int z, class_2902.class_2903 heightmap, class_5539 world, class_7138 noiseConfig) {
        return computeSurfaceY(x, z) + 1;
    }

    @Override
    public class_4966 method_26261(int x, int z, class_5539 world, class_7138 noiseConfig) {
        ensureBlocks();
        int surfaceY = computeSurfaceY(x, z);
        int count = surfaceY - (-64) + 1;
        class_2680[] states = new class_2680[Math.max(1, count)];
        for (int i = 0; i < states.length; i++) {
            class_2680 st = stateAt(x, -64 + i, z, surfaceY);
            states[i] = (st != null) ? st : sStone;
        }
        return new class_4966(-64, states);
    }

    @Override
    public void method_40450(List<String> text, class_7138 noiseConfig, class_2338 pos) {
        text.add("增量世界分层矿区");
    }
}
