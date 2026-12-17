package gtnharch;

import gtnharch.geom.Placement;
import gtnharch.geom.V3;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Construction wands and sticks on shapes. They only know "a shape": here is which one a click means, and which items pay
 * for it. Their mixins ask; nothing happens here without one of them.
 */
public final class WandShapes {
   /** a shape the way the wand places it, and the item it costs */
   public record Copy(ShapeData data, boolean glow, ItemStack item) {
   }

   /** what the wand's job on this thread is about (every job starts with its own) */
   private static final class Click {
      private ShapeData shape;
      private boolean glow;
      private final BlockHitResult hit;
      private Copy copy;

      private Click(BlockHitResult hit) {
         this.hit = hit;
      }
   }

   private static final ThreadLocal<Click> CLICK = new ThreadLocal<>();
   /** the shape the Exchange Core was told to place */
   private static final Map<UUID, Copy> SELECTED = new ConcurrentHashMap<>();
   private static final ThreadLocal<BlockPos> UNDOING = new ThreadLocal<>();

   private WandShapes() {
   }

   /** a wand's job starts: it was used on this block */
   public static void clicked(Level level, BlockHitResult hit) {
      Click click = new Click(hit);
      if (level.getBlockEntity(hit.getBlockPos()) instanceof ShapeBE be) {
         click.shape = be.data();
         click.glow = be.getBlockState().getValue(ShapeBlock.GLOW);
      }
      CLICK.set(click);
   }

   /** the shape the job places: the one in the off hand, else the clicked one; null when there is neither */
   private static Copy copy(Player player) {
      Click click = CLICK.get();
      if (click == null) {
         return null;
      }
      if (click.copy == null) {
         ItemStack clicked = click.shape == null ? null : ShapeItems.fromData(click.shape, click.glow);
         ItemStack held = player.getOffhandItem();
         if (clicked != null && (!(held.getItem() instanceof ShapeItem) || ShapeItems.sameShape(held, clicked))) {
            click.copy = new Copy(click.shape, click.glow, clicked);
         } else if (held.getItem() instanceof ShapeItem) {
            click.copy = turned(player, held, click);
         }
      }
      return click.copy;
   }

   /** a held shape stands the way it would when placed by hand at the clicked spot */
   private static Copy turned(Player player, ItemStack held, Click click) {
      ShapeData data = ShapeItems.dataOf(held);
      if (data == null) {
         return null;
      }
      Direction face = click.hit.getDirection();
      BlockPos pos = click.hit.getBlockPos().relative(face);
      Vec3 at = click.hit.getLocation().subtract(Vec3.atCenterOf(pos));
      int code = Detail.codeOf(held);
      if (code >= 0) {
         int[] box = Detail.orient(code, face, new double[]{at.x + 0.5, at.y + 0.5, at.z + 0.5});
         if (box == null) {
            return null;
         }
         data = new ShapeData(data.shape(), 0, 0, 0, 0, data.base(), null, Detail.join(box));
      } else {
         Placement.Result to = ShapeItem.orient(data.shape(), face.get3DDataValue(), new V3(at.x, at.y, at.z), player.isShiftKeyDown(), click.shape);
         data = new ShapeData(data.shape(), to.side(), to.turn(), to.offX(), 0, data.base(), data.sec(), data.extra(), data.panels());
      }
      return new Copy(data, ShapeItems.glowOf(held) && ShapeBlock.emitsAny(held), held.copyWithCount(1));
   }

   /** what the current job places, once it looked into the player's inventory */
   public static Copy current() {
      Click click = CLICK.get();
      return click == null ? null : click.copy;
   }

   /** the item of the job's shape, empty when there is none */
   public static ItemStack item(Player player) {
      Copy copy = copy(player);
      return copy == null ? ItemStack.EMPTY : copy.item.copy();
   }

