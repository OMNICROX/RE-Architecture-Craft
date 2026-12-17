package gtnharch.client;

import gtnharch.GtnhArch;
import gtnharch.ShapeBE;
import gtnharch.ShapeData;
import gtnharch.geom.Geometry;
import gtnharch.geom.Mesh;
import gtnharch.geom.RoofGen;
import gtnharch.geom.V3;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The loader-free part of a shape's block model: the per-position render key (neighbour culling, connected textures),
 * the material lookups and the baked quads per render type. Each loader wraps it in its own model class.
 */
public final class ShapeModels {
   /** up to 20 KB each, and needed only while chunks are built: forty thousand of them, as it was once, filled a gigabyte */
   private static final Map<RenderKey, Baked> QUADS = new ConcurrentHashMap<>();
   private static final Map<BlockState, MatInfo> MATS = new ConcurrentHashMap<>();

   /**
    * Makes a quad. Vanilla's quads have no per-quad ambient-occlusion flag or vertex normals; NeoForge's do, so it
    * swaps in its own factory. Elsewhere the {@link Baked#flat} set says which quads skip ambient occlusion.
    */
   public static volatile QuadFactory QUAD = (pos, uv, side, info, normals, colors, ao) -> new BakedQuad(pos[0], pos[1], pos[2], pos[3], uv[0], uv[1], uv[2], uv[3], side, info);

   @FunctionalInterface
   public interface QuadFactory {
      /** normals: one packed (x, y, z bytes) normal per vertex */
      BakedQuad make(Vector3fc[] pos, long[] uv, Direction side, BakedQuad.MaterialInfo info, int[] normals, int[] colors, boolean ao);
   }

   private ShapeModels() {
   }

   public static void clearCaches() {
      QUADS.clear();
      MATS.clear();
      COVERS.clear();
      SIDES.clear();
   }

   public static MatInfo mat(BlockState var0) {
      return MATS.computeIfAbsent(var0, var0x -> {
         BlockStateModel var1 = Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(var0x);
         List<BlockStateModelPart> parts = new ArrayList<>();
         var1.collectParts(RandomSource.create(42L), parts);
         BakedQuad.MaterialInfo info = null;
         for (BlockStateModelPart part : parts) {
            List<BakedQuad> q = part.getQuads(Direction.NORTH);
            if (!q.isEmpty()) {
               info = q.get(0).materialInfo();
               break;
            }
         }
         if (info == null) {
            for (BlockStateModelPart part : parts) {
               for (BakedQuad q : part.getQuads(null)) {
                  if (q.direction() == Direction.NORTH) {
                     info = q.materialInfo();
                     break;
                  }
               }
               if (info != null) {
                  break;
               }
            }
         }
         if (info == null) {
            net.minecraft.client.resources.model.sprite.Material.Baked particle = var1.particleMaterial();
            info = BakedQuad.MaterialInfo.of(particle, particle.sprite().transparency(), -1, null, 0);
         }

         ChunkSectionLayer layer = info.layer();
         boolean translucent = layer == ChunkSectionLayer.TRANSLUCENT;
         boolean opaque = var0x.canOcclude() && layer == ChunkSectionLayer.SOLID;
         boolean emissive = var0x.getLightEmission() > 0;
         return new MatInfo(info.sprite(), info, info.isTinted(), emissive, opaque, translucent);
      });
   }

   /** a shape's materials: 0 base, 1 secondary (cladding of old), 2..7 the face panels by the shape's own side, null where there is none */
   public static BlockState[] materials(BlockState base, BlockState sec, gtnharch.Panels panels) {
      BlockState[] m = new BlockState[8];
      m[0] = base;
      m[1] = effectiveSecondary(base, sec);
      if (panels != null) {
         for (int i = 0; i < 6; i++) {
            m[2 + i] = panels.get(i);
         }
      }
      return m;
   }

   /** which of {@link #materials} a face shows */
   public static int matOf(Mesh.Face face, Geometry.Key key, BlockState[] mats, gtnharch.Panels panels) {
      if (panels != null && !panels.isEmpty()) {
         int i = 2 + gtnharch.Panels.sideOf(face, key.side(), key.turn());
         if (mats[i] != null) {
            return i;
         }
      }
      return face.mat;
   }

