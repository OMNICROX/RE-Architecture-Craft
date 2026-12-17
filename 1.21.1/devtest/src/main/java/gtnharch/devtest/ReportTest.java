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

/** Dev-only pictures of sloped, curved and overhanging shapes by day (GTNH_ARCH_DEVTEST=report), next to full blocks. */
final class ReportTest {
   // roof tile, triglyph corner, gable overhang end, ridge overhang, cornice, cornice bottom, arch 1, arch 3 part A
   private static final int[] SHAPES = {0, 25, 42, 44, 51, 57, 61, 63};
   private static final int[] BRICKS = {116, 115, 20, 44, 51, 22, 23, 21};
   private static final double[][] VIEWS = {{61.5, -55.5, 49.5, 0, 24}, {70.8, -56.8, 51.5, 52, 18}, {57.2, -57.2, 56.2, -35, 25}, {64.4, -57.2, 56.0, 20, 25}, {65.0, -60.4, 58.2, 42, 12}, {65.0, -58.4, 61.2, 42, 12}, {55.6, -60.6, 57.0, 5, -2}, {69.6, -59.0, 56.6, 20, 18}};
   private static int ticks, step, late;
   private static long since;

   private ReportTest() {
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
         server.execute(() -> {
            sp.setGameMode(GameType.SPECTATOR);
            for (String c : new String[]{"difficulty peaceful", "clear @a", "time set 4000", "weather clear"}) {
               server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), c);
            }
            ServerLevel l = server.overworld();
            for (BlockPos p : BlockPos.betweenClosed(40, -60, 40, 95, -48, 80)) {
               l.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
            }
            for (BlockPos p : BlockPos.betweenClosed(40, -61, 40, 95, -61, 80)) {
               l.setBlock(p, Blocks.STONE.defaultBlockState(), 2);
            }
            BlockState white = Blocks.WHITE_CONCRETE.defaultBlockState(), bricks = Blocks.BRICKS.defaultBlockState();
            for (int i = 0; i < SHAPES.length; i++) {
               int x = 69 - i * 2;
               set(l, new BlockPos(x, -59, 59), SHAPES[i], white);
               set(l, new BlockPos(x, -57, 62), BRICKS[i], bricks);
               l.setBlock(new BlockPos(x - 1, -59, 60), white, 3);
            }
            // overhangs and a railing between full blocks
            for (int i = 0; i < HANGING.length; i++) {
               BlockPos p = new BlockPos(44 + i * 3, -58, 70);
               set(l, p, HANGING[i], white);
               for (net.minecraft.core.Direction d : net.minecraft.core.Direction.values()) {
                  if (d.getStepY() == 0) {
                     l.setBlock(p.relative(d), Blocks.STONE.defaultBlockState(), 3);
                  }
               }
            }
            // a column, and a ball on top of it
            for (int y = -60; y < -57; y++) {
               set(l, new BlockPos(52, y, 59), 15, white);
            }
            set(l, new BlockPos(52, -57, 59), 33, white);
            view(sp, 0);
         });
         since = System.currentTimeMillis();
      }
      if (ticks < 60 || System.currentTimeMillis() - since < (step == 0 ? 20000 : 8000)) {
         return;
      }
      since = System.currentTimeMillis();
      if (step < VIEWS.length) {
         String name = "report_" + step;
         Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(), msg -> System.out.println("[report] " + msg.getString()));
         int next = Math.min(step + 1, VIEWS.length - 1);
         server.execute(() -> view(sp, next));
      } else if (late++ < 10 && gtnharch.client.ShapeModels.key(mc.level, new BlockPos(44 + (HANGING.length - 1) * 3, -58, 70), null) == null) {
         // the shapes at the far end are not here yet
         return;
      } else {
         int bad = stretched() + missing(mc) + shadedTwice(mc) + litFromInside(mc);
         System.out.println("[report] shader pack shades: " + gtnharch.client.ShaderShading.active() + ", stretched, missing or wrongly shaded faces: " + bad);
         System.out.println(bad == 0 ? "[report] ALL OK" : "[report] FAIL");
         System.out.println("[report] curves under shaders: " + gtnharch.client.CurveNormals.GIVEN + " smooth, " + gtnharch.client.CurveNormals.LEFT + " left");
         mc.stop();
      }
      step++;
   }

   private static void view(ServerPlayer sp, int i) {
      double[] v = VIEWS[i];
      sp.connection.teleport(v[0], v[1], v[2], (float) v[3], (float) v[4]);
   }

   private static void set(ServerLevel l, BlockPos p, int shape, BlockState mat) {
      l.setBlock(p, GtnhArch.SHAPE.get().defaultBlockState().setValue(ShapeBlock.GLOW, false), 3);
      ((ShapeBE) l.getBlockEntity(p)).setData(new ShapeData(shape, 0, 0, 0, 0, mat, null, ""));
   }

   private static final int[] HANGING = {40, 41, 44, 50, 51, 54, 70, 71, 81, 85};

   /** faces above or below a full block next door that are left out although nothing hides them */
   private static int missing(Minecraft mc) {
      int bad = 0, hidden = 0;
      for (int i = 0; i < HANGING.length; i++) {
         gtnharch.client.ShapeModels.RenderKey key = gtnharch.client.ShapeModels.key(mc.level, new BlockPos(44 + i * 3, -58, 70), null);
         java.util.List<gtnharch.geom.Mesh.Face> faces = gtnharch.geom.Geometry.mesh(key.geom()).faces;
         for (int f = 0; f < faces.size(); f++) {
            if (key.culled().get(f)) {
               hidden++;
               bad += faces.get(f).inBlock() ? 0 : 1;
            }
         }
      }
      System.out.println("[report] faces hidden by full blocks: " + hidden);
      return hidden == 0 ? bad + 1 : bad;
   }

   /** sloped and curved faces bring shading of their own, but never where a shader pack shades them as well */
   private static int shadedTwice(Minecraft mc) {
      int bad = 0;
      for (int i = 0; i < SHAPES.length; i++) {
         gtnharch.client.ShapeModels.RenderKey k = gtnharch.client.ShapeModels.key(mc.level, new BlockPos(69 - i * 2, -59, 59), null);
         bad += k.shaderShading() == gtnharch.client.ShaderShading.active() ? 0 : 1;
         int[] dark = new int[2];
         for (int pack = 0; pack < 2; pack++) {
            for (java.util.List<net.minecraft.client.renderer.block.model.BakedQuad> quads : gtnharch.client.ShapeModels.quads(new gtnharch.client.ShapeModels.RenderKey(k.geom(), k.base(), k.sec(), k.culled(), k.ctm(), k.panels(), k.dark(), pack == 1)).values()) {
               for (net.minecraft.client.renderer.block.model.BakedQuad q : quads) {
                  int[] v = q.getVertices();
                  for (int c = 3; c < 32; c += 8) {
                     dark[pack] += v[c] == -1 ? 0 : 1;
                  }
               }
            }
         }
         // the cornices and the gable end may be all flat sides
         bad += dark[1];
         if (SHAPES[i] == 0 || SHAPES[i] == 25 || SHAPES[i] == 61) {
            bad += dark[0] == 0 ? 1 : 0;
         }
      }
      return bad;
   }

   /** faces outside the block but on its very side: the game takes their light from inside the block next door */
   private static int litFromInside(Minecraft mc) {
      int bad = 0;
      gtnharch.client.ShapeModels.RenderKey k = gtnharch.client.ShapeModels.key(mc.level, new BlockPos(69, -59, 59), null);
      for (int shape = 0; shape < gtnharch.geom.ShapeTable.COUNT; shape++) {
         for (int turned = 0; turned < 24; turned++) {
            for (java.util.List<net.minecraft.client.renderer.block.model.BakedQuad> quads : gtnharch.client.ShapeModels.quads(new gtnharch.client.ShapeModels.RenderKey(new gtnharch.geom.Geometry.Key(shape, turned / 4, turned % 4, 0, 0), k.base(), k.sec(), new java.util.BitSet(), k.ctm(), k.panels(), k.dark(), k.shaderShading())).values()) {
               for (net.minecraft.client.renderer.block.model.BakedQuad q : quads) {
                  float[][] c = new float[4][3];
                  for (int i = 0; i < 12; i++) {
                     c[i / 3][i % 3] = Float.intBitsToFloat(q.getVertices()[i / 3 * 8 + i % 3]);
                  }
                  bad += flush(c) ? 1 : 0;
               }
            }
         }
      }
      System.out.println("[report] faces lit from inside the block next door: " + bad);
      return bad;
   }

   private static boolean flush(float[][] c) {
      for (int axis = 0; axis < 3; axis++) {
         float at = c[0][axis];
         if ((Math.abs(at) < 1.0E-4F || Math.abs(at - 1.0F) < 1.0E-4F) && Math.abs(c[1][axis] - at) + Math.abs(c[2][axis] - at) + Math.abs(c[3][axis] - at) < 1.0E-4F) {
            for (float[] p : c) {
               for (int b = 0; b < 3; b++) {
                  if (b != axis && (p[b] < -0.001F || p[b] > 1.001F)) {
                     return true;
                  }
               }
            }
         }
      }
      return false;
   }

   /** outer faces laid out by their place that show a single line of pixels, over all shapes, sides and turns */
   private static int stretched() {
      int bad = 0;
      // past the edge of the texture: the last line of pixels is all there is
      for (int shape = 0; shape < gtnharch.geom.ShapeTable.COUNT; shape++) {
         for (int turned = 0; turned < 24; turned++) {
            for (gtnharch.geom.Mesh.Face f : gtnharch.geom.Geometry.mesh(new gtnharch.geom.Geometry.Key(shape, turned / 4, turned % 4, 0, 0)).faces) {
               for (int i = 0; i < f.count() * 2; i++) {
                  if (f.uv[i] < -1.0E-4 || f.uv[i] > 1.0001) {
                     bad++;
                     break;
                  }
               }
            }
         }
      }
      for (int shape : new int[]{8, 9, 10, 11, 25, 39, 40, 41, 42, 43, 44, 45, 50, 51, 52, 53, 54, 55, 56, 93}) {
         for (int turned = 0; turned < 24; turned++) {
            for (gtnharch.geom.Mesh.Face f : gtnharch.geom.Geometry.mesh(new gtnharch.geom.Geometry.Key(shape, turned / 4, turned % 4, 0, 0)).faces) {
               double u = 0.0, p = 0.0;
               for (int i = 1; i + 1 < f.count(); i++) {
                  double[] a = new double[5], b = new double[5];
                  for (int k = 0; k < 5; k++) {
                     a[k] = k < 3 ? f.pos[i * 3 + k] - f.pos[k] : f.uv[i * 2 + k - 3] - f.uv[k - 3];
                     b[k] = k < 3 ? f.pos[i * 3 + 3 + k] - f.pos[k] : f.uv[i * 2 + 2 + k - 3] - f.uv[k - 3];
                  }
                  u += a[3] * b[4] - a[4] * b[3];
                  p += Math.abs(a[0] * b[1] - a[1] * b[0]) + Math.abs(a[1] * b[2] - a[2] * b[1]) + Math.abs(a[2] * b[0] - a[0] * b[2]);
               }
               if (f.boundary >= 0 && p > 1.0E-3 && Math.abs(u) < p * 0.1) {
                  bad++;
               }
            }
         }
      }
      return bad;
   }
}
