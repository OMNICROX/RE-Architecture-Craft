package gtnharch.geom;

import java.util.ArrayList;
import java.util.List;

public final class CarpGen {
   public static final int SLOPE = 200;
   public static final int COLLAPSIBLE = 201;
   public static final int BOXES = 202;
   private static final int[][] DIR = new int[][]{{1, -1}, {1, 1}, {2, -1}, {2, 1}, {0, -1}, {0, 1}};
   private static final int D = 0;
   private static final int U = 1;
   private static final int N = 2;
   private static final int S = 3;
   private static final int W = 4;
   private static final int E = 5;

   static double[] tplane(int[] var0, double var1) {
      double[] var3 = new double[4];
      double var4 = var1;

      for (int var9 : var0) {
         int var10 = DIR[var9][0];
         int var11 = DIR[var9][1];
         var3[var10] += (double)var11;
         if (var11 < 0) {
            var4--;
         }
      }

      var3[3] = var4;
      return var3;
   }

   static double[] neg(double[] var0) {
      return new double[]{-var0[0], -var0[1], -var0[2], -var0[3]};
   }

   public static List<double[][]> slopePieces(int var0) {
      ArrayList var1 = new ArrayList();
      int[][] var2 = new int[][]{{3, 5}, {2, 4}, {2, 5}, {3, 4}};
      int[] var3 = new int[]{3, 2, 2, 3};
      int[] var4 = new int[]{5, 4, 5, 4};
      if (var0 >= 0 && var0 <= 3) {
         var1.add(new double[][]{tplane(var2[var0], 1.0)});
         return var1;
      } else if (var0 >= 4 && var0 <= 11) {
         int var14 = var0 < 8 ? 0 : 1;
         int var16 = new int[]{2, 3, 4, 5}[var0 - 4 & 3];
         var1.add(new double[][]{tplane(new int[]{var14, var16}, 1.0)});
         return var1;
      } else if (var0 >= 12 && var0 <= 43) {
         int var13 = (var0 - 12) / 8;
         int var15 = (var0 - 12) % 8;
         int var17 = var15 < 4 ? 0 : 1;
         int var18 = var15 & 3;
         int var19 = var3[var18];
         int var20 = var4[var18];
         double[] var11 = tplane(new int[]{var17, var19}, 1.0);
         double[] var12 = tplane(new int[]{var17, var20}, 1.0);
         switch (var13) {
            case 0:
               var1.add(new double[][]{var11});
               var1.add(new double[][]{var12, neg(var11)});
               break;
            case 1:
               var1.add(new double[][]{var11, var12});
               break;
            case 2:
               var1.add(new double[][]{tplane(new int[]{var17, var19, var20}, 2.0)});
               break;
            default:
               var1.add(new double[][]{tplane(new int[]{var17, var19, var20}, 1.0)});
         }

         return var1;
      } else if (var0 != 44 && var0 != 45) {
         return null;
      } else {
         int var5 = var0 == 44 ? 0 : 1;
         ArrayList var6 = new ArrayList();

         for (int var10 : new int[]{2, 3, 4, 5}) {
            var6.add(tplane(new int[]{var5, var10}, 1.0));
         }

         var1.add(var6.toArray(new double[0][]));
         return var1;
      }
   }

   public static void convex(double[][] var0, int var1, Mesh var2) {
      List var3 = cube();

      for (double[] var7 : var0) {
         var3 = clip(var3, var7);
      }

      emit(var3, var1, var2);
   }

