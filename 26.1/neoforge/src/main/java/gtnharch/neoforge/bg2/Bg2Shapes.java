package gtnharch.neoforge.bg2;

import com.direwolf20.buildinggadgets2.common.blockentities.RenderBlockBE;
import com.direwolf20.buildinggadgets2.common.items.GadgetBuilding;
import com.direwolf20.buildinggadgets2.common.items.GadgetExchanger;
import com.direwolf20.buildinggadgets2.common.worlddata.BG2Data;
import com.direwolf20.buildinggadgets2.util.BuildingUtils;
import com.direwolf20.buildinggadgets2.util.GadgetNBT;
import com.direwolf20.buildinggadgets2.util.datatypes.StatePos;
import com.direwolf20.buildinggadgets2.util.datatypes.TagPos;
import gtnharch.GtnhArch;
import gtnharch.ShapeBE;
import gtnharch.ShapeBlock;
import gtnharch.ShapeData;
import gtnharch.ShapeItem;
import gtnharch.ShapeItems;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandlerUtil;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

/**
 * Building Gadgets 2 remembers blocks as block states. A shape's form and material are in its block entity, so to the
 * gadgets every shape is the same block: they built stone roof tiles, took any shape item for it and lost the shape on
 * exchange, destroy and undo. The mixins next door call in here to carry the shape's data along:
 * <ul>
 * <li>building and exchanging: the picked shape is kept on the gadget;</li>
 * <li>copying: the shapes of the area go into the gadget's list of block entity data (which cut and paste already uses),
 * so templates, redprints and turning the copy work on them too;</li>
 * <li>destroying and exchanging: the old shape is kept in the undo list and handed back as the right item.</li>
 * </ul>
 * Everything but the preview runs on the server thread, one block at a time, hence the plain static fields.
 */
public final class Bg2Shapes {
   private static final String KEY = "gtnh_arch:shape";

   // ---- one click of a gadget: which shape goes where
   private static boolean planning;
   private static ShapeData planAll;
   private static Map<BlockPos, ShapeData> planAt = Map.of();
   private static BlockPos planOrigin = BlockPos.ZERO;

   // ---- one block being worked on by the gadgets' tick handler
   /** the shape to place, the shape that stood there before */
   private static ShapeData target, old;
   private static boolean removing;

   /** while an exchange is undone: what stood where */
   private static Map<BlockPos, ShapeData> undoing;

   private Bg2Shapes() {
   }

   public static boolean isShape(BlockState state) {
      return state != null && state.is(GtnhArch.SHAPE.get());
   }

   // ------------------------------------------------------------------ the gadget's own shape

   /** keeps the shape at a position on the gadget; it counts for as long as the gadget is set to a shape */
   public static void pick(ItemStack gadget, Level level, BlockPos pos) {
      if (level.getBlockEntity(pos) instanceof ShapeBE be) {
         CompoundTag tag = gadget.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
         tag.put(KEY, write(be.data()));
         CustomData.set(DataComponents.CUSTOM_DATA, gadget, tag);
      }
   }

