package gtnharch.devtest;

import gtnharch.GtnhArch;
import gtnharch.Panels;
import gtnharch.ShapeBE;
import gtnharch.ShapeBlock;
import gtnharch.ShapeData;
import gtnharch.ShapeItem;
import gtnharch.ShapeItems;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.Set;
import java.util.TreeSet;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Dev-only check (GTNH_ARCH_DEVTEST=wand with -Pwand): a construction wand or stick on shapes. The mods of that family
 * have the same classes in different packages, so it goes through reflection.
 */
final class WandTest {
   private static final ShapeData ROOF = new ShapeData(0, 1, 2, 0, 0, Blocks.DIAMOND_BLOCK.defaultBlockState(), null, "",
      Panels.NONE.with(1, Blocks.GOLD_BLOCK.defaultBlockState()));
   private static final ShapeData DIRT = new ShapeData(0, 1, 2, 0, 0, Blocks.DIRT.defaultBlockState(), null, "");
   private static final ShapeData STAIRS = new ShapeData(91, 0, 1, 0, 0, Blocks.OAK_PLANKS.defaultBlockState(), null, "");
   private static final ShapeData LAMP = new ShapeData(90, 0, 3, 0, 0, Blocks.GLOWSTONE.defaultBlockState(), null, "");
   private static final BlockPos A = new BlockPos(40, -60, 6), UP = A.above();
   private static final String[] PACKAGES = {"nadiendev.constructionwand.", "thetadev.constructionwand.", "dev.polaris_light.constructionwand.",
      "mrbysco.constructionstick."};
   private static int ticks = -1, lastTick = -1;
   private static int failed;
   /** how often something was taken out of the container that claims to hold every block */
   private static int robbed;
   private static String pkg;
   private static boolean stick;