   static List<List<V3>> cube() {
      double[][][] var0 = new double[][][]{
         {{0.0, 0.0, 0.0}, {1.0, 0.0, 0.0}, {1.0, 0.0, 1.0}, {0.0, 0.0, 1.0}},
         {{0.0, 1.0, 0.0}, {0.0, 1.0, 1.0}, {1.0, 1.0, 1.0}, {1.0, 1.0, 0.0}},
         {{0.0, 0.0, 0.0}, {0.0, 1.0, 0.0}, {1.0, 1.0, 0.0}, {1.0, 0.0, 0.0}},
         {{0.0, 0.0, 1.0}, {1.0, 0.0, 1.0}, {1.0, 1.0, 1.0}, {0.0, 1.0, 1.0}},
         {{0.0, 0.0, 0.0}, {0.0, 0.0, 1.0}, {0.0, 1.0, 1.0}, {0.0, 1.0, 0.0}},
         {{1.0, 0.0, 0.0}, {1.0, 1.0, 0.0}, {1.0, 1.0, 1.0}, {1.0, 0.0, 1.0}}
      };
      ArrayList var1 = new ArrayList();

      for (double[][] var5 : var0) {
         ArrayList var6 = new ArrayList();

         for (double[] var10 : var5) {
            var6.add(new V3(var10[0], var10[1], var10[2]));
         }

         var1.add(var6);
      }

      return var1;
   }

   static double ev(double[] var0, V3 var1) {
      return var0[0] * var1.x + var0[1] * var1.y + var0[2] * var1.z - var0[3];
   }

   static List<List<V3>> clip(List<List<V3>> var0, double[] var1) {
      ArrayList var2 = new ArrayList();
      ArrayList var3 = new ArrayList();

      for (List var5 : var0) {
         ArrayList var6 = new ArrayList();
         int var7 = var5.size();

         for (int var8 = 0; var8 < var7; var8++) {
            V3 var9 = (V3)var5.get(var8);
            V3 var10 = (V3)var5.get((var8 + 1) % var7);
            double var11 = ev(var1, var9);
            double var13 = ev(var1, var10);
            if (var11 <= 1.0E-9) {
               var6.add(var9);
               if (Math.abs(var11) <= 1.0E-9) {
                  var3.add(var9);
               }
            }

            if (var11 < -1.0E-9 && var13 > 1.0E-9 || var11 > 1.0E-9 && var13 < -1.0E-9) {
               double var15 = var11 / (var11 - var13);
               V3 var17 = new V3(var9.x + (var10.x - var9.x) * var15, var9.y + (var10.y - var9.y) * var15, var9.z + (var10.z - var9.z) * var15);
               var6.add(var17);
               var3.add(var17);
            }
         }

         if (var6.size() >= 3) {
            var2.add(var6);
         }
      }

      for (List var20 : (Iterable<List>) (Iterable) var2) {
         boolean var23 = true;

         for (V3 var31 : (Iterable<V3>) (Iterable) var20) {
            if (Math.abs(ev(var1, var31)) > 1.0E-9) {
               var23 = false;
               break;
            }
         }

         if (var23) {
            return var2;
         }
      }

      ArrayList<V3> var19 = new ArrayList<>();

      for (V3 var24 : (Iterable<V3>) (Iterable) var3) {
         boolean var28 = false;

         for (V3 var35 : (Iterable<V3>) (Iterable) var19) {
            if (var35.sub(var24).len() < 1.0E-7) {
               var28 = true;
               break;
            }
         }

         if (!var28) {
            var19.add(var24);
         }
      }

      if (var19.size() >= 3) {
         V3 var22 = new V3(var1[0], var1[1], var1[2]).unit();
         V3 var25 = V3.ZERO;

         for (V3 var33 : (Iterable<V3>) (Iterable) var19) {
            var25 = var25.add(var33);
         }

         var25 = var25.mul(1.0 / (double)var19.size());
         V3 var30 = Math.abs(var22.x) < 0.9 ? new V3(1.0, 0.0, 0.0) : new V3(0.0, 1.0, 0.0);
         V3 var34 = var30.cross(var22).unit();
         V3 var36 = var22.cross(var34);
         final V3 c25 = var25;
         var19.sort(
            (var3x, var4) -> Double.compare(
                  Math.atan2(
                     var3x.sub(c25).x * var36.x + var3x.sub(c25).y * var36.y + var3x.sub(c25).z * var36.z,
                     var3x.sub(c25).x * var34.x + var3x.sub(c25).y * var34.y + var3x.sub(c25).z * var34.z
                  ),
                  Math.atan2(
                     var4.sub(c25).x * var36.x + var4.sub(c25).y * var36.y + var4.sub(c25).z * var36.z,
                     var4.sub(c25).x * var34.x + var4.sub(c25).y * var34.y + var4.sub(c25).z * var34.z
                  )
               )
         );
         double var37 = 0.0;

         for (int var38 = 1; var38 + 1 < var19.size(); var38++) {
            var37 += ((V3)var19.get(var38)).sub((V3)var19.get(0)).cross(((V3)var19.get(var38 + 1)).sub((V3)var19.get(0))).len();
         }

         if (var37 > 1.0E-9) {
            var2.add(var19);
         }
      }

      return var2;
   }

