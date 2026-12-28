package gtnharch.geom;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Gives a shape's flat faces the form the game's smooth lighting expects. It works out one brightness per corner of a
 * face and hands them out by vertex number, so a face has to be one quad that starts at the same corner as a vanilla
 * block face. The model shapes come as loose triangles in any order: drawn like that, a square face is lit as two
 * halves with a crease across it.
 */
public final class QuadOrder {
   /**
    * The corners of a block face in vanilla's vertex order (its FaceInfo table), by direction (down, up, north, south,
    * west, east); each is x, y, z with 0 = low side, 1 = high side.
    */
   public static final int[][][] CORNERS = new int[][][]{
      {{0, 0, 1}, {0, 0, 0}, {1, 0, 0}, {1, 0, 1}},
      {{0, 1, 0}, {0, 1, 1}, {1, 1, 1}, {1, 1, 0}},
      {{1, 1, 0}, {1, 0, 0}, {0, 0, 0}, {0, 1, 0}},
      {{0, 1, 1}, {0, 0, 1}, {1, 0, 1}, {1, 1, 1}},
      {{0, 1, 0}, {0, 0, 0}, {0, 0, 1}, {0, 1, 1}},
      {{1, 1, 1}, {1, 0, 1}, {1, 0, 0}, {1, 1, 0}}
   };
   private static final double EPS = 1.0E-5;

   private QuadOrder() {
   }

   /**
    * Puts the vertices of a quad, or of a triangle given as {a, b, c, c}, in vanilla's order for a face that looks in
    * this direction. The winding stays as it is. A triangle leaves one corner free; the vertex drawn for that corner is
    * doubled from the one above, below or beside it that shares its height, so that its light is the closest match.
    */
   public static int[] arrange(double[] pos, int[] idx, int facing) {
      double[] lo = {9.0, 9.0, 9.0}, hi = {-9.0, -9.0, -9.0};
      for (int i : idx) {
         for (int a = 0; a < 3; a++) {
            lo[a] = Math.min(lo[a], pos[i * 3 + a]);
            hi[a] = Math.max(hi[a], pos[i * 3 + a]);
         }
      }
      int[] best = idx;
      double bestCost = Double.MAX_VALUE;
      if (idx[2] != idx[3]) {
         for (int r = 0; r < 4; r++) {
            int[] o = {idx[r], idx[(r + 1) % 4], idx[(r + 2) % 4], idx[(r + 3) % 4]};
            double cost = cost(pos, o, facing, lo, hi, -1);
            if (cost < bestCost - EPS) {
               bestCost = cost;
               best = o;
            }
         }
         return best;
      }
      for (int r = 0; r < 3; r++) {
         int a = idx[r], b = idx[(r + 1) % 3], c = idx[(r + 2) % 3];
         // {order, free corner}: the two triangles of a quad are 0 1 2 and 2 3 0, one of them is the visible one
         int[][] tries = {{a, b, c, c, 3}, {a, b, c, a, 3}, {c, a, b, c, 0}, {a, a, b, c, 0}, {a, a, b, c, 1}, {a, b, b, c, 1}, {a, b, b, c, 2}, {a, b, c, c, 2}};
         for (int[] t : tries) {
            int[] o = {t[0], t[1], t[2], t[3]};
            double cost = cost(pos, o, facing, lo, hi, t[4]);
            // the doubled vertex should sit as near as possible to the free corner, at the same height first
            int free = t[4];
            for (int ax = 0; ax < 3; ax++) {
               double d = pos[o[free] * 3 + ax] - (CORNERS[facing][free][ax] == 0 ? lo[ax] : hi[ax]);
               cost += d * d * (ax == 1 ? 2.0E-2 : 1.0E-2);
            }
            if (cost < bestCost - 1.0E-9) {
               bestCost = cost;
               best = o;
            }
         }
      }
      return best;
   }

   private static double cost(double[] pos, int[] order, int facing, double[] lo, double[] hi, int skip) {
      double sum = 0.0;
      for (int s = 0; s < 4; s++) {
         if (s != skip) {
            for (int a = 0; a < 3; a++) {
               double d = pos[order[s] * 3 + a] - (CORNERS[facing][s][a] == 0 ? lo[a] : hi[a]);
               sum += d * d;
            }
         }
      }
      return sum;
   }