   private WandTest() {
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
      ServerLevel w = (ServerLevel) p.level();
      BlockHitResult top = hit(A.east(2), Direction.UP);
      Step step = switch (ticks) {
         case 40 -> () -> {
            for (String s : PACKAGES) {
               try {
                  Class.forName(s + "containers.ContainerManager");
                  pkg = s;
               } catch (ClassNotFoundException e) {
                  // not this one
               }
            }
            stick = pkg.contains("stick");
            System.out.println("[wand] testing " + pkg);
            // the flat test world is full of slimes, which would kill the player half way through
            mc.getSingleplayerServer().setDifficulty(net.minecraft.world.Difficulty.PEACEFUL, true);
            p.connection.teleport(42.5, -60, 0.5, 0F, 20F);
            liar();
         };
         // ---- five diamond roofs and one of oak stairs; items for three, and others that must not pay
         case 60 -> () -> {
            start(p, w, GameType.SURVIVAL);
            row(w, 5, ROOF);
            set(w, A.east(5), STAIRS);
            give(p, DIRT, 5);
            give(p, ROOF, 3);
            give(p, STAIRS, 5);
         };
         case 80 -> () -> {
            click(p, w, top);
            check(placed(w, ROOF) == 3, "three copies, for three items: " + placed(w, ROOF) + " " + at(w, UP.east(2)));
            check(w.getBlockState(UP.east(5)).isAir(), "none on the stairs next to them");
            check(count(p, ROOF) == 0 && count(p, STAIRS) == 5 && count(p, DIRT) == 5, "took the roofs and nothing else: " + bag(p));
            undo(p, w, UP.east(2));
            check(placed(w, null) == 0, "undo took them away: " + placed(w, null));
            check(count(p, ROOF) == 3 && count(p, STAIRS) == 5 && count(p, DIRT) == 5, "undo gave them back: " + bag(p));
         };
         // ---- one of them is another shape by the time of the undo, one was mined
         case 100 -> () -> {
            click(p, w, top);
            set(w, UP.east(2), STAIRS);
            w.setBlock(UP.east(1), Blocks.AIR.defaultBlockState(), 3);
            undo(p, w, UP.east(2));
            check(count(p, ROOF) == 1 && STAIRS.equals(at(w, UP.east(2))), "undo leaves a changed block alone: " + bag(p) + at(w, UP.east(2)));
            start(p, w, GameType.SURVIVAL);
            row(w, 5, ROOF);
            give(p, DIRT, 5);
            click(p, w, top);
            check(placed(w, null) == 0 && count(p, DIRT) == 5 && robbed == 0, "only dirt roofs and a liar: nothing happens " + robbed);
         };
         // ---- every way of holding it
         case 120 -> () -> {
            start(p, w, GameType.SURVIVAL);
            for (int i = 0; i < 4; i++) {
               w.setBlock(A.east(i), Blocks.STONE.defaultBlockState(), 3);
            }
            off(p, STAIRS, 2);
            give(p, DIRT, 3);
            click(p, w, top);
            check(placed(w, null) == 2 && at(w, UP.east(2)).upright().equals(STAIRS.upright()), "held stairs on stone: " + placed(w, null) + at(w, UP.east(2)));
            check(p.getOffhandItem().isEmpty() && count(p, DIRT) == 3, "paid from the off hand");
            undo(p, w, UP.east(2));
            check(placed(w, null) == 0 && count(p, STAIRS) == 2, "undo: " + placed(w, null) + ", " + bag(p));
         };
         case 140 -> () -> {
            start(p, w, GameType.SURVIVAL);
            row(w, 5, ROOF);
            off(p, STAIRS, 9);
            give(p, ROOF, 9);
            click(p, w, top);
            check(placed(w, STAIRS.upright()) + placed(w, null) >= 5 && count(p, ROOF) == 9 && p.getOffhandItem().getCount() == 4,
               "held stairs on roofs: " + at(w, UP.east(2)) + " " + p.getOffhandItem().getCount());
         };
         case 160 -> () -> {
            start(p, w, GameType.SURVIVAL);
            for (int i = 0; i < 3; i++) {
               set(w, A.east(i), LAMP);
               w.setBlock(A.east(i), w.getBlockState(A.east(i)).setValue(ShapeBlock.GLOW, true), 3);
            }
            give(p, LAMP, 2);
            click(p, w, top);
            check(placed(w, LAMP) == 2 && w.getBlockState(UP.east(2)).getValue(ShapeBlock.GLOW), "a glowing one glows: " + w.getBlockState(UP.east(2)));
         };
         // ---- random blocks from the hotbar: still only the clicked shape
         case 180 -> () -> {
            start(p, w, GameType.SURVIVAL);
            row(w, 5, ROOF);
            give(p, DIRT, 4);
            give(p, ROOF, 2);
            Object options = options(p.getMainHandItem());
            call(field(options, "random"), "setValueString", "yes");
            click(p, w, top);
            check(placed(w, ROOF) == 2 && placed(w, null) == 2 && count(p, DIRT) == 4, "random mode: " + placed(w, null) + ", " + bag(p));
         };
         // ---- creative mode
         case 200 -> () -> {
            start(p, w, GameType.CREATIVE);
            row(w, 5, ROOF);
            click(p, w, top);
            check(placed(w, ROOF) == 5, "creative: " + placed(w, ROOF));
            undo(p, w, UP.east(2));
            check(placed(w, null) == 0 && count(p, ROOF) == 0, "creative undo: " + placed(w, null));
            click(p, w, top);
            p.setGameMode(GameType.SURVIVAL);
            undo(p, w, UP.east(2));
            check(placed(w, null) == 0 && count(p, ROOF) == 0, "nothing is given back for free ones: " + bag(p));
            p.setGameMode(GameType.CREATIVE);
            core(p.getMainHandItem(), stick ? "template_destruction" : "core_destruction");
            click(p, w, top);
            check(w.getBlockState(A.east(2)).isAir(), "destroyed");
            undo(p, w, A.east(2));
            check(ROOF.equals(at(w, A.east(2))), "undo brought it back: " + at(w, A.east(2)));
            p.setGameMode(GameType.SURVIVAL);
            click(p, w, top);
            check(ROOF.equals(at(w, A.east(2))), "survival: shapes stay");
         };
         // ---- putting shapes in place of other blocks
         case 220 -> () -> {
            start(p, w, GameType.SURVIVAL);
            for (int i = 0; i < 4; i++) {
               w.setBlock(A.east(i), Blocks.STONE.defaultBlockState(), 3);
            }
            give(p, DIRT, 5);
            if (stick) {
               off(p, STAIRS, 2);
               if (!core(p.getMainHandItem(), "template_replacement")) {
                  return;
               }
               click(p, w, top);
               check(below(w, STAIRS) == 2 && p.getOffhandItem().isEmpty() && count(p, DIRT) == 5, "replaced two: " + below(w, STAIRS) + at(w, A.east(2)));
               start(p, w, GameType.CREATIVE);
               for (int i = 0; i < 4; i++) {
                  w.setBlock(A.east(i), Blocks.STONE.defaultBlockState(), 3);
               }
               off(p, STAIRS, 1);
               core(p.getMainHandItem(), "template_replacement");
               click(p, w, top);
               check(below(w, STAIRS) == 4, "replaced in creative: " + below(w, STAIRS));
            } else if (core(p.getMainHandItem(), "core_exchange")) {
               set(w, A.east(6), ROOF);
               Method select = method(Class.forName(pkg + "wand.action.ActionExchange"), "selectReplacementBlock");
               select.invoke(null, w, p, A.east(6));
               give(p, ROOF, 2);
               click(p, w, top);
               check(below(w, ROOF) == 2 && count(p, ROOF) == 0 && count(p, DIRT) == 5, "exchanged two: " + below(w, ROOF) + bag(p));
               BlockPos one = A.east(ROOF.equals(at(w, A.east(1))) ? 1 : 3);
               w.setBlock(one, Blocks.BRICKS.defaultBlockState(), 3);
               undo(p, w, A.east(2));
               check(w.getBlockState(A.east(2)).is(Blocks.STONE) && count(p, ROOF) == 1, "undo: stone again, one roof back: " + bag(p));
               check(w.getBlockState(one).is(Blocks.BRICKS), "undo leaves a changed block alone");
               select.invoke(null, w, p, A.east(2));
               click(p, w, top);
               check(count(p, ROOF) == 1 && count(p, DIRT) == 5, "stone chosen again: no shape is used");
            }
         };
         // ---- the preview says the same as the click
         case 240 -> () -> {
            start(p, w, GameType.SURVIVAL);
            row(w, 5, ROOF);
            give(p, DIRT, 5);
            give(p, ROOF, 3);
         };
         default -> null;
      };
      if (step != null) {
         mc.getSingleplayerServer().execute(() -> run(step));
      }
      if (ticks == 270) {
         run(() -> {
            Player me = mc.player;
            Method job = null;
            for (Class<?> c = me.getMainHandItem().getItem().getClass(); c != null && job == null; c = c.getSuperclass()) {
               job = method(c, stick ? "getStickJob" : "getWandJob");
            }
            int n = ((Set<?>) call(job.invoke(null, me, me.level(), top, me.getMainHandItem()), "getBlockPositions")).size();
            check(n == 3, "preview shows three: " + n + ", client has " + count(me, ROOF) + " in " + at(me.level(), A.east(2)));
         });
      }
      if (ticks == 280) {
         System.out.println("[wand] " + (failed == 0 ? "ALL OK" : failed + " FAILED"));
         mc.stop();
      }
   }