   static void emit(List<List<V3>> var0, int var1, Mesh var2) {
      for (List var4 : var0) {
         V3 var5 = null;

         for (int var6 = 1; var6 + 1 < var4.size() && var5 == null; var6++) {
            V3 var7 = ((V3)var4.get(var6)).sub((V3)var4.get(0)).cross(((V3)var4.get(var6 + 1)).sub((V3)var4.get(0)));
            if (var7.len() > 1.0E-9) {
               var5 = var7.unit();
            }
         }

         if (var5 != null) {
            var2.texture(var1);
            var2.normal(var5);
            var2.begin(var4.size());

            for (V3 var9 : (Iterable<V3>) (Iterable) var4) {
               var2.vertex(var9, 0.0, 0.0);
            }

            var2.end();
         }
      }
   }

   public static void slope(int var0, Mesh var1) {
      List var2 = slopePieces(var0);
      if (var2 == null) {
         convex(new double[0][], 1, var1);
      } else {
         for (double[][] var4 : (Iterable<double[][]>) (Iterable) var2) {
            convex(var4, 1, var1);
         }
      }
   }

   /** the cells (16 x 16 x 16, by their centres) a slope fills */
   static java.util.BitSet filled(int code) {
      java.util.BitSet out = new java.util.BitSet();
      List<double[][]> pieces = slopePieces(code);
      for (int i = 0; i < 4096; i++) {
         V3 p = new V3((i / 256 + 0.5) / 16.0, (i / 16 % 16 + 0.5) / 16.0, (i % 16 + 0.5) / 16.0);
         boolean in = pieces == null;
         for (int n = 0; !in && n < pieces.size(); n++) {
            in = true;
            for (double[] plane : pieces.get(n)) {
               in &= ev(plane, p) <= 1.0E-9;
            }
         }
         out.set(i, in);
      }
      return out;
   }

