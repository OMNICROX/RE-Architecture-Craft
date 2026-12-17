package gtnharch;

import gtnharch.geom.Geometry;
import gtnharch.geom.M3;
import gtnharch.geom.Mesh;
import gtnharch.geom.ShapeTable;
import gtnharch.geom.V3;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Face panels: up to six thin covers, one per side of a shape, each showing its own material on the faces that look
 * that way. The sides are the shape's own (down, up, north, south, west, east before it is turned), so panels turn
 * with the shape and survive being picked up and placed again. A slanted face belongs to the side it leans to most
 * (a 45 degree roof face counts as up).
 */
public record Panels(BlockState down, BlockState up, BlockState north, BlockState south, BlockState west, BlockState east) {
   public static final Panels NONE = new Panels(null, null, null, null, null, null);
   private static final Map<Integer, Boolean> FLAT = new ConcurrentHashMap<>();

   public BlockState get(int side) {
      return switch (side) {
         case 0 -> this.down;
         case 1 -> this.up;
         case 2 -> this.north;
         case 3 -> this.south;
         case 4 -> this.west;
         case 5 -> this.east;
         default -> null;
      };
   }

   public Panels with(int side, BlockState state) {
      BlockState[] s = new BlockState[6];
      for (int i = 0; i < 6; i++) {
         s[i] = i == side ? state : this.get(i);
      }
      return new Panels(s[0], s[1], s[2], s[3], s[4], s[5]);
   }

   public boolean isEmpty() {
      return this.down == null && this.up == null && this.north == null && this.south == null && this.west == null && this.east == null;
   }

   /** a panel that gives off light, or null */
   public BlockState light() {
      for (int i = 0; i < 6; i++) {
         BlockState s = this.get(i);
         if (s != null && s.getLightEmission() > 0) {
            return s;
         }
      }
      return null;
   }

   /** the shape's own side a face with this normal (as drawn in the world) belongs to */
   public static int sideOf(V3 worldNormal, int side, int turn) {
      M3 rot = M3.SIDE_TURN[Math.floorMod(side, 6)][Math.floorMod(turn, 4)];
      V3 local = rot.imul(worldNormal.x, worldNormal.y, worldNormal.z);
      // round away the last digits, so that a 45 degree face falls the same way in every rotation
      return new V3(Math.rint(local.x * 1.0E6) / 1.0E6, Math.rint(local.y * 1.0E6) / 1.0E6, Math.rint(local.z * 1.0E6) / 1.0E6).facing();
   }

   public static int sideOf(Mesh.Face face, int side, int turn) {
      return sideOf(face.geo != null ? face.geo : face.normal, side, turn);
   }

   /**
    * Panels go on sawbench shapes with flat faces only. Round shapes (spheres, cylinders, pillars, capitals, arches,
    * turned balusters) have no sides to speak of, and detail blocks and carpenter's blocks have their own materials.
    */
   public static boolean allowed(int shape) {
      if (shape < 0 || shape >= 200 || !ShapeTable.valid(shape) || shape == 60) {
         return false;
      }
      return FLAT.computeIfAbsent(shape, s -> {
         try {
            Mesh mesh = Geometry.mesh(new Geometry.Key(s, 0, 0, 0, 0, ""));
            if (mesh.faces.isEmpty()) {
               return false;
            }
            int smooth = 0;
            for (Mesh.Face f : mesh.faces) {
               if (f.geo != null && Math.abs(f.geo.x * f.normal.x + f.geo.y * f.normal.y + f.geo.z * f.normal.z) < 0.999) {
                  smooth++;
               }
            }
            return smooth <= 2;
         } catch (RuntimeException e) {
            return false;
         }
      });
   }

   /** the shape's own side of the face nearest to a point (block coordinates 0..1), or -1 */
   public static int sideAt(ShapeData data, double x, double y, double z) {
      Mesh mesh = Geometry.mesh(new Geometry.Key(data.shape(), data.side(), data.turn(), data.offX(), 0, data.extra()));
      double best = Double.MAX_VALUE;
      Mesh.Face hit = null;
      for (Mesh.Face f : mesh.faces) {
         int n = f.count();
         for (int k = 1; k + 1 < n; k++) {
            double d = dist2(x, y, z, f.pos, 0, k, k + 1);
            if (d < best - 1.0E-9) {
               best = d;
               hit = f;
            }
         }
      }
      return hit == null ? -1 : sideOf(hit, data.side(), data.turn());
   }

