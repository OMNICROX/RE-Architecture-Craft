package gtnharch.geom;

import com.google.gson.Gson;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class ObjModel {
   public double[] bounds;
   public ObjModel.FaceData[] faces;
   public double[][] boxes;
   private transient boolean ownTexture = true;
   private transient boolean round;
   private static final Gson GSON = new Gson();
   private static final Map<String, ObjModel> CACHE = new ConcurrentHashMap<>();
   private static final ObjModel CUBE = cube();

   public static ObjModel get(String var0) {
      return CACHE.computeIfAbsent(var0, var0x -> {
         String var1 = "/assets/gtnh_arch/shapes/" + var0x + ".objson";

         try {
            ObjModel var3;
            try (InputStream var2 = ObjModel.class.getResourceAsStream(var1)) {
               if (var2 == null) {
                  return CUBE;
               }

               var3 = GSON.fromJson(new InputStreamReader(var2, StandardCharsets.UTF_8), ObjModel.class);
            }

            // their texture lies on its side or upside down in the model
            var3.ownTexture = !"double_roof_tile".equals(var0x) && !"angled_roof_ridge".equals(var0x) && !"doric_triglyph_corner".equals(var0x);
            // the texture runs together at the poles of a ball, as it should
            var3.round = var0x.startsWith("sphere");
            return var3;
         } catch (Exception var7) {
            return CUBE;
         }
      });
   }

   public void render(T3 var1, Mesh var2) {
      if (this.faces != null) {
         for (ObjModel.FaceData var6 : this.faces) {
            int var7 = Math.min(var6.texture, 3);
            var2.texture(var7);
            int first = var2.faces.size();

            boolean[] byPlace = var6.byPlace(this.ownTexture, this.round);

            for (int tri = 0; tri < var6.triangles.length; tri++) {
               int[] var11 = var6.triangles[tri];
               var2.texture(byPlace[tri] ? var7 | 1 : var7);
               var2.begin(3);

               for (int var12 = 0; var12 < 3; var12++) {
                  double[] var13 = var6.vertices[var11[var12]];
                  var2.normal(var1.v(var13[3], var13[4], var13[5]));
                  var2.vertex(var1.p(var13[0], var13[1], var13[2]), var13[6], var13[7]);
               }

               var2.end();
            }

            QuadOrder.joinTriangles(var2.faces.subList(first, var2.faces.size()));
         }
      }
   }

   /** one of the model's parts with its own texture coordinates, as whole rectangles where it has them */
   public static Mesh part(ObjModel.FaceData face, T3 t) {
      Mesh mesh = new Mesh();
      mesh.texture(0);
      for (int[] tri : face.triangles) {
         mesh.begin(3);
         for (int i : tri) {
            double[] v = face.vertices[i];
            mesh.normal(t.v(v[3], v[4], v[5]));
            mesh.vertex(t.p(v[0], v[1], v[2]), v[6], v[7]);
         }
         mesh.end();
      }

      QuadOrder.joinTriangles(mesh.faces);
      return mesh;
   }

   public double[][] boxesOrBounds() {
      return this.boxes != null && this.boxes.length > 0 ? this.boxes : new double[][]{this.bounds};
   }

   private static ObjModel cube() {
      ObjModel var0 = new ObjModel();
      var0.bounds = new double[]{-0.5, -0.5, -0.5, 0.5, 0.5, 0.5};
      var0.faces = new ObjModel.FaceData[0];
      return var0;
   }

   public static final class FaceData {
      public int texture;
      public double[][] vertices;
      public int[][] triangles;

      private transient volatile boolean[] byPlace;

      /**
       * The triangles that take their texture by their place, like a full block, instead of by the model's coordinates:
       * some models squeeze the whole texture into a strip there, or pull one line of pixels over a face. A flat side is
       * treated as a whole.
       */
      boolean[] byPlace(boolean ownTexture, boolean round) {
         boolean[] r = this.byPlace;
         if (r != null) {
            return r;
         }
         int n = this.triangles.length;
         r = new boolean[n];
         double[][] plane = new double[n][];
         boolean[] spoilt = new boolean[n];
         for (int i = 0; i < n; i++) {
            double[] a = this.vertices[this.triangles[i][0]], b = this.vertices[this.triangles[i][1]], c = this.vertices[this.triangles[i][2]];
            V3 ab = new V3(b[0] - a[0], b[1] - a[1], b[2] - a[2]), ac = new V3(c[0] - a[0], c[1] - a[1], c[2] - a[2]), x = ab.cross(ac);
            if (ab.len() < 1.0E-6 || x.len() < 2.0E-4) {
               continue;
            }
            V3 u = x.unit();
            plane[i] = new double[]{u.x, u.y, u.z, u.x * a[0] + u.y * a[1] + u.z * a[2]};
            // how much the texture is pulled or pressed along the face, at most and at least
            double bx = (ab.x * ac.x + ab.y * ac.y + ab.z * ac.z) / ab.len(), by = x.len() / ab.len();
            double uu = (b[6] - a[6]) / ab.len(), vu = (b[7] - a[7]) / ab.len();
            double uv = (c[6] - a[6] - uu * bx) / by, vv = (c[7] - a[7] - vu * bx) / by;
            double q = Math.hypot(uu + vv, vu - uv) / 2.0, p = Math.hypot(uu - vv, vu + uv) / 2.0;
            spoilt[i] = !round && (q + p > 2.2 || Math.abs(q - p) < 0.4);
         }
         for (int i = 0; i < n; i++) {
            r[i] = !ownTexture || spoilt[i];
            for (int j = 0; !r[i] && plane[i] != null && j < n; j++) {
               r[i] = spoilt[j] && Math.abs(plane[i][3] - plane[j][3]) < 1.0E-4
                  && plane[i][0] * plane[j][0] + plane[i][1] * plane[j][1] + plane[i][2] * plane[j][2] > 0.9999;
            }
         }
         this.byPlace = r;
         return r;
      }
   }
}