   public static void collapsible(int var0, Mesh var1) {
      double var2 = depth(var0, 18);
      double var4 = depth(var0, 13);
      double var6 = depth(var0, 8);
      double var8 = depth(var0, 3);
      boolean var10 = var2 == 0.0 && var4 == 0.0 && var6 == 0.0 && var8 == 0.0;
      double var11 = var10 ? 9.765625E-4 : 0.0;
      var2 += var11;
      var4 += var11;
      var6 += var11;
      var8 += var11;
      double var13 = Math.abs(var2 - var8) < Math.abs(var6 - var4) ? (var6 + var4) / 2.0 : (var2 + var8) / 2.0;
      boolean var15 = (var0 & 7) == 1;
      V3 var16 = new V3(0.0, var2, 0.0);
      V3 var17 = new V3(0.0, var4, 1.0);
      V3 var18 = new V3(1.0, var6, 0.0);
      V3 var19 = new V3(1.0, var8, 1.0);
      V3 var20 = new V3(0.5, var13, 0.5);
      ArrayList var21 = new ArrayList();
      var21.add(List.of(var20, var16, var17));
      var21.add(List.of(var20, var17, var19));
      var21.add(List.of(var20, var19, var18));
      var21.add(List.of(var20, var18, var16));
      var21.add(List.of(new V3(0.0, 0.0, 0.0), new V3(1.0, 0.0, 0.0), new V3(1.0, 0.0, 1.0), new V3(0.0, 0.0, 1.0)));
      var21.add(List.of(new V3(0.0, 0.0, 0.0), new V3(0.0, 0.0, 1.0), var17, var16));
      var21.add(List.of(new V3(1.0, 0.0, 0.0), var18, var19, new V3(1.0, 0.0, 1.0)));
      var21.add(List.of(new V3(0.0, 0.0, 0.0), var16, var18, new V3(1.0, 0.0, 0.0)));
      var21.add(List.of(new V3(0.0, 0.0, 1.0), new V3(1.0, 0.0, 1.0), var19, var17));
      if (!var15) {
         ArrayList var22 = new ArrayList();

         for (List var24 : (Iterable<List>) (Iterable) var21) {
            ArrayList var25 = new ArrayList();

            for (int var26 = var24.size() - 1; var26 >= 0; var26--) {
               V3 var27 = (V3)var24.get(var26);
               var25.add(new V3(var27.x, 1.0 - var27.y, var27.z));
            }

            var22.add(var25);
         }

         var21 = var22;
      }

      emit(var21, 1, var1);
   }

   static double depth(int var0, int var1) {
      return (double)Math.min(var0 >> var1 & 31, 16) / 16.0;
   }

   public static void boxes(int[] var0, Mesh var1) {
      for (int var2 = 0; var2 + 6 < var0.length; var2 += 7) {
         if (sharesRoom(var0, var2)) {
            cutBox(var0, var2, var1);
            continue;
         }
         double[][] var3 = planes(var0, var2);
         int var4 = var1.faces.size();
         convex(var3, var0[var2 + 6] == 1 ? 3 : 1, var1);

         for (int var5 = var1.faces.size() - 1; var5 >= var4; var5--) {
            if (hiddenByNeighbour(var1.faces.get(var5), var0, var2)) {
               var1.faces.remove(var5);
            }
         }
      }
   }

   private static boolean sharesRoom(int[] all, int i) {
      for (int o = 0; o + 6 < all.length; o += 7) {
         if (o != i && all[o] < all[i + 3] && all[o + 3] > all[i] && all[o + 1] < all[i + 4] && all[o + 4] > all[i + 1]
            && all[o + 2] < all[i + 5] && all[o + 5] > all[i + 2]) {
            return true;
         }
      }
      return false;
   }

   /** where two boxes share room the bigger one shows, of two equal ones the first */
   private static boolean goesFirst(int[] all, int a, int b) {
      int va = (all[a + 3] - all[a]) * (all[a + 4] - all[a + 1]) * (all[a + 5] - all[a + 2]);
      int vb = (all[b + 3] - all[b]) * (all[b + 4] - all[b + 1]) * (all[b + 5] - all[b + 2]);
      return va != vb ? va > vb : a < b;
   }

