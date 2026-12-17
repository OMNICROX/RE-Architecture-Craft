package gtnharch.devtest;

import gtnharch.GtnhArch;
import gtnharch.ShapeBE;
import gtnharch.ShapeBlock;
import gtnharch.ShapeData;
import gtnharch.ShapeItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Dev-only regression check (GTNH_ARCH_DEVTEST=scene): the recipes, drops and tool tags are loaded, shapes are lit like
 * the full blocks next to them, and a shape looks right on the client in the very tick it is placed.
 */
public final class SceneTest {
   private static ShapeData onClient;
   private static final BlockPos PIECES = new BlockPos(23, -60, 3);
   private static int ticks = -1;
   private static int lastTick;
   private static int failed;

   private SceneTest() {
   }

   public static void tick() {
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
      MinecraftServer server = mc.getSingleplayerServer();
      ServerPlayer sp = server.getPlayerList().getPlayer(mc.player.getUUID());
      switch (ticks) {
         case 39 -> {
            // slimes push the player around
            server.execute(() -> server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "difficulty peaceful"));
            // what drops can only be seen once the place is loaded
            java.util.concurrent.CompletableFuture<Boolean> seen = server.submit(() -> {
               net.minecraft.world.entity.item.ItemEntity e = new net.minecraft.world.entity.item.ItemEntity(server.overworld(), 24.5, -59.5, 8.5, new net.minecraft.world.item.ItemStack(Blocks.STONE));
               server.overworld().addFreshEntity(e);
               boolean here = server.overworld().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, e.getBoundingBox()).contains(e);
               e.discard();
               return here;
            });
            if (!seen.join()) {
               ticks = 20;
            }
         }
         case 40 -> server.execute(() -> {
            sp.setGameMode(GameType.CREATIVE);
            data(server);
            logic(sp);
            mining(sp);
            turning(sp.serverLevel());
            build(sp.serverLevel());
            sp.connection.teleport(0.5, -59, -1.5, 0F, 12F);
            sp.setItemInHand(InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY);
         });
         case 45 -> mc.options.hideGui = true;
         case 120 -> {
            boolean lit = gtnharch.client.ShapeModels.key(mc.level, new BlockPos(-2, -60, 3), null).dark(), off = gtnharch.client.ShapeModels.key(mc.level, new BlockPos(-4, -60, 3), null).dark(),
               stone = gtnharch.client.ShapeModels.key(mc.level, new BlockPos(2, -60, 3), null).dark();
            check(!lit && off && !stone, "glowstone shape is dark with its glow off: " + lit + " " + off + " " + stone);
            tangents(mc);
            shot(mc, "scene_1_front");
         }
         case 125 -> server.execute(() -> sp.connection.teleport(-4.0, -56.5, -0.5, -35F, 45F));
         case 160 -> shot(mc, "scene_2_above");
         case 161 -> server.execute(() -> {
            sp.connection.teleport(-14.5, -59, 0.0, 0F, 30F);
            sp.setItemInHand(InteractionHand.MAIN_HAND, ShapeItems.shape(90, Blocks.OAK_LEAVES.defaultBlockState(), 1, false));
         });
         case 190 -> shot(mc, "scene_5_side");
         case 195 -> server.execute(() -> {
            sp.connection.teleport(20.5, -60, 0.5, 0F, 50F);
            sp.setItemInHand(InteractionHand.MAIN_HAND, ShapeItems.shape(91, Blocks.OAK_PLANKS.defaultBlockState(), 8, false));
         });
         case 230 -> shot(mc, "scene_3_preview");
         case 235 -> place(mc);
         case 255 -> server.execute(() -> placed(server.overworld()));
         case 260 -> shot(mc, "scene_4_placed");
         case 265 -> server.execute(() -> {
            shape(sp.serverLevel(), PIECES.getX(), PIECES.getY(), PIECES.getZ(), 202, 0, 0, Blocks.OAK_PLANKS.defaultBlockState(), false);
            ShapeBE be = (ShapeBE) sp.serverLevel().getBlockEntity(PIECES);
            be.setData(new ShapeData(202, 0, 0, 0, 0, Blocks.OAK_PLANKS.defaultBlockState(), null, "0,0,0,8,16,16,0,8,0,0,16,16,16,0"));
            sp.connection.teleport(23.25, -60, 0.5, 0F, 24F);
            sp.setItemInHand(InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY);
         });
         case 295 -> {
            System.out.println("[scene] standing at " + mc.player.position() + " looking " + mc.player.getYRot() + " " + mc.player.getXRot());
            mc.gameMode.startDestroyBlock(PIECES, Direction.NORTH);
            pieces(mc.level, "one piece broken off, on the client at once");
            mc.gameMode.stopDestroyBlock();
         }
         case 305 -> {
            pieces(mc.level, "one piece broken off, on the client after the server's answer");
            server.execute(() -> pieces(server.overworld(), "one piece broken off, on the server"));
         }
         case 320 -> {
            System.out.println("[scene] " + (failed == 0 ? "ALL OK" : failed + " FAILED"));
            mc.stop();
         }
         default -> {
         }
      }
   }

   private static void check(boolean ok, String what) {
      System.out.println("[scene] " + (ok ? "ok   " : "FAIL ") + what);
      if (!ok) {
         failed++;
      }
   }

   /** shaders (Oculus on Embeddium) need an area in the first triangle of every face, whichever way the shape is turned */
   private static void tangents(Minecraft mc) {
      BlockPos p = new BlockPos(0, -56, 0);
      BlockState state = GtnhArch.SHAPE.get().defaultBlockState();
      int[] count = new int[3];
      float[] v = new float[12];
      com.mojang.blaze3d.vertex.VertexConsumer out = new com.mojang.blaze3d.vertex.VertexConsumer() {
         @Override
         public com.mojang.blaze3d.vertex.VertexConsumer vertex(double x, double y, double z) {
            v[count[0] * 3] = (float) x;
            v[count[0] * 3 + 1] = (float) y;
            v[count[0] * 3 + 2] = (float) z;
            return this;
         }

         @Override
         public com.mojang.blaze3d.vertex.VertexConsumer color(int r, int g, int b, int a) {
            return this;
         }

         @Override
         public com.mojang.blaze3d.vertex.VertexConsumer uv(float u, float w) {
            return this;
         }

         @Override
         public com.mojang.blaze3d.vertex.VertexConsumer overlayCoords(int u, int w) {
            return this;
         }

         @Override
         public com.mojang.blaze3d.vertex.VertexConsumer uv2(int u, int w) {
            return this;
         }

         @Override
         public com.mojang.blaze3d.vertex.VertexConsumer normal(float x, float y, float z) {
            return this;
         }

         @Override
         public void endVertex() {
            if (++count[0] == 4) {
               count[0] = 0;
               count[1]++;
               Vec3 a = new Vec3(v[0], v[1], v[2]), b = new Vec3(v[3], v[4], v[5]), c = new Vec3(v[6], v[7], v[8]), d = new Vec3(v[9], v[10], v[11]);
               // a face without any area cannot be seen
               if (b.subtract(a).cross(c.subtract(a)).length() < 1.0E-6 && d.subtract(a).cross(c.subtract(a)).length() >= 1.0E-6) {
                  count[2]++;
               }
            }
         }

         @Override
         public void defaultColor(int r, int g, int b, int a) {
         }

         @Override
         public void unsetDefaultColor() {
         }
      };
      for (int shape = 0; shape < 117; shape++) {
         for (int turned = 0; gtnharch.geom.ShapeTable.valid(shape) && turned < 24; turned++) {
            gtnharch.client.ShapeModels.RenderKey key = new gtnharch.client.ShapeModels.RenderKey(new gtnharch.geom.Geometry.Key(shape, turned / 4, turned % 4, 0, 0),
               Blocks.STONE.defaultBlockState(), null, new java.util.BitSet(), "", gtnharch.Panels.NONE, false, false);
            for (net.minecraft.client.renderer.RenderType layer : net.minecraft.client.renderer.RenderType.chunkBufferLayers()) {
               gtnharch.client.ShapeRender.render(mc.level, p, state, key, layer, out);
            }
         }
      }
      check(count[1] > 10000 && count[2] == 0, "faces that start with a line instead of a triangle: " + count[2] + " of " + count[1]);
   }

   private static ResourceLocation id(String path) {
      return new ResourceLocation(GtnhArch.MODID, path);
   }

   private static void data(MinecraftServer server) {
      for (String r : new String[]{"sawbench", "chisel", "glowbrush", "sawblade", "large_pulley", "hammer"}) {
         check(server.getRecipeManager().byKey(id(r)).map(h -> !h.getResultItem(server.registryAccess()).isEmpty()
            && h.getIngredients().stream().noneMatch(i -> i.getItems().length == 0 && !i.isEmpty())).orElse(false), "recipe " + r);
      }
      ServerLevel level = server.overworld();
      for (Block b : new Block[]{GtnhArch.SAWBENCH.get(), GtnhArch.GLAXX[0].get(), GtnhArch.GLAXX[15].get()}) {
         check(!Block.getDrops(b.defaultBlockState(), level, BlockPos.ZERO, null).isEmpty(), "drops of " + b);
      }
      check(GtnhArch.SHAPE.get().defaultBlockState().is(net.minecraft.tags.BlockTags.MINEABLE_WITH_PICKAXE), "pickaxe digs shapes");
      check(GtnhArch.SAWBENCH.get().defaultBlockState().is(net.minecraft.tags.BlockTags.MINEABLE_WITH_AXE), "axe digs the sawbench");
   }

   /** items that must not get lost or doubled */
   private static void logic(ServerPlayer sp) {
      ServerLevel level = sp.serverLevel();
      BlockPos p = new BlockPos(24, -60, 5);
      // a detail block full of small pieces (more than 18 of them used to crash)
      StringBuilder boxes = new StringBuilder();
      for (int i = 0; i < 64; i++) {
         int x = i % 8 * 2, y = i / 8 * 2;
         boxes.append(i == 0 ? "" : ",").append(x + "," + y + ",0," + (x + 2) + "," + (y + 2) + ",2,0");
      }
      level.setBlock(p, GtnhArch.SHAPE.get().defaultBlockState(), 3);
      ((ShapeBE) level.getBlockEntity(p)).setData(new ShapeData(202, 0, 0, 0, 0, Blocks.STONE.defaultBlockState(), null, boxes.toString()));
      try {
         check(Math.abs(level.getBlockState(p).getShape(level, p).bounds().getXsize() - 1.0) < 1.0E-6, "detail block of 64 pieces has an outline");
      } catch (RuntimeException e) {
         check(false, "detail block of 64 pieces: " + e);
      }
      // the last piece is the item it was made as
      net.minecraft.world.item.ItemStack cover = gtnharch.Detail.stack(2, Blocks.STONE.defaultBlockState(), 1);
      ShapeData placed = new ShapeData(202, 0, 0, 0, 0, Blocks.STONE.defaultBlockState(), null, "14,0,0,16,16,16,0");
      check(same(cover, ShapeItems.fromData(placed, false)), "a single cover drops as a cover");
      // the sawbench: what another player took out is not there to saw any more
      BlockPos b = p.east(2);
      level.setBlock(b, GtnhArch.SAWBENCH.get().defaultBlockState(), 3);
      gtnharch.SawbenchBE bench = (gtnharch.SawbenchBE) level.getBlockEntity(b);
      gtnharch.SawbenchMenu menu = (gtnharch.SawbenchMenu) bench.createMenu(1, sp.getInventory(), sp);
      menu.getSlot(0).set(new net.minecraft.world.item.ItemStack(Blocks.OAK_PLANKS, 3));
      check(!menu.getSlot(1).getItem().isEmpty(), "sawbench offers " + menu.getSlot(1).getItem());
      bench.material.setItem(0, net.minecraft.world.item.ItemStack.EMPTY);
      menu.clicked(1, 0, net.minecraft.world.inventory.ClickType.PICKUP, sp);
      check(menu.getCarried().isEmpty(), "no material, no shape: " + menu.getCarried());
      check(menu.stillValid(sp) == sp.distanceToSqr(b.getCenter()) < 64.0, "menu is valid near the bench");
      level.removeBlock(b, false);
      check(!menu.stillValid(sp), "menu closes with the bench gone");
      level.removeBlock(p, false);
   }

   /** a shape is mined like the block it is made of: same time, same tools */
   private static void mining(ServerPlayer sp) {
      ServerLevel level = sp.serverLevel();
      BlockPos real = new BlockPos(26, -60, 8);
      sp.setGameMode(GameType.SURVIVAL);
      net.minecraft.world.item.Item[] tools = {net.minecraft.world.item.Items.AIR, net.minecraft.world.item.Items.IRON_AXE, net.minecraft.world.item.Items.IRON_PICKAXE,
         net.minecraft.world.item.Items.DIAMOND_PICKAXE, net.minecraft.world.item.Items.IRON_SHOVEL};
      for (Block b : new Block[]{Blocks.OAK_PLANKS, Blocks.STONE, Blocks.OBSIDIAN, Blocks.DIRT, Blocks.GLASS, Blocks.IRON_BLOCK, Blocks.BEDROCK}) {
         String wrong = "";
         for (net.minecraft.world.item.Item tool : tools) {
            sp.setItemInHand(InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(tool));
            level.setBlock(real, b.defaultBlockState(), 3);
            shape(level, 24, -60, 8, 91, 0, 0, b.defaultBlockState(), false);
            BlockPos p = new BlockPos(24, -60, 8);
            float want = level.getBlockState(real).getDestroyProgress(sp, level, real), got = level.getBlockState(p).getDestroyProgress(sp, level, p);
            if (want != got) {
               wrong += " " + tool + " speed " + got + " not " + want;
            }
            boolean drops = !b.defaultBlockState().requiresCorrectToolForDrops() || sp.getMainHandItem().isCorrectToolForDrops(b.defaultBlockState());
            net.minecraft.world.phys.AABB around = new net.minecraft.world.phys.AABB(p).inflate(1.5);
            level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, around).forEach(e -> e.discard());
            sp.gameMode.destroyBlock(p);
            java.util.List<net.minecraft.world.entity.item.ItemEntity> found = level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, around);
            if (!level.getBlockState(p).isAir() || found.size() != (drops ? 1 : 0)) {
               wrong += " " + tool + " drops " + found.size() + " not " + drops;
            } else if (drops && !same(found.get(0).getItem(), ShapeItems.shape(91, b.defaultBlockState(), 1, false))) {
               wrong += " " + tool + " dropped " + found.get(0).getItem();
            }
            found.forEach(e -> e.discard());
         }
         check(wrong.isEmpty(), b + " shape mines like the block" + wrong);
      }
      // what an area tool breaks along with it drops whatever the tool
      shape(level, 24, -60, 8, 91, 0, 0, Blocks.OBSIDIAN.defaultBlockState(), false);
      sp.setItemInHand(InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY);
      level.getBlockState(real).getDestroyProgress(sp, level, real);
      net.minecraft.world.phys.AABB near = new net.minecraft.world.phys.AABB(new BlockPos(24, -60, 8)).inflate(1.5);
      shape(level, 23, -60, 8, 91, 0, 0, Blocks.DIRT.defaultBlockState(), false);
      level.getBlockState(new BlockPos(23, -60, 8)).getDestroyProgress(sp, level, new BlockPos(23, -60, 8));
      sp.gameMode.destroyBlock(new BlockPos(24, -60, 8));
      level.removeBlock(new BlockPos(23, -60, 8), false);
      java.util.List<net.minecraft.world.entity.item.ItemEntity> along = level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, near);
      check(along.size() == 1 && ShapeItems.baseOf(along.get(0).getItem()).is(Blocks.OBSIDIAN), "a shape broken along with another one drops: " + along);
      along.forEach(e -> e.discard());
      // nothing can be placed where an animal stands
      level.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, near.inflate(3)).forEach(e -> e.discard());
      // a machine that asks for the drops without the block entity
      shape(level, 24, -60, 8, 91, 2, 1, Blocks.DIAMOND_BLOCK.defaultBlockState(), false);
      java.util.List<net.minecraft.world.item.ItemStack> drops = Block.getDrops(level.getBlockState(new BlockPos(24, -60, 8)), level, new BlockPos(24, -60, 8), null);
      check(drops.size() == 1 && same(drops.get(0), ShapeItems.shape(91, Blocks.DIAMOND_BLOCK.defaultBlockState(), 1, false)), "drops without the block entity: " + drops);
      level.removeBlock(new BlockPos(24, -60, 8), false);
      // an item without data places nothing
      net.minecraft.world.item.ItemStack blank = new net.minecraft.world.item.ItemStack(GtnhArch.SHAPE_ITEM.get());
      net.minecraft.world.item.context.BlockPlaceContext at = new net.minecraft.world.item.context.BlockPlaceContext(level, sp, InteractionHand.MAIN_HAND, blank,
         new BlockHitResult(new Vec3(24.5, -60, 8.5), Direction.UP, new BlockPos(24, -61, 8), false));
      check(GtnhArch.SHAPE.get().getStateForPlacement(at) == null && !((gtnharch.ShapeItem) GtnhArch.SHAPE_ITEM.get()).place(at).consumesAction(), "a shape item without data places nothing");
      // a machine placing a detail piece without saying where in the block
      net.minecraft.world.item.ItemStack cover = gtnharch.Detail.stack(gtnharch.Detail.ENTRIES[0], Blocks.OAK_PLANKS.defaultBlockState(), 1);
      cover.useOn(new net.minecraft.world.item.context.BlockPlaceContext(level, null, InteractionHand.MAIN_HAND, cover, new BlockHitResult(Vec3.ZERO, Direction.UP, new BlockPos(24, -60, 8), false)));
      check(level.getBlockEntity(new BlockPos(24, -60, 8)) instanceof ShapeBE d && d.data().shape() == 202, "a machine places a detail piece where it should: " + level.getBlockState(new BlockPos(24, -60, 8)));
      level.removeBlock(new BlockPos(24, -60, 8), false);
      // a detail block of stone and wood: each piece by its own material
      BlockPos p = new BlockPos(24, -60, 8);
      shape(level, 24, -60, 8, 202, 0, 0, Blocks.STONE.defaultBlockState(), false);
      ((ShapeBE) level.getBlockEntity(p)).setData(new ShapeData(202, 0, 0, 0, 0, Blocks.STONE.defaultBlockState(), Blocks.OAK_PLANKS.defaultBlockState(), "0,0,0,16,16,8,1,0,0,8,16,16,16,0"));
      sp.setItemInHand(InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY);
      double x = sp.getX(), y = sp.getY(), z = sp.getZ();
      float yaw = sp.getYRot(), pitch = sp.getXRot();
      sp.setPos(24.5, -60, 5.5);
      sp.setYRot(0F);
      sp.setYHeadRot(0F);
      sp.setXRot(20F);
      check(ShapeBlock.minedAs(level, p, sp) != null && ShapeBlock.minedAs(level, p, sp).is(Blocks.OAK_PLANKS), "detail block: the wooden piece is hit first: " + ShapeBlock.minedAs(level, p, sp));
      for (int i = 0; i < 2; i++) {
         level.getBlockState(p).getDestroyProgress(sp, level, p);
         sp.gameMode.destroyBlock(p);
      }
      java.util.List<net.minecraft.world.entity.item.ItemEntity> found = level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(p).inflate(1.5));
      check(level.getBlockState(p).isAir() && found.size() == 1 && ShapeItems.baseOf(found.get(0).getItem()).is(Blocks.OAK_PLANKS), "by hand the wood drops, the stone does not: " + found);
      found.forEach(e -> e.discard());
      sp.setPos(x, y, z);
      sp.setYRot(yaw);
      sp.setXRot(pitch);
      level.setBlock(real, Blocks.AIR.defaultBlockState(), 3);
      sp.setGameMode(GameType.CREATIVE);
   }

   /** a building saved as a structure and placed turned and mirrored: every shape turns along, and once more when that one is copied again */
   private static void turning(ServerLevel level) {
      gtnharch.Panels panels = gtnharch.Panels.NONE.with(2, Blocks.GOLD_BLOCK.defaultBlockState()).with(5, Blocks.IRON_BLOCK.defaultBlockState());
      BlockState stone = Blocks.STONE.defaultBlockState(), wood = Blocks.OAK_PLANKS.defaultBlockState();
      ShapeData[] shapes = {new ShapeData(0, 0, 1, 0, 0, stone, null, "", panels), new ShapeData(1, 1, 2, 0, 0, wood, null, ""), new ShapeData(42, 0, 3, 0, 0, stone, null, ""),
         new ShapeData(52, 3, 1, 0, 1 << 5, stone, null, ""), new ShapeData(85, 0, 1, 6, 0, wood, null, ""), new ShapeData(92, 4, 2, 0, 0, stone, null, "", panels),
         new ShapeData(202, 0, 0, 0, 0, stone, wood, "0,0,0,8,4,16,0,12,4,2,16,16,5,1"), new ShapeData(200, 0, 0, 0, 0, stone, null, "17"),
         new ShapeData(201, 0, 0, 0, 0, stone, null, "" + (2 << 18 | 5 << 13 | 9 << 8 | 14 << 3 | 1))};
      BlockPos from = new BlockPos(30, -60, 20), size = new BlockPos(3, 1, 3), to = new BlockPos(40, -60, 30);
      for (int i = 0; i < 9; i++) {
         BlockPos p = from.offset(i % 3, 0, i / 3);
         level.setBlock(p, GtnhArch.SHAPE.get().defaultBlockState(), 2);
         ((ShapeBE) level.getBlockEntity(p)).setData(shapes[i]);
      }
      String wrong = "";
      for (net.minecraft.world.level.block.Mirror m : net.minecraft.world.level.block.Mirror.values()) {
         for (net.minecraft.world.level.block.Rotation r : net.minecraft.world.level.block.Rotation.values()) {
            BlockPos[] at = new BlockPos[9];
            for (int i = 0; i < 9; i++) {
               at[i] = from.offset(i % 3, 0, i / 3);
            }
            BlockPos corner = from;
            // twice: what was placed turned is copied and turned again
            for (int round = 0; round < 2; round++) {
               net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate t = new net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate();
               t.fillFromWorld(level, corner, size, false, null);
               net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings how =
                  new net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings().setMirror(m).setRotation(r);
               BlockPos there = to.offset(0, 0, round * 12);
               t.placeInWorld(level, there, there, how, level.getRandom(), 2);
               BlockPos min = null;
               for (int i = 0; i < 9; i++) {
                  BlockPos was = at[i];
                  at[i] = net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.calculateRelativePosition(how, was.subtract(corner)).offset(there);
                  min = min == null ? at[i] : new BlockPos(Math.min(min.getX(), at[i].getX()), at[i].getY(), Math.min(min.getZ(), at[i].getZ()));
                  ShapeData d = level.getBlockEntity(at[i]) instanceof ShapeBE be ? be.data() : null, o = ((ShapeBE) level.getBlockEntity(was)).data();
                  if (d == null || !turnedLike(o, d, m, r)) {
                     wrong += " " + m + "/" + r + "/" + round + ": " + o + " became " + d + ";";
                  }
               }
               corner = min;
            }
            for (BlockPos p : BlockPos.betweenClosed(to.offset(-4, 0, -4), to.offset(4, 0, 20))) {
               level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
            }
         }
      }
      check(wrong.isEmpty(), "structures turn and mirror shapes" + wrong);
      for (int i = 0; i < 9; i++) {
         level.setBlock(from.offset(i % 3, 0, i / 3), Blocks.AIR.defaultBlockState(), 2);
      }
   }

   /** whether b fills the space a fills after mirroring and turning, with the same materials facing the same ways */
   private static boolean turnedLike(ShapeData a, ShapeData b, net.minecraft.world.level.block.Mirror m, net.minecraft.world.level.block.Rotation r) {
      boolean[] x = cells(a), y = cells(b);
      int off = 0;
      for (int i = 0; i < 16; i++) {
         for (int j = 0; j < 16; j++) {
            for (int k = 0; k < 16; k++) {
               BlockPos q = net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.transform(new BlockPos(2 * i - 15, j, 2 * k - 15), m, r, BlockPos.ZERO);
               off += x[(i * 16 + j) * 16 + k] == y[((q.getX() + 15) / 2 * 16 + j) * 16 + (q.getZ() + 15) / 2] ? 0 : 1;
            }
         }
      }
      boolean same = off <= 60 && a.base() == b.base() && a.sec() == b.sec();
      for (Direction d : Direction.values()) {
         same &= panel(a, d) == panel(b, r.rotate(m.mirror(d))) && a.connectionEnabled(d.get3DDataValue()) == b.connectionEnabled(r.rotate(m.mirror(d)).get3DDataValue());
      }
      return same;
   }

   private static BlockState panel(ShapeData d, Direction world) {
      return d.panels().get(gtnharch.Panels.sideOf(new gtnharch.geom.V3(world.getStepX(), world.getStepY(), world.getStepZ()), d.side(), d.turn()));
   }

   private static final java.util.Map<ShapeData, boolean[]> CELLS = new java.util.HashMap<>();

   private static boolean[] cells(ShapeData d) {
      return CELLS.computeIfAbsent(d, k -> {
         boolean[] out = new boolean[4096];
         for (net.minecraft.world.phys.AABB b : ShapeBlock.shapeFor(k).toAabbs()) {
            for (int i = 0; i < 4096; i++) {
               out[i] |= b.contains((i / 256 + 0.5) / 16, (i / 16 % 16 + 0.5) / 16, (i % 16 + 0.5) / 16);
            }
         }
         return out;
      });
   }

   private static boolean same(net.minecraft.world.item.ItemStack a, net.minecraft.world.item.ItemStack b) {
      return net.minecraft.world.item.ItemStack.isSameItemSameTags(a, b);
   }

   private static void shape(ServerLevel level, int x, int y, int z, int shape, int side, int turn, BlockState mat, boolean glow) {
      BlockPos p = new BlockPos(x, y, z);
      level.setBlock(p, GtnhArch.SHAPE.get().defaultBlockState().setValue(ShapeBlock.GLOW, glow), 3);
      ((ShapeBE) level.getBlockEntity(p)).setData(new ShapeData(shape, side, turn, 0, 0, mat, null, ""));
   }

   private static void build(ServerLevel level) {
      for (BlockPos p : BlockPos.betweenClosed(-20, -60, -3, 8, -54, 6)) {
         level.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
      }
      BlockState stone = Blocks.SMOOTH_STONE.defaultBlockState();
      BlockState lamp = Blocks.GLOWSTONE.defaultBlockState();
      // bottom row, seen from the north: cube shapes between full blocks, with and without glow, then partial shapes
      shape(level, 4, -60, 3, 113, 0, 0, stone, false);
      level.setBlock(new BlockPos(3, -60, 3), stone, 3);
      shape(level, 2, -60, 3, 113, 0, 0, stone, false);
      shape(level, 1, -60, 3, 113, 2, 1, stone, false);
      level.setBlock(new BlockPos(0, -60, 3), stone, 3);
      shape(level, -1, -60, 3, 113, 0, 0, stone, true);
      shape(level, -2, -60, 3, 113, 0, 0, lamp, true);
      level.setBlock(new BlockPos(-3, -60, 3), lamp, 3);
      shape(level, -4, -60, 3, 113, 0, 0, lamp, false);
      // second row, stepped back: light falls unevenly on its faces
      shape(level, 4, -59, 4, 0, 0, 1, stone, false);
      shape(level, 3, -59, 4, 0, 0, 3, stone, false);
      shape(level, 2, -59, 4, 91, 0, 1, stone, false);
      shape(level, 1, -59, 4, 90, 0, 0, stone, false);
      level.setBlock(new BlockPos(0, -59, 4), stone, 3);
      shape(level, -1, -59, 4, 113, 0, 0, stone, false);
      shape(level, -2, -59, 4, 0, 1, 1, stone, false);
      shape(level, -3, -59, 4, 0, 1, 3, stone, false);
      shape(level, -4, -59, 4, 94, 0, 1, stone, false);
      for (int x = -5; x <= 5; x++) {
         level.setBlock(new BlockPos(x, -60, 4), stone, 3);
      }
      level.setBlock(new BlockPos(5, -59, 3), stone, 3);
      level.setBlock(new BlockPos(0, -58, 3), stone, 3);
      // beside it: leaves, glass panels on planks (they connect), the sawbench in a corner
      shape(level, -11, -60, 3, 90, 0, 0, Blocks.OAK_LEAVES.defaultBlockState(), false);
      level.setBlock(new BlockPos(-12, -60, 3), Blocks.OAK_LEAVES.defaultBlockState(), 3);
      for (int x = -14; x <= -13; x++) {
         shape(level, x, -60, 3, 90, 0, 0, Blocks.OAK_PLANKS.defaultBlockState(), false);
         ShapeBE be = (ShapeBE) level.getBlockEntity(new BlockPos(x, -60, 3));
         be.setData(be.data().withPanels(gtnharch.Panels.NONE.with(1, Blocks.RED_STAINED_GLASS.defaultBlockState())));
      }
      for (int y = -60; y <= -58; y++) {
         for (int x = -19; x <= -16; x++) {
            level.setBlock(new BlockPos(x, y, 4), stone, 3);
         }
         level.setBlock(new BlockPos(-16, y, 3), stone, 3);
      }
      level.setBlock(new BlockPos(-17, -60, 3), GtnhArch.SAWBENCH.get().defaultBlockState(), 3);
   }

   private static void placed(ServerLevel level) {
      ShapeData s = level.getBlockEntity(new BlockPos(20, -60, 2)) instanceof ShapeBE be ? be.data() : null;
      check(s != null && s.equals(onClient), "server agrees: " + s);
   }

   private static void pieces(net.minecraft.world.level.Level level, String what) {
      ShapeData d = level.getBlockEntity(PIECES) instanceof ShapeBE be ? be.data() : null;
      check(d != null && d.shape() == 202 && d.base().is(Blocks.OAK_PLANKS) && d.extra().equals("8,0,0,16,16,16,0"), what + ": " + d);
   }

   /** places the held stairs the way a click does and looks at the client's block before the server had its say */
   private static void place(Minecraft mc) {
      BlockPos ground = new BlockPos(20, -61, 2);
      mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, new BlockHitResult(new Vec3(20.5, -60, 2.9), Direction.UP, ground, false));
      ShapeData d = mc.level.getBlockEntity(ground.above()) instanceof ShapeBE be ? be.data() : null;
      check(d != null && d.shape() == 91 && d.base().is(Blocks.OAK_PLANKS), "placed shape is right on the client at once: " + d);
      onClient = d;
   }

   private static void shot(Minecraft mc, String name) {
      Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(), msg -> System.out.println("[scene] " + msg.getString()));
   }
}
