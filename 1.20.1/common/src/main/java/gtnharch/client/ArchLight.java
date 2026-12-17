package gtnharch.client;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;

public final class ArchLight {

   private ArchLight() {
   }

   public static float shade(double var0, double var2, double var4) {
      return (float)(0.6 * var0 * var0 + 0.8 * var4 * var4 + (var2 > 0.0 ? 1.0 : 0.5) * var2 * var2);
   }

   public static boolean aoEnabled() {
      return Minecraft.useAmbientOcclusion();
   }

   public static void light(
      ArchLight.Sampler var0,
      boolean var1,
      boolean var2,
      boolean var3,
      double var4,
      double var6,
      double var8,
      double var10,
      double var12,
      double var14,
      ArchLight.Result var16
   ) {
      float var17 = var3 ? 1.0F : shade(var10, var12, var14);
      if (var1 && !var2) {
         aoLightVertex(var0, var4, var6, var8, var10, var12, var14, var17, var16);
      } else {
         brLightVertex(var0, var2, var4, var6, var8, var10, var12, var14, var17, var16);
      }
   }

   static void aoLightVertex(
      ArchLight.Sampler var0, double var1, double var3, double var5, double var7, double var9, double var11, float var13, ArchLight.Result var14
   ) {
      double var15 = 0.0;
      double var17 = 0.0;
      double var19 = 0.0;
      double var21 = 0.0;
      double var23 = 1.1;
      double var25 = var1 + var7 * var23;
      double var27 = var3 + var9 * var23;
      double var29 = var5 + var11 * var23;
      double var31 = Math.max(var1 - 1.0, var25 - 1.0);
      double var33 = Math.min(var1 + 1.0, var25 + 1.0);
      double var35 = Math.max(var3 - 1.0, var27 - 1.0);
      double var37 = Math.min(var3 + 1.0, var27 + 1.0);
      double var39 = Math.max(var5 - 1.0, var29 - 1.0);
      double var41 = Math.min(var5 + 1.0, var29 + 1.0);
      double var43 = 1.0 / ((var33 - var31) * (var37 - var35) * (var41 - var39));

      for (int var45 = -1; var45 <= 1; var45++) {
         int var46 = (int)Math.floor(var1 + (double)var45);
         double var47 = Math.max(0.0, Math.min(var33, (double)var46 + 1.0) - Math.max(var31, (double)var46));
         if (!(var47 <= 0.0)) {
            for (int var49 = -1; var49 <= 1; var49++) {
               int var50 = (int)Math.floor(var3 + (double)var49);
               double var51 = Math.max(0.0, Math.min(var37, (double)var50 + 1.0) - Math.max(var35, (double)var50));
               if (!(var51 <= 0.0)) {
                  for (int var53 = -1; var53 <= 1; var53++) {
                     int var54 = (int)Math.floor(var5 + (double)var53);
                     double var55 = Math.max(0.0, Math.min(var41, (double)var54 + 1.0) - Math.max(var39, (double)var54));
                     if (!(var55 <= 0.0)) {
                        double var57 = var43 * var47 * var51 * var55;
                        int var59 = var0.br(var46, var50, var54);
                        float var60 = var0.lv(var46, var50, var54);
                        if (var59 != 0) {
                           var15 += var57 * ((double)(var59 >> 16 & 0xFF) / 240.0);
                           var17 += var57 * ((double)(var59 & 0xFF) / 240.0);
                           var21 += var57;
                        }

                        var19 += var57 * (double)var60;
                     }
                  }
               }
            }
         }
      }

      int var61;
      if (var21 > 0.0) {
         var61 = (int)Math.round(var15 / var21 * 240.0) << 16 | (int)Math.round(var17 / var21 * 240.0);
      } else {
         var61 = var0.br(var0.pos.getX(), var0.pos.getY(), var0.pos.getZ());
      }

      var14.mul = (float)Math.min(1.0, (double)var13 * var19);
      var14.light = var61;
   }

