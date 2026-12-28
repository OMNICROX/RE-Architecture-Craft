package gtnharch.devtest;

import gtnharch.GtnhArch;
import gtnharch.ShapeBE;
import gtnharch.ShapeBlock;
import gtnharch.ShapeData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Dev-only: a floor of one block with a channel of detail blocks in it, like a player's build (GTNH_ARCH_DEVTEST=detailscene).
 * GTNH_ARCH_MAT = detail base (light), GTNH_ARCH_MAT2 = floor and second material, GTNH_ARCH_PIECES = the pieces,
 * GTNH_ARCH_DETAILGLOW=1 brushes glow on. Left channel: detail blocks; right channel: plain blocks of the base for comparison.
 */
final class DetailSceneTest {
   private static int ticks, step;
   private static long since;
   private static final double[][] VIEWS = {{60.5, -57.0, 52.0, 0, 30}, {57.0, -57.5, 56.0, -40, 35}, {60.5, -55.0, 66.0, 180, 35}};

   private DetailSceneTest() {
   }

   static BlockState block(String id, BlockState def) {
      if (id == null) {
         return def;
      }
      String[] p = id.split("\\[");
      BlockState s = BuiltInRegistries.BLOCK.get(new ResourceLocation(p[0])).defaultBlockState();
      if (p.length > 1 && s.getBlock().getStateDefinition().getProperty("lit") instanceof net.minecraft.world.level.block.state.properties.BooleanProperty lit) {
         s = s.setValue(lit, p[1].startsWith("lit=true"));
      }
      return s;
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
         mc.options.hideGui = true;
         mc.options.fov().set(70);
         BlockState base = block(System.getenv("GTNH_ARCH_MAT"), Blocks.SEA_LANTERN.defaultBlockState());
         BlockState floor = block(System.getenv("GTNH_ARCH_MAT2"), Blocks.WHITE_CONCRETE.defaultBlockState());
         String pieces = System.getenv().getOrDefault("GTNH_ARCH_PIECES", "0,0,0,16,8,16,0,0,12,0,4,16,16,1,12,12,0,16,16,16,1");
         boolean glow = "1".equals(System.getenv("GTNH_ARCH_DETAILGLOW"));
         System.out.println("[detailscene] base " + base + " light " + base.getLightEmission() + ", floor " + floor + ", glow " + glow);
         server.execute(() -> {
            sp.setGameMode(GameType.SPECTATOR);
            for (String c : new String[]{"difficulty peaceful", "time set " + System.getenv().getOrDefault("GTNH_ARCH_TIME", "6000"), "weather clear", "gamerule doDaylightCycle false"}) {
               server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), c);
            }
            ServerLevel l = server.overworld();
            for (BlockPos p : BlockPos.betweenClosed(40, -62, 40, 85, -40, 80)) {
               l.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
            }
            for (BlockPos p : BlockPos.betweenClosed(48, -61, 50, 72, -61, 72)) {
               l.setBlock(p, floor, 2);
            }
            for (BlockPos p : BlockPos.betweenClosed(48, -62, 50, 72, -62, 72)) {
               l.setBlock(p, Blocks.STONE.defaultBlockState(), 2);
            }
            // a ceiling, as in an indoor build
            for (BlockPos p : BlockPos.betweenClosed(48, -52, 50, 72, -52, 72)) {
               l.setBlock(p, floor, 2);
            }
            for (int z = 54; z <= 68; z++) {
               BlockPos p = new BlockPos(58, -61, z);
               String only = System.getenv().getOrDefault("GTNH_ARCH_ONLY", "");
               if (!only.equals("full")) {
                  l.setBlock(p, GtnhArch.SHAPE.get().defaultBlockState().setValue(ShapeBlock.GLOW, glow), 3);
                  ((ShapeBE) l.getBlockEntity(p)).setData(new ShapeData(202, 0, 0, 0, 0, base, floor, pieces));
               }
               if (!only.equals("detail")) {
                  l.setBlock(new BlockPos(63, -61, z), base, 3);
               }
            }
            view(sp, 0);
         });
         since = System.currentTimeMillis();
      }
      if (ticks < 60 || System.currentTimeMillis() - since < (step == 0 ? 25000 : 10000)) {
         return;
      }
      since = System.currentTimeMillis();
      if (step < VIEWS.length) {
         Screenshot.grab(mc.gameDirectory, "detailscene_" + step + ".png", mc.getMainRenderTarget(), msg -> System.out.println("[detailscene] " + msg.getString()));
         int next = Math.min(step + 1, VIEWS.length - 1);
         server.execute(() -> view(sp, next));
      } else {
         System.out.println("[detailscene] ALL OK");
         mc.stop();
      }
      step++;
   }

   private static void view(ServerPlayer sp, int i) {
      double[] v = VIEWS[i];
      sp.connection.teleport(v[0], v[1], v[2], (float) v[3], (float) v[4]);
   }
}
