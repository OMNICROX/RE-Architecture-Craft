package gtnharch.devtest;

import fi.dy.masa.litematica.config.Configs;
import fi.dy.masa.litematica.data.DataManager;
import fi.dy.masa.litematica.materials.MaterialListEntry;
import fi.dy.masa.litematica.materials.MaterialListUtils;
import fi.dy.masa.litematica.schematic.LitematicaSchematic;
import fi.dy.masa.litematica.schematic.placement.SchematicPlacement;
import fi.dy.masa.litematica.selection.AreaSelection;
import fi.dy.masa.litematica.selection.Box;
import fi.dy.masa.litematica.util.EasyPlaceUtils;
import fi.dy.masa.litematica.util.PasteNbtBehavior;
import fi.dy.masa.litematica.util.WorldUtils;
import fi.dy.masa.litematica.world.SchematicWorldHandler;
import gtnharch.GtnhArch;
import gtnharch.ShapeBE;
import gtnharch.ShapeBlock;
import gtnharch.ShapeData;
import gtnharch.ShapeItem;
import gtnharch.ShapeItems;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;

/** Dev-only check (GTNH_ARCH_DEVTEST=litematic with -Plitematic): shapes in a schematic of Litematica or Forgematica. */
final class LitematicTest {
   private static final ShapeData[] SHAPES = {
      new ShapeData(91, 0, 1, 0, 0, Blocks.OAK_PLANKS.defaultBlockState(), null, ""),
      new ShapeData(0, 0, 2, 0, 0, Blocks.SMOOTH_STONE.defaultBlockState(), null, ""),
      new ShapeData(0, 0, 2, 0, 0, Blocks.SMOOTH_STONE.defaultBlockState(), Blocks.OAK_PLANKS.defaultBlockState(), ""),
      new ShapeData(90, 0, 0, 0, 0, Blocks.STAINED_GLASS.red().defaultBlockState(), null, ""),
      new ShapeData(90, 1, 3, 0, 0, Blocks.GLOWSTONE.defaultBlockState(), null, ""),
      new ShapeData(91, 0, 3, 0, 0, Blocks.GLOWSTONE.defaultBlockState(), null, ""),
      new ShapeData(202, 0, 0, 0, 0, Blocks.BRICKS.defaultBlockState(), null, "0,0,0,8,16,16,0,8,0,0,16,8,16,0"),
      new ShapeData(202, 0, 0, 0, 0, Blocks.STONE.defaultBlockState(), null, "12,0,0,16,16,16,0"),
      new ShapeData(1, 2, 1, 0, 0, Blocks.DIAMOND_BLOCK.defaultBlockState(), null, ""),
   };
   private static final int N = SHAPES.length;
   private static final BlockPos REAL = new BlockPos(60, -60, 8), GHOST = REAL.above(3), PASTE = new BlockPos(60, -60, 14), PASTE2 = PASTE.offset(14, 0, 8);
   private static int ticks = -1;
   private static int failed;
   private static LitematicaSchematic schematic;
   private static SchematicPlacement placed, pasting;
   private static int pasteAt = -1;

   private LitematicTest() {
   }