   static void brLightVertex(
      ArchLight.Sampler var0, boolean var1, double var2, double var4, double var6, double var8, double var10, double var12, float var14, ArchLight.Result var15
   ) {
      if (var1) {
         // a glowing face: full block light, and the sky light around the block. (It used to be sky 0, which is
         // invisible in vanilla but makes shader packs treat the face as deep indoors and draw it dimmer.)
         var15.mul = 1.0F;
         var15.light = 240 | var0.skyAround() << 20;
      } else {
         double var16 = Math.abs(var8);
         double var18 = Math.abs(var10);
         double var20 = Math.abs(var12);
         boolean var22 = Math.max(var16, Math.max(var18, var20)) >= 0.99;
         int var23;
         if (var22) {
            var23 = var0.br((int)Math.floor(var2 + 0.01 * var8), (int)Math.floor(var4 + 0.01 * var10), (int)Math.floor(var6 + 0.01 * var12));
         } else {
            var23 = var0.br(var0.pos.getX(), var0.pos.getY(), var0.pos.getZ());
         }

         var15.mul = var14;
         var15.light = var23;
      }
   }

   public static final class Result {
      public float mul;
      public int light;
   }

   public static final class Sampler {
      final int[] br = new int[64];
      final float[] lv = new float[64];
      final BlockAndTintGetter level;
      final BlockPos pos;
      final int emission;

      public Sampler(BlockAndTintGetter var1, BlockPos var2, int var3) {
         this.level = var1;
         this.pos = var2;
         this.emission = var3;
         MutableBlockPos var4 = new MutableBlockPos();

         for (int var5 = -1; var5 <= 2; var5++) {
            for (int var6 = -1; var6 <= 2; var6++) {
               for (int var7 = -1; var7 <= 2; var7++) {
                  int var8 = idx(var5, var6, var7);
                  var4.set(var2.getX() + var5, var2.getY() + var6, var2.getZ() + var7);
                  this.br[var8] = this.sample(var4);
                  if (var5 == 0 && var6 == 0 && var7 == 0) {
                     this.lv[var8] = 1.0F;
                  } else {
                     BlockState var9 = var1.getBlockState(var4);
                     this.lv[var8] = var9.getShadeBrightness(var1, var4);
                  }
               }
            }
         }

         if (var3 > 0) {
            int var13 = 0;
            int var14 = 0;
            int[][] var15 = new int[][]{{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};

            for (int[] var11 : var15) {
               int var12 = this.br[idx(var11[0], var11[1], var11[2])];
               var13 = Math.max(var13, var12 >> 20 & 15);
               var14 = Math.max(var14, var12 >> 4 & 15);
            }

            this.br[idx(0, 0, 0)] = Math.max(0, var13 - 1) << 20 | Math.max(0, var14 - 1) << 4;
         }
      }

      /** the brightest sky light of the block's own position and its six neighbours (0-15) */
      int skyAround() {
         int best = this.br[idx(0, 0, 0)] >> 20 & 15;
         int[][] d = new int[][]{{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};
         for (int[] o : d) {
            best = Math.max(best, this.br[idx(o[0], o[1], o[2])] >> 20 & 15);
         }
         return best;
      }

      static int idx(int var0, int var1, int var2) {
         return ((var0 + 1) * 4 + var1 + 1) * 4 + var2 + 1;
      }

      int sample(BlockPos var1) {
         int var2 = this.level.getBrightness(LightLayer.SKY, var1);
         int var3 = this.level.getBrightness(LightLayer.BLOCK, var1);
         return var2 << 20 | var3 << 4;
      }

      int br(int var1, int var2, int var3) {
         int var4 = var1 - this.pos.getX();
         int var5 = var2 - this.pos.getY();
         int var6 = var3 - this.pos.getZ();
         return var4 >= -1 && var4 <= 2 && var5 >= -1 && var5 <= 2 && var6 >= -1 && var6 <= 2
            ? this.br[idx(var4, var5, var6)]
            : this.sample(new BlockPos(var1, var2, var3));
      }

      float lv(int var1, int var2, int var3) {
         int var4 = var1 - this.pos.getX();
         int var5 = var2 - this.pos.getY();
         int var6 = var3 - this.pos.getZ();
         if (var4 >= -1 && var4 <= 2 && var5 >= -1 && var5 <= 2 && var6 >= -1 && var6 <= 2) {
            return this.lv[idx(var4, var5, var6)];
         } else {
            BlockPos var7 = new BlockPos(var1, var2, var3);
            return this.level.getBlockState(var7).getShadeBrightness(this.level, var7);
         }
      }
   }
}
