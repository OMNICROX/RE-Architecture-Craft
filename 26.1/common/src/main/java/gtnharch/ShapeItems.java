package gtnharch;

import gtnharch.geom.CarpGen;
import gtnharch.geom.ShapeTable;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public final class ShapeItems {
   public static ItemStack shape(int var0, BlockState var1, int var2, boolean var3) {
      ItemStack var4 = new ItemStack(GtnhArch.SHAPE_ITEM.get(), var2);
      CompoundTag var5 = new CompoundTag();
      var5.putInt("Shape", var0);
      var5.put("Base", NbtUtils.writeBlockState(var1));
      CompoundTag tag = new CompoundTag();
      tag.put("BlockEntityTag", var5);
      if (var3) {
         CompoundTag var6 = new CompoundTag();
         var6.putString("glow", "true");
         tag.put("BlockStateTag", var6);
      }
      StackTag.set(var4, tag);

      return var4;
   }

   public static ItemStack fromData(ShapeData var0, boolean var1) {
      int[] boxes = var0.shape() == 202 ? CarpGen.parse(var0.extra()) : null;
      if (boxes != null && boxes.length == 7) {
         // a single piece is the same item as before it was placed (Cover, Strip, ...)
         return Detail.pieceItem(boxes, 0, var0);
      }

      ItemStack var2 = shape(var0.shape(), var0.base(), 1, var1);
      CompoundTag tag = StackTag.get(var2);
      CompoundTag var3 = tag.getCompoundOrEmpty("BlockEntityTag");
      if (var0.sec() != null) {
         var3.put("Secondary", NbtUtils.writeBlockState(var0.sec()));
      }

      var0.panels().write(var3);
      if (var0.shape() == 202) {
         var3.putIntArray("Boxes", CarpGen.parse(var0.extra()));
      } else if (var0.shape() >= 200 && !var0.extra().isEmpty()) {
         var3.putInt("Data", CarpGen.parse(var0.extra())[0]);
      }

      StackTag.set(var2, tag);
      return var2;
   }

   public static ItemStack cladding(BlockState var0, int var1) {
      ItemStack var2 = new ItemStack(GtnhArch.CLADDING.get(), var1);
      CompoundTag tag = new CompoundTag();
      tag.put("Material", NbtUtils.writeBlockState(var0));
      StackTag.set(var2, tag);
      return var2;
   }

   public static int shapeOf(ItemStack var0) {
      CompoundTag var1 = StackTag.get(var0);
      return var1 != null && var1.contains("BlockEntityTag") ? var1.getCompoundOrEmpty("BlockEntityTag").getIntOr("Shape", 0) : 0;
   }

   public static BlockState baseOf(ItemStack var0) {
      CompoundTag var1 = StackTag.get(var0);
      if (var1 != null && var1.contains("BlockEntityTag")) {
         CompoundTag var2 = var1.getCompoundOrEmpty("BlockEntityTag");
         if (var2.contains("Base")) {
            // the block of a mod that is gone: the same as a placed shape of it
            BlockState base = ShapeBE.readState(var2, "Base");
            return base == null ? Blocks.STONE.defaultBlockState() : base;
         }
      }

      return Blocks.OAK_PLANKS.defaultBlockState();
   }

   public static BlockState secondaryOf(ItemStack var0) {
      CompoundTag var1 = StackTag.get(var0);
      if (var1 != null && var1.contains("BlockEntityTag")) {
         return ShapeBE.readState(var1.getCompoundOrEmpty("BlockEntityTag"), "Secondary");
      }

      return null;
   }

   public static Panels panelsOf(ItemStack var0) {
      CompoundTag var1 = StackTag.get(var0);
      return var1 != null && var1.contains("BlockEntityTag") ? Panels.read(var1.getCompoundOrEmpty("BlockEntityTag")) : Panels.NONE;
   }

   public static String extraOf(ItemStack var0) {
      CompoundTag var1 = StackTag.get(var0);
      return var1 != null && var1.contains("BlockEntityTag") ? ShapeBE.readExtra(var1.getCompoundOrEmpty("BlockEntityTag")) : "";
   }

   /** the shape a stack places, not turned yet; null for an item without any data */
   public static ShapeData dataOf(ItemStack stack) {
      if (StackTag.get(stack) == null || !StackTag.get(stack).contains("BlockEntityTag")) {
         return null;
      }

      BlockState base = baseOf(stack), sec = secondaryOf(stack);
      return new ShapeData(shapeOf(stack), 0, 0, 0, 0, base, sec, extraOf(stack), panelsOf(stack));
   }

   /**
    * The same shape of the same material, for mods that take one as payment. Whether it glows is a stroke of the Glow
    * Brush and costs nothing, and a detail block is the same one whichever way round it stands.
    */
   public static boolean sameShape(ItemStack one, ItemStack other) {
      if (!(one.getItem() instanceof ShapeItem) || !(other.getItem() instanceof ShapeItem)) {
         return false;
      }
      ShapeData a = dataOf(one), b = dataOf(other);
      if (a == null || b == null) {
         return false;
      }
      for (int turns = b.shape() == 202 ? 4 : 1; turns > 0; turns--) {
         if (a.upright().equals(b.upright())) {
            return true;
         }
         b = b.clockwise();
      }
      return false;
   }

   public static BlockState claddingMaterial(ItemStack var0) {
      CompoundTag var1 = StackTag.get(var0);
      if (var1 != null && var1.contains("Material")) {
         BlockState material = ShapeBE.readState(var1, "Material");
         return material == null ? Blocks.STONE.defaultBlockState() : material;
      }
      return Blocks.OAK_PLANKS.defaultBlockState();
   }

   public static boolean glowOf(ItemStack var0) {
      CompoundTag var1 = StackTag.get(var0);
      return var1 != null && var1.contains("BlockStateTag") && "true".equals(var1.getCompoundOrEmpty("BlockStateTag").getStringOr("glow", ""));
   }

   public static String title(int var0) {
      if (var0 == 200) {
         return "Carpenter's Slope";
      } else if (var0 == 201) {
         return "Carpenter's Collapsible Block";
      } else {
         return var0 == 202 ? "Detail Block" : ShapeTable.title(var0);
      }
   }
}