   /** how many of the job's shape the player can pay: only the very same shape counts, whatever a container says it holds */
   public static int count(Player player) {
      Copy copy = copy(player);
      if (copy == null) {
         return 0;
      }
      if (player.isCreative()) {
         return Integer.MAX_VALUE;
      }
      int n = 0;
      Inventory inv = player.getInventory();
      for (int i = 0; i < inv.getContainerSize(); i++) {
         n += ShapeItems.sameShape(inv.getItem(i), copy.item) ? inv.getItem(i).getCount() : 0;
      }
      return n;
   }

   /** takes that many of the same shape, the hotbar last like the wands do; returns how many were missing */
   public static int take(Player player, ItemStack want) {
      int missing = player.isCreative() ? 0 : want.getCount();
      Inventory inv = player.getInventory();
      int size = inv.getContainerSize();
      for (int i = 0; i < size && missing > 0; i++) {
         ItemStack slot = inv.getItem((i + 9) % size);
         if (ShapeItems.sameShape(slot, want)) {
            int n = Math.min(missing, slot.getCount());
            slot.shrink(n);
            missing -= n;
         }
      }
      inv.setChanged();
      return missing;
   }

   /** the block for the job's shape at this position, null when there is none */
   public static BlockState state(Level level, BlockPos pos) {
      Copy copy = current();
      return copy == null ? null : GtnhArch.SHAPE.get().defaultBlockState()
         .setValue(ShapeBlock.WATERLOGGED, level.getFluidState(pos).getType() == Fluids.WATER)
         .setValue(ShapeBlock.GLOW, copy.glow);
   }

   /** the wand put a plain shape there: makes it the one it is a copy of */
   public static void finish(Level level, BlockPos pos, Copy copy) {
      BlockState state = level.getBlockState(pos);
      if (level.getBlockEntity(pos) instanceof ShapeBE be) {
         be.setData(copy.data);
         if (state.getValue(ShapeBlock.GLOW) != copy.glow) {
            level.setBlock(pos, state.setValue(ShapeBlock.GLOW, copy.glow), 3);
         }
      }
   }

   /** still what the wand placed; somebody else's block is neither taken away nor paid back */
   public static boolean unchanged(Level level, BlockPos pos, Copy copy) {
      return level.getBlockEntity(pos) instanceof ShapeBE be && be.data().equals(copy.data);
   }

   /** a surface of shapes goes on for as long as they are the same as the clicked one */
   public static boolean endsHere(Level level, BlockPos pos, BlockHitResult hit) {
      Click click = CLICK.get();
      Direction face = hit.getDirection();
      BlockPos under = pos.relative(face.getOpposite());
      return click != null && click.shape != null && under.get(face.getAxis()) == hit.getBlockPos().get(face.getAxis())
         && level.getBlockEntity(under) instanceof ShapeBE be && !be.data().upright().equals(click.shape.upright());
   }

   /** the Exchange Core was used on this block to choose it */
   public static void select(Level level, Player player, BlockPos pos) {
      if (level.getBlockEntity(pos) instanceof ShapeBE be) {
         boolean glow = be.getBlockState().getValue(ShapeBlock.GLOW);
         SELECTED.put(player.getUUID(), new Copy(be.data(), glow, ShapeItems.fromData(be.data(), glow)));
      } else {
         SELECTED.remove(player.getUUID());
      }
   }

   /** the current job exchanges blocks for the chosen one instead of the clicked one */
   public static void exchange(Player player) {
      Click click = CLICK.get();
      if (click != null) {
         Copy chosen = SELECTED.get(player.getUUID());
         click.shape = chosen == null ? null : chosen.data;
         click.glow = chosen != null && chosen.glow;
         click.copy = null;
      }
   }

   /** wands leave blocks with block entities alone; the one that is being undone is their own */
   public static void undoing(BlockPos pos) {
      UNDOING.set(pos);
   }

   public static boolean isUndoing(BlockPos pos) {
      return pos.equals(UNDOING.get());
   }
}
