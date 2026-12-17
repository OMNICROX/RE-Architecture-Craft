package gtnharch.devtest;

import gtnharch.GtnhArch;
import gtnharch.ShapeBE;
import gtnharch.ShapeData;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import tschipp.carryon.client.keybinds.CarryOnKeybinds;
import tschipp.carryon.common.carry.PickupHandler;
import tschipp.carryon.common.carry.PlacementHandler;

/** Dev-only check (GTNH_ARCH_DEVTEST=carryon with -Pcarryon): shapes carried around with Carry On. */
final class CarryOnTest {
   private static final ShapeData STAIRS = new ShapeData(91, 0, 1, 0, 0, Blocks.DIAMOND_BLOCK.defaultBlockState(), null, "");
   private static final ShapeData ROOF = new ShapeData(0, 0, 2, 0, 0, Blocks.BRICKS.defaultBlockState(), null, "");
   private static final BlockPos AT = new BlockPos(40, -60, 2), TO = AT.east();
   private static int ticks = -1;
   private static int failed;

   private CarryOnTest() {
   }

   static void tick() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player == null || mc.level == null || mc.getSingleplayerServer() == null) {
         return;
      }
      ticks++;
      // the key to pick blocks up, held all the time
      CarryOnKeybinds.carryKey.setDown(true);
      ServerPlayer p = mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID());
      ServerLevel w = p.serverLevel();
      switch (ticks) {
         case 40 -> mc.getSingleplayerServer().execute(() -> {
            for (BlockPos q : BlockPos.betweenClosed(35, -60, -2, 46, -55, 10)) {
               w.setBlock(q, Blocks.AIR.defaultBlockState(), 2);
            }
            p.setGameMode(GameType.SURVIVAL);
            p.setInvulnerable(true);
            p.getInventory().clearContent();
            p.connection.teleport(40.5, -60, 0.5, 0F, 10F);
         });
         case 60, 120 -> mc.getSingleplayerServer().execute(() -> {
            w.setBlock(AT, GtnhArch.SHAPE.get().defaultBlockState(), 3);
            ((ShapeBE) w.getBlockEntity(AT)).setData(ticks < 100 ? STAIRS : ROOF);
         });
         case 65, 125 -> mc.getSingleplayerServer().execute(() -> check(PickupHandler.tryPickUpBlock(p, AT, w, null), "picked up"));
         case 80 -> shot(mc, "carryon_1_stairs");
         case 81 -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
         case 95 -> shot(mc, "carryon_2_stairs_front");
         case 96, 156 -> mc.getSingleplayerServer().execute(() -> {
            check(PlacementHandler.tryPlaceBlock(p, TO.below(), Direction.UP, null), "put down");
            check(w.getBlockEntity(TO) instanceof ShapeBE be && be.data().equals(ticks < 100 ? STAIRS : ROOF), "the same shape: " + (w.getBlockEntity(TO) instanceof ShapeBE be ? be.data() : w.getBlockState(TO)));
            w.setBlock(TO, Blocks.AIR.defaultBlockState(), 3);
         });
         case 140 -> shot(mc, "carryon_3_roof_front");
         case 141 -> mc.options.setCameraType(CameraType.FIRST_PERSON);
         case 155 -> shot(mc, "carryon_4_roof");
         case 170 -> {
            System.out.println("[carryon] " + (failed == 0 ? "ALL OK" : failed + " FAILED"));
            mc.stop();
         }
         default -> {
         }
      }
   }

   private static void check(boolean ok, String what) {
      System.out.println("[carryon] " + (ok ? "ok   " : "FAIL ") + what);
      if (!ok) {
         failed++;
      }
   }

   private static void shot(Minecraft mc, String name) {
      Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(), msg -> System.out.println("[carryon] " + msg.getString()));
   }
}
