package gtnharch.devtest;

import com.direwolf20.buildinggadgets2.common.items.BaseGadget;
import com.direwolf20.buildinggadgets2.common.worlddata.BG2Data;
import com.direwolf20.buildinggadgets2.setup.Registration;
import com.direwolf20.buildinggadgets2.util.GadgetNBT;
import com.direwolf20.buildinggadgets2.util.context.ItemActionContext;
import com.direwolf20.buildinggadgets2.util.datatypes.StatePos;
import com.direwolf20.buildinggadgets2.util.modes.Paste;
import com.direwolf20.buildinggadgets2.util.modes.VerticalColumn;
import gtnharch.GtnhArch;
import gtnharch.ShapeBE;
import gtnharch.ShapeData;
import gtnharch.ShapeItem;
import gtnharch.ShapeItems;
import java.lang.reflect.Method;
import java.util.ArrayList;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;

/** Dev-only check (GTNH_ARCH_DEVTEST=bg2 with -Pbg2): every gadget of Building Gadgets 2 on shapes, in survival. */
final class Bg2Test {
   private static final ShapeData STAIRS = new ShapeData(91, 0, 1, 0, 0, Blocks.OAK_PLANKS.defaultBlockState(), null, "");
   private static final ShapeData SLOPE = new ShapeData(0, 1, 2, 0, 0, Blocks.SMOOTH_STONE.defaultBlockState(), null, "");
   private static final ShapeData GLASS = new ShapeData(90, 0, 0, 0, 0, Blocks.RED_STAINED_GLASS.defaultBlockState(), null, "");
   private static final BlockPos A = new BlockPos(40, -60, 3), B = new BlockPos(42, -60, 3), C = new BlockPos(44, -60, 3), P = new BlockPos(40, -60, 8);
   private static final Block[] COLORS = {Blocks.WHITE_WOOL, Blocks.RED_WOOL, Blocks.BLUE_WOOL, Blocks.LIME_WOOL, Blocks.BLACK_WOOL, Blocks.PINK_WOOL,
      Blocks.CYAN_WOOL, Blocks.GRAY_WOOL, Blocks.BROWN_WOOL};
   private static int ticks = -1;
   private static int lastTick;
   private static int failed;
   private static ItemStack build, exchange, copy, destroy;

   private Bg2Test() {
   }

