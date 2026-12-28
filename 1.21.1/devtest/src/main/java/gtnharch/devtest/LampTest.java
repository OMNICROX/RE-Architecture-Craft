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

/**
 * Dev-only (GTNH_ARCH_DEVTEST=lamps): coloured lamps under a shader pack, at night on a dark floor. Each row is one lamp
 * (GTNH_ARCH_LAMPS, block ids with [lit=true] allowed); in each row from left to right the full block, a glowing shape cut
 * from it, and a glowing detail block with that lamp inside and Lave / GTNH_ARCH_MAT2 outside. Compares the light each casts.
 */
final class LampTest {
   private static int ticks, step;
   private static long since;
   private static final double[][] VIEWS = {{61.5, -30.0, 60.5, 0, 90}, {61.5, -50.0, 44.0, 0, 40}};

   private LampTest() {
   }

   static BlockState block(String id, BlockState def) {
      if (id == null) {
         return def;
      }
      String[] p = id.split("\\[");
      BlockState s = net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse(p[0])).defaultBlockState();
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
         String[] lamps = System.getenv().getOrDefault("GTNH_ARCH_LAMPS",
               "betterblockz:cyberlight_blockz_0[lit=true],betterblockz:cyberlight_blockz_5[lit=true],betterblockz:cyberlight_blockz_11[lit=true]").split(",");
         BlockState outside = block(System.getenv("GTNH_ARCH_MAT2"), Blocks.BLACK_CONCRETE.defaultBlockState());
         String pieces = "4,4,4,12,12,12,0,0,0,0,16,4,16,1,0,12,0,16,16,16,1,0,4,0,4,12,16,1,12,4,0,16,12,16,1,4,4,0,12,12,4,1,4,4,12,12,12,16,1";
         server.execute(() -> {
            sp.setGameMode(GameType.SPECTATOR);
            for (String c : new String[]{"difficulty peaceful", "time set 18000", "weather clear", "gamerule doDaylightCycle false"}) {
               server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), c);
            }
            ServerLevel l = server.overworld();
            for (BlockPos p : BlockPos.betweenClosed(36, -62, 36, 90, -30, 90)) {
               l.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
            }
            for (BlockPos p : BlockPos.betweenClosed(40, -61, 40, 84, -61, 84)) {
               l.setBlock(p, Blocks.GRAY_CONCRETE.defaultBlockState(), 2);
            }
            for (BlockPos p : BlockPos.betweenClosed(40, -62, 40, 84, -62, 84)) {
               l.setBlock(p, Blocks.STONE.defaultBlockState(), 2);
            }
            for (int i = 0; i < lamps.length; i++) {
               BlockState lamp = block(lamps[i], Blocks.SEA_LANTERN.defaultBlockState());
               int z = 50 + i * 10;
               System.out.println("[lamps] row " + i + ": " + lamp + " light " + lamp.getLightEmission());
               l.setBlock(new BlockPos(51, -60, z), lamp, 3);
               BlockPos s = new BlockPos(61, -60, z);
               l.setBlock(s, GtnhArch.SHAPE.get().defaultBlockState().setValue(ShapeBlock.GLOW, true), 3);
               ((ShapeBE) l.getBlockEntity(s)).setData(new ShapeData(116, 0, 0, 0, 0, lamp, null, ""));
               BlockPos d = new BlockPos(71, -60, z);
               l.setBlock(d, GtnhArch.SHAPE.get().defaultBlockState().setValue(ShapeBlock.GLOW, true), 3);
               ((ShapeBE) l.getBlockEntity(d)).setData(new ShapeData(202, 0, 0, 0, 0, lamp, outside, pieces));
            }
            view(sp, 0);
         });
         since = System.currentTimeMillis();
      }
      if (ticks == 150) {
         // Sodium may put off redrawing changed chunks for as long as a slow machine is busy
         mc.levelRenderer.allChanged();
      }
      if (ticks < 60 || System.currentTimeMillis() - since < (step == 0 ? 40000 : 15000)) {
         return;
      }
      since = System.currentTimeMillis();
      if (step < VIEWS.length) {
         Screenshot.grab(mc.gameDirectory, "lamps_" + step + ".png", mc.getMainRenderTarget(), msg -> System.out.println("[lamps] " + msg.getString()));
         int next = Math.min(step + 1, VIEWS.length - 1);
         server.execute(() -> view(sp, next));
      } else {
         System.out.println("[lamps] ALL OK");
         mc.stop();
      }
      step++;
   }

   private static void view(ServerPlayer sp, int i) {
      double[] v = VIEWS[i];
      sp.connection.teleport(v[0], v[1], v[2], (float) v[3], (float) v[4]);
   }
}
