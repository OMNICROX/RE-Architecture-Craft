package gtnharch.client;

import gtnharch.ShapeBlock;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Field;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.lwjgl.system.MemoryUtil;

/**
 * Round shapes under shader packs. A curve is made of many small flat faces, and each corner of them knows which way the
 * curve looks there. Iris works out one direction for a whole face instead and gives it to all four corners, so a column
 * showed every strip it is made of. Once Iris has written a face of a shape, the corners get their own directions back.
 * Only blocks of this mod are touched, and if a later Sodium or Iris works differently nothing happens at all.
 */
public final class CurveNormals {
   /** a face on its way from Sodium to Iris: where its corners are and which way they look */
   private static final class Held {
      final float[] pos = new float[12], normal = new float[12];
      boolean full;
      final int[][] at = new int[4][3];
      final Vector3f n = new Vector3f(), t = new Vector3f(), a = new Vector3f(), b = new Vector3f(), c = new Vector3f();
   }

   private static final ThreadLocal<Held> HELD = ThreadLocal.withInitial(Held::new);
   /** 20 bits for 32 blocks, as Sodium and Iris store the place of a corner */
   private static final float STEPS = 32768.0F;
   private static volatile boolean broken;
   private static volatile Field stateField;
   private static volatile MethodHandle[] quadView;
   private static volatile MethodHandle encode, pack;
   private static volatile boolean encoderKnown;

   /** for the tests: curved faces that got their corners back, and those that did not although they came this far */
   public static final java.util.concurrent.atomic.LongAdder GIVEN = new java.util.concurrent.atomic.LongAdder(), LEFT = new java.util.concurrent.atomic.LongAdder();

   private CurveNormals() {
   }

   /** Sodium is about to pass on a face of the block its renderer is at */
   public static void hold(Object renderer, Object quad) {
      if (broken || quad == null || !ShaderShading.active()) {
         return;
      }
      try {
         Field f = stateField;
         if (f == null) {
            for (Class<?> c = renderer.getClass(); f == null && c != null; c = c.getSuperclass()) {
               for (Field g : c.getDeclaredFields()) {
                  if (g.getType() == BlockState.class && g.getName().equals("state")) {
                     g.setAccessible(true);
                     f = g;
                  }
               }
            }
            if (f == null) {
               throw new NoSuchFieldException("state");
            }
            stateField = f;
         }
         if (!(f.get(renderer) instanceof BlockState state) || !(state.getBlock() instanceof ShapeBlock)) {
            return;
         }
         MethodHandle[] q = quadView;
         if (q == null) {
            MethodType as = MethodType.methodType(float.class, Object.class, int.class);
            q = new MethodHandle[]{corner(quad, "x", "getX", "sodium$getX").asType(as), corner(quad, "y", "getY", "sodium$getY").asType(as), corner(quad, "z", "getZ", "sodium$getZ").asType(as),
               corner(quad, "packedNormal").asType(MethodType.methodType(int.class, Object.class, int.class))};
            quadView = q;
         }
         Held h = HELD.get();
         boolean curved = false;
         int first = 0;
         for (int i = 0; i < 4; i++) {
            int n = (int) q[3].invokeExact(quad, i) & 0xFFFFFF;
            if (n == 0) {
               return;
            }
            first = i == 0 ? n : first;
            curved |= n != first;
            for (int k = 0; k < 3; k++) {
               h.normal[i * 3 + k] = (byte) (n >> k * 8) / 127.0F;
            }
            h.pos[i * 3] = (float) q[0].invokeExact(quad, i);
            h.pos[i * 3 + 1] = (float) q[1].invokeExact(quad, i);
            h.pos[i * 3 + 2] = (float) q[2].invokeExact(quad, i);
         }
         h.full = curved;
      } catch (Throwable t) {
         giveUp(t);
      }
   }

   private static MethodHandle corner(Object quad, String... names) throws ReflectiveOperationException {
      for (String name : names) {
         try {
            java.lang.reflect.Method m = quad.getClass().getMethod(name, int.class);
            // the class of the face is not public in every Sodium
            m.setAccessible(true);
            return MethodHandles.lookup().unreflect(m);
         } catch (NoSuchMethodException e) {
            // another Sodium, another name
         }
      }
      throw new NoSuchMethodException(names[0]);
   }

   public static void drop() {
      HELD.get().full = false;
   }

