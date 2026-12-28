package gtnharch.geom;

import java.util.ArrayList;
import java.util.List;

public final class Mesh {
   public final List<Mesh.Face> faces = new ArrayList<>();
   private int curMat;
   private boolean curProjected;
   private V3 curNormal = new V3(0.0, 1.0, 0.0);
   private final List<double[]> verts = new ArrayList<>();
   private int expected;

   private volatile java.util.BitSet smooth;

   /** the faces the game's smooth lighting gets right, see {@link QuadOrder#smooth}; only for a finished mesh */
   public java.util.BitSet smooth() {
      java.util.BitSet s = this.smooth;
      return s != null ? s : (this.smooth = QuadOrder.smooth(this));
   }

   public void texture(int var1) {
      this.curMat = var1 >= 2 ? 1 : 0;
      this.curProjected = (var1 & 1) == 1;
   }

   public void normal(V3 var1) {
      this.curNormal = var1;
   }

   public void begin(int var1) {
      if (!this.verts.isEmpty()) {
         throw new IllegalStateException("face in progress");
      } else {
         this.expected = var1;
      }
   }

   public void vertex(V3 var1, double var2, double var4) {
      this.verts.add(new double[]{var1.x, var1.y, var1.z, var2, var4, this.curNormal.x, this.curNormal.y, this.curNormal.z});
   }

   public void end() {
      if (this.verts.size() != this.expected) {
         throw new IllegalStateException("wrong vertex count " + this.verts.size() + " != " + this.expected);
      } else {
         int var1 = this.verts.size();
         double[] var2 = new double[var1 * 3];
         double[] var3 = new double[var1 * 2];
         double[] var4 = new double[var1 * 3];

         // one direction for the whole face: the corners of a curved one can look in two
         V3 sum = V3.ZERO;
         for (double[] v : this.verts) {
            sum = sum.add(new V3(v[5], v[6], v[7]));
         }
         int facing = sum.facing();

         for (int var5 = 0; var5 < var1; var5++) {
            double[] var6 = this.verts.get(var5);
            var2[var5 * 3] = clean(var6[0]);
            var2[var5 * 3 + 1] = clean(var6[1]);
            var2[var5 * 3 + 2] = clean(var6[2]);
            var4[var5 * 3] = var6[5];
            var4[var5 * 3 + 1] = var6[6];
            var4[var5 * 3 + 2] = var6[7];
            double var7 = var6[3];
            double var9 = var6[4];
            if (this.curProjected) {
               double var11 = var2[var5 * 3];
               double var13 = var2[var5 * 3 + 1];
               double var15 = var2[var5 * 3 + 2];
               switch (facing) {
                  case 0:
                     var7 = var11;
                     var9 = 1.0 - var15;
                     break;
                  case 1:
                     var7 = var11;
                     var9 = var15;
                     break;
                  case 2:
                     var7 = 1.0 - var11;
                     var9 = 1.0 - var13;
                     break;
                  case 3:
                     var7 = var11;
                     var9 = 1.0 - var13;
                     break;
                  case 4:
                     var7 = var15;
                     var9 = 1.0 - var13;
                     break;
                  default:
                     var7 = 1.0 - var15;
                     var9 = 1.0 - var13;
               }
            }

            // a face laid out by its place keeps its coordinates outside of the block until tile() has cut it
            var3[var5 * 2] = this.curProjected ? var7 : Math.max(0.0, Math.min(1.0, var7));
            var3[var5 * 2 + 1] = this.curProjected ? var9 : Math.max(0.0, Math.min(1.0, var9));
         }

         this.verts.clear();
         Mesh.Face var17 = new Mesh.Face(this.curMat, var2, var3, var4);
         var17.boundary = boundaryOf(var17);
         this.faces.add(var17);
      }
   }