   private interface Step {
      void run() throws Exception;
   }

   private static void run(Step step) {
      try {
         step.run();
      } catch (Throwable t) {
         t.printStackTrace();
         check(false, "step " + t);
      }
   }

   private static void check(boolean ok, String what) {
      System.out.println("[wand] " + (ok ? "ok   " : "FAIL ") + what);
      failed += ok ? 0 : 1;
   }

   /** an empty place, and a new wand in the hand next to a container that claims to hold 64 of everything */
   private static void start(ServerPlayer p, ServerLevel w, GameType mode) {
      for (BlockPos q : BlockPos.betweenClosed(36, -60, 3, 50, -56, 10)) {
         w.setBlock(q, Blocks.AIR.defaultBlockState(), 3);
      }
      // the wands place nothing where a living thing stands, and the test world has some
      for (var e : w.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, new net.minecraft.world.phys.AABB(34, -62, 1, 52, -54, 12))) {
         if (!(e instanceof Player)) {
            System.out.println("[wand] moved away: " + e);
            e.discard();
         }
      }
      p.setGameMode(mode);
      p.getInventory().clearContent();
      p.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
      p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item(stick ? "netherite_stick" : "infinity_wand")));
      p.getInventory().setItem(20, new ItemStack(Items.ENDER_PEARL));
   }

   private static Item item(String name) {
      for (Item i : BuiltInRegistries.ITEM) {
         if (BuiltInRegistries.ITEM.getKey(i).toString().equals((stick ? "constructionstick:" : "constructionwand:") + name)) {
            return i;
         }
      }
      return null;
   }

   private static Object main() throws ReflectiveOperationException {
      Class<?> c = Class.forName(pkg + (stick ? "ConstructionStick" : "ConstructionWand"));
      for (Field f : c.getFields()) {
         if (f.getName().equals("instance")) {
            return f.get(null);
         }
      }
      return c;
   }

   private static Object field(Object of, String name) throws ReflectiveOperationException {
      Class<?> c = of instanceof Class<?> k ? k : of.getClass();
      return c.getField(name).get(of);
   }

   private static Method method(Class<?> c, String name) {
      for (Method m : c.getDeclaredMethods()) {
         if (m.getName().equals(name) && !m.isBridge()) {
            m.setAccessible(true);
            return m;
         }
      }
      return null;
   }

   private static Object call(Object of, String name, Object... args) throws ReflectiveOperationException {
      Method m = null;
      for (Class<?> c = of.getClass(); c != null && m == null; c = c.getSuperclass()) {
         m = method(c, name);
      }
      return m.invoke(of, args);
   }

   /** Botania's Black Hole Talisman and the like: they go by the block's name */
   private static void liar() throws ReflectiveOperationException {
      Class<?> api = Class.forName(pkg + "api.IContainerHandler");
      Object handler = Proxy.newProxyInstance(api.getClassLoader(), new Class<?>[]{api}, (proxy, m, args) -> switch (m.getName()) {
         case "matches" -> ((ItemStack) args[args.length - 1]).is(Items.ENDER_PEARL);
         case "countItems" -> 64;
         case "useItems" -> {
            robbed++;
            yield 0;
         }
         case "getSignature" -> 1;
         case "equals" -> proxy == args[0];
         case "hashCode" -> 1;
         default -> "liar";
      });
      call(field(main(), "containerManager"), "register", handler);
   }

   private static Object options(ItemStack wand) throws ReflectiveOperationException {
      return Class.forName(pkg + "basics.option." + (stick ? "StickOptions" : "WandOptions")).getConstructor(ItemStack.class).newInstance(wand);
   }

   /** puts a core into the wand and switches to it; false when this version has none like it */
   private static boolean core(ItemStack wand, String name) throws ReflectiveOperationException {
      Item core = item(name);
      if (core == null) {
         System.out.println("[wand] has no " + name);
         return false;
      }
      if (!stick) {
         call(options(wand), "addUpgrade", core);
         call(field(options(wand), "cores"), "set", core);
      } else {
         Object options = options(wand);
         for (Field f : options.getClass().getFields()) {
            if (f.getName().equals("tag")) {
               ((net.minecraft.nbt.CompoundTag) f.get(options)).putBoolean((String) call(core, "getUpgradeKey"), true);
            }
         }
         for (Method m : ItemStack.class.getMethods()) {
            if (m.getName().equals("set") && m.getParameterCount() == 2 && m.getParameterTypes()[1] == Object.class
               && m.getParameterTypes()[0].getSimpleName().equals("DataComponentType")) {
               m.invoke(wand, call(core, "getStickComponent"), true);
            }
         }
         if (!((java.util.List<?>) call(field(options(wand), "upgrades"), "getUpgrades")).contains(core)) {
            System.out.println("[wand] could not add " + name);
            return false;
         }
         call(field(options(wand), "upgrades"), "set", core);
      }
      return true;
   }

   private static BlockHitResult hit(BlockPos at, Direction face) {
      return new BlockHitResult(Vec3.atCenterOf(at).add(0.2, face.getStepY() * 0.5, 0.1), face, at, false);
   }

   private static void click(ServerPlayer p, ServerLevel w, BlockHitResult hit) {
      p.gameMode.useItemOn(p, w, p.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
   }

   private static void undo(ServerPlayer p, ServerLevel w, BlockPos at) throws ReflectiveOperationException {
      Object history = field(main(), "undoHistory");
      // the KOTS version wants two keys
      boolean two = method(history.getClass(), "updateClient").getParameterCount() == 3;
      call(history, "updateClient", two ? new Object[]{p, true, true} : new Object[]{p, true});
      call(history, "undo", p, w, at);
      call(history, "updateClient", two ? new Object[]{p, false, false} : new Object[]{p, false});
   }

   private static void row(ServerLevel w, int n, ShapeData data) {
      for (int i = 0; i < n; i++) {
         set(w, A.east(i), data);
      }
   }

   private static void set(ServerLevel w, BlockPos pos, ShapeData data) {
      w.setBlock(pos, GtnhArch.SHAPE.get().defaultBlockState(), 3);
      ((ShapeBE) w.getBlockEntity(pos)).setData(data);
   }

   private static ShapeData at(Level w, BlockPos pos) {
      return w.getBlockEntity(pos) instanceof ShapeBE be ? be.data() : null;
   }

   /** how many of exactly this shape lie on the row, or how many blocks at all */
   private static int placed(ServerLevel w, ShapeData data) {
      int n = 0;
      for (int i = -3; i < 9; i++) {
         n += data == null ? w.getBlockState(UP.east(i)).isAir() ? 0 : 1 : data.equals(at(w, UP.east(i))) ? 1 : 0;
      }
      return n;
   }

   private static int below(ServerLevel w, ShapeData kind) {
      int n = 0;
      for (int i = 0; i < 4; i++) {
         ShapeData d = at(w, A.east(i));
         n += d != null && d.upright().equals(kind.upright()) ? 1 : 0;
      }
      return n;
   }

   private static ItemStack stack(ShapeData data, int n) {
      ItemStack s = ShapeItems.fromData(data, false);
      s.setCount(n);
      return s;
   }

   private static void give(ServerPlayer p, ShapeData data, int n) {
      p.getInventory().add(stack(data, n));
   }

   private static void off(ServerPlayer p, ShapeData data, int n) {
      p.setItemInHand(InteractionHand.OFF_HAND, stack(data, n));
   }

   private static int count(Player p, ShapeData data) {
      int n = 0;
      for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
         ItemStack s = p.getInventory().getItem(i);
         n += s.getItem() instanceof ShapeItem && ShapeItems.sameShape(s, ShapeItems.fromData(data, false)) ? s.getCount() : 0;
      }
      return n;
   }

   private static String bag(ServerPlayer p) {
      Set<String> all = new TreeSet<>();
      for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
         ItemStack s = p.getInventory().getItem(i);
         if (s.getItem() instanceof ShapeItem) {
            all.add(s.getCount() + " " + ShapeItems.baseOf(s).getBlock().getName().getString());
         }
      }
      return all.toString();
   }
}
