package gtnharch.geom;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Turns a shape's mesh into the small boxes of its outline and collision: the block is cut into N x N x N cells and a
 * cell is solid when enough of it lies inside the mesh. Inside is found by shooting rays along all three axes (2 x 2
 * rays per cell and axis) and counting, with their direction, the faces each ray crosses; a ray that goes in and never
 * comes out (a mesh with a hole) is left out.
 */
public final class Voxels {
   /** cells per block edge: 16 = 1/16 block, the finest step vanilla shapes use */
   public static final int N = 16;
   private static final int M = N * 2;
   /**
    * A cell counts as solid from this much of it being inside the mesh. Below a half on purpose: a thin slanted sheet
    * (a cornice, an overhang) fills its cells only partly and would otherwise fall apart into loose cells.
    */
   private static final double FILL = 0.3;

   private Voxels() {
   }

   public static final class Result {
      public final boolean[] solid = new boolean[N * N * N];
      /** rays that crossed the mesh and did not come out again: the mesh is not closed there */
      public int open;
      public int hit;
      public int count;

      public boolean at(int x, int y, int z) {
         return this.solid[(x * N + y) * N + z];
      }
   }

   public static Result of(Mesh mesh) {
      Result r = new Result();
      double[] votes = new double[N * N * N];
      int[] asked = new int[N * N * N];
      for (int axis = 0; axis < 3; axis++) {
         int ua = (axis + 1) % 3, va = (axis + 2) % 3;
         List<double[]>[] rays = new List[M * M];
         for (Mesh.Face f : mesh.faces) {
            int c = f.pos.length / 3;
            for (int k = 1; k + 1 < c; k++) {
               tri(f.pos, 0, k, k + 1, axis, ua, va, rays);
            }
         }
         for (int p = 0; p < M; p++) {
            for (int q = 0; q < M; q++) {
               List<double[]> hits = rays[p * M + q];
               int[] cell = new int[3];
               cell[ua] = p / 2;
               cell[va] = q / 2;
               boolean closed = true;
               double[] from = null, to = null;
               if (hits != null) {
                  r.hit++;
                  hits.sort((a, b) -> Double.compare(a[0], b[0]));
                  int sum = 0;
                  for (double[] h : hits) {
                     sum += (int)h[1];
                  }
                  if (sum != 0) {
                     closed = false;
                     r.open++;
                  } else {
                     from = new double[hits.size()];
                     to = new double[hits.size()];
                     int n = 0, in = 0;
                     for (int i = 0; i + 1 < hits.size(); i++) {
                        in += (int)hits.get(i)[1];
                        if (in != 0) {
                           from[n] = hits.get(i)[0];
                           to[n++] = hits.get(i + 1)[0];
                        }
                     }
                     from = Arrays.copyOf(from, n);
                     to = Arrays.copyOf(to, n);
                  }
               }
               if (!closed) {
                  continue;
               }
               for (int k = 0; k < N; k++) {
                  cell[axis] = k;
                  int i = (cell[0] * N + cell[1]) * N + cell[2];
                  asked[i]++;
                  if (from != null) {
                     double lo = (double)k / N, hi = (double)(k + 1) / N, covered = 0.0;
                     for (int s = 0; s < from.length; s++) {
                        covered += Math.max(0.0, Math.min(hi, to[s]) - Math.max(lo, from[s]));
                     }
                     votes[i] += Math.min(1.0, covered * N);
                  }
               }
            }
         }
      }
      for (int i = 0; i < votes.length; i++) {
         if (asked[i] > 0 && votes[i] >= FILL * asked[i]) {
            r.solid[i] = true;
            r.count++;
         }
      }
      return r;
   }

   /** the cells of a detail block: {x0, y0, z0, x1, y1, z1, material} in cells each */
   static Result of(int[] boxes) {
      Result r = new Result();
      for (int i = 0; i + 6 < boxes.length; i += 7) {
         for (int x = Math.max(0, boxes[i]); x < Math.min(N, boxes[i + 3]); x++) {
            for (int y = Math.max(0, boxes[i + 1]); y < Math.min(N, boxes[i + 4]); y++) {
               for (int z = Math.max(0, boxes[i + 2]); z < Math.min(N, boxes[i + 5]); z++) {
                  int at = (x * N + y) * N + z;
                  if (!r.solid[at]) {
                     r.solid[at] = true;
                     r.count++;
                  }
               }
            }
         }
      }
      return r;
   }