   public static BlockState effectiveSecondary(BlockState var0, BlockState var1) {
      if (var1 == null) {
         return var0;
      } else {
         return mat(var1).translucent() ? var0 : var1;
      }
   }

   public static int cats(BlockAndTintGetter var0, BlockPos var1, ShapeData var2) {
      if (!Geometry.usesNeighbours(var2.shape())) {
         return 0;
      } else {
         int[] var3 = new int[6];

         for (int var4 = 0; var4 < 6; var4++) {
            if (var2.connectionEnabled(var4)) {
               Direction var5 = Direction.from3DDataValue(var4);
               BlockEntity var6 = var0.getBlockEntity(var1.relative(var5));
               if (var6 instanceof ShapeBE) {
                  ShapeBE var7 = (ShapeBE)var6;
                  ShapeData var8 = var7.data();
                  // one that stands another way up does not line up: its end would stay open
                  if (var8.side() == var2.side() && var8.connectionEnabled(var5.getOpposite().get3DDataValue())) {
                     var3[var4] = RoofGen.category(var8.shape());
                  }
               }
            }
         }

         return Geometry.packCats(var3);
      }
   }

   public static Geometry.Key geomKey(BlockAndTintGetter var0, BlockPos var1, ShapeData var2) {
      return new Geometry.Key(var2.shape(), var2.side(), var2.turn(), var2.offX(), cats(var0, var1, var2), var2.extra());
   }

   /** whether a shape has light materials that are brushed off (Glow Brush): they are drawn like any other block then */
   static boolean dark(BlockState base, BlockState sec, gtnharch.Panels panels, boolean glow) {
      return !glow && gtnharch.ShapeBlock.hasLight(base, sec, panels);
   }

   /** the render key of a shape with nothing around it */
   public static RenderKey alone(ShapeData d, boolean glow) {
      return new RenderKey(new Geometry.Key(d.shape(), d.side(), d.turn(), d.offX(), 0, d.extra()), d.base(), d.sec(), new BitSet(), "", d.panels(), dark(d.base(), d.sec(), d.panels(), glow), ShaderShading.active());
   }

   /** why a render key last came out as null, for the bug report */
   static volatile RuntimeException lastFailure;

   /** the render key of the shape at a position, or null when there is no shape data */
   public static RenderKey key(BlockAndTintGetter var1, BlockPos var2, ShapeData var5) {
      if (var5 == null) {
         if (!(var1.getBlockEntity(var2) instanceof ShapeBE var7)) {
            return null;
         }

         var5 = var7.data();
      }

      try {
         Geometry.Key var23 = geomKey(var1, var2, var5);
         Mesh var24 = Geometry.mesh(var23);
         BitSet var8 = new BitSet();
         CoverKey[] var9 = new CoverKey[6];
         boolean[] var10 = new boolean[6];
         boolean[] var11 = new boolean[6];
         Block[] var12 = new Block[6];
         BitSet[] sides = new BitSet[6];
         BlockState[] var13 = materials(var5.base(), var5.sec(), var5.panels());

         for (int var14 = 0; var14 < var24.faces.size(); var14++) {
            Mesh.Face var15 = var24.faces.get(var14);
            int var16 = var15.boundary;
            if (var16 >= 0) {
               if (!var11[var16]) {
                  var11[var16] = true;
                  Direction var17 = Direction.from3DDataValue(var16);
                  BlockPos var18 = var2.relative(var17);
                  BlockState var19 = var1.getBlockState(var18);
                  if (var19.isSolidRender()) {
                     var10[var16] = true;
                  } else if (!var19.is(GtnhArch.SHAPE.get()) && Block.isShapeFullBlock(var19.getShape(var1, var18))) {
                     var12[var16] = var19.getBlock();
                  } else if (var19.is(GtnhArch.SHAPE.get()) && var1.getBlockEntity(var18) instanceof ShapeBE var20) {
                     var9[var16] = coverKey(var1, var18, var20.data(), var17.getOpposite().get3DDataValue());
                  }
               }

               // a neighbour hides what lies against it, not the parts of an overhang or a railing above or below it
               boolean against = var15.inBlock();
               if (var10[var16] && against) {
                  var8.set(var14);
               } else if (var9[var16] != null) {
                  BitSet sc = sides[var16];
                  if (sc == null) {
                     sc = sides[var16] = sideCovered(var23, var24, var16, var9[var16], var5);
                  }
                  if (sc.get(var14)) {
                     var8.set(var14);
                  }
               } else if (against && var12[var16] != null && var12[var16] == var13[matOf(var15, var23, var13, var5.panels())].getBlock()) {
                  var8.set(var14);
               }
            }
         }

         StringBuilder var25 = new StringBuilder();
         String[] var26 = new String[8];
         boolean anyCtm = false;
         for (int ci = 0; ci < 8; ci++) {
            var26[ci] = var13[ci] == null ? null : Ctm.set(var13[ci].getBlock());
            anyCtm |= var26[ci] != null;
         }
         if (anyCtm) {
            for (int var27 = 0; var27 < var24.faces.size(); var27++) {
               if (!var8.get(var27)) {
                  Mesh.Face var29 = var24.faces.get(var27);
                  int fm = matOf(var29, var23, var13, var5.panels());
                  if (var26[fm] != null) {
                     Direction var30 = Direction.from3DDataValue((var29.geo != null ? var29.geo : var29.normal).facing());
                     Block var31 = var13[fm].getBlock();
                     int var32 = Ctm.tile(var2, var30, var3x -> Ctm.shows(var1, var3x, var30, var31));
                     var25.append(var27).append(':').append(var32).append(',');
                  }
               }
            }
         }

         BlockState self = var1.getBlockState(var2);
         boolean glow = !self.hasProperty(gtnharch.ShapeBlock.GLOW) || self.getValue(gtnharch.ShapeBlock.GLOW);
         return new RenderKey(var23, var5.base(), var5.sec(), var8, var25.toString(), var5.panels(), dark(var5.base(), var5.sec(), var5.panels(), glow), ShaderShading.active());
      } catch (RuntimeException var22) {
         lastFailure = var22;
         return null;
      }
   }

