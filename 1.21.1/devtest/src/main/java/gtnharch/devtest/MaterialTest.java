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
 * Dev-only pictures of shapes in one material, each beside a full block of it (GTNH_ARCH_DEVTEST=material,
 * GTNH_ARCH_MAT=namespace:block, default white concrete). Back row with glow brushed on. GTNH_ARCH_TIME = time of day.
 */
final class MaterialTest {
   // Cornice RH, Stairs Inner Corner, Arch Diameter 3 Part A, Round Inner Corner Cap, Slope C 1, Ridge Overhang, Slab, Double Roof Tile, Roof Tile
   private static final int[] SHAPES = {51, 93, 63, 38, 99, 44, 90, 116, 0};
   private static double[][] VIEWS = {{60.5, -56.0, 50.0, 0, 25}, {60.5, -57.5, 54.0, 20, 20}, {66.0, -57.0, 55.0, 45, 25}, {54.0, -57.0, 55.0, -45, 25}, {60.5, -56.5, 70.0, 180, 25}};
   private static int ticks, step;
   private static long since;

   private MaterialTest() {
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
         mc.options.fov().set(60);
         String id = System.getenv().getOrDefault("GTNH_ARCH_MAT", "minecraft:white_concrete");
         BlockState mat = BuiltInRegistries.BLOCK.get(ResourceLocation.parse(id)).defaultBlockState();
         System.out.println("[material] material " + id + " -> " + mat);
         server.execute(() -> {
            sp.setGameMode(GameType.SPECTATOR);
            for (String c : new String[]{"difficulty peaceful", "clear @a", "time set " + System.getenv().getOrDefault("GTNH_ARCH_TIME", "4000"), "weather clear", "gamerule doDaylightCycle false"}) {
               server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), c);
            }
            ServerLevel l = server.overworld();
            for (BlockPos p : BlockPos.betweenClosed(40, -60, 40, 95, -48, 80)) {
               l.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
            }
            for (BlockPos p : BlockPos.betweenClosed(40, -61, 40, 95, -61, 80)) {
               l.setBlock(p, Blocks.GRASS_BLOCK.defaultBlockState(), 2);
            }
            String list = System.getenv("GTNH_ARCH_SHAPES");
            if (list != null && System.getenv("GTNH_ARCH_EXP") != null) {
               // EXPERIMENT: each shape as it is (left) and built the new way (right), one lamp between them behind
               int up = Integer.parseInt(System.getenv().getOrDefault("GTNH_ARCH_LIFT", "0"));
               String[] items = list.split(",");
               VIEWS = new double[items.length * 2][];
               for (int i = 0; i < items.length; i++) {
                  String[] f = items[i].split(":");
                  int x = 74 - i * 4, shape = Integer.parseInt(f[0]), side = Integer.parseInt(f[1]), turn = Integer.parseInt(f[2]);
                  for (int k = 0; k < 2; k++) {
                     BlockPos p = new BlockPos(x + k * 2, -60 + up, 58);
                     l.setBlock(p, GtnhArch.SHAPE.get().defaultBlockState().setValue(ShapeBlock.GLOW, false), 3);
                     ((ShapeBE) l.getBlockEntity(p)).setData(new ShapeData(shape, side, turn, 0, 0, mat, null, k == 0 ? "" : "exp"));
                  }
                  // the same light and the same view for both: a lamp behind each, one to its left
                  for (int k = 0; k < 2; k++) {
                     if (System.getenv("GTNH_ARCH_LAMP") != null) {
                        l.setBlock(new BlockPos(x + k * 2 - 1, -60 + up, 60), Blocks.GLOWSTONE.defaultBlockState(), 3);
                     }
                     double cx = x + k * 2 + 0.5;
                     VIEWS[i * 2 + k] = look(cx + 0.9, -59.1 + up, 56.3, cx, -59.6 + up, 58.5);
                  }
               }
            } else if (list != null) {
               // close-ups: each shape from the front left and from the back right
               int n = list.split(",").length;
               VIEWS = new double[n * 2][];
               boolean around = System.getenv("GTNH_ARCH_AROUND") != null;
               if (around) {
                  // GTNH_ARCH_AROUND: each shape alone on the grass, from all four sides, as a player stands in front of it
                  VIEWS = new double[n * 4][];
               }
               for (int i = 0; around && i < n; i++) {
                  double x = 68 - i * 4 + 0.5, z = 58.5;
                  int up0 = Integer.parseInt(System.getenv().getOrDefault("GTNH_ARCH_LIFT", "0"));
                  double[][] d = {{0, -2.2}, {2.2, 0}, {0, 2.2}, {-2.2, 0}};
                  for (int k = 0; k < 4; k++) {
                     VIEWS[i * 4 + k] = look(x + d[k][0], -60.3 + up0, z + d[k][1], x, -59.7 + up0, z);
                  }
               }
               for (int i = 0; !around && i < n; i++) {
                  double x = 68 - i * 2 + 0.5;
                  int up = Integer.parseInt(System.getenv().getOrDefault("GTNH_ARCH_LIFT", "0"));
                  VIEWS[i * 2] = look(x - 1.3, -59.6 + up, 56.0, x, -59.6 + up, 58.5);
                  VIEWS[i * 2 + 1] = look(x + 1.6, -60.4 + up, 60.8, x, -59.8 + up, 58.5);
               }
               // shape:side:turn:glow, as in a /rearch report: each in the front row, the same with glow flipped behind it
               String[] items = list.split(",");
               // GTNH_ARCH_LIFT: blocks above the ground, so parts that hang below a block are in the air
               int up = Integer.parseInt(System.getenv().getOrDefault("GTNH_ARCH_LIFT", "0"));
               for (int i = 0; i < items.length; i++) {
                  String[] f = items[i].split(":");
                  boolean alone = System.getenv("GTNH_ARCH_AROUND") != null;
                  int x = 68 - i * (alone ? 4 : 2), shape = Integer.parseInt(f[0]), side = Integer.parseInt(f[1]), turn = Integer.parseInt(f[2]);
                  boolean glow = f.length > 3 && f[3].equals("1");
                  set(l, new BlockPos(x, -60 + up, 58), shape, side, turn, mat, glow);
                  if (alone) {
                     continue;
                  }
                  l.setBlock(new BlockPos(x - 1, -60 + up, 58), mat, 3);
                  set(l, new BlockPos(x, -60 + up, 62), shape, side, turn, mat, !glow);
                  l.setBlock(new BlockPos(x - 1, -60 + up, 62), mat, 3);
                  if (System.getenv("GTNH_ARCH_LAMP") != null) {
                     // uneven light: a lamp to one side of each pair, as in a build at night
                     l.setBlock(new BlockPos(x + 1, -60, 60), Blocks.GLOWSTONE.defaultBlockState(), 3);
                  }
               }
            } else {
               for (int i = 0; i < SHAPES.length; i++) {
                  int x = 68 - i * 2;
                  set(l, new BlockPos(x, -60, 58), SHAPES[i], mat, false);
                  l.setBlock(new BlockPos(x - 1, -60, 58), mat, 3);
                  set(l, new BlockPos(x, -60, 62), SHAPES[i], mat, true);
                  l.setBlock(new BlockPos(x - 1, -60, 62), mat, 3);
               }
            }
            view(sp, 0);
         });
         since = System.currentTimeMillis();
      }
      if (ticks < 60 || System.currentTimeMillis() - since < (step == 0 ? 20000 : 8000)) {
         return;
      }
      since = System.currentTimeMillis();
      if (step < VIEWS.length) {
         Screenshot.grab(mc.gameDirectory, "material_" + step + ".png", mc.getMainRenderTarget(), msg -> System.out.println("[material] " + msg.getString()));
         int next = Math.min(step + 1, VIEWS.length - 1);
         server.execute(() -> view(sp, next));
      } else {
         System.out.println("[material] ALL OK");
         mc.stop();
      }
      step++;
   }

   /** feet position and the yaw / pitch that put the point (tx, ty, tz) in the middle of the screen */
   private static double[] look(double x, double feetY, double z, double tx, double ty, double tz) {
      double eye = feetY + 1.62, dx = tx - x, dy = ty - eye, dz = tz - z;
      double yaw = Math.toDegrees(Math.atan2(-dx, dz)), pitch = Math.toDegrees(-Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
      return new double[]{x, feetY, z, yaw, pitch};
   }

   private static void view(ServerPlayer sp, int i) {
      double[] v = VIEWS[i];
      sp.connection.teleport(v[0], v[1], v[2], (float) v[3], (float) v[4]);
   }

   private static void set(ServerLevel l, BlockPos p, int shape, BlockState mat, boolean glow) {
      set(l, p, shape, 0, 0, mat, glow);
   }

   private static void set(ServerLevel l, BlockPos p, int shape, int side, int turn, BlockState mat, boolean glow) {
      l.setBlock(p, GtnhArch.SHAPE.get().defaultBlockState().setValue(ShapeBlock.GLOW, glow), 3);
      ((ShapeBE) l.getBlockEntity(p)).setData(new ShapeData(shape, side, turn, 0, 0, mat, null, ""));
   }
}