   /**
    * The faces smooth lighting works for. It knows the light at the four corners of a rectangle only, so the slices of a
    * half circle came out as a fan of light and dark. A flat side with anything but rectangles and halves of them goes
    * without, as a whole: part of it with and part without would show as well.
    */
   static BitSet smooth(Mesh mesh) {
      int n = mesh.faces.size();
      long[] plane = new long[n];
      Set<Long> uneven = new HashSet<>();
      for (int i = 0; i < n; i++) {
         Mesh.Face f = mesh.faces.get(i);
         plane[i] = -1L;
         if (axisAligned(f)) {
            int facing = f.geo.facing(), axis = facing < 2 ? 1 : facing < 4 ? 2 : 0;
            plane[i] = Math.round((f.pos[axis] + 4.0) * 65536.0) * 8L + facing;
            if (!cornersOnly(f, axis)) {
               uneven.add(plane[i]);
            }
         }
      }
      BitSet out = new BitSet(n);
      for (int i = 0; i < n; i++) {
         out.set(i, plane[i] >= 0L && !uneven.contains(plane[i]));
      }
      return out;
   }

   /** whether a face is flat and looks straight in one of the six directions */
   public static boolean axisAligned(Mesh.Face f) {
      return f.geo != null && Math.max(Math.abs(f.geo.x), Math.max(Math.abs(f.geo.y), Math.abs(f.geo.z))) > 0.999 && flat(f);
   }

   /** whether a face is a rectangle, or half of one cut corner to corner */
   private static boolean cornersOnly(Mesh.Face f, int axis) {
      int u = axis == 0 ? 1 : 0, v = axis == 2 ? 1 : 2, n = f.count();
      double loU = 9.0, hiU = -9.0, loV = 9.0, hiV = -9.0;
      for (int i = 0; i < n; i++) {
         loU = Math.min(loU, f.pos[i * 3 + u]);
         hiU = Math.max(hiU, f.pos[i * 3 + u]);
         loV = Math.min(loV, f.pos[i * 3 + v]);
         hiV = Math.max(hiV, f.pos[i * 3 + v]);
      }
      for (int i = 0; i < n; i++) {
         double a = f.pos[i * 3 + u], b = f.pos[i * 3 + v];
         if (Math.min(a - loU, hiU - a) > 1.0E-4 || Math.min(b - loV, hiV - b) > 1.0E-4) {
            return false;
         }
      }
      return n <= 4;
   }

   /** joins pairs of flat triangles that together are a rectangle with one continuous texture; everything else stays */
   static void joinTriangles(List<Mesh.Face> faces) {
      if (faces.size() < 2) {
         return;
      }
      List<Mesh.Face> out = new ArrayList<>(faces.size());
      boolean[] used = new boolean[faces.size()];
      for (int i = 0; i < faces.size(); i++) {
         if (used[i]) {
            continue;
         }
         Mesh.Face f = faces.get(i);
         if (f.count() == 3 && flat(f)) {
            for (int j = i + 1; j < faces.size(); j++) {
               if (!used[j]) {
                  Mesh.Face joined = join(f, faces.get(j));
                  if (joined != null) {
                     used[j] = true;
                     f = joined;
                     break;
                  }
               }
            }
         }
         out.add(f);
      }
      faces.clear();
      faces.addAll(out);
   }

   /**
    * EXPERIMENT: joins pairs of triangles on slopes and curves that share an edge (same corners, same texture there) and
    * lean nearly the same way into one four-cornered face, as long as it stays convex.
    */
   static void joinLoose(List<Mesh.Face> faces) {
      List<Mesh.Face> out = new ArrayList<>(faces.size());
      boolean[] used = new boolean[faces.size()];
      for (int i = 0; i < faces.size(); i++) {
         if (used[i]) {
            continue;
         }
         Mesh.Face f = faces.get(i);
         if (f.count() == 3 && f.geo != null && !axisAligned(f)) {
            Mesh.Face best = null;
            int bestJ = -1;
            double bestDot = Math.cos(Math.toRadians(20));
            for (int j = i + 1; j < faces.size(); j++) {
               Mesh.Face g = faces.get(j);
               if (used[j] || g.count() != 3 || g.geo == null || g.mat != f.mat || axisAligned(g)) {
                  continue;
               }
               double dot = f.geo.x * g.geo.x + f.geo.y * g.geo.y + f.geo.z * g.geo.z;
               if (dot <= bestDot) {
                  continue;
               }
               Mesh.Face j2 = loosePair(f, g);
               if (j2 != null) {
                  best = j2;
                  bestJ = j;
                  bestDot = dot;
               }
            }
            if (best != null) {
               used[bestJ] = true;
               f = best;
            }
         }
         out.add(f);
      }
      faces.clear();
      faces.addAll(out);
   }

   private static Mesh.Face loosePair(Mesh.Face a, Mesh.Face b) {
      for (int i = 0; i < 3; i++) {
         for (int j = 0; j < 3; j++) {
            int p = i, q = (i + 1) % 3, r = (i + 2) % 3, s = (j + 2) % 3;
            if (!same(a, p, b, (j + 1) % 3) || !same(a, q, b, j)) {
               continue;
            }
            double[] pos = new double[12], uv = new double[8], nrm = new double[12];
            put(a, p, 0, pos, uv, nrm);
            put(b, s, 1, pos, uv, nrm);
            put(a, q, 2, pos, uv, nrm);
            put(a, r, 3, pos, uv, nrm);
            if (!convex(pos)) {
               return null;
            }
            Mesh.Face out = new Mesh.Face(a.mat, pos, uv, nrm);
            out.boundary = a.boundary;
            double x = a.geo.x + b.geo.x, y = a.geo.y + b.geo.y, z = a.geo.z + b.geo.z, l = Math.sqrt(x * x + y * y + z * z);
            out.geo = new V3(x / l, y / l, z / l);
            return out;
         }
      }
      return null;
   }