   static void tick() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player == null || mc.level == null || mc.getSingleplayerServer() == null) {
         return;
      }
      // in step with the server, which may lag behind
      if (mc.getSingleplayerServer().getTickCount() == lastTick) {
         return;
      }
      lastTick = mc.getSingleplayerServer().getTickCount();
      ticks++;
      ServerPlayer p = mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID());
      ServerLevel w = p.level();
      Runnable step = switch (ticks) {
         case 40 -> () -> {
            for (BlockPos q : BlockPos.betweenClosed(30, -60, -2, 55, -52, 16)) {
               w.setBlock(q, Blocks.AIR.defaultBlockState(), 3);
            }
            p.setGameMode(GameType.SURVIVAL);
            p.getInventory().clearContent();
            p.setInvulnerable(true);
            p.connection.teleport(42.5, -60, -0.5, 0F, 20F);
            set(w, A, STAIRS);
            set(w, B, SLOPE);
            set(w, C, GLASS);
         };
         // ---- building: three stairs on top of the first, two in the bag
         case 60 -> () -> {
            build = gadget(p, Registration.Building_Gadget.get());
            GadgetNBT.setMode(build, new VerticalColumn(false));
            GadgetNBT.setToolRange(build, 3);
            give(p, SLOPE, 5);
            give(p, STAIRS, 2);
            act(p, build, A, true);
            act(p, build, A, false);
         };
         case 100 -> () -> {
            check(is(w, A.above(1), STAIRS) && is(w, A.above(2), STAIRS), "built stairs are the picked ones: " + at(w, A.above(1)));
            check(w.getBlockState(A.above(3)).isAir(), "no third one, there were only two items");
            check(count(p, STAIRS) == 0 && count(p, SLOPE) == 5, "took 2 stairs and no slope: " + count(p, STAIRS) + ", " + count(p, SLOPE));
            ((BaseGadget) build.getItem()).undo(w, p, build);
         };
         case 140 -> () -> {
            check(w.getBlockState(A.above(1)).isAir() && w.getBlockState(A.above(2)).isAir(), "undo took them away");
            check(count(p, STAIRS) == 2, "undo gave 2 stairs back: " + count(p, STAIRS));
            // ---- exchanging stone for slopes
            p.getInventory().clearContent();
            for (int i = 0; i < 3; i++) {
               w.setBlock(P.above(i), Blocks.BRICKS.defaultBlockState(), 3);
            }
            exchange = gadget(p, Registration.Exchanging_Gadget.get());
            GadgetNBT.setMode(exchange, new VerticalColumn(true));
            GadgetNBT.setToolRange(exchange, 3);
            if (!GadgetNBT.getSetting(exchange, GadgetNBT.ToggleableSettings.AFFECT_TILES.getName())) {
               GadgetNBT.toggleSetting(exchange, GadgetNBT.ToggleableSettings.AFFECT_TILES.getName());
            }
            give(p, SLOPE, 4);
            give(p, GLASS, 4);
            look(p, P.above(1));
            act(p, exchange, B, true);
            act(p, exchange, P.above(1), false);
         };
         case 210 -> () -> {
            check(is(w, P, SLOPE) && is(w, P.above(1), SLOPE) && is(w, P.above(2), SLOPE), "bricks became slopes: " + at(w, P.above(1)));
            check(count(p, SLOPE) == 1 && items(p, Blocks.BRICKS) == 3, "paid 3 slopes for 3 bricks: " + count(p, SLOPE) + ", " + items(p, Blocks.BRICKS));
            // ---- one shape for another: the block state stays the same
            act(p, exchange, C, true);
            look(p, P.above(1));
            act(p, exchange, P.above(1), false);
         };
         case 280 -> () -> {
            check(is(w, P, GLASS) && is(w, P.above(1), GLASS) && is(w, P.above(2), GLASS), "slopes became glass slabs: " + at(w, P.above(1)));
            check(count(p, SLOPE) == 4 && count(p, GLASS) == 1, "paid 3 slabs, got 3 slopes: " + count(p, GLASS) + ", " + count(p, SLOPE));
            ((BaseGadget) exchange.getItem()).undo(w, p, exchange);
         };
         case 350 -> () -> {
            check(is(w, P, SLOPE) && is(w, P.above(1), SLOPE) && is(w, P.above(2), SLOPE), "undo brought the slopes back: " + at(w, P.above(1)));
            check(count(p, SLOPE) == 1 && count(p, GLASS) == 4, "undo swapped the items back: " + count(p, SLOPE) + ", " + count(p, GLASS));
            // ---- destroying
            destroy = gadget(p, Registration.Destruction_Gadget.get());
            if (!GadgetNBT.getSetting(destroy, GadgetNBT.ToggleableSettings.AFFECT_TILES.getName())) {
               GadgetNBT.toggleSetting(destroy, GadgetNBT.ToggleableSettings.AFFECT_TILES.getName());
            }
            GadgetNBT.setToolValue(destroy, 1, GadgetNBT.IntSettings.DEPTH.getName());
            look(p, P.above(1));
            act(p, destroy, P.above(1), false);
         };
         case 400 -> () -> {
            check(w.getBlockState(P.above(1)).isAir(), "destroyed: " + w.getBlockState(P.above(1)));
            // through the saved form of the undo list, as after a restart
            BG2Data data = BG2Data.get(w.getServer().overworld());
            ArrayList<StatePos> list = new ArrayList<>();
            for (StatePos s : data.peekUndoList(GadgetNBT.peekUndoList(destroy))) {
               list.add(new StatePos(s.getTag()));
            }
            data.addToUndoList(GadgetNBT.peekUndoList(destroy), list, w);
            ((BaseGadget) destroy.getItem()).undo(w, p, destroy);
         };
         case 450 -> () -> {
            check(is(w, P.above(1), SLOPE), "undo brought the slope back: " + at(w, P.above(1)));
            // ---- copy, turn, paste
            p.getInventory().clearContent();
            copy = gadget(p, Registration.CopyPaste_Gadget.get());
            give(p, STAIRS, 1);
            give(p, SLOPE, 1);
            give(p, GLASS, 1);
            act(p, copy, A, false);
            act(p, copy, C, true);
         };
         case 460 -> () -> {
            ArrayList<StatePos> blocks = BG2Data.get(w.getServer().overworld()).getCopyPasteList(GadgetNBT.getUUID(copy), false);
            var tags = BG2Data.get(w.getServer().overworld()).peekTEMap(GadgetNBT.getUUID(copy));
            check(tags != null && tags.size() == 3, "copied 3 shapes: " + (tags == null ? null : tags.size()));
            BG2Data.get(w.getServer().overworld()).addToCopyPaste(GadgetNBT.getUUID(copy), StatePos.rotate90Degrees(blocks, tags));
            BG2Data.get(w.getServer().overworld()).addToTEMap(GadgetNBT.getUUID(copy), tags);
            GadgetNBT.setCopyUUID(copy);
            GadgetNBT.setMode(copy, new Paste());
            p.connection.teleport(49.5, -60, 3.5, 0F, 35F);
            act(p, copy, new BlockPos(50, -61, 6), false);
         };
         case 510 -> () -> {
            // east becomes south
            BlockPos at = new BlockPos(50, -60, 6);
            check(is(w, at, STAIRS.clockwise()), "pasted stairs, turned: " + at(w, at));
            check(is(w, at.south(2), SLOPE.clockwise()), "pasted slope, turned: " + at(w, at.south(2)));
            check(is(w, at.south(4), GLASS.clockwise()), "pasted glass slab: " + at(w, at.south(4)));
            check(count(p, STAIRS) + count(p, SLOPE) + count(p, GLASS) == 0, "paid one of each");
            p.setGameMode(GameType.CREATIVE);
            p.connection.teleport(49.5, -59, 7.5, 90F, 40F);
         };
         case 590 -> () -> {
            p.setItemInHand(InteractionHand.MAIN_HAND, build);
            act(p, build, C, true);
            p.connection.teleport(42.5, -60, -0.5, 0F, 35F);
         };
         // ---- an area three deep, turned: every shape has to end up with its own block
         case 640 -> () -> {
            p.setGameMode(GameType.SURVIVAL);
            p.getInventory().clearContent();
            BlockPos o = new BlockPos(30, -60, 3);
            for (int i = 0; i < 9; i++) {
               set(w, o.offset(i % 3, 0, i / 3), new ShapeData(90 + i % 4, 0, i % 4, 0, 1 << i % 6, COLORS[i].defaultBlockState(), null, ""));
            }
            copy = gadget(p, Registration.CopyPaste_Gadget.get());
            act(p, copy, o, false);
            act(p, copy, o.offset(2, 0, 2), true);
            BG2Data store = BG2Data.get(w.getServer().overworld());
            java.util.UUID id = GadgetNBT.getUUID(copy);
            for (int turns = 1; turns <= 4; turns++) {
               var tags = store.peekTEMap(id);
               ArrayList<StatePos> turned = StatePos.rotate90Degrees(store.getCopyPasteList(id, false), tags);
               store.addToCopyPaste(id, turned);
               store.addToTEMap(id, tags);
               int right = 0;
               for (int i = 0; i < 9; i++) {
                  BlockPos at = new BlockPos(i % 3, 0, i / 3);
                  ShapeData want = at(w, o.offset(at));
                  for (int t = 0; t < turns; t++) {
                     at = new BlockPos(-at.getZ(), 0, at.getX());
                     want = want.clockwise();
                  }
                  for (var tag : store.peekTEMap(id)) {
                     right += tag.pos.equals(at) && want.equals(ShapeBE.readData(tag.tag)) ? 1 : 0;
                  }
               }
               check(right == 9 && store.peekTEMap(id).size() == 9, "3 x 3 turned " + turns + "x: " + right + " of 9 right");
            }
            // ---- the same copy as text and back
            try {
               ArrayList<StatePos> carrying = BG2Data.statePosListFromNBTMapArray(store.getCopyPasteListAsNBTMap(id, false));
               String text = BG2Data.statePosListToNBTMapArray(carrying).toString();
               java.util.UUID other = java.util.UUID.randomUUID();
               store.addToCopyPaste(other, BG2Data.statePosListFromNBTMapArray(net.minecraft.nbt.TagParser.parseCompoundFully(text)));
               check(store.peekTEMap(other) != null && store.peekTEMap(other).size() == 9, "copied as text: 9 shapes");
               store.addToCopyPaste(other, new ArrayList<>(java.util.List.of(new StatePos(Blocks.STONE.defaultBlockState(), BlockPos.ZERO))));
               check(store.peekTEMap(other) == null, "a new copy has none of the old shapes");
            } catch (Exception e) {
               check(false, "text " + e);
            }
            // ---- giving back with a box of other shapes in the bag
            p.getInventory().clearContent();
            ItemStack box = new ItemStack(Blocks.SHULKER_BOX);
            box.set(net.minecraft.core.component.DataComponents.CONTAINER,
               net.minecraft.world.item.component.ItemContainerContents.fromItems(java.util.List.of(ShapeItems.fromData(STAIRS, false))));
            p.getInventory().add(box);
            com.direwolf20.buildinggadgets2.util.BuildingUtils.giveItemToPlayer(p, ShapeItems.fromData(SLOPE, false), null, null);
            check(count(p, SLOPE) == 1, "slope given back next to a box of stairs: " + count(p, SLOPE));
            // ---- a click that fails must not spoil the next one; and a waterlogged shape is no bucket of water
            p.getInventory().clearContent();
            ItemStack empty = gadget(p, Registration.CopyPaste_Gadget.get());
            GadgetNBT.setMode(empty, new Paste());
            try {
               act(p, empty, A, false);
            } catch (RuntimeException e) {
               System.out.println("[bg2] (expected) " + e.getCause());
            }
            w.setBlock(P.above(1), GtnhArch.SHAPE.get().defaultBlockState().setValue(gtnharch.ShapeBlock.WATERLOGGED, true), 3);
            ((ShapeBE) w.getBlockEntity(P.above(1))).setData(STAIRS);
            GadgetNBT.setToolRange(exchange, 1);
            give(p, GLASS, 1);
            p.connection.teleport(42.5, -60, -0.5, 0F, 20F);
            look(p, P.above(1));
            act(p, exchange, C, true);
            act(p, exchange, P.above(1), false);
         };
         case 710 -> () -> {
            check(is(w, P.above(1), GLASS), "waterlogged stairs became glass: " + at(w, P.above(1)));
            check(count(p, STAIRS) == 1 && count(p, GLASS) == 0, "got the stairs back, paid the slab: " + count(p, STAIRS) + ", " + count(p, GLASS));
            ((BaseGadget) exchange.getItem()).undo(w, p, exchange);
         };
         case 780 -> () -> {
            check(is(w, P.above(1), STAIRS) && w.getBlockState(P.above(1)).getValue(gtnharch.ShapeBlock.WATERLOGGED), "undo: stairs in water again");
            check(count(p, STAIRS) == 0 && count(p, GLASS) == 1, "undo swapped the items back");
         };
         default -> null;
      };
      if (step != null) {
         mc.getSingleplayerServer().execute(() -> {
            try {
               step.run();
            } catch (Throwable t) {
               t.printStackTrace();
               check(false, "step " + t);
            }
         });
      }
      switch (ticks) {
         case 500 -> shot(mc, "bg2_1_pasted");
         case 575 -> shot(mc, "bg2_2_copy_preview");
         case 625 -> shot(mc, "bg2_3_build_preview");
         case 800 -> {
            System.out.println("[bg2] " + (failed == 0 ? "ALL OK" : failed + " FAILED"));
            mc.stop();
         }
         default -> {
         }
      }
   }

   private static void check(boolean ok, String what) {
      System.out.println("[bg2] " + (ok ? "ok   " : "FAIL ") + what);
      failed += ok ? 0 : 1;
   }

   private static void set(ServerLevel w, BlockPos pos, ShapeData data) {
      w.setBlock(pos, GtnhArch.SHAPE.get().defaultBlockState(), 3);
      ((ShapeBE) w.getBlockEntity(pos)).setData(data);
   }

   private static ShapeData at(ServerLevel w, BlockPos pos) {
      return w.getBlockEntity(pos) instanceof ShapeBE be ? be.data() : null;
   }

   private static boolean is(ServerLevel w, BlockPos pos, ShapeData data) {
      return data.equals(at(w, pos));
   }

   private static void give(ServerPlayer p, ShapeData data, int n) {
      ItemStack s = ShapeItems.fromData(data, false);
      s.setCount(n);
      p.getInventory().add(s);
   }

   private static int count(ServerPlayer p, ShapeData data) {
      int n = 0;
      for (ItemStack s : p.getInventory().getNonEquipmentItems()) {
         if (s.getItem() instanceof ShapeItem && data.upright().equals(ShapeItems.dataOf(s))) {
            n += s.getCount();
         }
      }
      return n;
   }

   private static int items(ServerPlayer p, Block b) {
      return p.getInventory().getNonEquipmentItems().stream().filter(s -> s.is(b.asItem())).mapToInt(ItemStack::getCount).sum();
   }

   private static ItemStack gadget(ServerPlayer p, net.minecraft.world.item.Item item) {
      ItemStack s = new ItemStack(item);
      p.setItemInHand(InteractionHand.MAIN_HAND, s);
      var energy = s.getCapability(Capabilities.Energy.ITEM, net.neoforged.neoforge.transfer.access.ItemAccess.forPlayerInteraction(p, InteractionHand.MAIN_HAND));
      for (int i = 0; i < 100; i++) {
         try (var tx = net.neoforged.neoforge.transfer.transaction.Transaction.openRoot()) {
            energy.insert(1000000, tx);
            tx.commit();
         }
      }
      return p.getItemInHand(InteractionHand.MAIN_HAND);
   }

   private static void look(ServerPlayer p, BlockPos at) {
      p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(at));
      p.setOldPosAndRot();
   }

   /** what the gadget does on a click on the top of a block */
   private static void act(ServerPlayer p, ItemStack gadget, BlockPos at, boolean sneak) {
      p.setItemInHand(InteractionHand.MAIN_HAND, gadget);
      boolean side = gadget == exchange || gadget == destroy;
      BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(at), side ? Direction.NORTH : Direction.UP, at, false);
      try {
         Method m = null;
         for (Class<?> c = gadget.getItem().getClass(); m == null; c = c.getSuperclass()) {
            for (Method x : c.getDeclaredMethods()) {
               if (x.getName().equals(sneak ? "onShiftAction" : "onAction")) {
                  m = x;
               }
            }
         }
         m.setAccessible(true);
         m.invoke(gadget.getItem(), new ItemActionContext(at, hit, p, p.level(), InteractionHand.MAIN_HAND, gadget));
      } catch (ReflectiveOperationException e) {
         throw new RuntimeException(e.getCause() == null ? e : e.getCause());
      }
   }

   private static void shot(Minecraft mc, String name) {
      Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(), 1, msg -> System.out.println("[bg2] " + msg.getString()));
   }
}
