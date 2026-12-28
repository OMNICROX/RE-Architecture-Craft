import gtnharch.geom.*;
import java.util.*;

/**
 * For every shape: corners of sloped / curved faces whose stored normal points away from the face itself (bad normal), and
 * points where faces of one smooth surface meet with different normals (a crease the eye sees as a streak).
 */
public class NormalCheck {
   static double ang(double ax, double ay, double az, double bx, double by, double bz) {
      double la = Math.sqrt(ax * ax + ay * ay + az * az), lb = Math.sqrt(bx * bx + by * by + bz * bz);
      if (la < 1e-9 || lb < 1e-9) return 0;
      return Math.toDegrees(Math.acos(Math.max(-1, Math.min(1, (ax * bx + ay * by + az * bz) / (la * lb)))));
   }
   public static void main(String[] a) {
      String[] titles = ShapeTable.TITLE;
      int flagged = 0, total = 0;
      for (int s = 0; s < titles.length; s++) {
         if (titles[s] == null || titles[s].isEmpty()) continue;
         total++;
         Mesh m = Geometry.mesh(new Geometry.Key(s, 0, 0, 0, 0, ""));
         int bad = 0, corners = 0, creases = 0;
         double worst = 0;
         // corner -> list of {vertex normal, face normal}
         Map<String, List<double[]>> at = new HashMap<>();
         for (Mesh.Face f : m.faces) {
            if (QuadOrder.axisAligned(f) || f.geo == null) continue;
            for (int i = 0; i < f.count(); i++) {
               corners++;
               double nx = f.nrm[i * 3], ny = f.nrm[i * 3 + 1], nz = f.nrm[i * 3 + 2];
               double d = ang(nx, ny, nz, f.geo.x, f.geo.y, f.geo.z);
               if (d > 60) { bad++; worst = Math.max(worst, d); }
               String k = String.format("%.3f,%.3f,%.3f", f.pos[i * 3], f.pos[i * 3 + 1], f.pos[i * 3 + 2]);
               at.computeIfAbsent(k, x -> new ArrayList<>()).add(new double[]{nx, ny, nz, f.geo.x, f.geo.y, f.geo.z});
            }
         }
         for (List<double[]> l : at.values()) {
            for (int i = 0; i < l.size(); i++) for (int j = i + 1; j < l.size(); j++) {
               double[] p = l.get(i), q = l.get(j);
               // the two faces lean the same way (one smooth surface), yet their corners got different normals
               if (ang(p[3], p[4], p[5], q[3], q[4], q[5]) < 35 && ang(p[0], p[1], p[2], q[0], q[1], q[2]) > 12) creases++;
            }
         }
         if (bad + creases > 0) flagged++;
         System.out.printf("%d\t%s\tcorners %d\tbad normals %d (worst %.0f deg)\tcreases %d%n", s, titles[s], corners, bad, worst, creases);
      }
      System.out.println("FLAGGED " + flagged + " of " + total);
   }
}
