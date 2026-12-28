import gtnharch.geom.*;
import java.util.*;

/** For every shape: faces that are long thin triangles on slopes and curves, where Minecraft's light blend turns into streaks. */
public class MeshCheck {
   static double[] p(Mesh.Face f, int i) { return new double[]{f.pos[i * 3], f.pos[i * 3 + 1], f.pos[i * 3 + 2]}; }
   static double d2(double[] a, double[] b) { double x = a[0] - b[0], y = a[1] - b[1], z = a[2] - b[2]; return x * x + y * y + z * z; }
   static double area(double[] a, double[] b, double[] c) {
      double ux = b[0] - a[0], uy = b[1] - a[1], uz = b[2] - a[2], vx = c[0] - a[0], vy = c[1] - a[1], vz = c[2] - a[2];
      double x = uy * vz - uz * vy, y = uz * vx - ux * vz, z = ux * vy - uy * vx;
      return Math.sqrt(x * x + y * y + z * z) / 2;
   }
   public static void main(String[] a) {
      String[] titles = ShapeTable.TITLE;
      List<String> rows = new ArrayList<>();
      int flagged = 0;
      for (int s = 0; s < titles.length; s++) {
         if (titles[s] == null || titles[s].isEmpty()) continue;
         Mesh m;
         try { m = Geometry.mesh(new Geometry.Key(s, 0, 0, 0, 0, "")); } catch (Throwable t) { rows.add(s + "\t" + titles[s] + "\tERROR " + t); continue; }
         int faces = m.faces.size(), tris = 0, slivers = 0, curvedSlivers = 0;
         Map<String, Integer> fan = new HashMap<>();
         for (Mesh.Face f : m.faces) {
            if (f.count() != 3) continue;
            tris++;
            double[] A = p(f, 0), B = p(f, 1), C = p(f, 2);
            double ar = area(A, B, C), e = d2(A, B) + d2(B, C) + d2(C, A);
            if (ar < 1e-6) continue;
            double q = 4 * Math.sqrt(3) * ar / e; // 1 = equilateral, near 0 = long and thin
            boolean axis = Math.abs(f.normal.x) > 0.999 || Math.abs(f.normal.y) > 0.999 || Math.abs(f.normal.z) > 0.999;
            if (q < 0.25 && ar > 0.002) {
               slivers++;
               if (!axis) {
                  curvedSlivers++;
                  for (double[] v : new double[][]{A, B, C}) fan.merge(String.format("%.3f,%.3f,%.3f", v[0], v[1], v[2]), 1, Integer::sum);
               }
            }
         }
         int maxFan = fan.values().stream().max(Integer::compare).orElse(0);
         String kind = ShapeTable.kind(s) == 2 ? "model" : ShapeTable.kind(s) == 1 ? "roof" : "other";
         if (curvedSlivers > 0) flagged++;
         rows.add(String.format("%d\t%s\t%s\tfaces %d\ttriangles %d\tthin %d\tthin on slopes/curves %d\tlargest fan %d", s, titles[s], kind, faces, tris, slivers, curvedSlivers, maxFan));
      }
      rows.forEach(System.out::println);
      System.out.println("FLAGGED " + flagged + " of " + rows.size());
   }
}