   /** a neighbour's polygons on one side depend only on its geometry and materials, so they are worked out once */
   private static final Map<CoverKey, List<Object[]>> COVERS = new ConcurrentHashMap<>();
   /** which faces of a shape a neighbour shape hides on one side: worked out once per pair of shapes and side */
   private static final Map<SideKey, BitSet> SIDES = new ConcurrentHashMap<>();

   record CoverKey(Geometry.Key geom, int side, BlockState base, BlockState sec, gtnharch.Panels panels) {
   }

   record SideKey(Geometry.Key geom, int side, CoverKey cover, BlockState base, BlockState sec, gtnharch.Panels panels) {
   }

   private static CoverKey coverKey(BlockAndTintGetter var0, BlockPos var1, ShapeData var2, int var3) {
      return new CoverKey(geomKey(var0, var1, var2), var3, var2.base(), var2.sec(), var2.panels());
   }

   private static List<Object[]> coverPolys(CoverKey key) {
      Geometry.Key ck = key.geom();
      int var3 = key.side();
      Mesh var4 = Geometry.mesh(ck);
      BlockState[] var5 = materials(key.base(), key.sec(), key.panels());
      ArrayList<Object[]> var6 = new ArrayList<>();

      for (Mesh.Face var8 : var4.faces) {
         if (var8.boundary == var3) {
            double[][] var9 = new double[var8.count()][];

            for (int var10 = 0; var10 < var8.count(); var10++) {
               var9[var10] = Mesh.planeUV(var8, var10, var3);
            }

            BlockState cm = var5[matOf(var8, ck, var5, key.panels())];
            var6.add(new Object[]{var9, cm.getBlock(), mat(cm).opaque()});
         }
      }

      return var6;
   }

   private static BitSet sideCovered(Geometry.Key self, Mesh mesh, int side, CoverKey cover, ShapeData d) {
      if (SIDES.size() > 60000) {
         SIDES.clear();
      }
      if (COVERS.size() > 20000) {
         COVERS.clear();
      }
      return SIDES.computeIfAbsent(new SideKey(self, side, cover, d.base(), d.sec(), d.panels()), k -> {
         List<Object[]> polys = COVERS.computeIfAbsent(cover, ShapeModels::coverPolys);
         BlockState[] mats = materials(d.base(), d.sec(), d.panels());
         BitSet out = new BitSet();
         for (int i = 0; i < mesh.faces.size(); i++) {
            Mesh.Face face = mesh.faces.get(i);
            if (face.boundary == side && covered(face, side, polys, mats[matOf(face, self, mats, d.panels())].getBlock())) {
               out.set(i);
            }
         }
         return out;
      });
   }