   /** squared distance from a point to a triangle (Ericson, Real-Time Collision Detection) */
   private static double dist2(double px, double py, double pz, double[] p, int ia, int ib, int ic) {
      double ax = p[ia * 3], ay = p[ia * 3 + 1], az = p[ia * 3 + 2];
      double bx = p[ib * 3], by = p[ib * 3 + 1], bz = p[ib * 3 + 2];
      double cx = p[ic * 3], cy = p[ic * 3 + 1], cz = p[ic * 3 + 2];
      double abx = bx - ax, aby = by - ay, abz = bz - az, acx = cx - ax, acy = cy - ay, acz = cz - az;
      double apx = px - ax, apy = py - ay, apz = pz - az;
      double d1 = abx * apx + aby * apy + abz * apz, d2 = acx * apx + acy * apy + acz * apz;
      double qx, qy, qz;
      if (d1 <= 0.0 && d2 <= 0.0) {
         qx = ax; qy = ay; qz = az;
      } else {
         double bpx = px - bx, bpy = py - by, bpz = pz - bz;
         double d3 = abx * bpx + aby * bpy + abz * bpz, d4 = acx * bpx + acy * bpy + acz * bpz;
         double cpx = px - cx, cpy = py - cy, cpz = pz - cz;
         double d5 = abx * cpx + aby * cpy + abz * cpz, d6 = acx * cpx + acy * cpy + acz * cpz;
         double vc = d1 * d4 - d3 * d2, vb = d5 * d2 - d1 * d6, va = d3 * d6 - d5 * d4;
         if (d3 >= 0.0 && d4 <= d3) {
            qx = bx; qy = by; qz = bz;
         } else if (vc <= 0.0 && d1 >= 0.0 && d3 <= 0.0) {
            double v = d1 / (d1 - d3);
            qx = ax + v * abx; qy = ay + v * aby; qz = az + v * abz;
         } else if (d6 >= 0.0 && d5 <= d6) {
            qx = cx; qy = cy; qz = cz;
         } else if (vb <= 0.0 && d2 >= 0.0 && d6 <= 0.0) {
            double w = d2 / (d2 - d6);
            qx = ax + w * acx; qy = ay + w * acy; qz = az + w * acz;
         } else if (va <= 0.0 && d4 - d3 >= 0.0 && d5 - d6 >= 0.0) {
            double w = (d4 - d3) / (d4 - d3 + (d5 - d6));
            qx = bx + w * (cx - bx); qy = by + w * (cy - by); qz = bz + w * (cz - bz);
         } else {
            double sum = va + vb + vc;
            if (Math.abs(sum) < 1.0E-18) {
               return Double.MAX_VALUE;
            }
            double v = vb / sum, w = vc / sum;
            qx = ax + abx * v + acx * w; qy = ay + aby * v + acy * w; qz = az + abz * v + acz * w;
         }
      }
      return (px - qx) * (px - qx) + (py - qy) * (py - qy) + (pz - qz) * (pz - qz);
   }

   public static Panels read(CompoundTag tag) {
      if (!tag.contains("Panels")) {
         return NONE;
      }
      CompoundTag p = tag.getCompoundOrEmpty("Panels");
      BlockState[] s = new BlockState[6];
      for (int i = 0; i < 6; i++) {
         s[i] = ShapeBE.readState(p, Integer.toString(i));
      }
      Panels panels = new Panels(s[0], s[1], s[2], s[3], s[4], s[5]);
      return panels.isEmpty() ? NONE : panels;
   }

   public void write(CompoundTag tag) {
      if (this.isEmpty()) {
         return;
      }
      CompoundTag p = new CompoundTag();
      for (int i = 0; i < 6; i++) {
         if (this.get(i) != null) {
            p.put(Integer.toString(i), NbtUtils.writeBlockState(this.get(i)));
         }
      }
      tag.put("Panels", p);
   }
}