   /**
    * Cuts the faces that stick out of the block where the texture ends, so that it goes on there as it does on the next
    * block. (They used to show the last line of pixels pulled along, and from afar the colours of the texture that lies
    * next to it in the atlas.)
    */
   public void tile() {
      List<Mesh.Face> out = null;
      for (int i = 0; i < this.faces.size(); i++) {
         Mesh.Face f = this.faces.get(i);
         boolean outside = false;
         for (double c : f.uv) {
            outside |= c < -TILE_EPS || c > 1.0 + TILE_EPS;
         }
         if (outside && out == null) {
            out = new ArrayList<>(this.faces.subList(0, i));
         }
         if (!outside) {
            for (int k = 0; k < f.uv.length; k++) {
               f.uv[k] = Math.max(0.0, Math.min(1.0, f.uv[k]));
            }
            if (out != null) {
               out.add(f);
            }
            continue;
         }
         for (Mesh.Face a : slices(f, 0)) {
            out.addAll(slices(a, 1));
         }
      }
      if (out != null) {
         this.faces.clear();
         this.faces.addAll(out);
         this.smooth = null;
      }
   }

   private static final double TILE_EPS = 1.0E-5;

   /** what needs the whole mesh; called once, when it is complete */
   void finish() {
      this.sinkSides();
      for (Mesh.Face f : this.faces) {
         straightenEdges(f);
         fixNormals(f);
      }
   }

   /**
    * A few models carry corners whose normal points well away from their own face (the cornices: three corners sideways,
    * 90 degrees off). Shading follows the normal, so those parts came out in the shade of another side. Such a corner
    * takes the face's own direction; corners of rounded surfaces, which lean only a little, keep theirs.
    */
   static void fixNormals(Mesh.Face f) {
      if (f.geo == null) {
         return;
      }
      for (int i = 0; i < f.count(); i++) {
         double x = f.nrm[i * 3], y = f.nrm[i * 3 + 1], z = f.nrm[i * 3 + 2];
         double len = Math.sqrt(x * x + y * y + z * z);
         if (len < 1.0E-9 || (x * f.geo.x + y * f.geo.y + z * f.geo.z) / len < 0.5) {
            f.nrm[i * 3] = f.geo.x;
            f.nrm[i * 3 + 1] = f.geo.y;
            f.nrm[i * 3 + 2] = f.geo.z;
         }
      }
   }

   /**
    * Flat sides that stick out of the block and lie on its very side, like the top of a tall newel: the game gives a face
    * there the light of the block next door, and inside a full block that is none. They were black. A hair inside of the
    * block they get the light of their own place. A whole side goes in, not only the triangles that stick out: otherwise
    * one half of it had another light than the other, with a slit in between. Only where no more than a narrow rim sticks
    * out (capitals) does the rim go alone, and the side keeps its soft shadows.
    */
   private void sinkSides() {
      double[] all = new double[6], out = new double[6];
      int[] side = new int[this.faces.size()];
      for (int i = 0; i < side.length; i++) {
         Mesh.Face f = this.faces.get(i);
         side[i] = -1;
         if (QuadOrder.axisAligned(f)) {
            int facing = f.geo.facing();
            if (Math.abs(f.pos[facing < 2 ? 1 : facing < 4 ? 2 : 0] - (facing & 1)) < 1.0E-4) {
               side[i] = facing;
               double area = area(f);
               all[facing] += area;
               out[facing] += f.inBlock() ? 0.0 : area;
            }
         }
      }
      for (int i = 0; i < side.length; i++) {
         if (side[i] >= 0 && (out[side[i]] > 0.1 * all[side[i]] || !this.faces.get(i).inBlock())) {
            // (more than the 0.0001 that counts as lying on the side, and too little to see a gap)
            this.faces.get(i).sink = 0.0003;
         }
      }
   }

   private static double area(Mesh.Face f) {
      V3 sum = V3.ZERO, a = new V3(f.pos[0], f.pos[1], f.pos[2]);
      for (int i = 1; i + 1 < f.count(); i++) {
         V3 b = new V3(f.pos[i * 3], f.pos[i * 3 + 1], f.pos[i * 3 + 2]), c = new V3(f.pos[i * 3 + 3], f.pos[i * 3 + 4], f.pos[i * 3 + 5]);
         sum = sum.add(b.sub(a).cross(c.sub(a)));
      }
      return sum.len() * 0.5;
   }