   private static void tri(double[] pos, int a, int b, int c, int axis, int ua, int va, List<double[]>[] rays) {
      double au = pos[a * 3 + ua], av = pos[a * 3 + va], at = pos[a * 3 + axis];
      double bu = pos[b * 3 + ua], bv = pos[b * 3 + va], bt = pos[b * 3 + axis];
      double cu = pos[c * 3 + ua], cv = pos[c * 3 + va], ct = pos[c * 3 + axis];
      double area = (bu - au) * (cv - av) - (bv - av) * (cu - au);
      if (Math.abs(area) < 1.0E-10) {
         return;
      }
      int sign = area > 0.0 ? 1 : -1;
      int p0 = Math.max(0, (int)Math.floor(Math.min(au, Math.min(bu, cu)) * M) - 1), p1 = Math.min(M - 1, (int)Math.ceil(Math.max(au, Math.max(bu, cu)) * M));
      int q0 = Math.max(0, (int)Math.floor(Math.min(av, Math.min(bv, cv)) * M) - 1), q1 = Math.min(M - 1, (int)Math.ceil(Math.max(av, Math.max(bv, cv)) * M));
      for (int p = p0; p <= p1; p++) {
         // a little off the cell centre, so that a ray never runs exactly along an edge shared by two faces
         double u = (p + 0.5) / M + 1.37E-5;
         for (int q = q0; q <= q1; q++) {
            double v = (q + 0.5) / M + 2.11E-5;
            double w0 = ((bu - au) * (v - av) - (bv - av) * (u - au)) / area;
            double w1 = ((cu - bu) * (v - bv) - (cv - bv) * (u - bu)) / area;
            double w2 = ((au - cu) * (v - cv) - (av - cv) * (u - cu)) / area;
            if (w0 < 0.0 || w1 < 0.0 || w2 < 0.0) {
               continue;
            }
            // w1 belongs to corner a, w2 to b, w0 to c
            double t = w1 * at + w2 * bt + w0 * ct;
            if (rays[p * M + q] == null) {
               rays[p * M + q] = new ArrayList<>(4);
            }
            rays[p * M + q].add(new double[]{t, sign});
         }
      }
   }

   /** the solid cells merged into as few boxes as a simple sweep finds: {x0, y0, z0, x1, y1, z1} in blocks */
   public static double[][] boxes(Result r) {
      boolean[] used = new boolean[r.solid.length];
      ArrayList<double[]> out = new ArrayList<>();
      for (int x = 0; x < N; x++) {
         for (int y = 0; y < N; y++) {
            for (int z = 0; z < N; z++) {
               if (!free(r, used, x, y, z)) {
                  continue;
               }
               int z1 = z;
               while (z1 + 1 < N && free(r, used, x, y, z1 + 1)) {
                  z1++;
               }
               int y1 = y;
               grow:
               while (y1 + 1 < N) {
                  for (int k = z; k <= z1; k++) {
                     if (!free(r, used, x, y1 + 1, k)) {
                        break grow;
                     }
                  }
                  y1++;
               }
               int x1 = x;
               wide:
               while (x1 + 1 < N) {
                  for (int j = y; j <= y1; j++) {
                     for (int k = z; k <= z1; k++) {
                        if (!free(r, used, x1 + 1, j, k)) {
                           break wide;
                        }
                     }
                  }
                  x1++;
               }
               for (int i = x; i <= x1; i++) {
                  for (int j = y; j <= y1; j++) {
                     for (int k = z; k <= z1; k++) {
                        used[(i * N + j) * N + k] = true;
                     }
                  }
               }
               out.add(new double[]{(double)x / N, (double)y / N, (double)z / N, (double)(x1 + 1) / N, (double)(y1 + 1) / N, (double)(z1 + 1) / N});
            }
         }
      }
      return out.toArray(new double[0][]);
   }

   private static boolean free(Result r, boolean[] used, int x, int y, int z) {
      int i = (x * N + y) * N + z;
      return r.solid[i] && !used[i];
   }
}
