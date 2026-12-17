package gtnharch.devtest;

import gtnharch.Detail;
import gtnharch.GtnhArch;
import gtnharch.SawbenchBE;
import gtnharch.SawbenchMenu;
import gtnharch.ShapeItems;
import gtnharch.geom.ShapeTable;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.phys.AABB;

/**
 * Dev-only proof for the Sawbench (GTNH_ARCH_DEVTEST=prove). Other tests try some ways to use it, this one tries all: from a
 * few blocks in a few free slots it goes through every situation that any order of clicks can lead to, and looks at every
 * click in every one of them. A click may never make or lose material. The bench is the real one, not a model of it.
 */
final class ProveTest {
   /** one situation: what lies where (item number and count), and what the bench is set to */
   private record State(int[] v) {
      @Override
      public boolean equals(Object o) {
         return o instanceof State s && Arrays.equals(this.v, s.v);
      }

      @Override
      public int hashCode() {
         return Arrays.hashCode(this.v);
      }
   }

   private record Click(int who, int slot, int button, ContainerInput type, int[] drag) {
   }

   /** @param shapes page and place on it of what can be picked; with the slabs or blocks to begin with, and the second player */
   private record Scene(String name, ItemStack[] start, int[][] shapes, boolean second, boolean packed) {
   }

   /** inventory slots that take part, the others are full: one of the bag, two of the belt, the other hand */
   private static final int[] INV = {9, 0, 1, 40};
   /** the same in the menu (the other hand is not in it) */
   private static final int[] MENU = {2, 29, 30};
   private static final List<Scene> SCENES = new ArrayList<>();
   private static final List<ItemStack> KINDS = new ArrayList<>();
   private static final Map<State, State> FROM = new HashMap<>();
   private static final Map<State, String> BY = new HashMap<>();
   private static final ArrayDeque<State> TODO = new ArrayDeque<>();
   private static final int LIMIT = 250000;
   private static int wait = 60, scene = -1, failed, allStates;
   private static long clicks, allClicks;
   private static volatile boolean busy, over;
   private static ServerPlayer sp;
   private static ServerLevel level;
   private static SawbenchBE be;
   private static Inventory[] inv;
   private static SawbenchMenu[] menus;
   private static List<Click> moves;

   private ProveTest() {
   }