   /**
    * A curve that goes on in the next block has to look the same way at the border on both sides. The models only know
    * their own block, and their corners there leaned a little (7.5 degrees) towards it: a ball of eight blocks or a
    * column of four showed a line at every border. A corner on a side of the block that looks nearly along that side
    * looks exactly along it.
    */
   private static void straightenEdges(Mesh.Face f) {
      if (f.geo == null) {
         return;
      }
      boolean curved = false;
      for (int i = 0; i < f.count(); i++) {
         curved |= f.geo.x * f.nrm[i * 3] + f.geo.y * f.nrm[i * 3 + 1] + f.geo.z * f.nrm[i * 3 + 2] < 0.9999;
      }
      for (int i = 0; curved && i < f.count(); i++) {
         boolean changed = false;
         for (int k = i * 3; k < i * 3 + 3; k++) {
            double p = f.pos[k], n = Math.abs(f.nrm[k]);
            if ((Math.abs(p) < 0.002 || Math.abs(p - 1.0) < 0.002) && n > 1.0E-4 && n < 0.14) {
               f.nrm[k] = 0.0;
               changed = true;
            }
         }
         if (changed) {
            double x = f.nrm[i * 3], y = f.nrm[i * 3 + 1], z = f.nrm[i * 3 + 2], len = Math.sqrt(x * x + y * y + z * z);
            for (int k = i * 3; k < i * 3 + 3; k++) {
               f.nrm[k] /= len;
            }
         }
      }
   }

   /** a face cut at the whole numbers of one texture coordinate, each piece moved into 0 to 1 */
   private static List<Mesh.Face> slices(Mesh.Face f, int axis) {
      double lo = Double.MAX_VALUE, hi = -Double.MAX_VALUE;
      for (int i = 0; i < f.count(); i++) {
         lo = Math.min(lo, f.uv[i * 2 + axis]);
         hi = Math.max(hi, f.uv[i * 2 + axis]);
      }
      List<Mesh.Face> out = new ArrayList<>();
      int first = (int) Math.floor(lo + TILE_EPS), last = Math.max(first + 1, (int) Math.ceil(hi - TILE_EPS));
      for (int t = first; t < last; t++) {
         List<double[]> poly = new ArrayList<>();
         for (int i = 0; i < f.count(); i++) {
            poly.add(new double[]{f.pos[i * 3], f.pos[i * 3 + 1], f.pos[i * 3 + 2], f.uv[i * 2], f.uv[i * 2 + 1], f.nrm[i * 3], f.nrm[i * 3 + 1], f.nrm[i * 3 + 2]});
         }
         if (t > first) {
            poly = keep(poly, 3 + axis, t, 1.0);
         }
         if (t < last - 1) {
            poly = keep(poly, 3 + axis, t + 1, -1.0);
         }
         int n = poly.size();
         if (n < 3) {
            continue;
         }
         double[] pos = new double[n * 3], uv = new double[n * 2], nrm = new double[n * 3];
         for (int i = 0; i < n; i++) {
            double[] p = poly.get(i);
            System.arraycopy(p, 0, pos, i * 3, 3);
            System.arraycopy(p, 3, uv, i * 2, 2);
            System.arraycopy(p, 5, nrm, i * 3, 3);
            uv[i * 2 + axis] = Math.max(0.0, Math.min(1.0, uv[i * 2 + axis] - t));
         }
         Mesh.Face piece = new Mesh.Face(f.mat, pos, uv, nrm);
         piece.boundary = f.boundary;
         piece.geo = f.geo;
         out.add(piece);
      }
      return out;
   }

