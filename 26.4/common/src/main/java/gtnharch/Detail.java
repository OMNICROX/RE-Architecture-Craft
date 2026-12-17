package gtnharch;

import gtnharch.geom.CarpGen;
import gtnharch.geom.ShapeTable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.AxisDirection;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.sounds.BlockSoundSet;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class Detail {
   public static final int COVER = 0;
   public static final int HOLLOW = 1;
   public static final int STRIP = 2;
   public static final int CORNER = 3;
   public static final int POLE = 4;
   static final String[][] NAMES = new String[][]{
      {"Cover", "Panel", "Slab"},
      {"Hollow Cover", "Hollow Panel", "Hollow Slab"},
      {"Strip", "Post", "Pillar"},
      {"Nook", "Corner", "Notch"},
      {"Thin Pole", "Pole", "Thick Pole"}
   };
   static final int[] SIZES = new int[]{2, 4, 8};
   public static final int[] ENTRIES = new int[15];
   public static final int PAGE;

   private Detail() {
   }

   public static int kind(int var0) {
      return var0 >> 4;
   }

   public static int px(int var0) {
      return var0 & 15;
   }

   public static String name(int var0) {
      int var1 = kind(var0);
      int var2 = px(var0);
      int var3 = var2 == 2 ? 0 : (var2 == 4 ? 1 : 2);
      return var1 >= 0 && var1 < 5 ? NAMES[var1][var3] : "Detail";
   }

   public static int made(int var0) {
      int var1 = kind(var0);
      int var2 = px(var0);

      return Math.max(1, Math.min(64, switch (var1) {
         case 0, 1 -> 16 / var2;
         case 2, 4 -> 256 / (var2 * var2);
         default -> 4096 / (var2 * var2 * var2);
      }));
   }

   public static int[] canonical(int var0) {
      int var1 = kind(var0);
      int var2 = px(var0);

      return switch (var1) {
         case 0 -> new int[]{0, 0, 0, 16, var2, 16, 0};
         case 1 -> new int[]{0, 0, 0, 16, var2, 4, 0, 0, 0, 12, 16, var2, 16, 0, 0, 0, 4, 4, var2, 12, 0, 12, 0, 4, 16, var2, 12, 0};
         case 2 -> new int[]{0, 0, 0, 16, var2, var2, 0};
         case 3 -> new int[]{0, 0, 0, var2, var2, var2, 0};
         default -> new int[]{8 - var2 / 2, 0, 8 - var2 / 2, 8 + var2 / 2, 16, 8 + var2 / 2, 0};
      };
   }

   public static ItemStack stack(int var0, BlockState var1, int var2) {
      ItemStack var3 = ShapeItems.shape(202, var1, var2, SawbenchMenu.emitsLight(var1));
      CompoundTag tag = StackTag.get(var3);
      tag.getCompoundOrEmpty("BlockEntityTag").putIntArray("Boxes", canonical(var0));
      tag.putInt("Detail", var0);
      StackTag.set(var3, tag);
      return var3;
   }

   public static int codeOf(ItemStack var0) {
      CompoundTag var1 = StackTag.get(var0);
      if (var1 != null && var1.contains("Detail")) {
         int var2 = var1.getIntOr("Detail", 0);
         for (int var3 : ENTRIES) {
            if (var2 == var3) {
               return var2;
            }
         }
      }
      return -1;
   }

   public static InteractionResult use(UseOnContext var0, int var1) {
      Level var2 = var0.getLevel();
      Direction var3 = var0.getClickedFace();
      Vec3 var4 = var0.getClickLocation();
      if (var0 instanceof net.minecraft.world.item.context.BlockPlaceContext machine) {
         // a machine (Refined Storage's Constructor, AE2's Formation Plane) names the place, but hardly where in it: the middle
         // of the side it places against
         BlockPos cell = machine.getClickedPos();
         var4 = new Vec3(cell.getX() + 0.5 - var3.getStepX() * 0.49, cell.getY() + 0.5 - var3.getStepY() * 0.49, cell.getZ() + 0.5 - var3.getStepZ() * 0.49);
      }
      Vec3 var5 = var4.add((double)var3.getStepX() * 0.001, (double)var3.getStepY() * 0.001, (double)var3.getStepZ() * 0.001);
      BlockPos var6 = BlockPos.containing(var5);
      double[] var7 = new double[]{
         var5.x - (double)var6.getX(), var5.y - (double)var6.getY(), var5.z - (double)var6.getZ()
      };
      int[] var8 = orient(var1, var3, var7);
      if (var8 == null) {
         return InteractionResult.FAIL;
      } else {
         ItemStack var9 = var0.getItemInHand();
         BlockState var10 = ShapeItems.baseOf(var9);
         Player var11 = var0.getPlayer();
         if (var11 != null && !var11.mayUseItemAt(var6, var3, var9)) {
            return InteractionResult.FAIL;
         } else if (!tryAdd(var2, var6, var8, var10, var11)) {
            return InteractionResult.FAIL;
         } else {
            if (!var2.isClientSide()) {
               BlockSoundSet var12 = var10.getSounds(var2);
               var12.placeSound().ifPresent(s -> var2.playSound(null, var6, s, SoundSource.BLOCKS, (var12.volume() + 1.0F) / 2.0F, var12.pitch() * 0.8F));
               if (var11 == null || !var11.getAbilities().instabuild) {
                  var9.shrink(1);
               }
            }

            return InteractionResult.SUCCESS;
         }
      }
   }

   /** whether a click here puts the piece exactly where the wanted block (of one piece) has it */
   static boolean stands(net.minecraft.world.phys.BlockHitResult hit, int code, ShapeData want) {
      Direction side = hit.getDirection();
      BlockPos pos = hit.getBlockPos();
      Vec3 at = hit.getLocation().add(side.getStepX() * 0.001, side.getStepY() * 0.001, side.getStepZ() * 0.001);
      if (!BlockPos.containing(at).equals(pos)) {
         return false;
      }
      return Arrays.equals(orient(code, side, new double[]{at.x - pos.getX(), at.y - pos.getY(), at.z - pos.getZ()}), CarpGen.parse(want.extra()));
   }

   public static int[] orient(int var0, Direction var1, double[] var2) {
      int var3 = kind(var0);
      int var4 = px(var0);
      int var5 = var1.getAxis().ordinal();
      int var6 = var5 == 0 ? 1 : 0;
      int var7 = var5 == 2 ? 1 : 2;
      int var8 = (int)Math.round(var2[var5] * 16.0);
      boolean var9 = var1.getAxisDirection() == AxisDirection.POSITIVE;
      int var10 = var9 ? var8 : var8 - var4;
      int var11 = var9 ? var8 + var4 : var8;
      if (var3 == 4) {
         var10 = 0;
         var11 = 16;
      }

      if (var10 >= 0 && var11 <= 16) {
         double var12 = var2[var6];
         double var14 = var2[var7];
         ArrayList var16 = new ArrayList();
         switch (var3) {
            case 0:
               var16.add(box(var5, var10, var11, var6, 0, 16, var7, 0, 16));
               break;
            case 1:
               var16.add(box(var5, var10, var11, var6, 0, 16, var7, 0, 4));
               var16.add(box(var5, var10, var11, var6, 0, 16, var7, 12, 16));
               var16.add(box(var5, var10, var11, var6, 0, 4, var7, 4, 12));
               var16.add(box(var5, var10, var11, var6, 12, 16, var7, 4, 12));
               break;
            case 2:
               double var22 = Math.min(var12, 1.0 - var12);
               double var19 = Math.min(var14, 1.0 - var14);
               if (var22 < var19) {
                  int var21 = var12 < 0.5 ? 0 : 16 - var4;
                  var16.add(box(var5, var10, var11, var6, var21, var21 + var4, var7, 0, 16));
               } else {
                  int var25 = var14 < 0.5 ? 0 : 16 - var4;
                  var16.add(box(var5, var10, var11, var6, 0, 16, var7, var25, var25 + var4));
               }
               break;
            case 3:
               int var17 = var12 < 0.5 ? 0 : 16 - var4;
               int var18 = var14 < 0.5 ? 0 : 16 - var4;
               var16.add(box(var5, var10, var11, var6, var17, var17 + var4, var7, var18, var18 + var4));
               break;
            default:
               var16.add(box(var5, 0, 16, var6, 8 - var4 / 2, 8 + var4 / 2, var7, 8 - var4 / 2, 8 + var4 / 2));
         }

         int[] var23 = new int[var16.size() * 7];

         for (int var24 = 0; var24 < var16.size(); var24++) {
            System.arraycopy(var16.get(var24), 0, var23, var24 * 7, 7);
         }

         return var23;
      } else {
         return null;
      }
   }

   static int[] box(int var0, int var1, int var2, int var3, int var4, int var5, int var6, int var7, int var8) {
      int[] var9 = new int[3];
      int[] var10 = new int[3];
      var9[var0] = var1;
      var10[var0] = var2;
      var9[var3] = var4;
      var10[var3] = var5;
      var9[var6] = var7;
      var10[var6] = var8;
      return new int[]{var9[0], var9[1], var9[2], var10[0], var10[1], var10[2], 0};
   }

   static boolean overlaps(int[] var0, int[] var1) {
      for (int var2 = 0; var2 + 6 < var1.length; var2 += 7) {
         for (int var3 = 0; var3 + 6 < var0.length; var3 += 7) {
            if (var1[var2] < var0[var3 + 3]
               && var1[var2 + 3] > var0[var3]
               && var1[var2 + 1] < var0[var3 + 4]
               && var1[var2 + 4] > var0[var3 + 1]
               && var1[var2 + 2] < var0[var3 + 5]
               && var1[var2 + 5] > var0[var3 + 2]) {
               return true;
            }
         }
      }

      return false;
   }

   static boolean inside(int[] var0, int var1, int[] var2, int var3) {
      return var0[var1] >= var2[var3]
         && var0[var1 + 1] >= var2[var3 + 1]
         && var0[var1 + 2] >= var2[var3 + 2]
         && var0[var1 + 3] <= var2[var3 + 3]
         && var0[var1 + 4] <= var2[var3 + 4]
         && var0[var1 + 5] <= var2[var3 + 5];
   }

   static boolean boxOverlaps(int[] var0, int var1, int[] var2, int var3) {
      return var0[var1] < var2[var3 + 3]
         && var0[var1 + 3] > var2[var3]
         && var0[var1 + 1] < var2[var3 + 4]
         && var0[var1 + 4] > var2[var3 + 1]
         && var0[var1 + 2] < var2[var3 + 5]
         && var0[var1 + 5] > var2[var3 + 2];
   }

   static List<int[]> subtract(int[] var0, int[] var1) {
      ArrayList var2 = new ArrayList();
      if (var0[0] < var1[3] && var0[3] > var1[0] && var0[1] < var1[4] && var0[4] > var1[1] && var0[2] < var1[5] && var0[5] > var1[2]) {
         int var3 = var0[0];
         int var4 = var0[3];
         int var5 = var0[1];
         int var6 = var0[4];
         if (var0[0] < var1[0]) {
            var2.add(new int[]{var0[0], var0[1], var0[2], var1[0], var0[4], var0[5]});
            var3 = var1[0];
         }

         if (var0[3] > var1[3]) {
            var2.add(new int[]{var1[3], var0[1], var0[2], var0[3], var0[4], var0[5]});
            var4 = var1[3];
         }

         if (var0[1] < var1[1]) {
            var2.add(new int[]{var3, var0[1], var0[2], var4, var1[1], var0[5]});
            var5 = var1[1];
         }

         if (var0[4] > var1[4]) {
            var2.add(new int[]{var3, var1[4], var0[2], var4, var0[4], var0[5]});
            var6 = var1[4];
         }

         if (var0[2] < var1[2]) {
            var2.add(new int[]{var3, var5, var0[2], var4, var6, var1[2]});
         }

         if (var0[5] > var1[5]) {
            var2.add(new int[]{var3, var5, var1[5], var4, var6, var0[5]});
         }

         return var2;
      } else {
         var2.add(var0);
         return var2;
      }
   }

   static Detail.Plan plan(ShapeData var0, int[] var1, BlockState var2) {
      int[] var3 = CarpGen.parse(var0.extra());
      ArrayList var4 = new ArrayList();
      ArrayList var5 = new ArrayList();

      for (int var6 = 0; var6 + 6 < var3.length; var6 += 7) {
         boolean var7 = false;

         for (int var8 = 0; var8 + 6 < var1.length; var8 += 7) {
            if (boxOverlaps(var1, var8, var3, var6) && inside(var3, var6, var1, var8)) {
               var7 = true;
            }
         }

         if (var7) {
            var5.add(Integer.valueOf(var6));
         } else {
            var4.add(Integer.valueOf(var6));
         }
      }

      ArrayList var17 = new ArrayList();

      for (int var18 = 0; var18 + 6 < var1.length; var18 += 7) {
         var17.add(new int[]{var1[var18], var1[var18 + 1], var1[var18 + 2], var1[var18 + 3], var1[var18 + 4], var1[var18 + 5]});
      }

      for (int var22 : (Iterable<Integer>) (Iterable) var4) {
         int[] var9 = new int[]{var3[var22], var3[var22 + 1], var3[var22 + 2], var3[var22 + 3], var3[var22 + 4], var3[var22 + 5]};
         ArrayList var10 = new ArrayList();

         for (int[] var12 : (Iterable<int[]>) (Iterable) var17) {
            var10.addAll(subtract(var12, var9));
         }

         var17 = var10;
      }

      if (var17.isEmpty()) {
         return null;
      } else if (var17.size() > 48) {
         return null;
      } else {
         var1 = new int[var17.size() * 7];

         for (int var20 = 0; var20 < var17.size(); var20++) {
            System.arraycopy(var17.get(var20), 0, var1, var20 * 7, 6);
         }

         BlockState var21 = var0.base();
         BlockState var23 = var0.sec();
         boolean var24 = false;
         boolean var25 = false;

         for (int var28 : (Iterable<Integer>) (Iterable) var4) {
            if (var3[var28 + 6] == 1) {
               var25 = true;
            } else {
               var24 = true;
            }
         }

         int[] var27 = new int[var4.size() * 7];

         for (int var29 = 0; var29 < var4.size(); var29++) {
            System.arraycopy(var3, (Integer)var4.get(var29), var27, var29 * 7, 7);
         }

         if (var4.isEmpty()) {
            var21 = var2;
            var23 = null;
         } else if (!var24 && var23 != null) {
            var21 = var23;
            var23 = null;

            for (int var30 = 6; var30 < var27.length; var30 += 7) {
               var27[var30] = 0;
            }
         } else if (!var25) {
            var23 = null;
         }

         byte var31;
         if (var21 == var2) {
            var31 = 0;
         } else {
            if (var23 != null && var23 != var2) {
               return null;
            }

            var31 = 1;
            var23 = var2;
         }

         int[] var13 = new int[var27.length + var1.length];
         System.arraycopy(var27, 0, var13, 0, var27.length);

         for (int var14 = 0; var14 < var1.length; var14++) {
            var13[var27.length + var14] = var14 % 7 == 6 ? var31 : var1[var14];
         }

         int[] var32 = new int[var5.size() * 7];

         for (int var15 = 0; var15 < var5.size(); var15++) {
            System.arraycopy(var3, (Integer)var5.get(var15), var32, var15 * 7, 7);
         }

         return new Detail.Plan(var13, var21, var23, var32);
      }
   }

   static ItemStack pieceItem(int[] var0, int var1, ShapeData var2) {
      int[] var3 = new int[7];
      System.arraycopy(var0, var1, var3, 0, 7);
      BlockState var4 = var3[6] == 1 && var2.sec() != null ? var2.sec() : var2.base();
      var3[6] = 0;
      ItemStack var5 = ShapeItems.shape(202, var4, 1, SawbenchMenu.emitsLight(var4));
      CompoundTag tag5 = StackTag.get(var5);
      tag5.getCompoundOrEmpty("BlockEntityTag").putIntArray("Boxes", var3);
      int var6 = classify(var3);
      if (var6 >= 0) {
         tag5.getCompoundOrEmpty("BlockEntityTag").putIntArray("Boxes", canonical(var6));
         tag5.putInt("Detail", var6);
      }
      StackTag.set(var5, tag5);

      return var5;
   }

   /** whether a shape may take this block's place: as the game has it, not that of snow more than a layer deep */
   public static boolean givesWay(BlockState state) {
      return state.canBeReplaced() && !(state.hasProperty(net.minecraft.world.level.block.SnowLayerBlock.LAYERS) && state.getValue(net.minecraft.world.level.block.SnowLayerBlock.LAYERS) > 1);
   }

   /** whether nobody stands where the piece goes */
   private static boolean nobodyThere(Level level, BlockPos pos, int[] boxes) {
      return level.isUnobstructed(null, ShapeBlock.shapeFor(new ShapeData(202, 0, 0, 0, 0, net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(), null, join(boxes)))
         .move((double)pos.getX(), (double)pos.getY(), (double)pos.getZ()));
   }

   static boolean tryAdd(Level var0, BlockPos var1, int[] var2, BlockState var3, Player var4) {
      BlockState var5 = var0.getBlockState(var1);
      boolean var6 = SawbenchMenu.emitsLight(var3);
      if (var5.is(GtnhArch.SHAPE.get()) && var0.getBlockEntity(var1) instanceof ShapeBE var7 && var7.data().shape() == 202) {
         ShapeData var14 = var7.data();
         Detail.Plan var15 = plan(var14, var2, var3);
         if (var15 == null || !nobodyThere(var0, var1, var2)) {
            return false;
         } else if (var0.isClientSide()) {
            return true;
         } else if (!gtnharch.platform.Platform.allowed(var0, var1, var5, var4)) {
            return false;
         } else {
            var7.setData(new ShapeData(202, 0, 0, 0, 0, var15.base(), var15.sec(), join(var15.all())));
            syncGlow(var0, var1, var14, var7.data());
            ShapeBlock.sendAgain(var0, var1);
            if (var4 == null || !var4.getAbilities().instabuild) {
               for (int var16 = 0; var16 + 6 < var15.removed().length; var16 += 7) {
                  ItemStack var17 = pieceItem(var15.removed(), var16, var14);
                  if (var4 != null) {
                     var4.getInventory().placeItemBackInInventory(var17, net.minecraft.util.Prediction.SERVER_ONLY);
                  } else {
                     Block.popResource(var0, var1, var17);
                  }
               }
            }

            var0.getChunkSource().getLightEngine().checkBlock(var1);
            return true;
         }
      } else if (!givesWay(var5)) {
         return false;
      } else {
         if (!nobodyThere(var0, var1, var2)) {
            return false;
         } else if (var0.isClientSide()) {
            return true;
         } else {
            boolean var13 = var0.getFluidState(var1).getType() == Fluids.WATER;
            BlockState var9 = GtnhArch.SHAPE
               .get()
               .defaultBlockState()
               .setValue(ShapeBlock.WATERLOGGED, Boolean.valueOf(var13))
               .setValue(ShapeBlock.GLOW, Boolean.valueOf(var6));
            if (!gtnharch.platform.Platform.allowed(var0, var1, var9, var4) || !var0.setBlock(var1, var9, 3)) {
               return false;
            } else {
               if (var0.getBlockEntity(var1) instanceof ShapeBE var10) {
                  var10.setData(new ShapeData(202, 0, 0, 0, 0, var3, null, join(var2)));
                  ShapeBlock.sendAgain(var0, var1);
               }

               return true;
            }
         }
      }
   }

   static boolean anyEmits(ShapeData var0) {
      return SawbenchMenu.emitsLight(var0.base()) || var0.sec() != null && SawbenchMenu.emitsLight(var0.sec());
   }

   static void syncGlow(Level var0, BlockPos var1, ShapeData var2, ShapeData var3) {
      BlockState var4 = var0.getBlockState(var1);
      if (var4.is(GtnhArch.SHAPE.get())) {
         boolean var5 = var4.getValue(ShapeBlock.GLOW);
         boolean var6 = var5 && !anyEmits(var2);
         boolean var7 = anyEmits(var3) || var6;
         if (var7 != var5) {
            var0.setBlock(var1, var4.setValue(ShapeBlock.GLOW, Boolean.valueOf(var7)), 3);
         }

         var0.getChunkSource().getLightEngine().checkBlock(var1);
      }
   }

   static String join(int[] var0) {
      StringBuilder var1 = new StringBuilder();

      for (int var2 = 0; var2 < var0.length; var2++) {
         if (var2 > 0) {
            var1.append(',');
         }

         var1.append(var0[var2]);
      }

      return var1.toString();
   }

   public static Detail.Preview preview(Level var0, Vec3 var1, Direction var2, int var3, BlockState var4) {
      Vec3 var5 = var1.add((double)var2.getStepX() * 0.001, (double)var2.getStepY() * 0.001, (double)var2.getStepZ() * 0.001);
      BlockPos var6 = BlockPos.containing(var5);
      int[] var7 = orient(
         var3, var2, new double[]{var5.x - (double)var6.getX(), var5.y - (double)var6.getY(), var5.z - (double)var6.getZ()}
      );
      if (var7 == null) {
         return null;
      } else {
         BlockState var8 = var0.getBlockState(var6);
         boolean var9;
         if (var8.is(GtnhArch.SHAPE.get()) && var0.getBlockEntity(var6) instanceof ShapeBE var10 && var10.data().shape() == 202) {
            var9 = plan(var10.data(), var7, var4) != null;
         } else {
            var9 = givesWay(var8);
         }

         return new Detail.Preview(var6, var7, var9);
      }
   }

   public static int lookedAt(Player var0, BlockPos var1, int[] var2) {
      Vec3 var3 = var0.getEyePosition(1.0F);
      double var4 = gtnharch.platform.Platform.get().blockReach(var0) + 1.0;
      Vec3 var6 = var3.add(var0.getViewVector(1.0F).scale(var4));
      int var7 = -1;
      double var8 = Double.MAX_VALUE;

      for (int var10 = 0; var10 + 6 < var2.length; var10 += 7) {
         AABB var11 = new AABB(
               (double)var2[var10] / 16.0,
               (double)var2[var10 + 1] / 16.0,
               (double)var2[var10 + 2] / 16.0,
               (double)var2[var10 + 3] / 16.0,
               (double)var2[var10 + 4] / 16.0,
               (double)var2[var10 + 5] / 16.0
            )
            .move(var1);
         Optional var12 = var11.clip(var3, var6);
         if (var12.isPresent()) {
            double var13 = ((Vec3)var12.get()).distanceToSqr(var3);
            if (var13 < var8) {
               var8 = var13;
               var7 = var10 / 7;
            }
         }
      }

      return var7;
   }

   public static ItemStack breakPiece(Level var0, BlockPos var1, ShapeBE var2, Player var3) {
      ShapeData var4 = var2.data();
      int[] var5 = CarpGen.parse(var4.extra());
      if (var5.length <= 7) {
         return null;
      } else {
         int var6 = lookedAt(var3, var1, var5);
         if (var6 < 0) {
            return null;
         } else {
            int[] var7 = new int[7];
            System.arraycopy(var5, var6 * 7, var7, 0, 7);
            int[] var8 = new int[var5.length - 7];
            System.arraycopy(var5, 0, var8, 0, var6 * 7);
            System.arraycopy(var5, var6 * 7 + 7, var8, var6 * 7, var5.length - var6 * 7 - 7);
            BlockState var9 = var7[6] == 1 && var4.sec() != null ? var4.sec() : var4.base();
            boolean var10 = false;

            for (int var11 = 6; var11 < var8.length; var11 += 7) {
               var10 |= var8[var11] == 1;
            }

            BlockState var16 = var4.base();
            BlockState var12 = var4.sec();
            boolean var13 = false;

            for (int var14 = 6; var14 < var8.length; var14 += 7) {
               var13 |= var8[var14] == 0;
            }

            if (!var13 && var12 != null) {
               var16 = var12;
               var12 = null;

               for (int var17 = 6; var17 < var8.length; var17 += 7) {
                  var8[var17] = 0;
               }
            } else if (!var10) {
               var12 = null;
            }

            var2.setData(new ShapeData(202, 0, 0, 0, 0, var16, var12, join(var8)));
            if (!var0.isClientSide()) {
               syncGlow(var0, var1, var4, var2.data());
               ShapeBlock.sendAgain(var0, var1);
            }

            ItemStack var18 = ShapeItems.shape(202, var9, 1, SawbenchMenu.emitsLight(var9));
            var7[6] = 0;
            CompoundTag tag18 = StackTag.get(var18);
            tag18.getCompoundOrEmpty("BlockEntityTag").putIntArray("Boxes", var7);
            int var15 = classify(var7);
            if (var15 >= 0) {
               tag18.getCompoundOrEmpty("BlockEntityTag").putIntArray("Boxes", canonical(var15));
               tag18.putInt("Detail", var15);
            }
            StackTag.set(var18, tag18);

            return var18;
         }
      }
   }

   static int classify(int[] var0) {
      int var1 = var0[3] - var0[0];
      int var2 = var0[4] - var0[1];
      int var3 = var0[5] - var0[2];
      int[] var4 = new int[]{var1, var2, var3};
      Arrays.sort(var4);

      for (int var8 : SIZES) {
         if (var4[0] == var8 && var4[1] == 16 && var4[2] == 16) {
            return 0 + var8;
         }

         if (var4[0] == var8 && var4[1] == var8 && var4[2] == 16) {
            boolean var9 = (var1 == 16 || var0[0] == 8 - var8 / 2) && (var2 == 16 || var0[1] == 8 - var8 / 2) && (var3 == 16 || var0[2] == 8 - var8 / 2);
            return (var9 ? 4 : 2) * 16 + var8;
         }

         if (var4[0] == var8 && var4[1] == var8 && var4[2] == var8) {
            return 48 + var8;
         }
      }

      return -1;
   }

   static {
      int var0 = 0;

      for (int var1 = 0; var1 < 5; var1++) {
         for (int var5 : SIZES) {
            ENTRIES[var0++] = var1 * 16 + var5;
         }
      }

      PAGE = ShapeTable.PAGES.length;
   }

   static record Plan(int[] all, BlockState base, BlockState sec, int[] removed) {
   }

   public static record Preview(BlockPos pos, int[] boxes, boolean ok) {
   }
}