   /** whether the neighbour's polygons hide a face completely: what they leave of it, cut out piece by piece, is nothing */
   private static boolean covered(Mesh.Face face, int side, List<Object[]> polys, Block block) {
      double[][] whole = new double[face.count()][];
      for (int i = 0; i < whole.length; i++) {
         whole[i] = Mesh.planeUV(face, i, side);
      }
      List<double[][]> left = new ArrayList<>();
      left.add(whole);
      for (Object[] poly : polys) {
         if ((Boolean)poly[2] || poly[1] == block) {
            List<double[][]> next = new ArrayList<>();
            for (double[][] piece : left) {
               cutOut(piece, (double[][])poly[0], next);
            }
            left = next;
            if (left.isEmpty()) {
               return true;
            }
         }
      }
      double area = 0.0;
      for (double[][] piece : left) {
         area += Math.abs(area(piece));
      }
      return area < 1.0E-4;
   }

   /** the parts of a convex polygon outside of another one */
   private static void cutOut(double[][] piece, double[][] hole, List<double[][]> out) {
      double turn = area(hole);
      if (Math.abs(turn) < 1.0E-9) {
         out.add(piece);
         return;
      }
      List<double[][]> outside = new ArrayList<>();
      double[][] rest = piece;
      for (int i = 0; i < hole.length; i++) {
         double[] a = hole[i], b = hole[(i + 1) % hole.length];
         double len = Math.hypot(b[0] - a[0], b[1] - a[1]);
         if (len < 1.0E-9) {
            continue;
         }
         double nx = (a[1] - b[1]) / len, ny = (b[0] - a[0]) / len;
         if (turn < 0.0) {
            nx = -nx;
            ny = -ny;
         }
         double[][] beyond = half(rest, a, -nx, -ny);
         if (beyond != null) {
            outside.add(beyond);
         }
         rest = half(rest, a, nx, ny);
         if (rest == null) {
            // nothing of the piece lies in the hole
            out.add(piece);
            return;
         }
      }
      out.addAll(outside);
   }

   /** the part of a convex polygon on one side of a line, or null when there is none worth drawing */
   private static double[][] half(double[][] poly, double[] at, double nx, double ny) {
      List<double[]> out = new ArrayList<>();
      for (int i = 0; i < poly.length; i++) {
         double[] p = poly[i], q = poly[(i + 1) % poly.length];
         double dp = (p[0] - at[0]) * nx + (p[1] - at[1]) * ny, dq = (q[0] - at[0]) * nx + (q[1] - at[1]) * ny;
         if (dp >= 0.0) {
            out.add(p);
         }
         if (dp > 0.0 && dq < 0.0 || dp < 0.0 && dq > 0.0) {
            double t = dp / (dp - dq);
            out.add(new double[]{p[0] + (q[0] - p[0]) * t, p[1] + (q[1] - p[1]) * t});
         }
      }
      double[][] r = out.toArray(new double[0][]);
      return r.length < 3 || Math.abs(area(r)) < 1.0E-9 ? null : r;
   }

   private static double area(double[][] poly) {
      double sum = 0.0;
      for (int i = 0; i < poly.length; i++) {
         double[] p = poly[i], q = poly[(i + 1) % poly.length];
         sum += p[0] * q[1] - q[0] * p[1];
      }
      return sum / 2.0;
   }

   /** every quad of the key */
   public static Baked quads(RenderKey var0) {
      if (QUADS.size() > 8000) {
         QUADS.clear();
      }

      return QUADS.computeIfAbsent(var0, ShapeModels::bake);
   }

