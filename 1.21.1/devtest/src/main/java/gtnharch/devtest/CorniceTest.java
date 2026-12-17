package gtnharch.devtest;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/** Dev-only close-ups by day of raking cornices in a row and of one shape of every kind beside its like (GTNH_ARCH_DEVTEST=cornice); only commands, so that it runs on any build. */
final class CorniceTest {
   private static final double[][] VIEWS = {
      {43.5, -57.0, 64.0, -10, 8}, {46.0, -56.5, 66.2, 0, 10}, {46.0, -58.5, 66.2, 0, -20},
      {57.0, -56.5, 66.2, 0, 8}, {57.0, -58.5, 66.2, 0, -20},
      {67.0, -57.0, 64.0, 0, 8}, {72.0, -57.5, 64.5, -10, 10},
      {46.0, -55.5, 84.0, 0, 20}, {56.0, -55.5, 84.0, 0, 20}, {66.0, -55.5, 84.0, 0, 20}, {76.0, -55.5, 84.0, 0, 20},
      {45.0, -58.2, 57.6, 0, 18}, {53.5, -58.2, 57.6, 0, 18}, {62.0, -58.2, 57.6, 0, 18}, {70.5, -58.2, 57.6, 0, 18},
      {44.0, -57.6, 85.2, 0, 10}, {71.5, -57.6, 85.2, 0, 10}, {79.0, -57.6, 85.0, 20, 10}};
   private static final int[] KINDS = {15, 16, 17, 20, 21, 22, 23, 33, 34, 35, 36, 37, 38, 61, 62, 63, 64, 65, 66, 25, 1, 2, 3, 40, 41, 44, 50, 51, 52, 53, 54, 55, 56, 57, 70, 71, 80, 81, 85, 90};
   private static int ticks, step;
   private static long since;

   private CorniceTest() {
   }

   private static void run(MinecraftServer s, String c) {
      s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withSuppressedOutput(), c);
   }

   private static void shape(MinecraftServer s, int x, int y, int z, int shape, int side, int turn, String mat) {
      run(s, "setblock " + x + " " + y + " " + z + " gtnh_arch:shape{Shape:" + shape + ",side:" + side + "b,turn:" + turn + "b,Base:{Name:\"minecraft:" + mat + "\"}}");
   }

   static void tick() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player == null || mc.level == null || mc.getSingleplayerServer() == null) {
         return;
      }
      ticks++;
      MinecraftServer server = mc.getSingleplayerServer();
      if (ticks == 30) {
         mc.options.hideGui = true;
         mc.options.fov().set(60);
         server.execute(() -> {
            ServerPlayer sp = server.getPlayerList().getPlayer(mc.player.getUUID());
            for (String c : new String[]{"difficulty peaceful", "gamemode spectator @a", "clear @a", "gamerule doDaylightCycle false", "time set 8500", "weather clear",
               "kill @e[type=!player]", "forceload add 32 48 96 112"}) {
               run(server, c);
            }
            for (int y = -60; y < -48; y++) {
               run(server, "fill 36 " + y + " 56 90 " + y + " 100 air");
            }
            run(server, "fill 36 -61 56 90 -61 100 grass_block");
            run(server, "fill 40 -60 71 78 -53 71 stone");
            // right hand going up to the right, left hand to the left, both ways round, white and grey
            int right = cornice("cornice_rh"), left = cornice("cornice_lh");
            for (int i = 0; i < 5; i++) {
               String mat = "white_concrete";
               shape(server, 43 + i, -59 + i, 70, right, 0, 0, mat);
               shape(server, 60 - i, -59 + i, 70, left, 0, 0, mat);
            }
            // every way round, on a pillar each
            int n = 0;
            for (int side = 0; side < 6; side++) {
               for (int turn = 0; turn < 4; turn++) {
                  shape(server, 64 + n % 8 * 2, -59 + n / 8 * 2, 70, right, side, turn, "light_gray_concrete");
                  n++;
               }
            }
            // two of a kind beside and on top of each other
            for (int i = 0; i < KINDS.length; i++) {
               int x = 41 + i % 10 * 4, z = 88 + i / 10 * 3;
               for (int k = 0; k < 4; k++) {
                  shape(server, x + k % 2, -60 + k / 2, z, KINDS[i], 0, 0, "white_concrete");
               }
            }
            // on the ground between full blocks: the sides have to go on from the block next door
            String[] row = {"#", "0", "#", "73", "74", "75", "#", "61", "#", "62", "63", "64", "#", "40", "#", "41", "#", "1", "#", "2", "#", "3", "#", "80", "#", "81", "#", "15", "#", "25", "#"};
            for (int i = 0; i < row.length; i++) {
               if (row[i].equals("#")) {
                  run(server, "fill " + (41 + i) + " -60 61 " + (41 + i) + " -59 61 white_concrete");
               } else {
                  shape(server, 41 + i, -60, 61, Integer.parseInt(row[i]), 0, 0, "white_concrete");
                  shape(server, 41 + i, -59, 61, Integer.parseInt(row[i]), 0, 0, "white_concrete");
               }
            }
            view(sp, 0);
         });
         since = System.currentTimeMillis();
      }
      if (ticks < 60 || System.currentTimeMillis() - since < (step == 0 ? 25000 : 7000)) {
         return;
      }
      if (step < VIEWS.length) {
         Screenshot.grab(mc.gameDirectory, "cornice_" + (char) ('a' + step) + ".png", mc.getMainRenderTarget(), m -> {
         });
         int next = Math.min(step + 1, VIEWS.length - 1);
         server.execute(() -> view(server.getPlayerList().getPlayer(mc.player.getUUID()), next));
         since = System.currentTimeMillis();
      } else {
         System.out.println("[cornice] ALL OK pictures taken");
         mc.stop();
      }
      step++;
   }

   private static int cornice(String model) {
      for (int i = 0; i < gtnharch.geom.ShapeTable.COUNT; i++) {
         if (model.equals(gtnharch.geom.ShapeTable.MODEL[i])) {
            return i;
         }
      }
      return 0;
   }

   private static void view(ServerPlayer sp, int i) {
      double[] v = VIEWS[i];
      sp.connection.teleport(v[0], v[1], v[2], (float) v[3], (float) v[4]);
   }
}
