package gtnharch.devtest;

import gtnharch.GtnhArch;
import gtnharch.ShapeBE;
import gtnharch.ShapeData;
import gtnharch.ShapeItem;
import gtnharch.ShapeItems;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Dev-only check (GTNH_ARCH_DEVTEST=guards): other mods must not lose, blank or multiply shapes. Runs the part of every
 * such mod that is installed (-Pbotania, -Pultimine, -Pnew, -Pwandsmod, -Peffortless), in survival. The other mods are
 * called by name, so none of them is needed to compile.
 */
final class GuardTest {
   private static final ShapeData DIAMOND = new ShapeData(0, 0, 0, 0, 0, Blocks.DIAMOND_BLOCK.defaultBlockState(), null, "");
   private static final ShapeData DIRT = new ShapeData(0, 0, 0, 0, 0, Blocks.DIRT.defaultBlockState(), null, "");
   private static final BlockPos A = new BlockPos(60, -60, 3);
   private static int ticks = -1;
   private static int failed, ran;
   private static ServerPlayer p;
   private static ServerLevel w;

   private GuardTest() {
   }

   static void tick() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player == null || mc.level == null || mc.getSingleplayerServer() == null) {
         return;
      }
      ticks++;
      if (ticks == 40 || ticks == 80) {
         mc.getSingleplayerServer().execute(() -> {
            p = mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID());
            w = (ServerLevel) p.level();
            if (ticks < 80) {
               p.setGameMode(GameType.SURVIVAL);
               p.setInvulnerable(true);
               clear();
               p.connection.teleport(60.5, -60, 0.5, 0F, 45F);
               return;
            }
            part("vazkii.botania.common.item.BlackHoleTalismanItem", GuardTest::botania);
            part("dev.ftb.mods.ftbultimine.FTBUltimine", GuardTest::ultimine);
            part("romelo333.notenoughwands.modules.buildingwands.items.SwappingWand", GuardTest::swapping);
            part("net.nicguzzo.wands.wand.PlayerWand", GuardTest::buildingWands);
            part(effortless("network.PacketHandler"), GuardTest::effortless);
            clear();
            set(A, DIAMOND);
            check(w.getBlockState(A).getMapColor(w, A) == Blocks.DIAMOND_BLOCK.defaultMapColor(), "a shape has the colour of its material on maps");
            System.out.println("[guards] " + (failed == 0 && ran > 0 ? "ALL OK" : failed + " FAILED") + ", " + ran + " mod(s)");
         });
      } else if (ticks == 120) {
         mc.stop();
      }
   }

   private interface Part {
      void run() throws Exception;
   }

   private static void part(String cls, Part part) {
      try {
         Class.forName(cls, false, GuardTest.class.getClassLoader());
      } catch (ClassNotFoundException | LinkageError e) {
         return;
      }
      ran++;
      clear();
      System.out.println("[guards] ---- " + cls);
      try {
         part.run();
      } catch (Throwable e) {
         Throwable t = e instanceof java.lang.reflect.InvocationTargetException i ? i.getCause() : e;
         t.printStackTrace(System.out);
         check(false, "ran without an error: " + t);
      }
   }

   private static void botania() throws Exception {
      AbstractContainerMenu menu = p.inventoryMenu;
      ItemStack shapes = ShapeItems.fromData(DIAMOND, false);
      shapes.setCount(64);
      // the talisman in the slot, the shapes on the mouse; then the other way round (slot 9 is the first of the bag)
      p.getInventory().setItem(9, stack("botania:black_hole_talisman"));
      menu.setCarried(shapes.copy());
      menu.clicked(9, 1, ClickType.PICKUP, p);
      check(carriedAndHeld(menu) == 64, "right click with shapes on the talisman keeps all 64: " + carriedAndHeld(menu));
      menu.setCarried(ItemStack.EMPTY);
      p.getInventory().clearContent();
      p.getInventory().setItem(9, shapes.copy());
      menu.setCarried(stack("botania:black_hole_talisman"));
      menu.clicked(9, 1, ClickType.PICKUP, p);
      check(carriedAndHeld(menu) == 64, "right click with the talisman on shapes keeps all 64: " + carriedAndHeld(menu));
      menu.setCarried(ItemStack.EMPTY);
      p.getInventory().clearContent();
      p.getInventory().setItem(9, stack("botania:black_hole_talisman"));
      menu.setCarried(new ItemStack(Blocks.STONE, 64));
      menu.clicked(9, 1, ClickType.PICKUP, p);
      check(menu.getCarried().isEmpty(), "it still takes stone");
      menu.setCarried(ItemStack.EMPTY);

      for (boolean shape : new boolean[]{false, true}) {
         clear();
         ItemStack lens = stack("botania:astrolabe"), tablet = stack("botania:mana_tablet");
         lens.getItem().getClass().getMethod("setBlock", ItemStack.class, BlockState.class).invoke(null, lens,
            shape ? GtnhArch.SHAPE.get().defaultBlockState() : Blocks.STONE.defaultBlockState());
         tablet.getItem().getClass().getMethod("setStackCreative", ItemStack.class).invoke(null, tablet);
         p.getInventory().setItem(0, lens);
         p.getInventory().setItem(1, tablet);
         ItemStack pay = shape ? shapes.copy() : new ItemStack(Blocks.STONE, 64);
         p.getInventory().setItem(2, pay);
         p.getInventory().selected = 0;
         lens.getItem().getClass().getMethod("placeAllBlocks", ItemStack.class, net.minecraft.world.entity.player.Player.class, InteractionHand.class)
            .invoke(lens.getItem(), lens, p, InteractionHand.MAIN_HAND);
         int placed = blocks(shape ? GtnhArch.SHAPE.get() : Blocks.STONE);
         if (shape) {
            check(placed == 0 && count(DIAMOND) == 64, "the astrolabe places and takes no shapes: " + placed + " placed, " + count(DIAMOND) + " left");
         } else {
            check(placed > 0 && items(Blocks.STONE) == 64 - placed, "the astrolabe works with stone: " + placed + " placed");
         }
      }
   }

   private static void ultimine() throws Exception {
      Class<?> c = Class.forName("dev.ftb.mods.ftbultimine.FTBUltimine");
      Field f = c.getDeclaredField("instance");
      f.setAccessible(true);
      Object data = c.getMethod("getOrCreatePlayerData", net.minecraft.world.entity.player.Player.class).invoke(f.get(null), p);
      data.getClass().getMethod("setPressed", boolean.class).invoke(data, true);
      p.getInventory().setItem(0, new ItemStack(Items.DIAMOND_PICKAXE));
      p.getInventory().selected = 0;
      for (int i = 0; i < 4; i++) {
         w.setBlock(A.east(i), Blocks.STONE.defaultBlockState(), 3);
      }
      mine();
      check(blocks(Blocks.STONE) == 0, "ultimine is on, it mined all the stone: " + blocks(Blocks.STONE) + " left");
      // diamond, diamond, dirt, diamond in a row, and a whole diamond block behind the first
      set(A, DIAMOND);
      set(A.east(1), DIAMOND);
      set(A.east(2), DIRT);
      set(A.east(3), DIAMOND);
      w.setBlock(A.south(), Blocks.DIAMOND_BLOCK.defaultBlockState(), 3);
      mine();
      check(at(A) == null && at(A.east(1)) == null, "the diamond shapes next to each other are mined");
      check(DIRT.equals(at(A.east(2))), "the dirt shape stays: " + at(A.east(2)));
      check(DIAMOND.equals(at(A.east(3))), "the diamond shape behind it stays");
      check(w.getBlockState(A.south()).is(Blocks.DIAMOND_BLOCK), "so does the diamond block");
      data.getClass().getMethod("setPressed", boolean.class).invoke(data, false);
   }

   private static void mine() {
      p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(A).subtract(0, 0.2, 0));
      p.setOldPosAndRot();
      p.gameMode.destroyBlock(A);
   }

   @SuppressWarnings({"unchecked", "rawtypes"})
   private static void swapping() throws Exception {
      Object usage = Class.forName("romelo333.notenoughwands.modules.wands.WandsConfiguration").getField("wandUsage").get(null);
      Object now = usage.getClass().getMethod("get").invoke(usage);
      usage.getClass().getMethod("set", Object.class).invoke(usage, Enum.valueOf((Class) now.getClass(), "XP"));
      p.giveExperienceLevels(60);
      BlockPos pick = A.east(4), mid = A.south(2);
      for (boolean shape : new boolean[]{false, true}) {
         clear();
         ItemStack wand = stack("notenoughwands:swapping_wand");
         p.getInventory().setItem(0, wand);
         p.getInventory().selected = 0;
         p.getInventory().setItem(1, new ItemStack(Blocks.OAK_PLANKS, 64));
         w.setBlock(pick, Blocks.OAK_PLANKS.defaultBlockState(), 3);
         for (BlockPos q : BlockPos.betweenClosed(mid.offset(-1, 0, -1), mid.offset(1, 0, 1))) {
            if (shape) {
               set(q.immutable(), q.equals(mid) ? DIAMOND : DIRT);
            } else {
               w.setBlock(q, Blocks.STONE.defaultBlockState(), 3);
            }
         }
         p.setShiftKeyDown(true);
         use(wand, pick);
         p.setShiftKeyDown(false);
         use(wand, mid);
         if (shape) {
            check(count(DIAMOND) == 0 && DIAMOND.equals(at(mid)) && items(Blocks.OAK_PLANKS) == 64,
               "no shapes swapped, no diamond ones handed out: " + count(DIAMOND) + " in the bag, " + at(mid));
         } else {
            check(items(Blocks.STONE) == 9 && w.getBlockState(mid).is(Blocks.OAK_PLANKS), "the wand swaps stone: " + items(Blocks.STONE));
         }
      }
      // the building wand, and its undo
      clear();
      set(A, DIAMOND);
      ItemStack wand = stack("notenoughwands:building_wand");
      p.getInventory().setItem(0, wand);
      give(DIAMOND, 3);
      give(DIRT, 3);
      use(wand, A);
      check(at(A.above()) != null && DIAMOND.equals(at(A.above()).upright()) && count(DIAMOND) == 2 && count(DIRT) == 3,
         "the building wand takes and places the same shape: " + at(A.above()));
      p.setShiftKeyDown(true);
      use(wand, A.above());
      p.setShiftKeyDown(false);
      check(blank() == 0 && at(A.above()) != null, "its undo hands out no blank shape: " + blank());
   }

   private static void buildingWands() throws Exception {
      Class<?> wandClass = Class.forName("net.nicguzzo.wands.wand.Wand");
      Object wand = Class.forName("net.nicguzzo.wands.wand.PlayerWand").getMethod("get", net.minecraft.world.entity.player.Player.class).invoke(null, p);
      Method go = null;
      for (Method m : wandClass.getMethods()) {
         go = m.getName().equals("do_or_preview") ? m : go;
      }
      for (int round = 0; round < 3; round++) {
         clear();
         ItemStack item = stack("wands:diamond_wand");
         p.getInventory().setItem(0, item);
         p.getInventory().selected = 0;
         if (round == 0) {
            w.setBlock(A, Blocks.STONE.defaultBlockState(), 3);
            p.getInventory().setItem(1, new ItemStack(Blocks.STONE, 10));
         } else {
            set(A, DIRT);
            if (round == 1) {
               give(DIAMOND, 10);
            } else {
               ItemStack bag = stack("wands:magic_bag_1");
               Class<?> b = bag.getItem().getClass();
               b.getMethod("setItem", ItemStack.class, ItemStack.class, Level.class).invoke(null, bag, ShapeItems.fromData(DIAMOND, false), w);
               b.getMethod("inc", ItemStack.class, int.class).invoke(null, bag, 10);
               p.getInventory().setItem(1, bag);
            }
         }
         wandClass.getMethod("setP1", BlockPos.class).invoke(wand, A);
         wandClass.getMethod("setP2", BlockPos.class).invoke(wand, (Object) null);
         // near the east edge of the top: the wand places the next one there
         go.invoke(wand, p, w, w.getBlockState(A), A, Direction.UP, Vec3.atCenterOf(A).add(0.4, 0.5, 0), item, item.getItem(), true);
         wandClass.getMethod("clear", boolean.class).invoke(wand, false);
         if (round == 0) {
            check(items(Blocks.STONE) < 10 && blocks(Blocks.STONE) == 1 + 10 - items(Blocks.STONE), "the wand builds with stone: " + blocks(Blocks.STONE));
         } else if (round == 1) {
            check(blocks(GtnhArch.SHAPE.get()) == 1 && count(DIAMOND) == 10, "no shape placed or taken: " + blocks(GtnhArch.SHAPE.get()) + ", " + count(DIAMOND));
         } else {
            ItemStack bag = p.getInventory().getItem(1);
            Object left = bag.getItem().getClass().getMethod("getTotal", ItemStack.class).invoke(null, bag);
            check(blocks(GtnhArch.SHAPE.get()) == 1 && left.equals(10), "nor from a magic bag: " + blocks(GtnhArch.SHAPE.get()) + ", " + left);
         }
      }
   }

   /** 4.2 has a copy of all its classes for each loader */
   private static String effortless(String cls) {
      for (String start : new String[]{"neoforge.", "fabric.", ""}) {
         try {
            return Class.forName(start + "nl.requios.effortlessbuilding." + cls, false, GuardTest.class.getClassLoader()).getName();
         } catch (ClassNotFoundException | LinkageError e) {
            // the next one
         }
      }
      return "none";
   }

   private static void effortless() throws Exception {
      Object config = Class.forName(effortless("config.ServerConfig")).getField("INSTANCE").get(null);
      config.getClass().getField("survivalOnlyPlacedBlocks").set(config, false);
      p.getInventory().selected = 0;
      // building: the right shape is paid and placed
      set(A.south(2), DIRT);
      give(DIAMOND, 10);
      give(DIRT, 10);
      line("Place", "ONLY_AIR");
      check(at(A) != null && DIAMOND.equals(at(A).upright()) && DIAMOND.equals(at(A.east(2)).upright()) && count(DIAMOND) == 7 && count(DIRT) == 10,
         "places the held shape and takes 3: " + at(A) + ", " + count(DIAMOND));
      undo();
      check(blank() == 0 && count(DIAMOND) == 7 && blocks(GtnhArch.SHAPE.get()) == 4, "undo hands out no blank shapes: " + blank());
      // replacing them with planks, breaking them: the real shapes come back
      p.getInventory().setItem(0, new ItemStack(Blocks.OAK_PLANKS, 10));
      int had = count(DIAMOND);
      line("Place", "BLOCKS_AND_AIR");
      check(w.getBlockState(A).is(Blocks.OAK_PLANKS) && count(DIAMOND) == had + 3 && blank() == 0, "replaced shapes come back whole: " + count(DIAMOND) + ", " + blank() + " blank");
      undo();
      check(count(DIAMOND) == had + 3 && blank() == 0 && blocks(GtnhArch.SHAPE.get()) == 1, "undoing that takes no shape: " + count(DIAMOND));
      clear();
      set(A, DIAMOND);
      set(A.east(1), DIRT);
      set(A.east(2), DIAMOND);
      line("Break", null);
      check(blocks(GtnhArch.SHAPE.get()) == 0 && count(DIAMOND) == 2 && count(DIRT) == 1 && blank() == 0,
         "broken shapes come back whole: " + count(DIAMOND) + " + " + count(DIRT) + ", " + blank() + " blank");
      undo();
      check(blocks(GtnhArch.SHAPE.get()) == 0 && count(DIAMOND) == 2 && count(DIRT) == 1, "undoing that takes no shape");
      Method trigger = Class.forName(effortless("buildpipeline.BuildPipeline")).getMethod("isBuildTriggerItem", ItemStack.class);
      check(trigger.invoke(null, new ItemStack(GtnhArch.SHAPE_ITEM.get())).equals(false) && trigger.invoke(null, ShapeItems.fromData(DIRT, false)).equals(true),
         "the randomizer gets no blank shapes");
      clear();
      w.setBlock(A, Blocks.STONE.defaultBlockState(), 3);
      line("Break", null);
      check(items(Blocks.STONE) + items(Blocks.COBBLESTONE) == 1 || blocks(Blocks.STONE) == 0, "other blocks break as before");
   }

   private static void undo() throws Exception {
      Class.forName(effortless("utilities.UndoManager")).getMethod("undo", ServerPlayer.class).invoke(null, p);
   }

   /** what the server does with a line of three from A to the east */
   @SuppressWarnings({"unchecked", "rawtypes"})
   private static void line(String what, String replace) throws Exception {
      Constructor<?> c = Class.forName(effortless("network." + what + "BuildModePacket")).getDeclaredConstructors()[0];
      Class<?>[] types = c.getParameterTypes();
      Object[] args = new Object[types.length];
      int pos = 0;
      for (int i = 0; i < types.length; i++) {
         String name = types[i].getSimpleName();
         args[i] = switch (name) {
            case "BuildModeEnum" -> Enum.valueOf((Class) types[i], "LINE");
            case "ActionEnum" -> Enum.valueOf((Class) types[i], "FULL");
            case "ReplaceMode" -> Enum.valueOf((Class) types[i], replace);
            case "BlockPos" -> new BlockPos[]{A, A.east(2), null}[pos++];
            case "Direction" -> Direction.UP;
            case "Vec3" -> Vec3.atCenterOf(A);
            default -> false;
         };
      }
      for (Method m : Class.forName(effortless("network.PacketHandler")).getMethods()) {
         if (m.getName().equals("handle" + what + "BuildMode")) {
            m.invoke(null, c.newInstance(args), p);
         }
      }
   }

   private static void use(ItemStack item, BlockPos at) {
      item.useOn(new UseOnContext(p, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at).add(0, 0.5, 0), Direction.UP, at, false)));
   }

   private static void clear() {
      for (BlockPos q : BlockPos.betweenClosed(52, -60, -4, 70, -54, 12)) {
         w.setBlock(q, Blocks.AIR.defaultBlockState(), 2);
      }
      w.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, p.getBoundingBox().inflate(30)).forEach(net.minecraft.world.entity.Entity::discard);
      p.getInventory().clearContent();
   }

   private static void check(boolean ok, String what) {
      System.out.println("[guards] " + (ok ? "ok   " : "FAIL ") + what);
      failed += ok ? 0 : 1;
   }

   private static ItemStack stack(String id) {
      for (Item i : BuiltInRegistries.ITEM) {
         if (BuiltInRegistries.ITEM.getKey(i).toString().equals(id)) {
            return new ItemStack(i);
         }
      }
      throw new IllegalStateException("no item " + id);
   }

   private static void set(BlockPos pos, ShapeData data) {
      w.setBlock(pos, GtnhArch.SHAPE.get().defaultBlockState(), 3);
      ((ShapeBE) w.getBlockEntity(pos)).setData(data);
   }

   private static ShapeData at(BlockPos pos) {
      return w.getBlockEntity(pos) instanceof ShapeBE be ? be.data() : null;
   }

   private static void give(ShapeData data, int n) {
      ItemStack s = ShapeItems.fromData(data, false);
      s.setCount(n);
      p.getInventory().add(s);
   }

   private static int count(ShapeData data) {
      return bag().stream().filter(s -> s.getItem() instanceof ShapeItem && data.equals(ShapeItems.dataOf(s))).mapToInt(ItemStack::getCount).sum();
   }

   private static int blank() {
      return bag().stream().filter(s -> s.getItem() instanceof ShapeItem && ShapeItems.dataOf(s) == null).mapToInt(ItemStack::getCount).sum();
   }

   private static int items(Block b) {
      return bag().stream().filter(s -> s.is(b.asItem())).mapToInt(ItemStack::getCount).sum();
   }

   private static List<ItemStack> bag() {
      return java.util.stream.IntStream.range(0, 36).mapToObj(i -> p.getInventory().getItem(i)).toList();
   }

   private static int carriedAndHeld(AbstractContainerMenu menu) {
      ItemStack c = menu.getCarried();
      return count(DIAMOND) + (c.getItem() instanceof ShapeItem && DIAMOND.equals(ShapeItems.dataOf(c)) ? c.getCount() : 0);
   }

   private static int blocks(Block b) {
      int n = 0;
      for (BlockPos q : BlockPos.betweenClosed(52, -60, -4, 70, -54, 12)) {
         n += w.getBlockState(q).is(b) ? 1 : 0;
      }
      return n;
   }
}
