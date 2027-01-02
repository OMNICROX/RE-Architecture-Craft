package gtnharch.devtest;

import gtnharch.Detail;
import gtnharch.GtnhArch;
import gtnharch.Panels;
import gtnharch.SawbenchBE;
import gtnharch.SawbenchMenu;
import gtnharch.ShapeBE;
import gtnharch.ShapeBlock;
import gtnharch.ShapeData;
import gtnharch.ShapeItems;
import gtnharch.StackTag;
import gtnharch.client.ShapeModels;
import gtnharch.geom.CarpGen;
import gtnharch.geom.Geometry;
import gtnharch.geom.Mesh;
import gtnharch.geom.ShapeTable;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Dev-only attempt to break the mod. GTNH_ARCH_DEVTEST=stress: every shape in every direction, placed, broken, blown up, sawn
 * and worked on with all tools, with broken data; stress2: twenty thousand shapes edited while they are drawn, resource
 * reload, chunks and the world closed and opened again.
 */
public final class StressTest {
   private record Step(String name, boolean client, int pause, Body body) {
   }

   private interface Body {
      void run() throws Exception;
   }

   /** where everything happens: far from the other tests' buildings */
   private static final int X = 200, Y = -60, Z = 200;
   private static final ArrayDeque<Step> STEPS = new ArrayDeque<>();
   private static final AtomicBoolean BUSY = new AtomicBoolean();
   private static final Map<BlockPos, ShapeData> PLACED = new LinkedHashMap<>();
   private static final Random RND = new Random(42);
   private static int wait = 40, lastTick, checks, failed;
   private static boolean started;
   private static Minecraft mc;
   private static MinecraftServer server;
   private static ServerPlayer sp;
   private static ServerLevel level;

   private StressTest() {
   }

   public static void tick() {
      mc = Minecraft.getInstance();
      if (mc.player == null || mc.level == null || mc.getSingleplayerServer() == null || mc.getSingleplayerServer().getTickCount() == lastTick) {
         return;
      }
      server = mc.getSingleplayerServer();
      lastTick = server.getTickCount();
      sp = server.getPlayerList().getPlayer(mc.player.getUUID());
      if (sp == null || BUSY.get() || wait-- > 0) {
         return;
      }
      level = level(sp);
      if (!started) {
         started = true;
         if ("stress2".equals(System.getenv("GTNH_ARCH_DEVTEST"))) {
            many();
         } else if ("stress4".equals(System.getenv("GTNH_ARCH_DEVTEST"))) {
            heavy();
         } else if ("stress5".equals(System.getenv("GTNH_ARCH_DEVTEST"))) {
            fifth();
         } else {
            all();
         }
      }
      Step s = STEPS.poll();
      if (s == null) {
         System.out.println("[stress] " + (failed == 0 ? "ALL OK " + checks + " checks" : failed + " FAILED of " + checks));
         wait = Integer.MAX_VALUE;
         mc.stop();
         return;
      }
      wait = s.pause;
      if (s.client) {
         run(s);
      } else {
         BUSY.set(true);
         server.execute(() -> {
            // animals come with new chunks and stand in the way
            cmd("kill @e[type=!player,type=!item]");
            run(s);
            BUSY.set(false);
         });
      }
   }

   private static void run(Step s) {
      long t = System.nanoTime();
      int before = checks, bad = failed;
      try {
         s.body.run();
      } catch (Throwable e) {
         check(false, s.name + " threw " + e);
         e.printStackTrace(System.out);
      }
      System.out.println("[stress] - " + s.name + ": " + (checks - before) + " checks, " + (failed - bad) + " failed, " + (System.nanoTime() - t) / 1000000L + " ms");
   }

   private static void step(String name, boolean client, int pause, Body body) {
      STEPS.add(new Step(name, client, pause, body));
   }

   private static final Map<String, Integer> SAID = new HashMap<>();

   private static boolean check(boolean ok, String what) {
      checks++;
      if (!ok) {
         failed++;
         // the same thing a hundred times does not help anybody
         int n = SAID.merge(what.split("[:|]")[0], 1, Integer::sum);
         if (n <= 6) {
            System.out.println("[stress] FAIL " + what);
         }
      }
      return ok;
   }

   // ---- what differs between the game's versions

   private static ServerLevel level(ServerPlayer p) {
      return p.level();
   }

   private static boolean same(ItemStack a, ItemStack b) {
      return ItemStack.isSameItemSameComponents(a, b);
   }

