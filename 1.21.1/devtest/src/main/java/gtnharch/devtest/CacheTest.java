package gtnharch.devtest;

import gtnharch.client.ShapeModels;
import gtnharch.geom.Geometry;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.List;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * Dev-only (GTNH_ARCH_DEVTEST=cache): what it costs to draw a build of many different finished shapes again and again,
 * under and over the size of the cache. Each round asks for every shape once in random order, like chunks being redrawn.
 */
final class CacheTest {
   private static int ticks;

   private CacheTest() {
   }

   static void tick() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player == null || mc.level == null || ++ticks != 60) {
         return;
      }
      Block[] mats = {Blocks.STONE, Blocks.OAK_PLANKS, Blocks.GLASS, Blocks.BRICKS, Blocks.WHITE_CONCRETE, Blocks.SEA_LANTERN, Blocks.COPPER_BLOCK, Blocks.QUARTZ_BLOCK};
      List<ShapeModels.RenderKey> all = new ArrayList<>();
      for (Block m : mats) {
         for (int shape = 0; shape < 200; shape++) {
            if (gtnharch.geom.ShapeTable.kind(shape) != 1 && gtnharch.geom.ShapeTable.kind(shape) != 2) {
               continue;
            }
            for (int turn = 0; turn < 4; turn++) {
               for (int side = 0; side < 6; side++) {
                  all.add(new ShapeModels.RenderKey(new Geometry.Key(shape, side, turn, 0, 0, ""), m.defaultBlockState(), null, new BitSet(), "", gtnharch.Panels.NONE, false, false));
               }
            }
         }
      }
      java.util.Collections.shuffle(all, new Random(1));
      System.out.println("[cache] " + all.size() + " different shapes to choose from");
      for (int n : new int[]{4000, 7500, 9000, 12000}) {
         ShapeModels.clearCaches();
         Geometry.clearCaches();
         List<ShapeModels.RenderKey> set = new ArrayList<>(all.subList(0, Math.min(n, all.size())));
         set.forEach(ShapeModels::quads);
         long[] rounds = new long[4];
         long[] each = new long[set.size() * rounds.length];
         int i = 0;
         for (int r = 0; r < rounds.length; r++) {
            java.util.Collections.shuffle(set, new Random(r + 2));
            long s = System.nanoTime();
            for (ShapeModels.RenderKey k : set) {
               long t = System.nanoTime();
               ShapeModels.quads(k);
               each[i++] = System.nanoTime() - t;
            }
            rounds[r] = (System.nanoTime() - s) / 1000;
         }
         int slow = 0;
         for (long e : each) {
            slow += e > 50_000 ? 1 : 0;
         }
         System.gc();
         long used = (Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory()) >> 20;
         System.out.println("[cache] " + set.size() + " shapes: rounds " + Arrays.toString(rounds) + " us, " + slow + " of " + each.length + " made again, memory in use " + used + " MB");
      }
      System.out.println("[cache] ALL OK");
      mc.stop();
   }
}