   /**
    * A box that shares room with others. No piece placed by hand does, but converted worlds and commands have them. Two sides in
    * the very same place would flicker (z-fighting), so each side only keeps the parts that are neither inside another box nor
    * in the same place as the side of one that {@link #goesFirst}.
    */
   private static void cutBox(int[] all, int i, Mesh mesh) {
      for (int axis = 0; axis < 3; axis++) {
         int u = (axis + 1) % 3, v = (axis + 2) % 3;
         for (int end = 0; end < 2; end++) {
            int at = all[i + axis + 3 * end];
            List<int[]> left = new ArrayList<>();
            left.add(new int[]{all[i + u], all[i + v], all[i + u + 3], all[i + v + 3]});
            for (int o = 0; o + 6 < all.length && !left.isEmpty(); o += 7) {
               if (o == i) {
                  continue;
               }
               int low = all[o + axis], high = all[o + axis + 3];
               boolean inside = low < at && at < high;
               boolean same = at == (end == 1 ? high : low) && goesFirst(all, o, i);
               boolean behind = at == (end == 1 ? low : high) && all[o + 6] == all[i + 6];
               if (inside || same || behind) {
                  left = without(left, all[o + u], all[o + v], all[o + u + 3], all[o + v + 3]);
               }
            }
            for (int[] r : left) {
               int[] b = new int[]{all[i], all[i + 1], all[i + 2], all[i + 3], all[i + 4], all[i + 5]};
               b[u] = r[0];
               b[v] = r[1];
               b[u + 3] = r[2];
               b[v + 3] = r[3];
               int from = mesh.faces.size();
               convex(planes(b, 0), all[i + 6] == 1 ? 3 : 1, mesh);
               for (int f = mesh.faces.size() - 1; f >= from; f--) {
                  V3 n = mesh.faces.get(f).normal;
                  double out = axis == 0 ? n.x : axis == 1 ? n.y : n.z;
                  if (end == 1 ? out < 0.5 : out > -0.5) {
                     mesh.faces.remove(f);
                  }
               }
            }
         }
      }
   }

   private static List<int[]> without(List<int[]> rects, int u0, int v0, int u1, int v1) {
      List<int[]> out = new ArrayList<>();
      for (int[] r : rects) {
         if (r[0] >= u1 || r[2] <= u0 || r[1] >= v1 || r[3] <= v0) {
            out.add(r);
            continue;
         }
         int lo = Math.max(r[0], u0), hi = Math.min(r[2], u1);
         if (r[0] < lo) {
            out.add(new int[]{r[0], r[1], lo, r[3]});
         }
         if (hi < r[2]) {
            out.add(new int[]{hi, r[1], r[2], r[3]});
         }
         if (r[1] < v0) {
            out.add(new int[]{lo, r[1], hi, v0});
         }
         if (v1 < r[3]) {
            out.add(new int[]{lo, v1, hi, r[3]});
         }
      }
      return out;
   }

   /** the six planes of the box that starts at var2 */
   private static double[][] planes(int[] var0, int var2) {
      return new double[][]{
         {1.0, 0.0, 0.0, (double)var0[var2 + 3] / 16.0},
         {-1.0, 0.0, 0.0, (double)(-var0[var2]) / 16.0},
         {0.0, 1.0, 0.0, (double)var0[var2 + 4] / 16.0},
         {0.0, -1.0, 0.0, (double)(-var0[var2 + 1]) / 16.0},
         {0.0, 0.0, 1.0, (double)var0[var2 + 5] / 16.0},
         {0.0, 0.0, -1.0, (double)(-var0[var2 + 2]) / 16.0}
      };
   }

