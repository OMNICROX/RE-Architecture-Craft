package gtnharch.client;

import gtnharch.GtnhArch;
import gtnharch.ShapeBE;
import gtnharch.ShapeData;
import gtnharch.geom.Geometry;
import gtnharch.geom.Mesh;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.AxisDirection;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public final class Ctm {
   static final int[] MAP = new int[]{
      0,
      3,
      0,
      3,
      12,
      5,
      12,
      15,
      0,
      3,
      0,
      3,
      12,
      5,
      12,
      15,
      1,
      2,
      1,
      2,
      4,
      7,
      4,
      29,
      1,
      2,
      1,
      2,
      13,
      31,
      13,
      14,
      0,
      3,
      0,
      3,
      12,
      5,
      12,
      15,
      0,
      3,
      0,
      3,
      12,
      5,
      12,
      15,
      1,
      2,
      1,
      2,
      4,
      7,
      4,
      29,
      1,
      2,
      1,
      2,
      13,
      31,
      13,
      14,
      36,
      17,
      36,
      17,
      24,
      19,
      24,
      43,
      36,
      17,
      36,
      17,
      24,
      19,
      24,
      43,
      16,
      18,
      16,
      18,
      6,
      46,
      6,
      21,
      16,
      18,
      16,
      18,
      28,
      9,
      28,
      22,
      36,
      17,
      36,
      17,
      24,
      19,
      24,
      43,
      36,
      17,
      36,
      17,
      24,
      19,
      24,
      43,
      37,
      40,
      37,
      40,
      30,
      8,
      30,
      34,
      37,
      40,
      37,
      40,
      25,
      23,
      25,
      45,
      0,
      3,
      0,
      3,
      12,
      5,
      12,
      15,
      0,
      3,
      0,
      3,
      12,
      5,
      12,
      15,
      1,
      2,
      1,
      2,
      4,
      7,
      4,
      29,
      1,
      2,
      1,
      2,
      13,
      31,
      13,
      14,
      0,
      3,
      0,
      3,
      12,
      5,
      12,
      15,
      0,
      3,
      0,
      3,
      12,
      5,
      12,
      15,
      1,
      2,
      1,
      2,
      4,
      7,
      4,
      29,
      1,
      2,
      1,
      2,
      13,
      31,
      13,
      14,
      36,
      39,
      36,
      39,
      24,
      41,
      24,
      27,
      36,
      39,
      36,
      39,
      24,
      41,
      24,
      27,
      16,
      42,
      16,
      42,
      6,
      20,
      6,
      10,
      16,
      42,
      16,
      42,
      28,
      35,
      28,
      44,
      36,
      39,
      36,
      39,
      24,
      41,
      24,
      27,
      36,
      39,
      36,
      39,
      24,
      41,
      24,
      27,
      37,
      38,
      37,
      38,
      30,
      11,
      30,
      32,
      37,
      38,
      37,
      38,
      25,
      33,
      25,
      26
   };

   public static String set(Block var0) {
      ResourceLocation var1 = BuiltInRegistries.BLOCK.getKey(var0);
      if (!"minecraft".equals(var1.getNamespace())) {
         return null;
      } else {
         String var2 = var1.getPath();
         if (var2.equals("glass")) {
            return "standard";
         } else if (var2.equals("tinted_glass")) {
            return "tinted";
         } else {
            return var2.endsWith("_stained_glass") ? var2.substring(0, var2.length() - "_stained_glass".length()) : null;
         }
      }
   }

   /** null while the textures are loaded again (F3 + T, another resource pack): chunks are built meanwhile, and the game has none to give then */
   public static TextureAtlasSprite sprite(String var0, int var1) {
      try {
         return Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(ResourceLocation.fromNamespaceAndPath("gtnh_arch", "block/ctm/glass/" + var0 + "/" + var1));
      } catch (IllegalStateException e) {
         return null;
      }
   }

   static Direction[] dirs(Direction var0) {
      Direction var1 = var0 == Direction.UP ? Direction.NORTH : (var0 == Direction.DOWN ? Direction.SOUTH : Direction.UP);
      Direction var2 = var0.getAxisDirection() == AxisDirection.POSITIVE ? var1.getClockWise(var0.getAxis()) : var1.getCounterClockWise(var0.getAxis());
      return new Direction[]{var2, var1.getOpposite(), var2.getOpposite(), var1};
   }

   public static int tile(BlockPos var0, Direction var1, Ctm.Neighbour var2) {
      Direction[] var3 = dirs(var1);
      int var4 = 0;

      for (int var5 = 0; var5 < 4; var5++) {
         if (var2.has(var0.relative(var3[var5]))) {
            var4 |= 1 << var5 * 2;
         }
      }

      for (int var8 = 0; var8 < 4; var8++) {
         int var7 = (var8 + 1) % 4;
         if ((var4 >>> var8 * 2 & 1) == 1 && (var4 >>> var7 * 2 & 1) == 1 && var2.has(var0.relative(var3[var8]).relative(var3[var7]))) {
            var4 |= 1 << var8 * 2 + 1;
         }
      }

      return MAP[var4];
   }

   static boolean shows(BlockAndTintGetter var0, BlockPos var1, Direction var2, Block var3) {
      BlockState var4 = var0.getBlockState(var1);
      if (var4.getBlock() == var3) {
         return true;
      } else if (var4.is(GtnhArch.SHAPE.get()) && var0.getBlockEntity(var1) instanceof ShapeBE var5) {
         ShapeData var12 = var5.data();
         BlockState[] mats = ShapeModels.materials(var12.base(), var12.sec(), var12.panels());
         boolean any = false;
         for (BlockState mat : mats) {
            any |= mat != null && mat.getBlock() == var3;
         }
         if (!any) {
            return false;
         }

         Geometry.Key key = ShapeModels.geomKey(var0, var1, var12);
         for (Mesh.Face face : Geometry.mesh(key).faces) {
            if ((face.geo != null ? face.geo : face.normal).facing() == var2.get3DDataValue()
               && mats[ShapeModels.matOf(face, key, mats, var12.panels())].getBlock() == var3) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   interface Neighbour {
      boolean has(BlockPos var1);
   }
}