   private static Baked bake(RenderKey var0) {
      Mesh var1 = Geometry.mesh(var0.geom());
      BlockState[] var2 = materials(var0.base(), var0.sec(), var0.panels());
      MatInfo[] var3 = new MatInfo[8];
      for (int mi = 0; mi < 8; mi++) {
         var3[mi] = var2[mi] == null ? null : mat(var2[mi]);
         if (var0.dark() && var3[mi] != null) {
            var3[mi] = var3[mi].unlit();
         }
      }
      List<BakedQuad> out = new ArrayList<>();
      List<int[]> colors = new ArrayList<>(), corners = new ArrayList<>();
      BitSet flat = new BitSet();
      HashMap<Integer, Integer> var5 = new HashMap<>();
      if (!var0.ctm().isEmpty()) {
         for (String var9 : var0.ctm().split(",")) {
            if (!var9.isEmpty()) {
               String[] var10 = var9.split(":");
               var5.put(Integer.parseInt(var10[0]), Integer.parseInt(var10[1]));
            }
         }
      }

      String[] var14 = new String[8];
      for (int mi = 0; mi < 8; mi++) {
         var14[mi] = var2[mi] == null ? null : Ctm.set(var2[mi].getBlock());
      }

      for (int var15 = 0; var15 < var1.faces.size(); var15++) {
         if (!var0.culled().get(var15)) {
            Mesh.Face var16 = var1.faces.get(var15);
            int fm = matOf(var16, var0.geom(), var2, var0.panels());
            MatInfo var17 = var3[fm];
            Integer var18 = var5.get(var15);
            TextureAtlasSprite joined = var18 != null && var14[fm] != null ? Ctm.sprite(var14[fm], var18) : null;
            if (joined != null) {
               var17 = var17.withSprite(joined);
            }

            int var11 = var16.count();
            boolean smooth = var1.smooth().get(var15);
            if (var11 != 3 && var11 != 4) {
               for (int var13 = 1; var13 + 1 < var11; var13++) {
                  add(out, colors, corners, flat, var16, new int[]{0, var13, var13 + 1, var13 + 1}, var17, fm, smooth, !var0.shaderShading());
               }
            } else {
               add(out, colors, corners, flat, var16, new int[]{0, 1, 2, var11 == 4 ? 3 : 2}, var17, fm, smooth, !var0.shaderShading());
            }
         }
      }

      int flags = 0;
      for (BakedQuad q : out) {
         flags |= q.materialInfo().flags();
      }
      return new Baked(List.copyOf(out), flat, flags, colors.toArray(new int[0][]), corners.toArray(new int[0][]));
   }

   private static void add(List<BakedQuad> out, List<int[]> colors, List<int[]> corners, BitSet flat, Mesh.Face face, int[] idx, MatInfo mat, int tint, boolean smooth, boolean shaded) {
      boolean ao = aoFor(face, mat, smooth);
      if (!ao) {
         flat.set(out.size());
      }
      int[] shading = shaded ? shading(face, idx, mat) : null;
      colors.add(shading);
      corners.add(shaded ? null : corners(face, idx));
      // Sodium has a way of its own to shade faces without smooth lighting, which Iris does not turn off: not asked for, then
      out.add(quad(face, idx, mat, tint, shading, ao, shaded || ao));
   }

   /** for shader packs: where each corner of a curved face looks to (x, y, z in a byte each), null for faces that are flat */
   private static int[] corners(Mesh.Face face, int[] idx) {
      if (gtnharch.geom.QuadOrder.axisAligned(face)) {
         return null;
      }
      int[] out = new int[4];
      boolean curved = false;
      for (int i = 0; i < 4; i++) {
         double x = face.nrm[idx[i] * 3], y = face.nrm[idx[i] * 3 + 1], z = face.nrm[idx[i] * 3 + 2], len = Math.sqrt(x * x + y * y + z * z);
         if (len < 1.0E-9) {
            return null;
         }
         out[i] = (int)Math.round(x / len * 127.0) & 0xFF | ((int)Math.round(y / len * 127.0) & 0xFF) << 8 | ((int)Math.round(z / len * 127.0) & 0xFF) << 16;
         curved |= out[i] != out[0];
      }
      return curved ? out : null;
   }

   /** sloped faces and glowing materials skip ambient occlusion */
   static boolean aoFor(Mesh.Face face, MatInfo mat, boolean smooth) {
      return smooth && !mat.emissive() && face.sink == 0.0 && gtnharch.geom.QuadOrder.axisAligned(face);
   }

   /** a texture coordinate kept a hair off the edge: right on it, a pixel here and there showed the texture next door */
   private static double inside(double uv) {
      return Math.max(0.001, Math.min(0.999, uv));
   }