   /** the part of a polygon on one side (+1 above, -1 below) of a texture coordinate */
   private static List<double[]> keep(List<double[]> poly, int at, double line, double side) {
      List<double[]> out = new ArrayList<>();
      for (int i = 0; i < poly.size(); i++) {
         double[] p = poly.get(i), q = poly.get((i + 1) % poly.size());
         double dp = (p[at] - line) * side, dq = (q[at] - line) * side;
         if (dp >= -TILE_EPS) {
            out.add(p);
         }
         if (dp > TILE_EPS && dq < -TILE_EPS || dp < -TILE_EPS && dq > TILE_EPS) {
            double t = dp / (dp - dq);
            double[] m = new double[p.length];
            for (int k = 0; k < m.length; k++) {
               m[k] = p[k] + (q[k] - p[k]) * t;
            }
            out.add(m);
         }
      }
      return out;
   }

   private static double clean(double var0) {
      double var2 = Math.rint(var0 * 1000000.0) / 1000000.0;
      return var2 == -0.0 ? 0.0 : var2;
   }

   private static int boundaryOf(Mesh.Face var0) {
      int var1 = var0.count();
      V3 var2 = new V3(var0.pos[0], var0.pos[1], var0.pos[2]);
      V3 var3 = null;

      for (int var4 = 1; var4 + 1 < var1 && var3 == null; var4++) {
         V3 var5 = new V3(var0.pos[var4 * 3], var0.pos[var4 * 3 + 1], var0.pos[var4 * 3 + 2]);
         V3 var6 = new V3(var0.pos[var4 * 3 + 3], var0.pos[var4 * 3 + 4], var0.pos[var4 * 3 + 5]);
         V3 var7 = var5.sub(var2).cross(var6.sub(var2));
         if (var7.len() > 1.0E-9) {
            var3 = var7.unit();
         }
      }

      if (var3 == null) {
         return -1;
      } else {
         var0.geo = var3;

         for (int var10 = 0; var10 < 3; var10++) {
            double var11 = var0.pos[var10];
            if (var11 == 0.0 || var11 == 1.0) {
               boolean var12 = true;

               for (int var8 = 0; var8 < var1; var8++) {
                  if (var0.pos[var8 * 3 + var10] != var11) {
                     var12 = false;
                     break;
                  }
               }

               if (var12) {
                  double var13 = var10 == 0 ? var0.normal.x : (var10 == 1 ? var0.normal.y : var0.normal.z);
                  if (var11 == 1.0 && var13 > 0.5) {
                     return var10 == 0 ? 5 : (var10 == 1 ? 1 : 3);
                  }

                  if (var11 == 0.0 && var13 < -0.5) {
                     return var10 == 0 ? 4 : (var10 == 1 ? 0 : 2);
                  }
               }
            }
         }

         return -1;
      }
   }

   public static double[] planeUV(Mesh.Face var0, int var1, int var2) {
      double var3 = var0.pos[var1 * 3];
      double var5 = var0.pos[var1 * 3 + 1];
      double var7 = var0.pos[var1 * 3 + 2];

      return switch (var2) {
         case 0, 1 -> new double[]{var3, var7};
         case 2, 3 -> new double[]{var3, var5};
         default -> new double[]{var7, var5};
      };
   }

   public static final class Face {
      public final int mat;
      public final double[] pos;
      public final double[] uv;
      public final double[] nrm;
      public final V3 normal;
      public int boundary = -1;
      public V3 geo = null;
      /** how far it is drawn into its block, against the way it looks, see {@link Mesh#finish} */
      public double sink;

      Face(int var1, double[] var2, double[] var3, double[] var4) {
         this.mat = var1;
         this.pos = var2;
         this.uv = var3;
         this.nrm = var4;
         this.normal = new V3(var4[0], var4[1], var4[2]);
      }

      public int count() {
         return this.pos.length / 3;
      }

      /** whether all of it lies within its own block */
      public boolean inBlock() {
         for (double p : this.pos) {
            if (p < -1.0E-4 || p > 1.0001) {
               return false;
            }
         }
         return true;
      }
   }
}