   static void tick() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player == null || mc.level == null || mc.getSingleplayerServer() == null) {
         if (ticks > 0) {
            throw new IllegalStateException("[litematic] left the world");
         }
         return;
      }
      ticks++;
      if (ticks == pasteAt) {
         DataManager.getSchematicPlacementManager().pastePlacementToWorld(pasting, false, mc);
      }
      ServerPlayer p = mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID());
      ServerLevel w = p.level();
      switch (ticks) {
         case 40 -> server(mc, () -> {
            mc.getSingleplayerServer().getPlayerList().op(p.nameAndId());
            for (BlockPos q : BlockPos.betweenClosed(55, -60, 0, 76, -50, 32)) {
               w.setBlock(q, Blocks.AIR.defaultBlockState(), 2);
            }
            for (int i = 0; i < N; i++) {
               w.setBlock(REAL.east(i), GtnhArch.SHAPE.get().defaultBlockState().setValue(ShapeBlock.GLOW, i == 5), 3);
               ((ShapeBE) w.getBlockEntity(REAL.east(i))).setData(SHAPES[i]);
            }
            // a block of the game with data of its own, to tell a fault of ours from one of the mod
            w.setBlock(REAL.east(N), Blocks.CAMPFIRE.defaultBlockState().setValue(net.minecraft.world.level.block.CampfireBlock.LIT, false), 3);
            ((net.minecraft.world.level.block.entity.CampfireBlockEntity) w.getBlockEntity(REAL.east(N))).getItems().set(0, new net.minecraft.world.item.ItemStack(Blocks.STONE));
            w.sendBlockUpdated(REAL.east(N), w.getBlockState(REAL.east(N)), w.getBlockState(REAL.east(N)), 3);
            w.setBlock(REAL.east(N + 1), Blocks.STAINED_GLASS.red().defaultBlockState(), 3);
            p.setGameMode(GameType.SURVIVAL);
            p.getInventory().clearContent();
            p.setInvulnerable(true);
            p.connection.teleport(65.5, -60, 2.5, 0F, -5F);
         });
         case 70 -> {
            AreaSelection area = new AreaSelection();
            area.setName("shapes");
            area.addSubRegionBox(new Box(REAL, REAL.east(N + 1), "shapes"), false);
            area.setExplicitOrigin(REAL);
            schematic = LitematicaSchematic.createFromWorld(mc.level, area, new LitematicaSchematic.SchematicSaveInfo(false, false), "test", s -> System.out.println("[litematic] " + s));
            placed = place(GHOST);
            mc.gui.hud.toggle();
         }
         case 130 -> shot(mc, "litematic_1_ghost");
         case 131 -> server(mc, () -> p.connection.teleport(62.0, -58.6, 5.0, 0F, 0F));
         case 150 -> shot(mc, "litematic_2_near");
         case 151 -> {
            list("schematic", MaterialListUtils.createMaterialListFor(schematic));
            placed.getMaterialList().reCreateMaterialList();
            server(mc, () -> {
               // the wrong shape with the very same block state where the first one belongs
               set(w, GHOST, SHAPES[8]);
            });
         }
         case 190 -> list("placement", placed.getMaterialList().getMaterialsAll());
         case 191 -> {
            placed.getMaterialList().reCreateMaterialList();
            stand(mc, p, 1);
         }
         case 230 -> {
            MaterialListEntry e = find(placed.getMaterialList().getMaterialsAll(), SHAPES[0]);
            check(e != null && e.getCountMissing() == 1 && e.getCountMismatched() == 1, "another shape in its place: missing and wrong");
            server(mc, () -> {
               w.setBlock(GHOST, Blocks.AIR.defaultBlockState(), 3);
               p.getInventory().clearContent();
               give(p, 0, SHAPES[0], false);
            });
         }
         // ---- easy place with the wrong shape in hand, then with everything in the bag
         case 250 -> {
            Configs.Generic.EASY_PLACE_MODE.setBooleanValue(true);
            WorldUtils.handleEasyPlace(mc);
         }
         case 260 -> {
            check(w.getBlockState(GHOST.east(1)).isAir(), "easy place puts no stairs where a roof belongs: " + at(w, GHOST.east(1)));
            server(mc, () -> {
               p.getInventory().clearContent();
               for (int i = 0; i < N; i++) {
                  give(p, 9 + (i * 4) % 11, SHAPES[i], i == 5);
               }
            });
         }
         case 600 -> {
            shot(mc, "litematic_3_built");
            Configs.Generic.EASY_PLACE_MODE.setBooleanValue(false);
            check(p.getInventory().getNonEquipmentItems().stream().noneMatch(s -> s.getItem() instanceof ShapeItem), "paid one of each");
            server(mc, () -> {
               for (int i = 0; i < N; i++) {
                  w.setBlock(GHOST.east(i), Blocks.AIR.defaultBlockState(), 3);
               }
               p.setGameMode(GameType.CREATIVE);
               p.getInventory().clearContent();
               p.getInventory().setSelectedSlot(0);
            });
            mc.player.getInventory().setSelectedSlot(0);
         }
         // ---- pasting with commands, as on a server
         case 800 -> {
            paste(mc, p, PASTE, PasteNbtBehavior.PLACE_CLONE, Rotation.NONE, Mirror.NONE);
         }
         // The mod sends its clone command right behind the click that puts down the original, and the game may run the command
         // first: then it clones air, for the campfire as well. Pasting again brings some of what is missing, rarely all of it;
         // a check of "pasted (clone)" that finds air is this and not a shape that came out wrong.
         case 880, 900, 920 -> {
            int shapes = 0;
            for (int i = 0; i < N; i++) {
               shapes += w.getBlockState(PASTE.east(i)).isAir() ? 1 : 0;
            }
            boolean fire = w.getBlockState(PASTE.east(N)).isAir();
            if (shapes > 0 || fire) {
               System.out.println("[litematic] clones that came too early: " + shapes + " shapes, campfire " + fire);
               DataManager.getSchematicPlacementManager().pastePlacementToWorld(pasting, false, mc);
            }
         }
         case 1000 -> {
            same(w, PASTE, Rotation.NONE, Mirror.NONE, "pasted (clone)");
            DataManager.getSchematicPlacementManager().removeSchematicPlacement(pasting);
            paste(mc, p, PASTE2, PasteNbtBehavior.PLACE_MODIFY, Rotation.CLOCKWISE_90, Mirror.FRONT_BACK);
         }
         case 1040 -> {
            same(SchematicWorldHandler.getSchematicWorld(), PASTE2, Rotation.CLOCKWISE_90, Mirror.FRONT_BACK, "preview, mirrored and turned");
            shot(mc, "litematic_5_turned_preview");
         }
         case 1400 -> {
            same(w, PASTE2, Rotation.CLOCKWISE_90, Mirror.FRONT_BACK, "pasted (data modify, mirrored and turned)");
            shot(mc, "litematic_4_pasted");
         }
         case 1405 -> {
            System.out.println("[litematic] " + (failed == 0 ? "ALL OK" : failed + " FAILED"));
            mc.stop();
         }
         default -> {
            int i = (ticks - 280) / 30, t = (ticks - 280) % 30;
            if (ticks >= 280 && i < N) {
               if (t == 0) {
                  stand(mc, p, i);
               } else if (t == 14) {
                  look(mc, i);
                  if (i % 2 == 0) {
                     WorldUtils.handleEasyPlace(mc);
                  } else {
                     // the mod's newer easy place, off in its settings
                     EasyPlaceUtils.handleEasyPlaceWithMessage();
                  }
               } else if (t == 28) {
                  check(looks(w, GHOST.east(i), SHAPES[i], i == 5) || i == N - 1 && at(w, GHOST.east(i)).contains("diamond"), "easy place " + i + ": " + at(w, GHOST.east(i)));
               }
            }
            int j = (ticks - 610) / 20, u = (ticks - 610) % 20;
            if (ticks >= 610 && j < N) {
               if (u == 0) {
                  stand(mc, p, j);
               } else if (u == 12) {
                  look(mc, j);
                  WorldUtils.doSchematicWorldPickBlock(true, mc);
               } else if (u == 16) {
                  check(ShapeItems.sameShape(p.getMainHandItem(), ShapeItems.fromData(SHAPES[j], false)), "picked " + j + ": " + p.getMainHandItem().getHoverName().getString());
               }
            }
         }
      }
   }

   private static void server(Minecraft mc, Runnable r) {
      mc.getSingleplayerServer().execute(r);
   }

   private static SchematicPlacement place(BlockPos origin) {
      SchematicPlacement s = SchematicPlacement.createFor(schematic, origin, "shapes", true, true);
      DataManager.getSchematicPlacementManager().addSchematicPlacement(s, false);
      return s;
   }

   private static void paste(Minecraft mc, ServerPlayer p, BlockPos to, PasteNbtBehavior how, Rotation rotation, Mirror mirror) {
      Configs.Generic.PASTE_USING_COMMANDS_IN_SP.setBooleanValue(true);
      Configs.Generic.PASTE_NBT_BEHAVIOR.setOptionListValue(how);
      SchematicPlacement s = place(to);
      s.setRotation(rotation, null);
      s.setMirror(mirror, null);
      server(mc, () -> p.connection.teleport(to.getX() - 6.5, -60, to.getZ() - 3.5, -90F, 20F));
      pasting = s;
      pasteAt = ticks + 50;
   }

   private static void list(String what, List<MaterialListEntry> list) {
      for (int i = 0; i < N; i++) {
         MaterialListEntry e = find(list, SHAPES[i]);
         check(e != null && e.getCountTotal() == 1 && e.getCountMissing() == 1, what + " list has " + i + ": " + (e == null ? "no" : e.getStack().getHoverName().getString()));
      }
      check(list.size() == N + 2, what + " list has nothing else: " + list.size());
   }

   private static MaterialListEntry find(List<MaterialListEntry> list, ShapeData d) {
      for (MaterialListEntry e : list) {
         if (e.getStack().getItem() instanceof ShapeItem && ShapeItems.sameShape(e.getStack(), ShapeItems.fromData(d, false))) {
            return e;
         }
      }
      return null;
   }

   private static void set(ServerLevel w, BlockPos pos, ShapeData d) {
      w.setBlock(pos, GtnhArch.SHAPE.get().defaultBlockState(), 3);
      ((ShapeBE) w.getBlockEntity(pos)).setData(d);
   }

   private static void give(ServerPlayer p, int slot, ShapeData d, boolean glow) {
      p.getInventory().setItem(slot, ShapeItems.fromData(d, glow));
   }

   private static void stand(Minecraft mc, ServerPlayer p, int i) {
      server(mc, () -> p.connection.teleport(GHOST.getX() + i + 0.5, -60, GHOST.getZ() - 3.0, 0F, -20F));
   }

   private static void look(Minecraft mc, int i) {
      Vec3 c = ShapeBlock.shapeFor(SHAPES[i]).toAabbs().get(0).getCenter();
      mc.player.lookAt(EntityAnchorArgument.Anchor.EYES, c.add(GHOST.getX() + i, GHOST.getY(), GHOST.getZ()));
   }

   private static void same(Level w, BlockPos origin, Rotation rotation, Mirror mirror, String what) {
      for (int i = 0; i < N; i++) {
         BlockPos at = origin.offset(StructureTemplate.transform(new BlockPos(i, 0, 0), mirror, rotation, BlockPos.ZERO));
         CompoundTag saved = new CompoundTag();
         ShapeBE.writeData(SHAPES[i], saved);
         ShapeData want = ShapeBE.readData(saved, GtnhArch.SHAPE.get().defaultBlockState().mirror(mirror).rotate(rotation));
         check(is(w, at, want, i == 5), what + " " + i + ": " + at(w, at));
      }
   }

   /** block entities of the server can only be read on its thread */
   private static <T> T ask(java.util.function.Supplier<T> what) {
      return Minecraft.getInstance().getSingleplayerServer().submit(what).join();
   }

   private static boolean is(Level w, BlockPos pos, ShapeData d, boolean glow) {
      return ask(() -> w.getBlockEntity(pos) instanceof ShapeBE be && be.data().equals(d) && w.getBlockState(pos).getValue(ShapeBlock.GLOW) == glow);
   }

   /** like it, if not turned the very same way (a slab looks the same four ways) */
   private static boolean looks(Level w, BlockPos pos, ShapeData d, boolean glow) {
      return ask(() -> w.getBlockEntity(pos) instanceof ShapeBE be && be.data().upright().equals(d.upright()) && w.getBlockState(pos).getValue(ShapeBlock.GLOW) == glow
         && !Shapes.joinIsNotEmpty(ShapeBlock.shapeFor(be.data()), ShapeBlock.shapeFor(d), BooleanOp.NOT_SAME));
   }

   private static String at(Level w, BlockPos pos) {
      return ask(() -> w.getBlockEntity(pos) instanceof ShapeBE be ? be.data() + " glow " + w.getBlockState(pos).getValue(ShapeBlock.GLOW) : w.getBlockState(pos).toString());
   }

   private static void check(boolean ok, String what) {
      System.out.println("[litematic] " + (ok ? "ok   " : "FAIL ") + what);
      if (!ok) {
         failed++;
      }
   }

   private static void shot(Minecraft mc, String name) {
      Screenshot.grab(mc.gameDirectory, name + ".png", mc.gameRenderer.mainRenderTarget(), 1, msg -> System.out.println("[litematic] " + msg.getString()));
   }
}
