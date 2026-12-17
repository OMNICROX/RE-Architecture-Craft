package gtnharch.devtest;

import gtnharch.GtnhArch;
import gtnharch.ShapeBE;
import gtnharch.ShapeBlock;
import gtnharch.ShapeData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Dev-only pictures of every round and curved shape (GTNH_ARCH_DEVTEST=round), and of a small building made of them. */
final class RoundTest {
   private static final int[] SHAPES = {10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 33, 34, 35, 36, 37, 38, 20, 21, 22, 23, 24, 25, 27, 28,
      61, 62, 63, 64, 65, 66, 67, 68, 71, 73, 74, 75, 76, 81, 84, 85, 86, 87};
   private static int ticks, shown, next = -1;
   private static long since;

   private RoundTest() {
   }

   static void tick() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player == null || mc.level == null || mc.getSingleplayerServer() == null) {
         return;
      }
      ticks++;
      MinecraftServer server = mc.getSingleplayerServer();
      ServerPlayer sp = server.getPlayerList().getPlayer(mc.player.getUUID());
      if (ticks == 30) {
         mc.gui.hud.toggle();
         mc.options.fov().set(50);
         server.execute(() -> {
            sp.setGameMode(GameType.SPECTATOR);
            command(server, "difficulty peaceful");
            command(server, "time set 6000");
            command(server, "weather clear");
            for (BlockPos p : BlockPos.betweenClosed(50, -60, 50, 80, -50, 75)) {
               server.overworld().setBlock(p, Blocks.AIR.defaultBlockState(), 2);
            }
            for (BlockPos p : BlockPos.betweenClosed(50, -61, 50, 80, -61, 75)) {
               server.overworld().setBlock(p, Blocks.STONE.defaultBlockState(), 2);
            }
            sp.connection.teleport(61.6, -59.6, 55.4, 10F, 20F);
         });
      }
      if (ticks < 90) {
         return;
      }
      // each picture is taken a while after what it shows has reached the client, however slow the machine is
      long now = System.currentTimeMillis();
      if (next >= 0 && next < SHAPES.length) {
         if (!(mc.level.getBlockEntity(new BlockPos(62, -60, 60)) instanceof ShapeBE be) || be.data().shape() != SHAPES[next]) {
            since = now;
         }
         if (now - since < (next == 0 ? 4000 : 1300)) {
            return;
         }
         shot(mc, "round_" + SHAPES[next]);
      } else if (next >= SHAPES.length) {
         if (now - since < 4000) {
            return;
         }
         if (next - SHAPES.length < 4) {
            shot(mc, "round_" + new String[]{"building", "building_2", "night", "night_2"}[next - SHAPES.length]);
         }
      }
      next++;
      since = now;
      int n = next - SHAPES.length;
      server.execute(() -> {
         ServerLevel l = server.overworld();
         if (n < 0) {
            put(l, 58, 0, SHAPES[SHAPES.length + n], 2, Blocks.CONCRETE.white().defaultBlockState(), false);
            put(l, 60, 0, SHAPES[SHAPES.length + n], 0, Blocks.CONCRETE.white().defaultBlockState(), false);
            put(l, 62, 0, SHAPES[SHAPES.length + n], 0, Blocks.GLOWSTONE.defaultBlockState(), true);
         } else if (n == 0) {
            building(l);
            sp.connection.teleport(61.5, -58.2, 51.0, 4F, 4F);
         } else if (n == 1 || n == 3) {
            sp.connection.teleport(55.6, -57.6, 55.0, -38F, 12F);
         } else if (n == 2) {
            command(server, "time set 18000");
            sp.connection.teleport(61.5, -58.2, 51.0, 4F, 4F);
         }
      });
      if (n == 4) {
         System.out.println("[round] ALL OK " + shown);
         System.out.println("[round] curves under shaders: " + gtnharch.client.CurveNormals.GIVEN + " smooth, " + gtnharch.client.CurveNormals.LEFT + " left");
         mc.stop();
      }
   }

   private static void command(MinecraftServer server, String text) {
      server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), text);
   }

   private static void put(ServerLevel l, int x, int y, int shape, int turn, BlockState mat, boolean glow) {
      set(l, new BlockPos(x, -60 + y, 60), shape, 0, turn, mat, glow);
   }

   private static void set(ServerLevel l, BlockPos p, int shape, int side, int turn, BlockState mat, boolean glow) {
      l.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
      l.setBlock(p, GtnhArch.SHAPE.get().defaultBlockState().setValue(ShapeBlock.GLOW, glow), 3);
      ((ShapeBE) l.getBlockEntity(p)).setData(new ShapeData(shape, side, turn, 0, 0, mat, null, ""));
   }

   /** four columns with lamps on top between two full walls */
   private static void building(ServerLevel l) {
      BlockState quartz = Blocks.CONCRETE.white().defaultBlockState();
      for (int x = 58; x <= 62; x++) {
         l.setBlock(new BlockPos(x, -60, 60), Blocks.AIR.defaultBlockState(), 3);
      }
      for (int x = 55; x <= 67; x++) {
         l.setBlock(new BlockPos(x, -60, 60), quartz, 3);
         for (int y = -59; y <= -54; y++) {
            l.setBlock(new BlockPos(x, y, 63), Blocks.SMOOTH_STONE.defaultBlockState(), 3);
         }
      }
      for (int x = 55; x <= 67; x += 4) {
         set(l, new BlockPos(x, -59, 60), 20, 0, 0, quartz, false);
         set(l, new BlockPos(x, -58, 60), 15, 0, 0, quartz, false);
         set(l, new BlockPos(x, -57, 60), 15, 0, 0, quartz, false);
         set(l, new BlockPos(x, -56, 60), x % 8 == 7 ? 23 : 21, 0, 0, quartz, false);
         l.setBlock(new BlockPos(x, -55, 60), quartz, 3);
         set(l, new BlockPos(x, -54, 60), 33, 0, 0, Blocks.GLOWSTONE.defaultBlockState(), true);
      }
      for (int x = 56; x <= 66; x++) {
         if ((x - 55) % 4 != 0) {
            set(l, new BlockPos(x, -59, 60), 73, 0, 0, quartz, false);
            set(l, new BlockPos(x, -55, 60), 27, 0, 0, quartz, false);
         }
      }
   }

   private static void shot(Minecraft mc, String name) {
      shown++;
      Screenshot.grab(mc.gameDirectory, name + ".png", mc.gameRenderer.mainRenderTarget(), 1, msg -> System.out.println("[round] " + msg.getString()));
   }
}