   static void tick() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player == null || mc.getSingleplayerServer() == null || --wait > 0 || busy) {
         return;
      }
      if (over) {
         System.out.println(failed == 0 ? "[prove] ALL OK " + allStates + " situations, " + allClicks + " clicks" : "[prove] " + failed + " FAILED");
         mc.stop();
         wait = 100000;
         return;
      }
      MinecraftServer server = mc.getSingleplayerServer();
      busy = true;
      server.execute(() -> {
         try {
            if (scene < 0) {
               sp = server.getPlayerList().getPlayer(mc.player.getUUID());
               level = server.overworld();
               // where things lie on the ground can only be seen once the place is loaded
               sp.setPos(20.5, -59.0, 22.5);
               dropped();
               level.addFreshEntity(new ItemEntity(level, 20.5, -59.0, 22.5, new ItemStack(Blocks.OAK_PLANKS)));
               if (dropped() != 1.0) {
                  busy = false;
                  wait = 20;
                  return;
               }
               setUp();
            }
            slice();
         } catch (Throwable t) {
            t.printStackTrace(System.out);
            failed++;
            over = true;
         }
         busy = false;
      });
   }

   private static void setUp() {
      sp.setGameMode(GameType.SURVIVAL);
      // a slime once killed the player halfway through, and emptied the pockets
      level.getServer().getCommands().performPrefixedCommand(level.getServer().createCommandSourceStack(), "difficulty peaceful");
      ItemStack planks = new ItemStack(Blocks.OAK_PLANKS), slab = new ItemStack(Blocks.OAK_SLAB), none = ItemStack.EMPTY;
      // pages and places: Roof Tile (1 block makes 2), 2 blocks make 3, 3 blocks make 4, 1 block makes 5, Face Panel (16), a detail block
      int[] tile = {0, 0}, two = {0, 2}, three = {5, 1}, five = {4, 10}, panel = {5, 15}, detail = {Detail.PAGE, 3};
      SCENES.add(new Scene("two blocks, roof tiles", new ItemStack[]{planks.copyWithCount(2), none, none, none}, new int[][]{tile, two}, false, false));
      SCENES.add(new Scene("three blocks for one shape", new ItemStack[]{planks.copyWithCount(3), none, none, none}, new int[][]{three}, false, true));
      SCENES.add(new Scene("slabs and a block", new ItemStack[]{slab.copyWithCount(2), planks.copyWithCount(1), none, none}, new int[][]{tile}, false, false));
      SCENES.add(new Scene("one block makes five", new ItemStack[]{planks.copyWithCount(1), none, none, none}, new int[][]{five}, false, true));
      if (System.getenv("GTNH_ARCH_PROVE_ALL") != null) {
         // ten million clicks, four minutes
         SCENES.add(new Scene("face panels, hardly any room", new ItemStack[]{planks.copyWithCount(1), none, none, none}, new int[][]{panel}, false, true));
         SCENES.add(new Scene("detail pieces, a slab and a block", new ItemStack[]{slab.copyWithCount(1), planks.copyWithCount(1), none, none}, new int[][]{detail}, false, true));
      }
      SCENES.add(new Scene("detail pieces from one slab", new ItemStack[]{slab.copyWithCount(1), none, none, none}, new int[][]{detail}, false, true));
      // two roof tiles go to the stack of 63, one fits: the other one must not be lost
      SCENES.add(new Scene(NEARLY_FULL, new ItemStack[]{planks.copyWithCount(2), gtnharch.ShapeItems.shape(gtnharch.geom.ShapeTable.PAGES[0][0], Blocks.OAK_PLANKS.defaultBlockState(), 63, false), new ItemStack(Items.SHEARS), new ItemStack(Items.SHEARS)}, new int[][]{tile}, false, true));
      SCENES.add(new Scene("two players at one bench", new ItemStack[]{planks.copyWithCount(2), none, none, none}, new int[][]{tile}, true, true));
      next();
   }

   private static void next() {
      if (++scene >= SCENES.size()) {
         over = true;
         return;
      }
      Scene s = SCENES.get(scene);
      BlockPos p = new BlockPos(20, -60, 20);
      level.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
      level.setBlock(p, GtnhArch.SAWBENCH.get().defaultBlockState(), 3);
      be = (SawbenchBE) level.getBlockEntity(p);
      sp.setPos(20.5, -59.0, 22.5);
      dropped();
      inv = new Inventory[]{sp.getInventory(), new Other()};
      for (Inventory i : inv) {
         for (int k = 0; k < i.getContainerSize(); k++) {
            i.setItem(k, k < 36 || k == 40 ? new ItemStack(Items.SHEARS) : ItemStack.EMPTY);
         }
      }
      menus = new SawbenchMenu[]{(SawbenchMenu) be.createMenu(1, inv[0], sp), (SawbenchMenu) be.createMenu(2, inv[1], sp)};
      KINDS.clear();
      KINDS.add(ItemStack.EMPTY);
      FROM.clear();
      BY.clear();
      TODO.clear();
      clicks = 0;
      moves = moves(s);
      int[] v = new int[SIZE];
      for (int i = 0; i < 4; i++) {
         put(v, 2 + i, s.start[i]);
      }
      if (s.packed) {
         // the second place on the belt is taken as well
         put(v, 4, new ItemStack(Items.SHEARS));
      }
      put(v, 5, ItemStack.EMPTY);
      for (int i = 7; i < 11; i++) {
         put(v, i, i == 7 ? ItemStack.EMPTY : new ItemStack(Items.SHEARS));
      }
      v[SIZE - 2] = s.shapes[0][0];
      v[SIZE - 1] = s.shapes[0][1];
      State first = new State(v);
      FROM.put(first, first);
      BY.put(first, "start");
      TODO.add(first);
   }

   /** places: 0 in the bench, 1 at the first cursor, 2-5 first pockets, 6 at the second cursor, 7-10 second pockets; then page and shape */
   private static final int PLACES = 11, SIZE = PLACES * 2 + 2;

   private static final String NEARLY_FULL = "a nearly full inventory";

   private static List<Click> moves(Scene s) {
      List<Click> out = new ArrayList<>();
      if (s.name.equals(NEARLY_FULL)) {
         for (int slot : new int[]{0, 1, MENU[0]}) {
            for (int b = 0; b < 2; b++) {
               out.add(new Click(0, slot, b, ContainerInput.PICKUP, null));
            }
            out.add(new Click(0, slot, 0, ContainerInput.QUICK_MOVE, null));
         }
         return out;
      }
      for (int who = 0; who < (s.second ? 2 : 1); who++) {
         int[] slots = who == 0 ? new int[]{0, 1, MENU[0], MENU[1], MENU[2]} : new int[]{0, 1, MENU[0]};
         for (int slot : slots) {
            for (int b = 0; b < 2; b++) {
               out.add(new Click(who, slot, b, ContainerInput.PICKUP, null));
               out.add(new Click(who, slot, b, ContainerInput.THROW, null));
            }
            out.add(new Click(who, slot, 0, ContainerInput.QUICK_MOVE, null));
            out.add(new Click(who, slot, 0, ContainerInput.PICKUP_ALL, null));
            if (who == 0) {
               for (int b : new int[]{0, 1, 40}) {
                  out.add(new Click(who, slot, b, ContainerInput.SWAP, null));
               }
            }
         }
         for (int b = 0; b < 2; b++) {
            out.add(new Click(who, -999, b, ContainerInput.PICKUP, null));
            if (who == 0) {
               out.add(new Click(who, 0, b, ContainerInput.QUICK_CRAFT, new int[]{0, MENU[0]}));
               out.add(new Click(who, 0, b, ContainerInput.QUICK_CRAFT, new int[]{MENU[1], 1, MENU[0]}));
            }
         }
         for (int[] shape : s.shapes) {
            out.add(new Click(who, -1, shape[0] * 1000 + shape[1], ContainerInput.CLONE, null));
         }
      }
      return out;
   }

   private static void slice() {
      long until = System.currentTimeMillis() + 400;
      while (!over && System.currentTimeMillis() < until) {
         State s = TODO.poll();
         if (s == null || FROM.size() > LIMIT || failed > 5) {
            System.out.println("[prove] " + SCENES.get(scene).name + ": " + FROM.size() + " situations, " + clicks + " clicks, " + (s == null ? "every one seen" : "NOT all seen"));
            failed += s == null ? 0 : 1;
            allStates += FROM.size();
            allClicks += clicks;
            next();
            continue;
         }
         for (Click c : moves) {
            restore(s);
            double before = worth();
            String what = c.who + ":" + c.type + " " + c.slot + " " + c.button;
            click(c);
            clicks++;
            double out = dropped(), after = worth();
            String wrong = Math.abs(after + out - before) > 1.0E-6 ? before + " blocks became " + (after + out) : untidy();
            if (wrong != null) {
               failed++;
               StringBuilder way = new StringBuilder(what);
               for (State at = s; FROM.get(at) != at; at = FROM.get(at)) {
                  way.insert(0, BY.get(at) + "; ");
               }
               System.out.println("[prove] FAIL " + wrong + " after: " + way);
               if (failed > 5) {
                  break;
               }
               continue;
            }
            State to = read();
            if (!FROM.containsKey(to)) {
               FROM.put(to, s);
               BY.put(to, what);
               TODO.add(to);
            }
         }
      }
   }

   private static void click(Click c) {
      SawbenchMenu m = menus[c.who];
      if (c.slot == -1) {
         m.clickMenuButton(sp, SawbenchMenu.PAGE_BUTTON + c.button / 1000);
         m.clickMenuButton(sp, c.button % 1000);
      } else if (c.drag != null) {
         m.clicked(-999, AbstractContainerMenu.getQuickcraftMask(0, c.button), c.type, sp);
         for (int slot : c.drag) {
            m.clicked(slot, AbstractContainerMenu.getQuickcraftMask(1, c.button), c.type, sp);
         }
         m.clicked(-999, AbstractContainerMenu.getQuickcraftMask(2, c.button), c.type, sp);
      } else {
         m.clicked(c.slot, c.button, c.type, sp);
      }
   }

   /** what is wrong with the situation by itself */
   private static String untidy() {
      for (SawbenchMenu m : menus) {
         m.broadcastChanges();
         ItemStack r = m.getSlot(1).getItem(), in = m.getSlot(0).getItem();
         if (!r.isEmpty() && in.getCount() < m.materialMultiple()) {
            return "it offers " + r + " for " + in;
         }
      }
      for (int i = 0; i < PLACES; i++) {
         ItemStack s = at(i);
         if (s.getCount() > s.getMaxStackSize()) {
            return "too many in one place: " + s;
         }
      }
      return null;
   }

   private static ItemStack at(int i) {
      return i == 0 ? be.material.getItem(0) : i == 1 || i == 6 ? menus[i / 6].getCarried() : inv[i / 7].getItem(INV[i < 6 ? i - 2 : i - 7]);
   }

   private static void restore(State s) {
      for (int i = 0; i < PLACES; i++) {
         ItemStack it = s.v[i * 2 + 1] == 0 ? ItemStack.EMPTY : KINDS.get(s.v[i * 2]).copyWithCount(s.v[i * 2 + 1]);
         if (i == 0) {
            be.material.setItem(0, it);
         } else if (i == 1 || i == 6) {
            menus[i / 6].setCarried(it);
         } else {
            inv[i / 7].setItem(INV[i < 6 ? i - 2 : i - 7], it);
         }
      }
      // through the second menu: the first one has to find out by itself, as with two players
      menus[1].clickMenuButton(sp, SawbenchMenu.PAGE_BUTTON + s.v[SIZE - 2]);
      menus[1].clickMenuButton(sp, s.v[SIZE - 1]);
   }

   private static State read() {
      int[] v = new int[SIZE];
      for (int i = 0; i < PLACES; i++) {
         put(v, i, at(i));
      }
      v[SIZE - 2] = menus[0].page();
      v[SIZE - 1] = menus[0].slotInPage();
      return new State(v);
   }

   private static void put(int[] v, int place, ItemStack s) {
      if (s.isEmpty()) {
         return;
      }
      ItemStack one = s.copyWithCount(1);
      int kind = -1;
      for (int i = 1; i < KINDS.size() && kind < 0; i++) {
         kind = ItemStack.matches(KINDS.get(i), one) ? i : -1;
      }
      if (kind < 0) {
         kind = KINDS.size();
         KINDS.add(one);
      }
      v[place * 2] = kind;
      v[place * 2 + 1] = s.getCount();
   }

   private static double worth() {
      double v = 0.0;
      for (int i = 0; i < PLACES; i++) {
         v += worth(at(i));
      }
      return v;
   }

   /** how many blocks went into a stack */
   private static double worth(ItemStack s) {
      if (s.isEmpty() || s.is(Items.SHEARS)) {
         return 0.0;
      }
      if (s.is(GtnhArch.CLADDING.get())) {
         return s.getCount() * (double) ShapeTable.USED[60] / ShapeTable.MADE[60];
      }
      if (s.is(GtnhArch.SHAPE_ITEM.get())) {
         int code = Detail.codeOf(s), shape = ShapeItems.shapeOf(s);
         return s.getCount() * (code >= 0 ? 1.0 / Detail.made(code) : (double) ShapeTable.USED[shape] / ShapeTable.MADE[shape]);
      }
      return s.getCount() * (s.getItem() instanceof BlockItem b && b.getBlock() instanceof SlabBlock ? 0.5 : 1.0);
   }

   /** what was thrown on the ground, taken away */
   private static double dropped() {
      double v = 0.0;
      for (ItemEntity e : level.getEntitiesOfClass(ItemEntity.class, new AABB(sp.blockPosition()).inflate(4.0))) {
         if (!e.isRemoved()) {
            v += worth(e.getItem());
            e.discard();
         }
      }
      return v;
   }

   /** the second player's pockets */
   private static final class Other extends Inventory {
      Other() {
         super(sp, new net.minecraft.world.entity.EntityEquipment());
      }
   }
}
