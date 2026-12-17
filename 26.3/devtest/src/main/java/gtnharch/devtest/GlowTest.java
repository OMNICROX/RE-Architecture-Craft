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

/** Dev-only pictures of shapes with their glow brushed on, at night (GTNH_ARCH_DEVTEST=glow): only light materials may shine. */
final class GlowTest {
   private static int ticks, step;
   private static long since;

   private GlowTest() {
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
         mc.options.fov().set(60);
         server.execute(() -> {
            sp.setGameMode(GameType.SPECTATOR);
            for (String c : new String[]{"difficulty peaceful", "time set 18000", "weather clear"}) {
               server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), c);
            }
            ServerLevel l = server.overworld();
            for (BlockPos p : BlockPos.betweenClosed(40, -60, 40, 95, -48, 80)) {
               l.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
            }
            for (BlockPos p : BlockPos.betweenClosed(40, -61, 40, 95, -61, 80)) {
               l.setBlock(p, Blocks.STONE.defaultBlockState(), 2);
            }
            BlockState stone = Blocks.STONE.defaultBlockState(), glow = Blocks.GLOWSTONE.defaultBlockState();
            BlockState bricks = Blocks.BRICKS.defaultBlockState();
            // left to right: brushed stone, a stone block next to glowstone, a glowstone shape; in front: slope, sphere, steps
            cube(l, 64, 62, bricks, true);
            l.setBlock(new BlockPos(64, -60, 63), bricks, 3);
            l.setBlock(new BlockPos(65, -60, 63), bricks, 3);
            l.setBlock(new BlockPos(58, -60, 62), bricks, 3);
            l.setBlock(new BlockPos(57, -60, 62), glow, 3);
            cube(l, 51, 62, glow, true);
            set(l, new BlockPos(64, -60, 57), 0, bricks, true);
            set(l, new BlockPos(58, -60, 57), 33, stone, true);
            set(l, new BlockPos(52, -60, 57), 33, stone, false);
            sp.connection.teleport(58.5, -56.2, 50.5, 0F, 25F);
         });
         since = System.currentTimeMillis();
      }
      if (ticks < 60 || System.currentTimeMillis() - since < (step == 0 ? 15000 : 8000)) {
         return;
      }
      since = System.currentTimeMillis();
      if (step < 2) {
         String name = step == 0 ? "glow_all" : "glow_near";
         Screenshot.grab(mc.gameDirectory, name + ".png", mc.gameRenderer.mainRenderTarget(), 1, msg -> System.out.println("[glow] " + msg.getString()));
         server.execute(() -> sp.connection.teleport(66.6, -58.2, 59.2, 40F, 20F));
      } else {
         System.out.println("[glow] ALL OK");
         mc.stop();
      }
      step++;
   }

   private static void cube(ServerLevel l, int x, int z, BlockState mat, boolean glow) {
      set(l, new BlockPos(x, -60, z), CUBE, mat, glow);
   }

   private static final int CUBE = 113;

   private static void set(ServerLevel l, BlockPos p, int shape, BlockState mat, boolean glow) {
      l.setBlock(p, GtnhArch.SHAPE.get().defaultBlockState().setValue(ShapeBlock.GLOW, glow), 3);
      ((ShapeBE) l.getBlockEntity(p)).setData(new ShapeData(shape, 0, 0, 0, 0, mat, null, ""));
   }
}