   /** Iris has written the four corners that end at {@code end} */
   public static void written(long end, int stride, int offset, Vector3f face, Vector4f tangent, Class<?> encoder) {
      if (broken || offset == 0) {
         return;
      }
      Held h = HELD.get();
      if (!h.full) {
         return;
      }
      h.full = false;
      try {
         long start = end - 4L * stride;
         for (int i = 0; i < 4; i++) {
            int hi = MemoryUtil.memGetInt(start + (long) i * stride), lo = MemoryUtil.memGetInt(start + (long) i * stride + 4L);
            for (int k = 0; k < 3; k++) {
               h.at[i][k] = (hi >> k * 10 & 1023) << 10 | lo >> k * 10 & 1023;
            }
         }
         // Sodium may start a face at another corner
         int turn = -1;
         for (int k = 0; k < 4 && turn < 0; k++) {
            boolean same = true;
            for (int i = 1; i < 4 && same; i++) {
               for (int axis = 0; axis < 3; axis++) {
                  float want = (h.pos[(i + k & 3) * 3 + axis] - h.pos[k * 3 + axis]) * STEPS;
                  same &= Math.abs(h.at[i][axis] - h.at[0][axis] - want) <= 3.0F;
               }
            }
            turn = same ? k : turn;
         }
         (turn < 0 ? LEFT : GIVEN).increment();
         if (turn < 0) {
            return;
         }
         findEncoder(encoder);
         for (int i = 0; i < 4; i++) {
            int from = (i + turn & 3) * 3;
            h.n.set(h.normal[from], h.normal[from + 1], h.normal[from + 2]);
            float len = h.n.length();
            if (len < 0.5F || h.n.dot(face) < 0.3F * len) {
               continue;
            }
            h.n.div(len);
            long to = start + (long) i * stride + offset;
            if (encode != null) {
               h.t.set(tangent.x, tangent.y, tangent.z);
               MemoryUtil.memPutInt(to, (int) encode.invokeExact(h.n, h.t, h.a, h.b, h.c));
            } else {
               MemoryUtil.memPutInt(to, MemoryUtil.memGetInt(to) & 0xFFFF0000 | octahedron(h.n) & 0xFFFF);
            }
         }
      } catch (Throwable t) {
         giveUp(t);
      }
   }

   private static void findEncoder(Class<?> encoder) throws ReflectiveOperationException {
      if (encoderKnown) {
         return;
      }
      ClassLoader loader = encoder.getClassLoader();
      MethodHandles.Lookup look = MethodHandles.publicLookup();
      Class<?> helper = Class.forName("net.irisshaders.iris.vertices.NormalHelper", false, loader);
      try {
         encode = look.findStatic(helper, "encodeNormalTangent", MethodType.methodType(int.class, Vector3f.class, Vector3f.class, Vector3f.class, Vector3f.class, Vector3f.class));
      } catch (NoSuchMethodException e) {
         // Iris up to 1.8.12: an octahedron in the two low bytes, the tangent on its own in the others
         helper.getMethod("octahedronEncode", org.joml.Vector2f.class, float.class, float.class, float.class);
         pack = look.findStatic(Class.forName("net.irisshaders.iris.vertices.NormI8", false, loader), "pack",
            MethodType.methodType(int.class, float.class, float.class, float.class, float.class));
      }
      encoderKnown = true;
      org.slf4j.LoggerFactory.getLogger("gtnh_arch").info("Round shapes keep their smooth shading in shader packs");
   }

   private static int octahedron(Vector3f n) throws Throwable {
      float s = 1.0F / (Math.abs(n.x) + Math.abs(n.y) + Math.abs(n.z)), x = n.x * s, y = n.y * s;
      if (n.z < 0.0F) {
         float u = (1.0F - Math.abs(y)) * (x >= 0.0F ? 1.0F : -1.0F);
         y = (1.0F - Math.abs(x)) * (y >= 0.0F ? 1.0F : -1.0F);
         x = u;
      }
      return (int) pack.invokeExact(x * 0.5F + 0.5F, y * 0.5F + 0.5F, 0.0F, 0.0F);
   }

   private static void giveUp(Throwable t) {
      broken = true;
      org.slf4j.LoggerFactory.getLogger("gtnh_arch").info("Round shapes are shaded face by face in shader packs, this Sodium or Iris is another: {}", t.toString());
   }
}