   /** how bright a surface is by the way it faces, as ArchitectureCraft has it; along an axis that is what the game says too */
   private static float shade(double x, double y, double z) {
      return (float)(0.6 * x * x + 0.8 * z * z + (y > 0.0 ? 1.0 : 0.5) * y * y);
   }

   /** a quad of a shape, shaded by the game or, as an item, by its normals */
   public static BakedQuad quad(Mesh.Face var0, int[] var1, MatInfo var2, int var3) {
      return quad(var0, var1, var2, var3, null, aoFor(var0, var2, true), true);
   }

   /**
    * The colours (grey) of a curved or sloped face in the world, null for others. The game shades by the one direction out
    * of six a face looks in most, so a sphere got six patches with hard edges and a roof the brightness of a floor. Such
    * faces bring their shading along instead, corner by corner.
    */
   private static int[] shading(Mesh.Face face, int[] idx, MatInfo mat) {
      if (mat.emissive() || gtnharch.geom.QuadOrder.axisAligned(face)) {
         return null;
      }
      int[] out = new int[4];
      for (int i = 0; i < 4; i++) {
         double x = face.nrm[idx[i] * 3], y = face.nrm[idx[i] * 3 + 1], z = face.nrm[idx[i] * 3 + 2], len = x * x + y * y + z * z;
         out[i] = 0xFF000000 | Math.round(255.0F * (len < 1.0E-9 ? 1.0F : (float)(shade(x, y, z) / len))) * 0x010101;
      }
      return out;
   }

   private static BakedQuad quad(Mesh.Face var0, int[] var1, MatInfo var2, int var3, int[] colors, boolean ao, boolean shade) {
      if (gtnharch.geom.QuadOrder.axisAligned(var0)) {
         var1 = gtnharch.geom.QuadOrder.arrange(var0.pos, var1, (var0.geo != null ? var0.geo : var0.normal).facing());
      }

      TextureAtlasSprite var5 = var2.sprite();
      Vector3fc[] pos = new Vector3fc[4];
      double sink = var0.sink;
      V3 out = sink == 0.0 ? V3.ZERO : var0.geo;
      long[] uv = new long[4];
      int[] normals = new int[4];

      for (int var6 = 0; var6 < 4; var6++) {
         int var7 = var1[var6];
         double var9 = var0.nrm[var7 * 3];
         double var11 = var0.nrm[var7 * 3 + 1];
         double var13 = var0.nrm[var7 * 3 + 2];
         double var15 = Math.sqrt(var9 * var9 + var11 * var11 + var13 * var13);
         if (var15 > 1.0E-9) {
            var9 /= var15;
            var11 /= var15;
            var13 /= var15;
         }

         pos[var6] = new Vector3f((float)(var0.pos[var7 * 3] - sink * out.x), (float)(var0.pos[var7 * 3 + 1] - sink * out.y), (float)(var0.pos[var7 * 3 + 2] - sink * out.z));
         uv[var6] = net.minecraft.client.model.geom.builders.UVPair.pack(var5.getU((float)inside(var0.uv[var7 * 2])), var5.getV((float)inside(var0.uv[var7 * 2 + 1])));
         normals[var6] = (int)Math.round(var9 * 127.0) & 0xFF | ((int)Math.round(var11 * 127.0) & 0xFF) << 8 | ((int)Math.round(var13 * 127.0) & 0xFF) << 16;
      }

      V3 var18 = var0.geo != null ? var0.geo : var0.normal;
      Direction var19 = Direction.from3DDataValue(var18.facing());
      BakedQuad.MaterialInfo src = var2.info();
      BakedQuad.MaterialInfo info = new BakedQuad.MaterialInfo(
         var5,
         src.layer(),
         src.itemRenderType(),
         src.itemGlintRenderType(),
         src.itemGlintSpecialRenderType(),
         var2.tinted() ? var3 : -1,
         !shade || var2.emissive() || colors != null ? Direction.UP : null,
         var2.emissive() ? 15 : 0
      );
      return QUAD.make(pos, uv, var19, info, normals, colors, ao);
   }