   private static void load(ShapeBE be, CompoundTag tag) {
      be.loadWithComponents(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING, level.registryAccess(), tag));
   }

   private static CompoundTag save(ShapeBE be) {
      return be.saveWithoutMetadata(level.registryAccess());
   }

   private static List<BakedQuad> quads(ShapeModels.RenderKey key) {
      return ShapeModels.quads(key).quads();
   }

   /** the first corner's coordinates and texture position of every quad corner: x, y, z, u, v */
   private static float[] corners(BakedQuad q) {
      float[] out = new float[20];
      for (int i = 0; i < 4; i++) {
         out[i * 5] = q.position(i).x();
         out[i * 5 + 1] = q.position(i).y();
         out[i * 5 + 2] = q.position(i).z();
         out[i * 5 + 3] = net.minecraft.client.model.geom.builders.UVPair.unpackU(q.packedUV(i));
         out[i * 5 + 4] = net.minecraft.client.model.geom.builders.UVPair.unpackV(q.packedUV(i));
      }
      return out;
   }

   private static net.minecraft.client.renderer.texture.TextureAtlasSprite sprite(BakedQuad q) {
      return q.materialInfo().sprite();
   }

   private static net.minecraft.client.renderer.texture.TextureAtlasSprite current(net.minecraft.client.renderer.texture.TextureAtlasSprite s) {
      return mc.getAtlasManager().getAtlasOrThrow(net.minecraft.data.AtlasIds.BLOCKS).getSprite(s.contents().name());
   }

   private static ItemStack picked(BlockPos p) {
      return level.getBlockState(p).getCloneItemStack(level, p, false);
   }

   private static void explode(Vec3 at, float power) {
      level.explode(null, at.x, at.y, at.z, power, Level.ExplosionInteraction.BLOCK);
   }

   private static void itemLooks(ItemStack stack) {
      stack.getHoverName().getString();
      stack.getTooltipLines(net.minecraft.world.item.Item.TooltipContext.of(mc.level), mc.player, net.minecraft.world.item.TooltipFlag.ADVANCED).forEach(c -> c.getString());
      mc.getItemModelResolver().updateForTopItem(new net.minecraft.client.renderer.item.ItemStackRenderState(), stack, net.minecraft.world.item.ItemDisplayContext.GUI, mc.level, mc.player, 0);
      for (int i = 0; i < 8; i++) {
         ShapeModels.itemColor(stack, i);
      }
   }

   private static void select(int slot) {
      mc.player.getInventory().setSelectedSlot(slot);
   }

   private static void click(int slot, int button, ContainerInput type) {
      mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, slot, button, type, mc.player);
   }

   private static void reopen() {
      mc.disconnectWithSavingScreen();
      mc.createWorldOpenFlows().openWorld("test", () -> System.out.println("[stress] FAIL the world did not open again"));
   }

   private static void spare(boolean fancy, boolean smooth) {
      mc.options.cutoutLeaves().set(fancy);
      mc.options.ambientOcclusion().set(smooth);
      mc.levelExtractor.allChanged();
   }

   // ---- helpers

   private static List<Integer> shapes() {
      List<Integer> out = new ArrayList<>();
      for (int s = 0; s < ShapeTable.COUNT; s++) {
         int shape = s;
         // what can be sawn; the window frames never had a model
         if (s != 60 && java.util.Arrays.stream(ShapeTable.PAGES).anyMatch(page -> java.util.Arrays.stream(page).anyMatch(i -> i == shape))) {
            out.add(s);
         }
      }
      return out;
   }

   private static BlockState[] materials() {
      return new BlockState[]{Blocks.STONE.defaultBlockState(), Blocks.OAK_PLANKS.defaultBlockState(), Blocks.GLASS.defaultBlockState(), Blocks.STAINED_GLASS.red().defaultBlockState(),
         Blocks.OAK_LEAVES.defaultBlockState(), Blocks.GLOWSTONE.defaultBlockState(),
         Blocks.OAK_LOG.defaultBlockState().setValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS, Direction.Axis.X), Blocks.ICE.defaultBlockState(),
         Blocks.SLIME_BLOCK.defaultBlockState(), Blocks.GRASS_BLOCK.defaultBlockState(), Blocks.SAND.defaultBlockState(), Blocks.OAK_SLAB.defaultBlockState(),
         Blocks.SEA_LANTERN.defaultBlockState(), GtnhArch.GLAXX[3].get().defaultBlockState(), Blocks.TNT.defaultBlockState(), Blocks.BEDROCK.defaultBlockState()};
   }

   /** blocks nobody can saw, but commands and old worlds may hold */
   private static BlockState[] odd() {
      return new BlockState[]{Blocks.WATER.defaultBlockState(), Blocks.LAVA.defaultBlockState(), Blocks.BARRIER.defaultBlockState(), Blocks.CHEST.defaultBlockState(),
         Blocks.END_PORTAL.defaultBlockState(), Blocks.MOVING_PISTON.defaultBlockState(), Blocks.STRUCTURE_VOID.defaultBlockState(), Blocks.TORCH.defaultBlockState(),
         Blocks.OAK_DOOR.defaultBlockState(), Blocks.LIGHT.defaultBlockState(), Blocks.FIRE.defaultBlockState(), Blocks.REDSTONE_WIRE.defaultBlockState(),
         GtnhArch.SHAPE.get().defaultBlockState(), GtnhArch.SAWBENCH.get().defaultBlockState()};
   }

   private static ShapeBE put(BlockPos p, ShapeData d) {
      level.setBlock(p, GtnhArch.SHAPE.get().defaultBlockState().setValue(ShapeBlock.GLOW, ShapeBlock.hasLight(d)), 3);
      ShapeBE be = (ShapeBE) level.getBlockEntity(p);
      be.setData(d);
      return be;
   }

   private static ShapeData data(Level l, BlockPos p) {
      return l.getBlockEntity(p) instanceof ShapeBE be ? be.data() : null;
   }

   private static net.minecraft.world.InteractionResult use(InteractionHand hand, BlockPos clicked, Direction side, double x, double y, double z) {
      return sp.gameMode.useItemOn(sp, level, sp.getItemInHand(hand), hand, new BlockHitResult(new Vec3(clicked.getX() + x, clicked.getY() + y, clicked.getZ() + z), side, clicked, false));
   }

   private static List<ItemStack> collect(AABB box) {
      List<ItemStack> out = new ArrayList<>();
      for (ItemEntity e : level.getEntitiesOfClass(ItemEntity.class, box)) {
         if (!e.isRemoved()) {
            out.add(e.getItem().copy());
            e.discard();
         }
      }
      return out;
   }

   private static double volume(VoxelShape s) {
      double v = 0.0;
      for (AABB b : s.toAabbs()) {
         v += b.getXsize() * b.getYsize() * b.getZsize();
      }
      return v;
   }

   private static void clear(BlockPos from, BlockPos to) {
      for (BlockPos p : BlockPos.betweenClosed(from, to)) {
         if (!level.getBlockState(p).isAir()) {
            level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
         }
      }
      collect(new AABB(from.getX(), from.getY(), from.getZ(), to.getX() + 1, to.getY() + 1, to.getZ() + 1).inflate(3));
   }

   private static void cmd(String c) {
      server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), c);
   }

   private static void start() {
      cmd("difficulty peaceful");
      cmd("gamerule spawn_mobs false");
      cmd("kill @e[type=!player]");
      sp.setGameMode(GameType.CREATIVE);
      sp.getAbilities().flying = true;
      sp.onUpdateAbilities();
      sp.getInventory().clearContent();
      sp.connection.teleport(X + 0.5, Y + 8, Z - 4.5, 0F, 35F);
   }

   private static void all() {
      step("start", false, 60, StressTest::start);
      if ("stress3".equals(System.getenv("GTNH_ARCH_DEVTEST"))) {
         clicks();
         return;
      }
      step("forms", false, 1, StressTest::forms);
      step("items", false, 1, StressTest::items);
      step("turned buildings", false, 1, StressTest::turned);
      step("looks", true, 1, StressTest::looks);
      step("set on the server", false, 80, StressTest::setAll);
      step("the same on the client", true, 1, StressTest::compareAll);
      step("clear", false, 5, () -> clear(new BlockPos(X, Y, Z), new BlockPos(X + 36, Y + 16, Z + 36)));
      step("placing and breaking", false, 1, StressTest::placing);
      step("placing in odd places", false, 1, StressTest::places);
      step("copies of a placed shape", false, 1, StressTest::copies);
      step("blocks beside it", false, 1, StressTest::beside);
      step("detail pieces", false, 1, StressTest::pieces);
      step("full detail block", false, 1, StressTest::fullDetail);
      step("sawbench", false, 1, StressTest::bench);
      step("tools", false, 1, StressTest::tools);
      step("surroundings", false, 60, StressTest::around);
      step("surroundings later", false, 1, StressTest::aroundLater);
      step("commands", false, 5, StressTest::commands);
      clicks();
      benchClicks();
      broken();
      step("spectator", false, 20, StressTest::spectate);
      step("spectator later", true, 1, () -> {
         check(mc.player != null && mc.getConnection() != null, "spectator at the sawbench is still connected");
         if (mc.player.containerMenu != mc.player.inventoryMenu) {
            mc.player.closeContainer();
         }
      });
      step("end", false, 5, () -> sp.setGameMode(GameType.CREATIVE));
   }

   // ---- every shape, every direction

   private static List<ShapeData> every(BlockState base) {
      List<ShapeData> out = new ArrayList<>();
      for (int s : shapes()) {
         for (int t = 0; t < 24; t++) {
            out.add(new ShapeData(s, t / 4, t % 4, 0, 0, base, null, ""));
         }
      }
      for (int i = 0; i < 46; i++) {
         out.add(new ShapeData(200, 0, 0, 0, 0, base, null, "" + i));
      }
      for (int i : new int[]{0, 1 << 18 | 1 << 13 | 1 << 8 | 1 << 3, 16 << 18, 2 << 18 | 5 << 13 | 9 << 8 | 14 << 3 | 1}) {
         out.add(new ShapeData(201, 0, 0, 0, 0, base, null, "" + i));
      }
      for (int code : Detail.ENTRIES) {
         out.add(new ShapeData(202, 0, 0, 0, 0, base, null, join(Detail.canonical(code))));
      }
      return out;
   }

   private static String join(int[] n) {
      StringBuilder b = new StringBuilder();
      for (int i : n) {
         b.append(b.length() == 0 ? "" : ",").append(i);
      }
      return b.toString();
   }

   private static void forms() {
      Map<Integer, Double> first = new HashMap<>();
      for (ShapeData d : every(Blocks.STONE.defaultBlockState())) {
         for (int off : d.shape() < 200 ? new int[]{0, 6, -6} : new int[]{0}) {
            ShapeData o = new ShapeData(d.shape(), d.side(), d.turn(), off, 0, d.base(), null, d.extra());
            String what = d.shape() + "/" + d.side() + "/" + d.turn() + "/" + off + "/" + d.extra();
            VoxelShape s = ShapeBlock.shapeFor(o);
            if (!check(!s.isEmpty(), "empty outline: " + what)) {
               continue;
            }
            AABB b = s.bounds();
            check(b.minX > -1.0E-6 && b.minY > -1.0E-6 && b.minZ > -1.0E-6 && b.maxX < 1.000001 && b.maxY < 1.000001 && b.maxZ < 1.000001, "outline leaves the block: " + what + " " + b);
            if (off == 0 && d.shape() < 200) {
               double v = volume(s), was = first.computeIfAbsent(d.shape(), k -> v);
               check(Math.abs(v - was) < 0.04, "outline changes its size when turned: " + what + " " + v + " not " + was);
            }
            Mesh m = Geometry.mesh(new Geometry.Key(o.shape(), o.side(), o.turn(), off, 0, o.extra()));
            check(!m.faces.isEmpty() || d.shape() == 201, "no faces: " + what);
            for (Mesh.Face f : m.faces) {
               for (double v : f.pos) {
                  if (!(v > -1.01 && v < 2.01)) {
                     check(false, "corner far away: " + what + " " + v);
                     break;
                  }
               }
            }
         }
      }
   }

   private static void items() {
      BlockState[] mats = materials();
      int i = 0;
      for (ShapeData d : every(Blocks.STONE.defaultBlockState())) {
         BlockState base = mats[i++ % mats.length];
         Panels panels = Panels.allowed(d.shape()) && i % 3 == 0 ? Panels.NONE.with(i % 6, mats[i / 7 % mats.length]).with(i / 5 % 6, mats[i / 11 % mats.length]) : Panels.NONE;
         ShapeData o = new ShapeData(d.shape(), d.side(), d.turn(), i % 5 == 0 && d.shape() < 200 ? 6 : 0, i % 64, base, null, d.extra(), panels);
         CompoundTag tag = new CompoundTag();
         ShapeBE.writeData(o, tag);
         check(o.equals(ShapeBE.readData(tag)), "saved and read: " + o + " became " + ShapeBE.readData(tag));
         ItemStack item = ShapeItems.fromData(o, ShapeBlock.hasLight(o));
         ShapeData back = ShapeItems.dataOf(item);
         check(back != null && (o.shape() == 202 ? back.base() == base : o.upright().equals(back)), "item of it: " + o + " became " + back);
         check(!item.getHoverName().getString().isEmpty(), "item has no name: " + o);
      }
   }

   /** the cells an outline fills */
   private static java.util.BitSet cells(ShapeData d) {
      java.util.BitSet out = new java.util.BitSet();
      for (AABB b : ShapeBlock.shapeFor(d).toAabbs()) {
         for (int x = (int) Math.round(b.minX * 16); x < Math.round(b.maxX * 16); x++) {
            for (int y = (int) Math.round(b.minY * 16); y < Math.round(b.maxY * 16); y++) {
               for (int z = (int) Math.round(b.minZ * 16); z < Math.round(b.maxZ * 16); z++) {
                  out.set((x * 16 + y) * 16 + z);
               }
            }
         }
      }
      return out;
   }

   /** every shape in a building that is turned or mirrored stands like the building */
   private static void turned() {
      for (ShapeData d : every(Blocks.STONE.defaultBlockState())) {
         for (int off : d.shape() < 200 && (ShapeTable.FLAGS[d.shape()] & 2) != 0 ? new int[]{0, 6} : new int[]{0}) {
            ShapeData o = new ShapeData(d.shape(), d.side(), d.turn(), off, 1 << d.side(), d.base(), null, d.extra());
            java.util.BitSet was = cells(o), clockwise = new java.util.BitSet(), mirrored = new java.util.BitSet();
            for (int i = was.nextSetBit(0); i >= 0; i = was.nextSetBit(i + 1)) {
               int x = i / 256, y = i / 16 % 16, z = i % 16;
               clockwise.set(((15 - z) * 16 + y) * 16 + x);
               mirrored.set(((15 - x) * 16 + y) * 16 + z);
            }
            java.util.BitSet c = cells(o.clockwise()), m = cells(o.mirrored());
            c.xor(clockwise);
            m.xor(mirrored);
            // a cell here and there is half full and may go either way
            check(c.cardinality() < 80, "turned with its building: " + o + " became " + o.clockwise() + ", " + c.cardinality() + " cells differ");
            check(m.cardinality() < 80, "mirrored with its building: " + o + " became " + o.mirrored() + ", " + m.cardinality() + " cells differ");
            ShapeData round = o.clockwise().clockwise().clockwise().clockwise(), twice = o.mirrored().mirrored();
            check(cells(round).equals(was) && round.disc() == o.disc(), "four quarters round: " + o + " became " + round);
            check(cells(twice).equals(was) && twice.disc() == o.disc(), "mirrored twice: " + o + " became " + twice);
         }
      }
   }

   /** pick block with Ctrl: the copy stands like the original, also when that one was turned with its building */
   private static void copies() {
      sp.setGameMode(GameType.CREATIVE);
      sp.setPos(X + 5.5, Y, Z + 2.5);
      BlockPos p = new BlockPos(X + 5, Y, Z + 5), to = p.east(2);
      int n = 0;
      for (ShapeData d : every(Blocks.GLOWSTONE.defaultBlockState())) {
         n++;
         ShapeBE be = put(p, new ShapeData(d.shape(), d.side(), d.turn(), d.shape() < 200 && n % 4 == 0 ? -6 : 0, d.shape() < 200 ? n % 64 : 0, d.base(), null, d.extra(),
            Panels.allowed(d.shape()) ? Panels.NONE.with(n % 6, Blocks.STONE.defaultBlockState()) : Panels.NONE));
         level.setBlock(p, level.getBlockState(p).rotate(net.minecraft.world.level.block.Rotation.values()[n % 4]).mirror(net.minecraft.world.level.block.Mirror.values()[n % 3]), 3);
         ShapeData was = be.data();
         ItemStack copy = picked(p);
         CompoundTag tag = StackTag.getOrCreate(copy);
         CompoundTag all = save(be);
         all.remove("id");
         tag.put("BlockEntityTag", all);
         StackTag.set(copy, tag);
         sp.setItemInHand(InteractionHand.MAIN_HAND, copy);
         use(InteractionHand.MAIN_HAND, to.below(), Direction.UP, 0.4, 1.0, 0.3);
         ShapeData got = data(level, to);
         check(was.equals(got), "a copy of a placed shape: " + was + " became " + got);
         clear(p, to);
      }
   }

   // ---- through the client, as a player does it

   private static void clicks() {
      BlockPos c = new BlockPos(X + 5, Y, Z + 8);
      step("clicking away", false, 30, () -> {
         clear(c.offset(-4, 0, -4), c.offset(4, 5, 4));
         sp.setGameMode(GameType.CREATIVE);
         sp.getInventory().clearContent();
         sp.getAbilities().flying = true;
         sp.onUpdateAbilities();
         sp.connection.teleport(c.getX() + 0.5, c.getY() + 3.0, c.getZ() - 2.5, 0F, 50F);
      });
      for (int i = 0; i < 24; i++) {
         int round = i;
         step("other things in hand", false, 4, () -> {
            List<Integer> s = shapes();
            BlockState[] m = materials();
            for (int slot = 0; slot < 9; slot++) {
               BlockState mat = m[RND.nextInt(m.length)];
               sp.getInventory().setItem(slot, switch (slot) {
                  case 0 -> new ItemStack(GtnhArch.HAMMER.get());
                  case 1 -> new ItemStack(GtnhArch.CHISEL.get());
                  case 2 -> new ItemStack(GtnhArch.GLOWBRUSH.get());
                  case 3 -> ShapeItems.cladding(mat, 64);
                  case 4, 5 -> Detail.stack(Detail.ENTRIES[RND.nextInt(Detail.ENTRIES.length)], mat, 64);
                  default -> ShapeItems.shape(s.get(RND.nextInt(s.size())), mat, 64, mat.getLightEmission() > 0);
               });
            }
         });
         for (int k = 0; k < 3; k++) {
            step("clicks", true, 1, () -> {
               for (int n = 0; n < 12; n++) {
                  BlockPos p = c.offset(RND.nextInt(3) - 1, RND.nextInt(3) - 1, RND.nextInt(3) - 1);
                  Direction side = Direction.values()[RND.nextInt(6)];
                  if (RND.nextInt(5) == 0 && p.getY() >= Y && !mc.level.getBlockState(p).isAir()) {
                     mc.player.setXRot(RND.nextInt(90));
                     mc.gameMode.startDestroyBlock(p, side);
                     mc.gameMode.stopDestroyBlock();
                  } else if (!mc.level.getBlockState(p).isAir()) {
                     select(RND.nextInt(9));
                     double a = RND.nextInt(17) / 16.0, b = RND.nextInt(17) / 16.0;
                     Vec3 hit = switch (side.getAxis()) {
                        case X -> new Vec3(side.getStepX() > 0 ? 1 : 0, a, b);
                        case Y -> new Vec3(a, side.getStepY() > 0 ? 1 : 0, b);
                        default -> new Vec3(a, b, side.getStepZ() > 0 ? 1 : 0);
                     };
                     mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, new BlockHitResult(hit.add(p.getX(), p.getY(), p.getZ()), side, p, false));
                  }
               }
            });
         }
         step("settled", true, 8, () -> {
         });
         step("what the server has", false, 1, () -> {
            PLACED.clear();
            STATES.clear();
            for (BlockPos p : BlockPos.betweenClosed(c.offset(-3, 0, -3), c.offset(3, 4, 3))) {
               STATES.put(p.immutable(), level.getBlockState(p));
               if (data(level, p) != null) {
                  PLACED.put(p.immutable(), data(level, p));
               }
            }
         });
         step("both sides agree", true, 1, () -> {
            for (Map.Entry<BlockPos, BlockState> e : STATES.entrySet()) {
               BlockPos p = e.getKey();
               ShapeData onServer = PLACED.get(p), here = data(mc.level, p);
               check(e.getValue() == mc.level.getBlockState(p), "after clicking, the client has " + mc.level.getBlockState(p) + ": the server " + e.getValue());
               check(java.util.Objects.equals(onServer, here), "after clicking, the client has a shape " + here + ": the server " + onServer);
               if (here != null) {
                  ShapeModels.RenderKey key = ShapeModels.key(mc.level, p, null);
                  check(key != null && quads(key) != null, "no look after clicking: " + here);
               }
            }
            check(round < 9 || !PLACED.isEmpty(), "nothing was placed by clicking");
         });
      }
      // a shape broken and another one put in its place, quicker than the server answers
      int[][] swap = {{91, 92}, {10, 70}, {40, 202}};
      step("swap", false, 10, () -> {
         clear(c.offset(-4, 0, -4), c.offset(4, 6, 4));
         sp.connection.teleport(c.getX() + 0.5, c.getY() + 2.0, c.getZ() - 2.0, 0F, 50F);
         for (int i = 0; i < swap.length; i++) {
            put(c.offset(i - 1, 0, 0), new ShapeData(swap[i][0], 0, 1, 0, 0, Blocks.STONE.defaultBlockState(), null, ""));
            sp.getInventory().setItem(i, swap[i][1] == 202 ? Detail.stack(8, Blocks.OAK_PLANKS.defaultBlockState(), 8) : ShapeItems.shape(swap[i][1], Blocks.OAK_PLANKS.defaultBlockState(), 8, false));
         }
      });
      step("break and place", true, 12, () -> {
         for (int i = 0; i < swap.length; i++) {
            BlockPos p = c.offset(i - 1, 0, 0);
            mc.gameMode.startDestroyBlock(p, Direction.UP);
            mc.gameMode.stopDestroyBlock();
            select(i);
            mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, new BlockHitResult(new Vec3(p.getX() + 0.4, p.getY(), p.getZ() + 0.3), Direction.UP, p.below(), false));
         }
      });
      step("another one in its place, on the server", false, 1, () -> {
         for (int i = 0; i < swap.length; i++) {
            ShapeData d = data(level, c.offset(i - 1, 0, 0));
            check(d != null && d.shape() == swap[i][1] && d.base().is(Blocks.OAK_PLANKS), "broken and placed again on the server: " + swap[i][1] + " is " + d);
         }
      });
      step("another one in its place", true, 1, () -> {
         for (int i = 0; i < swap.length; i++) {
            ShapeData d = data(mc.level, c.offset(i - 1, 0, 0));
            check(d != null && d.shape() == swap[i][1] && d.base().is(Blocks.OAK_PLANKS), "broken and placed again: " + swap[i][1] + " looks like " + d);
         }
      });
      // the server does not let the player break them: they are back as they were
      ShapeData[] kept = {new ShapeData(91, 0, 2, 0, 0, Blocks.OAK_PLANKS.defaultBlockState(), null, "", Panels.NONE.with(1, Blocks.GOLD_BLOCK.defaultBlockState())),
         new ShapeData(10, 2, 1, 0, 0, Blocks.GLOWSTONE.defaultBlockState(), null, ""),
         new ShapeData(202, 0, 0, 0, 0, Blocks.STONE.defaultBlockState(), Blocks.OAK_PLANKS.defaultBlockState(), "0,0,0,16,8,16,0,0,8,0,16,16,16,1"),
         new ShapeData(202, 0, 0, 0, 0, Blocks.STONE.defaultBlockState(), null, "0,0,0,16,8,16,0")};
      step("may not break", false, 10, () -> {
         clear(c.offset(-4, 0, -4), c.offset(4, 6, 4));
         for (int i = 0; i < kept.length; i++) {
            put(c.offset(i - 1, 0, 0), kept[i]);
         }
      });
      step("breaks them", true, 12, () -> {
         for (int i = 0; i < kept.length; i++) {
            check(kept[i].equals(data(mc.level, c.offset(i - 1, 0, 0))), "before breaking: " + data(mc.level, c.offset(i - 1, 0, 0)));
         }
         // too far away for the server only
         sp.setPosRaw(c.getX() + 60, c.getY() + 3, c.getZ());
         for (int i = 0; i < kept.length; i++) {
            mc.gameMode.startDestroyBlock(c.offset(i - 1, 0, 0), Direction.UP);
            check(kept[i].shape() == 202 && i == 2 || mc.level.getBlockState(c.offset(i - 1, 0, 0)).isAir(), "the client waits before it breaks: " + kept[i]);
            mc.gameMode.stopDestroyBlock();
         }
      });
      step("not broken", true, 1, () -> {
         for (int i = 0; i < kept.length; i++) {
            check(kept[i].equals(data(mc.level, c.offset(i - 1, 0, 0))), "the server did not let it be broken: " + kept[i] + " became " + data(mc.level, c.offset(i - 1, 0, 0)));
         }
      });
      step("clicked away", false, 5, () -> {
         for (int i = 0; i < kept.length; i++) {
            check(kept[i].equals(data(level, c.offset(i - 1, 0, 0))), "broken on the server from far away: " + kept[i]);
         }
         sp.connection.teleport(X + 5.5, Y + 3, Z + 5.5, 0F, 50F);
         clear(c.offset(-4, 0, -4), c.offset(4, 6, 4));
         for (BlockPos p : BlockPos.betweenClosed(c.offset(-4, -1, -4), c.offset(4, -1, 4))) {
            level.setBlock(p, Blocks.GRASS_BLOCK.defaultBlockState(), 2);
         }
      });
   }

   private static final Map<BlockPos, BlockState> STATES = new LinkedHashMap<>();
   private static double START;

   private static void benchClicks() {
      BlockPos p = new BlockPos(X + 5, Y, Z + 5);
      step("sawbench opened", false, 20, () -> {
         sp.setGameMode(GameType.SURVIVAL);
         sp.connection.teleport(X + 5.5, Y, Z + 3.5, 0F, 30F);
         level.setBlock(p, GtnhArch.SAWBENCH.get().defaultBlockState(), 3);
         sp.getInventory().clearContent();
         ItemStack[] stuff = {new ItemStack(Blocks.OAK_PLANKS, 64), new ItemStack(Blocks.OAK_SLAB, 63), new ItemStack(Blocks.GLASS, 33), new ItemStack(Blocks.GLOWSTONE, 64), new ItemStack(Items.STICK, 9)};
         for (int i = 0; i < 20; i++) {
            sp.getInventory().setItem(RND.nextInt(36), stuff[i % 5].copy());
         }
         START = worth(sp.getInventory());
         sp.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
         level.getBlockState(p).useWithoutItem(level, sp, new BlockHitResult(Vec3.atCenterOf(p), Direction.UP, p, false));
      });
      for (int i = 0; i < 40; i++) {
         int round = i;
         step("sawbench clicks", true, 1, () -> {
            if (!check(mc.player.containerMenu instanceof SawbenchMenu, "the sawbench is not open")) {
               return;
            }
            SawbenchMenu m = (SawbenchMenu) mc.player.containerMenu;
            for (int n = 0; n < 8; n++) {
               if (RND.nextInt(5) == 0) {
                  int b = RND.nextBoolean() ? SawbenchMenu.PAGE_BUTTON + RND.nextInt(8) : RND.nextInt(16);
                  if (m.clickMenuButton(mc.player, b)) {
                     mc.gameMode.handleInventoryButtonClick(m.containerId, b);
                  }
               } else {
                  ContainerInput[] t = {ContainerInput.PICKUP, ContainerInput.QUICK_MOVE, ContainerInput.SWAP, ContainerInput.PICKUP_ALL};
                  int slot = RND.nextInt(3) == 0 ? 1 : RND.nextInt(4) == 0 ? 0 : RND.nextInt(38);
                  ContainerInput type = t[RND.nextInt(4)];
                  click(slot, type == ContainerInput.SWAP ? RND.nextInt(9) : RND.nextInt(2), type);
               }
            }
         });
         if (round % 4 == 3) {
            step("sawbench settles", true, 6, () -> {
            });
            step("sawbench on both sides", true, 1, () -> {
               SawbenchMenu here = (SawbenchMenu) mc.player.containerMenu, there = (SawbenchMenu) sp.containerMenu;
               for (int k = 0; k < here.slots.size(); k++) {
                  check(ItemStack.matches(here.getSlot(k).getItem(), there.getSlot(k).getItem()), "sawbench slot " + k + " | " + here.getSlot(k).getItem() + " on the client, " + there.getSlot(k).getItem() + " on the server");
               }
               check(ItemStack.matches(here.getCarried(), there.getCarried()), "carried: " + here.getCarried() + " on the client, " + there.getCarried() + " on the server");
               check(here.page() == there.page() && here.slotInPage() == there.slotInPage(), "the shape picked: " + here.page() + "/" + here.slotInPage() + " and " + there.page() + "/" + there.slotInPage());
            });
         }
      }
      step("sawbench closed", true, 5, () -> mc.player.closeContainer());
      step("after the sawbench", false, 5, () -> {
         double now = worth(sp.getInventory()) + worth(((SawbenchBE) level.getBlockEntity(p)).material);
         for (ItemStack s : collect(new AABB(p).inflate(12))) {
            now += worth(s);
         }
         check(Math.abs(now - START) < 1.0E-6, "a player at the sawbench: " + START + " blocks became " + now);
         clear(p, p);
         sp.getInventory().clearContent();
      });
   }

   private static void looks() {
      List<BlockState> mats = new ArrayList<>(List.of(materials()));
      mats.addAll(List.of(odd()));
      for (BlockState base : mats) {
         String bad = "";
         for (ShapeData d : every(base)) {
            if (d.shape() == 201 || d.turn() > 1 && base != mats.get(0)) {
               continue;
            }
            try {
               List<BakedQuad> quads = quads(ShapeModels.alone(d, d.turn() == 0));
               if (quads.isEmpty()) {
                  bad = "nothing drawn for " + d;
               }
               for (BakedQuad q : quads) {
                  float u0 = sprite(q).getU0(), u1 = sprite(q).getU1(), v0 = sprite(q).getV0(), v1 = sprite(q).getV1();
                  float[] c = corners(q);
                  for (int i = 0; i < 20; i += 5) {
                     if (!(c[i] > -1.01F && c[i] < 2.01F && c[i + 1] > -1.01F && c[i + 1] < 2.01F && c[i + 2] > -1.01F && c[i + 2] < 2.01F)) {
                        bad = "corner far away in " + d;
                     }
                     if (!(c[i + 3] >= u0 - 1.0E-5F && c[i + 3] <= u1 + 1.0E-5F && c[i + 4] >= v0 - 1.0E-5F && c[i + 4] <= v1 + 1.0E-5F)) {
                        bad = "texture next door in " + d;
                     }
                  }
               }
            } catch (RuntimeException e) {
               bad = e + " for " + d;
            }
         }
         check(bad.isEmpty(), "quads of " + base + " | " + bad);
      }
   }

   private static void setAll() {
      PLACED.clear();
      BlockState[] mats = materials();
      int i = 0;
      for (ShapeData d : every(Blocks.STONE.defaultBlockState())) {
         BlockPos p = new BlockPos(X + i % 18 * 2, Y + i / 324 * 2, Z + i / 18 % 18 * 2);
         ShapeData o = new ShapeData(d.shape(), d.side(), d.turn(), 0, 0, mats[(i + i / 24) % mats.length], null, d.extra());
         put(p, o);
         PLACED.put(p, o);
         ItemStack pick = picked(p);
         check(same(pick, ShapeItems.fromData(o, ShapeBlock.hasLight(o))), "pick block: " + o + " gives " + pick);
         i++;
      }
   }

   private static void compareAll() {
      int there = 0;
      for (Map.Entry<BlockPos, ShapeData> e : PLACED.entrySet()) {
         ShapeData d = data(mc.level, e.getKey());
         there += d == null ? 0 : 1;
         check(e.getValue().equals(d), "on the client: " + e.getValue() + " is " + d);
         ShapeModels.RenderKey key = ShapeModels.key(mc.level, e.getKey(), null);
         check(key != null && !quads(key).isEmpty(), "nothing to draw: " + e.getValue());
      }
      check(there == PLACED.size(), "shapes on the client: " + there + " of " + PLACED.size());
   }

   // ---- placing and breaking like a player

   private static void placing() {
      sp.setGameMode(GameType.SURVIVAL);
      sp.setPos(X + 5.5, Y, Z + 2.5);
      BlockPos at = new BlockPos(X + 5, Y + 2, Z + 6);
      double[][] spots = {{0.5, 0.5}, {0.1, 0.45}, {0.9, 0.8}, {0.3, 0.05}};
      BlockState[] mats = {Blocks.OAK_PLANKS.defaultBlockState(), Blocks.GLOWSTONE.defaultBlockState(), Blocks.DIRT.defaultBlockState(), Blocks.WOOL.white().defaultBlockState()};
      int n = 0;
      List<Integer> shapes = shapes();
      for (int shape : shapes) {
         for (Direction side : Direction.values()) {
            for (double[] spot : spots) {
               n++;
               BlockPos on = at.relative(side.getOpposite());
               boolean onShape = n % 3 == 0, sneak = n % 2 == 0, creative = n % 7 == 0;
               InteractionHand hand = n % 5 == 0 ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
               level.setBlock(at, Blocks.AIR.defaultBlockState(), 2);
               if (onShape) {
                  put(on, new ShapeData(shapes.get(n % shapes.size()), n / 4 % 6, n % 4, 0, 0, Blocks.STONE.defaultBlockState(), null, ""));
               } else {
                  level.setBlock(on, Blocks.STONE.defaultBlockState(), 2);
               }
               ShapeData under = data(level, on);
               sp.setGameMode(creative ? GameType.CREATIVE : GameType.SURVIVAL);
               sp.setShiftKeyDown(sneak);
               sp.setYRot(n * 37 % 360);
               sp.setXRot(n * 11 % 180 - 90);
               BlockState mat = mats[n % mats.length];
               int count = n % 4 == 0 ? 1 : 3;
               ItemStack sawn = ShapeItems.shape(shape, mat, count, mat.getLightEmission() > 0), one = sawn.copy();
               sp.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
               sp.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
               sp.setItemInHand(hand, sawn);
               double a = spot[0], b = spot[1];
               double x = side.getAxis() == Direction.Axis.X ? side.getStepX() > 0 ? 1 : 0 : a, y = side.getAxis() == Direction.Axis.Y ? side.getStepY() > 0 ? 1 : 0 : side.getAxis() == Direction.Axis.X ? a : b,
                  z = side.getAxis() == Direction.Axis.Z ? side.getStepZ() > 0 ? 1 : 0 : b;
               String what = "shape " + shape + " of " + mat.getBlock() + " on the " + side + " at " + a + " " + b + (onShape ? " of " + under : "") + (sneak ? " sneaking" : "") + (creative ? " creative" : "");
               boolean placed = use(hand, on, side, x, y, z).consumesAction();
               ShapeData d = data(level, at);
               if (!check(placed && d != null && d.shape() == shape && d.base() == mat, "not placed: " + what + " " + placed + " " + d)) {
                  continue;
               }
               int left = sp.getItemInHand(hand).getCount();
               check(left == (creative ? count : count - 1), "items left after placing: " + left + " of " + count + " " + what);
               check(level.getBlockState(at).getValue(ShapeBlock.GLOW) == mat.getLightEmission() > 0, "light of " + what);
               check(!onShape || under.equals(data(level, on)), "the shape it was placed on changed: " + what);
               collect(new AABB(at).inflate(4));
               sp.gameMode.destroyBlock(at);
               List<ItemStack> drops = collect(new AABB(at).inflate(4));
               check(level.getBlockState(at).isAir(), "not broken: " + what);
               check(creative ? drops.isEmpty() : drops.size() == 1 && drops.get(0).getCount() == 1 && same(drops.get(0), one), "drops do not stack with the sawn item: " + what + " " + drops);
            }
         }
      }
      sp.setShiftKeyDown(false);
      clear(at.offset(-2, -2, -2), at.offset(2, 2, 2));
   }

   private static void places() {
      sp.setGameMode(GameType.SURVIVAL);
      InteractionHand main = InteractionHand.MAIN_HAND;
      BlockState planks = Blocks.OAK_PLANKS.defaultBlockState();
      BlockPos floor = new BlockPos(X + 5, Y - 1, Z + 6), at = floor.above();
      ItemStack[] kinds = {ShapeItems.shape(91, planks, 4, false), Detail.stack(8, planks, 4)};
      for (ItemStack kind : kinds) {
         String what = kind.getHoverName().getString();
         // into water, and the water is back when it is broken
         sp.setPos(X + 5.5, Y, Z + 2.5);
         level.setBlock(at, Blocks.WATER.defaultBlockState(), 3);
         sp.setItemInHand(main, kind.copy());
         use(main, floor, Direction.UP, 0.5, 1.0, 0.5);
         check(data(level, at) != null && level.getBlockState(at).getValue(ShapeBlock.WATERLOGGED) && sp.getMainHandItem().getCount() == 3, "into water: " + what + " " + level.getBlockState(at));
         sp.gameMode.destroyBlock(at);
         check(level.getFluidState(at).isSource(), "water after breaking: " + what + " " + level.getBlockState(at));
         clear(at, at);
         // top and bottom of the world
         int top = level.getHeight() + Y - 4 - 1;
         for (int y = top - 2; y <= top + 2; y++) {
            if (level.isOutsideBuildHeight(new BlockPos(0, y + 1, 0)) && !level.isOutsideBuildHeight(new BlockPos(0, y, 0))) {
               BlockPos roof = new BlockPos(X + 5, y, Z + 6);
               sp.setPos(X + 5.5, y, Z + 2.5);
               level.setBlock(roof, Blocks.STONE.defaultBlockState(), 2);
               sp.setItemInHand(main, kind.copy());
               use(main, roof, Direction.UP, 0.5, 1.0, 0.5);
               check(sp.getMainHandItem().getCount() == 4, "placed above the top of the world: " + what);
               level.setBlock(roof, Blocks.AIR.defaultBlockState(), 2);
               level.setBlock(roof.below(), Blocks.STONE.defaultBlockState(), 2);
               use(main, roof.below(), Direction.UP, 0.5, 1.0, 0.5);
               check(sp.getMainHandItem().getCount() == 3 && data(level, roof) != null, "placed right at the top of the world: " + what);
               clear(roof.below(), roof);
            }
         }
         // where somebody stands
         sp.setPos(X + 5.5, Y, Z + 6.5);
         sp.setItemInHand(main, kind.copy());
         use(main, floor, Direction.UP, 0.5, 1.0, 0.5);
         check(data(level, at) == null && sp.getMainHandItem().getCount() == 4, "placed into the player: " + what);
         // a layer of snow and grass get out of the way, deep snow does not
         sp.setPos(X + 5.5, Y, Z + 2.5);
         level.setBlock(at, Blocks.SNOW.defaultBlockState().setValue(net.minecraft.world.level.block.SnowLayerBlock.LAYERS, 4), 2);
         sp.setItemInHand(main, kind.copy());
         use(main, at, Direction.UP, 0.5, 0.375, 0.5);
         check(level.getBlockState(at).is(Blocks.SNOW), "deep snow is gone: " + what);
         clear(at, at.above());
      }
      // another piece into a block with room in it, right where the player is
      BlockPos p = at;
      put(p, new ShapeData(202, 0, 0, 0, 0, planks, null, "0,0,0,16,2,16,0"));
      sp.setPos(X + 5.5, Y + 0.125, Z + 6.5);
      sp.setItemInHand(main, Detail.stack(8, planks, 4));
      use(main, p, Direction.UP, 0.5, 0.125, 0.5);
      check(sp.getMainHandItem().getCount() == 4 && data(level, p).extra().equals("0,0,0,16,2,16,0"), "a piece is added inside the player: " + data(level, p).extra());
      clear(p, p);
      // nobody but who may build
      sp.setGameMode(GameType.ADVENTURE);
      sp.setPos(X + 5.5, Y, Z + 2.5);
      ShapeData was = new ShapeData(91, 0, 1, 0, 0, planks, null, "", Panels.NONE.with(1, Blocks.STONE.defaultBlockState()));
      for (ItemStack tool : new ItemStack[]{kinds[0], kinds[1], new ItemStack(GtnhArch.HAMMER.get()), new ItemStack(GtnhArch.CHISEL.get()), new ItemStack(GtnhArch.GLOWBRUSH.get()),
         ShapeItems.cladding(Blocks.GLOWSTONE.defaultBlockState(), 3)}) {
         put(p, was);
         BlockState state = level.getBlockState(p);
         sp.setItemInHand(main, tool.copy());
         use(main, p, Direction.UP, 0.5, 1.0, 0.5);
         check(was.equals(data(level, p)) && level.getBlockState(p) == state && level.getBlockState(p.above()).isAir() && sp.getMainHandItem().getCount() == tool.getCount(),
            "adventure mode: " + tool + " works on " + data(level, p));
         clear(p, p.above());
      }
      sp.setGameMode(GameType.SURVIVAL);
   }

   private static String neighbours(BlockPos p) {
      String bad = "";
      for (Direction d : Direction.values()) {
         BlockPos n = p.relative(d);
         BlockState is = level.getBlockState(n);
         if (is.is(GtnhArch.SHAPE.get())) {
            continue;
         }
         BlockState should = Block.updateFromNeighbourShapes(is, level, n);
         if (is != should) {
            bad += " " + d + ": " + is + " should be " + should;
         }
      }
      return bad;
   }

   /** fences, panes, walls and torches next to a shape follow what it looks like, when it is placed, turned and worked on */
   private static void beside() {
      sp.setGameMode(GameType.SURVIVAL);
      sp.setPos(X + 5.5, Y, Z + 2.5);
      InteractionHand main = InteractionHand.MAIN_HAND;
      BlockPos p = new BlockPos(X + 5, Y + 1, Z + 8);
      for (int shape : shapes()) {
         for (int turned = 0; turned < 4; turned++) {
            clear(p.offset(-1, -1, -1), p.offset(1, 1, 1));
            level.setBlock(p.below(), Blocks.STONE.defaultBlockState(), 2);
            level.setBlock(p.north(), Blocks.OAK_FENCE.defaultBlockState(), 3);
            level.setBlock(p.south(), Blocks.GLASS_PANE.defaultBlockState(), 3);
            level.setBlock(p.west(), Blocks.COBBLESTONE_WALL.defaultBlockState(), 3);
            level.setBlock(p.east(), Blocks.OAK_FENCE.defaultBlockState(), 3);
            sp.setItemInHand(main, ShapeItems.shape(shape, Blocks.OAK_PLANKS.defaultBlockState(), 1, false));
            double[][] spot = {{0.5, 0.1}, {0.9, 0.5}, {0.5, 0.9}, {0.1, 0.5}};
            use(main, p.below(), Direction.UP, spot[turned][0], 1.0, spot[turned][1]);
            ShapeData d = data(level, p);
            if (!check(d != null, "not placed between fences: " + shape)) {
               continue;
            }
            check(neighbours(p).isEmpty(), "blocks beside a placed shape: " + d + neighbours(p));
            for (int hits = 0; hits < 5; hits++) {
               sp.setItemInHand(main, new ItemStack(GtnhArch.HAMMER.get()));
               sp.setShiftKeyDown(hits > 2);
               use(main, p, Direction.UP, 0.5, 1.0, 0.5);
               check(neighbours(p).isEmpty(), "blocks beside a hammered shape: " + data(level, p) + neighbours(p));
            }
            sp.setShiftKeyDown(false);
         }
      }
      // a torch, a rail and a ladder on a full block that is then something else
      for (int shape : shapes()) {
         clear(p.offset(-1, -1, -1), p.offset(1, 1, 1));
         put(p, new ShapeData(202, 0, 0, 0, 0, Blocks.STONE.defaultBlockState(), null, "0,0,0,16,8,16,0,0,8,0,16,16,16,0"));
         level.setBlock(p.above(), (shape % 2 == 0 ? Blocks.TORCH : Blocks.RAIL).defaultBlockState(), 3);
         level.setBlock(p.north(), Blocks.LADDER.defaultBlockState(), 3);
         level.setBlock(p.south(), Blocks.WALL_TORCH.defaultBlockState().setValue(net.minecraft.world.level.block.WallTorchBlock.FACING, Direction.SOUTH), 3);
         ((ShapeBE) level.getBlockEntity(p)).setData(new ShapeData(shape, shape % 6, 0, 0, 0, Blocks.STONE.defaultBlockState(), null, ""));
         check(neighbours(p).isEmpty() && (level.getBlockState(p.above()).isAir() || level.getBlockState(p.above()).canSurvive(level, p.above())),
            "hanging in the air: " + shape + neighbours(p) + " " + level.getBlockState(p.above()));
      }
      // the upper half of a detail block with a torch on it is broken off
      put(p, new ShapeData(202, 0, 0, 0, 0, Blocks.OAK_PLANKS.defaultBlockState(), null, "0,0,0,16,8,16,0,0,8,0,16,16,16,0"));
      level.setBlock(p.above(), Blocks.TORCH.defaultBlockState(), 3);
      sp.setPos(X + 5.5, Y + 0.3, Z + 5.5);
      sp.setYRot(0F);
      sp.setYHeadRot(0F);
      sp.setXRot(0F);
      sp.gameMode.destroyBlock(p);
      check(data(level, p) != null && level.getBlockState(p.above()).isAir(), "a torch hangs over a broken off piece: " + data(level, p) + " " + level.getBlockState(p.above()));
      clear(p.offset(-1, -1, -1), p.offset(1, 1, 1));
      level.setBlock(p.below(), Blocks.AIR.defaultBlockState(), 3);
   }

   // ---- detail blocks

   private static double boxes(int[] b) {
      double v = 0;
      for (int i = 0; i + 6 < b.length; i += 7) {
         v += (b[i + 3] - b[i]) * (b[i + 4] - b[i + 1]) * (b[i + 5] - b[i + 2]);
      }
      return v;
   }

   private static double held() {
      double v = 0;
      for (int i = 0; i < sp.getInventory().getContainerSize(); i++) {
         ItemStack s = sp.getInventory().getItem(i);
         if (s.is(GtnhArch.SHAPE_ITEM.get())) {
            v += s.getCount() * boxes(CarpGen.parse(ShapeItems.dataOf(s).extra()));
         }
      }
      for (ItemStack s : collect(new AABB(sp.blockPosition()).inflate(12))) {
         if (s.is(GtnhArch.SHAPE_ITEM.get())) {
            v += s.getCount() * boxes(CarpGen.parse(ShapeItems.dataOf(s).extra()));
         }
      }
      return v;
   }

   private static void pieces() {
      sp.setGameMode(GameType.SURVIVAL);
      InteractionHand main = InteractionHand.MAIN_HAND;
      BlockPos p = new BlockPos(X + 5, Y + 1, Z + 8);
      BlockState[] mats = {Blocks.OAK_PLANKS.defaultBlockState(), Blocks.GLOWSTONE.defaultBlockState(), Blocks.WOOL.white().defaultBlockState()};
      for (int round = 0; round < 60; round++) {
         clear(p.offset(-2, -1, -2), p.offset(2, 2, 2));
         sp.getInventory().clearContent();
         level.setBlock(p.below(), Blocks.STONE.defaultBlockState(), 3);
         double inBlock = 0;
         for (int i = 0; i < 40; i++) {
            sp.setPos(X + 5.5 + (RND.nextDouble() - 0.5) * 4, Y + RND.nextDouble() * 2, Z + 4.7);
            sp.getInventory().clearContent();
            collect(new AABB(p).inflate(12));
            ShapeData before = data(level, p);
            if (RND.nextInt(3) > 0 || before == null) {
               int code = Detail.ENTRIES[RND.nextInt(Detail.ENTRIES.length)];
               BlockState mat = mats[RND.nextInt(mats.length)];
               sp.setItemInHand(main, Detail.stack(code, mat, 1));
               double had = held() + inBlock;
               Direction side = Direction.values()[RND.nextInt(6)];
               double[] h = {RND.nextInt(17) / 16.0, RND.nextInt(17) / 16.0, RND.nextInt(17) / 16.0};
               boolean ground = before == null;
               if (ground) {
                  use(main, p.below(), Direction.UP, h[0] * 0.98 + 0.01, 1.0, h[2] * 0.98 + 0.01);
               } else {
                  use(main, p, side, h[0], h[1], h[2]);
               }
               ShapeData d = data(level, p);
               // the piece went next to the block: start over
               boolean beside = false;
               for (Direction to : Direction.values()) {
                  beside |= to != Direction.DOWN && data(level, p.relative(to)) != null;
               }
               if (beside) {
                  for (Direction to : Direction.values()) {
                     if (to != Direction.DOWN) {
                        level.setBlock(p.relative(to), Blocks.AIR.defaultBlockState(), 2);
                     }
                  }
                  check(before == null || before.equals(d), "a piece placed beside a detail block changed it: " + before + " " + d);
                  continue;
               }
               inBlock = d == null ? 0 : boxes(CarpGen.parse(d.extra()));
               double now = held() + inBlock;
               check(now <= had + 0.5, "detail pieces out of nothing: " + had + " became " + now + " adding " + Detail.name(code) + " to " + before);
            } else {
               double was = inBlock;
               sp.setItemInHand(main, ItemStack.EMPTY);
               Vec3 eye = sp.getEyePosition(), to = new Vec3(p.getX() + RND.nextDouble(), p.getY() + RND.nextDouble(), p.getZ() + RND.nextDouble()).subtract(eye);
               sp.setYRot((float) (Math.toDegrees(Math.atan2(to.z, to.x)) - 90));
               sp.setYHeadRot(sp.getYRot());
               sp.setXRot((float) -Math.toDegrees(Math.atan2(to.y, Math.hypot(to.x, to.z))));
               sp.gameMode.destroyBlock(p);
               ShapeData d = data(level, p);
               inBlock = d == null ? 0 : boxes(CarpGen.parse(d.extra()));
               double got = held();
               check(Math.abs(got + inBlock - was) < 0.5, "broken off pieces: " + was + " became " + inBlock + " and " + got + " in hand, of " + before);
            }
            ShapeData d = data(level, p);
            if (d != null) {
               int[] b = CarpGen.parse(d.extra());
               boolean sane = b.length % 7 == 0 && b.length > 0, cross = false;
               for (int k = 0; sane && k < b.length; k += 7) {
                  sane = b[k] >= 0 && b[k + 1] >= 0 && b[k + 2] >= 0 && b[k + 3] <= 16 && b[k + 4] <= 16 && b[k + 5] <= 16 && b[k] < b[k + 3] && b[k + 1] < b[k + 4] && b[k + 2] < b[k + 5]
                     && (b[k + 6] == 0 || b[k + 6] == 1 && d.sec() != null);
                  for (int l = 0; l < k; l += 7) {
                     cross |= b[k] < b[l + 3] && b[k + 3] > b[l] && b[k + 1] < b[l + 4] && b[k + 4] > b[l + 1] && b[k + 2] < b[l + 5] && b[k + 5] > b[l + 2];
                  }
               }
               check(sane && !cross, "pieces of a detail block: " + d);
               check(level.getBlockState(p).getValue(ShapeBlock.GLOW) == ShapeBlock.hasLight(d), "light of a detail block: " + level.getBlockState(p) + " " + d);
            }
         }
      }
      clear(p.offset(-2, -1, -2), p.offset(2, 2, 2));
      sp.getInventory().clearContent();
   }

   /** a block out of 512 nooks must not stop the game every time one is added */
   private static void fullDetail() {
      StringBuilder b = new StringBuilder();
      for (int i = 0; i < 512; i++) {
         int x = i % 8 * 2, y = i / 8 % 8 * 2, z = i / 64 * 2;
         b.append(i == 0 ? "" : ",").append(x + "," + y + "," + z + "," + (x + 2) + "," + (y + 2) + "," + (z + 2) + "," + (x + y + z) / 2 % 2);
      }
      BlockPos p = new BlockPos(X + 5, Y + 1, Z + 8);
      put(p, new ShapeData(202, 0, 0, 0, 0, Blocks.STONE.defaultBlockState(), Blocks.OAK_PLANKS.defaultBlockState(), b.toString()));
      // and one with every other one missing, which cannot be put together
      StringBuilder c = new StringBuilder();
      for (int i = 0; i < 512; i++) {
         int x = i % 8 * 2, y = i / 8 % 8 * 2, z = i / 64 * 2;
         if ((x + y + z) / 2 % 2 == 0) {
            c.append(c.length() == 0 ? "" : ",").append(x + "," + y + "," + z + "," + (x + 2) + "," + (y + 2) + "," + (z + 2) + ",0");
         }
      }
      for (String extra : new String[]{b.toString(), c.toString()}) {
         ShapeData d = new ShapeData(202, 0, 0, 0, 0, Blocks.STONE.defaultBlockState(), Blocks.OAK_PLANKS.defaultBlockState(), extra);
         long t = System.nanoTime();
         VoxelShape s = ShapeBlock.shapeFor(d);
         long ms = (System.nanoTime() - t) / 1000000L;
         check(ms < 50, "outline of " + (CarpGen.parse(extra).length / 7) + " nooks takes " + ms + " ms");
         check(Math.abs(volume(s) * 4096 - boxes(CarpGen.parse(extra))) < 1, "outline of many nooks: " + volume(s));
         t = System.nanoTime();
         Geometry.mesh(new Geometry.Key(202, 0, 0, 0, 0, extra));
         ms = (System.nanoTime() - t) / 1000000L;
         check(ms < 100, "mesh of " + (CarpGen.parse(extra).length / 7) + " nooks takes " + ms + " ms");
      }
      clear(p, p);
   }

   // ---- sawbench

   /** what a stack is worth in blocks */
   private static double worth(ItemStack s) {
      if (s.isEmpty()) {
         return 0;
      }
      if (s.is(GtnhArch.CLADDING.get())) {
         return s.getCount() * (double) ShapeTable.USED[60] / ShapeTable.MADE[60];
      }
      if (s.is(GtnhArch.SHAPE_ITEM.get())) {
         int code = Detail.codeOf(s), shape = ShapeItems.shapeOf(s);
         return s.getCount() * (code >= 0 ? 1.0 / Detail.made(code) : (double) ShapeTable.USED[shape] / ShapeTable.MADE[shape]);
      }
      return s.getCount() * (s.getItem() instanceof net.minecraft.world.item.BlockItem b && b.getBlock() instanceof SlabBlock ? 0.5 : 1.0);
   }

   private static double worth(net.minecraft.world.Container c) {
      double v = 0;
      for (int i = 0; i < c.getContainerSize(); i++) {
         v += worth(c.getItem(i));
      }
      return v;
   }

   private static void bench() {
      sp.setGameMode(GameType.SURVIVAL);
      sp.setPos(X + 5.5, Y, Z + 2.5);
      BlockPos p = new BlockPos(X + 5, Y, Z + 5);
      ItemStack[] stuff = {new ItemStack(Blocks.OAK_PLANKS, 64), new ItemStack(Blocks.OAK_PLANKS, 5), new ItemStack(Blocks.OAK_SLAB, 63), new ItemStack(Blocks.GLASS, 33), new ItemStack(Items.STICK, 64),
         new ItemStack(Items.SNOWBALL, 16), new ItemStack(Blocks.GLOWSTONE, 64), new ItemStack(Blocks.CHEST, 7), new ItemStack(GtnhArch.HAMMER.get()), new ItemStack(Blocks.OAK_SLAB, 1)};
      ContainerInput[] types = {ContainerInput.PICKUP, ContainerInput.PICKUP, ContainerInput.QUICK_MOVE, ContainerInput.SWAP, ContainerInput.THROW, ContainerInput.PICKUP_ALL, ContainerInput.QUICK_CRAFT};
      for (int round = 0; round < 120; round++) {
         level.setBlock(p, GtnhArch.SAWBENCH.get().defaultBlockState(), 3);
         SawbenchBE be = (SawbenchBE) level.getBlockEntity(p);
         Inventory inv = sp.getInventory();
         inv.clearContent();
         collect(new AABB(p).inflate(12));
         for (int i = 0; i < 36; i++) {
            // some rounds with a full inventory
            if (round % 3 == 0 || RND.nextInt(4) == 0) {
               inv.setItem(i, stuff[RND.nextInt(stuff.length)].copy());
            }
         }
         SimpleInventory other = new SimpleInventory();
         SawbenchMenu[] menus = {(SawbenchMenu) be.createMenu(1, inv, sp), (SawbenchMenu) be.createMenu(2, other, sp)};
         double want = worth(inv), dropped = 0;
         StringBuilder did = new StringBuilder();
         boolean ok = true;
         for (int i = 0; ok && i < 150; i++) {
            SawbenchMenu m = menus[RND.nextInt(4) == 0 ? 1 : 0];
            ItemStack offered = m.getSlot(1).getItem();
            String what;
            if (RND.nextInt(6) == 0) {
               int b = RND.nextBoolean() ? SawbenchMenu.PAGE_BUTTON + RND.nextInt(10) : RND.nextInt(22);
               what = "button " + b;
               m.clickMenuButton(sp, b);
            } else {
               ContainerInput t = types[RND.nextInt(types.length)];
               int slot = RND.nextInt(3) == 0 ? 1 : RND.nextInt(5) == 0 ? 0 : RND.nextInt(38);
               int button = t == ContainerInput.SWAP ? RND.nextInt(10) == 9 ? 40 : RND.nextInt(9) : RND.nextInt(2);
               what = t + " " + slot + " " + button;
               if (t == ContainerInput.QUICK_CRAFT) {
                  m.clicked(-999, net.minecraft.world.inventory.AbstractContainerMenu.getQuickcraftMask(0, button), t, sp);
                  for (int k = 0; k < 4; k++) {
                     m.clicked(RND.nextInt(38), net.minecraft.world.inventory.AbstractContainerMenu.getQuickcraftMask(1, button), t, sp);
                  }
                  m.clicked(-999, net.minecraft.world.inventory.AbstractContainerMenu.getQuickcraftMask(2, button), t, sp);
               } else {
                  m.clicked(t == ContainerInput.PICKUP && RND.nextInt(20) == 0 ? -999 : slot, button, t, sp);
               }
            }
            did.append(m == menus[0] ? "" : " other:").append(" ").append(what).append(";");
            for (ItemStack s : collect(new AABB(sp.blockPosition()).inflate(12))) {
               dropped += worth(s);
            }
            double now = worth(inv) + worth(other) + worth(be.material) + worth(menus[0].getCarried()) + worth(menus[1].getCarried()) + dropped;
            ok = check(Math.abs(now - want) < 1.0E-6, "sawbench: " + want + " blocks became " + now + " after " + did.substring(Math.max(0, did.length() - 120)) + " offered " + offered);
            // what a menu shows is what can be had
            for (SawbenchMenu each : menus) {
               each.broadcastChanges();
               ItemStack r = each.getSlot(1).getItem();
               check(r.isEmpty() || each.getSlot(0).getItem().getCount() >= each.materialMultiple(), "sawbench shows something it cannot make: " + r + " of " + each.getSlot(0).getItem());
            }
         }
         // the bench is broken while it is open
         for (SawbenchMenu m : menus) {
            ItemStack carried = m.getCarried();
            m.setCarried(ItemStack.EMPTY);
            dropped += worth(carried);
         }
         if (round % 2 == 0) {
            level.destroyBlock(p, false);
         } else {
            level.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
         }
         check(!menus[0].stillValid(sp) && !menus[1].stillValid(sp), "menu of a broken sawbench");
         double out = 0;
         for (ItemStack s : collect(new AABB(p).inflate(12))) {
            out += worth(s);
         }
         check(!ok || Math.abs(worth(inv) + worth(other) + dropped + out - want) < 1.0E-6, "broken sawbench: " + want + " became " + (worth(inv) + worth(other) + dropped + out));
      }
      sp.getInventory().clearContent();
   }

   /** a second player's pockets */
   private static final class SimpleInventory extends Inventory {
      SimpleInventory() {
         super(sp, new net.minecraft.world.entity.EntityEquipment());
      }
   }

   // ---- tools

   private static int panels(ShapeData d) {
      int n = 0;
      for (int i = 0; i < 6; i++) {
         n += d.panels().get(i) == null ? 0 : 1;
      }
      return n;
   }

   private static void tools() {
      InteractionHand main = InteractionHand.MAIN_HAND;
      sp.setPos(X + 5.5, Y, Z + 2.5);
      BlockPos p = new BlockPos(X + 5, Y + 1, Z + 6);
      BlockState[] mats = {Blocks.STONE.defaultBlockState(), Blocks.GLOWSTONE.defaultBlockState(), Blocks.OAK_PLANKS.defaultBlockState(), Blocks.GLASS.defaultBlockState()};
      List<ShapeData> start = new ArrayList<>();
      for (int s : shapes()) {
         start.add(new ShapeData(s, s % 6, s % 4, 0, 0, mats[s % 4], null, ""));
      }
      start.add(new ShapeData(200, 0, 0, 0, 0, mats[0], null, "17"));
      start.add(new ShapeData(201, 0, 0, 0, 0, mats[0], null, "" + (2 << 18 | 5 << 13 | 9 << 8 | 14 << 3 | 1)));
      start.add(new ShapeData(202, 0, 0, 0, 0, mats[0], mats[2], "0,0,0,8,16,16,0,8,0,0,16,16,16,1"));
      start.add(new ShapeData(91, 0, 0, 0, 0, mats[0], mats[1], ""));
      for (ShapeData s : start) {
         put(p, s);
         put(p.east(), new ShapeData(0, 0, s.turn(), 0, 0, mats[0], null, ""));
         int used = 0, back = 0, sec = s.sec() == null ? 0 : 1;
         StringBuilder did = new StringBuilder();
         for (int i = 0; i < 60; i++) {
            boolean creative = false;
            sp.setGameMode(GameType.SURVIVAL);
            sp.setShiftKeyDown(RND.nextBoolean());
            int tool = RND.nextInt(5);
            BlockState mat = mats[RND.nextInt(4)];
            ItemStack with = switch (tool) {
               case 0 -> new ItemStack(GtnhArch.HAMMER.get());
               case 1 -> new ItemStack(GtnhArch.CHISEL.get());
               case 2 -> new ItemStack(GtnhArch.GLOWBRUSH.get());
               default -> ShapeItems.cladding(mat, 2);
            };
            sp.setItemInHand(main, with.copy());
            Direction side = Direction.values()[RND.nextInt(6)];
            double x = RND.nextDouble(), y = RND.nextDouble(), z = RND.nextDouble();
            ShapeData before = data(level, p);
            use(main, p, side, side == Direction.EAST ? 1 : side == Direction.WEST ? 0 : x, side == Direction.UP ? 1 : side == Direction.DOWN ? 0 : y, side == Direction.SOUTH ? 1 : side == Direction.NORTH ? 0 : z);
            did.append(" ").append(with.getItem()).append(sp.isShiftKeyDown() ? "(sneaking)" : "").append(" ").append(side);
            ShapeData d = data(level, p);
            if (!check(d != null && d.shape() == s.shape() && d.base() == s.base() && d.extra().equals(s.extra()), "tools changed the shape: " + s + " to " + d + " with" + did)) {
               break;
            }
            check(d.side() >= 0 && d.side() < 6 && d.turn() >= 0 && d.turn() < 4 && d.disc() >= 0 && d.disc() < 64, "tools left the range: " + d);
            if (tool > 2) {
               used += 2 - sp.getMainHandItem().getCount();
            } else {
               check(sp.getMainHandItem().getCount() == 1, "tool used up: " + with);
               check(tool == 1 || panels(d) == panels(before), "panels fell off: " + before + " " + d);
            }
            for (ItemStack e : collect(new AABB(p).inflate(4))) {
               back += e.getCount();
            }
            int on = panels(d) + (d.sec() == null || d.shape() == 202 ? 0 : 1);
            check(used + (s.shape() == 202 ? 0 : sec) == back + on, "face panels lost or won: " + used + " used, " + back + " back, " + on + " on " + d);
            CompoundTag tag = save((ShapeBE) level.getBlockEntity(p));
            check(d.equals(ShapeBE.readData(tag, level.getBlockState(p))), "saved after tools: " + d);
            BlockState st = level.getBlockState(p);
            if (tool == 2) {
               check(st.getValue(ShapeBlock.GLOW) != sp.isShiftKeyDown(), "glow brush: " + st);
               check(level.getLightEngine() != null && st.getLightEmission() == (st.getValue(ShapeBlock.GLOW) ? 15 : 0), "light after the glow brush: " + st);
            }
         }
         // what falls out of it is the same shape again
         ShapeData last = data(level, p);
         List<ItemStack> drops = Block.getDrops(level.getBlockState(p), level, p, level.getBlockEntity(p), null, ItemStack.EMPTY);
         ShapeData again = drops.size() == 1 ? ShapeItems.dataOf(drops.get(0)) : null;
         check(again != null && again.equals(last.upright()), "drop after tools: " + last + " " + again);
         sp.setShiftKeyDown(false);
         clear(p, p.east());
      }
   }

   // ---- the world around

   private static final BlockPos BOOM = new BlockPos(X + 20, Y, Z + 10), PUSH = new BlockPos(X + 5, Y, Z + 20);

   private static void around() {
      sp.setGameMode(GameType.CREATIVE);
      sp.setPos(X + 5.5, Y + 8, Z + 2.5);
      // an explosion: what is gone lies around, once
      int n = 0;
      for (BlockPos p : BlockPos.betweenClosed(BOOM.offset(-2, 0, -2), BOOM.offset(2, 2, 2))) {
         put(p.immutable(), new ShapeData(91, 0, n++ % 4, 0, 0, Blocks.OAK_PLANKS.defaultBlockState(), null, ""));
      }
      level.setBlock(BOOM.above(), Blocks.AIR.defaultBlockState(), 2);
      explode(new Vec3(BOOM.getX() + 0.5, BOOM.getY() + 1.5, BOOM.getZ() + 0.5), 4F);
      int left = 0, drops = 0;
      for (BlockPos p : BlockPos.betweenClosed(BOOM.offset(-2, 0, -2), BOOM.offset(2, 2, 2))) {
         left += data(level, p) == null ? 0 : 1;
      }
      for (ItemStack s : collect(new AABB(BOOM).inflate(20))) {
         if (s.is(GtnhArch.SHAPE_ITEM.get())) {
            drops += s.getCount();
            check(same(s.copyWithCount(1), ShapeItems.shape(91, Blocks.OAK_PLANKS.defaultBlockState(), 1, false)), "blown up: " + s);
         }
      }
      check(drops <= n - 1 - left, "an explosion made shapes: " + n + " there, " + left + " left, " + drops + " dropped");
      check(drops > 0, "an explosion drops nothing: " + left + " left");
      clear(BOOM.offset(-4, 0, -4), BOOM.offset(4, 4, 4));
      // pistons leave it alone
      level.setBlock(PUSH, Blocks.PISTON.defaultBlockState().setValue(net.minecraft.world.level.block.DirectionalBlock.FACING, Direction.EAST), 3);
      put(PUSH.east(), new ShapeData(91, 0, 2, 0, 0, Blocks.OAK_PLANKS.defaultBlockState(), null, ""));
      level.setBlock(PUSH.west(), Blocks.REDSTONE_BLOCK.defaultBlockState(), 3);
      level.setBlock(PUSH.south(2), Blocks.STICKY_PISTON.defaultBlockState().setValue(net.minecraft.world.level.block.DirectionalBlock.FACING, Direction.EAST), 3);
      put(PUSH.south(2).east(2), new ShapeData(91, 0, 3, 0, 0, Blocks.OAK_PLANKS.defaultBlockState(), null, ""));
      level.setBlock(PUSH.south(2).west(), Blocks.REDSTONE_BLOCK.defaultBlockState(), 3);
      // sand falls on it, water runs past it, fire burns next to it
      put(PUSH.south(5), new ShapeData(91, 0, 1, 0, 0, Blocks.OAK_PLANKS.defaultBlockState(), null, ""));
      level.setBlock(PUSH.south(5).above(4), Blocks.SAND.defaultBlockState(), 3);
      put(PUSH.south(8), new ShapeData(91, 0, 1, 0, 0, Blocks.OAK_PLANKS.defaultBlockState(), null, ""));
      level.setBlock(PUSH.south(8).east(2), Blocks.WATER.defaultBlockState(), 3);
      put(PUSH.south(14), new ShapeData(91, 0, 1, 0, 0, Blocks.OAK_PLANKS.defaultBlockState(), null, ""));
      level.setBlock(PUSH.south(14).east(), Blocks.FIRE.defaultBlockState(), 3);
      // light of a shape, right away and after the brush
      put(PUSH.south(17), new ShapeData(91, 0, 1, 0, 0, Blocks.GLOWSTONE.defaultBlockState(), null, ""));
      put(PUSH.south(17).east(40), new ShapeData(91, 0, 1, 0, 0, Blocks.GLOWSTONE.defaultBlockState(), null, ""));
      sp.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(GtnhArch.GLOWBRUSH.get()));
      sp.setShiftKeyDown(true);
      use(InteractionHand.MAIN_HAND, PUSH.south(17).east(40), Direction.UP, 0.5, 1, 0.5);
      sp.setShiftKeyDown(false);
   }

   private static void aroundLater() {
      ShapeData d = data(level, PUSH.east());
      check(d != null && d.turn() == 2 && d.shape() == 91, "a piston pushed a shape: " + d);
      d = data(level, PUSH.south(2).east(2));
      check(d != null && d.turn() == 3, "a sticky piston took a shape: " + d);
      d = data(level, PUSH.south(5));
      check(d != null && d.turn() == 1, "sand fell on a shape: " + d);
      d = data(level, PUSH.south(8));
      check(d != null && d.turn() == 1, "water washed a shape away: " + d);
      d = data(level, PUSH.south(14));
      check(d != null, "a shape burnt");
      int lit = level.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, PUSH.south(17).above(2)), off = level.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, PUSH.south(17).east(40).above(2));
      check(lit == 13 && off == 0, "light over a glowing shape " + lit + ", over one brushed off " + off);
      clear(PUSH.offset(-2, 0, -2), PUSH.offset(8, 5, 18));
      clear(PUSH.south(17).east(40), PUSH.south(17).east(40));
      level.getEntitiesOfClass(net.minecraft.world.entity.Entity.class, new AABB(PUSH).inflate(40), e -> !(e instanceof ServerPlayer)).forEach(e -> e.discard());
   }

   private static String at(BlockPos p) {
      return p.getX() + " " + p.getY() + " " + p.getZ();
   }

   private static void commands() {
      BlockPos a = new BlockPos(X, Y, Z + 10), b = a.offset(4, 1, 4), to = a.offset(8, 0, 0);
      Map<BlockPos, ShapeData> was = new LinkedHashMap<>();
      int n = 0;
      List<ShapeData> every = every(Blocks.OAK_PLANKS.defaultBlockState());
      for (BlockPos p : BlockPos.betweenClosed(a, b)) {
         ShapeData d = every.get(RND.nextInt(every.size()));
         put(p.immutable(), d);
         level.setBlock(p, level.getBlockState(p).rotate(net.minecraft.world.level.block.Rotation.values()[n++ % 4]), 3);
         was.put(p.immutable(), data(level, p));
      }
      cmd("clone " + at(a) + " " + at(b) + " " + at(to));
      for (Map.Entry<BlockPos, ShapeData> e : was.entrySet()) {
         check(e.getValue().equals(data(level, e.getKey().offset(8, 0, 0))), "/clone: " + e.getValue() + " became " + data(level, e.getKey().offset(8, 0, 0)));
      }
      cmd("clone " + at(to) + " " + at(to.offset(4, 1, 4)) + " " + at(to.offset(0, 4, 0)) + " replace move");
      for (Map.Entry<BlockPos, ShapeData> e : was.entrySet()) {
         BlockPos gone = e.getKey().offset(8, 0, 0);
         check(e.getValue().equals(data(level, gone.above(4))) && level.getBlockState(gone).isAir(), "/clone move: " + e.getValue() + " became " + data(level, gone.above(4)));
      }
      // (the game leaves blocks alone that have the same state already)
      cmd("fill " + at(a) + " " + at(b) + " air");
      cmd("fill " + at(a) + " " + at(b) + " gtnh_arch:shape{Shape:91,turn:2b,Base:{Name:\"minecraft:gold_block\",id:\"minecraft:gold_block\"}}");
      for (BlockPos p : was.keySet()) {
         ShapeData d = data(level, p);
         check(d != null && d.shape() == 91 && d.turn() == 2 && d.base().is(Blocks.GOLD_BLOCK), "/fill: " + d);
      }
      cmd("setblock " + at(a) + " gtnh_arch:shape[glow=true]");
      cmd("data merge block " + at(a) + " {Shape:92}");
      check(data(level, a) != null && data(level, a).shape() == 92, "/data: " + data(level, a));
      cmd("fill " + at(a) + " " + at(b) + " air destroy");
      List<ItemStack> drops = collect(new AABB(a).inflate(12));
      check(drops.stream().mapToInt(ItemStack::getCount).sum() == was.size(), "/fill destroy drops " + drops);
      clear(a, to.offset(5, 6, 5));
   }

   // ---- broken data

   private static List<CompoundTag> garbage() {
      List<CompoundTag> out = new ArrayList<>();
      CompoundTag good = new CompoundTag();
      good.putInt("Shape", 91);
      good.put("Base", NbtUtils.writeBlockState(Blocks.OAK_PLANKS.defaultBlockState()));
      out.add(new CompoundTag());
      for (int s : new int[]{-1, Integer.MIN_VALUE, Integer.MAX_VALUE, 29, 57, 60, 116, 117, 199, 200, 201, 202, 203, 1000}) {
         CompoundTag t = good.copy();
         t.putInt("Shape", s);
         out.add(t.copy());
         for (int data : new int[]{-1, 45, 46, 9999, Integer.MIN_VALUE, Integer.MAX_VALUE}) {
            t.putInt("Data", data);
            out.add(t.copy());
         }
      }
      for (int b : new int[]{-128, -1, 6, 127}) {
         CompoundTag t = good.copy();
         t.putByte("side", (byte) b);
         t.putByte("turn", (byte) b);
         t.putByte("offsetX", (byte) b);
         t.putByte("Turned", (byte) b);
         t.putInt("Disconnected", b * 1000);
         out.add(t);
         CompoundTag r = t.copy();
         r.putInt("Shape", 0);
         out.add(r);
      }
      for (int[] boxes : new int[][]{{}, {1}, {0, 0, 0, 16, 16}, {0, 0, 0, 0, 0, 0, 0}, {16, 16, 16, 0, 0, 0, 0}, {0, 0, 0, 16, 16, 16, 9}, {-100, -100, -100, 100, 100, 100, 1},
         {Integer.MIN_VALUE, 0, 0, Integer.MAX_VALUE, 16, 16, 0}, {0, 0, 0, 16, 2, 16, 0, 5, 5}, {20, 20, 20, 30, 30, 30, 0}, {0, 0, 0, 8, 8, 8, 0, 8, 8, 8, 16, 16, 16, 1}}) {
         CompoundTag t = good.copy();
         t.putInt("Shape", 202);
         t.putIntArray("Boxes", boxes);
         out.add(t);
      }
      String[] names = {"minecraft:air", "nomod:nothing", "", "Not A Name!", "minecraft:oak_stairs"};
      for (String name : names) {
         for (String key : new String[]{"Base", "Secondary"}) {
            CompoundTag block = new CompoundTag();
            // the name's key since 26.3 and before
            block.putString("Name", name);
            block.putString("id", name);
            CompoundTag props = new CompoundTag();
            props.putString("facing", "sideways");
            props.putInt("half", 7);
            block.put("Properties", props);
            block.put("properties", props.copy());
            CompoundTag t = good.copy();
            t.put(key, block);
            out.add(t);
            CompoundTag panels = new CompoundTag(), q = good.copy();
            panels.put("1", block.copy());
            panels.put("9", block.copy());
            panels.putInt("2", 5);
            q.put("Panels", panels);
            out.add(q);
         }
      }
      // everything as something else
      for (String key : new String[]{"Shape", "side", "turn", "offsetX", "Disconnected", "Base", "Secondary", "Boxes", "Data", "Panels", "Turned"}) {
         for (int shape : new int[]{91, 202, 200}) {
            CompoundTag t = good.copy(), u, v;
            t.putInt("Shape", shape);
            u = t.copy();
            v = t.copy();
            t.putString(key, "text");
            u.putIntArray(key, new int[]{1, 2, 3});
            v.putDouble(key, Double.NaN);
            out.add(t);
            out.add(u);
            out.add(v);
         }
      }
      return out;
   }

   private static ItemStack garbage(CompoundTag be, int detail) {
      ItemStack s = new ItemStack(GtnhArch.SHAPE_ITEM.get(), 3);
      CompoundTag tag = new CompoundTag();
      tag.put("BlockEntityTag", be.copy());
      if (detail != 0) {
         tag.putInt("Detail", detail);
      }
      StackTag.set(s, tag);
      return s;
   }

   private static void broken() {
      List<CompoundTag> tags = garbage();
      BlockPos from = new BlockPos(X, Y, Z + 4);
      step("broken block entities", false, 40, () -> {
         sp.setGameMode(GameType.CREATIVE);
         sp.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
         sp.connection.teleport(X + 0.5, Y + 8, Z - 4.5, 0F, 35F);
         for (int i = 0; i < tags.size(); i++) {
            BlockPos p = from.offset(i % 18 * 2, 0, i / 18 * 2);
            try {
               level.setBlock(p, GtnhArch.SHAPE.get().defaultBlockState(), 3);
               ShapeBE be = (ShapeBE) level.getBlockEntity(p);
               load(be, tags.get(i).copy());
               level.sendBlockUpdated(p, be.getBlockState(), be.getBlockState(), 3);
               check(!be.data().base().isAir(), "a shape of air: " + tags.get(i));
               VoxelShape s = ShapeBlock.shapeFor(be.data());
               check(!s.isEmpty() && s.bounds().getSize() < 1.01 && s.bounds().minY > -0.01 && s.bounds().maxY < 1.01, "outline of broken data: " + tags.get(i) + " " + (s.isEmpty() ? "" : s.bounds()));
               ShapeData d = be.data();
               load(be, save(be));
               check(d.equals(be.data()), "broken data changes when saved: " + d + " to " + be.data());
               Block.getDrops(be.getBlockState(), level, p, be, null, ItemStack.EMPTY).forEach(x -> x.getHoverName().getString());
               for (net.minecraft.world.level.block.Rotation r : net.minecraft.world.level.block.Rotation.values()) {
                  level.setBlock(p, be.getBlockState().rotate(r).mirror(net.minecraft.world.level.block.Mirror.FRONT_BACK), 3);
                  be.data();
               }
            } catch (RuntimeException e) {
               check(false, "broken data " + e + ": " + tags.get(i));
            }
         }
      });
      step("broken block entities on the client", true, 1, () -> {
         for (int i = 0; i < tags.size(); i++) {
            BlockPos p = from.offset(i % 18 * 2, 0, i / 18 * 2);
            try {
               ShapeModels.RenderKey key = ShapeModels.key(mc.level, p, null);
               check(key != null && !quads(key).isEmpty(), "broken data draws nothing: " + tags.get(i));
            } catch (RuntimeException e) {
               check(false, "broken data drawn " + e + ": " + tags.get(i));
            }
         }
      });
      step("tools on broken block entities", false, 40, () -> {
         for (int i = 0; i < tags.size(); i++) {
            BlockPos p = from.offset(i % 18 * 2, 0, i / 18 * 2);
            for (ItemStack tool : new ItemStack[]{new ItemStack(GtnhArch.HAMMER.get()), new ItemStack(GtnhArch.CHISEL.get()), ShapeItems.cladding(Blocks.STONE.defaultBlockState(), 2), Detail.stack(2, Blocks.STONE.defaultBlockState(), 2)}) {
               try {
                  sp.setItemInHand(InteractionHand.MAIN_HAND, tool);
                  use(InteractionHand.MAIN_HAND, p, Direction.UP, 0.5, 1.0, 0.5);
                  level.setBlock(p.above(), Blocks.AIR.defaultBlockState(), 2);
               } catch (RuntimeException e) {
                  check(false, "tool on broken data " + e + ": " + tags.get(i));
               }
            }
         }
         sp.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
         sp.setGameMode(GameType.SURVIVAL);
         sp.setPos(X + 5.5, Y + 4, Z + 2.5);
         for (int i = 0; i < tags.size(); i++) {
            BlockPos p = from.offset(i % 18 * 2, 0, i / 18 * 2);
            try {
               for (int k = 0; k < 20 && !level.getBlockState(p).isAir(); k++) {
                  sp.gameMode.destroyBlock(p);
               }
               check(level.getBlockState(p).isAir(), "broken data cannot be broken: " + tags.get(i));
            } catch (RuntimeException e) {
               check(false, "breaking broken data " + e + ": " + tags.get(i));
            }
         }
         clear(from, from.offset(36, 2, tags.size() / 18 * 2 + 2));
         sp.setGameMode(GameType.CREATIVE);
         sp.getAbilities().flying = true;
         sp.onUpdateAbilities();
         sp.connection.teleport(X + 5.5, Y + 1, Z + 2.5, 0F, 40F);
      });
      step("broken items", false, 5, () -> {
         BlockPos on = new BlockPos(X + 5, Y - 1, Z + 5), p = on.above();
         for (int i = 0; i < tags.size(); i++) {
            for (int code : new int[]{0, -5, 1, 8, 99, 255, Integer.MAX_VALUE}) {
               ItemStack s = garbage(tags.get(i), code);
               try {
                  s.getHoverName().getString();
                  sp.setItemInHand(InteractionHand.MAIN_HAND, s);
                  use(InteractionHand.MAIN_HAND, on, Direction.UP, 0.3, 1.0, 0.6);
                  if (level.getBlockState(p).is(GtnhArch.SHAPE.get())) {
                     ShapeData d = data(level, p);
                     check(!d.base().isAir() && (d.sec() == null || !d.sec().isAir()), "a shape of air from an item: " + tags.get(i) + " " + d);
                     CompoundTag t = new CompoundTag();
                     ShapeBE.writeData(d, t);
                     check(d.equals(ShapeBE.readData(t)), "from a broken item, changes when saved: " + d + " to " + ShapeBE.readData(t));
                  }
               } catch (RuntimeException e) {
                  check(false, "broken item " + e + ": " + tags.get(i) + " " + code);
               }
               clear(p, p.above());
            }
         }
         // the sawbench takes whatever it finds
         level.setBlock(p, GtnhArch.SAWBENCH.get().defaultBlockState(), 3);
         cmd("data merge block " + at(p) + " {Page:-5,Slots:[I;99,-3,7,1,1,1,1,1,1,1,1,1,1]}");
         cmd("data merge block " + at(p) + " {Page:99,Slots:\"none\"}");
         SawbenchMenu m = (SawbenchMenu) ((SawbenchBE) level.getBlockEntity(p)).createMenu(1, sp.getInventory(), sp);
         m.getSlot(0).set(new ItemStack(Blocks.STONE, 64));
         check(!m.getSlot(1).getItem().isEmpty(), "sawbench with broken data");
         clear(p, p);
      });
      step("broken items on the client", true, 5, () -> {
         for (CompoundTag t : tags) {
            for (int code : new int[]{0, -5, 1, 8, 99, 255, Integer.MAX_VALUE}) {
               try {
                  itemLooks(garbage(t, code));
               } catch (RuntimeException e) {
                  check(false, "broken item shown " + e + ": " + t + " " + code);
               }
            }
         }
         ItemStack panel = new ItemStack(GtnhArch.CLADDING.get());
         itemLooks(panel);
         itemLooks(new ItemStack(GtnhArch.SHAPE_ITEM.get()));
      });
      // a face panel of a block that is not there any more
      step("panel of nothing", false, 5, () -> {
         BlockPos p = new BlockPos(X + 5, Y, Z + 5);
         ItemStack panel = new ItemStack(GtnhArch.CLADDING.get(), 2);
         CompoundTag tag = new CompoundTag(), block = new CompoundTag();
         block.putString("Name", "nomod:nothing");
         block.putString("id", "nomod:nothing");
         tag.put("Material", block);
         StackTag.set(panel, tag);
         sp.setGameMode(GameType.SURVIVAL);
         put(p, new ShapeData(91, 0, 0, 0, 0, Blocks.STONE.defaultBlockState(), null, ""));
         sp.setItemInHand(InteractionHand.MAIN_HAND, panel);
         use(InteractionHand.MAIN_HAND, p, Direction.UP, 0.5, 1.0, 0.5);
         ShapeData d = data(level, p);
         CompoundTag t = new CompoundTag();
         ShapeBE.writeData(d, t);
         check(d.equals(ShapeBE.readData(t)), "a panel of nothing: " + d);
         clear(p, p);
         sp.setGameMode(GameType.CREATIVE);
      });
      // a few of them held, so that the game itself draws them
      for (int i = 0; i < 8; i++) {
         int k = i;
         step("held broken items " + k, false, 4, () -> {
            for (int slot = 0; slot < 9; slot++) {
               sp.getInventory().setItem(slot, garbage(tags.get((k * 9 + slot) * 2 % tags.size()), slot % 3 == 0 ? 99 : 0));
            }
         });
      }
      step("hands empty", false, 1, () -> sp.getInventory().clearContent());
   }

   private static void spectate() {
      BlockPos p = new BlockPos(X + 5, Y, Z + 5);
      level.setBlock(p, GtnhArch.SAWBENCH.get().defaultBlockState(), 3);
      sp.setGameMode(GameType.SPECTATOR);
      sp.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
      use(InteractionHand.MAIN_HAND, p, Direction.UP, 0.5, 1.0, 0.5);
      check(true, "spectator");
   }

   // ---- many at once

   private static final int SIDE = 48, LAYERS = 9;

   private static void fill(Random r, BlockPos p) {
      List<Integer> s = shapes();
      BlockState[] m = materials();
      BlockState base = m[r.nextInt(m.length)];
      int shape = s.get(r.nextInt(s.size()));
      ShapeData d = new ShapeData(shape, r.nextInt(6), r.nextInt(4), 0, 0, base, null, "",
         r.nextInt(8) == 0 && Panels.allowed(shape) ? Panels.NONE.with(r.nextInt(6), m[r.nextInt(m.length)]) : Panels.NONE);
      put(p, d);
      PLACED.put(p, d);
   }

   private static void many() {
      BlockPos from = new BlockPos(X - SIDE / 2, Y, Z);
      step("start", false, 60, StressTest::start);
      step("twenty thousand shapes", false, 100, () -> {
         long t = System.nanoTime();
         for (int i = 0; i < SIDE * SIDE * LAYERS; i++) {
            fill(RND, from.offset(i % SIDE, i / SIDE / SIDE, i / SIDE % SIDE));
         }
         System.out.println("[stress] " + PLACED.size() + " shapes set in " + (System.nanoTime() - t) / 1000000L + " ms");
      });
      step("many on the client", true, 5, StressTest::compareMany);
      for (int round = 0; round < 24; round++) {
         int k = round;
         step("edits " + k, false, 10, () -> {
            for (int i = 0; i < 400; i++) {
               BlockPos p = from.offset(RND.nextInt(SIDE), RND.nextInt(LAYERS), RND.nextInt(SIDE));
               switch (RND.nextInt(4)) {
                  case 0 -> {
                     level.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
                     PLACED.remove(p);
                  }
                  case 1 -> {
                     level.setBlock(p, (i % 2 == 0 ? Blocks.STONE : GtnhArch.SAWBENCH.get()).defaultBlockState(), 3);
                     PLACED.remove(p);
                  }
                  default -> fill(RND, p);
               }
            }
         });
         if (k % 4 == 1) {
            step("options " + k, true, 10, () -> spare(k % 8 == 1, k % 16 < 8));
         }
         if (k == 6 || k == 12 || k == 18) {
            step("resource reload", true, 10, () -> {
               if (RELOAD == null || RELOAD.isDone()) {
                  RELOAD = mc.reloadResourcePacks();
               }
            });
         }
      }
      step("reloaded?", true, 40, () -> {
         if (RELOAD != null && !RELOAD.isDone()) {
            STEPS.addFirst(new Step("reloaded?", true, 40, () -> check(RELOAD.isDone(), "resource reload never ends")));
            wait = 200;
         }
      });
      step("the same after the edits", true, 5, StressTest::compareMany);
      step("textures after the reload", true, 5, () -> {
         String bad = "";
         int n = 0;
         for (BlockPos p : PLACED.keySet()) {
            ShapeModels.RenderKey key = ShapeModels.key(mc.level, p, null);
            for (BakedQuad q : quads(key)) {
               n++;
               if (sprite(q) != current(sprite(q))) {
                  bad = "old texture " + sprite(q).contents().name() + " at " + p;
               }
            }
         }
         check(bad.isEmpty(), "after the reload: " + bad);
         System.out.println("[stress] " + n + " quads, memory " + (Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory()) / 1048576L + " MB");
      });
      step("far away", false, 100, () -> sp.connection.teleport(X + 3000.5, Y + 8, Z - 4.5, 0F, 35F));
      step("unloaded", true, 1, () -> check(PLACED.keySet().stream().noneMatch(p -> data(mc.level, p) != null), "still there on the client when far away"));
      step("back", false, 160, () -> sp.connection.teleport(X + 0.5, Y + 8, Z - 4.5, 0F, 35F));
      step("the same after coming back", true, 5, StressTest::compareMany);
      step("world closed and opened", true, 100, StressTest::reopen);
      step("the same after opening the world", true, 5, StressTest::compareMany);
      step("the same on the server", false, 5, () -> {
         for (Map.Entry<BlockPos, ShapeData> e : PLACED.entrySet()) {
            check(e.getValue().equals(data(level, e.getKey())), "saved: " + e.getValue() + " is " + data(level, e.getKey()));
         }
         clear(from, from.offset(SIDE, LAYERS, SIDE));
      });
   }

   private static java.util.concurrent.CompletableFuture<Void> RELOAD;

   private static void compareMany() {
      int there = 0;
      for (Map.Entry<BlockPos, ShapeData> e : PLACED.entrySet()) {
         ShapeData d = data(mc.level, e.getKey());
         there += d == null ? 0 : 1;
         check(e.getValue().equals(d), "on the client: " + e.getValue() + " is " + d + " at " + e.getKey());
      }
      System.out.println("[stress] " + there + " of " + PLACED.size() + " on the client, " + mc.getFps() + " fps");
   }

   // ---- stress4: heavier than stress2, and things the other modes never did

   /** the 1/16 voxel grid is avoided on purpose: points that fall on a cell border tell nothing */
   private static final double[] AT = {0.13, 0.31, 0.47, 0.69, 0.83, 0.96};
   private static final int BIG = 96, BIG_LAYERS = 11;

   private static void heavy() {
      step("start", false, 60, StressTest::start);
      step("see the whole field", true, 1, () -> mc.options.renderDistance().set(6));
      step("pages for every block", false, 1, StressTest::pagesForEveryBlock);
      step("every shape mirrored at the right plane", false, 1, StressTest::planesWrong);
      step("turned and mirrored as a structure", false, 1, StressTest::structures);
      step("cloned with /clone", false, 1, StressTest::cloned);
      if (System.getenv("GTNH_ARCH_STRESS4_QUICK") != null) {
         return;
      }
      BlockPos from = new BlockPos(X - BIG / 2, Y, Z);
      step("a hundred thousand shapes", false, 200, () -> {
         PLACED.clear();
         long t = System.nanoTime();
         for (int i = 0; i < BIG * BIG * BIG_LAYERS; i++) {
            fill(RND, from.offset(i % BIG, i / BIG / BIG, i / BIG % BIG));
         }
         System.out.println("[stress] " + PLACED.size() + " shapes set in " + (System.nanoTime() - t) / 1000000L + " ms, server memory " + usedMb() + " MB");
         sp.connection.teleport(X + 0.5, Y + 30, Z + BIG / 2 + 0.5, 0F, 90F);
      });
      step("all of them on the client", true, 5, StressTest::compareMany);
      step("caches stay small", true, 1, StressTest::cachesBounded);
      int storms = System.getenv("GTNH_ARCH_STRESS4_STORMS") == null ? 40 : Integer.parseInt(System.getenv("GTNH_ARCH_STRESS4_STORMS"));
      for (int round = 0; round < storms; round++) {
         int k = round;
         step("storm " + k, false, 4, () -> storm(from, 2500));
         if (k % 10 == 9) {
            step("storm " + k + " on the client", true, 40, StressTest::compareMany);
            step("caches after storm " + k, true, 1, StressTest::cachesBounded);
         }
         if (k == 15) {
            step("resource reload in the storm", true, 1, () -> RELOAD = mc.reloadResourcePacks());
         }
         if (k == 25) {
            step("options in the storm", true, 1, () -> spare(false, false));
         }
      }
      step("options back", true, 40, () -> spare(true, true));
      step("over the field", false, 40, () -> sp.connection.teleport(X + 0.5, Y + 30, Z + BIG / 2 + 0.5, 0F, 90F));
      step("the same after the storm", true, 5, StressTest::compareMany);
      step("fly over it", true, 1, () -> FLY = 0);
      for (int i = 0; i < 12; i++) {
         int k = i;
         step("flying " + k, false, 10, () -> sp.connection.teleport(X - BIG / 2 + k * 8 + 0.5, Y + 20, Z + (k % 2) * BIG, k % 2 == 0 ? 0F : 180F, 50F));
         step("frame time " + k, true, 1, () -> {
            FLY = Math.max(FLY, mc.getFps() == 0 ? 0 : 1000 / Math.max(1, mc.getFps()));
         });
      }
      step("slowest frame while flying", true, 1, () -> System.out.println("[stress] slowest frame while flying " + FLY + " ms (software drawing)"));
      step("far away", false, 600, () -> sp.connection.teleport(X + 5000.5, Y + 8, Z - 4.5, 0F, 35F));
      step("nothing kept when far away", true, 1, () -> {
         check(PLACED.keySet().stream().noneMatch(p -> data(mc.level, p) != null), "still there on the client when far away");
         cachesBounded();
         int lod = lodEntries();
         check(lod < 2000, "lod map still holds " + lod + " shapes far away");
         System.gc();
         System.out.println("[stress] far away: client memory " + usedMb() + " MB, lod entries " + lod);
      });
      step("back", false, 200, () -> sp.connection.teleport(X + 0.5, Y + 30, Z + BIG / 2 + 0.5, 0F, 90F));
      step("the same after coming back", true, 5, StressTest::compareMany);
      step("world closed and opened", true, 150, StressTest::reopen);
      step("the same after opening the world", true, 5, StressTest::compareMany);
      step("the same on the server", false, 5, () -> {
         for (Map.Entry<BlockPos, ShapeData> e : PLACED.entrySet()) {
            check(e.getValue().equals(data(level, e.getKey())), "saved: " + e.getValue() + " is " + data(level, e.getKey()));
         }
         clear(from, from.offset(BIG, BIG_LAYERS, BIG));
      });
   }

   private static int FLY;

   private static long usedMb() {
      Runtime r = Runtime.getRuntime();
      return (r.totalMemory() - r.freeMemory()) / 1048576L;
   }

   /** random changes all over the big field, like many players and machines at once */
   private static void storm(BlockPos from, int n) {
      BlockState[] m = materials();
      for (int i = 0; i < n; i++) {
         BlockPos p = from.offset(RND.nextInt(BIG), RND.nextInt(BIG_LAYERS), RND.nextInt(BIG));
         int what = RND.nextInt(8);
         ShapeData d = PLACED.get(p);
         if (what == 0) {
            level.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
            PLACED.remove(p);
         } else if (what == 1) {
            level.setBlock(p, (i % 2 == 0 ? Blocks.STONE : Blocks.GLOWSTONE).defaultBlockState(), 3);
            PLACED.remove(p);
         } else if (what == 2 && d != null) {
            // glow brushed on or off
            BlockState st = level.getBlockState(p);
            level.setBlock(p, st.setValue(ShapeBlock.GLOW, !st.getValue(ShapeBlock.GLOW)), 3);
         } else if (what == 3 && d != null && Panels.allowed(d.shape())) {
            ShapeData nd = new ShapeData(d.shape(), d.side(), d.turn(), d.offX(), d.disc(), d.base(), d.sec(), d.extra(),
               d.panels().with(RND.nextInt(6), m[RND.nextInt(m.length)]));
            ((ShapeBE) level.getBlockEntity(p)).setData(nd);
            PLACED.put(p, nd);
         } else {
            fill(RND, p);
         }
      }
   }

   private static void cachesBounded() {
      String[][] limits = {{"QUADS", "16100"}, {"SIDES", "61000"}, {"COVERS", "21000"}};
      for (String[] l : limits) {
         try {
            java.lang.reflect.Field f = ShapeModels.class.getDeclaredField(l[0]);
            f.setAccessible(true);
            int n = ((gtnharch.geom.Recent<?, ?>) f.get(null)).size();
            check(n <= Integer.parseInt(l[1]), "cache " + l[0] + " holds " + n);
            System.out.println("[stress] cache " + l[0] + " " + n);
         } catch (ReflectiveOperationException e) {
            check(false, "cache " + l[0] + ": " + e);
         }
      }
   }

   @SuppressWarnings("unchecked")
   private static int lodEntries() {
      try {
         java.lang.reflect.Field f = gtnharch.LodMaterials.class.getDeclaredField("BY_LEVEL");
         f.setAccessible(true);
         int n = 0;
         synchronized (f.get(null)) {
            for (Map.Entry<Level, Map<Long, BlockState>> e : ((Map<Level, Map<Long, BlockState>>) f.get(null)).entrySet()) {
               int near = 0, gone = 0, far = 0;
               BlockPos spawn = BlockPos.ZERO; // world spawn: the 26.x level has no getter for it here
               for (long k : e.getValue().keySet()) {
                  BlockPos p = BlockPos.of(k);
                  if (Math.abs(p.getX() - X) < 200 && Math.abs(p.getZ() - Z) < 200) {
                     near++;
                     // a loaded chunk may keep its shapes: only those of unloaded chunks are a leak
                     boolean unloaded = e.getKey().getChunkSource().getChunk(p.getX() >> 4, p.getZ() >> 4, false) == null;
                     gone += unloaded ? 1 : 0;
                     far = unloaded ? Math.max(far, Math.max(Math.abs((p.getX() >> 4) - (spawn.getX() >> 4)), Math.abs((p.getZ() >> 4) - (spawn.getZ() >> 4)))) : far;
                  }
               }
               System.out.println("[stress] lod " + (e.getKey().isClientSide() ? "client" : "server") + " level: " + e.getValue().size() + " entries, "
                  + near + " in the field, " + gone + " of them in chunks that are not full, at most " + far + " chunks from spawn " + spawn);
               // the server keeps chunks round the spawn in memory below full status, block entities and all: only the client counts
               n += e.getKey().isClientSide() ? gone : 0;
            }
         }
         return n;
      } catch (ReflectiveOperationException e) {
         check(false, "lod map: " + e);
         return 0;
      }
   }

   /** the recipe viewers' pages for every block of every mod: in, out and back */
   private static void pagesForEveryBlock() {
      long t = System.nanoTime();
      List<ItemStack> all = gtnharch.compat.SawbenchPages.materials();
      int pages = 0;
      for (ItemStack m : all) {
         Block b = gtnharch.compat.SawbenchPages.material(m);
         List<gtnharch.compat.SawbenchPages.Sawing> list = gtnharch.compat.SawbenchPages.of(b);
         check(list.size() == gtnharch.compat.SawbenchPages.shapes().length + Detail.ENTRIES.length, "pages of " + b + ": " + list.size());
         for (gtnharch.compat.SawbenchPages.Sawing s : list) {
            pages++;
            check(s.material().getCount() > 0 && s.shapes().getCount() > 0, "empty page of " + b);
            gtnharch.compat.SawbenchPages.Sawing back = gtnharch.compat.SawbenchPages.madeInto(s.shapes());
            check(back != null && same(back.shapes(), s.shapes()) && same(back.material(), s.material())
               && back.material().getCount() == s.material().getCount(), "page back: " + s.shapes() + " of " + b);
         }
      }
      // what other mods or old worlds may hand over
      ItemStack[] odd = {new ItemStack(GtnhArch.SHAPE_ITEM.get()), new ItemStack(GtnhArch.CLADDING.get()), new ItemStack(Items.STONE),
         ShapeItems.shape(30, Blocks.STONE.defaultBlockState(), 1, false), ShapeItems.shape(5, Blocks.WATER.defaultBlockState(), 1, false),
         ShapeItems.shape(5, Blocks.CHEST.defaultBlockState(), 1, false), ShapeItems.cladding(Blocks.AIR.defaultBlockState(), 1), ItemStack.EMPTY};
      for (ItemStack o : odd) {
         try {
            gtnharch.compat.SawbenchPages.Sawing s = gtnharch.compat.SawbenchPages.madeInto(o);
            check(s == null || gtnharch.compat.SawbenchPages.material(s.material()) != null, "odd stack gives a page for a block the bench refuses: " + o);
         } catch (Throwable e) {
            check(false, "odd stack " + o + " threw " + e);
         }
      }
      System.out.println("[stress] " + pages + " pages of " + all.size() + " blocks in " + (System.nanoTime() - t) / 1000000L + " ms");
   }

   /** a building saved as a structure and placed in all eight ways: every shape must turn and mirror with it */
   private static void structures() {
      BlockPos from = new BlockPos(X, Y, Z + 40);
      int n = 7;
      List<Integer> s = shapes();
      BlockState[] m = materials();
      int i = 0;
      for (BlockPos p : BlockPos.betweenClosed(from, from.offset(n - 1, 2, n - 1))) {
         int shape = s.get(i++ % s.size());
         put(p.immutable(), new ShapeData(shape, RND.nextInt(6), RND.nextInt(4), 0, 0, m[RND.nextInt(m.length)], null, "",
            RND.nextInt(4) == 0 && Panels.allowed(shape) ? Panels.NONE.with(RND.nextInt(6), m[RND.nextInt(m.length)]) : Panels.NONE));
      }
      net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate t = net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.createFromWorld(
         (net.minecraft.server.level.ServerLevel) level, from, new net.minecraft.core.Vec3i(n, 3, n), "test", false, java.util.List.of());
      int k = 0;
      for (net.minecraft.world.level.block.Mirror mirror : net.minecraft.world.level.block.Mirror.values()) {
         for (net.minecraft.world.level.block.Rotation rot : net.minecraft.world.level.block.Rotation.values()) {
            BlockPos to = new BlockPos(X + 20 + k++ * 12, Y, Z + 60);
            clear(to.offset(-8, 0, -8), to.offset(8, 3, 8));
            net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings set = new net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings()
               .setMirror(mirror).setRotation(rot);
            t.placeInWorld(level, to, to, set, net.minecraft.util.RandomSource.create(1L), 3);
            int bad = 0;
            for (BlockPos p : BlockPos.betweenClosed(from, from.offset(n - 1, 2, n - 1))) {
               VoxelShape before = level.getBlockState(p).getShape(level, p);
               for (double ax : AT) {
                  for (double ay : AT) {
                     for (double az : AT) {
                        Vec3 local = new Vec3(p.getX() - from.getX() + ax, p.getY() - from.getY() + ay, p.getZ() - from.getZ() + az);
                        Vec3 w = net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.transform(local, mirror, rot, BlockPos.ZERO).add(to.getX(), to.getY(), to.getZ());
                        BlockPos q = BlockPos.containing(w);
                        boolean was = inside(before, ax, ay, az);
                        boolean is = inside(level.getBlockState(q).getShape(level, q), w.x - q.getX(), w.y - q.getY(), w.z - q.getZ());
                        if (was != is) {
                           bad++;
                        }
                     }
                  }
               }
               if (bad > 9 && check(false, mirror + " " + rot + ": " + bad + " of 216 points differ, " + ShapeItems.title(data(level, p).shape()) + " " + data(level, p) + " placed as " + data(level, BlockPos.containing(
                  net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.transform(Vec3.atCenterOf(p).subtract(from.getX(), from.getY(), from.getZ()), mirror, rot, BlockPos.ZERO).add(to.getX(), to.getY(), to.getZ()))))) {
               }
               ShapeData was = data(level, p);
               BlockPos q0 = BlockPos.containing(net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.transform(Vec3.atCenterOf(p).subtract(from.getX(), from.getY(), from.getZ()), mirror, rot, BlockPos.ZERO).add(to.getX(), to.getY(), to.getZ()));
               ShapeData now = data(level, q0);
               boolean meshSame = was != null && now != null && (mirror != net.minecraft.world.level.block.Mirror.NONE && NEARLY_SYMMETRIC.contains(was.shape()) || sameMesh(was, now, mirror, rot));
               check(meshSame, "drawn shape differs after " + mirror + " " + rot + ": " + (was == null ? "?" : ShapeItems.title(was.shape())) + " " + was + " -> " + now);
               if (bad > 0 && meshSame) {
                  OUTLINE_ONLY++;
               }
               check(bad <= 9, "same shape");
               bad = 0;
            }
            clear(to.offset(-8, 0, -8), to.offset(8, 3, 8));
         }
      }
      clear(from, from.offset(n, 3, n));
   }

   private static int OUTLINE_ONLY;

   /** the drawn mesh of a turned shape is the original mesh turned the same way: the area of the faces facing each
    *  direction must match (faces are cut at texture edges, which differ by turn, so corners can't be compared) */
   private static boolean sameMesh(ShapeData a, ShapeData b, net.minecraft.world.level.block.Mirror mirror, net.minecraft.world.level.block.Rotation rot) {
      java.util.Map<String, Double> ma = areas(a, mirror, rot), mb = areas(b, net.minecraft.world.level.block.Mirror.NONE, net.minecraft.world.level.block.Rotation.NONE);
      java.util.Set<String> keys = new java.util.TreeSet<>(ma.keySet());
      keys.addAll(mb.keySet());
      for (String k : keys) {
         if (Math.abs(ma.getOrDefault(k, 0.0) - mb.getOrDefault(k, 0.0)) > 1.0E-3) {
            System.out.println("[stress]   facing " + k + ": " + ma.getOrDefault(k, 0.0) + " turned vs " + mb.getOrDefault(k, 0.0) + " placed");
            return false;
         }
      }
      return true;
   }

   /** every shape mirrored at the plane the turning code uses for it must give itself (or its counterpart) back */
   static int planesWrong() {
      int[][][] planes = {gtnharch.geom.Turns.MIRROR, {{1, 0, 0}, {0, 1, 0}, {0, 0, -1}}, {{1, 0, 0}, {0, -1, 0}, {0, 0, 1}},
         {{0, 0, 1}, {0, 1, 0}, {1, 0, 0}}, {{0, 0, -1}, {0, 1, 0}, {-1, 0, 0}}};
      int wrong = 0;
      for (int shape = 0; shape < gtnharch.geom.ShapeTable.COUNT; shape++) {
         java.util.Map<String, Double> self = areas(shape, null), other = areas(gtnharch.geom.Turns.counterpart(shape), null);
         if (self.isEmpty()) {
            continue;
         }
         StringBuilder fit = new StringBuilder();
         gtnharch.geom.Voxels.Result vs = gtnharch.geom.Voxels.of(gtnharch.geom.Geometry.mesh(new gtnharch.geom.Geometry.Key(shape, 0, 0, 0, 0, "")));
         gtnharch.geom.Voxels.Result vo = gtnharch.geom.Voxels.of(gtnharch.geom.Geometry.mesh(new gtnharch.geom.Geometry.Key(gtnharch.geom.Turns.counterpart(shape), 0, 0, 0, 0, "")));
         StringBuilder cells = new StringBuilder();
         for (int i = 0; i < planes.length; i++) {
            int off = cellsOff(vs, vo, planes[i]);
            cells.append(' ').append(off);
            // the voxel grid is not exactly the same turned (a few cells on slopes): the faces must match exactly, the cells nearly
            if (close(areas(shape, planes[i]), other) && off <= 24) {
               fit.append(i);
            }
         }
         int[][] used = gtnharch.geom.Turns.plane(shape);
         int u = -1;
         for (int i = 0; i < planes.length; i++) {
            if (java.util.Arrays.deepEquals(planes[i], used)) {
               u = i;
            }
         }
         boolean ok = fit.indexOf(String.valueOf(u)) >= 0;
         if (fit.length() == 0) {
            // the model itself is not quite symmetric (GTNH's mouldings): the plane that leaves the fewest cells off is the best there is
            String[] each = cells.toString().trim().split(" ");
            int best = Integer.MAX_VALUE;
            for (String e : each) {
               best = Math.min(best, Integer.parseInt(e));
            }
            ok = Integer.parseInt(each[u]) == best;
            NEARLY_SYMMETRIC.add(shape);
         }
         if (!ok) {
            wrong++;
         }
         if (System.getenv("GTNH_ARCH_PLANES_ALL") != null) {
            System.out.println("[stress]   shape " + shape + " " + ShapeItems.title(shape) + " plane " + u + " fits " + fit + " cells" + cells);
         }
         check(ok, "shape " + shape + " " + ShapeItems.title(shape) + " is mirrored at plane " + u + ", fits " + (fit.length() == 0 ? "none" : fit) + ", cells off per plane" + cells);
      }
      return wrong;
   }

   /** shapes no plane mirrors exactly: their drawn mesh may differ a little after a mirror */
   private static final java.util.Set<Integer> NEARLY_SYMMETRIC = new java.util.HashSet<>();

   private static int cellsOff(gtnharch.geom.Voxels.Result a, gtnharch.geom.Voxels.Result b, int[][] p) {
      int n = gtnharch.geom.Voxels.N, off = 0;
      for (int x = 0; x < n; x++) {
         for (int y = 0; y < n; y++) {
            for (int z = 0; z < n; z++) {
               double cx = x + 0.5 - n / 2.0, cy = y + 0.5 - n / 2.0, cz = z + 0.5 - n / 2.0;
               int tx = (int) Math.floor(p[0][0] * cx + p[0][1] * cy + p[0][2] * cz + n / 2.0);
               int ty = (int) Math.floor(p[1][0] * cx + p[1][1] * cy + p[1][2] * cz + n / 2.0);
               int tz = (int) Math.floor(p[2][0] * cx + p[2][1] * cy + p[2][2] * cz + n / 2.0);
               if (a.at(x, y, z) != b.at(tx, ty, tz)) {
                  off++;
               }
            }
         }
      }
      return off;
   }

   private static boolean close(java.util.Map<String, Double> a, java.util.Map<String, Double> b) {
      java.util.Set<String> keys = new java.util.TreeSet<>(a.keySet());
      keys.addAll(b.keySet());
      for (String k : keys) {
         if (Math.abs(a.getOrDefault(k, 0.0) - b.getOrDefault(k, 0.0)) > 1.0E-3) {
            return false;
         }
      }
      return true;
   }

   private static java.util.Map<String, Double> areas(int shape, int[][] plane) {
      gtnharch.geom.Mesh m = gtnharch.geom.Geometry.mesh(new gtnharch.geom.Geometry.Key(shape, 0, 0, 0, 0, ""));
      java.util.Map<String, Double> out = new java.util.TreeMap<>();
      if (m == null) {
         return out;
      }
      for (gtnharch.geom.Mesh.Face f : m.faces) {
         int n = f.pos.length / 3;
         Vec3[] v = new Vec3[n];
         for (int i = 0; i < n; i++) {
            double x = f.pos[i * 3] - 0.5, y = f.pos[i * 3 + 1] - 0.5, z = f.pos[i * 3 + 2] - 0.5;
            v[i] = plane == null ? new Vec3(x, y, z) : new Vec3(plane[0][0] * x + plane[0][1] * y + plane[0][2] * z,
               plane[1][0] * x + plane[1][1] * y + plane[1][2] * z, plane[2][0] * x + plane[2][1] * y + plane[2][2] * z);
         }
         Vec3 sum = Vec3.ZERO;
         for (int i = 1; i + 1 < n; i++) {
            sum = sum.add(v[i].subtract(v[0]).cross(v[i + 1].subtract(v[0])));
         }
         if (sum.length() < 2.0E-9) {
            continue;
         }
         Vec3 nn = sum.normalize().scale(plane == null ? 1 : -1);
         out.merge(String.format("%.2f %.2f %.2f", nn.x + 0.0, nn.y + 0.0, nn.z + 0.0).replace("-0.00", "0.00"), sum.length() / 2, Double::sum);
      }
      return out;
   }

   private static java.util.Map<String, Double> areas(ShapeData d, net.minecraft.world.level.block.Mirror mirror, net.minecraft.world.level.block.Rotation rot) {
      gtnharch.geom.Mesh m = gtnharch.geom.Geometry.mesh(new gtnharch.geom.Geometry.Key(d.shape(), d.side(), d.turn(), d.offX(), 0, d.extra()));
      java.util.Map<String, Double> out = new java.util.TreeMap<>();
      for (gtnharch.geom.Mesh.Face f : m.faces) {
         int n = f.pos.length / 3;
         Vec3[] v = new Vec3[n];
         for (int i = 0; i < n; i++) {
            v[i] = net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.transform(new Vec3(f.pos[i * 3], f.pos[i * 3 + 1], f.pos[i * 3 + 2]), mirror, rot, BlockPos.ZERO);
         }
         Vec3 sum = Vec3.ZERO;
         for (int i = 1; i + 1 < n; i++) {
            sum = sum.add(v[i].subtract(v[0]).cross(v[i + 1].subtract(v[0])));
         }
         double area = sum.length() / 2;
         if (area < 1.0E-9) {
            continue;
         }
         Vec3 nn = sum.normalize();
         // a mirror turns the winding round: the normal then points the other way
         if (mirror != net.minecraft.world.level.block.Mirror.NONE) {
            nn = nn.scale(-1);
         }
         String k = String.format("%.2f %.2f %.2f", nn.x + 0.0, nn.y + 0.0, nn.z + 0.0).replace("-0.00", "0.00");
         out.merge(k, area, Double::sum);
      }
      return out;
   }

   private static boolean inside(VoxelShape s, double x, double y, double z) {
      for (AABB b : s.toAabbs()) {
         if (x > b.minX && x < b.maxX && y > b.minY && y < b.maxY && z > b.minZ && z < b.maxZ) {
            return true;
         }
      }
      return false;
   }

   /** /clone copies the block entity: the copy must be the same shape */
   private static void cloned() {
      BlockPos from = new BlockPos(X, Y, Z + 80);
      Map<BlockPos, ShapeData> here = new LinkedHashMap<>();
      for (BlockPos p : BlockPos.betweenClosed(from, from.offset(5, 2, 5))) {
         fill(RND, p.immutable());
         here.put(p.immutable(), PLACED.remove(p.immutable()));
      }
      cmd("clone " + from.getX() + " " + from.getY() + " " + from.getZ() + " " + (from.getX() + 5) + " " + (from.getY() + 2) + " " + (from.getZ() + 5) + " "
         + (from.getX() + 10) + " " + from.getY() + " " + from.getZ());
      for (Map.Entry<BlockPos, ShapeData> e : here.entrySet()) {
         check(e.getValue().equals(data(level, e.getKey().offset(10, 0, 0))), "cloned: " + e.getValue() + " is " + data(level, e.getKey().offset(10, 0, 0)));
      }
      cmd("fill " + from.getX() + " " + from.getY() + " " + from.getZ() + " " + (from.getX() + 15) + " " + (from.getY() + 2) + " " + (from.getZ() + 5) + " air");
      check(level.getBlockEntity(from) == null && level.getBlockEntity(from.offset(10, 0, 0)) == null, "block entity left after /fill air");
      clear(from, from.offset(15, 3, 5));
   }

   // ---- stress5: what the others never did: threads, other dimensions, the edges of the world, half saved data, light, leaks

   private static final Map<String, Map<BlockPos, ShapeData>> ELSEWHERE = new LinkedHashMap<>();
   private static final List<java.lang.ref.WeakReference<Level>> LEFT = new ArrayList<>();
   private static final Map<ItemEntity, BlockPos> DROPPED = new LinkedHashMap<>();

   private static void fifth() {
      step("start", false, 60, StressTest::start);
      step("half saved data", false, 1, StressTest::halfSaved);
      step("broken settings files", false, 1, StressTest::settings);
      step("lamp lists", true, 1, StressTest::lampLists);
      BlockPos from = new BlockPos(X - 8, Y, Z);
      step("a dense block of shapes", false, 80, () -> {
         PLACED.clear();
         for (int i = 0; i < 16 * 16 * 10; i++) {
            fill(RND, from.offset(i % 16, i / 256, i / 16 % 16));
         }
      });
      step("all on the client", true, 1, StressTest::compareMany);
      step("eight threads draw at once", true, 40, StressTest::threads);
      for (int i = 0; i < 20; i++) {
         step("changed many times in one tick " + i, false, 2, () -> {
            for (int k = 0; k < 300; k++) {
               BlockPos p = from.offset(RND.nextInt(16), RND.nextInt(10), RND.nextInt(16));
               for (int n = RND.nextInt(5); n >= 0; n--) {
                  if (RND.nextInt(3) == 0) {
                     level.setBlock(p, (RND.nextBoolean() ? Blocks.AIR : Blocks.STONE).defaultBlockState(), 3);
                     PLACED.remove(p);
                  } else {
                     fill(RND, p);
                  }
               }
            }
         });
      }
      step("changes settle", true, 40, () -> {
      });
      step("the same after the changes", true, 1, StressTest::compareMany);
      step("light of every shape", false, 1, () -> {
         for (Map.Entry<BlockPos, ShapeData> e : PLACED.entrySet()) {
            BlockState s = level.getBlockState(e.getKey());
            int light = level.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, e.getKey());
            check(light >= s.getLightEmission(), "light of a shape: " + light + " under its own " + s.getLightEmission() + " " + e.getValue());
         }
         clear(from, from.offset(16, 10, 16));
         PLACED.clear();
      });
      step("dark again", false, 60, () -> {
      });
      step("no light left behind", false, 1, () -> {
         for (BlockPos p : BlockPos.betweenClosed(from, from.offset(16, 10, 16))) {
            int light = level.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, p);
            check(light == 0, "light left behind: " + light + " at " + p);
         }
      });
      step("things fall on every shape", false, 90, () -> {
         DROPPED.clear();
         int i = 0;
         for (int s : shapes()) {
            for (int t = 0; t < 4; t++, i++) {
               BlockPos p = new BlockPos(X + i % 22 * 2 - 22, Y, Z + i / 22 * 2 + 4);
               put(p, new ShapeData(s, t * 5 % 6, t, 0, 0, Blocks.STONE.defaultBlockState(), null, ""));
               ItemEntity e = new ItemEntity(level, p.getX() + 0.3 + RND.nextDouble() * 0.4, p.getY() + 1.6, p.getZ() + 0.3 + RND.nextDouble() * 0.4, new ItemStack(Items.STICK));
               e.setDeltaMovement(Vec3.ZERO);
               level.addFreshEntity(e);
               DROPPED.put(e, p);
            }
         }
      });
      step("they lie on top", false, 1, () -> {
         for (Map.Entry<ItemEntity, BlockPos> en : DROPPED.entrySet()) {
            ItemEntity e = en.getKey();
            ShapeData d = data(level, en.getValue());
            check(!e.isRemoved(), "fell out of the world: from " + d);
            check(e.getY() > Y - 0.01, "fell through the floor: from " + d + " to " + e.position());
            check(level.noCollision(e, e.getBoundingBox().deflate(0.02)), "stuck in a shape: " + d + " at " + e.position().subtract(Vec3.atLowerCornerOf(en.getValue())));
         }
         clear(new BlockPos(X - 24, Y, Z), new BlockPos(X + 24, Y + 2, Z + 50));
      });
      step("walking up a slope", false, 1, StressTest::walk);
      step("start again", false, 40, StressTest::start);
      step("the edges of the world", false, 40, () -> {
         PLACED.clear();
         for (int i = 0; i < 60; i++) {
            // the highest and the lowest layer, and both sides of a chunk border
            fill(RND, new BlockPos(192 + i % 20, i / 20 == 0 ? 319 : i / 20 == 1 ? -64 : -40, 207 + i % 2));
         }
      });
      step("the edges on the client", true, 1, StressTest::compareMany);
      step("clean edges", false, 20, StressTest::wipe);
      visit("far east", "tp @a 29999000 0 200", 29999000, 0, 200);
      visit("far west", "tp @a -29999000 0 -29999000", -29999000, 0, -29999000);
      visit("nether", "execute in minecraft:the_nether run tp @a 40 90 40", 40, 90, 40);
      visit("end", "execute in minecraft:the_end run tp @a 150 80 150", 150, 80, 150);
      for (String name : new String[]{"far east", "nether", "far west", "end"}) {
         String go = GO.get(name);
         step("back to " + name, false, 160, () -> {
            cmd(go);
            PLACED.clear();
            PLACED.putAll(ELSEWHERE.get(name));
         });
         step("the same in " + name, true, 1, StressTest::compareMany);
         step("wipe " + name, false, 5, StressTest::wipe);
      }
      step("home", false, 120, () -> {
         cmd("execute in minecraft:overworld run tp @a " + X + " " + (Y + 8) + " " + Z);
         cmd("gamemode creative @a");
      });
      for (int i = 0; i < 6; i++) {
         int k = i;
         step("edits before closing " + k, false, 30, () -> {
            for (int n = 0; n < 400; n++) {
               fill(RND, from.offset(RND.nextInt(16), RND.nextInt(6), RND.nextInt(16)));
            }
         });
         step("world closed and opened " + k, true, 120, () -> {
            LEFT.add(new java.lang.ref.WeakReference<>(mc.level));
            reopen();
         });
         step("the same after opening " + k, true, 1, StressTest::compareMany);
         step("the same on the server " + k, false, 1, () -> {
            for (Map.Entry<BlockPos, ShapeData> e : PLACED.entrySet()) {
               check(e.getValue().equals(data(level, e.getKey())), "saved: " + e.getValue() + " is " + data(level, e.getKey()));
            }
         });
      }
      step("old worlds are let go", true, 1, () -> {
         for (int i = 0; i < 4; i++) {
            System.gc();
         }
         long still = LEFT.stream().filter(r -> r.get() != null).count();
         System.out.println("[stress] " + still + " of " + LEFT.size() + " closed worlds still in memory, " + usedMb() + " MB");
         check(still <= 1, "closed worlds kept in memory: " + still);
      });
      step("clean up", false, 5, StressTest::wipe);
   }

   private static final Map<String, String> GO = new HashMap<>();

   private static void visit(String name, String go, int x, int y, int z) {
      GO.put(name, go);
      step("to " + name, false, 160, () -> {
         cmd("gamemode spectator @a");
         cmd(go);
      });
      step("shapes in " + name, false, 60, () -> {
         PLACED.clear();
         for (int i = 0; i < 300; i++) {
            fill(RND, new BlockPos(x + RND.nextInt(12) - 6, y - 8 + RND.nextInt(6), z + RND.nextInt(12) - 6));
         }
         ELSEWHERE.put(name, new LinkedHashMap<>(PLACED));
      });
      step("on the client in " + name, true, 1, StressTest::compareMany);
   }

   private static void wipe() {
      PLACED.keySet().forEach(p -> level.setBlock(p, Blocks.AIR.defaultBlockState(), 3));
      PLACED.clear();
   }

   /** saved data with parts missing, as older versions, commands and other programs leave it: read, saved and read it stays the same */
   private static void halfSaved() {
      String[] keys = {"Shape", "side", "turn", "offsetX", "Disconnected", "Base", "Secondary", "Boxes", "Data", "Panels", "Turned"};
      List<ShapeData> all = every(Blocks.STONE.defaultBlockState());
      BlockState[] m = materials();
      for (int i = 0; i < 6000; i++) {
         ShapeData d = all.get(RND.nextInt(all.size()));
         d = new ShapeData(d.shape(), d.side(), d.turn(), d.shape() < 200 ? RND.nextInt(17) - 8 : 0, RND.nextInt(64), m[RND.nextInt(m.length)],
            RND.nextInt(3) == 0 ? m[RND.nextInt(m.length)] : null, d.extra(), RND.nextInt(4) == 0 && Panels.allowed(d.shape()) ? Panels.NONE.with(RND.nextInt(6), m[RND.nextInt(m.length)]) : Panels.NONE);
         CompoundTag tag = new CompoundTag();
         ShapeBE.writeData(d, tag);
         String gone = "";
         for (int n = RND.nextInt(4); n > 0; n--) {
            String k = keys[RND.nextInt(keys.length)];
            tag.remove(k);
            gone += k + " ";
         }
         if (RND.nextInt(3) == 0) {
            tag.putByte("Turned", (byte) (RND.nextInt(9) - 1));
         }
         try {
            BlockState state = GtnhArch.SHAPE.get().defaultBlockState();
            for (int n = RND.nextInt(4); n > 0; n--) {
               state = state.rotate(net.minecraft.world.level.block.Rotation.CLOCKWISE_90);
            }
            ShapeData read = ShapeBE.readData(tag, state);
            CompoundTag again = new CompoundTag();
            ShapeBE.writeFixed(read, again);
            ShapeData twice = ShapeBE.readData(again, state);
            check(read.equals(twice), "half saved data: without " + gone + "| " + read + " became " + twice);
            if (gone.isEmpty() && !tag.contains("Turned")) {
               check(ShapeBE.readData(tag).equals(d), "nothing missing, yet not the same | " + d + " became " + ShapeBE.readData(tag));
            }
            check(ShapeBlock.shapeFor(read) != null, "no outline | " + read);
         } catch (RuntimeException e) {
            check(false, "half saved data: without " + gone + "| " + d + " threw " + e);
         }
      }
   }

   /** a settings file full of nonsense never stops anything and never gives an impossible value */
   private static void settings() throws Exception {
      java.nio.file.Path dir = java.nio.file.Files.createTempDirectory("stress5");
      java.nio.file.Path file = dir.resolve("gtnh_arch-client.toml");
      gtnharch.ConfigFile c = new gtnharch.ConfigFile(dir, true);
      String good = java.nio.file.Files.readString(file);
      String bits = "[]\"'=#\n\t,. truefalse019-ab\u00e9\u4e00\\";
      for (int i = 0; i < 3000; i++) {
         StringBuilder s = new StringBuilder(good);
         for (int n = RND.nextInt(30); n > 0 && s.length() > 1; n--) {
            int at = RND.nextInt(s.length());
            switch (RND.nextInt(3)) {
               case 0 -> s.deleteCharAt(at);
               case 1 -> s.insert(at, bits.charAt(RND.nextInt(bits.length())));
               default -> s.setLength(Math.max(1, RND.nextInt(6) == 0 ? at : s.length()));
            }
         }
         java.nio.file.Files.writeString(file, s.toString());
         c.refresh();
         check(gtnharch.ArchConfig.MATCH_LIGHTS_VALUES.contains(c.matchLights()) && c.emissionStrength() >= 1 && c.emissionStrength() <= 254 && c.emissionSkip() != null,
            "settings: " + c.matchLights() + " " + c.emissionStrength() + " " + c.emissionSkip());
      }
      java.nio.file.Files.writeString(file, good);
      c.refresh();
      check(c.shaderLight() == gtnharch.ArchConfig.DEFAULT_SHADER_LIGHT && c.matchLights().equals(gtnharch.ArchConfig.DEFAULT_MATCH_LIGHTS), "settings do not come back after nonsense");
   }

   /** any list a shader pack may bring: its own entries stay, lamps only get numbers the pack knows, and all threads agree */
   private static void lampLists() throws Exception {
      List<BlockState> lit = new ArrayList<>(), dark = new ArrayList<>();
      for (Block b : net.minecraft.core.registries.BuiltInRegistries.BLOCK) {
         for (BlockState s : b.getStateDefinition().getPossibleStates()) {
            (s.getLightEmission() > 0 ? lit : dark).add(s);
         }
      }
      // half of the rounds with every lamp matched to any other, vanilla ones too
      java.lang.reflect.Field f = gtnharch.ArchConfig.class.getDeclaredField("source");
      f.setAccessible(true);
      gtnharch.ArchConfig.Source mine = (gtnharch.ArchConfig.Source) f.get(null);
      java.nio.file.Path dir = java.nio.file.Files.createTempDirectory("stress5");
      java.nio.file.Files.writeString(dir.resolve("gtnh_arch-client.toml"), "skipNamespaces = []\nmatchUnlistedLights = \"any\"\n");
      gtnharch.ArchConfig.Source any = new gtnharch.ConfigFile(dir, true);
      long twins = 0L, added = 0L;
      for (int round = 0; round < 25; round++) {
         it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap<BlockState> ids = new it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap<>();
         ids.defaultReturnValue(-1);
         for (int n = round * 12; n > 0; n--) {
            ids.put(lit.get(RND.nextInt(lit.size())), RND.nextInt(30000));
            ids.put(dark.get(RND.nextInt(dark.size())), RND.nextInt(30000));
         }
         Map<BlockState, Integer> own = new HashMap<>(ids);
         gtnharch.ArchConfig.setSource(round % 2 == 0 ? mine : any);
         gtnharch.client.UnlistedLights.fill(ids);
         added += ids.size() - own.size();
         check(own.entrySet().stream().allMatch(e -> ids.getInt(e.getKey()) == e.getValue()), "a lamp the pack lists was changed");
         check(ids.object2IntEntrySet().stream().allMatch(e -> own.containsKey(e.getKey()) || own.containsValue(e.getIntValue()) && e.getKey().getLightEmission() >= 8), "a number the pack does not know");
         Map<BlockState, BlockState> first = new HashMap<>();
         lit.stream().filter(s -> s.getLightEmission() >= 8).limit(400).forEach(s -> first.put(s, null));
         java.util.Queue<String> bad = new java.util.concurrent.ConcurrentLinkedQueue<>();
         java.util.concurrent.ConcurrentHashMap<BlockState, BlockState> said = new java.util.concurrent.ConcurrentHashMap<>();
         Thread[] t = new Thread[4];
         for (int i = 0; i < t.length; i++) {
            t[i] = new Thread(() -> {
               try {
                  for (BlockState s : first.keySet()) {
                     BlockState k = gtnharch.client.UnlistedLights.known(ids, s);
                     BlockState other = said.putIfAbsent(s, k);
                     if (other != null && other != k || k != s && !ids.containsKey(k)) {
                        bad.add(s + " is " + k + " and " + other);
                     }
                  }
               } catch (Throwable e) {
                  bad.add(e.toString());
               }
            });
            t[i].start();
         }
         for (Thread x : t) {
            x.join();
         }
         check(bad.isEmpty(), "lamps in many threads: " + bad.peek());
         twins += said.entrySet().stream().filter(e -> e.getKey() != e.getValue()).count();
      }
      gtnharch.ArchConfig.setSource(mine);
      System.out.println("[stress] " + twins + " lamps passed as another one, " + added + " put on the lists");
      check(added > 20, "hardly any lamp was put on a list: " + added);
      check(twins > 500, "hardly any lamp was matched: " + twins);
   }

   private static long print(ShapeModels.RenderKey key) {
      long sum = 0L;
      for (BakedQuad q : quads(key)) {
         // in any order: the lists for the six sides are not sorted among themselves
         long h = java.util.Arrays.hashCode(corners(q));
         sum += h * h + 31L * h;
      }
      return sum;
   }

   /** chunks are drawn by several threads while a resource reload empties everything: each gets the right faces */
   private static void threads() throws Exception {
      List<BlockPos> at = new ArrayList<>(PLACED.keySet());
      Map<BlockPos, ShapeModels.RenderKey> keys = new HashMap<>();
      Map<BlockPos, Long> right = new HashMap<>();
      for (BlockPos p : at) {
         ShapeModels.RenderKey k = ShapeModels.key(mc.level, p, null);
         keys.put(p, k);
         right.put(p, print(k));
      }
      long until = System.currentTimeMillis() + 12000L;
      java.util.concurrent.atomic.AtomicLong drawn = new java.util.concurrent.atomic.AtomicLong(), emptied = new java.util.concurrent.atomic.AtomicLong();
      java.util.Queue<String> bad = new java.util.concurrent.ConcurrentLinkedQueue<>();
      Thread[] t = new Thread[9];
      for (int i = 0; i < t.length; i++) {
         int n = i;
         t[i] = new Thread(() -> {
            Random r = new Random(n);
            try {
               while (System.currentTimeMillis() < until && bad.size() < 5) {
                  if (n == 8) {
                     Thread.sleep(r.nextInt(300));
                     Geometry.clearCaches();
                     ShapeModels.clearCaches();
                     emptied.incrementAndGet();
                     continue;
                  }
                  BlockPos p = at.get(r.nextInt(at.size()));
                  ShapeModels.RenderKey k = ShapeModels.key(mc.level, p, null);
                  if (!keys.get(p).equals(k)) {
                     bad.add("other key for " + PLACED.get(p) + ": " + k + " not " + keys.get(p));
                  } else if (print(k) != right.get(p)) {
                     bad.add("other faces for " + PLACED.get(p));
                  }
                  drawn.incrementAndGet();
               }
            } catch (Throwable e) {
               java.io.StringWriter w = new java.io.StringWriter();
               e.printStackTrace(new java.io.PrintWriter(w));
               bad.add(w.toString());
            }
         });
         t[i].start();
      }
      for (Thread x : t) {
         x.join();
      }
      System.out.println("[stress] drawn " + drawn + " times by 8 threads, caches emptied " + emptied + " times");
      check(bad.isEmpty(), "threads: " + bad.peek());
      check(drawn.get() > 5000 && emptied.get() > 10, "threads did too little: " + drawn + " " + emptied);
      checks += (int) Math.min(100000L, drawn.get());
   }

   /** a roof tile is walked up without a jump, from the one side that slopes that way */
   private static void walk() {
      int up = 0;
      for (int t = 0; t < 4; t++) {
         BlockPos p = new BlockPos(X, Y, Z + 10);
         clear(p.offset(-2, 0, -3), p.offset(2, 3, 3));
         put(p, new ShapeData(0, 0, t, 0, 0, Blocks.STONE.defaultBlockState(), null, ""));
         sp.getAbilities().flying = false;
         sp.noPhysics = false;
         sp.setPos(p.getX() + 0.5, Y, p.getZ() - 0.8);
         double top = Y, jerk = 0.0;
         for (int i = 0; i < 44; i++) {
            double was = sp.getY();
            sp.move(net.minecraft.world.entity.MoverType.SELF, new Vec3(0.0, -0.06, 0.05));
            jerk = Math.max(jerk, sp.getY() - was);
            top = Math.max(top, sp.getY());
         }
         System.out.println("[stress] roof tile, turn " + t + ": up to " + (top - Y) + ", steepest step " + jerk + ", got to " + (sp.getZ() - p.getZ()));
         if (top - Y > 0.9 && jerk < 0.2) {
            up++;
         }
         clear(p, p);
      }
      check(up == 1, "roof tile walked up from " + up + " sides, not one");
   }
}
