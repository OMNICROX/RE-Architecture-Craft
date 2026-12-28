package gtnharch.geom;

import java.util.ArrayList;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class Geometry {
   private static final Recent<Geometry.Key, Mesh> MESHES = new Recent<>(8000);
   private static final Recent<Geometry.Key, double[][]> BOXES = new Recent<>(10000);

   /** shapes whose mesh could not be made, and why */
   private static final Map<Geometry.Key, RuntimeException> FAILED = new ConcurrentHashMap<>();

   /** forgets every mesh; they are made again when they are next asked for */
   public static void clearCaches() {
      MESHES.clear();
      BOXES.clear();
      CELLS.clear();
      FAILED.clear();
   }

   /** why a shape's mesh came out empty, or null */
   public static RuntimeException failure(Geometry.Key key) {
      return FAILED.get(key);
   }

   public static int packCats(int[] var0) {
      int var1 = 0;

      for (int var2 = 0; var2 < 6; var2++) {
         var1 |= (var0[var2] & 7) << var2 * 3;
      }

      return var1;
   }

   public static int[] unpackCats(int var0) {
      int[] var1 = new int[6];

      for (int var2 = 0; var2 < 6; var2++) {
         var1[var2] = var0 >> var2 * 3 & 7;
      }

      return var1;
   }

   public static boolean usesNeighbours(int var0) {
      return ShapeTable.kind(var0) == 1;
   }

   public static Mesh mesh(Geometry.Key var0) {
      return MESHES.computeIfAbsent(var0, Geometry::build);
   }

   /** EXPERIMENT (dev only, not released): a shape whose extra is "exp" is built the new way, see {@link QuadOrder#joinLoose} */
   public static boolean experiment(Geometry.Key key) {
      return key.shape() < 200 && "exp".equals(key.extra());
   }

   private static Mesh build(Geometry.Key key) {
      Mesh mesh = shape(key);
      if (experiment(key)) {
         QuadOrder.joinLoose(mesh.faces);
      }
      mesh.tile();
      mesh.finish();
      return mesh;
   }

   private static Mesh shape(Geometry.Key var0) {
      Mesh var1 = new Mesh();
      T3 var2 = T3.of(var0.side(), var0.turn(), (double)var0.offX() / 16.0);

      try {
         if (var0.shape() == 200) {
            int[] var5 = CarpGen.parse(var0.extra());
            CarpGen.slope(var5.length > 0 ? var5[0] : 0, var1);
            return var1;
         }

         if (var0.shape() == 201) {
            int[] var3 = CarpGen.parse(var0.extra());
            CarpGen.collapsible(var3.length > 0 ? var3[0] : 0, var1);
            return var1;
         }

         if (var0.shape() == 202) {
            CarpGen.boxes(CarpGen.parse(var0.extra()), var1);
            return var1;
         }

         switch (ShapeTable.kind(var0.shape())) {
            case 1:
               RoofGen.generate(var0.shape(), var2, unpackCats(var0.ncat()), var1);
               break;
            case 2:
               ObjModel.get(ShapeTable.MODEL[var0.shape()]).render(var2, var1);
               break;
            default:
               // a number that stands for no shape: a whole block
               CarpGen.boxes(new int[]{0, 0, 0, 16, 16, 16, 0}, var1);
         }
      } catch (RuntimeException var4) {
         var1.faces.clear();
         if (FAILED.size() > 1000) {
            FAILED.clear();
         }
         FAILED.put(var0, var4);
      }

      return var1;
   }

   public static double[][] boxes(int var0, int var1, int var2, int var3) {
      return boxes(var0, var1, var2, var3, "");
   }

   public static double[][] boxes(int var0, int var1, int var2, int var3, String var4) {
      return BOXES.computeIfAbsent(new Geometry.Key(var0, var1, var2, var3, 0, var4 == null ? "" : var4), var4x -> {
         if (var0 >= 200 && var0 <= 202) {
            return CarpGen.collision(var0, var4x.extra()).toArray(new double[0][]);
         } else {
            // the outline and collision follow the drawn mesh in cells of 1/16 block
            Voxels.Result cells = cells(var0, var1, var2, var3, var4x.extra());
            if (cells != null) {
               return Voxels.boxes(cells);
            }

            T3 var5 = T3.of(var1, var2, (double)var3 / 16.0);
            ArrayList<double[]> var6 = new ArrayList<>();
            int var7 = var0 >= 0 && var0 < 117 ? ShapeTable.OCC[var0] : 255;
            int var8 = ShapeTable.kind(var0);
            if (var8 == 1) {
               double[][] fine = slopeBoxes(var0, var5);
               if (fine != null) {
                  return fine;
               }
            }

            if (var8 == 2 && var7 == 0) {
               for (double[] var27 : ObjModel.get(ShapeTable.MODEL[var0]).boxesOrBounds()) {
                  var6.add(box(var5, var27[0], var27[1], var27[2], var27[3], var27[4], var27[5]));
               }
            } else {
               int var9 = var7 & 0xFF;
               switch (var7 & 0xFF00) {
                  case 0:
                     for (int var14 = 0; var14 < 8; var14++) {
                        if ((var7 & 1 << var14) != 0) {
                           double var15 = (var14 & 1) != 0 ? 0.5 : -0.5;
                           double var17 = (var14 & 4) != 0 ? 0.5 : -0.5;
                           double var19 = (var14 & 2) != 0 ? 0.5 : -0.5;
                           var6.add(box(var5, 0.0, 0.0, 0.0, var15, var17, var19));
                        }
                     }
                     break;
                  case 256:
                     double var24 = (double)var9 / 16.0;
                     var6.add(box(var5, -var24, -0.5, -var24, var24, 0.5, var24));
                     break;
                  case 512:
                     double var23 = (double)var9 / 32.0;
                     var6.add(box(var5, -0.5, -0.5, -var23, 0.5, 0.5, var23));
                     break;
                  case 768:
                     double var22 = (double)((var9 & 15) + 1) / 16.0;
                     double var26 = (double)((var9 >> 4) + 1) / 16.0;
                     var6.add(box(var5, -0.5, -0.5, 0.5 - var22, -0.5 + var22, -0.5 + var26, 0.5));
                     break;
                  case 1024:
                  case 1280:
                     double var10 = (double)((var9 & 15) + 1) / 16.0;
                     double var12 = (double)((var9 >> 4) + 1) / 16.0;
                     var6.add(box(var5, -0.5, -0.5, 0.5 - var10, 0.5, -0.5 + var12, 0.5));
                     if ((var7 & 256) != 0) {
                        var6.add(box(var5, -0.5, -0.5, -0.5, -0.5 + var10, -0.5 + var12, 0.5));
                     }
                     break;
                  default:
                     var6.add(box(var5, -0.5, -0.5, -0.5, 0.5, 0.5, 0.5));
               }
            }

            if (var6.isEmpty()) {
               var6.add(new double[]{0.0, 0.0, 0.0, 1.0, 1.0, 1.0});
            }

            return var6.toArray(new double[0][]);
         }
      });
   }

   private static final Recent<Geometry.Key, java.util.Optional<Voxels.Result>> CELLS = new Recent<>(10000);

   /** the 1/16 cells a shape fills, a sawbench shape's read from its drawn mesh; null when there is no usable mesh (use the coarse boxes) */
   public static Voxels.Result cells(int shape, int side, int turn, int offX, String extra) {
      if (shape == 202) {
         return Voxels.of(CarpGen.parse(extra));
      }
      if (shape < 0 || shape >= 200) {
         return null;
      }
      return CELLS.computeIfAbsent(new Geometry.Key(shape, side, turn, offX, 0, extra == null ? "" : extra), k -> {
         try {
            Voxels.Result r = Voxels.of(mesh(k));
            return r.count > 0 ? java.util.Optional.of(r) : java.util.Optional.<Voxels.Result>empty();
         } catch (RuntimeException e) {
            return java.util.Optional.<Voxels.Result>empty();
         }
      }).orElse(null);
   }

   /** how many steps a block of slope is cut into for collision: 16 = steps of 1/16, which walk and run smoothly */
   public static final int STEPS = 16;

   /**
    * Collision for the generated roof and slope shapes: follows the real surface in steps of 1/16 instead of
    * half-block cubes, so running up a slope is smooth instead of climbing stairs. The surface is read from the
    * shape's own mesh in its unrotated position (solid from the floor up to the surface), then turned like the shape.
    */
   private static double[][] slopeBoxes(int shape, T3 t) {
      try {
         Mesh mesh = mesh(new Geometry.Key(shape, 0, 0, 0, 0, ""));
         int n = STEPS;
         int[][] h = new int[n][n];
         boolean any = false;

         for (Mesh.Face f : mesh.faces) {
            int c = f.pos.length / 3;
            if (c < 3) continue;
            double ax = f.pos[3] - f.pos[0], ay = f.pos[4] - f.pos[1], az = f.pos[5] - f.pos[2];
            double ny = 0.0, nx = 0.0, nz = 0.0;
            for (int k = 2; k < c; k++) {
               double bx = f.pos[k * 3] - f.pos[0], by = f.pos[k * 3 + 1] - f.pos[1], bz = f.pos[k * 3 + 2] - f.pos[2];
               nx = ay * bz - az * by;
               ny = az * bx - ax * bz;
               nz = ax * by - ay * bx;
               if (Math.abs(nx) + Math.abs(ny) + Math.abs(nz) > 1.0E-9) break;
            }
            if (Math.abs(ny) < 1.0E-9) continue;   // a vertical face has no height of its own

            for (int i = 0; i < n; i++) {
               double x = ((double)i + 0.5) / (double)n;
               for (int j = 0; j < n; j++) {
                  double z = ((double)j + 0.5) / (double)n;
                  boolean pos = false, neg = false;
                  for (int k = 0; k < c; k++) {
                     int m = (k + 1) % c;
                     double cr = (f.pos[m * 3] - f.pos[k * 3]) * (z - f.pos[k * 3 + 2]) - (f.pos[m * 3 + 2] - f.pos[k * 3 + 2]) * (x - f.pos[k * 3]);
                     if (cr > 1.0E-9) pos = true;
                     if (cr < -1.0E-9) neg = true;
                  }
                  if (pos && neg) continue;
                  double y = f.pos[1] - (nx * (x - f.pos[0]) + nz * (z - f.pos[2])) / ny;
                  int q = (int)Math.max(0L, Math.min((long)n, Math.round(y * (double)n + 0.5 - 1.0E-6)));
                  if (q > h[i][j]) {
                     h[i][j] = q;
                     any = true;
                  }
               }
            }
         }

         if (!any) {
            return null;
         }

         ArrayList<double[]> out = new ArrayList<>();
         boolean[][] used = new boolean[n][n];
         for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
               if (used[i][j] || h[i][j] == 0) continue;
               int q = h[i][j];
               int j2 = j;
               while (j2 + 1 < n && !used[i][j2 + 1] && h[i][j2 + 1] == q) j2++;
               int i2 = i;
               grow:
               while (i2 + 1 < n) {
                  for (int jj = j; jj <= j2; jj++) {
                     if (used[i2 + 1][jj] || h[i2 + 1][jj] != q) break grow;
                  }
                  i2++;
               }
               for (int ii = i; ii <= i2; ii++) {
                  for (int jj = j; jj <= j2; jj++) used[ii][jj] = true;
               }
               out.add(box(t, (double)i / n - 0.5, -0.5, (double)j / n - 0.5, (double)(i2 + 1) / n - 0.5, (double)q / n - 0.5, (double)(j2 + 1) / n - 0.5));
            }
         }

         return out.isEmpty() ? null : out.toArray(new double[0][]);
      } catch (RuntimeException e) {
         return null;
      }
   }

   private static double[] box(T3 var0, double var1, double var3, double var5, double var7, double var9, double var11) {
      V3 var13 = var0.p(var1, var3, var5);
      V3 var14 = var0.p(var7, var9, var11);
      return new double[]{
         c(Math.min(var13.x, var14.x)),
         c(Math.min(var13.y, var14.y)),
         c(Math.min(var13.z, var14.z)),
         c(Math.max(var13.x, var14.x)),
         c(Math.max(var13.y, var14.y)),
         c(Math.max(var13.z, var14.z))
      };
   }

   private static double c(double var0) {
      return Math.max(0.0, Math.min(1.0, Math.rint(var0 * 1000000.0) / 1000000.0));
   }

   public static record Key(int shape, int side, int turn, int offX, int ncat, String extra) {
      public Key(int var1, int var2, int var3, int var4, int var5) {
         this(var1, var2, var3, var4, var5, "");
      }
   }
}