   /** the tint of a material (leaves are grey without), white when it has none; level and position may be null */
   public static int tint(BlockState state, BlockAndTintGetter level, BlockPos pos) {
      if (!mat(state).tinted()) {
         return -1;
      }

      net.minecraft.client.color.block.BlockTintSource src = Minecraft.getInstance().getBlockColors().getTintSource(state, 0);
      return src == null ? -1 : level == null ? src.color(state) : src.colorInWorld(state, level, pos);
   }

   /** the tint of a shape or face panel item, by material slot */
   public static int itemColor(net.minecraft.world.item.ItemStack stack, int slot) {
      BlockState state;
      if (stack.is(GtnhArch.CLADDING.get())) {
         state = gtnharch.ShapeItems.claddingMaterial(stack);
      } else {
         state = slot < 0 || slot > 7 ? null : materials(gtnharch.ShapeItems.baseOf(stack), gtnharch.ShapeItems.secondaryOf(stack), gtnharch.ShapeItems.panelsOf(stack))[slot];
      }
      return state == null ? -1 : 0xFF000000 | tint(state, null, null);
   }

   /** colour of a shape's tinted faces: the tint of the material the face shows (tint index = material slot) */
   public static int blockColor(BlockState var0x, BlockAndTintGetter var1, BlockPos var2, int var3) {
      if (var1 != null && var2 != null && var3 >= 0) {
         if (var1.getBlockEntity(var2) instanceof ShapeBE var4) {
            ShapeData var7 = var4.data();
            BlockState var6 = var3 == 1 ? effectiveSecondary(var7.base(), var7.sec()) : var7.base();
            if (var3 >= 2 && var3 < 8 && var7.panels().get(var3 - 2) != null) {
               var6 = var7.panels().get(var3 - 2);
            }
            net.minecraft.client.color.block.BlockTintSource src = Minecraft.getInstance().getBlockColors().getTintSource(var6, 0);
            return src == null ? -1 : src.colorInWorld(var6, var1, var2);
         }
      }
      return -1;
   }

   /** material flags (translucent, animated) of the shape at a position, from its materials alone (no render key) */
   public static int flagsAt(BlockAndTintGetter level, BlockPos pos) {
      if (!(level.getBlockEntity(pos) instanceof ShapeBE be) || be.data() == null || be.data().base() == null) {
         return -1;
      }
      ShapeData d = be.data();
      int flags = 0;
      for (BlockState m : materials(d.base(), d.sec(), d.panels())) {
         if (m != null) {
            flags |= mat(m).info().flags();
         }
      }
      return flags;
   }

   /** the shape block's tints: tint index n is material slot n */
   public static List<net.minecraft.client.color.block.BlockTintSource> tintSources() {
      List<net.minecraft.client.color.block.BlockTintSource> out = new ArrayList<>();
      for (int i = 0; i < 8; i++) {
         final int slot = i;
         out.add(new net.minecraft.client.color.block.BlockTintSource() {
            @Override
            public int color(BlockState state) {
               return -1;
            }

            @Override
            public int colorInWorld(BlockState state, BlockAndTintGetter level, BlockPos pos) {
               return blockColor(state, level, pos, slot);
            }
         });
      }
      return out;
   }

   static V3 unused() {
      return V3.ZERO;
   }

   public static record MatInfo(TextureAtlasSprite sprite, BakedQuad.MaterialInfo info, boolean tinted, boolean emissive, boolean opaque, boolean translucent) {
      /** the same material with its light off */
      MatInfo unlit() {
         return this.emissive ? new MatInfo(this.sprite, this.info, this.tinted, false, this.opaque, this.translucent) : this;
      }

      MatInfo withSprite(TextureAtlasSprite s) {
         return new MatInfo(s, this.info, this.tinted, this.emissive, this.opaque, this.translucent);
      }
   }

   /** a shape's quads; the indices in flat are drawn without ambient occlusion */
   public static record Baked(List<BakedQuad> quads, BitSet flat, int flags, int[][] colors, int[][] corners) {
      public static final Baked EMPTY = new Baked(List.of(), new BitSet(), 0, new int[0][], new int[0][]);
   }

   public static record RenderKey(Geometry.Key geom, BlockState base, BlockState sec, BitSet culled, String ctm, gtnharch.Panels panels, boolean dark, boolean shaderShading) {
   }
}
