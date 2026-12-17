package gtnharch.devtest;

import gtnharch.*;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.TagParser;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.util.datafix.DataFixers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.DirectionalPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Dev-only test for protected places (GTNH_ARCH_DEVTEST=claims). It plays a claim mod that lets everybody use blocks but nobody
 * build from x = 40 on, and tries every way to change a shape there: nothing may change in the block, in the pockets or on the
 * ground. After that the same things with nobody to forbid them, in survival, creative and adventure mode: they have to work.
 * On Forge and NeoForge the loader's place event is the claim mod. On Fabric it needs Architectury or the Common Protection API
 * in the dev client; without both there is nobody to ask and that half is left out.
 */
final class ClaimTest {
   /** a fake player of the loader, as deployers use them */
   static Function<ServerLevel, ServerPlayer> fakePlayer = l -> null;
   /** who can be asked here; the loaders' test mods add theirs */
   static final List<String> KEEPERS = new ArrayList<>();
   /** the one who says no at the moment */
   private static volatile String keeper = "";
   private static volatile int asked;

   private record Step(boolean client, Runnable body) {
   }

   private static final List<Step> STEPS = new ArrayList<>();
   private static final BlockPos OUT = new BlockPos(39, -60, 10), IN = OUT.east();
   private static final Vec3 BORDER = new Vec3(40.0, -59.5, 10.5);
   private static final String NOOKS = "0,0,0,2,2,2,0,0,14,14,2,16,16,0";
   private static int wait = 100, next;
   /** counted on both sides */
   private static final AtomicInteger checks = new AtomicInteger(), failed = new AtomicInteger();
   private static volatile boolean busy;
   private static ServerPlayer sp;
   private static ServerLevel level;

   private ClaimTest() {
   }

   static boolean denies(String who, BlockPos pos) {
      boolean no = who.equals(keeper) && pos.getX() >= 40;
      // (with nobody who says no it counts how often somebody is asked)
      asked += no || keeper.isEmpty() ? 1 : 0;
      return no;
   }

   /** Fabric's claim mods listen to these two. By reflection, so that the test mod also builds and runs without them */
   static void listenOnFabric() {
      ClassLoader loader = ClaimTest.class.getClassLoader();
      try {
         Class<?> place = Class.forName("dev.architectury.event.events.common.BlockEvent$Place"), result = Class.forName("dev.architectury.event.EventResult");
         Object no = result.getMethod("interruptFalse").invoke(null), pass = result.getMethod("pass").invoke(null);
         Object listener = Proxy.newProxyInstance(loader, new Class[]{place}, (self, m, args) -> m.getName().equals("placeBlock")
            ? !((Level) args[0]).isClientSide() && denies("Architectury", (BlockPos) args[1]) ? no : pass : own(self, m, args));
         Object event = Class.forName("dev.architectury.event.events.common.BlockEvent").getField("PLACE").get(null);
         Class.forName("dev.architectury.event.Event").getMethod("register", Object.class).invoke(event, listener);
         KEEPERS.add("Architectury");
      } catch (ReflectiveOperationException e) {
         say("no Architectury here");
      }
      try {
         Class<?> provider = Class.forName("eu.pb4.common.protection.api.ProtectionProvider");
         Object claims = Proxy.newProxyInstance(loader, new Class[]{provider}, (self, m, args) -> m.getReturnType() != boolean.class || m.getDeclaringClass() == Object.class ? own(self, m, args)
            : !m.getName().equals("canPlaceBlock") || !denies("Common Protection", (BlockPos) args[1]));
         for (Method m : Class.forName("eu.pb4.common.protection.api.CommonProtection").getMethods()) {
            if (m.getName().equals("register")) {
               // (any name will do)
               m.invoke(null, BuiltInRegistries.BLOCK.getKey(Blocks.STONE), claims);
            }
         }
         KEEPERS.add("Common Protection");
      } catch (ReflectiveOperationException e) {
         say("no Common Protection API here");
      }
   }