   static boolean hiddenByNeighbour(Mesh.Face var0, int[] var1, int var2) {
      int var3 = var0.count();

      for (int var4 = 0; var4 < 3; var4++) {
         double var5 = var0.pos[var4];
         boolean var7 = true;

         for (int var8 = 1; var8 < var3; var8++) {
            if (Math.abs(var0.pos[var8 * 3 + var4] - var5) > 1.0E-9) {
               var7 = false;
               break;
            }
         }

         if (var7) {
            double var26 = var4 == 0 ? var0.normal.x : (var4 == 1 ? var0.normal.y : var0.normal.z);
            if (Math.abs(var26) < 0.5) {
               return false;
            }

            int var10 = var4 == 0 ? 1 : 0;
            int var11 = var4 == 2 ? 1 : 2;
            double var12 = 1.0;
            double var14 = 0.0;
            double var16 = 1.0;
            double var18 = 0.0;

            for (int var20 = 0; var20 < var3; var20++) {
               var12 = Math.min(var12, var0.pos[var20 * 3 + var10]);
               var14 = Math.max(var14, var0.pos[var20 * 3 + var10]);
               var16 = Math.min(var16, var0.pos[var20 * 3 + var11]);
               var18 = Math.max(var18, var0.pos[var20 * 3 + var11]);
            }

            for (int var27 = 0; var27 + 6 < var1.length; var27 += 7) {
               if (var27 != var2 && var1[var27 + 6] == var1[var2 + 6]) {
                  double var21 = (double)var1[var27 + var4] / 16.0;
                  double var23 = (double)var1[var27 + var4 + 3] / 16.0;
                  boolean var25 = var26 > 0.0 ? Math.abs(var21 - var5) < 1.0E-9 : Math.abs(var23 - var5) < 1.0E-9;
                  if (var25
                     && (double)var1[var27 + var10] / 16.0 <= var12 + 1.0E-9
                     && (double)var1[var27 + var10 + 3] / 16.0 >= var14 - 1.0E-9
                     && (double)var1[var27 + var11] / 16.0 <= var16 + 1.0E-9
                     && (double)var1[var27 + var11 + 3] / 16.0 >= var18 - 1.0E-9) {
                     return true;
                  }
               }
            }

            return false;
         }
      }

      return false;
   }

   public static List<double[]> collision(int var0, String var1) {
      ArrayList var2 = new ArrayList();
      int[] var3 = parse(var1);
      if (var0 == 202) {
         for (int var4 = 0; var4 + 6 < var3.length; var4 += 7) {
            var2.add(
               new double[]{
                  (double)var3[var4] / 16.0,
                  (double)var3[var4 + 1] / 16.0,
                  (double)var3[var4 + 2] / 16.0,
                  (double)var3[var4 + 3] / 16.0,
                  (double)var3[var4 + 4] / 16.0,
                  (double)var3[var4 + 5] / 16.0
               }
            );
         }
      } else if (var0 == 201) {
         int var17 = var3.length > 0 ? var3[0] : 0;
         boolean var5 = (var17 & 7) == 1;
         double[] var6 = new double[]{depth(var17, 18), depth(var17, 13), depth(var17, 8), depth(var17, 3)};
         double var7 = 0.0;

         for (double var12 : var6) {
            var7 = Math.max(var7, var12);
         }

         double[][] var22 = new double[][]{{0.0, 0.0, 0.5, 0.5}, {0.0, 0.5, 0.5, 1.0}, {0.5, 0.0, 1.0, 0.5}, {0.5, 0.5, 1.0, 1.0}};

         for (int var24 = 0; var24 < 4; var24++) {
            double var26 = var6[var24];
            if (var5 && var7 - var26 > 0.5) {
               var26 = var7 - 0.5;
            }

            if (var26 <= 0.0) {
               var26 = 0.0625;
            }

            var2.add(
               var5
                  ? new double[]{var22[var24][0], 0.0, var22[var24][1], var22[var24][2], var26, var22[var24][3]}
                  : new double[]{var22[var24][0], 1.0 - var26, var22[var24][1], var22[var24][2], 1.0, var22[var24][3]}
            );
         }
      } else {
         List var18 = slopePieces(var3.length > 0 ? var3[0] : 0);
         if (var18 == null) {
            var2.add(new double[]{0.0, 0.0, 0.0, 1.0, 1.0, 1.0});
            return var2;
         }

         // steps of 1/16 (was 1/4): a slope then walks smoothly. Boxes are merged along z and y runs per column.
         int n = Geometry.STEPS;
         boolean[][][] in = new boolean[n][n][n];
         for (int a = 0; a < n; a++) {
            for (int b = 0; b < n; b++) {
               for (int c = 0; c < n; c++) {
                  V3 p = new V3(((double)a + 0.5) / n, ((double)b + 0.5) / n, ((double)c + 0.5) / n);
                  for (double[][] piece : (Iterable<double[][]>) (Iterable) var18) {
                     boolean inside = true;
                     for (double[] plane : piece) {
                        if (ev(plane, p) > 1.0E-9) {
                           inside = false;
                           break;
                        }
                     }
                     if (inside) {
                        in[a][b][c] = true;
                        break;
                     }
                  }
               }
            }
         }

         boolean[][][] used = new boolean[n][n][n];
         for (int a = 0; a < n; a++) {
            for (int c = 0; c < n; c++) {
               for (int b = 0; b < n; b++) {
                  if (!in[a][b][c] || used[a][b][c]) continue;
                  int b2 = b;
                  while (b2 + 1 < n && in[a][b2 + 1][c] && !used[a][b2 + 1][c]) b2++;
                  int c2 = c;
                  growZ:
                  while (c2 + 1 < n) {
                     for (int bb = b; bb <= b2; bb++) {
                        if (!in[a][bb][c2 + 1] || used[a][bb][c2 + 1]) break growZ;
                     }
                     if ((b > 0 && in[a][b - 1][c2 + 1] && !used[a][b - 1][c2 + 1]) || (b2 + 1 < n && in[a][b2 + 1][c2 + 1] && !used[a][b2 + 1][c2 + 1])) break;
                     c2++;
                  }
                  int a2 = a;
                  growX:
                  while (a2 + 1 < n) {
                     for (int bb = b; bb <= b2; bb++) {
                        for (int cc = c; cc <= c2; cc++) {
                           if (!in[a2 + 1][bb][cc] || used[a2 + 1][bb][cc]) break growX;
                        }
                     }
                     a2++;
                  }
                  for (int aa = a; aa <= a2; aa++) {
                     for (int bb = b; bb <= b2; bb++) {
                        for (int cc = c; cc <= c2; cc++) used[aa][bb][cc] = true;
                     }
                  }
                  var2.add(new double[]{(double)a / n, (double)b / n, (double)c / n, (double)(a2 + 1) / n, (double)(b2 + 1) / n, (double)(c2 + 1) / n});
               }
            }
         }
      }

      if (var2.isEmpty()) {
         var2.add(new double[]{0.0, 0.0, 0.0, 1.0, 0.0625, 1.0});
      }

      return var2;
   }

