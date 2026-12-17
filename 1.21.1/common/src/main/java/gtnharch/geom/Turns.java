package gtnharch.geom;

import java.util.BitSet;

/**
 * How shapes turn and mirror with the building they are part of. Matrices work on the block around its centre. A mirrored
 * shape is the same shape turned some other way when it has a plane of symmetry, as nearly all do; the gable overhangs
 * and cornices come as a left and a right one, which are each other's mirror image.
 */
public final class Turns {
   /** a quarter clockwise, seen from above: north becomes east */
   public static final int[][] CLOCKWISE = {{0, 0, -1}, {0, 1, 0}, {1, 0, 0}};
   /** east and west change places */
   public static final int[][] MIRROR = {{-1, 0, 0}, {0, 1, 0}, {0, 0, 1}};
   private static final int[][] DIRECTIONS = {{0, -1, 0}, {0, 1, 0}, {0, 0, -1}, {0, 0, 1}, {-1, 0, 0}, {1, 0, 0}};
   /** planes of symmetry: east-west, north-south, up-down, the two upright diagonals */
   private static final int[][][] PLANES = {MIRROR, {{1, 0, 0}, {0, 1, 0}, {0, 0, -1}}, {{1, 0, 0}, {0, -1, 0}, {0, 0, 1}},
      {{0, 0, 1}, {0, 1, 0}, {1, 0, 0}}, {{0, 0, -1}, {0, 1, 0}, {-1, 0, 0}}};
   /** the plane each shape, not turned, can be mirrored at to get itself or its counterpart */
   private static final String PLANE_OF = "04400000440022200144011104004-000330444-000000----0000000---000000000-0000404020042000004-004400000000000000000000041";
   private static BitSet[] slopes;

   private Turns() {
   }

   /** the number of the direction a direction (down, up, north, south, west, east) turns to */
   public static int direction(int d, int[][] by) {
      int[] v = DIRECTIONS[d];
      for (int i = 0; i < 6; i++) {
         boolean same = true;
         for (int r = 0; r < 3; r++) {
            same &= DIRECTIONS[i][r] == by[r][0] * v[0] + by[r][1] * v[1] + by[r][2] * v[2];
         }
         if (same) {
            return i;
         }
      }
      return d;
   }

   /** side * 4 + turn of a shape that stood at side and turn, after turning the block */
   public static int sideTurn(int side, int turn, int[][] by) {
      double[][] m = M3.SIDE_TURN[Math.floorMod(side, 6)][Math.floorMod(turn, 4)].m;
      return find(product(by, m), side * 4 + turn);
   }

   /** side * 4 + turn of the {@link #counterpart} of a shape, after mirroring the block */
   public static int sideTurnMirrored(int shape, int side, int turn) {
      double[][] m = M3.SIDE_TURN[Math.floorMod(side, 6)][Math.floorMod(turn, 4)].m, to = new double[3][3];
      int[][] plane = plane(shape);
      double[][] half = product(MIRROR, m);
      for (int r = 0; r < 3; r++) {
         for (int c = 0; c < 3; c++) {
            to[r][c] = half[r][0] * plane[0][c] + half[r][1] * plane[1][c] + half[r][2] * plane[2][c];
         }
      }
      return find(to, side * 4 + turn);
   }

   public static int counterpart(int shape) {
      return shape >= 40 && shape <= 43 || shape >= 50 && shape <= 53 ? shape ^ 1 : shape;
   }

   public static int[][] plane(int shape) {
      char c = shape >= 0 && shape < PLANE_OF.length() ? PLANE_OF.charAt(shape) : '0';
      return PLANES[c == '-' ? 0 : c - '0'];
   }

   private static double[][] product(int[][] a, double[][] b) {
      double[][] to = new double[3][3];
      for (int r = 0; r < 3; r++) {
         for (int c = 0; c < 3; c++) {
            to[r][c] = a[r][0] * b[0][c] + a[r][1] * b[1][c] + a[r][2] * b[2][c];
         }
      }
      return to;
   }

   private static int find(double[][] to, int otherwise) {
      for (int i = 0; i < 24; i++) {
         double[][] m = M3.SIDE_TURN[i / 4][i % 4].m;
         boolean same = true;
         for (int n = 0; n < 9; n++) {
            same &= Math.abs(to[n / 3][n % 3] - m[n / 3][n % 3]) < 1.0E-6;
         }
         if (same) {
            return i;
         }
      }
      return otherwise;
   }

   /** the boxes of a detail block (two corners and a material each), in sixteenths */
   public static int[] boxes(int[] b, int[][] by) {
      int[] out = b.clone();
      for (int i = 0; i + 6 < b.length; i += 7) {
         for (int r = 0; r < 3; r++) {
            int p = 8, q = 8;
            for (int c = 0; c < 3; c++) {
               p += by[r][c] * (b[i + c] - 8);
               q += by[r][c] * (b[i + 3 + c] - 8);
            }
            out[i + r] = Math.min(p, q);
            out[i + 3 + r] = Math.max(p, q);
         }
      }
      return out;
   }

   /** the number of a carpenter's slope: the one that fills the same space as the turned one */
   public static int slope(int code, int[][] by) {
      if (code < 0 || code >= 46) {
         return code;
      }
      if (slopes == null) {
         BitSet[] all = new BitSet[46];
         for (int i = 0; i < 46; i++) {
            all[i] = CarpGen.filled(i);
         }
         slopes = all;
      }
      BitSet want = new BitSet();
      for (int i = slopes[code].nextSetBit(0); i >= 0; i = slopes[code].nextSetBit(i + 1)) {
         int[] p = {i / 256 * 2 - 15, i / 16 % 16 * 2 - 15, i % 16 * 2 - 15}, q = new int[3];
         for (int r = 0; r < 3; r++) {
            q[r] = (by[r][0] * p[0] + by[r][1] * p[1] + by[r][2] * p[2] + 15) / 2;
         }
         want.set((q[0] * 16 + q[1]) * 16 + q[2]);
      }
      if (want.equals(slopes[code])) {
         return code;
      }
      for (int i = 0; i < 46; i++) {
         if (want.equals(slopes[i])) {
            return i;
         }
      }
      return code;
   }

   /** the number of a collapsible block: its corners' depths change places. It cannot be laid on its side. */
   public static int collapsible(int code, int[][] by) {
      if (by[1][1] != 1) {
         return code;
      }
      // the corners (x, z) = (0, 0), (0, 1), (1, 0), (1, 1)
      int[] shift = {18, 13, 8, 3};
      int out = code;
      for (int i = 0; i < 4; i++) {
         int x = (i >> 1) * 2 - 1, z = (i & 1) * 2 - 1;
         int tx = (by[0][0] * x + by[0][2] * z + 1) / 2, tz = (by[2][0] * x + by[2][2] * z + 1) / 2;
         int to = shift[tx * 2 + tz];
         out = out & ~(31 << to) | (code >> shift[i] & 31) << to;
      }
      return out;
   }
}