   /** the shape the building or exchanging gadget is set to, or null */
   public static ShapeData picked(ItemStack gadget) {
      if (!(gadget.getItem() instanceof GadgetBuilding || gadget.getItem() instanceof GadgetExchanger)) {
         return null;
      }
      CustomData custom = gadget.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);
      return isShape(GadgetNBT.getGadgetBlockState(gadget)) ? load(custom.copyTag()) : null;
   }

   private static CompoundTag write(ShapeData data) {
      CompoundTag tag = new CompoundTag();
      // the gadgets turn both the block state and, through turned() below, this data: the data counts
      ShapeBE.writeFixed(data, tag);
      return tag;
   }

   private static boolean isShapeTag(CompoundTag tag) {
      return tag != null && tag.getInt("Shape").isPresent() && tag.getCompound("Base").isPresent();
   }

   // ------------------------------------------------------------------ a click

   // a click that fails half way (nothing copied yet, say) never gets to its end, so every beginning also clears the rest

   public static void beginPlan(ItemStack gadget, Level level, BlockPos origin) {
      endUndo();
      planning = true;
      planOrigin = origin;
      planAll = picked(gadget);
      planAt = planAll != null || level.getServer() == null ? Map.of() : byPos(BG2Data.get(level.getServer().overworld()).peekTEMap(GadgetNBT.getUUID(gadget)));
   }

   public static void endPlan() {
      planning = false;
      planAll = null;
      planAt = Map.of();
   }

   private static Map<BlockPos, ShapeData> byPos(List<TagPos> tags) {
      if (tags == null || tags.isEmpty()) {
         return Map.of();
      }
      Map<BlockPos, ShapeData> out = new HashMap<>();
      Map<CompoundTag, ShapeData> seen = new HashMap<>();
      for (TagPos t : tags) {
         if (isShapeTag(t.tag)) {
            out.put(t.pos, seen.computeIfAbsent(t.tag, ShapeBE::readData));
         }
      }
      return out;
   }

   private static ShapeData planned(BlockPos pos) {
      return planAll != null ? planAll : planAt.get(pos);
   }

   /** a block goes on the gadget's to-do list: it takes its shape along */
   public static void enqueue(StatePos todo) {
      ShapeCarrier carrier = (ShapeCarrier) todo;
      if (isShape(todo.state) && carrier.gtnharch$shape() == null) {
         carrier.gtnharch$shape(undoing != null ? undoing.get(todo.pos) : planning ? planned(todo.pos) : null);
      }
   }

   // ------------------------------------------------------------------ the tick handler's current block

   public static void beginBlock(List<StatePos> todo, Level level, BlockPos origin, boolean remove) {
      endBlock();
      endPlan();
      endUndo();
      if (todo.isEmpty()) {
         return;
      }
      StatePos next = todo.get(0);
      removing = remove;
      target = isShape(next.state) ? ((ShapeCarrier) next).gtnharch$shape() : null;
      BlockPos pos = next.pos.offset(origin);
      if (level.getBlockEntity(pos) instanceof ShapeBE be) {
         old = be.data();
      } else if (level.getBlockEntity(pos) instanceof RenderBlockBE be && isShape(be.targetBlock) && isShapeTag(be.blockEntityData)) {
         // still growing: the gadget treats it as the block it is going to be
         old = ShapeBE.readData(be.blockEntityData);
      }
   }

   public static void endBlock() {
      target = null;
      old = null;
      removing = false;
   }

   /** from here on the gadget asks for the old block's drops */
   public static void givingBack() {
      removing = true;
   }

   /** whether a block is already what the gadget wants; for two shapes the state alone does not say */
   public static boolean sameBlock(BlockState a, Object b) {
      return (a.equals(b) || isShape(a) && b instanceof BlockState s && ShapeBlock.unturned(a) == ShapeBlock.unturned(s)) && (!isShape(a) || target == null || target.equals(old));
   }

   /** the gadget's in-between block gets the shape's data, which it hands to the block it turns into */
   public static CompoundTag growing(BlockState to, CompoundTag before) {
      if (isShape(to)) {
         return target == null ? null : write(target);
      }
      return isShapeTag(before) ? null : before;
   }

   /** a block was replaced or removed: the undo list remembers which shape it was */
   public static void remember(StatePos done) {
      if (old != null && isShape(done.state)) {
         ((ShapeCarrier) done).gtnharch$shape(old);
      }
   }

   public static void beginUndo() {
      endPlan();
      undoing = new HashMap<>();
   }

   public static void undoList(List<StatePos> list) {
      if (undoing != null && list != null) {
         for (StatePos p : list) {
            ShapeData data = ((ShapeCarrier) p).gtnharch$shape();
            if (data != null) {
               undoing.put(p.pos, data);
            }
         }
      }
   }

   public static void endUndo() {
      undoing = null;
   }

   // ------------------------------------------------------------------ items

   /** the items a shape costs or gives back, or null when the gadget should find out itself */
   public static List<ItemStack> items(BlockState state, BlockPos pos, boolean giveBack) {
      if (!isShape(state)) {
         return null;
      }
      ShapeData data = planning ? planned(pos.subtract(planOrigin)) : giveBack || removing ? old : target;
      if (data == null) {
         return null;
      }
      List<ItemStack> out = new ArrayList<>();
      out.add(ShapeItems.fromData(data, state.getValue(ShapeBlock.GLOW)));
      return out;
   }

   /** the gadgets compare items by kind only, which would take any shape for any other */
   public static Boolean take(Player player, List<ItemStack> items, boolean simulate, GlobalPos bound, Direction side) {
      if (items.size() != 1 || !(items.get(0).getItem() instanceof ShapeItem)) {
         return null;
      }
      ItemStack want = items.get(0);
      if (bound != null) {
         if (Ae2Link.take(bound, player, want, simulate)) {
            return true;
         }
         ResourceHandler<ItemResource> handler = BuildingUtils.getHandlerFromBound(player, bound, side);
         if (handler != null && takeFrom(handler, want, simulate)) {
            return true;
         }
      }
      for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
         ItemStack slot = player.getInventory().getItem(i);
         ResourceHandler<ItemResource> bag = slot.isEmpty() ? null : slot.getCapability(Capabilities.Item.ITEM, ItemAccess.forPlayerSlot(player, i));
         if (bag != null) {
            if (takeFrom(bag, want, simulate)) {
               return true;
            }
         } else if (ShapeItems.sameShape(slot, want)) {
            if (!simulate) {
               slot.shrink(1);
            }
            return true;
         }
      }
      return false;
   }

   private static boolean takeFrom(ResourceHandler<ItemResource> handler, ItemStack want, boolean simulate) {
      for (int i = 0; i < handler.size(); i++) {
         ItemResource slot = handler.getResource(i);
         if (slot.isEmpty()) {
            continue;
         }
         ResourceHandler<ItemResource> bag = ItemAccess.forHandlerIndex(handler, i).getCapability(Capabilities.Item.ITEM);
         if (bag != null && bag != handler) {
            if (takeFrom(bag, want, simulate)) {
               return true;
            }
         } else if (ShapeItems.sameShape(slot.toStack(), want)) {
            try (Transaction tx = Transaction.openRoot()) {
               if (handler.extract(i, slot, 1, tx) == 1) {
                  if (!simulate) {
                     tx.commit();
                  }
                  return true;
               }
            }
         }
      }
      return false;
   }

   /**
    * Gives a shape back. The gadgets' own way puts it on top of the first stack of "the same item" in a bag, and what that
    * stack does not take (any other shape) is gone.
    */
   public static boolean give(Player player, ItemStack item, GlobalPos bound, Direction side) {
      if (!(item.getItem() instanceof ShapeItem)) {
         return false;
      }
      ItemStack rest = item.copy();
      if (bound != null) {
         Ae2Link.give(bound, player, rest);
         ResourceHandler<ItemResource> handler = rest.isEmpty() ? null : BuildingUtils.getHandlerFromBound(player, bound, side);
         if (handler != null) {
            rest.shrink(ResourceHandlerUtil.insertStacking(handler, ItemResource.of(rest), rest.getCount(), null));
         }
      }
      for (int i = 0; i < player.getInventory().getContainerSize() && !rest.isEmpty(); i++) {
         ItemStack slot = player.getInventory().getItem(i);
         ResourceHandler<ItemResource> bag = slot.isEmpty() ? null : slot.getCapability(Capabilities.Item.ITEM, ItemAccess.forPlayerSlot(player, i));
         ItemResource kind = ItemResource.of(rest);
         for (int j = 0; bag != null && j < bag.size() && !rest.isEmpty(); j++) {
            if (bag.getResource(j).equals(kind)) {
               try (Transaction tx = Transaction.openRoot()) {
                  rest.shrink(bag.insert(j, kind, rest.getCount(), tx));
                  tx.commit();
               }
            }
         }
      }
      if (!rest.isEmpty() && !player.addItem(rest)) {
         player.drop(rest, false);
      }
      return true;
   }

   /** how many of a shape the player carries, for the gadget's "not enough" overlay; null for other items */
   public static Integer count(Player player, ItemStack want) {
      if (!(want.getItem() instanceof ShapeItem)) {
         return null;
      }
      int n = 0;
      for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
         ItemStack slot = player.getInventory().getItem(i);
         ResourceHandler<ItemResource> bag = slot.isEmpty() ? null : slot.getCapability(Capabilities.Item.ITEM, ItemAccess.forPlayerSlot(player, i));
         if (bag != null) {
            for (int j = 0; j < bag.size(); j++) {
               n += ShapeItems.sameShape(bag.getResource(j).toStack(), want) ? bag.getAmountAsInt(j) : 0;
            }
         } else if (ShapeItems.sameShape(slot, want)) {
            n += slot.getCount();
         }
      }
      return n;
   }

   // ------------------------------------------------------------------ copies

   /** the copy gadget stored an area: its shapes' data goes next to it */
   public static void copied(ItemStack gadget, ServerLevel level) {
      UUID id = GadgetNBT.getUUID(gadget);
      BG2Data store = BG2Data.get(level.getServer().overworld());
      BlockPos start = GadgetNBT.getCopyStartPos(gadget);
      ArrayList<TagPos> tags = new ArrayList<>();
      List<StatePos> blocks = store.getCopyPasteList(id, false);
      if (blocks != null) {
         for (StatePos p : blocks) {
            if (isShape(p.state) && level.getBlockEntity(p.pos.offset(start)) instanceof ShapeBE be) {
               tags.add(new TagPos(write(be.data()), p.pos));
            }
         }
      }
      store(store, id, tags);
   }

   private static void store(BG2Data store, UUID id, ArrayList<TagPos> tags) {
      if (!tags.isEmpty()) {
         store.addToTEMap(id, tags);
      } else if (store.peekTEMap(id) != null) {
         store.getTEMap(id);
      }
   }

   /** a copy went from a gadget to a template or back (redprints take their block entity data along themselves) */
   public static void templateCopied(UUID from, UUID to, ServerLevel level) {
      BG2Data store = BG2Data.get(level.getServer().overworld());
      ArrayList<TagPos> tags = new ArrayList<>();
      if (store.peekTEMap(from) != null) {
         for (TagPos t : store.peekTEMap(from)) {
            if (isShapeTag(t.tag)) {
               tags.add(t);
            }
         }
      }
      store(store, to, tags);
   }

   private static List<TagPos> turning;

   public static void beginTurn(List<TagPos> tags) {
      turning = tags == null ? null : List.copyOf(tags);
   }

   /**
    * The copy is turned by a quarter: the gadget moves the blocks, the shapes have to turn as well. The gadget also moves
    * the block entity data, but within one map: what it moves onto a place it has not been to yet is overwritten or
    * moved twice, in any area more than one block deep. So all of it is done again here, from the list as it was.
    */
   public static void turned(List<TagPos> tags, boolean moved) {
      List<TagPos> before = turning;
      turning = null;
      if (!moved || tags == null || before == null) {
         return;
      }
      tags.clear();
      for (TagPos t : before) {
         // a new tag: templates made from the same copy still use the old one
         CompoundTag tag = t.tag;
         if (isShapeTag(tag)) {
            tag = tag.copy();
            tag.remove("offsetX");
            tag.remove("Disconnected");
            tag.merge(write(ShapeBE.readData(t.tag).clockwise()));
         }
         tags.add(new TagPos(tag, new BlockPos(-t.pos.getZ(), t.pos.getY(), t.pos.getX())));
      }
   }

   /** a copy is replaced: its old shapes go with it. One that was pasted as text brings its own. */
   public static void replaced(BG2Data store, UUID id, List<StatePos> blocks) {
      ArrayList<TagPos> tags = new ArrayList<>();
      for (StatePos p : blocks == null ? List.<StatePos>of() : blocks) {
         ShapeData data = isShape(p.state) ? ((ShapeCarrier) p).gtnharch$shape() : null;
         if (data != null) {
            tags.add(new TagPos(write(data), p.pos));
         }
      }
      store(store, id, tags);
   }

   /** a copy becomes text in the template manager, or goes to the server from there */
   public static void addShapes(List<StatePos> blocks, CompoundTag tag) {
      Map<BlockPos, ShapeData> shapes = new HashMap<>();
      for (StatePos p : blocks == null ? List.<StatePos>of() : blocks) {
         ShapeData data = isShape(p.state) ? ((ShapeCarrier) p).gtnharch$shape() : null;
         if (data != null) {
            shapes.put(p.pos, data);
         }
      }
      addShapes(tag, shapes);
   }

   // ------------------------------------------------------------------ sending a copy to the client, for the preview

   /** what a client accepts in one packet is 2 MiB; without the shapes only the preview is missing something */
   private static final int MOST = 1900000;

   public static void sendShapes(CompoundTag tag, List<TagPos> tags) {
      addShapes(tag, byPos(tags));
      if (tag.contains(KEY) && tag.sizeInBytes() > MOST) {
         tag.remove(KEY);
      }
   }

   /** adds the shapes of a copy to its tag: each different shape once, then which one goes where */
   private static void addShapes(CompoundTag tag, Map<BlockPos, ShapeData> shapes) {
      if (shapes.isEmpty() || tag.isEmpty()) {
         return;
      }
      Map<ShapeData, Integer> ids = new HashMap<>();
      ListTag palette = new ListTag();
      long[] at = new long[shapes.size()];
      int[] which = new int[shapes.size()];
      int n = 0;
      for (Map.Entry<BlockPos, ShapeData> e : shapes.entrySet()) {
         Integer id = ids.get(e.getValue());
         if (id == null) {
            id = palette.size();
            ids.put(e.getValue(), id);
            palette.add(write(e.getValue()));
         }
         at[n] = e.getKey().asLong();
         which[n++] = id;
      }
      CompoundTag out = new CompoundTag();
      out.put("palette", palette);
      out.putLongArray("at", at);
      out.putIntArray("which", which);
      tag.put(KEY, out);
   }

   public static void readShapes(CompoundTag tag, List<StatePos> blocks) {
      if (tag.getCompound(KEY).isEmpty()) {
         return;
      }
      CompoundTag in = tag.getCompoundOrEmpty(KEY);
      ListTag palette = in.getListOrEmpty("palette");
      long[] at = in.getLongArray("at").orElse(new long[0]);
      int[] which = in.getIntArray("which").orElse(new int[0]);
      ShapeData[] shapes = new ShapeData[palette.size()];
      for (int i = 0; i < shapes.length; i++) {
         shapes[i] = ShapeBE.readData(palette.getCompoundOrEmpty(i));
      }
      Map<BlockPos, ShapeData> byPos = new HashMap<>();
      for (int i = 0; i < Math.min(at.length, which.length); i++) {
         if (which[i] >= 0 && which[i] < shapes.length) {
            byPos.put(BlockPos.of(at[i]), shapes[which[i]]);
         }
      }
      for (StatePos p : blocks) {
         if (isShape(p.state)) {
            ((ShapeCarrier) p).gtnharch$shape(byPos.get(p.pos));
         }
      }
   }

   // ------------------------------------------------------------------ the undo list on disk

   public static void save(ShapeData data, CompoundTag tag) {
      if (data != null) {
         tag.put(KEY, write(data));
      }
   }

   public static ShapeData load(CompoundTag tag) {
      return tag.getCompound(KEY).map(ShapeBE::readData).orElse(null);
   }

   /** two shapes that look the same to a gadget may still be different ones */
   public static boolean sameShape(Level level, BlockPos a, BlockPos b) {
      return !(level.getBlockEntity(a) instanceof ShapeBE x) || !(level.getBlockEntity(b) instanceof ShapeBE y) || x.data().upright().equals(y.data().upright());
   }
}