   private static final int MOST_BOXES = 4096;

   /** the boxes of a detail block as they can be: inside of the block, with their corners the right way round; a whole block when none is left */
   public static String tidy(int[] boxes) {
      StringBuilder out = new StringBuilder();
      // more cannot lie side by side in a block; data from outside could ask for any number of them
      java.util.Set<String> seen = new java.util.HashSet<>();
      for (int i = 0; i + 6 < boxes.length && seen.size() < MOST_BOXES; i += 7) {
         int[] b = new int[6];
         for (int k = 0; k < 6; k++) {
            b[k] = Math.max(0, Math.min(16, boxes[i + k]));
         }
         if (b[0] < b[3] && b[1] < b[4] && b[2] < b[5] && seen.add(java.util.Arrays.toString(b))) {
            out.append(out.length() == 0 ? "" : ",");
            for (int n : b) {
               out.append(n).append(',');
            }
            out.append(boxes[i + 6] == 1 ? 1 : 0);
         }
      }
      return out.length() == 0 ? "0,0,0,16,16,16,0" : out.toString();
   }

   public static int[] parse(String var0) {
      if (var0 != null && !var0.isEmpty()) {
         String[] var1 = var0.split(",");
         int[] var2 = new int[var1.length];

         for (int var3 = 0; var3 < var1.length; var3++) {
            try {
               var2[var3] = Integer.parseInt(var1[var3].trim());
            } catch (NumberFormatException var5) {
               var2[var3] = 0;
            }
         }

         return var2;
      } else {
         return new int[0];
      }
   }
}
