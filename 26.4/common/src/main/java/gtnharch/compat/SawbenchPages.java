package gtnharch.compat;

import gtnharch.Detail;
import gtnharch.GtnhArch;
import gtnharch.SawbenchMenu;
import gtnharch.ShapeItems;
import gtnharch.geom.ShapeTable;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What the Sawbench makes, for recipe viewers (JEI, EMI, NEI). Every block it takes makes every shape: a list of all of them
 * would hold hundreds of thousands of recipes, so the viewers list the shapes in oak planks and ask here for any other block
 * when a player looks one up (the way AE2 shows its facades). Same numbers as the bench itself ({@link SawbenchMenu}).
 */
public final class SawbenchPages {
   private SawbenchPages() {
   }

   /** one page: the material that goes in, the shapes (or pieces) that come out */
   public record Sawing(ItemStack material, ItemStack shapes) {
   }

   private static int[] order;

   /** every shape of the bench's pages once, in page order (60 = the Face Panel) */
   public static int[] shapes() {
      if (order == null) {
         BitSet seen = new BitSet();
         List<Integer> all = new ArrayList<>();
         for (int[] page : ShapeTable.PAGES) {
            for (int shape : page) {
               if (!seen.get(shape)) {
                  seen.set(shape);
                  all.add(shape);
               }
            }
         }
         order = all.stream().mapToInt(Integer::intValue).toArray();
      }
      return order;
   }

   /** the block of a stack the bench takes, or null */
   public static Block material(ItemStack stack) {
      if (stack.getItem() instanceof BlockItem item && item.getBlock() != Blocks.AIR && SawbenchMenu.acceptable(item.getBlock())) {
         return item.getBlock();
      }
      return null;
   }

   /** the material whose pages every viewer lists in full */
   public static boolean listed(Block block) {
      return block == Blocks.OAK_PLANKS;
   }

   /** every item the bench takes, in registry order */
   public static List<ItemStack> materials() {
      List<ItemStack> out = new ArrayList<>();
      for (Item item : BuiltInRegistries.ITEM) {
         ItemStack stack = new ItemStack(item);
         if (material(stack) != null) {
            out.add(stack);
         }
      }
      return out;
   }

   /** what one shape takes and makes of this block */
   public static Sawing shape(int shape, Block block) {
      BlockState state = block.defaultBlockState();
      int per = block instanceof SlabBlock ? 2 : 1;
      int made = ShapeTable.MADE[shape];
      ItemStack out = shape == 60 ? ShapeItems.cladding(state, made) : ShapeItems.shape(shape, state, made, SawbenchMenu.emitsLight(state));
      return new Sawing(new ItemStack(block, per * ShapeTable.USED[shape]), out);
   }

   /** what one detail piece takes and makes of this block */
   public static Sawing detail(int piece, Block block) {
      BlockState state = block.defaultBlockState();
      int made = Math.max(1, Detail.made(piece) / (block instanceof SlabBlock ? 2 : 1));
      return new Sawing(new ItemStack(block), Detail.stack(piece, state, made));
   }

   /** every page of this block: the shapes, then the detail pieces */
   public static List<Sawing> of(Block block) {
      List<Sawing> out = new ArrayList<>();
      for (int shape : shapes()) {
         out.add(shape(shape, block));
      }
      for (int piece : Detail.ENTRIES) {
         out.add(detail(piece, block));
      }
      return out;
   }

   /** the page that makes this stack (a shape, a Face Panel or a detail piece of any material), or null */
   public static Sawing madeInto(ItemStack stack) {
      if (stack.isEmpty()) {
         return null;
      }
      if (stack.is(GtnhArch.CLADDING.get())) {
         Block block = takes(ShapeItems.claddingMaterial(stack));
         return block == null ? null : shape(60, block);
      }
      if (!stack.is(GtnhArch.SHAPE_ITEM.get())) {
         return null;
      }
      Block block = takes(ShapeItems.baseOf(stack));
      if (block == null) {
         return null;
      }
      int piece = Detail.codeOf(stack);
      if (piece >= 0) {
         return detail(piece, block);
      }
      int shape = ShapeItems.shapeOf(stack);
      for (int s : shapes()) {
         if (s == shape && s != 60) {
            return shape(shape, block);
         }
      }
      return null;
   }

   private static Block takes(BlockState state) {
      Block block = state.getBlock();
      return block.asItem() != Items.AIR && SawbenchMenu.acceptable(block) ? block : null;
   }
}