   /** whether the four corners make a convex outline (every turn the same way round) */
   private static boolean convex(double[] pos) {
      double[] prev = null;
      for (int i = 0; i < 4; i++) {
         int a = i, b = (i + 1) % 4, c = (i + 2) % 4;
         double ux = pos[b * 3] - pos[a * 3], uy = pos[b * 3 + 1] - pos[a * 3 + 1], uz = pos[b * 3 + 2] - pos[a * 3 + 2];
         double vx = pos[c * 3] - pos[b * 3], vy = pos[c * 3 + 1] - pos[b * 3 + 1], vz = pos[c * 3 + 2] - pos[b * 3 + 2];
         double[] n = {uy * vz - uz * vy, uz * vx - ux * vz, ux * vy - uy * vx};
         if (prev != null && n[0] * prev[0] + n[1] * prev[1] + n[2] * prev[2] <= 0) {
            return false;
         }
         prev = n;
      }
      return true;
   }

   private static boolean flat(Mesh.Face f) {
      if (f.geo == null) {
         return false;
      }
      for (int i = 0; i < f.count(); i++) {
         double x = f.nrm[i * 3], y = f.nrm[i * 3 + 1], z = f.nrm[i * 3 + 2];
         double len = Math.sqrt(x * x + y * y + z * z);
         if (len < EPS || x * f.geo.x + y * f.geo.y + z * f.geo.z < len * 0.99999) {
            return false;
         }
      }
      return true;
   }

   private static Mesh.Face join(Mesh.Face a, Mesh.Face b) {
      if (b.count() != 3 || a.mat != b.mat || !flat(b) || a.geo.x * b.geo.x + a.geo.y * b.geo.y + a.geo.z * b.geo.z < 0.99999) {
         return null;
      }
      for (int i = 0; i < 3; i++) {
         for (int j = 0; j < 3; j++) {
            // a's edge i -> i+1 runs the other way round in b
            int p = i, q = (i + 1) % 3, r = (i + 2) % 3, s = (j + 2) % 3;
            if (!same(a, p, b, (j + 1) % 3) || !same(a, q, b, j)) {
               continue;
            }
            // a rectangle: square corners at r and s, and s lies opposite r
            double dot = 0.0;
            for (int k = 0; k < 3; k++) {
               double want = a.pos[p * 3 + k] + a.pos[q * 3 + k] - a.pos[r * 3 + k];
               if (Math.abs(want - b.pos[s * 3 + k]) > EPS) {
                  return null;
               }
               dot += (a.pos[p * 3 + k] - a.pos[r * 3 + k]) * (a.pos[q * 3 + k] - a.pos[r * 3 + k]);
            }
            if (Math.abs(dot) > EPS) {
               return null;
            }
            for (int k = 0; k < 2; k++) {
               if (Math.abs(a.uv[p * 2 + k] + a.uv[q * 2 + k] - a.uv[r * 2 + k] - b.uv[s * 2 + k]) > EPS) {
                  return null;
               }
            }
            double[] pos = new double[12], uv = new double[8], nrm = new double[12];
            put(a, p, 0, pos, uv, nrm);
            put(b, s, 1, pos, uv, nrm);
            put(a, q, 2, pos, uv, nrm);
            put(a, r, 3, pos, uv, nrm);
            Mesh.Face out = new Mesh.Face(a.mat, pos, uv, nrm);
            out.boundary = a.boundary;
            out.geo = a.geo;
            return out;
         }
      }
      return null;
   }

   private static boolean same(Mesh.Face a, int i, Mesh.Face b, int j) {
      for (int k = 0; k < 3; k++) {
         if (Math.abs(a.pos[i * 3 + k] - b.pos[j * 3 + k]) > EPS) {
            return false;
         }
      }
      return Math.abs(a.uv[i * 2] - b.uv[j * 2]) <= EPS && Math.abs(a.uv[i * 2 + 1] - b.uv[j * 2 + 1]) <= EPS;
   }

   private static void put(Mesh.Face f, int from, int to, double[] pos, double[] uv, double[] nrm) {
      System.arraycopy(f.pos, from * 3, pos, to * 3, 3);
      System.arraycopy(f.uv, from * 2, uv, to * 2, 2);
      System.arraycopy(f.nrm, from * 3, nrm, to * 3, 3);
   }
}