   private static Object own(Object self, Method m, Object[] args) {
      return switch (m.getName()) {
         case "equals" -> self == args[0];
         case "hashCode" -> System.identityHashCode(self);
         case "toString" -> "ClaimTest";
         default -> null;
      };
   }

   private static int settle;

   static void tick() {
      Minecraft mc = Minecraft.getInstance();
      // (the server may take longer for a step than a moment)
      if (mc.player == null || mc.getSingleplayerServer() == null || busy || --wait > 0) {
         return;
      }
      if (STEPS.isEmpty()) {
         // no slimes that kill the player half way, and nothing before the place is there for the player and for dropped things
         if (settle == 0) {
            mc.getSingleplayerServer().execute(() -> {
               for (String c : new String[]{"difficulty peaceful", "kill @e[type=!player]", "forceload add " + (IN.getX() - 24) + " " + (IN.getZ() - 24) + " " + (IN.getX() + 24) + " " + (IN.getZ() + 24)}) {
                  mc.getSingleplayerServer().getCommands().performPrefixedCommand(mc.getSingleplayerServer().createCommandSourceStack().withSuppressedOutput(), c);
               }
            });
         }
         if (settle++ < 200) {
            return;
         }
         plan(mc);
      }
      if (next >= STEPS.size()) {
         say(failed.get() == 0 ? "ALL OK " + checks + " checks" : failed + " of " + checks + " FAILED");
         mc.stop();
         wait = Integer.MAX_VALUE;
         return;
      }
      Step s = STEPS.get(next++);
      wait = 12;
      Runnable safe = () -> {
         try {
            s.body.run();
         } catch (Throwable t) {
            failed.incrementAndGet();
            t.printStackTrace(System.out);
         }
      };
      if (s.client) {
         safe.run();
      } else {
         busy = true;
         mc.getSingleplayerServer().execute(() -> {
            sp = mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID());
            level = (ServerLevel) sp.level();
            safe.run();
            busy = false;
         });
      }
   }

   private static void server(Runnable r) {
      STEPS.add(new Step(false, r));
   }

   private static void client(Runnable r) {
      STEPS.add(new Step(true, r));
   }

   private static void say(String s) {
      System.out.println("[claims] " + s);
   }

   private static void check(String what, boolean ok, String more) {
      checks.incrementAndGet();
      failed.addAndGet(ok ? 0 : 1);
      say((ok ? "ok   " : "FAIL ") + what + " | asked " + asked + "x " + more);
   }

   // what is there

   private static String block(Level l, BlockPos p) {
      BlockState s = l.getBlockState(p);
      return l.getBlockEntity(p) instanceof ShapeBE be ? be.data() + " glow=" + s.getValue(ShapeBlock.GLOW) : s.toString();
   }

   private static String name(ItemStack s) {
      return s.getCount() + " " + s.getHoverName().getString() + (s.getItem() instanceof ShapeItem ? " of " + ShapeItems.baseOf(s).getBlock().getName().getString() : "")
         + (s.is(GtnhArch.CLADDING.get()) ? " of " + ShapeItems.claddingMaterial(s).getBlock().getName().getString() : "");
   }

   private static String pockets(Player p) {
      List<String> out = new ArrayList<>();
      for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
         if (!p.getInventory().getItem(i).isEmpty()) {
            out.add(name(p.getInventory().getItem(i)));
         }
      }
      java.util.Collections.sort(out);
      return out.toString();
   }

   private static String ground() {
      List<String> out = new ArrayList<>();
      for (ItemEntity e : level.getEntitiesOfClass(ItemEntity.class, new AABB(IN).inflate(6.0))) {
         if (!e.isRemoved()) {
            out.add(name(e.getItem()));
            e.discard();
         }
      }
      java.util.Collections.sort(out);
      return out.toString();
   }

   // what is done

   private static ShapeData shape(int shape, Block base) {
      return new ShapeData(shape, 0, 0, 0, 0, base.defaultBlockState(), null, "");
   }

   private static ShapeData panelled(Block with) {
      BlockState s = with.defaultBlockState();
      return shape(91, Blocks.STONE).withPanels(new Panels(s, s, s, s, s, s));
   }

   private static ShapeData clad() {
      return new ShapeData(0, 0, 0, 0, 0, Blocks.STONE.defaultBlockState(), Blocks.DIAMOND_BLOCK.defaultBlockState(), "");
   }

   private static ShapeData nooks() {
      return new ShapeData(202, 0, 0, 0, 0, Blocks.DIAMOND_BLOCK.defaultBlockState(), null, NOOKS);
   }

   private static ItemStack piece(Block of, int n) {
      return Detail.stack(4, of.defaultBlockState(), n);
   }

   private static ItemStack panel(Block of) {
      return ShapeItems.cladding(of.defaultBlockState(), 3);
   }

   private static void put(BlockPos p, ShapeData d, boolean glow) {
      level.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
      if (d != null) {
         level.setBlock(p, GtnhArch.SHAPE.get().defaultBlockState().setValue(ShapeBlock.GLOW, glow), 3);
         ((ShapeBE) level.getBlockEntity(p)).setData(d);
      }
   }

   private static void scene(ShapeData inside, boolean glow) {
      level.setBlock(OUT, Blocks.STONE.defaultBlockState(), 3);
      put(IN, inside, glow);
      ground();
      asked = 0;
   }

   private static void hand(Player p, ItemStack s) {
      p.getInventory().clearContent();
      p.setItemInHand(InteractionHand.MAIN_HAND, s);
   }

   private static void use(ServerPlayer p, BlockPos on, Direction side, Vec3 at, boolean sneak) {
      p.setShiftKeyDown(sneak);
      p.gameMode.useItemOn(p, level, p.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(at, side, on, false));
      p.setShiftKeyDown(false);
   }

   private static void fromOutside() {
      use(sp, OUT, Direction.EAST, BORDER, false);
   }

   private static void onTop(boolean sneak) {
      use(sp, IN, Direction.UP, new Vec3(40.5, -59.0, 10.5), sneak);
   }

   /** the same click by something that has no hands: a fake player, or nobody at all */
   private static void machine(Player who, ItemStack s, BlockPos on, Direction side, Vec3 at) {
      s.useOn(new UseOnContext(level, who, InteractionHand.MAIN_HAND, s, new BlockHitResult(at, side, on, false)) {
      });
   }

   /** nothing at all may change */
   private static void kept(String what, ShapeData inside, boolean glow, ItemStack in, Runnable act) {
      scene(inside, glow);
      hand(sp, in);
      String b = block(level, IN), i = pockets(sp);
      act.run();
      String b2 = block(level, IN), i2 = pockets(sp), g = ground();
      check(what, b.equals(b2) && i.equals(i2) && g.equals("[]"), b.equals(b2) && i.equals(i2) && g.equals("[]") ? "" : "\n   was " + b + " " + i + "\n   is  " + b2 + " " + i2 + " on the ground " + g);
   }

   /** this is what has to come of it */
   private static void works(String what, ShapeData inside, boolean glow, ItemStack in, Runnable act, String inBlock, String inPockets, String onGround) {
      scene(inside, glow);
      hand(sp, in);
      act.run();
      String b = block(level, IN), i = pockets(sp), g = ground();
      boolean ok = b.contains(inBlock) && i.equals(inPockets) && g.equals(onGround);
      check(what, ok, ok ? "" : "\n   block " + b + "\n   wanted " + inBlock + "\n   pockets " + i + " wanted " + inPockets + "\n   ground " + g + " wanted " + onGround);
   }

   private static void plan(Minecraft mc) {
      server(() -> {
         sp.setGameMode(GameType.SURVIVAL);
         sp.connection.teleport(37.5, -60, 10.5, -90F, 20F);
      });
      if (KEEPERS.isEmpty()) {
         say("SKIPPED the claims: nobody to ask in this dev client");
      }
      for (String who : KEEPERS) {
         server(() -> keeper = who);
         server(() -> denied(who));
         clicks(mc, who);
      }
      server(() -> keeper = "");
      server(ClaimTest::survival);
      server(ClaimTest::machines);
      clicks(mc, "");
      server(() -> sp.setGameMode(GameType.CREATIVE));
      server(ClaimTest::creative);
      server(() -> sp.setGameMode(GameType.ADVENTURE));
      server(ClaimTest::adventure);
      server(() -> sp.setGameMode(GameType.SURVIVAL));
      server(ClaimTest::oldItems);
   }

   private static ItemStack tool(java.util.function.Supplier<net.minecraft.world.item.Item> t) {
      return new ItemStack(t.get());
   }

   /** clicks the outer shape next to its edge, which is about the connection to the one inside */
   private static void chiselNextDoor() {
      put(OUT, shape(0, Blocks.STONE), false);
      use(sp, OUT, Direction.UP, new Vec3(39.95, -59.0, 10.5), false);
   }

   private static void denied(String who) {
      String by = who + " says no: ";
      for (Block b : new Block[]{Blocks.STONE, Blocks.GLOWSTONE}) {
         String of = b.getName().getString() + " ";
         kept(by + of + "piece onto a detail block", nooks(), false, piece(b, 5), ClaimTest::fromOutside);
         kept(by + of + "piece into air", null, false, piece(b, 5), ClaimTest::fromOutside);
         kept(by + of + "panel", shape(91, Blocks.STONE), false, panel(b), () -> onTop(false));
         kept(by + of + "panel over another", panelled(Blocks.DIAMOND_BLOCK), false, panel(b), () -> onTop(false));
         kept(by + "chisel on a " + of + "panel", panelled(b), b == Blocks.GLOWSTONE, tool(GtnhArch.CHISEL), () -> onTop(true));
         ServerPlayer fake = fakePlayer.apply(level);
         if (fake != null) {
            fake.setPos(37.5, -60, 10.5);
            ItemStack s = piece(b, 5);
            kept(by + "a fake player's " + of + "piece", nooks(), false, ItemStack.EMPTY, () -> {
               hand(fake, s);
               String had = pockets(fake);
               machine(fake, s, OUT, Direction.EAST, BORDER);
               check("   and its pockets", pockets(fake).equals(had), pockets(fake));
               fake.getInventory().clearContent();
            });
         }
         // (the Common Protection API wants to know who it is)
         if (!who.equals("Common Protection")) {
            ItemStack s = piece(b, 5);
            kept(by + "nobody's " + of + "piece onto a detail block", nooks(), false, ItemStack.EMPTY, () -> machine(null, s, OUT, Direction.EAST, BORDER));
            check("   and what is left of it", s.getCount() == 5, name(s));
         }
      }
      if (!who.equals("Common Protection")) {
         // (whole shapes are placed by the game, where the claim mods look themselves)
         kept(by + "a whole shape", null, false, ShapeItems.shape(0, Blocks.STONE.defaultBlockState(), 5, false), ClaimTest::fromOutside);
         for (java.util.function.Supplier<net.minecraft.world.item.Item> t : List.of(GtnhArch.CHISEL, GtnhArch.HAMMER, GtnhArch.GLOWBRUSH)) {
            kept(by + "nobody's " + name(tool(t)), clad(), false, ItemStack.EMPTY, () -> machine(null, tool(t), IN, Direction.WEST, BORDER));
         }
      }
      kept(by + "chisel on old cladding", clad(), false, tool(GtnhArch.CHISEL), () -> use(sp, IN, Direction.WEST, BORDER, false));
      kept(by + "chisel on a connection", shape(0, Blocks.STONE), false, tool(GtnhArch.CHISEL), () -> use(sp, IN, Direction.UP, new Vec3(40.95, -59.0, 10.5), false));
      kept(by + "chisel next door", shape(0, Blocks.STONE), false, tool(GtnhArch.CHISEL), ClaimTest::chiselNextDoor);
      check("   but the player's own shape", block(level, OUT).contains("disc=32"), block(level, OUT));
      kept(by + "hammer", shape(0, Blocks.STONE), false, tool(GtnhArch.HAMMER), () -> onTop(false));
      kept(by + "hammer, sneaking", shape(0, Blocks.STONE), false, tool(GtnhArch.HAMMER), () -> onTop(true));
      kept(by + "glow on", shape(0, Blocks.STONE), false, tool(GtnhArch.GLOWBRUSH), () -> onTop(false));
      kept(by + "glow off", shape(0, Blocks.GLOWSTONE), true, tool(GtnhArch.GLOWBRUSH), () -> onTop(true));
   }

   private static final String DIAMOND = "Block of Diamond";

   private static void survival() {
      String it = "survival: ";
      works(it + "piece onto a detail block", nooks(), false, piece(Blocks.GLOWSTONE, 5), ClaimTest::fromOutside, "extra=0,0,0,4,16,16,0", "[2 Nook of " + DIAMOND + ", 4 Panel of Glowstone]", "[]");
      check("   which glows", block(level, IN).endsWith("glow=true"), block(level, IN));
      works(it + "piece into air", null, false, piece(Blocks.STONE, 5), ClaimTest::fromOutside, "extra=0,0,0,4,16,16,0", "[4 Panel of Stone]", "[]");
      works(it + "the last piece", null, false, piece(Blocks.STONE, 1), ClaimTest::fromOutside, "extra=0,0,0,4,16,16,0", "[]", "[]");
      works(it + "whole shape", null, false, ShapeItems.shape(0, Blocks.STONE.defaultBlockState(), 5, false), ClaimTest::fromOutside, "shape=0", "[4 Roof Tile of Stone]", "[]");
      works(it + "light panel", shape(91, Blocks.STONE), false, panel(Blocks.GLOWSTONE), () -> onTop(false), "glowstone", "[2 Face Panel of Glowstone]", "[]");
      check("   which glows", block(level, IN).endsWith("glow=true"), block(level, IN));
      works(it + "panel over another", panelled(Blocks.DIAMOND_BLOCK), false, panel(Blocks.STONE), () -> onTop(false), "shape=91", "[2 Face Panel of Stone]", "[1 Face Panel of " + DIAMOND + "]");
      works(it + "chisel takes a panel", panelled(Blocks.DIAMOND_BLOCK), false, tool(GtnhArch.CHISEL), () -> onTop(true), "=null", "[1 " + chisel() + "]", "[1 Face Panel of " + DIAMOND + "]");
      works(it + "chisel takes old cladding", clad(), false, tool(GtnhArch.CHISEL), () -> use(sp, IN, Direction.WEST, BORDER, false), "sec=null", "[1 " + chisel() + "]", "[1 Face Panel of " + DIAMOND + "]");
      works(it + "chisel on a connection", shape(0, Blocks.STONE), false, tool(GtnhArch.CHISEL), () -> use(sp, IN, Direction.UP, new Vec3(40.95, -59.0, 10.5), false), "disc=32", "[1 " + chisel() + "]", "[]");
      works(it + "chisel next door", shape(0, Blocks.STONE), false, tool(GtnhArch.CHISEL), ClaimTest::chiselNextDoor, "disc=16", "[1 " + chisel() + "]", "[]");
      check("   on both sides", block(level, OUT).contains("disc=32"), block(level, OUT));
      works(it + "hammer", shape(0, Blocks.STONE), false, tool(GtnhArch.HAMMER), () -> onTop(false), "side=0, turn=1", "[1 " + name(tool(GtnhArch.HAMMER)).substring(2) + "]", "[]");
      works(it + "hammer, sneaking", shape(0, Blocks.STONE), false, tool(GtnhArch.HAMMER), () -> onTop(true), "side=1, turn=0", "[1 " + name(tool(GtnhArch.HAMMER)).substring(2) + "]", "[]");
      works(it + "glow on", shape(0, Blocks.STONE), false, tool(GtnhArch.GLOWBRUSH), () -> onTop(false), "glow=true", "[1 " + name(tool(GtnhArch.GLOWBRUSH)).substring(2) + "]", "[]");
      works(it + "glow off", shape(0, Blocks.GLOWSTONE), true, tool(GtnhArch.GLOWBRUSH), () -> onTop(true), "glow=false", "[1 " + name(tool(GtnhArch.GLOWBRUSH)).substring(2) + "]", "[]");
   }

   private static String chisel() {
      return name(tool(GtnhArch.CHISEL)).substring(2);
   }

   private static void machines() {
      ServerPlayer fake = fakePlayer.apply(level);
      for (Player who : fake == null ? new Player[]{null} : new Player[]{null, fake}) {
         String it = who == null ? "nobody: " : "fake player: ";
         if (fake != null) {
            fake.setPos(37.5, -60, 10.5);
            fake.getInventory().clearContent();
         }
         ItemStack a = piece(Blocks.STONE, 5), b = piece(Blocks.STONE, 5), c = panel(Blocks.STONE);
         works(it + "piece onto a detail block", nooks(), false, ItemStack.EMPTY, () -> machine(who, a, OUT, Direction.EAST, BORDER), "extra=0,0,0,4,16,16,0", "[]", who == null ? "[1 Nook of " + DIAMOND + ", 1 Nook of " + DIAMOND + "]" : "[]");
         check("   costs one", a.getCount() == 4, name(a));
         works(it + "piece into air", null, false, ItemStack.EMPTY, () -> machine(who, b, OUT, Direction.EAST, BORDER), "extra=0,0,0,4,16,16,0", "[]", "[]");
         check("   costs one", b.getCount() == 4, name(b));
         works(it + "panel", shape(91, Blocks.DIRT), false, ItemStack.EMPTY, () -> machine(who, c, IN, Direction.UP, new Vec3(40.5, -59.0, 10.5)), "{minecraft:stone}", "[]", "[]");
         check("   costs one", c.getCount() == 2, name(c));
         works(it + "hammer", shape(0, Blocks.STONE), false, ItemStack.EMPTY, () -> machine(who, tool(GtnhArch.HAMMER), IN, Direction.UP, new Vec3(40.5, -59.0, 10.5)), "turn=1", "[]", "[]");
         works(it + "glow", shape(0, Blocks.STONE), false, ItemStack.EMPTY, () -> machine(who, tool(GtnhArch.GLOWBRUSH), IN, Direction.UP, new Vec3(40.5, -59.0, 10.5)), "glow=true", "[]", "[]");
         works(it + "chisel", clad(), false, ItemStack.EMPTY, () -> machine(who, tool(GtnhArch.CHISEL), IN, Direction.WEST, BORDER), "sec=null", "[]", "[1 Face Panel of " + DIAMOND + "]");
      }
      // what a dispenser or a block placer hands over: the place, nobody, and a direction
      ItemStack d = piece(Blocks.STONE, 5), e = ShapeItems.shape(0, Blocks.STONE.defaultBlockState(), 5, false);
      works("block placer: piece", null, false, ItemStack.EMPTY, () -> d.useOn(new DirectionalPlaceContext(level, IN, Direction.DOWN, d, Direction.UP)), "shape=202", "[]", "[]");
      check("   costs one", d.getCount() == 4, name(d));
      works("block placer: shape", null, false, ItemStack.EMPTY, () -> e.useOn(new DirectionalPlaceContext(level, IN, Direction.DOWN, e, Direction.UP)), "shape=0", "[]", "[]");
      check("   costs one", e.getCount() == 4, name(e));
   }

   private static void creative() {
      String it = "creative: ";
      works(it + "piece onto a detail block", nooks(), false, piece(Blocks.STONE, 5), ClaimTest::fromOutside, "extra=0,0,0,4,16,16,0", "[5 Panel of Stone]", "[]");
      works(it + "piece into air", null, false, piece(Blocks.STONE, 5), ClaimTest::fromOutside, "extra=0,0,0,4,16,16,0", "[5 Panel of Stone]", "[]");
      works(it + "panel over another", panelled(Blocks.DIAMOND_BLOCK), false, panel(Blocks.STONE), () -> onTop(false), "shape=91", "[3 Face Panel of Stone]", "[]");
      works(it + "chisel takes a panel", panelled(Blocks.DIAMOND_BLOCK), false, tool(GtnhArch.CHISEL), () -> onTop(true), "=null", "[1 " + chisel() + "]", "[]");
      works(it + "hammer", shape(0, Blocks.STONE), false, tool(GtnhArch.HAMMER), () -> onTop(false), "turn=1", "[1 " + name(tool(GtnhArch.HAMMER)).substring(2) + "]", "[]");
   }

   private static void adventure() {
      String it = "adventure mode: ";
      kept(it + "piece onto a detail block", nooks(), false, piece(Blocks.GLOWSTONE, 5), ClaimTest::fromOutside);
      kept(it + "piece into air", null, false, piece(Blocks.STONE, 5), ClaimTest::fromOutside);
      kept(it + "panel", shape(91, Blocks.STONE), false, panel(Blocks.GLOWSTONE), () -> onTop(false));
      kept(it + "chisel", panelled(Blocks.DIAMOND_BLOCK), false, tool(GtnhArch.CHISEL), () -> onTop(true));
      kept(it + "hammer", shape(0, Blocks.STONE), false, tool(GtnhArch.HAMMER), () -> onTop(false));
      kept(it + "glow", shape(0, Blocks.STONE), false, tool(GtnhArch.GLOWBRUSH), () -> onTop(false));
   }

   private record Click(String what, ShapeData inside, ItemStack in, boolean outside) {
   }

   /** real clicks on the client: a moment later it has to know the same as the server */
   private static void clicks(Minecraft mc, String who) {
      ItemStack stone = new ItemStack(Blocks.STONE, 5);
      List<Click> all = List.of(new Click("piece onto a detail block", nooks(), piece(Blocks.GLOWSTONE, 5), true), new Click("piece into air", null, piece(Blocks.STONE, 5), true),
         new Click("last piece", null, piece(Blocks.STONE, 1), true), new Click("light panel", shape(91, Blocks.STONE), panel(Blocks.GLOWSTONE), false), new Click("hammer", shape(0, Blocks.STONE), tool(GtnhArch.HAMMER), false),
         new Click("glow brush", shape(0, Blocks.STONE), tool(GtnhArch.GLOWBRUSH), false), new Click("chisel", clad(), tool(GtnhArch.CHISEL), false),
         new Click("whole shape", null, ShapeItems.shape(0, Blocks.STONE.defaultBlockState(), 5, false), true), new Click("a plain block", null, stone, true));
      String[] before = new String[1];
      String[] plain = new String[1];
      for (Click c : all) {
         if (who.equals("Common Protection") && (c.in == stone || c.what.equals("whole shape"))) {
            continue;
         }
         server(() -> {
            scene(c.inside, false);
            hand(sp, c.in.copy());
            before[0] = block(level, IN);
         });
         client(() -> mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, c.outside ? new BlockHitResult(BORDER, Direction.EAST, OUT, false) : new BlockHitResult(BORDER, Direction.WEST, IN, false)));
         server(() -> {
            String b = block(level, IN), i = pockets(sp);
            boolean changed = !b.equals(before[0]);
            mc.execute(() -> {
               String b2 = block(mc.level, IN), i2 = pockets(mc.player);
               String off = (b.equals(b2) ? "" : "\n   block " + b + "\n   the client says " + b2) + (i.equals(i2) ? "" : "\n   pockets " + i + ", the client says " + i2);
               if (!who.isEmpty() && c.what.equals("whole shape")) {
                  // a denied block is one too few on the client in the plain game too; it only must not be worse here
                  plain[0] = off.replace("Roof Tile of ", "");
                  check("click on " + who + "'s ground, whole shape", !changed && b.equals(b2), off);
               } else if (!who.isEmpty() && c.in == stone) {
                  check("   the client is as wrong about it as about a plain block", off.equals(plain[0]), off);
               } else {
                  check("click" + (who.isEmpty() ? "" : " on " + who + "'s ground") + ", " + c.what, changed == who.isEmpty() && off.isEmpty(), off);
               }
            });
         });
      }
   }

   /** items of a 1.20.1 world, also inside of others: they come out as the shape they were */
   private static void oldItems() {
      String[] kinds = {"{id:\"gtnh_arch:shape\",Count:5b,tag:{BlockEntityTag:{Shape:91,Base:{Name:\"minecraft:stone\"}},BlockStateTag:{glow:\"true\"}}}",
         "{id:\"gtnh_arch:shape\",Count:5b,tag:{Detail:4,BlockEntityTag:{Shape:202,Boxes:[I;0,0,0,16,4,16,0],Base:{Name:\"minecraft:stone\"}}}}",
         "{id:\"gtnh_arch:shape\",Count:5b,tag:{display:{Name:'{\"text\":\"My roof\"}'},BlockEntityTag:{Shape:3,Base:{Name:\"minecraft:oak_stairs\",Properties:{facing:\"east\",half:\"top\"}},Panels:{\"1\":{Name:\"minecraft:dirt\"}}}}}"};
      String[] wanted = {"shape=91, side=0, turn=0, offX=0, disc=0, base=Block{minecraft:stone}", "extra=0,0,0,16,4,16,0", "up=Block{minecraft:dirt}"};
      String[] around = {"%s", "{id:\"minecraft:shulker_box\",Count:1b,tag:{BlockEntityTag:{Items:[{Slot:0b,%s]}}}", "{id:\"minecraft:bundle\",Count:1b,tag:{Items:[%s]}}"};
      for (int k = 0; k < kinds.length; k++) {
         for (String a : around) {
            try {
               CompoundTag item = TagParser.parseCompoundFully(a.formatted(a.contains("Slot") ? kinds[k].substring(1) : kinds[k])), player = new CompoundTag();
               item.putByte("Slot", (byte) 0);
               ListTag inventory = new ListTag();
               inventory.add(item);
               player.put("Inventory", inventory);
               player = DataFixTypes.PLAYER.updateToCurrentVersion(DataFixers.getDataFixer(), player, 3465);
               ItemStack now = ItemStack.CODEC.parse(level.registryAccess().createSerializationContext(NbtOps.INSTANCE), player.getListOrEmpty("Inventory").getCompoundOrEmpty(0)).resultOrPartial().orElse(ItemStack.EMPTY);
               for (int depth = 0; depth < 2 && !(now.getItem() instanceof ShapeItem); depth++) {
                  var box = now.get(DataComponents.CONTAINER);
                  var bag = now.get(DataComponents.BUNDLE_CONTENTS);
                  now = box != null ? box.copyOne() : bag != null ? bag.itemCopyStream().findFirst().orElse(ItemStack.EMPTY) : now;
               }
               String is = now.getItem() instanceof ShapeItem ? String.valueOf(ShapeItems.dataOf(now)) : now.toString();
               check("1.20.1 " + (a.equals("%s") ? "item" : "item in " + a.substring(a.indexOf(':', 5) + 1, a.indexOf(',') - 1)), now.getCount() == 5 && is.contains(wanted[k]) && Detail.codeOf(now) == (k == 1 ? 4 : -1) && ShapeItems.glowOf(now) == (k == 0), is);
            } catch (Exception e) {
               failed.incrementAndGet();
               e.printStackTrace(System.out);
            }
         }
      }
   }
}
