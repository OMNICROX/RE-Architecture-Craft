package gtnharch.devtest;

import gtnharch.GtnhArch;
import gtnharch.ShapeItems;
import java.io.File;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Dev-only check, run in the dev client when GTNH_ARCH_DEVTEST is set (never in a released jar): after the world
 * loads it holds a shape (item model and placement ghost), opens the sawbench and the creative tab, and saves a
 * screenshot of each into run/screenshots, then quits.
 */
public final class DevTest {
   private static int ticks = -1;
   /** a loader that pages its creative tabs (Fabric) turns to the page with the mod's tab */
   public static java.util.function.Consumer<CreativeModeInventoryScreen> PAGE_HOOK = screen -> {
   };

   private DevTest() {
   }

   public static boolean enabled() {
      return System.getenv("GTNH_ARCH_DEVTEST") != null;
   }

   /** call every client tick */
   public static void tick() {
      if (String.valueOf(System.getenv("GTNH_ARCH_DEVTEST")).startsWith("stress")) {
         StressTest.tick();
         return;
      }
      if ("scene".equals(System.getenv("GTNH_ARCH_DEVTEST"))) {
         SceneTest.tick();
         return;
      }
      if ("litematic".equals(System.getenv("GTNH_ARCH_DEVTEST"))) {
         LitematicTest.tick();
         return;
      }
      if ("viewer".equals(System.getenv("GTNH_ARCH_DEVTEST"))) {
         ViewerTest.tick();
         return;
      }
      if ("jei".equals(System.getenv("GTNH_ARCH_DEVTEST"))) {
         JeiTest.tick();
         return;
      }
      if ("jade".equals(System.getenv("GTNH_ARCH_DEVTEST"))) {
         JadeTest.tick();
         return;
      }
      if ("claims".equals(System.getenv("GTNH_ARCH_DEVTEST"))) {
         ClaimTest.tick();
         return;
      }
      if ("guards".equals(System.getenv("GTNH_ARCH_DEVTEST"))) {
         GuardTest.tick();
         return;
      }
      if ("prove".equals(System.getenv("GTNH_ARCH_DEVTEST"))) {
         ProveTest.tick();
         return;
      }
      if ("report".equals(System.getenv("GTNH_ARCH_DEVTEST"))) {
         ReportTest.tick();
         return;
      }
      if ("lamps".equals(System.getenv("GTNH_ARCH_DEVTEST"))) {
         LampTest.tick();
         return;
      }
      if ("glow".equals(System.getenv("GTNH_ARCH_DEVTEST"))) {
         GlowTest.tick();
         return;
      }
      if ("wand".equals(System.getenv("GTNH_ARCH_DEVTEST"))) {
         WandTest.tick();
         return;
      }
      if ("menu".equals(System.getenv("GTNH_ARCH_DEVTEST"))) {
         MenuTest.tick();
         return;
      }
      if ("round".equals(System.getenv("GTNH_ARCH_DEVTEST"))) {
         RoundTest.tick();
         return;
      }
      Minecraft mc = Minecraft.getInstance();
      if (mc.player == null || mc.level == null || mc.getSingleplayerServer() == null) {
         return;
      }
      ticks++;
      ServerPlayer sp = mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID());
      if (System.getenv("GTNH_ARCH_LODTEST") != null) {
         lodTest(mc, sp);
         return;
      }
      switch (ticks) {
         case 60 -> mc.getSingleplayerServer().execute(() -> {
            sp.setGameMode(GameType.CREATIVE);
            sp.setItemInHand(InteractionHand.MAIN_HAND, ShapeItems.shape(5, Blocks.STONE_BRICKS.defaultBlockState(), 1, false));
            sp.getInventory().setItem(1, ShapeItems.shape(30, Blocks.OAK_PLANKS.defaultBlockState(), 1, false));
            sp.getInventory().setItem(2, new ItemStack(GtnhArch.SAWBENCH_ITEM.get()));
            sp.getInventory().setItem(3, new ItemStack(GtnhArch.GLAXX_ITEMS[3].get()));
            sp.getInventory().setItem(4, ShapeItems.cladding(Blocks.OAK_PLANKS.defaultBlockState(), 1));
            sp.getInventory().setItem(5, new ItemStack(GtnhArch.HAMMER.get()));
            sp.connection.teleport(0.5, -60, 0.5, 0F, 35F);
         });
         case 100 -> {
            // cracks on every shape of the wall, to see that they follow the shape
            int id = 1000;
            for (BlockPos p : BlockPos.betweenClosed(-4, -60, 5, 4, -58, 5)) {
               if (mc.level.getBlockEntity(p) instanceof gtnharch.ShapeBE) {
                  mc.level.destroyBlockProgress(id++, p.immutable(), 7);
               }
            }
         }
         case 120 -> {
            if (System.getenv("GTNH_ARCH_CRACKSHOT") != null) {
               // look straight at the cracked wall, empty hand, so the cracks are easy to see
               mc.getSingleplayerServer().execute(() -> {
                  sp.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                  sp.connection.teleport(0.5, -59.6, 2.2, 0F, 8F);
               });
            }
         }
         case 140 -> shot(mc, "devtest_1_held");
         case 160 -> mc.getSingleplayerServer().execute(() -> {
            BlockPos bench = new BlockPos(0, -60, 3);
            sp.level().getBlockState(bench).useWithoutItem(sp.level(), sp,
               new BlockHitResult(Vec3.atCenterOf(bench), Direction.UP, bench, false));
         });
         case 220 -> shot(mc, "devtest_2_sawbench");
         case 240 -> {
            mc.player.closeContainer();
            mc.gui.setScreen(new CreativeModeInventoryScreen(mc.player, mc.player.connection.enabledFeatures(), true));
         }
         case 260 -> {
            if (mc.gui.screen() instanceof CreativeModeInventoryScreen screen) {
               PAGE_HOOK.accept(screen);
               try {
                  java.lang.reflect.Method m = CreativeModeInventoryScreen.class.getDeclaredMethod("selectTab", net.minecraft.world.item.CreativeModeTab.class);
                  m.setAccessible(true);
                  m.invoke(screen, GtnhArch.TAB.get());
               } catch (ReflectiveOperationException e) {
                  System.out.println("[devtest] could not select the tab: " + e);
               }
            }
         }
         case 300 -> {
            shot(mc, "devtest_3_creative");
            System.out.println("[devtest] creative tab '" + GtnhArch.TAB.get().getDisplayName().getString() + "' shows "
               + GtnhArch.TAB.get().getDisplayItems().size() + " items");
         }
         case 310 -> bench(mc);
         case 320 -> {
            try {
               System.out.println("[devtest] DH swapped at end " + Class.forName("gtnharch.compat.DhCompat").getField("SWAPPED").get(null));
            } catch (ReflectiveOperationException | LinkageError e) {
               System.out.println("[devtest] DH swapped at end: n/a");
            }
            System.out.println("[devtest] done");
            mc.stop();
         }
         default -> {
         }
      }
   }

   private static void shot(Minecraft mc, String name) {
      Screenshot.grab(mc.gameDirectory, name + ".png", mc.gameRenderer.mainRenderTarget(), 1, msg -> System.out.println("[devtest] " + msg.getString()));
   }

   /** times the per-block model work (render key + quads) on every shape near the player */
   static void bench(Minecraft mc) {
      java.util.List<BlockPos> shapes = new java.util.ArrayList<>();
      for (BlockPos p : BlockPos.betweenClosed(-8, -62, -8, 8, -54, 12)) {
         if (mc.level.getBlockEntity(p) instanceof gtnharch.ShapeBE) {
            shapes.add(p.immutable());
         }
      }
      if (shapes.isEmpty()) {
         return;
      }
      for (int warm = 0; warm < 2000; warm++) {
         for (BlockPos p : shapes) {
            gtnharch.client.ShapeModels.quads(gtnharch.client.ShapeModels.key(mc.level, p, null));
         }
      }
      int rounds = 5000;
      if (System.getenv("GTNH_ARCH_PROFILE") != null) {
         profile(mc, shapes);
      }
      long t0 = System.nanoTime();
      for (int r = 0; r < rounds; r++) {
         for (BlockPos p : shapes) {
            gtnharch.client.ShapeModels.key(mc.level, p, null);
         }
      }
      long t1 = System.nanoTime();
      for (int r = 0; r < rounds; r++) {
         for (BlockPos p : shapes) {
            gtnharch.client.ShapeModels.quads(gtnharch.client.ShapeModels.key(mc.level, p, null));
         }
      }
      long t2 = System.nanoTime();
      double n = (double) rounds * shapes.size();
      System.out.printf("[devtest] bench: %d shapes, key %.0f ns/block, key+quads %.0f ns/block%n", shapes.size(), (t1 - t0) / n, (t2 - t1) / n);
   }

   /** samples the render thread while the model work runs and prints the hottest mod frames */
   static void profile(Minecraft mc, java.util.List<BlockPos> shapes) {
      Thread self = Thread.currentThread();
      java.util.Map<String, Integer> top = new java.util.concurrent.ConcurrentHashMap<>();
      java.util.Map<String, Integer> self2 = new java.util.concurrent.ConcurrentHashMap<>();
      java.util.concurrent.atomic.AtomicBoolean run = new java.util.concurrent.atomic.AtomicBoolean(true);
      Thread sampler = new Thread(() -> {
         while (run.get()) {
            StackTraceElement[] st = self.getStackTrace();
            if (st.length > 0) {
               self2.merge(st[0].getClassName() + "." + st[0].getMethodName(), 1, Integer::sum);
               for (StackTraceElement e : st) {
                  if (e.getClassName().startsWith("gtnharch.client") || e.getClassName().startsWith("gtnharch.geom")) {
                     top.merge(e.getClassName() + "." + e.getMethodName() + ":" + e.getLineNumber(), 1, Integer::sum);
                     break;
                  }
               }
            }
            try {
               Thread.sleep(0, 200000);
            } catch (InterruptedException ex) {
               return;
            }
         }
      });
      sampler.setDaemon(true);
      sampler.start();
      for (int r = 0; r < 40000; r++) {
         for (BlockPos p : shapes) {
            gtnharch.client.ShapeModels.quads(gtnharch.client.ShapeModels.key(mc.level, p, null));
         }
      }
      run.set(false);
      top.entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue()).limit(25)
         .forEach(e -> System.out.println("[devtest] prof mod " + e.getValue() + " " + e.getKey()));
      self2.entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue()).limit(25)
         .forEach(e -> System.out.println("[devtest] prof leaf " + e.getValue() + " " + e.getKey()));
   }

   /** far-distance renderers (Distant Horizons, Voxy): look at the wall from beyond the vanilla render distance */
   static void lodTest(Minecraft mc, ServerPlayer sp) {
      switch (ticks) {
         case 40 -> mc.options.renderDistance().set(2);
         case 600 -> mc.getSingleplayerServer().execute(() -> {
            sp.setGameMode(GameType.SPECTATOR);
            mc.getSingleplayerServer().getCommands().performPrefixedCommand(mc.getSingleplayerServer().createCommandSourceStack(), "time set 6000");
            sp.connection.teleport(0.5, -48, -85, 0F, 8F);
            sp.setYRot(0F);
            sp.setXRot(8F);
         });
         case 1400 -> {
            shot(mc, "lodtest_1");
            System.out.println("[devtest] lod: player " + mc.player.position() + " yaw " + mc.player.getYRot() + " pitch " + mc.player.getXRot());
            try {
               System.out.println("[devtest] lod: DH shapes swapped " + Class.forName("gtnharch.compat.DhCompat").getField("SWAPPED").get(null));
            } catch (ReflectiveOperationException | LinkageError e) {
               System.out.println("[devtest] lod: no DH compat");
            }
            System.out.println("[devtest] lod: Voxy shapes swapped " + gtnharch.compat.VoxyCompat.SWAPPED.get());
         }
         case 2200 -> shot(mc, "lodtest_2");
         case 2240 -> {
            System.out.println("[devtest] done");
            mc.stop();
         }
         default -> {
         }
      }
   }
}
